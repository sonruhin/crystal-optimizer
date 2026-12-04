package com.example.crystalpvp.module;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Tracks other players' totem pops and decorates their nametag with [N]. */
public final class NameTagPops {
    private NameTagPops() {}

    private static final long FORGET_MS = 120_000L;
    private static final Map<UUID, int[]> POPS = new HashMap<>();
    private static final Map<UUID, Long> SEEN = new HashMap<>();
    private static Object lastLevel = null;

    public static void onPop(Player player) {
        if (player == null) return;
        UUID id = player.getUUID();
        POPS.computeIfAbsent(id, k -> new int[1])[0]++;
        SEEN.put(id, System.currentTimeMillis());
    }

    public static void tick(Minecraft mc) {
        if (mc == null) return;
        if (mc.level != lastLevel) {
            POPS.clear();
            SEEN.clear();
        }
        lastLevel = mc.level;
        if (mc.level == null || POPS.isEmpty()) return;

        long now = System.currentTimeMillis();
        POPS.keySet().removeIf(id -> {
            Player p = mc.level.getPlayerByUUID(id);
            if (p != null) {
                if (p.isDeadOrDying()) {
                    SEEN.remove(id);
                    return true;
                }
                SEEN.put(id, now);
                return false;
            }
            Long t = SEEN.get(id);
            if (t != null && now - t > FORGET_MS) {
                SEEN.remove(id);
                return true;
            }
            return false;
        });
    }

    public static Component decorate(Component base, Player player) {
        if (base == null || player == null) return base;
        int[] arr = POPS.get(player.getUUID());
        if (arr == null || arr[0] <= 0) return base;
        int count = arr[0];
        int color = count <= 2 ? 0xF5D66E : count <= 4 ? 0xF59F4E : 0xF05F5A;
        return base.copy().append(Component.literal(" [" + count + "]").withColor(color));
    }

    public static void clear() {
        POPS.clear();
        SEEN.clear();
    }
}
