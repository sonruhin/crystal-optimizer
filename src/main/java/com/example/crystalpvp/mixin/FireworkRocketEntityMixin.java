package com.example.crystalpvp.mixin;

import com.example.crystalpvp.module.CrosshairOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Fireworks;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FireworkRocketEntity.class)
public abstract class FireworkRocketEntityMixin {
    @Shadow private int life;
    @Shadow @Nullable private LivingEntity attachedToEntity;

    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private void crystalpvp$trackRocketProgress(CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || attachedToEntity != mc.player
                || !mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) return;
        Fireworks fireworks = ((FireworkRocketEntity) (Object) this).getItem().get(DataComponents.FIREWORKS);
        CrosshairOverlay.onFireworkTick(life, fireworks == null ? 0 : fireworks.flightDuration(), attachedToEntity);
    }
}
