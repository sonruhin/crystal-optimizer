package com.example.crystalpvp.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.function.Supplier;

/** A row whose right side is a button: pressing anywhere on the row runs an action. */
public final class ActionRow extends Row {
    private final Supplier<String> label;
    private final Runnable run;
    private final int accent;

    public ActionRow(String name, String desc, String icon, String keywords, String label, Runnable run) {
        this(name, desc, icon, keywords, () -> label, run, 0);
    }

    public ActionRow(String name, String desc, String icon, String keywords,
                     Supplier<String> label, Runnable run, int accent) {
        super(name, desc, icon, keywords);
        this.label = label;
        this.run = run;
        this.accent = accent;
    }

    private int col() { return accent == 0 ? Gfx.ACCENT : accent; }

    @Override protected int reserveName(Font f) { return 24 + Math.max(44, f.width(label.get()) + 16); }
    @Override protected int reserveDesc(Font f) { return 24 + Math.max(44, f.width(label.get()) + 16); }

    @Override
    protected void renderControl(GuiGraphics g, Font font, int mx, int my, float dt) {
        String s = label.get();
        int w = Math.max(44, font.width(s) + 16), h = 16;
        int x = rx + rw - w - 8, y = ry + 10;
        float hov = Gfx.in(mx, my, x, y, w, h) ? 1f : 0f;
        int accent = col();
        Gfx.glow(g, x, y, w, h, 6, accent, 0.4f + hov * 0.8f + flash);
        Gfx.rrectBordered(g, x, y, w, h, 8, Gfx.mix(Gfx.CARD_HOVER, accent, 0.25f), Gfx.mix(accent, 0xFFFFFFFF, hov * 0.35f));
        Gfx.textCentered(g, font, s, x + w / 2, y + 4, Gfx.TEXT);
    }

    @Override
    public boolean click(double mx, double my) {
        run.run();
        flash = 1f;
        return true;
    }

    @Override
    public boolean scroll(double mx, double my, double dy, int step) { return false; }
}
