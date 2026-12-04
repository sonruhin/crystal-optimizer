package com.example.crystalpvp.ui;

import com.example.crystalpvp.Lang;
import com.example.crystalpvp.PvpConfig;
import com.example.crystalpvp.module.HudOverlay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Drag-and-drop HUD editor, opened from the HUD tab (not from a game keybind). Positions are saved
 * as fractions of the free screen space the moment an element is dropped.
 */
public final class HudLayoutScreen extends Screen {
    private final Screen parent;
    private int drag = -1;
    private int offX, offY;
    private int selected;
    private boolean scaleDragging;

    public HudLayoutScreen(Screen parent) {
        super(Component.literal("Crystal Optimizer - HUD"));
        this.parent = parent;
        Gfx.refreshTheme();
    }

    @Override public boolean isPauseScreen() { return false; }

    private int[] doneRect() { return new int[]{width / 2 + 6, height - 30, 68, 20}; }
    private int[] resetRect() { return new int[]{width / 2 - 74, height - 30, 72, 20}; }
    private int panelDX, panelDY; // 1.4.18: the size/colour panel can be dragged out of the way
    private static final int PANEL_W = 376, PANEL_H = 64;
    private boolean panelDrag;
    private int[] panelRect() {
        int w = Math.min(PANEL_W, width - 16);
        int x = Gfx.clamp(width / 2 - w / 2 + panelDX, 8, Math.max(8, width - w - 8));
        int y = Gfx.clamp(height - 96 + panelDY, 8, Math.max(8, height - PANEL_H - 12));
        return new int[]{x, y, w, PANEL_H};
    }
    private int[] scaleTrack() {
        int[] p = panelRect();
        return new int[]{p[0] + 86, p[1] + 14, p[2] - 190, 7};
    }
    private int[] swatchRect(int i) {
        int[] p = panelRect();
        int sw = 13, gap = 3;
        int total = HudOverlay.COLOR_PRESETS.length * (sw + gap) - gap;
        int x0 = p[0] + p[2] - total - 8;
        return new int[]{x0 + i * (sw + gap), p[1] + 36, sw, sw};
    }

    private void button(GuiGraphics g, int[] r, String label, int accent, int mx, int my) {
        boolean hov = Gfx.in(mx, my, r[0], r[1], r[2], r[3]);
        Gfx.glow(g, r[0], r[1], r[2], r[3], 6, accent, hov ? 0.9f : 0.35f);
        Gfx.rrectBordered(g, r[0], r[1], r[2], r[3], 6, Gfx.mix(Gfx.CARD, Gfx.CARD_HOVER, hov ? 1f : 0f),
                hov ? accent : Gfx.BORDER);
        Gfx.textCentered(g, this.font, label, r[0] + r[2] / 2, r[1] + 6, Gfx.TEXT);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        Gfx.refreshTheme();
        // No blur: just a subtle dark veil so the HUD stays visible (matches user request).
        g.fill(0, 0, width, height, Gfx.alpha(0xFF000000, 0.28f));

        String title = Lang.s("HUD LAYOUT");
        Gfx.textScaled(g, this.font, title, width / 2 - (int) (this.font.width(title) * 1.4f / 2), 12, 1.4f, Gfx.TEXT);
        String hint = Lang.s("Drag the movable elements where you want them");
        Gfx.textScaled(g, this.font, hint, width / 2 - (int) (this.font.width(hint) * 0.8f / 2), 30, 0.8f, Gfx.DIM);
        String hint2 = Lang.s("Right click = reset one element");
        Gfx.textScaled(g, this.font, hint2, width / 2 - (int) (this.font.width(hint2) * 0.62f / 2), 42, 0.62f, Gfx.DIM);

        for (int i = 0; i < HudOverlay.COUNT; i++) {
            int[] r = HudOverlay.rect(i, this.font, width, height);
            boolean shown = true;
            try { shown = PvpConfig.I.hudShow[i]; } catch (Exception ignored) {}
            int accent = i == selected ? Gfx.WARN : shown ? Gfx.ACCENT : Gfx.DIM;
            Gfx.glow(g, r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2, 5, accent, i == selected ? 1f : 0.7f);
            HudOverlay.draw(g, this.font, i, r[0], r[1], true);
            Gfx.rrectBordered(g, r[0] - 2, r[1] - 2, r[2] + 4, r[3] + 4, 5, 0x00000000, accent);
            Gfx.textScaled(g, this.font, Lang.s(HudOverlay.elementName(i)), r[0], r[1] - 9, 0.62f, accent);
        }

        renderPanel(g, mx, my);
        button(g, resetRect(), Lang.s("RESET"), Gfx.WARN, mx, my);
        button(g, doneRect(), Lang.s("Done"), Gfx.ACCENT, mx, my);
    }

