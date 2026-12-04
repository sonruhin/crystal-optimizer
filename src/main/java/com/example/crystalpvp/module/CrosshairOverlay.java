package com.example.crystalpvp.module;

import com.example.crystalpvp.PvpConfig;
import com.example.crystalpvp.ui.Gfx;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Pixel-grid indicators and default HUD-space offsets matching Crosshair Addons. */
public final class CrosshairOverlay {
    private static final int GRID = 15;
    private static final int ENTITY = 0, ELYTRA = 1, ROCKET = 2, HITMARKER = 3, SHIELD = 4, SHIELD_BREAK = 5;

    private static final int[][] ENTITY_PIXELS = points(
            4,4, 5,4, 9,4, 10,4, 4,5, 10,5, 4,9, 10,9, 4,10, 5,10, 9,10, 10,10);
    private static final int[][] ELYTRA_PIXELS = points(
            1,4, 1,5, 1,6, 1,7, 2,3, 2,8, 2,9, 3,3, 3,10, 3,11, 4,2, 4,11,
            5,2, 5,10, 6,2, 6,3, 6,4, 6,5, 6,6, 6,7, 6,8, 6,9, 7,2, 7,3,
            8,2, 8,3, 8,4, 8,5, 8,6, 8,7, 8,8, 8,9, 9,2, 9,10, 10,2, 10,11,
            11,3, 11,10, 11,11, 12,3, 12,8, 12,9, 13,4, 13,5, 13,6, 13,7);
    private static final int[][] ROCKET_PIXELS = points(
            12,5, 2,6, 3,6, 4,6, 5,6, 6,6, 7,6, 8,6, 9,6, 10,6, 11,6, 12,6, 13,6,
            1,7, 2,7, 3,7, 4,7, 5,7, 6,7, 7,7, 8,7, 9,7, 10,7, 11,7, 12,7, 13,7,
            1,8, 12,8, 2,9, 2,10);
    private static final int[][] HITMARKER_PIXELS = points(
            3,3, 11,3, 4,4, 10,4, 5,5, 9,5, 5,9, 9,9, 4,10, 10,10, 3,11, 11,11);
    private static final int[][] SHIELD_PIXELS = points(
            4,5, 5,5, 6,5, 7,5, 8,5, 9,5, 10,5, 4,6, 10,6, 4,7, 10,7, 4,8, 10,8,
            4,9, 10,9, 4,10, 10,10, 5,11, 9,11, 6,12, 7,12, 8,12);
    private static final int[][][] SHIELD_BREAK_FRAMES = {
            points(4,5, 5,5, 6,5, 7,5, 8,5, 9,5, 10,5, 4,6, 10,6, 4,7, 10,7,
                    4,8, 10,8, 4,9, 10,9, 4,10, 10,10, 5,11, 9,11, 6,12, 7,12, 8,12),
            points(3,5, 4,5, 5,5, 9,5, 10,5, 11,5, 3,6, 11,6, 3,7, 11,7,
                    3,8, 11,8, 3,9, 11,9, 3,10, 11,10, 4,11, 10,11, 5,12, 6,12, 8,12, 9,12),
            points(2,5, 3,5, 4,5, 10,5, 11,5, 12,5, 2,6, 12,6, 2,7, 12,7, 2,8, 12,8, 2,9, 12,9,
                    2,10, 12,10, 3,11, 11,11, 4,12, 10,12),
            points(1,5, 3,5, 11,5, 13,5, 1,7, 13,7, 1,9, 13,9, 1,10, 13,10, 2,11, 12,11, 4,12, 10,12),
            points(2,5, 12,5, 0,7, 14,7, 0,9, 14,9, 1,11, 13,11, 2,12, 12,12)
    };

    private static final int[][][] ICONS = {
            ENTITY_PIXELS, ELYTRA_PIXELS, ROCKET_PIXELS, HITMARKER_PIXELS, SHIELD_PIXELS, SHIELD_PIXELS
    };
    private static final float[] DEFAULT_Y = {0f, 11f, 19f, 0f, 8.5f, 8.5f};
    private static int hitmarkerTicks;
    private static int shieldBreakTicks;
    private static int pendingShieldTicks;
    private static int pendingShieldTarget = -1;
    private static boolean rocketVisible;
    private static float rocketProgress;

