package com.example.crystalpvp.module;

import com.example.crystalpvp.PvpConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Totem alarm. Two independent checks, so it works on every server:
 * <ul>
 *   <li>the server's totem entity event (id 35), for you and for other players nearby;</li>
 *   <li>your own totem count dropping while you lose health, for servers that do not send the event.</li>
 * </ul>
 * It also warns while the offhand has no totem (can be switched off).
 */
public final class TotemAlarm {
    private TotemAlarm() {}

    private static long until = 0L;
    private static boolean own = false;

    private static int lastTotemCount = -1;
    private static float lastHealth = -1f;
    private static long lastHurt = 0L;

    /** ClientboundEntityEventPacket with event id 35 (EntityEvent.PROTECTED_FROM_DEATH). */
    public static void onPacket(ClientboundEntityEventPacket packet) {
        try {
            if (!PvpConfig.I.totemAlarm) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.level == null) return;
            Entity e = packet.getEntity(mc.level);
            if (!(e instanceof LivingEntity)) return;
            boolean isOwn = e == mc.player;
            if (!isOwn && !PvpConfig.I.totemAlarmAll) return;
            trigger(isOwn);
        } catch (Exception ignored) {}
    }

    /** Runs every client tick: watches your own totems in case the server sends no event. */
    public static void tick(Minecraft mc) {
        try {
            if (mc == null || mc.player == null || mc.level == null || !PvpConfig.I.totemAlarm) {
                lastTotemCount = -1;
                lastHealth = -1f;
                lastHurt = 0L;
                return;
            }
            Player me = mc.player;
            long now = System.currentTimeMillis();

            int count = countTotems(me);
            float hp = me.getHealth();
            boolean hurt = lastHealth >= 0f && hp < lastHealth - 0.5f;
            if (hurt) lastHurt = now;
            // a pop costs a totem and health: that pair is a real pop, not a drop or a move
            if (lastTotemCount >= 0 && count < lastTotemCount && (hurt || now - lastHurt < 1500L)) {
                trigger(true);
            }
            lastTotemCount = count;
            lastHealth = hp;
        } catch (Exception ignored) {}
    }

    private static int countTotems(Player p) {
        int n = 0;
        var inv = p.getInventory();
        // the container also holds the armor and offhand slots; count the main 36 only
        int main = Math.min(36, inv.getContainerSize());
        for (int i = 0; i < main; i++) {
            ItemStack stack = inv.getItem(i);
            if (isTotem(stack)) n += stack.getCount();
        }
        ItemStack offhand = p.getItemBySlot(EquipmentSlot.OFFHAND);
        if (isTotem(offhand)) n += offhand.getCount();
        return n;
    }

    private static boolean isTotem(ItemStack st) {
        return st != null && !st.isEmpty() && st.is(Items.TOTEM_OF_UNDYING);
    }

    public static void trigger(boolean isOwn) {
        int ms = 1800;
        try { ms = Math.max(300, Math.min(5000, PvpConfig.I.totemAlarmMs)); } catch (Exception ignored) {}
        until = System.currentTimeMillis() + ms;
        own = isOwn;
    }

    /** A totem pop warning is running. */
    public static boolean visible() {
        boolean enabled = true;
        try { enabled = PvpConfig.I.totemAlarm; } catch (Exception ignored) {}
        return enabled && System.currentTimeMillis() < until;
    }

    /** The offhand has no totem (warning turned on in the Modules tab). */
    public static boolean warnMissing() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.player == null || mc.level == null) return false;
            if (!PvpConfig.I.totemAlarm || !PvpConfig.I.totemWarnMissing) return false;
            if (mc.screen != null || mc.options != null && mc.options.hideGui) return false;
            Player p = mc.player;
            if (p.isDeadOrDying() || p.isCreative() || p.isSpectator()) return false;
            return !isTotem(p.getItemBySlot(EquipmentSlot.OFFHAND));
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean isOwn() { return own; }
}
