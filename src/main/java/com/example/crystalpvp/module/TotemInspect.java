package com.example.crystalpvp.module;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Items;
import org.joml.Quaternionf;

import java.util.concurrent.ThreadLocalRandom;

/** Plays a Totem of Undying inspect animation with a colored sparkle aura (keybind I). */
public final class TotemInspect {
    private TotemInspect() {}

    private static final long[] DURATIONS_MS = {1900L, 1700L, 2400L, 1600L};
    private static final float PIVOT_Y = 0.20f;
    private static final int[] AURA_COLORS = new int[26];

    private static long startedAt = -1L;
    private static int move = -1;
    private static float side = 1.0f;

    public static void start(LocalPlayer player) {
        if (player == null) return;
        int next = ThreadLocalRandom.current().nextInt(DURATIONS_MS.length - 1);
        if (move >= 0 && next >= move) next++;
        move = next;
        startedAt = System.nanoTime();
        for (int i = 0; i < AURA_COLORS.length; i++) AURA_COLORS[i] = ParticleColors.sample();
        boolean mainTotem = player.getMainHandItem().getItem() == Items.TOTEM_OF_UNDYING;
        boolean rightMain = player.getMainArm() == HumanoidArm.RIGHT;
        side = (mainTotem == rightMain) ? 1.0f : -1.0f;
    }

    public static float progress() {
        if (startedAt < 0L) return -1.0f;
        long elapsedMs = (System.nanoTime() - startedAt) / 1_000_000L;
        long dur = DURATIONS_MS[Math.max(0, move)];
        if (elapsedMs >= dur) {
            startedAt = -1L;
            return -1.0f;
        }
        return elapsedMs / (float) dur;
    }

    public static void apply(PoseStack matrices, float p, float handSide) {
        float lift = lift(p);
        switch (move) {
            case 1 -> {
                float u = clamp((p - 0.20f) / 0.55f);
                float arc = 4.0f * u * (1.0f - u) * 0.28f;
                float dip = (p > 0.75f && p < 0.88f) ? (float) Math.sin((p - 0.75f) / 0.13f * Math.PI) * 0.06f : 0f;
                matrices.translate(-handSide * 0.20f * lift, 0.05f * lift + arc - dip * 0.30f, 0.06f * lift);
                pivot(matrices, Axis.XP.rotationDegrees(-360.0f * smooth(u)));
                matrices.mulPose(Axis.YP.rotationDegrees(handSide * 180.0f * smooth(u)));
            }
            case 2 -> {
                float u = clamp((p - 0.12f) / 0.76f);
                float hover = (float) Math.sin(p * Math.PI * 4.0) * 0.02f * lift;
                matrices.translate(-handSide * 0.30f * lift, 0.08f * lift + hover, 0.08f * lift);
                pivot(matrices, Axis.XP.rotationDegrees(-12.0f * lift));
                matrices.mulPose(Axis.YP.rotationDegrees(handSide * 360.0f * smooth(u)));
                pivot(matrices, Axis.ZP.rotationDegrees((float) Math.sin(p * Math.PI * 2.0) * 7.0f * lift));
            }
            case 3 -> {
                float u = clamp((p - 0.14f) / 0.66f) * 2.0f;
                float hop = u >= 2.0f ? 0f : (float) Math.sin((u % 1.0f) * Math.PI);
                matrices.translate(-handSide * 0.22f * lift, 0.07f * lift + hop * 0.12f, 0.06f * lift);
                matrices.mulPose(Axis.YP.rotationDegrees(handSide * 720.0f * cubicInOut(Math.min(1.0f, u / 2.0f))));
                pivot(matrices, Axis.ZP.rotationDegrees(handSide * hop * 12.0f));
            }
            default -> {
                float u = clamp((p - 0.14f) / 0.70f);
                matrices.translate(-handSide * 0.22f * lift, 0.08f * lift, 0.08f * lift);
                matrices.mulPose(Axis.YP.rotationDegrees(handSide * 720.0f * cubicInOut(u)));
                pivot(matrices, Axis.ZP.rotationDegrees(handSide * ((float) Math.sin(u * Math.PI * 2.0) * 12.0f - 8.0f * lift)));
            }
        }
    }

