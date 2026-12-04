package com.example.crystalpvp.ui;

import com.example.crystalpvp.PvpConfig;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/** Small drawing toolkit: rounded/sharp rectangles, glow, icons, text helpers. */
public final class Gfx {
    private Gfx() {}

    // Base palette (dark panels stay dark; accent colors are theme-driven)
    public static final int PANEL = 0xF0090B0C, SIDEBAR = 0xFF0C0F10, CARD = 0xFF141819, CARD_HOVER = 0xFF1B2223,
            BORDER = 0xFF243231, TEXT = 0xFFEAF7F5, DIM = 0xFF809794,
            GOOD = 0xFF52E08A, WARN = 0xFFFFC857, BAD = 0xFFFF5E6E, TRACK = 0xFF050707;

    // Mutable theme accents (updated by refreshTheme)
    public static int ACCENT = 0xFF35D6C7;
    public static int ACCENT2 = 0xFF0E7B74;

    public static final String MOD_ID = "crystalpvp";

    // 30 custom theme colors
    public static final int[] THEME_COLORS = {
            0xFF35D6C7, 0xFF9B59FF, 0xFFFF5FA2, 0xFFFF6B6B, 0xFFFF9F43,
            0xFFFFD93D, 0xFF6BCB77, 0xFF4D96FF, 0xFF00C2FF, 0xFF00E5A0,
            0xFFB8FF48, 0xFFFF7A00, 0xFFFF3CAC, 0xFF784BA0, 0xFF2B86C5,
            0xFF00F5D4, 0xFFF15BB5, 0xFFFEE440, 0xFF00BBF9, 0xFF9B5DE5,
            0xFFEF476F, 0xFFFFD166, 0xFF06D6A0, 0xFF118AB2, 0xFF073B4C,
            0xFFE63946, 0xFFA8DADC, 0xFF457B9D, 0xFFF4A261, 0xFF2A9D8F
    };
    public static final String[] THEME_NAMES = {
            "Teal", "Purple", "Pink", "Red", "Orange",
            "Yellow", "Green", "Blue", "Sky", "Mint",
            "Lime", "Amber", "Magenta", "Violet", "Ocean",
            "Aqua", "Rose", "Gold", "Azure", "Lavender",
            "Coral", "Honey", "Emerald", "Steel", "Deep",
            "Crimson", "Ice", "Denim", "Peach", "Jade"
    };

    public static final int STYLE_DEFAULT = 0, STYLE_IPHONE = 1, STYLE_MATTE = 2, STYLE_METALLIC = 3;
    public static final String[] STYLE_NAMES = {"Default", "Liquid Glass", "Matte", "Metallic"};
    public static final String[] SMOOTH_NAMES = {"Normal", "Smooth", "Ultra Smooth"};

    private static final Map<String, Identifier> ICONS = new HashMap<>();

    public static Identifier tex(String path) {
        return ICONS.computeIfAbsent(path, p -> Identifier.fromNamespaceAndPath(MOD_ID, p));
    }

    public static void refreshTheme() {
        int idx = 0, shade = 100;
        boolean custom = false;
        int hue = 275, sat = 85;
        try {
            idx = clamp(PvpConfig.I.themeColor, 0, THEME_COLORS.length - 1);
            shade = clamp(PvpConfig.I.themeShade, 40, 160);
            custom = PvpConfig.I.customColor;
            hue = clamp(PvpConfig.I.customHue, 0, 359);
            sat = clamp(PvpConfig.I.customSat, 0, 100);
        } catch (Exception ignored) {}
        int base = custom ? ((0xFF << 24) | hsbToRgb(hue / 360f, sat / 100f, 1f)) : THEME_COLORS[idx];
        ACCENT = shadeColor(base, shade);
        ACCENT2 = shadeColor(base, Math.max(25, shade - 45));
    }

    /** Current accent color as 0xAARRGGBB, useful for previews in the settings menu. */
    public static int customPreview(int hue, int sat) {
        return (0xFF << 24) | hsbToRgb(clamp(hue, 0, 359) / 360f, clamp(sat, 0, 100) / 100f, 1f);
    }

    public static int accent() { return ACCENT; }
    public static int accent2() { return ACCENT2; }

