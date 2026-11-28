package com.custommenu.forge;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Ana menü / ESC menüsü tuşlarının kayıtlı yerleşimi. Her tuş, özgün konumuna göre (dx, dy) kaydırma olarak saklanır;
 *  böylece pencere boyutu değişse de menü düzeni bozulmaz. Tuş kimliği: çeviri anahtarı (ör. menu.singleplayer). */
public final class LayoutStore {
    private static final Map<String, int[]> OFFSETS = new HashMap<>(); // "title|menu.singleplayer" -> {dx, dy}
    static boolean suppress; // düzenleyici özgün konumları okurken kayıtlı yerleşim uygulanmasın

    private LayoutStore() { }

    private static Path file() { return CustomMenuMod.CONFIG.dir().resolve("layout.properties"); }

    public static void load() {
        OFFSETS.clear();
        try {
            Path f = file();
            if (!Files.exists(f)) return;
            Properties p = new Properties();
            try (InputStream in = Files.newInputStream(f)) { p.load(in); }
            for (String k : p.stringPropertyNames()) {
                String[] v = p.getProperty(k).split(",");
                if (v.length == 2) OFFSETS.put(k, new int[]{Integer.parseInt(v[0].trim()), Integer.parseInt(v[1].trim())});
            }
        } catch (Throwable t) { CustomMenuMod.LOG.warn("CustomMenu: yerleşim okunamadı", t); }
    }

    public static void save() {
        try {
            Path f = file();
            Files.createDirectories(f.getParent());
            Properties p = new Properties();
            for (Map.Entry<String, int[]> e : OFFSETS.entrySet()) p.setProperty(e.getKey(), e.getValue()[0] + "," + e.getValue()[1]);
            try (OutputStream out = Files.newOutputStream(f)) { p.store(out, "Custom Menu buton yerlesimi"); }
        } catch (Throwable t) { CustomMenuMod.LOG.warn("CustomMenu: yerleşim kaydedilemedi", t); }
    }

    /** Bir ekranın kayıtlı kaydırmalarının kopyası (anahtar -> {dx, dy}). */
    public static Map<String, int[]> forKind(String kind) {
        Map<String, int[]> out = new HashMap<>();
        String pre = kind + "|";
        for (Map.Entry<String, int[]> e : OFFSETS.entrySet())
            if (e.getKey().startsWith(pre)) out.put(e.getKey().substring(pre.length()), e.getValue().clone());
        return out;
    }
    public static void set(String kind, String key, int dx, int dy) {
        if (dx == 0 && dy == 0) OFFSETS.remove(kind + "|" + key); else OFFSETS.put(kind + "|" + key, new int[]{dx, dy});
    }
    public static void clear(String kind) { OFFSETS.keySet().removeIf(k -> k.startsWith(kind + "|")); }

    static String kindOf(Screen s) {
        if (s instanceof TitleScreen) return "title";
        if (s instanceof PauseScreen) return "pause";
        return null;
    }

    static List<AbstractWidget> widgets(Screen s) {
        List<AbstractWidget> out = new ArrayList<>();
        if (s == null) return out;
        for (GuiEventListener l : s.children()) if (l instanceof AbstractWidget) out.add((AbstractWidget) l);
        return out;
    }

    /** Dile bağlı olmayan, kararlı tuş kimlikleri. */
    static String[] keys(List<AbstractWidget> ws) {
        String[] ks = new String[ws.size()];
        Map<String, Integer> seen = new HashMap<>();
        for (int i = 0; i < ks.length; i++) {
            Component m = ws.get(i).getMessage();
            String k;
            if (m != null && m.getContents() instanceof TranslatableContents) k = ((TranslatableContents) m.getContents()).getKey();
            else if (m != null && !m.getString().isEmpty()) k = m.getString();
            else k = "widget";
            int c = seen.merge(k, 1, Integer::sum);
            ks[i] = c == 1 ? k : k + "#" + c;
        }
        return ks;
    }

    /** Ekran (yeniden) kurulduğunda kayıtlı yerleşimi uygular. */
    public static void apply(Screen s) {
        String kind = kindOf(s);
        if (kind == null || suppress || !CustomMenuMod.CONFIG.layoutEnabled) return;
        try {
            List<AbstractWidget> ws = widgets(s);
            String[] ks = keys(ws);
            for (int i = 0; i < ks.length; i++) {
                int[] o = OFFSETS.get(kind + "|" + ks[i]);
                if (o == null) continue;
                AbstractWidget w = ws.get(i);
                int nx = w.getX() + o[0], ny = w.getY() + o[1];
                w.setX(Math.max(0, Math.min(Math.max(0, s.width - w.getWidth()), nx))); // ekran dışına taşmasın
                w.setY(Math.max(0, Math.min(Math.max(0, s.height - w.getHeight()), ny)));
            }
        } catch (Throwable t) { CustomMenuMod.LOG.warn("CustomMenu: yerleşim uygulanamadı", t); }
    }
}