    private CrosshairOverlay() {}

    private static int[][] points(int... xy) {
        int[][] result = new int[xy.length / 2][2];
        for (int i = 0; i < result.length; i++) {
            result[i][0] = xy[i * 2];
            result[i][1] = xy[i * 2 + 1];
        }
        return result;
    }

    public static void onClick(int button) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.screen != null || mc.hitResult == null || button != 0) return;

        if (PvpConfig.I.crosshairHitmarkerEnabled && PvpConfig.I.crosshairHitmarkerOnAttack
                && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity) triggerHitmarker();
        if (PvpConfig.I.crosshairShieldBreakEnabled && mc.hitResult instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity living && living.isBlocking()) {
            // Arm the break watch only when a shield break is actually possible (axe in hand),
            // and only while the crosshair is on that blocking target. This avoids a false
            // "shield break" when the target just lowers the shield or the cursor leaves them.
            boolean axeInHand = mc.player.getMainHandItem().getItem() instanceof AxeItem;
            if (axeInHand) {
                pendingShieldTarget = living.getId();
                pendingShieldTicks = 20; // ~1s window for the server to disable the shield
            }
        }
    }

    public static void onArrowHit() {
        if (PvpConfig.I.crosshairHitmarkerEnabled) triggerHitmarker();
    }

    private static void triggerHitmarker() {
        hitmarkerTicks = PvpConfig.I.crosshairHitmarkerStopOnAnimationEnd
                ? 11 : PvpConfig.I.crosshairHitmarkerDuration;
    }

    public static void tick(Minecraft mc) {
        rocketVisible = false;
        if (hitmarkerTicks > 0) hitmarkerTicks--;
        if (shieldBreakTicks > 0) shieldBreakTicks--;
        if (mc == null || mc.player == null || mc.level == null) {
            pendingShieldTarget = -1;
            pendingShieldTicks = 0;
            return;
        }
        if (pendingShieldTicks > 0) {
            pendingShieldTicks--;
            Entity target = mc.level.getEntity(pendingShieldTarget);
            if (!(target instanceof LivingEntity living)) {
                pendingShieldTarget = -1;
                pendingShieldTicks = 0;
                return;
            }
            boolean stillBlocking = living.isBlocking();
            boolean stillAiming = mc.hitResult instanceof EntityHitResult hit && hit.getEntity() == living;
            boolean axeInHand = mc.player.getMainHandItem().getItem() instanceof AxeItem;
            if (!stillBlocking) {
                // Fire ONLY when the shield actually broke/was disabled by an axe hit while still aiming.
                // If the player simply lowered the shield or the crosshair left the target, do nothing.
                if (stillAiming && axeInHand && shieldItemGone(living)) {
                    shieldBreakTicks = PvpConfig.I.crosshairShieldBreakStopOnAnimationEnd
                            ? 20 : PvpConfig.I.crosshairShieldBreakDuration;
                }
                pendingShieldTarget = -1;
                pendingShieldTicks = 0;
            } else if (pendingShieldTicks == 0 || !stillAiming) {
                // Timed out, or cursor left the blocking target: never treat that as a break.
                pendingShieldTarget = -1;
                pendingShieldTicks = 0;
            }
        }
    }

    /** Shield item is actually gone/broken (not just lowered). */
    private static boolean shieldItemGone(LivingEntity living) {
        ItemStack off = living.getOffhandItem();
        return off == null || off.isEmpty() || off.getItem() != Items.SHIELD
                || (off.getMaxDamage() > 0 && off.getDamageValue() >= off.getMaxDamage() - 1);
    }

    /** Called by the firework-rocket mixin while the player is attached to a boosting rocket. */
    public static void onFireworkTick(int life, int flightDuration, LivingEntity attachedTo) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || attachedTo != mc.player
                || !PvpConfig.I.crosshairRocketEnabled) return;
        if (PvpConfig.I.crosshairRocketHideWithoutElytra
                && !mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) return;
        float lifetime = 10f * (1 + Math.max(0, flightDuration)) + 5.5f;
        rocketVisible = true;
        rocketProgress = Gfx.clamp((lifetime - life) / lifetime, 0f, 1f);
    }

    public static void render(GuiGraphics g, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.options == null || mc.options.hideGui
                || mc.screen != null || !PvpConfig.I.crosshairEnabled) return;
        if (!PvpConfig.I.crosshairThirdPerson && !mc.options.getCameraType().isFirstPerson()) return;
        renderAt(g, screenWidth / 2, screenHeight / 2, false);
    }

    /** Used by the restored HUD editor for its live preview, including while a screen is open. */
    public static void renderAt(GuiGraphics g, int centerX, int centerY, boolean force) {
        renderAt(g, centerX, centerY, force, 1f);
    }

    public static void renderAt(GuiGraphics g, int centerX, int centerY, boolean force, float elementScale) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.options == null
                || (!force && (mc.screen != null || !PvpConfig.I.crosshairEnabled))) return;
        if (!force && !PvpConfig.I.crosshairThirdPerson && !mc.options.getCameraType().isFirstPerson()) return;
        // offsets always apply, also in the editor preview, so what you see is what the game draws
        centerX = Math.round(centerX + offsetX());
        centerY = Math.round(centerY + offsetY());

        boolean[] active = activeIndicators(mc);

        float scale = Math.max(0.5f, PvpConfig.I.crosshairScale / 100f * elementScale);
        int[][][] shapes = ICONS;
        for (int i = 0; i < active.length; i++) {
            if (!active[i]) continue;
            int[][] pixels = i == SHIELD_BREAK
                    ? SHIELD_BREAK_FRAMES[Math.min(SHIELD_BREAK_FRAMES.length - 1, (20 - shieldBreakTicks) / 4)]
                    : shapes[i];
            int selected = PvpConfig.I.crosshairColor != null && i < PvpConfig.I.crosshairColor.length
                    ? PvpConfig.I.crosshairColor[i] : 8;
            int color = selected > 0 ? HudOverlay.colorFromIndex(selected)
                    : Gfx.ACCENT;
            drawGrid(g, pixels, centerX, Math.round(centerY + DEFAULT_Y[i]), scale, color,
                    PvpConfig.I.crosshairInvert, i == ROCKET ? rocketProgress : 1f);
        }
    }

    private static boolean[] activeIndicators(Minecraft mc) {
        Entity target = mc.crosshairPickEntity;
        boolean[] active = new boolean[ICONS.length];
        if (target != null && PvpConfig.I.crosshairEntityEnabled) {
            String type = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).getPath();
            active[ENTITY] = PvpConfig.I.crosshairEntityShowAll
                    || containsEntityType(PvpConfig.I.crosshairEntityTypes, type);
        }
        active[ELYTRA] = PvpConfig.I.crosshairElytraEnabled
                && mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
        active[ROCKET] = PvpConfig.I.crosshairRocketEnabled && rocketVisible;
        active[HITMARKER] = PvpConfig.I.crosshairHitmarkerEnabled && hitmarkerTicks > 0;
        active[SHIELD] = PvpConfig.I.crosshairShieldEnabled && target instanceof Player player && player.isBlocking();
        active[SHIELD_BREAK] = PvpConfig.I.crosshairShieldBreakEnabled && shieldBreakTicks > 0;
        return active;
    }

    public static int movedAttackIndicatorY(int screenWidth, int screenHeight, int vanillaY) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.options == null || mc.options.hideGui || mc.screen != null
                || !PvpConfig.I.crosshairEnabled
                || (!PvpConfig.I.crosshairThirdPerson && !mc.options.getCameraType().isFirstPerson())) return -1;

        boolean[] active = activeIndicators(mc);
        int left = screenWidth / 2 - 8;
        int top = vanillaY;
        int originalY = top;
        float scale = Math.max(0.5f,
                PvpConfig.I.crosshairScale / 100f * HudOverlay.scaleMul(HudOverlay.CROSSHAIR));
        int size = Math.round(scale * GRID);
        // follow the crosshair element's saved position, not the raw screen centre
        int[] cr = HudOverlay.rect(HudOverlay.CROSSHAIR, mc.font, screenWidth, screenHeight);
        int centerX = Math.round(cr[0] + cr[2] / 2f + offsetX());
        int centerY = Math.round(cr[1] + cr[3] / 2f + offsetY());
        for (int i = 0; i < ICONS.length; i++) {
            if (!active[i]) continue;
            int iconLeft = Math.round(centerX - GRID * scale / 2f);
            int iconTop = Math.round(centerY + DEFAULT_Y[i]
                    - GRID * scale / 2f);
            int iconRight = iconLeft + size;
            int iconBottom = iconTop + size;
            if (iconLeft < left + 16 && iconRight > left && iconTop < top + 16 && iconBottom > top) {
                int candidateY = iconBottom + PvpConfig.I.crosshairGap;
                if (candidateY > top) top = candidateY;
            }
        }
        return top == originalY ? -1 : top;
    }

    private static void drawGrid(GuiGraphics g, int[][] pixels, int centerX, int centerY, float scale,
                                 int color, boolean invert, float progress) {
        float left = centerX - GRID * scale / 2f;
        float top = centerY - GRID * scale / 2f;
        int minX = GRID, maxX = -1;
        for (int[] pixel : pixels) {
            minX = Math.min(minX, pixel[0]);
            maxX = Math.max(maxX, pixel[0]);
        }
        int throughX = progress >= 1f ? maxX : minX + Math.max(1, (int) Math.ceil((maxX - minX + 1) * progress)) - 1;
        g.pose().pushMatrix();
        // Floor, not round: vanilla blits its 15px crosshair at (guiSize - 15) / 2 with integer
        // truncation, so an exact half-pixel centre has to land on the same pixel as the vanilla
        // crosshair instead of one pixel past it.
        g.pose().translate((int) Math.floor(left), (int) Math.floor(top));
        g.pose().scale(scale, scale);
        float opa;
        try { opa = Gfx.clamp(PvpConfig.I.crosshairIconOpacity, 30, 100) / 100f; } catch (Exception e) { opa = 0.85f; }
        if (invert) {
            // Environment Blend (same as Crosshair Addons): every lit cell is drawn white with the
            // GUI_INVERT pipeline, so the pixel becomes the inverse of whatever is behind it.
            for (int[] p : pixels) {
                if (p[0] <= throughX) {
                    g.fill(RenderPipelines.GUI_INVERT, p[0], p[1], p[0] + 1, p[1] + 1, 0xFFFFFFFF);
                }
            }
        } else {
            for (int[] p : pixels) {
                if (p[0] <= throughX) g.fill(p[0], p[1], p[0] + 1, p[1] + 1, ((Math.round((color >>> 24) * opa) << 24) | (color & 0xFFFFFF)));
            }
        }
        g.pose().popMatrix();
    }

    private static boolean containsEntityType(String configured, String type) {
        if (configured == null || configured.isBlank()) return false;
        for (String entry : configured.split("[, ]+")) {
            if (entry.equals(type) || entry.equals("minecraft:" + type)) return true;
        }
        return false;
    }

    /**
     * Same math as Crosshair Addons' CrosshairCenter: vanilla draws its 15px crosshair at
     * {@code (guiSize - 15) / 2} whole GUI units, which can sit up to a GUI pixel away from the
     * real window centre that the camera and raycast use. Work out that shift, snapped to whole
     * screen pixels so an inverted icon stays crisp, then add the player's own nudge.
     */
    private static float offsetX() {
        return windowCenterOffset(true) + configOffset(true);
    }

    private static float offsetY() {
        return windowCenterOffset(false) + configOffset(false);
    }

    private static float windowCenterOffset(boolean horizontal) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.getWindow() == null) return 0f;
            var window = mc.getWindow();
            int screenPixels = horizontal ? window.getWidth() : window.getHeight();
            int guiSize = horizontal ? window.getGuiScaledWidth() : window.getGuiScaledHeight();
            double guiScale = window.getGuiScale();
            if (guiScale <= 0.0) return 0f;
            double vanillaStart = (guiSize - GRID) / 2 * guiScale;
            double centeredStart = (screenPixels - GRID * guiScale) / 2.0;
            return (float) (Math.round(centeredStart - vanillaStart) / guiScale);
        } catch (Exception e) {
            return 0f;
        }
    }

    private static int configOffset(boolean horizontal) {
        try {
            return Gfx.clamp(horizontal ? PvpConfig.I.crosshairOffsetX : PvpConfig.I.crosshairOffsetY, -10, 10);
        } catch (Exception e) {
            return 0;
        }
    }
}
