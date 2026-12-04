package com.example.crystalpvp.module;

import com.example.crystalpvp.PvpConfig;
import com.example.crystalpvp.ui.Gfx;

import java.util.concurrent.ThreadLocalRandom;

/** Samples colors for Totem of Undying pop particles and inspect aura. */
public final class ParticleColors {
    private ParticleColors() {}

    public static final String[] COLOR_NAMES = {
            "Vanilla", "Red", "Gold", "Aqua", "Blue", "Purple", "Pink", "White", "Rainbow", "Custom"
    };
    private static final int[] MODE_HUES = {-1, 0, 42, 180, 215, 275, 320, -1, -1, -1};

    public static boolean isTinted() {
        return TotemLogic.enabled() && PvpConfig.I.totemParticleColor != 0;
    }

    public static int sample() {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        int mode = TotemLogic.enabled() ? PvpConfig.I.totemParticleColor : 0;
        float val = 0.78f + rng.nextFloat() * 0.22f;

        if (mode == 0) { // Vanilla green/yellow
            if (rng.nextInt(4) == 0) {
                return rgb(0.6f + rng.nextFloat() * 0.2f, 0.6f + rng.nextFloat() * 0.3f, rng.nextFloat() * 0.2f);
            }
            return rgb(0.1f + rng.nextFloat() * 0.2f, 0.4f + rng.nextFloat() * 0.3f, rng.nextFloat() * 0.2f);
        }
        if (mode == 7) { // White
            return hsv(0f, 0f, 0.82f + rng.nextFloat() * 0.18f);
        }
        if (mode == 8) { // Rainbow
            return hsv(rng.nextFloat() * 360f, 0.85f, val);
        }
        if (mode == 9) { // Custom
            float h = PvpConfig.I.totemParticleHue + jitter(rng) * 0.5f;
            float s = PvpConfig.I.totemParticleSat / 100.0f;
            float b = (PvpConfig.I.totemParticleBri / 100.0f) * val;
            return hsv(h, s, b);
        }
        int baseHue = (mode >= 0 && mode < MODE_HUES.length) ? MODE_HUES[mode] : 0;
        return hsv(baseHue + jitter(rng), 0.82f, val);
    }

    public static int customPreview() {
        return hsv(PvpConfig.I.totemParticleHue, PvpConfig.I.totemParticleSat / 100.0f, PvpConfig.I.totemParticleBri / 100.0f);
    }

    private static float jitter(ThreadLocalRandom rng) {
        return (rng.nextFloat() - 0.5f) * 16.0f;
    }

    public static int hsv(float hueDeg, float sat, float bri) {
        float h = ((hueDeg % 360f) + 360f) % 360f;
        return (0xFF << 24) | Gfx.hsbToRgb(h / 360f, Gfx.clamp(sat, 0f, 1f), Gfx.clamp(bri, 0f, 1f));
    }

    private static int rgb(float r, float g, float b) {
        int ri = Math.round(Math.min(1f, r) * 255f);
        int gi = Math.round(Math.min(1f, g) * 255f);
        int bi = Math.round(Math.min(1f, b) * 255f);
        return (0xFF << 24) | (ri << 16) | (gi << 8) | bi;
    }
}
