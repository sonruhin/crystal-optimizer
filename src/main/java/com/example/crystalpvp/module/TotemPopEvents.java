package com.example.crystalpvp.module;

import com.example.crystalpvp.PvpConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Central handler for totem pop entity events (event id 35). */
public final class TotemPopEvents {
    private TotemPopEvents() {}

    public static void onTotemPop(Entity entity) {
        if (entity == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && entity == mc.player) {
            TotemStats.recordOwnPop();
            WarningHud.onOwnTotemPop();
            RefillTracker.onOwnPop();
            if (PvpConfig.I.totemAlarm) TotemAlarm.trigger(true);
        } else if (entity instanceof Player p) {
            TotemStats.recordOtherPop();
            NameTagPops.onPop(p);
            if (PvpConfig.I.totemAlarm && PvpConfig.I.totemAlarmAll) TotemAlarm.trigger(false);
        }
    }
}
