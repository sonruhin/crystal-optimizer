package com.example.crystalpvp.ui;

import com.example.crystalpvp.Lang;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** A setting row that cycles through a fixed list of named values (click or scroll). */
public final class CycleRow extends Row {
    private final IntSupplier get;
    private final IntConsumer set;
    private final String[] labels;
    private final int def;

    public CycleRow(String name, String desc, String icon, String keywords,
                    int def, String[] labels, IntSupplier get, IntConsumer set) {
        super(name, desc, icon, keywords);
        this.def = def;
        this.labels = labels;
        this.get = get;
        this.set = set;
    }

    private String label(int v) {
        return v >= 0 && v < labels.length ? Lang.s(labels[v]) : String.valueOf(v);
    }

    @Override protected int reserveName(Font f) { return 90; }
    @Override protected int reserveDesc(Font f) { return 90; }

    @Override
    protected void renderControl(GuiGraphics g, Font font, int mx, int my, float dt) {
        String s = label(get.getAsInt());
        int w = Math.max(46, font.width(s) + 14), h = 14;
        int x = rx + rw - w - 36, y = ry + 12;
        Gfx.glow(g, x, y, w, h, 7, Gfx.ACCENT, 0.35f + hover * 0.5f);
        Gfx.rrectBordered(g, x, y, w, h, 7, Gfx.mix(0xFF202A29, Gfx.CARD_HOVER, hover),
                Gfx.mix(Gfx.BORDER, Gfx.ACCENT, Math.max(hover * 0.7f, flash)));
        Gfx.textScaled(g, font, s, x + (w - font.width(s)) / 2, y + 3, 1f, Gfx.TEXT);

        boolean resetHover = Gfx.in(mx, my, rx + rw - 22, ry + 4, 16, 16);
        Gfx.icon(g, "reset", rx + rw - 22, ry + 4, 16, get.getAsInt() == def ? 0.25f : (resetHover ? 1f : 0.7f));
    }

    @Override
    public boolean click(double mx, double my) {
        if (Gfx.in(mx, my, rx + rw - 22, ry + 4, 16, 16)) {
            if (get.getAsInt() != def) { set.accept(def); flash = 1f; }
            return true;
        }
        set.accept((get.getAsInt() + 1) % labels.length);
        flash = 0.6f;
        return true;
    }

    @Override
    public boolean scroll(double mx, double my, double dy, int step) {
        // No wheel value change: click the row (or its reset icon) instead. This keeps settings
        // like "HUD Background" from changing while the user is only scrolling the list.
        return false;
    }
}
