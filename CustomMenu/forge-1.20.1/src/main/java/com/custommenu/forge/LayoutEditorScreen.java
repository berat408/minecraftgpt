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

/** Gerçek ana menü / ESC menüsünü gösterir. Tuşa dokun: seçilir; solda SİL, sağda büyüt/küçült kontrolleri çıkar.
 *  Sürükle: taşı. Alt çubuk: Kaydet / Sıfırla / İptal. (Düzenlerken menü tuşları çalışmaz.) */
public class LayoutEditorScreen extends Screen implements OwnScreen {
    private static final int B = 18, STEP_W = 6, STEP_H = 3;
    private final Screen parent;
    private final String kind; // "title" | "pause"
    private Screen target;
    private List<AbstractWidget> ws = new ArrayList<>();
    private String[] keys = new String[0];
    private int[][] orig = new int[0][];     // özgün {x, y, w, h}
    private boolean[] del = new boolean[0];
    private final Map<String, int[]> work;   // kayıtlı + düzenlenen {dx,dy,dw,dh,del}
    private int sel = -1;
    private boolean dragging;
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

    /** Gerçek ekranın kopyasını kurar; özgün değerleri kaydeder, kayıtlı düzeni uygular. */
    private void buildTarget() {
        sel = -1; dragging = false; error = ""; target = null;
        ws = new ArrayList<>(); keys = new String[0]; orig = new int[0][]; del = new boolean[0];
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
        del = new boolean[ws.size()];
        for (int i = 0; i < ws.size(); i++) {
            AbstractWidget w = ws.get(i);
            orig[i] = new int[]{w.getX(), w.getY(), w.getWidth(), w.getHeight()};
            int[] o = work.get(keys[i]);
            if (o == null) continue;
            del[i] = o[4] == 1;
            w.setWidth(LayoutStore.clampW(orig[i][2] + o[2], width));
            w.setHeight(LayoutStore.clampH(orig[i][3] + o[3]));
            w.setX(orig[i][0] + o[0]); w.setY(orig[i][1] + o[1]);
            fit(w);
        }
    }

    /** Şu anki değerleri belleğe al; pencere yeniden kurulsa kaybolmasın. */
    private void snapshot() {
        for (int i = 0; i < ws.size(); i++) {
            AbstractWidget w = ws.get(i);
            int[] e = {w.getX() - orig[i][0], w.getY() - orig[i][1], w.getWidth() - orig[i][2], w.getHeight() - orig[i][3], del[i] ? 1 : 0};
            boolean zero = true;
            for (int x : e) if (x != 0) zero = false;
            if (zero) work.remove(keys[i]); else work.put(keys[i], e);
        }
    }

    private void save() {
        if (target != null) {
            snapshot();
            LayoutStore.clear(kind);
            for (Map.Entry<String, int[]> e : new HashMap<>(work).entrySet()) LayoutStore.set(kind, e.getKey(), e.getValue());
            LayoutStore.save();
            CustomMenuMod.CONFIG.layoutEnabled = true;
            CustomMenuMod.CONFIG.save();
        }
        minecraft.setScreen(parent);
    }

    /** Ekran dışına taşmayı engelle. */
    private void fit(AbstractWidget w) {
        w.setX(Math.max(0, Math.min(Math.max(0, width - w.getWidth()), w.getX())));
        w.setY(Math.max(0, Math.min(Math.max(0, height - w.getHeight()), w.getY())));
    }
    private void move(AbstractWidget w, int dx, int dy) { w.setX(w.getX() + dx); w.setY(w.getY() + dy); fit(w); }
    private void resize(AbstractWidget w, int dw, int dh) {
        w.setWidth(LayoutStore.clampW(w.getWidth() + dw, width));
        w.setHeight(LayoutStore.clampH(w.getHeight() + dh));
        fit(w);
    }

    /** Seçili tuşun kontrol kutuları: 0 sil/geri getir (solda), 1 G+, 2 G-, 3 Y+, 4 Y- (sağda). */
    private int[][] controls() {
        if (sel < 0 || sel >= ws.size()) return new int[0][];
        AbstractWidget w = ws.get(sel);
        int x = w.getX(), y = w.getY(), ww = w.getWidth(), hh = w.getHeight();
        int dx = x - B - 3 >= 0 ? x - B - 3 : x + 2;
        int dy = Math.max(0, Math.min(height - B, y + (hh - B) / 2));
        int rx = Math.min(x + ww + 3, Math.max(0, width - 2 * B - 3));
        int ry = Math.max(0, Math.min(height - 2 * B - 3, y + hh / 2 - B - 1));
        return new int[][]{{dx, dy}, {rx, ry}, {rx + B + 3, ry}, {rx, ry + B + 3}, {rx + B + 3, ry + B + 3}};
    }
    private static final String[] LBL = {"X", "G+", "G-", "Y+", "Y-"};

