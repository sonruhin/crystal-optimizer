package com.example.crystalpvp.module;

import com.example.crystalpvp.Lang;
import com.example.crystalpvp.PvpConfig;
import com.example.crystalpvp.ui.Gfx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Totem warning HUD below the crosshair:
 * - "No totems left!" (or custom text) for 2.2s after popping your last totem.
 * - "Totem not in offhand" whenever you have totems in inventory but not in offhand.
 */
public final class WarningHud {
    private WarningHud() {}

    public static final String[] STYLE_NAMES = {"Icon + text", "Icon", "Text"};
    public static final String[] TEXT_MODE_NAMES = {"Default", "Custom"};

    private static final String[] ALERT_FILL = {
            ".....X.....",
            "....XXX....",
            "....XXX....",
            "...XXXXX...",
            "...XXXXX...",
            "..XXXXXXX..",
            "..XXXXXXX..",
            ".XXXXXXXXX.",
            "XXXXXXXXXXX"
    };
    private static final String[] ALERT_MARK = {
            "...........",
            "...........",
            ".....X.....",
            ".....X.....",
            ".....X.....",
            ".....X.....",
            "...........",
            ".....X.....",
            "..........."
    };

    private static final int TEXT_COLOR = 0xFFFF5B5B;
    private static final int OFFHAND_COLOR = 0xFFFFB02E;
    private static final int ICON_MARK_COLOR = 0xFF2A1A00;
    private static final long CHECK_DELAY_MS = 250L;
    private static final long SHOW_MS = 2200L;
    private static final long FADE_IN_MS = 120L;
    private static final long FADE_OUT_MS = 600L;
    private static final long SCAN_INTERVAL_MS = 100L;

    private static long pendingCheckAt = 0L;
    private static long shownAt = 0L;
    private static long lastScanAt = 0L;
    private static int cachedTotems = 0;
    private static boolean cachedOffhandTotem = true;

    public static void onOwnTotemPop() {
        pendingCheckAt = System.currentTimeMillis() + CHECK_DELAY_MS;
    }

    public static void render(GuiGraphics g, Font f, int sw, int sh) {
        RefillTracker.update();
        TotemInspect.renderAura(g, sw, sh);

        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.options == null || mc.options.hideGui) return;
        if (!TotemLogic.enabled()) return;
        if (!HudOverlay.totemElementVisible()) return;

        boolean lastWarn = PvpConfig.I.lastTotemWarning;
        boolean offWarn = PvpConfig.I.totemWarnMissing;
        if (!lastWarn && !offWarn) {
            pendingCheckAt = 0L;
            shownAt = 0L;
            return;
        }

        long now = System.currentTimeMillis();
        if (now - lastScanAt >= SCAN_INTERVAL_MS || (pendingCheckAt > 0L && now >= pendingCheckAt)) {
            scan(mc.player);
            lastScanAt = now;
        }
        if (pendingCheckAt > 0L && now >= pendingCheckAt) {
            pendingCheckAt = 0L;
            if (lastWarn && cachedTotems == 0) shownAt = now;
        }

        int style = PvpConfig.I.totemWarningStyle;
        // same box the HUD editor uses, so the live position matches the editor preview
        int[] r = HudOverlay.rect(HudOverlay.TOTEM, f, sw, sh);
        int cx = r[0] + r[2] / 2;
        int cy = r[1];

