package com.example.crystalpvp.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class ToggleRow extends Row {
    private final BooleanSupplier get;
    private final Consumer<Boolean> set;
    private final boolean def;
    private float knob = -1f;

    public ToggleRow(String name, String desc, String icon, String keywords,
                     boolean def, BooleanSupplier get, Consumer<Boolean> set) {
        super(name, desc, icon, keywords);
        this.def = def; this.get = get; this.set = set;
    }

    @Override protected int reserveName(Font f) { return 76 + f.width("OFF"); }
    @Override protected int reserveDesc(Font f) { return 76 + f.width("OFF"); }

    @Override
    protected void renderControl(GuiGraphics g, Font font, int mx, int my, float dt) {
        boolean on = get.getAsBoolean();
        if (knob < 0f) knob = on ? 1f : 0f;
        knob = Gfx.approach(knob, on ? 1f : 0f, dt, 18f);
        int w = 30, h = 14, x = rx + rw - w - 36, y = ry + 12;
        int col = Gfx.mix(0xFF202A29, Gfx.ACCENT2, knob);
        Gfx.glow(g, x, y, w, h, 7, Gfx.ACCENT, knob * (0.5f + hover * 0.5f));
        Gfx.rrectBordered(g, x, y, w, h, 7, col, Gfx.mix(Gfx.BORDER, Gfx.ACCENT, knob));
        int kx = x + 2 + Math.round((w - 14) * knob);
        Gfx.rrect(g, kx, y + 2, 10, 10, 5, 0xFFFFFFFF);
        String s = on ? "ON" : "OFF";
        Gfx.text(g, font, s, x - font.width(s) - 6, y + 3, on ? Gfx.GOOD : Gfx.DIM);

        boolean resetHover = Gfx.in(mx, my, rx + rw - 22, ry + 4, 16, 16);
        Gfx.icon(g, "reset", rx + rw - 22, ry + 4, 16, on == def ? 0.25f : (resetHover ? 1f : 0.7f));
    }

    @Override
    public boolean click(double mx, double my) {
        if (Gfx.in(mx, my, rx + rw - 22, ry + 4, 16, 16)) {
            if (get.getAsBoolean() != def) { set.accept(def); flash = 1f; }
            return true;
        }
        set.accept(!get.getAsBoolean());
        flash = 0.6f;
        return true;
    }

    @Override
    public boolean scroll(double mx, double my, double dy, int step) { return false; }
}
