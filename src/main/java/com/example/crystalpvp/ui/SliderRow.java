package com.example.crystalpvp.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;

/**
 * Value slider. Click/drag with the mouse or hover and use the mouse wheel (like the FOV slider).
 * Has its own reset button.
 */
public final class SliderRow extends Row {
    private final int min, max, def;
    private final IntSupplier get;
    private final IntConsumer set;
    private final IntFunction<String> fmt;
    private boolean dragging = false;
    private float shown = -1f;

    public SliderRow(String name, String desc, String icon, String keywords,
                     int min, int max, int def, IntSupplier get, IntConsumer set, IntFunction<String> fmt) {
        super(name, desc, icon, keywords);
        this.min = min; this.max = max; this.def = def; this.get = get; this.set = set; this.fmt = fmt;
    }

    private int trackX() { return rx + 30; }
    private int trackW() { return rw - 30 - 14; }
    private int trackY() { return ry + 29; }

    @Override
    protected void renderControl(GuiGraphics g, Font font, int mx, int my, float dt) {
        int v = get.getAsInt();
        float frac = (v - min) / (float) (max - min);
        if (shown < 0f) shown = frac;
        shown = Gfx.approach(shown, frac, dt, 22f);

        // value + reset
        String vs = fmt.apply(v);
        Gfx.text(g, font, vs, rx + rw - 30 - font.width(vs), ry + 5, v == def ? Gfx.TEXT : Gfx.ACCENT);
        boolean resetHover = Gfx.in(mx, my, rx + rw - 22, ry + 4, 16, 16);
        Gfx.icon(g, "reset", rx + rw - 22, ry + 4, 16, v == def ? 0.25f : (resetHover ? 1f : 0.7f));

        // track
        int tx = trackX(), tw = trackW(), ty = trackY();
        Gfx.rrect(g, tx, ty, tw, 6, 3, Gfx.TRACK);
        int fw = Math.max(0, Math.round(tw * shown));
        if (fw > 0) Gfx.rrect(g, tx, ty, fw, 6, 3, Gfx.mix(Gfx.ACCENT2, Gfx.ACCENT, shown));
        int kx = tx + fw - 3;
        float kg = Math.max(hover * 0.8f, dragging ? 1f : 0f);
        Gfx.glow(g, kx, ty - 3, 6, 12, 3, Gfx.ACCENT, kg);
        Gfx.rrectBordered(g, kx, ty - 3, 6, 12, 3, 0xFFFFFFFF, Gfx.ACCENT);
    }

    private void setFromMouse(double mx) {
        float f = Gfx.clamp((float) ((mx - trackX()) / trackW()), 0f, 1f);
        apply(Math.round(min + f * (max - min)));
    }

    private void apply(int v) {
        v = Gfx.clamp(v, min, max);
        if (v != get.getAsInt()) set.accept(v);
    }

    @Override
    public boolean click(double mx, double my) {
        if (Gfx.in(mx, my, rx + rw - 22, ry + 4, 16, 16)) {
            if (get.getAsInt() != def) { set.accept(def); flash = 1f; }
            return true;
        }
        if (Gfx.in(mx, my, trackX() - 5, trackY() - 6, trackW() + 10, 18)) {
            dragging = true;
            setFromMouse(mx);
            return true;
        }
        return false;
    }

    @Override public boolean drag(double mx, double my) { if (dragging) { setFromMouse(mx); return true; } return false; }
    @Override public void release() { dragging = false; }

    @Override
    public boolean scroll(double mx, double my, double dy, int step) {
        if (dy == 0) return false;
        // only the track zone reacts to the wheel; elsewhere on the row the wheel scrolls the list
        if (!Gfx.in(mx, my, trackX() - 5, ry + 22, trackW() + 10, h - 4 - 22)) return false;
        apply(get.getAsInt() + (dy > 0 ? step : -step));
        return true;
    }
}