        if (lastWarn && shownAt > 0L) {
            long age = now - shownAt;
            if (age >= SHOW_MS) {
                shownAt = 0L;
            } else {
                draw(g, f, cx, cy, mainText(), TEXT_COLOR, fade(age), style, 1f);
                return;
            }
        }
        if (offWarn && cachedTotems > 0 && !cachedOffhandTotem) {
            draw(g, f, cx, cy, Lang.s("Totem not in offhand"), OFFHAND_COLOR, 0.90f, style, 1f);
            return;
        }
        // Fallback: if all-player pop alarm is active from Crystal Optimizer's Modules toggle
        if (TotemAlarm.visible() && !TotemAlarm.isOwn()) {
            draw(g, f, cx, cy, Lang.s("TOTEM"), OFFHAND_COLOR, 0.85f, style, 1f);
        }
    }

    public static void renderAt(GuiGraphics g, Font f, int x, int y, int w, int h,
                                float scale, int color, boolean force) {
        if (!force) return;
        int cy = y + Math.max(0, (h - contentHeight(scale)) / 2);
        draw(g, f, x + w / 2, cy, mainText(), color, 1f, PvpConfig.I.totemWarningStyle, scale);
    }

    /** Scale the warning icon + text are drawn at for a given HUD element scale. */
    public static float drawScale(float elementScale) {
        return Math.max(0.5f, Math.min(2f, PvpConfig.I.totemWarningScale / 100f * elementScale));
    }

    /** Drawn width of the warning (icon and/or text), used for the HUD editor box. */
    public static int contentWidth(Font f, float elementScale) {
        float s = drawScale(elementScale);
        int textW = f == null ? 60 : f.width(mainText());
        return Math.round(Math.max(ALERT_FILL[0].length(), textW) * s);
    }

    /** Drawn height of the warning (icon and/or text), used for the HUD editor box. */
    public static int contentHeight(float elementScale) {
        float s = drawScale(elementScale);
        boolean showIcon = PvpConfig.I.totemWarningStyle != 2;
        boolean showText = PvpConfig.I.totemWarningStyle != 1;
        int local = (showIcon ? ALERT_FILL.length + 2 : 0) + (showText ? 9 : 0);
        return Math.max(1, Math.round(local * s));
    }

    private static String mainText() {
        if (PvpConfig.I.totemWarningTextMode == 1) {
            String custom = PvpConfig.I.customWarningText;
            if (custom != null && !custom.isEmpty()) return custom;
        }
        return Lang.s("No totems left!");
    }

    private static void draw(GuiGraphics g, Font f, int cx, int y, String text, int color, float alpha, int style,
                             float elementScale) {
        boolean showIcon = style != 2;
        boolean showText = style != 1;
        float scale = drawScale(elementScale);
        int selectedColor = PvpConfig.I.totemWarningColor;
        int iconColor = selectedColor == 0 ? OFFHAND_COLOR : HudOverlay.colorFromIndex(selectedColor);
        int textColor = selectedColor == 0 ? color : HudOverlay.colorFromIndex(selectedColor);

        g.pose().pushMatrix();
        g.pose().translate(Math.round(cx - ALERT_FILL[0].length() * scale / 2f), Math.round(y));
        g.pose().scale(scale, scale);
        float opa = alpha * iconOpacity();
        if (showIcon) {
            pixels(g, ALERT_FILL, 0, 0, withAlpha(iconColor, opa));
            pixels(g, ALERT_MARK, 0, 0, withAlpha(ICON_MARK_COLOR, opa));
        }
        if (showText) {
            int textY = showIcon ? ALERT_FILL.length + 2 : 0;
            int textX = Math.round(ALERT_FILL[0].length() / 2f - f.width(text) / 2f);
            g.drawString(f, text, textX, textY, withAlpha(textColor, opa), true);
        }
        g.pose().popMatrix();
    }

    /** Opacity the warning icon and text are drawn with, from the crosshair icon opacity setting. */
    private static float iconOpacity() {
        try { return Gfx.clamp(PvpConfig.I.crosshairIconOpacity, 30, 100) / 100f; } catch (Exception e) { return 0.85f; }
    }

    private static void pixels(GuiGraphics g, String[] rows, int x, int y, int argb) {
        if ((argb >>> 24) == 0) return;
        for (int r = 0; r < rows.length; r++) {
            String line = rows[r];
            for (int c = 0; c < line.length(); c++) {
                if (line.charAt(c) == 'X') g.fill(x + c, y + r, x + c + 1, y + r + 1, argb);
            }
        }
    }

    private static int withAlpha(int argb, float a) {
        int al = Math.max(0, Math.min(255, Math.round(((argb >>> 24) & 255) * Math.max(0f, Math.min(1f, a)))));
        return (al << 24) | (argb & 0xFFFFFF);
    }

    private static float fade(long age) {
        if (age < FADE_IN_MS) return age / (float) FADE_IN_MS;
        long rem = SHOW_MS - age;
        if (rem < FADE_OUT_MS) return rem / (float) FADE_OUT_MS;
        return 1.0f;
    }

    private static void scan(LocalPlayer p) {
        Inventory inv = p.getInventory();
        int count = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.getItem() == Items.TOTEM_OF_UNDYING) count += st.getCount();
        }
        boolean off = p.getOffhandItem().getItem() == Items.TOTEM_OF_UNDYING;
        if (off && count == 0) count = p.getOffhandItem().getCount();
        cachedTotems = count;
        cachedOffhandTotem = off;
    }
}
