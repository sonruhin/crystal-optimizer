package com.example.crystalpvp.ui;

import com.example.crystalpvp.Lang;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** One setting row inside the menu. Position is set by the screen every frame (scroll aware). */
public abstract class Row {
    public static final int H = 44;

    public final String name, desc, icon, keywords;
    /** Height of this row including the 4px gap below it. */
    public final int h;
    protected int rx, ry, rw;
    protected float hover = 0f, flash = 0f;
    private long hoverStartedNs;

    protected Row(String name, String desc, String icon, String keywords) { this(name, desc, icon, keywords, H); }

    protected Row(String name, String desc, String icon, String keywords, int h) {
        this.h = h;
        this.name = name; this.desc = desc; this.icon = icon; this.keywords = keywords == null ? "" : keywords;
    }

    public boolean matches(String query) {
        if (query.isEmpty()) return true;
        String hay = (name + " " + desc + " " + keywords).toLowerCase();
        for (String tok : query.toLowerCase().split("\\s+")) if (!tok.isEmpty() && !hay.contains(tok)) return false;
        return true;
    }

    /** Space the control on the right needs, so the name / description never run under it. */
    protected int reserveName(Font font) { return 0; }
    protected int reserveDesc(Font font) { return 0; }

    /** Shortens text with "..." so it fits in maxPx pixels at the given scale. */
    protected static String fit(Font font, String s, int maxPx, float scale) {
        if (s == null || s.isEmpty() || maxPx <= 4) return "";
        if (font.width(s) * scale <= maxPx) return s;
        int room = (int) (maxPx / scale) - font.width("...");
        String t = s;
        while (t.length() > 1 && font.width(t) > room) t = t.substring(0, t.length() - 1);
        return t + "...";
    }

    public final void render(GuiGraphics g, Font font, int x, int y, int w, int mx, int my, boolean listHovered, float dt) {
        rx = x; ry = y; rw = w;
        boolean hov = listHovered && Gfx.in(mx, my, x, y, w, h - 4);
        if (hov && hoverStartedNs == 0L) hoverStartedNs = System.nanoTime();
        else if (!hov) hoverStartedNs = 0L;
        hover = Gfx.approach(hover, hov ? 1f : 0f, dt, 14f);
        flash = Gfx.approach(flash, 0f, dt, 5f);
        int bg = Gfx.mix(Gfx.CARD, Gfx.CARD_HOVER, hover);
        Gfx.glow(g, x, y, w, h - 4, 6, Gfx.ACCENT, hover * 0.9f + flash);
        Gfx.rrectBordered(g, x, y, w, h - 4, 6, bg, Gfx.mix(Gfx.BORDER, Gfx.ACCENT, Math.max(hover * 0.7f, flash)));
        Gfx.icon(g, icon, x + 8, y + 6, 16, 1f);
        drawLabel(g, font, Lang.s(name), x + 30, y + 5, rw - 36 - reserveName(font), 1f, Gfx.TEXT, hov);
        drawLabel(g, font, Lang.s(desc), x + 30, y + 16, rw - 36 - reserveDesc(font), 0.75f, Gfx.DIM, hov);
        renderControl(g, font, mx, my, dt);
    }

    private void drawLabel(GuiGraphics g, Font font, String text, int x, int y, int maxWidth,
                           float scale, int color, boolean hovered) {
        int width = Math.max(0, maxWidth);
        if (!hovered || hoverStartedNs == 0L || font.width(text) * scale <= width) {
            Gfx.textScaled(g, font, fit(font, text, width, scale), x, y, scale, color);
            return;
        }

        long elapsed = System.nanoTime() - hoverStartedNs - 550_000_000L;
        float overflow = Math.max(0f, font.width(text) * scale - width);
        float offset = Math.min(overflow, Math.max(0L, elapsed) / 1_000_000_000f * 18f);
        g.enableScissor(x, y, x + width, y + 10);
        Gfx.textScaled(g, font, text, x - Math.round(offset), y, scale, color);
        g.disableScissor();
    }

    protected abstract void renderControl(GuiGraphics g, Font font, int mx, int my, float dt);

    public boolean click(double mx, double my) { return false; }
    public boolean drag(double mx, double my) { return false; }
    public void release() {}
    /** @param step 1 normally, larger when Shift/Ctrl is held */
    public boolean scroll(double mx, double my, double dy, int step) { return false; }
    /** A file was dropped onto the window while the mouse was over this row. */
    public boolean onFileDrop(String storedFileName) { return false; }
    public boolean isOver(double mx, double my) { return Gfx.in(mx, my, rx, ry, rw, h - 4); }
}
