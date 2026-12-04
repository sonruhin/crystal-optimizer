package com.example.crystalpvp.module;

import com.example.crystalpvp.Lang;
import com.example.crystalpvp.PvpConfig;
import com.example.crystalpvp.ui.Gfx;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;

/**
 * The v1.4.4 HUD layout, with Crosshair Addons indicators and square Armor HUD slots.
 * Positions are stored as 0..1 of the free screen space.
 */
public final class HudOverlay {
    private HudOverlay() {}

    public static final int CPS = 0, PING = 1, HELMET = 2, CHEST = 3, LEGS = 4, FEET = 5,
            CROSSHAIR = 6, TOTEM = 7, HAND = 8, COUNT = 9;
    private static final int[] COLORS = {
            0xFF40D9C5, 0xFFFF5B5B, 0xFFFFB02E, 0xFF65D46E,
            0xFF4D96FF, 0xFFB46CFF, 0xFFFF6EC7, 0xFFFFFFFF,
            0xFF39C5BB, 0xFFE3A824, 0xFF8BC34A, 0xFF00BCD4,
            0xFF3F51B5, 0xFF9C27B0, 0xFFFF9800, 0xFF607D8B
    };
    public static final int[] COLOR_PRESETS = {0, 8, 2, 3, 10, 4, 1, 5, 6, 7};
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    /** Name shown in the HUD editor (also the translation key). */
    public static String elementName(int idx) {
        switch (idx) {
            case CPS: return "CPS";
            case PING: return "Ping";
            case HELMET: return "Helmet";
            case CHEST: return "Chestplate";
            case LEGS: return "Leggings";
            case FEET: return "Boots";
            case CROSSHAIR: return "Crosshair";
            case TOTEM: return "Totem Warning";
            default: return "Hand Durability";
        }
    }

    /** Default 0..1 position of one element. */
    public static float[] defaultPos(int idx) {
        switch (idx) {
            case CPS: return new float[]{0.008f, 0.010f};
            case PING: return new float[]{0.008f, 0.060f};
            case HELMET: return new float[]{0.008f, 0.105f};
            case CHEST: return new float[]{0.008f, 0.275f};
            case LEGS: return new float[]{0.008f, 0.445f};
            case FEET: return new float[]{0.008f, 0.615f};
            case CROSSHAIR: return new float[]{0.5f, 0.5f};
            case TOTEM: return new float[]{0.5f, -1f};
            default: return new float[]{0.008f, 0.780f};
        }
    }

    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>();
    private static final ArrayDeque<Long> RIGHT = new ArrayDeque<>();

