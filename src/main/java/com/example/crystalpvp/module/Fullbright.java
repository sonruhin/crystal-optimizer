package com.example.crystalpvp.module;

import com.example.crystalpvp.PvpConfig;
import com.natamus.collective.functions.GameSettingsFunctions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

/**
 * Fullbright rebuilt from Full Brightness Toggle: raise gamma to 15 while the module is on, but
 * never let vanilla write that value into options.txt. The mixin that calls the two save hooks
 * puts the user's own brightness back for the write and restores the boost afterwards.
 */
public final class Fullbright {
    /** Same maximum as the reference mod: 14 % 28 + 1. */
    public static final double MAX_GAMMA = 15.0;
    private static boolean restoreAfterSave;

    private Fullbright() {}

    public static void tick(Minecraft mc) {
        if (mc == null || mc.options == null) return;
        try {
            if (PvpConfig.I.fullbrightEnabled) {
                if (PvpConfig.I.savedGamma < 0) {
                    PvpConfig.I.savedGamma = Math.min(1.0, GameSettingsFunctions.getGamma(mc.options));
                    PvpConfig.save();
                }
                if (GameSettingsFunctions.getGamma(mc.options) != MAX_GAMMA) {
                    GameSettingsFunctions.setGamma(mc.options, MAX_GAMMA);
                }
            } else if (PvpConfig.I.savedGamma >= 0) {
                GameSettingsFunctions.setGamma(mc.options, PvpConfig.I.savedGamma);
                PvpConfig.I.savedGamma = -1;
                PvpConfig.save();
                mc.options.save();
            }
        } catch (Exception ignored) {}
    }

    /** HEAD of Options.save(): write the player's own brightness instead of the 15 boost. */
    public static void onOptionsSaveStart(Options options) {
        if (!PvpConfig.I.fullbrightEnabled || options == null) return;
        if (GameSettingsFunctions.getGamma(options) != MAX_GAMMA) return;
        double saved = PvpConfig.I.savedGamma >= 0
                ? PvpConfig.I.savedGamma
                : Math.min(1.0, GameSettingsFunctions.getGamma(options));
        GameSettingsFunctions.setGamma(options, saved);
        restoreAfterSave = true;
    }

    /** RETURN of Options.save(): put the boost back so the game stays bright. */
    public static void onOptionsSaveEnd(Options options) {
        if (!restoreAfterSave || options == null) return;
        GameSettingsFunctions.setGamma(options, MAX_GAMMA);
        restoreAfterSave = false;
    }
}
