package com.example.crystalpvp.ui;

import com.example.crystalpvp.Lang;
import com.example.crystalpvp.PvpConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Full-screen "inspect" mode opened from the small square button above the right inspector panel.
 *
 * <p>The player model animates from the panel into the middle of the screen, rotates on its own,
 * and can be dragged to spin. The hotbar and inventory items are shown as floating "virtual" items
 * with a slow bob and tilt, so the whole thing feels like a 3D showcase instead of a flat list.</p>
 */
public final class InspectScreen extends Screen {
    private final Screen parent;
    private final int sx, sy, sw, sh;

    private long openNs, prevNs;
    private float yaw = 25f;
    private boolean dragging = false;
    private double lastX = 0;

    public InspectScreen(Screen parent, int sx, int sy, int sw, int sh) {
        super(Component.literal("Crystal Optimizer - Inspect"));
        this.parent = parent;
        this.sx = sx;
        this.sy = sy;
        this.sw = Math.max(1, sw);
        this.sh = Math.max(1, sh);
        this.openNs = System.nanoTime();
        this.prevNs = this.openNs;
    }

    @Override public boolean isPauseScreen() { return false; }

    private int[] closeRect() { return new int[]{width - 34, 12, 22, 22}; }

    private static float ease(float t) {
        t = Gfx.clamp(t, 0f, 1f);
        float u = 1f - t;
        return 1f - u * u * u;
    }

