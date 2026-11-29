package com.custommenu.forge;

import com.custommenu.core.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Ana ayar sayfası: mod aç/kapat, 4 ekranın ayar sayfaları, kısayol tuşu ve buton yerleşimi. */
public class CustomMenuScreen extends Screen implements OwnScreen {
    private final Screen parent;
    public CustomMenuScreen(Screen parent) { super(Component.literal("Custom Menu")); this.parent = parent; }

    private static String onOff(boolean b) { return b ? "Açık" : "Kapalı"; }

    @Override protected void init() {
        CustomMenuConfig c = CustomMenuMod.CONFIG;
        int w = 160, gap = 6, lx = width / 2 - w - gap / 2, rx = width / 2 + gap / 2, y0 = 36, step = 24;

        addRenderableWidget(Button.builder(Component.literal("Mod: " + onOff(c.enabled)), b -> {
            c.enabled = !c.enabled; CustomMenuMod.applyAndSave(); rebuildWidgets();
        }).bounds(lx, y0, w, 20).build());
        String[] names = {"Intro ekranı", "Ana menü", "ESC menüsü", "Bitiş / kredi"};
        for (ScreenType t : ScreenType.values()) {
            ScreenSettings s = c.get(t);
            addRenderableWidget(Button.builder(Component.literal(names[t.ordinal()] + ": " + onOff(s.enabled)),
                    b -> minecraft.setScreen(new ScreenSettingsScreen(this, t))).bounds(lx, y0 + step * (1 + t.ordinal()), w, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Varsayılana sıfırla"), b -> {
            c.reset(); CustomMenuMod.applyAndSave(); rebuildWidgets();
        }).bounds(lx, y0 + step * 5, w, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Kısayol tuşu: " + onOff(c.showShortcut)), b -> {
            c.showShortcut = !c.showShortcut; c.save(); rebuildWidgets();
        }).bounds(rx, y0, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Medya Ayarları"),
                b -> minecraft.setScreen(new MediaSettingsScreen(this))).bounds(rx, y0 + step, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Menü Düzenleyici"),
                b -> minecraft.setScreen(new LayoutMenuScreen(this))).bounds(rx, y0 + step * 2, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cihaz Performansı"),
                b -> minecraft.setScreen(new PerformanceScreen(this))).bounds(rx, y0 + step * 3, w, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Bitti"), b -> onClose())
                .bounds(width / 2 - 75, Math.max(y0 + step * 6 + 14, height - 28), 150, 20).build());
    }
    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 14, 0xFFFFFF);
        g.drawCenteredString(font, Component.literal("sürüm 1.5.0 (medya + düzenleyici)"), width / 2, 25, 0x777777);
        g.drawCenteredString(font, Component.literal("Kısayol kapalıyken ayarlar: Seçenekler ekranı, sol üst"), width / 2, 36 + 24 * 6 - 6, 0x888888);
        super.render(g, mx, my, pt);
    }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