    private void renderPanel(GuiGraphics g, int mx, int my) {
        int[] p = panelRect();
        Gfx.rrectBordered(g, p[0], p[1], p[2], p[3], 7, Gfx.alpha(Gfx.CARD, 0.92f), Gfx.BORDER);
        String nm = Lang.s(HudOverlay.elementName(selected));
        Gfx.textScaled(g, this.font, nm, p[0] + 8, p[1] + 5, 0.82f, Gfx.TEXT);
        Gfx.textScaled(g, this.font, Lang.s("Drag to move"), p[0] + p[2] - 58, p[1] + 6, 0.58f, Gfx.DIM);

        int[] t = scaleTrack();
        int val = HudOverlay.elemScale(selected);
        Gfx.textScaled(g, this.font, Lang.s("Size") + " " + val + "%", p[0] + 8, p[1] + 22, 0.64f, Gfx.DIM);
        Gfx.rrect(g, t[0], t[1], t[2], t[3], 4, Gfx.TRACK);
        float f = (val - 50) / 150f;
        int fw = Math.max(0, Math.round(t[2] * f));
        if (fw > 0) Gfx.rrect(g, t[0], t[1], fw, t[3], 4, Gfx.mix(Gfx.ACCENT2, Gfx.ACCENT, f));
        int kx = t[0] + fw - 3;
        Gfx.glow(g, kx, t[1] - 3, 7, 13, 3, Gfx.ACCENT, 0.6f);
        Gfx.rrectBordered(g, kx, t[1] - 3, 7, 13, 3, 0xFFFFFFFF, Gfx.ACCENT);

        Gfx.textScaled(g, this.font, Lang.s("Colour"), p[0] + 8, p[1] + 38, 0.64f, Gfx.DIM);
        int current = PvpConfig.I.hudElementColor[selected];
        for (int i = 0; i < HudOverlay.COLOR_PRESETS.length; i++) {
            int[] r = swatchRect(i);
            int paletteIndex = HudOverlay.COLOR_PRESETS[i];
            boolean sel = current == paletteIndex;
            boolean hov = Gfx.in(mx, my, r[0], r[1], r[2], r[3]);
            int c = paletteIndex == 0 ? Gfx.ACCENT : HudOverlay.colorFromIndex(paletteIndex);
            Gfx.rrectBordered(g, r[0] - (sel ? 1 : 0), r[1] - (sel ? 1 : 0), r[2] + (sel ? 2 : 0), r[3] + (sel ? 2 : 0),
                    4, c, sel ? Gfx.TEXT : hov ? Gfx.ACCENT : Gfx.BORDER);
            if (paletteIndex == 0) Gfx.textScaled(g, this.font, "T", r[0] + 4, r[1] + 3, 0.62f, 0xFF000000);
        }
    }

    private void resetAllPositions() {
        float[] x = new float[HudOverlay.COUNT], y = new float[HudOverlay.COUNT];
        for (int i = 0; i < HudOverlay.COUNT; i++) {
            float[] d = HudOverlay.defaultPos(i);
            x[i] = d[0];
            y[i] = d[1];
        }
        PvpConfig.I.hudX = x;
        PvpConfig.I.hudY = y;
        PvpConfig.save();
    }

