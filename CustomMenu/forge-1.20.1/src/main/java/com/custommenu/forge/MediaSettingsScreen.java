package com.custommenu.forge;

import com.custommenu.core.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.File;
import java.util.Locale;

/** Medya Ayarları (5. ekran): her ekran için görsel/GIF/video ve müzik ekle, değiştir, kaldır, önizle. */
public class MediaSettingsScreen extends Screen implements OwnScreen {
    private static final String[] NAMES = {"Intro", "Ana menü", "ESC", "Bitiş"};
    private final Screen parent;
    private ScreenType cur = ScreenType.MAINMENU;

    public MediaSettingsScreen(Screen parent) { super(Component.literal("Medya Ayarları")); this.parent = parent; }

    @Override protected void init() {
        int tw = Math.max(50, Math.min(90, (width - 20) / 4)), x0 = width / 2 - tw * 2;
        for (ScreenType t : ScreenType.values()) {
            String n = NAMES[t.ordinal()];
            addRenderableWidget(Button.builder(Component.literal(t == cur ? "[" + n + "]" : n), b -> { cur = t; rebuildWidgets(); })
                    .bounds(x0 + tw * t.ordinal(), 28, tw - 2, 20).build());
        }
        int cx = width / 2, y = 56;
        final ScreenType t = cur;
        addRenderableWidget(Button.builder(Component.literal("Görsel/Video seç"), b -> minecraft.setScreen(new FileBrowserScreen(this, t, false, f -> {
            ScreenSettings s = CustomMenuMod.CONFIG.get(t);
            s.mediaPath = f.getAbsolutePath(); s.enabled = true; s.showMedia = true;
            CustomMenuMod.applyAndSave();
        }))).bounds(cx - 102, y + 16, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Kaldır"), b -> {
            CustomMenuMod.CONFIG.get(t).mediaPath = ""; CustomMenuMod.applyAndSave(); rebuildWidgets();
        }).bounds(cx + 2, y + 16, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Müzik/Ses seç"), b -> minecraft.setScreen(new FileBrowserScreen(this, t, true, f -> {
            ScreenSettings s = CustomMenuMod.CONFIG.get(t);
            s.audioPath = f.getAbsolutePath(); s.enabled = true; s.playSound = true;
            CustomMenuMod.applyAndSave();
        }))).bounds(cx - 102, y + 62, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Kaldır"), b -> {
            CustomMenuMod.CONFIG.get(t).audioPath = ""; CustomMenuMod.applyAndSave(); rebuildWidgets();
        }).bounds(cx + 2, y + 62, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Önizle"), b -> minecraft.setScreen(new MediaPreviewScreen(this, t)))
                .bounds(cx - 75, y + 96, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Bitti"), b -> onClose())
                .bounds(cx - 75, Math.max(y + 140, height - 28), 150, 20).build());
    }

    private static String kindLabel(MediaKind k) {
        switch (k) { case IMAGE: return "fotoğraf"; case GIF: return "GIF"; case VIDEO: return "video"; case AUDIO: return "ses"; default: return "?"; }
    }
    private String describe(String path) {
        if (path.isEmpty()) return "(yok)";
        File f = new File(path);
        long n = f.length();
        String size = n < 1048576 ? (n / 1024) + " KB" : String.format(Locale.ROOT, "%.1f MB", n / 1048576.0);
        return font.plainSubstrByWidth(f.getName(), width - 160) + " (" + kindLabel(MediaKind.detect(f.getName())) + ", " + size + ")";
    }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 12, 0xFFFFFF);
        super.render(g, mx, my, pt);
        ScreenSettings s = CustomMenuMod.CONFIG.get(cur);
        int y = 56;
        g.drawCenteredString(font, Component.literal("Görsel / GIF / Video: " + describe(s.mediaPath)), width / 2, y + 4, 0xAAAAAA);
        g.drawCenteredString(font, Component.literal("Müzik / Ses: " + describe(s.audioPath)), width / 2, y + 50, 0xAAAAAA);
        if (!CustomMenuMod.CONFIG.enabled)
            g.drawCenteredString(font, Component.literal("Mod kapalı: ana ayarlardan Mod'u aç, yoksa medya görünmez."), width / 2, y + 122, 0xFF7777);
    }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