    /** Per-icon distinct tint derived from theme, so icons look different but still follow theme. */
    public static int iconTint(String name) {
        int base = ACCENT;
        if (name == null) return base;
        // Each icon gets a distinct but theme-coherent tint.
        float satBoost = 0f, bri = 1f; int hue = 0;
        switch (name) {
            case "item_switch":   hue = -28; bri = 1.05f; break;
            case "sound":         hue = 32;  bri = 1.00f; break;
            case "inspector":     hue = 58;  bri = 0.95f; break;
            case "presets":       hue = -55; bri = 1.08f; break;
            case "textures":      hue = 18;  bri = 1.10f; break; // clearly themed (purple by default)
            case "settings":      hue = -15; bri = 0.90f; break;
            case "search":        hue = 12;  bri = 1.12f; break;
            case "reset":         hue = -90; bri = 1.00f; break;
            case "performance":   hue = 140; bri = 1.05f; break;
            case "explosion_opt": hue = 75;  bri = 1.05f; break;
            case "obsidian":      hue = -130;bri = 0.85f; break;
            case "anchor_place":  hue = 48;  bri = 1.00f; break;
            case "anchor_charge": hue = 95;  bri = 1.10f; break;
            case "anchor_explode":hue = -160;bri = 1.00f; break;
            case "crystal_break": hue = -45; bri = 1.15f; break;
            case "glowstone":     hue = 105; bri = 1.12f; break;
            case "totem":         hue = 42;  bri = 1.10f; break;
            default: {
                int h = Math.abs(name.hashCode() % 120) - 60;
                hue = h; bri = 0.95f + (Math.abs(h) % 20) / 100f;
            }
        }
        int c = shiftHue(base, hue);
        if (bri != 1f) c = shadeColor(c, Math.round(100 * bri));
        return c;
    }

    public static float animSpeed(float base) {
        try {
            int lvl = clamp(PvpConfig.I.smoothLevel, 0, 2);
            if (lvl == 2) return base * 0.45f;
            if (lvl == 1) return base * 0.70f;
        } catch (Exception ignored) {}
        return base;
    }

    /** 0 = Normal, 1 = Smooth, 2 = Ultra Smooth. */
    public static int smoothLevel() {
        try { return clamp(PvpConfig.I.smoothLevel, 0, 2); } catch (Exception e) { return 0; }
    }

    public static int style() {
        try { return clamp(PvpConfig.I.uiStyle, 0, 3); } catch (Exception e) { return STYLE_DEFAULT; }
    }

    public static float clamp(float v, float lo, float hi) { return v < lo ? lo : Math.min(v, hi); }
    public static int clamp(int v, int lo, int hi) { return v < lo ? lo : Math.min(v, hi); }

    public static float approach(float cur, float target, float dt, float speed) {
        return cur + (target - cur) * (1f - (float) Math.exp(-animSpeed(speed) * dt));
    }

    public static int alpha(int c, float a) {
        int al = (int) (((c >>> 24) & 255) * clamp(a, 0f, 1f));
        return (al << 24) | (c & 0xFFFFFF);
    }

    /** Applies the user's global Menu Opacity setting to a panel/card/border colour. */
    public static int panelColor(int color) {
        int op = 100;
        try { op = clamp(PvpConfig.I.menuOpacity, 0, 100); } catch (Exception ignored) {}
        int a = ((color >>> 24) & 255) * op / 100;
        return (a << 24) | (color & 0xFFFFFF);
    }

    public static int mix(int a, int b, float t) {
        t = clamp(t, 0f, 1f);
        int r = 0;
        for (int sh = 24; sh >= 0; sh -= 8) {
            int ca = (a >>> sh) & 255, cb = (b >>> sh) & 255;
            r |= ((int) (ca + (cb - ca) * t) & 255) << sh;
        }
        return r;
    }

    public static int shadeColor(int rgb, int shadePercent) {
        float f = shadePercent / 100f;
        int r = clamp(Math.round(((rgb >> 16) & 255) * f), 0, 255);
        int g = clamp(Math.round(((rgb >> 8) & 255) * f), 0, 255);
        int b = clamp(Math.round((rgb & 255) * f), 0, 255);
        return (0xFF << 24) | (r << 16) | (g << 8) | b;
    }

    public static int shiftHue(int argb, float degrees) {
        float[] hsb = rgbToHsb(argb);
        hsb[0] = (hsb[0] + degrees / 360f) % 1f;
        if (hsb[0] < 0) hsb[0] += 1f;
        int rgb = hsbToRgb(hsb[0], hsb[1], hsb[2]);
        return (argb & 0xFF000000) | (rgb & 0xFFFFFF);
    }