    @Override public boolean mouseClicked(double mx, double my, int btn) {
        if (super.mouseClicked(mx, my, btn)) return true; // Kaydet / Sıfırla / İptal
        dragging = false; accX = 0; accY = 0;
        int[][] cs = controls();
        for (int i = 0; i < cs.length; i++) {
            if (mx >= cs[i][0] && mx < cs[i][0] + B && my >= cs[i][1] && my < cs[i][1] + B) {
                AbstractWidget w = ws.get(sel);
                if (i == 0) del[sel] = !del[sel];
                else if (i == 1) resize(w, STEP_W, 0);
                else if (i == 2) resize(w, -STEP_W, 0);
                else if (i == 3) resize(w, 0, STEP_H);
                else resize(w, 0, -STEP_H);
                snapshot();
                return true;
            }
        }
        int hit = -1;
        for (int i = ws.size() - 1; i >= 0; i--) {
            AbstractWidget w = ws.get(i);
            if (mx >= w.getX() && mx < w.getX() + w.getWidth() && my >= w.getY() && my < w.getY() + w.getHeight()) { hit = i; break; }
        }
        sel = hit;              // boşluğa dokununca seçim kalkar, kontroller kaybolur
        dragging = hit >= 0;
        return true;
    }
    @Override public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
        if (!dragging || sel < 0) return super.mouseDragged(mx, my, btn, dx, dy);
        accX += dx; accY += dy;
        int ix = (int) accX, iy = (int) accY;
        if (ix != 0 || iy != 0) { move(ws.get(sel), ix, iy); accX -= ix; accY -= iy; }
        return true;
    }
    @Override public boolean mouseReleased(double mx, double my, int btn) {
        if (dragging) { dragging = false; snapshot(); return true; }
        return super.mouseReleased(mx, my, btn);
    }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (sel >= 0) {
            int step = (mods & 1) != 0 ? 5 : 1; // Shift: 5 piksel
            int dx = key == 263 ? -step : key == 262 ? step : 0;
            int dy = key == 265 ? -step : key == 264 ? step : 0;
            if (dx != 0 || dy != 0) { move(ws.get(sel), dx, dy); snapshot(); return true; }
        }
        return super.keyPressed(key, scan, mods);
    }

    private void outline(GuiGraphics g, AbstractWidget w, int c) {
        int x = w.getX(), y = w.getY(), r = x + w.getWidth(), b = y + w.getHeight();
        g.fill(x, y, r, y + 1, c); g.fill(x, b - 1, r, b, c); g.fill(x, y, x + 1, b, c); g.fill(r - 1, y, r, b, c);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, 0xFF000000); // her karede ekranı temizle (eski kareler iz bırakmasın)
        if (target != null) target.render(g, mx, my, pt); else renderBackground(g);
        for (int i = 0; i < ws.size(); i++) {
            AbstractWidget w = ws.get(i);
            if (del[i]) { g.fill(w.getX(), w.getY(), w.getX() + w.getWidth(), w.getY() + w.getHeight(), 0xAAAA0000); outline(g, w, 0xFFFF4444); }
            else outline(g, w, i == sel ? 0xFFFFDD33 : 0x88FFFFFF);
        }
        int[][] cs = controls();
        for (int i = 0; i < cs.length; i++) {
            g.fill(cs[i][0], cs[i][1], cs[i][0] + B, cs[i][1] + B, 0xEE202020);
            g.fill(cs[i][0], cs[i][1], cs[i][0] + B, cs[i][1] + 1, 0xFFFFFFFF); g.fill(cs[i][0], cs[i][1] + B - 1, cs[i][0] + B, cs[i][1] + B, 0xFFFFFFFF);
            g.fill(cs[i][0], cs[i][1], cs[i][0] + 1, cs[i][1] + B, 0xFFFFFFFF); g.fill(cs[i][0] + B - 1, cs[i][1], cs[i][0] + B, cs[i][1] + B, 0xFFFFFFFF);
            String lbl = i == 0 && sel >= 0 && del[sel] ? "+" : LBL[i];
            g.drawCenteredString(font, Component.literal(lbl), cs[i][0] + B / 2, cs[i][1] + (B - 8) / 2, i == 0 ? 0xFF5555 : 0xFFFFFF);
        }
        g.drawCenteredString(font, Component.literal(error.isEmpty() ? "Tuşa dokun: seç. Sürükle: taşı. X sil, G genişlik, Y yükseklik." : error), width / 2, 6, 0xFFFFFF);
        super.render(g, mx, my, pt);
    }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
