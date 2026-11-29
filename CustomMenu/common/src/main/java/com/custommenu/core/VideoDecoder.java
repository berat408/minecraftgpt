package com.custommenu.core;

import org.jcodec.api.FrameGrab;
import org.jcodec.common.DemuxerTrackMeta;
import org.jcodec.common.io.FileChannelWrapper;
import org.jcodec.common.io.NIOUtils;
import org.jcodec.common.model.Picture;
import org.jcodec.scale.AWTUtil;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.File;
import java.util.PriorityQueue;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.DoubleSupplier;

/**
 * MP4'ü (H.264) arka planda çözer. Varsayılan: orijinal çözünürlük ve FPS (hiçbir kalite kaybı yok).
 * - Zamanlama: videonun kendi sesi çalıyorsa ses saati ana saattir (video sesi izler); aksi halde duvar saati.
 * - Geride kalınca kare atlanır, hâlâ yetişemiyorsa en yakın anahtar kareye ileri atlanır; ses kontrolsüz ilerlemez.
 * - Kareler zaman damgasına göre sıralanır (gerekmiyorsa kapanır). Diziler havuzdan alınır (çöp yükü az).
 * - Kalite/FPS sınırı sadece kullanıcı ayarlarsa uygulanır (configure).
 */
public class VideoDecoder implements Runnable {
    public static final class Frame {
        public final int w, h; public final int[] abgr;
        Frame(int w, int h, int[] p) { this.w = w; this.h = h; this.abgr = p; }
    }
    private static final class Item { final double ts; final Picture pic; Item(double t, Picture p) { ts = t; pic = p; } }
    private static final int REORDER = 4;        // B-kareler için sıralama tamponu
    private static final int ADAPT_AFTER = 24;   // bu kadar kareden sonra sıra bozulmuyorsa sıralamayı kapat

    public final AtomicReference<Frame> latest = new AtomicReference<>();
    public volatile boolean finished, failed;
    public volatile String error = "";       // kullanıcıya gösterilecek kısa hata
    public volatile Throwable cause;          // ayrıntı (log için)
    public volatile double fpsInfo = 0;
    public volatile int loops = 0;            // tamamlanan tur sayısı
    public volatile boolean gate = true;      // false ise ses hazır olana kadar oynatma başlamaz
    public volatile boolean restartAck = true; // döngüde sesin baştan başladığı onayı (tüketici verir)

    private volatile boolean stop;
    private final File file; private final boolean loop;
    private final ArrayBlockingQueue<int[]> pool = new ArrayBlockingQueue<>(4);
    private double seekReq = -1; private boolean canSeek = true; private long lastSeekNs;
    // ayarlar (configure)
    private int scalePct = 100;           // 100 = orijinal
    private int capFps = 0;               // 0 = sınırsız
    private double seekThreshold = 0.5;   // saniye
    private boolean audioMaster = false;  // ses saati ana saat
    private DoubleSupplier clock;         // ses saati (sn), kullanılamıyorsa < 0
    private int[] xmap; private int xmapSrc, xmapDst;

    public VideoDecoder(File file, boolean loop) { this.file = file; this.loop = loop; }

    /** Oynatmadan önce çağrılır. scalePct: 100/75/50. capFps: 0 ise sınır yok. */
    public void configure(int scalePct, int capFps, double seekThreshold, boolean audioMaster, DoubleSupplier clock) {
        this.scalePct = Math.max(25, Math.min(100, scalePct));
        this.capFps = capFps; this.seekThreshold = seekThreshold;
        this.audioMaster = audioMaster && clock != null; this.clock = clock;
    }

    public void stop() { stop = true; }
    /** Tüketici kareyi kopyaladıktan sonra diziyi geri verir. */
    public void recycle(int[] a) { if (a != null) pool.offer(a); }

    /** Teknik hatayı kısa ve anlaşılır metne çevirir. */
    static String friendly(Throwable t) {
        if (t instanceof IllegalStateException && t.getMessage() != null && t.getMessage().startsWith("!")) return t.getMessage().substring(1);
        String s = String.valueOf(t);
        if (s.contains("Not a video track")) return "Video parçası okunamadı (desteklenmeyen MP4 biçimi)";
        if (s.contains("ClassNotFound") || s.contains("NoClassDef")) return "video çözücü bulunamadı";
        return "video çözülemedi";
    }

