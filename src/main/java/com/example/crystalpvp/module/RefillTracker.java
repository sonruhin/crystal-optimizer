package com.example.crystalpvp.module;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;

/** Measures how quickly the player refills a Totem of Undying into their offhand after popping. */
public final class RefillTracker {
    private RefillTracker() {}

    public static final long GIVE_UP_MS = 5000L;
    private static final long STILL_HELD_MS = 1500L;
    private static long popNanos = -1L;
    private static boolean emptied = false;

    public static void onOwnPop() {
        popNanos = System.nanoTime();
        emptied = false;
    }

    public static void update() {
        if (popNanos < 0L) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null) {
            popNanos = -1L;
            return;
        }
        long ms = (System.nanoTime() - popNanos) / 1_000_000L;
        if (ms > GIVE_UP_MS) {
            popNanos = -1L;
            return;
        }
        boolean offhandTotem = mc.player.getOffhandItem().getItem() == Items.TOTEM_OF_UNDYING;
        if (!emptied) {
            if (!offhandTotem) emptied = true;
            else if (ms > STILL_HELD_MS) popNanos = -1L;
        } else if (offhandTotem) {
            popNanos = -1L;
            TotemStats.recordRefill(ms);
        }
    }
}
