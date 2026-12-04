package com.example.crystalpvp.mixin;

import com.example.crystalpvp.PvpConfig;
import com.example.crystalpvp.module.NameTagPops;
import com.example.crystalpvp.module.TotemLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Inject(method = "getNameTag", at = @At("RETURN"), cancellable = true, require = 0)
    private void crystalpvp$appendPops(Entity entity, CallbackInfoReturnable<Component> cir) {
        Component ret = cir.getReturnValue();
        if (ret == null || !(entity instanceof Player p)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && entity == mc.player) return;
        if (!TotemLogic.enabled() || !PvpConfig.I.nameTagPops) return;
        cir.setReturnValue(NameTagPops.decorate(ret, p));
    }
}