    private static int lerp(int a, int b, float t) { return Math.round(a + (b - a) * t); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        Gfx.refreshTheme();
        Minecraft mc = Minecraft.getInstance();
        Font f = this.font;
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - prevNs) / 1e9f);
        prevNs = now;
        float p = ease((now - openNs) / 420_000_000f);

        g.fill(0, 0, width, height, Gfx.alpha(0xFF000000, 0.84f * p));

        // title
        String title = Lang.s("PLAYER INSPECT");
        Gfx.textScaled(g, f, title, width / 2 - (int) (f.width(title) * 1.5f / 2), 14, 1.5f,
                Gfx.alpha(Gfx.TEXT, p));
        String hint = Lang.s("Drag to rotate  |  Esc to close");
        Gfx.textScaled(g, f, hint, width / 2 - (int) (f.width(hint) * 0.8f / 2), 36, 0.8f,
                Gfx.alpha(Gfx.DIM, p));

        // close button
        int[] cr = closeRect();
        boolean ch = Gfx.in(mx, my, cr[0], cr[1], cr[2], cr[3]);
        Gfx.glow(g, cr[0], cr[1], cr[2], cr[3], 5, Gfx.BAD, ch ? 0.9f : 0.35f);
        Gfx.rrectBordered(g, cr[0], cr[1], cr[2], cr[3], 6, Gfx.mix(Gfx.CARD, Gfx.CARD_HOVER, ch ? 1f : 0f),
                Gfx.mix(Gfx.BORDER, Gfx.BAD, ch ? 1f : 0f));
        g.fill(cr[0] + 6, cr[1] + 6, cr[0] + 16, cr[1] + 8, Gfx.TEXT);
        g.fill(cr[0] + 8, cr[1] + 6, cr[0] + 10, cr[1] + 16, Gfx.TEXT);

        LocalPlayer player = mc.player;
        if (player == null) {
            String s = Lang.s("Join a world to inspect");
            Gfx.textScaled(g, f, s, width / 2 - (int) (f.width(s) * 1.0f / 2), height / 2, 1.0f, Gfx.DIM);
            return;
        }

        // target centre rect for the model, then animate from the panel rect into it
        int th = Math.max(150, Math.min(height - 190, Math.round(height * 0.52f)));
        int tw = Math.round(th * 0.62f);
        int tcx = width / 2;
        int tcy = Math.round(height * 0.40f);
        int tx = tcx - tw / 2, ty = tcy - th / 2;
        int x = lerp(sx, tx, p), y = lerp(sy, ty, p);
        int w = Math.max(1, lerp(sw, tw, p)), h = Math.max(1, lerp(sh, th, p));

        // pedestal glow
        Gfx.glow(g, x + w / 4, y + h / 3, w / 2, h / 2, (int) (18 * p), Gfx.ACCENT, (0.55f + 0.15f * pulse(now)) * p);

        if (!dragging) yaw += dt * 22f;
        PlayerModelPanel.drawModelAt(g, player, x, y, w, h, 100, yaw);

        // totals next to the model
        g.nextStratum();                                  // keep the text and items above the deferred 3D model
        if (p > 0.6f) {
            int armor = player.getArmorValue();
            String stats = Lang.s("Armor") + " " + armor + "/20";
            Gfx.textScaled(g, f, stats, width / 2 - (int) (f.width(stats) * 0.9f / 2),
                    ty + th + 4, 0.9f, Gfx.alpha(Gfx.TEXT, (p - 0.6f) / 0.4f));
        }

        // virtual item shelves
        drawShelves(g, f, player, now, dt, p);
    }

    private static float pulse(long now) {
        return 0.5f + 0.5f * (float) Math.sin(now / 1e9 * 2.2);
    }

    private void drawShelves(GuiGraphics g, Font f, LocalPlayer player, long now, float dt, float p) {
        float rise = (p - 0.35f) / 0.65f;
        if (rise <= 0f) return;
        rise = Gfx.clamp(rise, 0f, 1f);
        float time = (now - openNs) / 1e9f;

        int hs = Gfx.clamp(width / 26, 20, 30);
        int gap = Math.max(3, hs / 6);
        int hotW = 9 * hs + 8 * gap;
        int hx = width / 2 - hotW / 2;
        int hy = height - hs - 26 - Math.round((1f - rise) * 24);

        // inventory 3x9 grid above the hotbar
        int iy = hy - 3 * (hs + gap) - 14;
        int ix = hx;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int idx = 9 + row * 9 + col;              // main inventory slots 9..35
                int cx = ix + col * (hs + gap) + hs / 2;
                int cy = iy + row * (hs + gap) + hs / 2;
                drawSlot(g, f, player.getInventory().getItem(idx), cx, cy, hs, idx, time, rise, false);
            }
        }

        for (int col = 0; col < 9; col++) {               // hotbar slots 0..8
            int cx = hx + col * (hs + gap) + hs / 2;
            int cy = hy + hs / 2;
            boolean sel = col == player.getInventory().getSelectedSlot();
            drawSlot(g, f, player.getInventory().getItem(col), cx, cy, hs, col, time, rise, sel);
        }
    }

    private void drawSlot(GuiGraphics g, Font f, ItemStack st, int cx, int cy, int size, int index,
                          float time, float rise, boolean selected) {
        int frame = selected ? Gfx.ACCENT : Gfx.alpha(Gfx.BORDER, rise * 0.9f);
        if (selected) Gfx.glow(g, cx - size / 2 - 2, cy - size / 2 - 2, size + 4, size + 4, 5,
                Gfx.ACCENT, 0.8f * rise);
        Gfx.rrectBordered(g, cx - size / 2, cy - size / 2, size, size, 4,
                Gfx.alpha(Gfx.TRACK, rise * 0.55f), frame);

        if (st == null || st.isEmpty()) return;

        float bob = (float) Math.sin(time * 1.7 + index * 0.6) * 2.4f * rise;
        float tilt = (float) Math.sin(time * 0.9 + index * 0.45) * 0.16f * rise;
        float sc = (size * 0.78f) / 16f;
        g.pose().pushMatrix();
        g.pose().translate(cx, cy + bob);
        g.pose().rotate(tilt);
        g.pose().scale(sc, sc);
        g.renderItem(st, -8, -8);
        g.pose().popMatrix();

        // soft reflection under the floating item
        Gfx.rrect(g, cx - size / 3, cy + size / 2 + 1, (size * 2) / 3, 2, 1,
                Gfx.alpha(Gfx.ACCENT, 0.28f * rise));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        double mx = e.x(), my = e.y();
        int[] cr = closeRect();
        if (Gfx.in(mx, my, cr[0], cr[1], cr[2], cr[3])) { onClose(); return true; }
        if (e.button() == 0) {
            dragging = true;
            lastX = mx;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (!dragging) return false;
        yaw += (float) (e.x() - lastX) * 1.4f;
        lastX = e.x();
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        boolean was = dragging;
        dragging = false;
        return was;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        return true;                                     // never scroll the game behind the showcase
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.isEscape()) { onClose(); return true; }
        return super.keyPressed(e);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
