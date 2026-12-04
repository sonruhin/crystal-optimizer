package com.example.crystalpvp.module;

import com.example.crystalpvp.PvpConfig;
import com.example.crystalpvp.ui.Gfx;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Zoomify-style zoom. GameRendererMixin divides the computed FOV by {@link #factor()}, which eases
 * towards the configured amount while zoom is active. Scroll changes the amount, the mouse moves
 * proportionally slower, cinematic camera and toggle mode are configurable.
 */
public final class ZoomModule {
    private ZoomModule() {}

    private static KeyMapping key;
    private static float current = 1f;
    private static long lastNs = 0L;
    private static boolean toggled = false;      // zoomToggle mode state
    private static boolean cinematicApplied = false;
    private static boolean savedCinematic = false;

    public static void setKey(KeyMapping k) { key = k; }
    public static boolean active() { return current > 1.01f; }

    /** Called every client tick: in toggle mode a key press flips zoom on/off. */
    public static void tick() {
        try {
            if (!PvpConfig.I.zoomEnabled || key == null) { toggled = false; return; }
            while (key.consumeClick()) toggled = !toggled;
        } catch (Exception ignored) {}
    }

    private static boolean zoomHeld() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null) return false;
        if (PvpConfig.I.zoomToggle) return toggled;
        return key != null && key.isDown();
    }

    /** 1/scale for the mouse while zoomed, like Zoomify's relative sensitivity. */
    public static float mouseFactor() {
        try {
            if (!PvpConfig.I.zoomEnabled || !PvpConfig.I.zoomSensitivity) return 1f;
        } catch (Exception ignored) { return 1f; }
        // Match Zoomify: sensitivity is divided by the same zoom divisor while active.
        return active() ? 1f / current : 1f;
    }

    public static float factor() {
        float target = 1f;
        boolean held = false;
        try {
            if (PvpConfig.I.zoomEnabled && zoomHeld()) {
                // 1..50 gives both zoom-out back to normal and much farther zoom-in, like Zoomify scroll steps.
                target = Gfx.clamp(PvpConfig.I.zoomAmount, 1, 50);
                held = true;
            }
        } catch (Exception ignored) {}

        long now = System.nanoTime();
        if (lastNs == 0L) { lastNs = now; return current; }
        float dt = Math.min(0.05f, (now - lastNs) / 1e9f);
        // getFov can be called more than once per frame; do not eat the frame time twice
        if (dt < 0.002f) return current;
        lastNs = now;

        float speed = 5f + Gfx.clamp(PvpConfig.I.zoomSpeed, 1, 10) * 2.5f;
        current += (target - current) * (1f - (float) Math.exp(-speed * dt));
        if (Math.abs(current - target) < 0.004f) current = target;

        applyCinematic(held);
        return current;
    }

    /** Cinematic (smooth) camera while zoomed; the player's own setting is restored on release. */
    private static void applyCinematic(boolean held) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.options == null) return;
            boolean want = held && PvpConfig.I.zoomCinematic;
            if (want && !cinematicApplied) {
                savedCinematic = mc.options.smoothCamera;
                mc.options.smoothCamera = true;
                cinematicApplied = true;
            } else if (!want && cinematicApplied) {
                mc.options.smoothCamera = savedCinematic;
                cinematicApplied = false;
            }
        } catch (Exception ignored) {}
    }

    /**
     * Mouse wheel while the zoom key is held changes the zoom amount, like Zoomify:
     * scroll up zooms further in, scroll down zooms back out. Returns true when consumed so the
     * hotbar doesn't move at the same time.
     */
    public static boolean onScroll(double vertical) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (!PvpConfig.I.zoomEnabled || mc.screen != null || !zoomHeld()) return false;
            if (vertical == 0) return false;
            int step = vertical > 0 ? 1 : -1;
            int next = Gfx.clamp(PvpConfig.I.zoomAmount + step, 1, 50);
            if (next != PvpConfig.I.zoomAmount) {
                PvpConfig.I.zoomAmount = next;
                PvpConfig.save();
            }
            return true; // consume wheel so it never moves the hotbar while zooming
        } catch (Exception ignored) {
            return false;
        }
    }
}
