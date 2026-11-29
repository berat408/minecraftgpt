package com.custommenu.forge;

import com.custommenu.core.CustomMenuConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Cihaz Performansı: hepsi kullanıcı kontrolünde; hiçbiri kendiliğinden kalite düşürmez. */
public class PerformanceScreen extends Screen implements OwnScreen {
    private final Screen parent;
    public PerformanceScreen(Screen parent) { super(Component.literal("Cihaz Performansı")); this.parent = parent; }

    private static String onOff(boolean b) { return b ? "Açık" : "Kapalı"; }
    private static final String[] Q = {"Yüksek", "Orta", "Düşük"};

    @Override protected void init() {
        CustomMenuConfig c = CustomMenuMod.CONFIG;
        int w = 220, x = width / 2 - w / 2, y = 40, step = 26;
        addRenderableWidget(Button.builder(Component.literal("Düşük donanım optimizasyonu: " + onOff(c.lowEnd)), b -> {
            c.lowEnd = !c.lowEnd; CustomMenuMod.applyAndSave(); rebuildWidgets();
        }).bounds(x, y, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Video kalitesi: " + Q[c.videoQuality]), b -> {
            c.videoQuality = (c.videoQuality + 1) % 3; CustomMenuMod.applyAndSave(); rebuildWidgets();
        }).bounds(x, y + step, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Video oynatma optimizasyonu: " + onOff(c.videoOpt)), b -> {
            c.videoOpt = !c.videoOpt; CustomMenuMod.applyAndSave(); rebuildWidgets();
        }).bounds(x, y + step * 2, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Ses-görüntü senkronu: " + onOff(c.avSync)), b -> {
            c.avSync = !c.avSync; CustomMenuMod.applyAndSave(); rebuildWidgets();
        }).bounds(x, y + step * 3, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Bitti"), b -> onClose())
                .bounds(width / 2 - 75, Math.max(y + step * 4 + 40, height - 28), 150, 20).build());
    }
    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 14, 0xFFFFFF);
        super.render(g, mx, my, pt);
        int y = 40 + 26 * 4 + 4;
        g.drawCenteredString(font, Component.literal("Hepsi sizin kontrolünüzde; kalite kendiliğinden düşmez."), width / 2, y, 0x888888);
        g.drawCenteredString(font, Component.literal("Kalite: Yüksek = orijinal, Orta = %75, Düşük = %50 boyut."), width / 2, y + 12, 0x888888);
        g.drawCenteredString(font, Component.literal("Optimizasyonlar: kare sınırı 30, hızlı yetişme; düşük donanım: GIF/resim sınırları, geç başlama."), width / 2, y + 24, 0x888888);
    }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
