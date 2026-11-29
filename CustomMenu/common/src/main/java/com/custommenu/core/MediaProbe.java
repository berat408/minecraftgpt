package com.custommenu.core;

import java.io.File;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.List;

/** MP4 dosyasındaki parçaları (video/ses) ve codec'lerini okur. Çözücüye vermeden önce 'bu dosya desteklenir mi' kararı için. */
public final class MediaProbe {
    public static final class Track { public String type = "", codec = ""; public int w, h; }
    public static final class Info {
        public final List<Track> tracks = new ArrayList<>();
        public Track video, audio;
        void add(Track t) {
            tracks.add(t);
            if (t.type.equals("vide") && video == null) video = t;
            else if (t.type.equals("soun") && audio == null) audio = t;
        }
    }
    private MediaProbe() { }

    public static boolean isH264(String c) { return c.equals("avc1") || c.equals("avc3"); }
    public static String videoCodecName(String c) {
        switch (c) {
            case "avc1": case "avc3": return "H.264";
            case "hvc1": case "hev1": return "H.265 (HEVC)";
            case "av01": return "AV1";
            case "vp09": return "VP9";
            case "mp4v": return "MPEG-4";
            default: return c.isEmpty() ? "bilinmiyor" : c;
        }
    }

    /** MP4 değilse veya moov yoksa parçasız (boş) bilgi döner. */
    public static Info probe(File f) {
        Info info = new Info();
        try (RandomAccessFile raf = new RandomAccessFile(f, "r")) {
            long len = raf.length(), pos = 0;
            while (pos + 8 <= len) {
                raf.seek(pos);
                long size = raf.readInt() & 0xFFFFFFFFL;
                byte[] t = new byte[4]; raf.readFully(t);
                String type = new String(t, "ISO-8859-1");
                long hdr = 8;
                if (size == 1) { size = raf.readLong(); hdr = 16; }
                else if (size == 0) size = len - pos;
                if (size < hdr) break;
                if (type.equals("moov")) {
                    long n = size - hdr;
                    if (n > 64L * 1024 * 1024) break;
                    byte[] b = new byte[(int) n]; raf.readFully(b);
                    walk(b, 0, b.length, null, info);
                    break;
                }
                pos += size;
            }
        } catch (Throwable ignored) { }
        return info;
    }

    private static void walk(byte[] b, int s, int e, Track cur, Info info) {
        int p = s;
        while (p + 8 <= e) {
            long size = u32(b, p);
            String type = new String(b, p + 4, 4, java.nio.charset.StandardCharsets.ISO_8859_1);
            int hdr = 8;
            if (size == 1) { if (p + 16 > e) break; size = ((long) u32(b, p + 8) << 32) | u32(b, p + 12); hdr = 16; }
            else if (size == 0) size = e - p;
            if (size < hdr || p + size > e) break;
            int body = p + hdr, end = (int) (p + size);
            switch (type) {
                case "mdia": case "minf": case "stbl": walk(b, body, end, cur, info); break;
                case "trak": { Track t = new Track(); walk(b, body, end, t, info); info.add(t); break; }
                case "hdlr": if (cur != null && body + 12 <= end) cur.type = new String(b, body + 8, 4, java.nio.charset.StandardCharsets.ISO_8859_1); break;
                case "stsd":
                    if (cur != null && body + 16 <= end) {
                        cur.codec = new String(b, body + 12, 4, java.nio.charset.StandardCharsets.ISO_8859_1);
                        int eb = body + 16;
                        if (eb + 28 <= end) { cur.w = ((b[eb + 24] & 0xFF) << 8) | (b[eb + 25] & 0xFF); cur.h = ((b[eb + 26] & 0xFF) << 8) | (b[eb + 27] & 0xFF); }
                    }
                    break;
                default: break;
            }
            p = end;
        }
    }
    private static long u32(byte[] b, int i) {
        return ((long) (b[i] & 0xFF) << 24) | ((b[i + 1] & 0xFF) << 16) | ((b[i + 2] & 0xFF) << 8) | (b[i + 3] & 0xFF);
    }
}
