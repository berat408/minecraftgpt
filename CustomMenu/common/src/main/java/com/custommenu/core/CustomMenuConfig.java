package com.custommenu.core;
import java.io.*;
import java.nio.file.*;
import java.util.*;
public class CustomMenuConfig {
    public boolean enabled = false;      // mod varsayılan kapalı
    public boolean showShortcut = false; // ana menü/ESC üstündeki 'Custom Menu' kısayol tuşu (varsayılan kapalı)
    public boolean layoutEnabled = false; // kayıtlı buton yerleşimini uygula
    // Cihaz Performansı (hepsi kullanıcı kontrolünde; hiçbiri kendiliğinden açılmaz/kalite düşürmez)
    public boolean pauseDim = true;       // ESC menüsünde arka planı karart (varsayılan açık)
    public boolean lowEnd = false;        // düşük donanımlı cihaz optimizasyonu (varsayılan kapalı)
    public int videoQuality = 0;          // 0 Yüksek (orijinal), 1 Orta (%75), 2 Düşük (%50)
    public boolean videoOpt = false;      // video oynatma optimizasyonu (varsayılan kapalı)
    public boolean avSync = true;         // ses-görüntü senkronizasyonu (varsayılan açık)
    public final Map<ScreenType, ScreenSettings> screens = new EnumMap<>(ScreenType.class);
    private final Path dir;
    public CustomMenuConfig(Path configDir) {
        this.dir = configDir.resolve("custommenu");
        reset();
    }
    public Path dir() { return dir; }
    public void reset() {
        enabled = false; showShortcut = false; layoutEnabled = false;
        pauseDim = true; lowEnd = false; videoQuality = 0; videoOpt = false; avSync = true;
        for (ScreenType t : ScreenType.values()) screens.put(t, new ScreenSettings());
    }
    public ScreenSettings get(ScreenType t) { return screens.get(t); }

    public void load() {
        try {
            Path f = dir.resolve("settings.properties");
            if (!Files.exists(f)) return;
            Properties p = new Properties();
            try (InputStream in = Files.newInputStream(f)) { p.load(in); }
            enabled = Boolean.parseBoolean(p.getProperty("enabled", "false"));
            showShortcut = Boolean.parseBoolean(p.getProperty("showShortcut", "false"));
            layoutEnabled = Boolean.parseBoolean(p.getProperty("layoutEnabled", "false"));
            pauseDim = Boolean.parseBoolean(p.getProperty("pauseDim", "true"));
            lowEnd = Boolean.parseBoolean(p.getProperty("lowEnd", "false"));
            videoOpt = Boolean.parseBoolean(p.getProperty("videoOpt", "false"));
            avSync = Boolean.parseBoolean(p.getProperty("avSync", "true"));
            videoQuality = Math.max(0, Math.min(2, (int) parse(p.getProperty("videoQuality"), 0f)));
            for (ScreenType t : ScreenType.values()) {
                ScreenSettings s = get(t); String k = t.folder + ".";
                s.enabled = Boolean.parseBoolean(p.getProperty(k + "enabled", "false"));
                s.showMedia = Boolean.parseBoolean(p.getProperty(k + "showMedia", "false"));
                s.playSound = Boolean.parseBoolean(p.getProperty(k + "playSound", "false"));
                s.loop = Boolean.parseBoolean(p.getProperty(k + "loop", "true"));
                s.useVideoAudio = Boolean.parseBoolean(p.getProperty(k + "useVideoAudio", "false"));
                s.mediaPath = p.getProperty(k + "mediaPath", "");
                s.audioPath = p.getProperty(k + "audioPath", "");
                s.fit = p.getProperty(k + "fit", "fit");
                s.volume = parse(p.getProperty(k + "volume"), 1f);
                s.posX = parse(p.getProperty(k + "posX"), 0.5f);
                s.posY = parse(p.getProperty(k + "posY"), 0.5f);
            }
        } catch (Throwable ignored) { /* bozuk ayar dosyası oyunu çökertmesin */ }
    }
    public void save() {
        try {
            Files.createDirectories(dir);
            Properties p = new Properties();
            p.setProperty("enabled", String.valueOf(enabled));
            p.setProperty("showShortcut", String.valueOf(showShortcut));
            p.setProperty("layoutEnabled", String.valueOf(layoutEnabled));
            p.setProperty("pauseDim", String.valueOf(pauseDim));
            p.setProperty("lowEnd", String.valueOf(lowEnd));
            p.setProperty("videoOpt", String.valueOf(videoOpt));
            p.setProperty("avSync", String.valueOf(avSync));
            p.setProperty("videoQuality", String.valueOf(videoQuality));
            for (ScreenType t : ScreenType.values()) {
                ScreenSettings s = get(t); String k = t.folder + ".";
                Files.createDirectories(dir.resolve(t.folder));
                p.setProperty(k + "enabled", String.valueOf(s.enabled));
                p.setProperty(k + "showMedia", String.valueOf(s.showMedia));
                p.setProperty(k + "playSound", String.valueOf(s.playSound));
                p.setProperty(k + "loop", String.valueOf(s.loop));
                p.setProperty(k + "useVideoAudio", String.valueOf(s.useVideoAudio));
                p.setProperty(k + "mediaPath", s.mediaPath);
                p.setProperty(k + "audioPath", s.audioPath);
                p.setProperty(k + "fit", s.fit);
                p.setProperty(k + "volume", String.valueOf(s.volume));
                p.setProperty(k + "posX", String.valueOf(s.posX));
                p.setProperty(k + "posY", String.valueOf(s.posY));
            }
            try (OutputStream out = Files.newOutputStream(dir.resolve("settings.properties"))) {
                p.store(out, "Custom Menu");
            }
        } catch (Throwable ignored) { }
    }
    private static float parse(String v, float d) {
        try { return v == null ? d : Float.parseFloat(v); } catch (Exception e) { return d; }
    }
}
