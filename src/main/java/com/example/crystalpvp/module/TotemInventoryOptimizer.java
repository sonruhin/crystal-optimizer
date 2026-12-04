package com.example.crystalpvp.module;

import com.example.crystalpvp.PvpConfig;
import net.minecraft.client.Minecraft;

/** Keeps the active client inventory handler's slot snapshots refreshed to reduce ghost totem state. */
public final class TotemInventoryOptimizer {
    private static boolean serverOptedOut;
    private static boolean externalOptimizerPresent;

    private TotemInventoryOptimizer() {}

    public static void tick(Minecraft mc) {
        if (mc == null || mc.player == null) {
            serverOptedOut = false;
            return;
        }
        if (!PvpConfig.I.totemInventoryOptimizer || serverOptedOut || externalOptimizerPresent) return;
        if (mc.player.containerMenu != null) mc.player.containerMenu.broadcastChanges();
    }

    public static void setServerOptedOut(boolean optedOut) {
        serverOptedOut = optedOut;
    }

    public static void setExternalOptimizerPresent(boolean present) {
        externalOptimizerPresent = present;
    }
}