    private void resetElement(int i) {
        float[] d = HudOverlay.defaultPos(i);
        PvpConfig.I.hudX[i] = d[0];
        PvpConfig.I.hudY[i] = d[1];
        PvpConfig.I.hudElementScale[i] = 100;
        if (i == HudOverlay.CROSSHAIR) {
            java.util.Arrays.fill(PvpConfig.I.crosshairColor, 0);
        } else {
            PvpConfig.I.hudElementColor[i] = 0;
        }
        PvpConfig.save();
    }

    private void setScale(double mouseX) {
        int[] t = scaleTrack();
        float f = Gfx.clamp((float) ((mouseX - t[0]) / t[2]), 0f, 1f);
        PvpConfig.I.hudElementScale[selected] = Gfx.clamp(Math.round(50 + f * 150), 50, 200);
        PvpConfig.save();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        double mx = e.x(), my = e.y();
        if (Gfx.in(mx, my, doneRect()[0], doneRect()[1], doneRect()[2], doneRect()[3])) {
            onClose();
            return true;
        }
        int[] rr = resetRect();
        if (Gfx.in(mx, my, rr[0], rr[1], rr[2], rr[3])) {
            resetAllPositions();
            return true;
        }
        int[] p = panelRect();
        if (e.button() == 0 && Gfx.in(mx, my, p[0], p[1], p[2], 18)) {
            panelDrag = true;
            offX = (int) mx - p[0];
            offY = (int) my - p[1];
            return true;
        }
        int[] p = panelRect();
        if (e.button() == 0 && Gfx.in(mx, my, p[0], p[1], p[2], 18)) {
            panelDrag = true;
            offX = (int) mx - p[0];
            offY = (int) my - p[1];
            return true;
        }
        int[] t = scaleTrack();
        if (e.button() == 0 && Gfx.in(mx, my, t[0] - 4, t[1] - 6, t[2] + 8, t[3] + 12)) {
            scaleDragging = true;
            setScale(mx);
            return true;
        }
        for (int i = 0; i < HudOverlay.COLOR_PRESETS.length; i++) {
            int[] r = swatchRect(i);
            if (e.button() == 0 && Gfx.in(mx, my, r[0] - 2, r[1] - 2, r[2] + 4, r[3] + 4)) {
                PvpConfig.I.hudElementColor[selected] = HudOverlay.COLOR_PRESETS[i];
                PvpConfig.save();
                return true;
            }
        }
        for (int i = 0; i < HudOverlay.COUNT; i++) {
            int[] r = HudOverlay.rect(i, this.font, width, height);
            if (Gfx.in(mx, my, r[0], r[1], r[2], r[3])) {
                selected = i;
                if (e.button() == 1) {
                    resetElement(i);
                    return true;
                }
                drag = i;
                offX = (int) mx - r[0];
                offY = (int) my - r[1];
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (scaleDragging) { setScale(e.x()); return true; }
        if (panelDrag) {
            panelDX = (int) e.x() - offX - (width / 2 - Math.min(PANEL_W, width - 16) / 2);
            panelDY = (int) e.y() - offY - (height - 96);
            panelRect(); // clamping happens inside panelRect via Gfx.clamp on display
            return true;
        }
        if (drag < 0) return false;
        int[] r = HudOverlay.rect(drag, this.font, width, height);
        int w = r[2], h = r[3];
        float fx = (float) (e.x() - offX) / Math.max(1, width - w);
        float fy = (float) (e.y() - offY) / Math.max(1, height - h);
        PvpConfig.I.hudX[drag] = Gfx.clamp(fx, 0f, 1f);
        PvpConfig.I.hudY[drag] = Gfx.clamp(fy, 0f, 1f);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        boolean was = drag >= 0 || scaleDragging || panelDrag;
        drag = -1;
        scaleDragging = false;
        panelDrag = false;
        if (was) PvpConfig.save();
        return was;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.isEscape()) { onClose(); return true; }
        return super.keyPressed(e);
    }

    @Override
    public void onClose() {
        PvpConfig.save();
        this.minecraft.setScreen(parent);
    }
}
