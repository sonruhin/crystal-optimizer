package com.example.crystalpvp.module;

import com.example.crystalpvp.PvpConfig;
import com.example.crystalpvp.SoundCat;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;

/**
 * Totem feature calculations: scale, position offsets, duration ticks,
 * held totem scale, and particle age limits.
 */
public final class TotemLogic {
    private TotemLogic() {}

    public static final String[] POS_NAMES = {"Center", "Left", "Right", "Top", "Bottom", "Custom"};
    public static final String[] DUR_NAMES = {"Very Fast", "Fast", "Vanilla", "Slow", "Custom"};
    public static final String[] HELD_NAMES = {"Tiny", "Small", "Vanilla", "Large", "Custom"};

    public static boolean enabled() {
        try { return PvpConfig.I.totemPlusEnabled; } catch (Exception e) { return true; }
    }

    public static float popScaleMultiplier() {
        if (!enabled()) return 1.0f;
        return Math.max(0.10f, Math.min(1.0f, PvpConfig.I.totemPopScale / 100.0f));
    }

    public static boolean shouldRotate() {
        return !enabled() || PvpConfig.I.totemRotate;
    }

    public static boolean shouldFlyIn() {
        return !enabled() || PvpConfig.I.totemFlyIn;
    }

    public static int popDurationTicks() {
        if (!enabled()) return 40;
        int ms = switch (PvpConfig.I.totemPopDuration) {
            case 0 -> 300;
            case 1 -> 1000;
            case 2 -> 2000;
            case 3 -> 3000;
            default -> Math.max(100, Math.min(3000, PvpConfig.I.totemPopDurationMs));
        };
        return Math.max(1, Math.round(ms / 50.0f));
    }

    public static float popXOffset() {
        if (!enabled()) return 0f;
        return switch (PvpConfig.I.totemPopPosition) {
            case 1 -> -0.65f;
            case 2 -> 0.65f;
            case 5 -> {
                int w = 1920;
                Minecraft mc = Minecraft.getInstance();
                if (mc != null && mc.getWindow() != null) {
                    Window win = mc.getWindow();
                    w = Math.max(1, win.getWidth());
                }
                yield (PvpConfig.I.totemPopXOffset * 2.0f) / w;
            }
            default -> 0f;
        };
    }

    public static float popYOffset() {
        if (!enabled()) return 0f;
        return switch (PvpConfig.I.totemPopPosition) {
            case 3 -> 0.45f;
            case 4 -> -0.45f;
            case 5 -> {
                int h = 1080;
                Minecraft mc = Minecraft.getInstance();
                if (mc != null && mc.getWindow() != null) {
                    Window win = mc.getWindow();
                    h = Math.max(1, win.getHeight());
                }
                yield (PvpConfig.I.totemPopYOffset * 2.0f) / h;
            }
            default -> 0f;
        };
    }

    public static float heldTotemScale() {
        if (!enabled()) return 1.0f;
        return switch (PvpConfig.I.heldTotemSize) {
            case 0 -> 0.35f;
            case 1 -> 0.65f;
            case 2 -> 1.0f;
            case 3 -> 1.35f;
            default -> Math.max(0.10f, Math.min(2.0f, PvpConfig.I.customHeldTotemScale / 100.0f));
        };
    }

    public static boolean shouldHideParticles() {
        return enabled() && (PvpConfig.I.hideTotemParticles || PvpConfig.I.totemParticleAmount <= 0);
    }

    public static int particleMaxAge(int originalAge) {
        if (!enabled()) return originalAge;
        if (shouldHideParticles()) return 0;
        int amt = Math.max(0, Math.min(100, PvpConfig.I.totemParticleAmount));
        if (amt >= 100) return originalAge;
        return Math.max(1, Math.round(originalAge * (amt / 100.0f)));
    }

    public static int totemSoundPercent() {
        return PvpConfig.sound(SoundCat.TOTEM).volume;
    }

    public static void setTotemSoundPercent(int pct) {
        PvpConfig.SoundSetting s = PvpConfig.sound(SoundCat.TOTEM);
        s.volume = Math.max(0, Math.min(200, pct));
        s.enabled = s.volume > 0;
        PvpConfig.save();
    }
}
