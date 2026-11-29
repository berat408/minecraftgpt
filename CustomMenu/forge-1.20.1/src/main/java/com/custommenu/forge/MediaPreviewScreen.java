package com.custommenu.forge;

import com.custommenu.core.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Bir ekranın medyasını (görsel/GIF/video + ses) tam ekran önizler. Ekranın açık/kapalı ayarından bağımsızdır. */
public class MediaPreviewScreen extends Screen { // OwnScreen DEĞİL: girişte medya oturumu baştan başlasın
    private final Screen parent;
    private final ScreenSettings p = new ScreenSettings();

    public MediaPreviewScreen(Screen parent, ScreenType type) {
        super(Component.literal("Önizleme"));
        this.parent = parent;
        ScreenSettings s = CustomMenuMod.CONFIG.get(type);
        p.enabled = true; p.showMedia = true; p.playSound = true;
        p.loop = s.loop; p.useVideoAudio = s.useVideoAudio; p.mediaPath = s.mediaPath; p.audioPath = s.audioPath;
        p.volume = s.volume; p.fit = s.fit; p.posX = s.posX; p.posY = s.posY;
    }

    ScreenSettings settings() { return p; }
    String audioSource() {
        boolean vid = p.useVideoAudio && !p.mediaPath.isEmpty() && MediaKind.detect(p.mediaPath) == MediaKind.VIDEO;
        return vid ? p.mediaPath : p.audioPath;
    }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, 0xFF000000);
        if (!p.mediaPath.isEmpty() && CustomMenuMod.prepareFor(p, p.loop)) CustomMenuMod.drawMedia(g, p, width, height);
        else if (p.mediaPath.isEmpty()) g.drawCenteredString(font, Component.literal("Bu ekran için görsel/video seçilmemiş"), width / 2, height / 2, 0xAAAAAA);
        g.drawCenteredString(font, Component.literal("Kapatmak için dokun"), width / 2, height - 14, 0x99FFFFFF);
        String st = CustomMenuMod.mediaStatus;
        if (st.contains("hata") || st.contains("desteklenm") || st.contains("yok")) g.drawCenteredString(font, Component.literal(font.plainSubstrByWidth(st, width - 20)), width / 2, height / 2 + 14, 0xFF7777);
    }
    @Override public boolean mouseClicked(double x, double y, int b) { onClose(); return true; }
    @Override public boolean keyPressed(int k, int s, int m) { onClose(); return true; }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { AudioPlayer.stop(); minecraft.setScreen(parent); }
}