    public static void renderAura(GuiGraphics g, int sw, int sh) {
        float p = progress();
        Minecraft mc = Minecraft.getInstance();
        if (p < 0f || mc == null || mc.player == null || mc.options == null || !mc.options.getCameraType().isFirstPerson()) return;
        if (TotemLogic.shouldHideParticles()) return;

        float lift = Math.min(1.0f, lift(p));
        float fade = Math.min(1.0f, Math.min(p / 0.12f, (1.0f - p) / 0.12f));
        float cx = side < 0f ? sw * (0.20f + 0.10f * lift) : sw * (0.80f - 0.10f * lift);
        float cy = sh * (0.70f - 0.06f * lift);
        float rad = sh * 0.17f;
        double sec = (System.nanoTime() - startedAt) / 1_000_000_000.0;

        for (int i = 0; i < AURA_COLORS.length; i++) {
            double baseAngle = i * 2.399963;
            double dist = 0.55 + 0.45 * ((i * 0.37) % 1.0);
            double ang = baseAngle + sec * (1.1 + 0.35 * (i % 3)) * (i % 2 == 0 ? 1.0 : -1.0);
            int px = Math.round((float) (cx + Math.cos(ang) * rad * dist));
            int py = Math.round((float) (cy + Math.sin(ang) * rad * dist * 0.8));
            float tw = 0.45f + 0.55f * (float) Math.abs(Math.sin(sec * 5.0 + i * 1.7));
            int col = withAlpha(AURA_COLORS[i], fade * tw);
            if (i % 3 == 0) {
                g.fill(px - 3, py, px + 4, py + 1, col);
                g.fill(px, py - 3, px + 1, py + 4, col);
                g.fill(px - 1, py - 1, px + 2, py + 2, col);
            } else {
                int s = (i % 2 == 0) ? 2 : 1;
                g.fill(px, py, px + s, py + s, col);
            }
        }
        for (int i = 0; i < 16; i++) {
            double life = (sec * (0.55 + 0.08 * (i % 4)) + i / 16.0) % 1.0;
            int px = Math.round((float) (cx + Math.sin(sec * 2.0 + i * 1.3) * rad * 0.6));
            int py = Math.round((float) (cy + rad - life * rad * 2.0));
            int col = withAlpha(AURA_COLORS[(i * 5) % AURA_COLORS.length], fade * (float) (1.0 - life) * 0.8f);
            g.fill(px, py, px + 1, py + 2, col);
        }
    }

    private static int withAlpha(int argb, float a) {
        int al = Math.max(0, Math.min(255, Math.round(((argb >>> 24) & 255) * Math.max(0f, Math.min(1f, a)))));
        return (al << 24) | (argb & 0xFFFFFF);
    }

    private static void pivot(PoseStack m, Quaternionf q) {
        m.translate(0f, PIVOT_Y, 0f);
        m.mulPose(q);
        m.translate(0f, -PIVOT_Y, 0f);
    }

    private static float lift(float p) {
        if (p < 0.16f) return backOut(p / 0.16f);
        if (p > 0.84f) return easeOut((1.0f - p) / 0.16f);
        return 1.0f;
    }

    private static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }
    private static float smooth(float t) { return t * t * (3.0f - 2.0f * t); }

    private static float cubicInOut(float t) {
        return t < 0.5f ? 4.0f * t * t * t : 1.0f - (float) Math.pow(-2.0f * t + 2.0f, 3.0) / 2.0f;
    }

    private static float easeOut(float t) {
        float u = 1.0f - clamp(t);
        return 1.0f - u * u * u;
    }

    private static float backOut(float t) {
        float c = 1.70158f;
        float u = clamp(t) - 1.0f;
        return 1.0f + (c + 1.0f) * u * u * u + c * u * u;
    }
}