    // ------------------------------------------------------------------ CPS
    public static synchronized void onClick(int button) {
        CrosshairOverlay.onClick(button);
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.screen != null || mc.player == null) return;   // only clicks in the world count
        } catch (Exception ignored) {
            return;
        }
        long now = System.nanoTime();
        if (button == 0) LEFT.addLast(now);        // GLFW: 0 = left mouse button
        else if (button == 1) RIGHT.addLast(now);  // GLFW: 1 = right mouse button
        else return;
        prune(now);
    }

    private static void prune(long now) {
        while (!LEFT.isEmpty() && now - LEFT.peekFirst() > 1_000_000_000L) LEFT.removeFirst();
        while (!RIGHT.isEmpty() && now - RIGHT.peekFirst() > 1_000_000_000L) RIGHT.removeFirst();
    }

    public static synchronized int cps(boolean right) {
        prune(System.nanoTime());
        return (right ? RIGHT : LEFT).size();
    }

    public static String cpsText() {
        int l = cps(false), r = cps(true);
        return r > 0 ? "CPS " + l + " | " + r : "CPS " + l;
    }

    // ----------------------------------------------------------------- ping
    public static int pingValue() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.player == null || mc.getConnection() == null) return -1;
            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            return info == null ? -1 : info.getLatency();
        } catch (Exception e) {
            return -1;
        }
    }

    public static String pingText() {
        int p = pingValue();
        return Lang.s("Ping") + " " + (p < 0 ? "--" : p + "ms");
    }

    // ---------------------------------------------------------------- armor
    public static ItemStack armorStack(int idx) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.player == null) return ItemStack.EMPTY;
            if (idx >= HELMET && idx <= FEET) return mc.player.getItemBySlot(ARMOR_SLOTS[idx - HELMET]);
            if (idx == HAND) return mc.player.getMainHandItem();
            return ItemStack.EMPTY;
        } catch (Exception e) {
            return ItemStack.EMPTY;
        }
    }

    /** Remaining durability % of one armor piece (-1 = empty slot or no durability). */
    public static int armorPercent(int idx) {
        ItemStack st = armorStack(idx);
        if (st == null || st.isEmpty()) return -1;
        int max = st.getMaxDamage();
        if (max <= 0) return 100;
        return Math.round((max - st.getDamageValue()) * 100f / max);
    }

    // ---------------------------------------------------------------- sizing
    public static int elemScale(int idx) {
        int value = 100;
        try { value = PvpConfig.I.hudElementScale[idx]; } catch (Exception ignored) {}
        return Gfx.clamp(value, 50, 200);
    }

    public static int elemColor(int idx, int fallback) {
        int local = 0, global = 0;
        try {
            local = PvpConfig.I.hudElementColor[idx];
            global = PvpConfig.I.hudGlobalColor;
        } catch (Exception ignored) {}
        int selected = local > 0 ? local : global;
        return selected > 0 && selected <= COLORS.length ? COLORS[selected - 1] : fallback;
    }

    public static float scaleMul(int idx) {
        int global = 100;
        try { global = PvpConfig.I.hudScale; } catch (Exception ignored) {}
        return Gfx.clamp(global, 50, 150) / 100f * (elemScale(idx) / 100f);
    }

    public static float textScale(int idx) {
        return Math.max(0.30f, 0.75f * scaleMul(idx));
    }

    private static int w(Font f, String s, float scale) {
        return f == null ? 24 : (int) Math.ceil(f.width(s) * scale);
    }

    private static float armorTextScale(int idx) {
        return Math.max(0.36f, textScale(idx) * 0.72f);
    }

    private static int iconSize(int idx) {
        return Math.max(8, Math.round(16 * scaleMul(idx)));
    }

    private static int barH(int idx) {
        return Math.max(2, Math.round(3 * scaleMul(idx)));
    }

    /** width/height of one armor element (icon + durability bar + percentage). */
    private static int[] armorBox(Font f, int idx) {
        float ps = armorTextScale(idx);
        int is = iconSize(idx);
        int barH = Math.max(2, Math.round(3 * textScale(idx)));
        String text = durabilityText(idx);
        int textWidth = f == null ? 24 : w(f, text, ps);
        if (hotbarStyle()) {
            int slot = Math.max(11, Math.round(22 * scaleMul(idx)));
            // percent/count text lives inside the slot now, so the box is the slot itself
            int tw = durabilityMode() == 3 ? 0 : w(f, durabilityText(idx), ps);
            return new int[]{Math.max(slot, tw + 4), slot};
        }
        int textHeight = durabilityMode() == 3 ? 0 : Math.round(9 * ps) + 2;
        return new int[]{Math.max(is + 8, textWidth + 6), 3 + is + barH + textHeight};
    }

    private static boolean hotbarStyle() { return PvpConfig.I.hudArmorStyle == 1; }
    private static boolean barShown() { return PvpConfig.I.armorHudBar; }
    private static int durabilityMode() { return Gfx.clamp(PvpConfig.I.hudArmorDurability, 0, 3); }

    /** HUD background choice: 0=Vanilla (vanilla slot art, no panels), 1=Box (panels), 2=Clean (nothing). */
    private static int backgroundMode() {
        try { return Gfx.clamp(PvpConfig.I.hudBackground, 0, 2); } catch (Exception e) { return 1; }
    }

    private static int crossPx(int idx) { return Math.max(9, Math.round(22 * scaleMul(idx))); }

    public static int colorFromIndex(int selected) {
        return selected > 0 && selected <= COLORS.length ? COLORS[selected - 1] : Gfx.ACCENT;
    }

    public static String colorName(int value) {
        return value == 0 ? Lang.s("Theme")
                : value + "  #" + String.format(java.util.Locale.ROOT, "%06X", colorFromIndex(value) & 0xFFFFFF);
    }

    public static int width(Font f, int idx) {
        float s = textScale(idx);
        if (idx == CPS) return w(f, cpsText(), s) + 10;
        if (idx == PING) return w(f, pingText(), s) + 10;
        if (idx == CROSSHAIR) return crossPx(idx);
        if (idx == TOTEM) return Math.max(12, WarningHud.contentWidth(f, scaleMul(idx)));
        return armorBox(f, idx)[0];
    }

    public static int height(int idx) {
        if (idx == CROSSHAIR) return crossPx(idx);
        if (idx == TOTEM) return Math.max(12, WarningHud.contentHeight(scaleMul(idx)));
        if (idx >= HELMET) {
            Minecraft mc = Minecraft.getInstance();
            return armorBox(mc != null && mc.font != null ? mc.font : null, idx)[1];
        }
        return Math.round(9 * textScale(idx)) + 6;
    }

    /** Top-left of an element on the current screen, from its saved 0..1 position. */
    public static int[] rect(int idx, Font f, int sw, int sh) {
        int w = width(f, idx), h = height(idx);
        float fx = 0.008f, fy = 0.01f;
        try { fx = PvpConfig.I.hudX[idx]; fy = PvpConfig.I.hudY[idx]; } catch (Exception ignored) {}
        if (idx == TOTEM && fy < 0f) {
            // -1 = anchored right below the crosshair element, always centred on it
            int[] cr = rect(CROSSHAIR, f, sw, sh);
            return new int[]{Gfx.clamp(cr[0] + cr[2] / 2 - w / 2, 0, Math.max(0, sw - w)),
                    Gfx.clamp(cr[1] + cr[3] / 2 + 16, 0, Math.max(0, sh - h)), w, h};
        }
        int x = Math.round(Gfx.clamp(fx, 0f, 1f) * Math.max(0, sw - w));
        int y = Math.round(Gfx.clamp(fy, 0f, 1f) * Math.max(0, sh - h));
        x = Gfx.clamp(x, 0, Math.max(0, sw - w));
        y = Gfx.clamp(y, 0, Math.max(0, sh - h));
        if (idx == CROSSHAIR) {
            // Crosshair Addons always draws its icons on the real crosshair: a drag only nudges
            // them, and a drop close to the middle snaps back onto the exact screen centre.
            if (Math.abs(x + w / 2 - sw / 2) <= 10 && Math.abs(y + h / 2 - sh / 2) <= 10) {
                x = Math.round(sw / 2f - w / 2f);
                y = Math.round(sh / 2f - h / 2f);
            }
        }
        return new int[]{x, y, w, h};
    }

    // --------------------------------------------------------------- rendering
    /** Fabric HUD entry point. */
    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.font == null || mc.options == null || mc.options.hideGui) return;
        Font f = mc.font;
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        boolean hud = true;
        try { hud = PvpConfig.I.hudEnabled; } catch (Exception ignored) {}
        if (hud) {
            for (int i = 0; i < COUNT; i++) {
                boolean show = true;
                try { show = PvpConfig.I.hudShow[i]; } catch (Exception ignored) {}
                if (show && !(i >= HELMET && i <= FEET && armorStack(i).isEmpty())
                        && !(i == HAND && armorStack(HAND).isEmpty()) && i != TOTEM) {
                    int[] r = rect(i, f, sw, sh);
                    if (i == CROSSHAIR) {
                        // the crosshair is a movable HUD element too: its saved position is the
                        // grid centre, then the symmetric offset is applied on top like in game
                        CrosshairOverlay.renderAt(g, r[0] + r[2] / 2, r[1] + r[3] / 2, false, scaleMul(CROSSHAIR));
                    } else {
                        draw(g, f, i, r[0], r[1], false);
                    }
                }
            }
        }
        WarningHud.render(g, f, sw, sh);
    }

    public static void draw(GuiGraphics g, Font f, int idx, int x, int y, boolean force) {
        boolean show = true;
        try { show = PvpConfig.I.hudShow[idx]; } catch (Exception ignored) {}
        if (!force && !show) return;
        int w = width(f, idx), h = height(idx);
        if (idx == CROSSHAIR) {
            CrosshairOverlay.renderAt(g, x + w / 2, y + h / 2, force, scaleMul(idx));
            return;
        }
        if (idx == TOTEM) {
            WarningHud.renderAt(g, f, x, y, w, h, scaleMul(idx), elemColor(idx, Gfx.ACCENT), force);
            return;
        }
        int elementColor = elemColor(idx, Gfx.ACCENT);
        // background choice: 0=Vanilla (no panels), 1=Box (panels), 2=Clean (nothing at all)
        if (backgroundMode() == 1 && !(idx >= HELMET && idx <= FEET && hotbarStyle())) {
            Gfx.rrectBordered(g, x, y, w, h, 4, Gfx.alpha(Gfx.PANEL, 0.74f), Gfx.alpha(elementColor, 0.65f));
        }

        if (idx >= HELMET) {
            drawArmor(g, f, idx, x, y, w, h);
            return;
        }

        float s = textScale(idx);
        int tx = x + 5;
        int lineH = Math.round(9 * s);
        int ty = y + Math.max(2, (h - lineH) / 2);
        if (idx == CPS) {
            String label = "CPS ";
            int lw = w(f, label, s);
            text(g, f, label, tx, ty, s, elementColor);
            text(g, f, cpsText().substring(4), tx + lw, ty, s, elemColor(idx, Gfx.TEXT));
        } else {
            int p = pingValue();
            int col = p < 0 ? Gfx.DIM : p < 80 ? Gfx.GOOD : p < 160 ? Gfx.WARN : Gfx.BAD;
            String label = Lang.s("Ping") + " ";
            int lw = w(f, label, s);
            text(g, f, label, tx, ty, s, elementColor);
            text(g, f, p < 0 ? "--" : p + "ms", tx + lw, ty, s, elemColor(idx, col));
        }
    }

    /** One armor item uses the original square 22px slot, with the durability bar inside it. */
    private static void drawArmor(GuiGraphics g, Font f, int idx, int x, int y, int w, int h) {
        ItemStack st = armorStack(idx);
        int p = armorPercent(idx);
        if (idx == HAND && (st == null || st.isEmpty() || st.getMaxDamage() <= 0)) return;
        int elementColor = elemColor(idx, Gfx.ACCENT);
        int bgMode = backgroundMode();
        boolean hotbar = bgMode == 0 || hotbarStyle();
        int slot = hotbar ? Math.max(11, Math.round(22 * scaleMul(idx))) : iconSize(idx);
        int bx = x + (w - slot) / 2;
        int by = y + (hotbar ? 0 : 3);

        if (bgMode != 2) {
            if (hotbar) {
                Identifier tex = Gfx.tex("textures/gui/armor/1_slot.png");
                g.blit(RenderPipelines.GUI_TEXTURED, tex, bx, by, 0f, 0f, slot, slot, 22, 22, 22, 22, 0xFFFFFFFF);
            } else {
                Gfx.rrectBordered(g, bx, by, slot, slot, 0, Gfx.alpha(Gfx.TRACK, 0.78f), Gfx.alpha(elementColor, 0.45f));
            }
        }

        int itemSize = Math.max(8, Math.round(16 * scaleMul(idx)));
        int inset = (slot - itemSize) / 2;
        if (st != null && !st.isEmpty()) {
            g.pose().pushMatrix();
            g.pose().translate(bx + inset, by + Math.max(1, inset - (barShown() ? 1 : 0)));
            g.pose().scale(itemSize / 16f, itemSize / 16f);
            g.renderFakeItem(st, 0, 0);
            g.pose().popMatrix();
        }

        float itemScale = scaleMul(idx);
        String value = durabilityText(idx);
        boolean showText = durabilityMode() != 3 && !value.isEmpty();
        // in the square slot style the percent/count text takes the vanilla durability
        // bar's place inside the slot, so it never leaves the box or drops below it
        boolean textInside = hotbar;
        if ((!textInside || !showText) && barShown() && st != null && !st.isEmpty() && st.isBarVisible()) {
            int barX = bx + inset + Math.round(2 * itemScale);
            int barY = by + inset + Math.round(13 * itemScale);
            int barW = Math.max(1, Math.round(13 * itemScale));
            int barHeight = Math.max(1, Math.round(2 * itemScale));
            g.fill(barX, barY, barX + barW, barY + barHeight, 0xFF000000);
            int fill = Math.min(barW, Math.round(st.getBarWidth() * itemScale));
            if (fill > 0) {
                int fillHeight = Math.max(1, Math.round(itemScale));
                g.fill(barX, barY, barX + fill, barY + fillHeight, st.getBarColor());
            }
        }

        if (showText) {
            float ps = armorTextScale(idx);
            int col = p < 0 ? Gfx.DIM : p >= 60 ? Gfx.GOOD : p >= 30 ? Gfx.WARN : Gfx.BAD;
            int textY = textInside ? by + slot - Math.round(9 * ps) - 1 : by + slot + 2;
            int textX = Math.round(bx + slot / 2f - f.width(value) * ps / 2f);
            if (textInside) {
                // no drop shadow: the black shadow read like an empty vanilla durability bar
                Gfx.textScaled(g, f, value, textX, textY, ps, PvpConfig.I.hudElementColor[idx] > 0
                        || PvpConfig.I.hudGlobalColor > 0 ? elementColor : col, false);
            } else {
                Gfx.textScaled(g, f, value, textX + 1, textY + 1, ps, Gfx.alpha(0xFF000000, 0.55f), false);
                Gfx.textScaled(g, f, value, textX, textY, ps, PvpConfig.I.hudElementColor[idx] > 0
                        || PvpConfig.I.hudGlobalColor > 0 ? elementColor : col, false);
            }
        }
    }

    private static String durabilityText(int idx) {
        if (durabilityMode() == 3) return "";
        ItemStack stack = armorStack(idx);
        int percent = armorPercent(idx);
        if (stack == null || stack.isEmpty()) return "--";
        int max = stack.getMaxDamage();
        if (max <= 0) return durabilityMode() == 1 ? "--" : "100%";
        int left = Math.max(0, max - stack.getDamageValue());
        return switch (durabilityMode()) {
            case 1 -> String.valueOf(left);
            case 2 -> left + " (" + percent + "%)";
            default -> percent < 0 ? "--" : percent + "%";
        };
    }

    private static void text(GuiGraphics g, Font f, String s, int x, int y, float scale, int color) {
        Gfx.textScaled(g, f, s, x + 1, y + 1, scale, Gfx.alpha(0xFF000000, 0.55f));
        Gfx.textScaled(g, f, s, x, y, scale, color);
    }

    public static boolean totemElementVisible() {
        return PvpConfig.I.hudEnabled && PvpConfig.I.hudShow[TOTEM];
    }
}