    /** Dosyayı çözücüye vermeden önce analiz eder: video var mı, codec H.264 mü. */
    private void checkSupported() {
        MediaProbe.Info info = MediaProbe.probe(file);
        if (info.tracks.isEmpty()) return; // MP4 olarak okunamadı; çözücü kendi hatasını verir
        if (info.video == null) throw new IllegalStateException("!Dosyada video yok (sadece ses)");
        if (!MediaProbe.isH264(info.video.codec))
            throw new IllegalStateException("!Video kodeği desteklenmiyor: " + MediaProbe.videoCodecName(info.video.codec) + " (H.264 MP4 gerekli)");
    }

    @Override public void run() {
        try {
            checkSupported();
            do {
                playOnce(); loops++;
                if (loop && audioMaster && !stop) { // ses baştan başlasın, sonra yeni tura geç
                    restartAck = false;
                    long t0 = System.nanoTime();
                    while (!restartAck && !stop && System.nanoTime() - t0 < 2_000_000_000L) Thread.sleep(5);
                }
            } while (loop && !stop);
            finished = true;
        } catch (Throwable t) {
            cause = t; error = friendly(t); failed = true;
        }
    }

    private double clockNow() { DoubleSupplier c = clock; return c == null ? -1 : c.getAsDouble(); }

    private void playOnce() throws Exception {
        try (FileChannelWrapper ch = NIOUtils.readableChannel(file)) {
            FrameGrab grab = FrameGrab.createFrameGrab(ch);
            double fps = 25;
            try {
                DemuxerTrackMeta m = grab.getVideoTrack().getMeta();
                if (m.getTotalDuration() > 0 && m.getTotalFrames() > 0) fps = m.getTotalFrames() / m.getTotalDuration();
            } catch (Throwable ignored) { }
            if (fps < 1 || fps > 120) fps = 25;
            fpsInfo = fps;
            PriorityQueue<Item> q = new PriorityQueue<>((a, b) -> Double.compare(a.ts, b.ts));
            boolean useMeta = true, tsOk = true, monotonic = true, any = false;
            long n = 0; double minTs = 1e18, maxTs = -1e18, lastTsIn = -1e18;
            long[] st = {-1, 0}; double[] ts0 = {0}; // st[0]=başlangıç ns, st[1]=son yayınlanan ns
            lastSeekNs = System.nanoTime(); seekReq = -1;
            while (!stop) {
                Picture pic = null; double ts = 0; boolean eof = false;
                if (useMeta) {
                    try {
                        Object pm = Refl.call(grab, "getNativeFrameWithMetadata");
                        if (pm == null) eof = true;
                        else { pic = (Picture) Refl.call(pm, "getPicture"); ts = ((Number) Refl.call(pm, "getTimestamp")).doubleValue(); }
                    } catch (NoSuchMethodException e) { useMeta = false; continue; }
                }
                if (!useMeta) pic = grab.getNativeFrame();
                if (pic == null) eof = true;
                int depth = (n > ADAPT_AFTER && monotonic) ? 0 : REORDER;
                if (!eof) {
                    n++; any = true;
                    if (!useMeta) ts = n / fps;
                    else {
                        minTs = Math.min(minTs, ts); maxTs = Math.max(maxTs, ts);
                        if (n == 6 && maxTs - minTs <= 0) tsOk = false;
                        if (!tsOk) ts = n / fps;
                    }
                    if (ts < lastTsIn) monotonic = false;
                    lastTsIn = ts;
                    q.add(new Item(ts, depth > 0 ? pic.cloneCropped() : pic)); // sıra bozulmuyorsa kopyalama yok
                }
                while (!q.isEmpty() && (eof || q.size() > depth) && !stop) show(q.poll(), fps, st, ts0);
                if (seekReq >= 0) { // çözme yetişemedi: ileri atla (ses ile senkron kalmak için)
                    double target = seekReq; seekReq = -1;
                    if (canSeek && useMeta && tsOk && !eof) {
                        try { Refl.call(grab, "seekToSecondSloppy", target); q.clear(); lastTsIn = -1e18; lastSeekNs = System.nanoTime(); }
                        catch (Throwable e) { canSeek = false; }
                    }
                }
                if (eof) break;
            }
            if (!any) throw new IllegalStateException("Video karesi okunamadı (desteklenmeyen kodek?)");
        }
    }

