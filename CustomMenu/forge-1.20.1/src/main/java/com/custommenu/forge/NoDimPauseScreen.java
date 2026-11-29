package com.custommenu.forge;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;

/** ESC menüsü, arka planı karartmadan. Sadece 'Arka planı karart' kapalıyken kullanılır. */
public class NoDimPauseScreen extends PauseScreen {
    public NoDimPauseScreen(boolean showPauseMenu) { super(showPauseMenu); }
    @Override public void renderBackground(GuiGraphics g) { /* karartma yok */ }
}
