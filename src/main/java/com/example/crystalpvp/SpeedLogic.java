package com.example.crystalpvp;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Decides which speed parameter applies to the action that is about to happen.
 * Only the client side delays (rightClickDelay / missTime) are touched; no packets are changed.
 */
public final class SpeedLogic {
    private SpeedLogic() {}

    public static int clientTicks = 0;
    private static int lastCrystalActivity = -1000;
    private static Speed pendingUse = null;

    public static void beginUse(Minecraft mc) {
        pendingUse = classifyUse(mc);
        if (pendingUse == Speed.OBSIDIAN_PLACE || pendingUse == Speed.CRYSTAL_PLACE) lastCrystalActivity = clientTicks;
    }

    /** @return the new rightClickDelay, or -1 to keep vanilla */
    public static int finishUse() {
        Speed s = pendingUse;
        pendingUse = null;
        if (s == null) return -1;
        return s.delayTicks(PvpConfig.effectiveSpeed(s));
    }

    public static void afterAttack(Minecraft mc) {
        HitResult hr = mc.hitResult;
        if (hr instanceof EntityHitResult ehr && ehr.getEntity() instanceof EndCrystal) {
            lastCrystalActivity = clientTicks;
            return;
        }
        // Vanilla sets missTime = 10 after a miss. Only relax it while crystal PvP is going on (last 3 seconds).
        if (mc.missTime == 10 && clientTicks - lastCrystalActivity <= 60) {
            mc.missTime = Speed.CRYSTAL_BREAK.delayTicks(PvpConfig.effectiveSpeed(Speed.CRYSTAL_BREAK));
        }
    }

    private static Speed classifyUse(Minecraft mc) {
        if (mc.player == null || mc.level == null) return null;
        ItemStack held = mc.player.getMainHandItem();
        HitResult hr = mc.hitResult;
        if (hr instanceof BlockHitResult bhr && hr.getType() == HitResult.Type.BLOCK) {
            BlockState st = mc.level.getBlockState(bhr.getBlockPos());
            if (st.getBlock() instanceof RespawnAnchorBlock) {
                int charge = st.getValue(RespawnAnchorBlock.CHARGE);
                if (held.is(Items.GLOWSTONE) && charge < RespawnAnchorBlock.MAX_CHARGES) return Speed.ANCHOR_CHARGE;
                if (charge > 0) return Speed.ANCHOR_EXPLODE;
            }
        }
        if (held.is(Items.OBSIDIAN)) return Speed.OBSIDIAN_PLACE;
        if (held.is(Items.GLOWSTONE)) return Speed.GLOWSTONE_PLACE;
        if (held.is(Items.RESPAWN_ANCHOR)) return Speed.ANCHOR_PLACE;
        if (held.is(Items.END_CRYSTAL)) return Speed.CRYSTAL_PLACE;
        return null;
    }
}