    private static float[] rgbToHsb(int argb) {
        float r = ((argb >> 16) & 255) / 255f;
        float g = ((argb >> 8) & 255) / 255f;
        float b = (argb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        float d = max - min;
        float h = 0f;
        if (d != 0f) {
            if (max == r) h = ((g - b) / d) % 6f;
            else if (max == g) h = (b - r) / d + 2f;
            else h = (r - g) / d + 4f;
            h /= 6f;
            if (h < 0) h += 1f;
        }
        float s = max == 0f ? 0f : d / max;
        return new float[]{h, s, max};
    }

    public static int hsbToRgb(float h, float s, float v) {
        float c = v * s;
        float x = c * (1 - Math.abs((h * 6f) % 2f - 1));
        float m = v - c;
        float r1, g1, b1;
        int seg = (int) (h * 6f) % 6;
        if (seg < 0) seg += 6;
        switch (seg) {
            case 0: r1 = c; g1 = x; b1 = 0; break;
            case 1: r1 = x; g1 = c; b1 = 0; break;
            case 2: r1 = 0; g1 = c; b1 = x; break;
            case 3: r1 = 0; g1 = x; b1 = c; break;
            case 4: r1 = x; g1 = 0; b1 = c; break;
            default: r1 = c; g1 = 0; b1 = x; break;
        }
        int r = Math.round((r1 + m) * 255);
        int g = Math.round((g1 + m) * 255);
        int b = Math.round((b1 + m) * 255);
        return (r << 16) | (g << 8) | b;
    }

    private static int styleRadius(int r) {
        int st = style();
        if (st == STYLE_IPHONE) return Math.max(r, 8);      // Liquid Glass is always rounded
        if (st == STYLE_MATTE) return Math.max(2, r - 2);
        if (st == STYLE_METALLIC) return Math.max(3, r);
        return r;
    }

    /** Filled rectangle with optional corner rounding (sharp when sharpCorners is enabled). */
    public static void rrect(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        if ((color >>> 24) == 0 || w <= 0 || h <= 0) return;
        color = panelColor(color);
        boolean sharp = false;
        try { sharp = PvpConfig.I.sharpCorners; } catch (Exception ignored) {}
        // Liquid Glass must stay rounded even when Sharp Corners is on.
        if (sharp && r > 2 && style() != STYLE_IPHONE) r = 0;
        else r = styleRadius(r);
        r = Math.min(r, Math.min(w, h) / 2);
        // Tiny cells (inventory / palette slots) never need a big curve: every radius step costs two
        // fills, and there are hundreds of slots in the Presets tab.
        if (Math.min(w, h) < 24) r = Math.min(r, 3);
        if (r <= 0) { g.fill(x, y, x + w, y + h, color); return; }
        // Rounded corners: rows that share the same inset are drawn as one band, so a small radius
        // costs only a handful of fills instead of two per row (matters a lot in the Presets grid).
        int runStart = 0, runInset = -1;
        for (int i = 0; i < r; i++) {
            int inset = cornerInset(r, i);
            if (runInset < 0) { runInset = inset; runStart = i; continue; }
            if (inset != runInset) {
                cornerBand(g, x, y, w, h, runStart, i, runInset, color);
                runInset = inset;
                runStart = i;
            }
        }
        if (runInset >= 0) cornerBand(g, x, y, w, h, runStart, r, runInset, color);
        g.fill(x, y + r, x + w, y + h - r, color);
    }

    private static int cornerInset(int r, int i) {
        double dy = r - i - 0.5;
        return (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
    }

    /** Rows [from, to) of the top and the mirrored bottom corner, both at the same horizontal inset. */
    private static void cornerBand(GuiGraphics g, int x, int y, int w, int h, int from, int to, int inset, int color) {
        if (to <= from) return;
        if (x + inset >= x + w - inset) return;
        g.fill(x + inset, y + from, x + w - inset, y + to, color);
        g.fill(x + inset, y + h - to, x + w - inset, y + h - from, color);
    }

    /** Rectangle with a 1px border. */
    public static void rrectBordered(GuiGraphics g, int x, int y, int w, int h, int r, int fill, int border) {
        if (w <= 0 || h <= 0) return;
        if (style() == STYLE_IPHONE) {
            // Only real panels get the full glass treatment. Small cells and buttons are far too
            // many per frame for its ~60 fills each (the Presets grid has well over a hundred).
            if (w >= 30 && h >= 20) { liquidGlass(g, x, y, w, h, r, fill, border); return; }
            // tiny control (slot / small button): a small glossy pill, no glass layers
            int rr = Math.min(Math.max(3, r), Math.min(w, h) / 2);
            rrect(g, x, y, w, h, rr, alpha(0xFFFFFFFF, 0.40f));
            rrect(g, x + 1, y + 1, Math.max(1, w - 2), Math.max(1, h - 2), Math.max(0, rr - 1), fill);
            if (w > 2) g.fill(x + 1, y + 1, x + w - 1, y + 2, alpha(0xFFFFFFFF, 0.65f));
            return;
        }
        boolean sharp = false;
        try { sharp = PvpConfig.I.sharpCorners; } catch (Exception ignored) {}
        int effR = r;
        if (sharp && r > 2) effR = 0;
        else effR = styleRadius(r);
        effR = Math.min(effR, Math.min(w, h) / 2);
        if (effR <= 0) {
            int bc = panelColor(border);
            g.fill(x, y, x + w, y + 1, bc);
            if (h > 1) g.fill(x, y + h - 1, x + w, y + h, bc);
            if (h > 2) {
                g.fill(x, y + 1, x + 1, y + h - 1, bc);
                if (w > 1) g.fill(x + w - 1, y + 1, x + w, y + h - 1, bc);
            }
            if (w > 2 && h > 2) {
                g.fill(x + 1, y + 1, x + w - 1, y + h - 1, panelColor(fill));
                styleOverlay(g, x + 1, y + 1, w - 2, h - 2);
            }
            return;
        }
        rrect(g, x, y, w, h, effR, border);
        rrect(g, x + 1, y + 1, w - 2, h - 2, Math.max(0, effR - 1), fill);
        styleOverlay(g, x + 1, y + 1, w - 2, h - 2);
    }

    /**
     * iOS 26 "Liquid Glass" look drawn with plain fills: a translucent tinted body, a soft vertical
     * light gradient, a glossy top sheen, a bright 1px rim and a faint accent "refraction" at the bottom.
     */
    private static void liquidGlass(GuiGraphics g, int x, int y, int w, int h, int r, int fill, int border) {
        if (w <= 0 || h <= 0) return;
        int rr = Math.min(Math.max(10, r), Math.min(w, h) / 2);
        // 1. luminous outer rim (the polished edge the light catches)
        int rim = mix(border, 0xFFFFFFFF, 0.55f);
        rrect(g, x, y, w, h, rr, alpha(rim, 0.85f));
        // 2. translucent tinted body
        int body = mix(fill, ACCENT, 0.17f);
        body = (body & 0xFFFFFF) | (((body >>> 24) * 4 / 5) << 24);   // glass is a bit more see-through
        rrect(g, x + 1, y + 1, w - 2, h - 2, Math.max(1, rr - 1), body);
        if (w < 6 || h < 6) return;
        // 3. smooth vertical light gradient: lit top, shaded bottom, rounded like the body
        glassGradient(g, x + 1, y + 1, w - 2, h - 2, Math.max(1, rr - 1));
        // 4. bright specular line under the top rim
        int lineInset = Math.max(2, rr / 2);
        if (w - 2 * lineInset > 2) {
            g.fill(x + lineInset, y + 1, x + w - lineInset, y + 2, alpha(0xFFFFFFFF, h < 22 ? 0.30f : 0.50f));
            g.fill(x + 1, y + lineInset, x + 2, y + h - lineInset, alpha(0xFFFFFFFF, 0.13f));
            g.fill(x + w - 2, y + lineInset, x + w - 1, y + h - lineInset, alpha(0xFFFFFFFF, 0.09f));
        }
        // 5. bottom refraction tint + soft inner shadow
        if (h > 14) rrect(g, x + 3, y + h - Math.max(3, h / 4), w - 6, Math.max(2, h / 4 - 1),
                Math.max(1, rr - 3), alpha(ACCENT, 0.11f));
        if (w - 2 * lineInset > 2) g.fill(x + lineInset, y + h - 2, x + w - lineInset, y + h - 1, alpha(0xFF000000, 0.30f));
    }

    /**
     * One fill per pixel row: light coming from above fades into a cool shade at the bottom, with the
     * same rounded corner profile as the panel, so the glass looks curved and polished.
     */
    private static void glassGradient(GuiGraphics g, int x, int y, int w, int h, int r) {
        boolean perf = false;
        try { perf = PvpConfig.I.performanceMode; } catch (Exception ignored) {}
        if (perf || w <= 0 || h <= 0) return;
        r = Math.min(r, Math.min(w, h) / 2);
        for (int i = 0; i < h; i++) {
            int inset = 0;
            double dy = 0;
            if (i < r) dy = r - i - 0.5;
            else if (i >= h - r) dy = i - (h - r) + 0.5;
            if (dy != 0) inset = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            if (x + inset >= x + w - inset) continue;
            float f = h <= 1 ? 0f : i / (float) (h - 1);
            int col = f < 0.5f
                    ? alpha(0xFFFFFFFF, (0.5f - f) * 0.20f)
                    : alpha(0xFF02040A, (f - 0.5f) * 0.26f);
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, panelColor(col));
        }
    }

    private static void styleOverlay(GuiGraphics g, int x, int y, int w, int h) {
        int st = style();
        if (st == STYLE_IPHONE) {
            g.fill(x, y, x + w, y + Math.max(1, h / 3), alpha(0xFFFFFFFF, 0.06f));
        } else if (st == STYLE_METALLIC) {
            int mid = y + h / 2;
            g.fill(x, y, x + w, mid, alpha(0xFFFFFFFF, 0.05f));
            g.fill(x, mid, x + w, y + h, alpha(0xFF000000, 0.08f));
        } else if (st == STYLE_MATTE) {
            // flat - no overlay
        }
    }

    /** Soft light around a rectangle. Draw it BEFORE the element. Disabled in performance mode. */
    public static void glow(GuiGraphics g, int x, int y, int w, int h, int r, int color, float strength) {
        boolean perf = false;
        try { perf = PvpConfig.I.performanceMode; } catch (Exception ignored) {}
        if (perf || strength <= 0.01f) return;
        int st = style();
        float mult = st == STYLE_MATTE ? 0.35f : st == STYLE_METALLIC ? 1.15f : st == STYLE_IPHONE ? 1.10f : 1f;
        final int layers = 6;
        for (int i = layers; i >= 1; i--) {
            float f = 1f - (i - 1f) / layers;
            rrect(g, x - i, y - i, w + 2 * i, h + 2 * i, r + i, alpha(color, strength * 0.11f * mult * f * f));
        }
    }

    public static void icon(GuiGraphics g, String name, int x, int y, int size, float alpha) {
        int tint = iconTint(name);
        int col = ((int) (clamp(alpha, 0f, 1f) * 255) << 24) | (tint & 0xFFFFFF);
        g.blit(RenderPipelines.GUI_TEXTURED, tex("textures/gui/icons/" + name + ".png"),
                x, y, 0f, 0f, size, size, 32, 32, 32, 32, col);
    }

    public static void logo(GuiGraphics g, int x, int y, int size, float alpha) {
        int col = ((int) (clamp(alpha, 0f, 1f) * 255) << 24) | 0xFFFFFF;
        g.blit(RenderPipelines.GUI_TEXTURED, tex("textures/gui/logo_256.png"),
                x, y, 0f, 0f, size, size, 256, 256, 256, 256, col);
    }

    public static void text(GuiGraphics g, Font f, String s, int x, int y, int color) {
        g.drawString(f, s, x, y, color);
    }

    public static void textScaled(GuiGraphics g, Font f, String s, int x, int y, float scale, int color) {
        textScaled(g, f, s, x, y, scale, color, true);
    }

    public static void textScaled(GuiGraphics g, Font f, String s, int x, int y, float scale, int color, boolean shadow) {
        g.pose().pushMatrix();
        g.pose().translate((float) x, (float) y);
        g.pose().scale(scale, scale);
        g.drawString(f, s, 0, 0, color, shadow);
        g.pose().popMatrix();
    }

    public static void textCentered(GuiGraphics g, Font f, String s, int cx, int y, int color) {
        g.drawString(f, s, cx - f.width(s) / 2, y, color);
    }

    public static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