    private void show(Item it, double fps, long[] st, double[] ts0) throws Exception {
        if (st[0] < 0) { // oynatmayı başlat: gerekirse ses hazır olana kadar bekle
            if (!gate) publish(convert(AWTUtil.toBufferedImage(it.pic))); // bekleme sırasında ilk kare görünsün
            while (!gate && !stop) Thread.sleep(10);
            if (audioMaster) { long w0 = System.nanoTime(); while (!stop && clockNow() < 0 && System.nanoTime() - w0 < 1_500_000_000L) Thread.sleep(5); }
            st[0] = System.nanoTime(); ts0[0] = it.ts;
        }
        double frameSec = 1.0 / fps, vt = it.ts - ts0[0];     // bu karenin video zamanı
        long dueNs = st[0] + (long) (vt * 1e9), now = System.nanoTime();
        double a = audioMaster ? clockNow() : -1;
        double lag = a >= 0 ? a - vt : (now - dueNs) / 1e9;   // > 0: görüntü geride
        boolean late = lag > frameSec;
        if (canSeek && lag > seekThreshold && now - lastSeekNs > 2_000_000_000L && seekReq < 0) seekReq = it.ts + lag + 0.3;
        boolean capSkip = capFps > 0 && !late && now - st[1] < (long) (1e9 / capFps) - 2_000_000L;
        if (capSkip || (late && now - st[1] <= 120_000_000L)) return; // geride kaldıysak dönüştürmeyi atla (en az ~8 kare/sn göster)
        Frame f = convert(AWTUtil.toBufferedImage(it.pic));
        double a2 = audioMaster ? clockNow() : -1;
        long waitMs = (a >= 0 && a2 >= 0) ? (long) ((vt - a2) * 1000) : (dueNs - System.nanoTime()) / 1_000_000L;
        if (waitMs > 0) Thread.sleep(Math.min(waitMs, 250)); // kare zamanı gelmeden yayınlama
        publish(f);
        st[1] = System.nanoTime();
    }

    private void publish(Frame f) {
        Frame old = latest.getAndSet(f);
        if (old != null) recycle(old.abgr); // tüketilmemiş eski kareyi havuza geri ver
    }

    private int[] buf(int n) {
        int[] a = pool.poll();
        return (a != null && a.length == n) ? a : new int[n];
    }

    private int[] xmapFor(int src, int dst) {
        if (xmap == null || xmapSrc != src || xmapDst != dst) {
            xmap = new int[dst];
            for (int x = 0; x < dst; x++) xmap[x] = (int) ((long) x * src / dst) * 3;
            xmapSrc = src; xmapDst = dst;
        }
        return xmap;
    }

    private Frame convert(BufferedImage bi) {
        int W = bi.getWidth(), H = bi.getHeight();
        int ow = scalePct >= 100 ? W : Math.max(1, W * scalePct / 100), oh = scalePct >= 100 ? H : Math.max(1, H * scalePct / 100);
        if (bi.getType() == BufferedImage.TYPE_3BYTE_BGR) {
            byte[] d = ((DataBufferByte) bi.getRaster().getDataBuffer()).getData();
            if (d.length == W * H * 3) { // hızlı yol: ham B,G,R baytları
                int[] px = buf(ow * oh);
                if (ow == W && oh == H) {
                    for (int i = 0, k = 0; i < px.length; i++, k += 3)
                        px[i] = 0xFF000000 | ((d[k] & 0xFF) << 16) | ((d[k + 1] & 0xFF) << 8) | (d[k + 2] & 0xFF);
                } else { // kullanıcı kaliteyi düşürdü: en yakın komşu örnekleme (ucuz)
                    int[] xm = xmapFor(W, ow);
                    for (int y = 0; y < oh; y++) {
                        int row = (int) ((long) y * H / oh) * W * 3, o = y * ow;
                        for (int x = 0; x < ow; x++) {
                            int k = row + xm[x];
                            px[o + x] = 0xFF000000 | ((d[k] & 0xFF) << 16) | ((d[k + 1] & 0xFF) << 8) | (d[k + 2] & 0xFF);
                        }
                    }
                }
                return new Frame(ow, oh, px);
            }
        }
        BufferedImage out = bi;
        if (ow != W || oh != H) {
            out = new BufferedImage(ow, oh, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(bi, 0, 0, ow, oh, null); g.dispose();
        }
        int[] px = out.getRGB(0, 0, ow, oh, null, 0, ow);
        for (int k = 0; k < px.length; k++) {
            int p = px[k];
            px[k] = 0xFF000000 | ((p & 0xFF) << 16) | (p & 0xFF00) | ((p >> 16) & 0xFF);
        }
        return new Frame(ow, oh, px);
    }
}
