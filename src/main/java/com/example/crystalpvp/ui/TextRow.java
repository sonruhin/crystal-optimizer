package com.example.crystalpvp.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** A row with a small text field on the right. Click it, type, Enter saves and Escape cancels. */
public final class TextRow extends Row {
    private final Supplier<String> get;
    private final Consumer<String> set;
    private final Consumer<TextRow> onStart;
    private final String hint;
    private final int maxLen;
    private final boolean masked;

    private boolean editing = false;
    private String buf = "";

    public TextRow(String name, String desc, String icon, String keywords, String hint, int maxLen,
                   boolean masked, Supplier<String> get, Consumer<String> set, Consumer<TextRow> onStart) {
        super(name, desc, icon, keywords);
        this.get = get; this.set = set; this.onStart = onStart;
        this.hint = hint == null ? "" : hint;
        this.maxLen = maxLen;
        this.masked = masked;
    }

    public boolean editing() { return editing; }

    public void startEdit() {
        editing = true;
        buf = get.get() == null ? "" : get.get();
        if (onStart != null) onStart.accept(this);
    }

    public void stopEdit(boolean save) {
        if (!editing) return;
        editing = false;
        if (save) set.accept(buf.trim());
    }

    private String shown() {
        if (!editing) {
            String v = get.get();
            if (v == null || v.isEmpty()) return hint;
            return masked ? "****" : v;
        }
        return masked ? "*".repeat(buf.length()) : buf;
    }

    private int[] fieldRect() {
        int w = Math.min(180, rw - 130);
        return new int[]{rx + rw - w - 10, ry + 10, w, 16};
    }

    @Override protected int reserveName(Font f) { return 10 + Math.min(180, rw - 130); }
    @Override protected int reserveDesc(Font f) { return 10 + Math.min(180, rw - 130); }

    @Override
    protected void renderControl(GuiGraphics g, Font font, int mx, int my, float dt) {
        int[] r = fieldRect();
        boolean hov = Gfx.in(mx, my, r[0], r[1], r[2], r[3]);
        Gfx.glow(g, r[0], r[1], r[2], r[3], 5, Gfx.ACCENT, editing ? 0.9f : hov ? 0.4f : 0f);
        Gfx.rrectBordered(g, r[0], r[1], r[2], r[3], 5, Gfx.TRACK,
                editing ? Gfx.ACCENT : Gfx.mix(Gfx.BORDER, Gfx.ACCENT, hov ? 0.5f : 0f));
        String s = shown();
        boolean placeholder = !editing && (get.get() == null || get.get().isEmpty());
        while (!s.isEmpty() && font.width(s) > r[2] - 10) s = s.substring(1);
        Gfx.text(g, font, s, r[0] + 5, r[1] + 4, placeholder ? Gfx.DIM : Gfx.TEXT);
        if (editing && (System.nanoTime() / 500_000_000L) % 2 == 0) {
            int cx = r[0] + 5 + font.width(s);
            g.fill(cx, r[1] + 3, cx + 1, r[1] + 13, Gfx.TEXT);
        }
    }

    /** Replaces the value with the clipboard text (right click the field, handy for a long token). */
    public void pasteFromClipboard() {
        String s = "";
        try { s = Minecraft.getInstance().keyboardHandler.getClipboard(); } catch (Exception ignored) {}
        if (s == null) return;
        s = s.trim().replaceAll("\\s+", "");
        if (s.isEmpty()) return;
        if (s.length() > maxLen) s = s.substring(0, maxLen);
        if (editing) buf = s;
        else set.accept(s);
        flash = 0.9f;
    }

    @Override
    public boolean click(double mx, double my) {
        if (!editing) startEdit();          // clicking the field again keeps what was typed
        flash = 0.8f;
        return true;
    }

    @Override
    public boolean scroll(double mx, double my, double dy, int step) { return false; }

    public boolean keyPressed(KeyEvent e) {
        if (!editing) return false;
        if (e.isEscape()) { stopEdit(false); return true; }
        if (e.isConfirmation()) { stopEdit(true); return true; }
        if (e.key() == 259 && !buf.isEmpty()) buf = buf.substring(0, buf.length() - 1); // backspace
        return true;
    }

    public boolean charTyped(CharacterEvent e) {
        if (!editing || !e.isAllowedChatCharacter() || buf.length() >= maxLen) return editing;
        buf += e.codepointAsString();
        return true;
    }
}
