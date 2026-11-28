package com.custommenu.forge;

import com.custommenu.core.CustomMenuConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Menü Düzenleyici: ana menü ve ESC menüsü tuşlarını düzenle, uygula, sıfırla. (Konumlar düzenleyicide 'Kaydet' ile saklanır.) */
public class LayoutMenuScreen extends Screen implements OwnScreen {
    private final Screen parent;
    public LayoutMenuScreen(Screen parent) { super(Component.literal("Menü Düzenleyici")); this.parent = parent; }

    private static String onOff(boolean b) { return b ? "Açık" : "Kapalı"; }

    @Override protected void init() {
        CustomMenuConfig c = CustomMenuMod.CONFIG;
        int w = 220, x = width / 2 - w / 2, y = 40, step = 24;
        addRenderableWidget(Button.builder(Component.literal("Ana menüyü düzenle"),
                b -> minecraft.setScreen(new LayoutEditorScreen(this, "title"))).bounds(x, y, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Pause menüsünü düzenle"),
                b -> minecraft.setScreen(new LayoutEditorScreen(this, "pause"))).bounds(x, y + step, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Kayıtlı yerleşimi uygula: " + onOff(c.layoutEnabled)), b -> {
            c.layoutEnabled = !c.layoutEnabled; c.save(); rebuildWidgets();
        }).bounds(x, y + step * 2, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Ana menü konumlarını sıfırla"), b -> {
            LayoutStore.clear("title"); LayoutStore.save();
        }).bounds(x, y + step * 3, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Pause konumlarını sıfırla"), b -> {
            LayoutStore.clear("pause"); LayoutStore.save();
        }).bounds(x, y + step * 4, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Hepsini varsayılana sıfırla"), b -> {
            LayoutStore.clear("title"); LayoutStore.clear("pause"); LayoutStore.save();
        }).bounds(x, y + step * 5, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Bitti"), b -> onClose())
                .bounds(width / 2 - 75, Math.max(y + step * 6 + 22, height - 28), 150, 20).build());
    }
    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 14, 0xFFFFFF);
        super.render(g, mx, my, pt);
        g.drawCenteredString(font, Component.literal("Düzenleyicide tuşu sürükle, Kaydet'e bas. Düzenlerken tuşlar çalışmaz."), width / 2, 40 + 24 * 6 + 4, 0x888888);
    }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
