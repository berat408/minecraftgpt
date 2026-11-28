package com.custommenu.forge;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Gerçek ana menü / ESC menüsünü gösterir; tuşları sürükleyip yerlerini değiştirir ve kaydeder. */
public class LayoutEditorScreen extends Screen implements OwnScreen {
    private final Screen parent;
    private final String kind; // "title" | "pause"
    private Screen target;
    private List<AbstractWidget> ws = new ArrayList<>();
    private String[] keys = new String[0];
    private int[][] orig = new int[0][];
    private final Map<String, int[]> work;
    private AbstractWidget sel;
    private double accX, accY;
    private String error = "";

    public LayoutEditorScreen(Screen parent, String kind) {
        super(Component.literal("Yerleşimi düzenle"));
        this.parent = parent; this.kind = kind;
        this.work = LayoutStore.forKind(kind);
    }

    @Override protected void init() {
        buildTarget();
        int bw = Math.min(100, (width - 20) / 3), y = height - 24, x0 = width / 2 - (bw * 3 + 8) / 2;
        addRenderableWidget(Button.builder(Component.literal("Kaydet"), b -> save()).bounds(x0, y, bw, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Sıfırla"), b -> { work.clear(); rebuildWidgets(); }).bounds(x0 + bw + 4, y, bw, 20).build());
        addRenderableWidget(Button.builder(Component.literal("İptal"), b -> onClose()).bounds(x0 + (bw + 4) * 2, y, bw, 20).build());
    }

    /** Gerçek ekranın bir kopyasını kurar; özgün konumları kaydeder, kayıtlı kaydırmaları uygular. */
    private void buildTarget() {
        sel = null; error = ""; target = null;
        ws = new ArrayList<>(); keys = new String[0]; orig = new int[0][];
        LayoutStore.suppress = true;
        try {
            Screen t = "title".equals(kind) ? new TitleScreen() : new PauseScreen(true);
            t.init(minecraft, width, height);
            target = t;
        } catch (Throwable ex) {
            CustomMenuMod.LOG.warn("CustomMenu: düzenlenecek ekran kurulamadı", ex);
            error = "Bu ekran şu an açılamadı (ESC menüsü oyunun içindeyken düzenlenir)";
        } finally { LayoutStore.suppress = false; }
        if (target == null) return;
        ws = LayoutStore.widgets(target);
        keys = LayoutStore.keys(ws);
        orig = new int[ws.size()][];
        for (int i = 0; i < ws.size(); i++) {
            AbstractWidget w = ws.get(i);
            orig[i] = new int[]{w.getX(), w.getY()};
            int[] o = work.get(keys[i]);
            if (o != null) { w.setX(orig[i][0] + o[0]); w.setY(orig[i][1] + o[1]); }
        }
    }

    /** Şu anki konumları (özgün konuma göre) belleğe al; pencere yeniden kurulsa kaybolmasın. */
    private void snapshot() {
        for (int i = 0; i < ws.size(); i++) {
            int dx = ws.get(i).getX() - orig[i][0], dy = ws.get(i).getY() - orig[i][1];
            if (dx == 0 && dy == 0) work.remove(keys[i]); else work.put(keys[i], new int[]{dx, dy});
        }
    }

    private void save() {
        if (target != null) {
            snapshot();
            LayoutStore.clear(kind);
            for (Map.Entry<String, int[]> e : new HashMap<>(work).entrySet()) LayoutStore.set(kind, e.getKey(), e.getValue()[0], e.getValue()[1]);
            LayoutStore.save();
            CustomMenuMod.CONFIG.layoutEnabled = true;
            CustomMenuMod.CONFIG.save();
        }
        minecraft.setScreen(parent);
    }

    private void move(AbstractWidget w, int dx, int dy) {
        w.setX(Math.max(0, Math.min(width - w.getWidth(), w.getX() + dx)));
        w.setY(Math.max(0, Math.min(height - w.getHeight(), w.getY() + dy)));
    }

    @Override public boolean mouseClicked(double mx, double my, int btn) {
        if (super.mouseClicked(mx, my, btn)) return true; // Kaydet / Sıfırla / İptal
        sel = null; accX = 0; accY = 0;
        for (int i = ws.size() - 1; i >= 0; i--) {
            AbstractWidget w = ws.get(i);
            if (mx >= w.getX() && mx < w.getX() + w.getWidth() && my >= w.getY() && my < w.getY() + w.getHeight()) { sel = w; break; }
        }
        return true;
    }
    @Override public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
        if (sel == null) return super.mouseDragged(mx, my, btn, dx, dy);
        accX += dx; accY += dy;
        int ix = (int) accX, iy = (int) accY;
        if (ix != 0 || iy != 0) { move(sel, ix, iy); accX -= ix; accY -= iy; }
        return true;
    }
    @Override public boolean mouseReleased(double mx, double my, int btn) {
        if (sel != null) { snapshot(); return true; }
        return super.mouseReleased(mx, my, btn);
    }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (sel != null) {
            int step = (mods & 1) != 0 ? 5 : 1; // Shift: 5 piksel
            int dx = key == 263 ? -step : key == 262 ? step : 0;
            int dy = key == 265 ? -step : key == 264 ? step : 0;
            if (dx != 0 || dy != 0) { move(sel, dx, dy); snapshot(); return true; }
        }
        return super.keyPressed(key, scan, mods);
    }

    private void outline(GuiGraphics g, AbstractWidget w, int c) {
        int x = w.getX(), y = w.getY(), r = x + w.getWidth(), b = y + w.getHeight();
        g.fill(x, y, r, y + 1, c); g.fill(x, b - 1, r, b, c); g.fill(x, y, x + 1, b, c); g.fill(r - 1, y, r, b, c);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        if (target != null) target.render(g, mx, my, pt); else renderBackground(g);
        for (AbstractWidget w : ws) outline(g, w, w == sel ? 0xFFFFDD33 : 0x88FFFFFF);
        g.drawCenteredString(font, Component.literal(error.isEmpty() ? "Tuşları sürükle (ok tuşlarıyla 1 piksel). Bitince Kaydet." : error), width / 2, 6, 0xFFFFFF);
        super.render(g, mx, my, pt);
    }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
