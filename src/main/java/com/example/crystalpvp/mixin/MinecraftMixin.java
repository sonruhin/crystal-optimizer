package com.example.crystalpvp.mixin;

import com.example.crystalpvp.SpeedLogic;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow private int rightClickDelay;

    @Inject(method = "startUseItem", at = @At("HEAD"), require = 0)
    private void crystalpvp$useHead(CallbackInfo ci) {
        SpeedLogic.beginUse((Minecraft) (Object) this);
    }

    // RETURN (not TAIL): startUseItem has several early returns.
    @Inject(method = "startUseItem", at = @At("RETURN"), require = 0)
    private void crystalpvp$useReturn(CallbackInfo ci) {
        int d = SpeedLogic.finishUse();
        // vanilla just set it to 4 (it was 0 when the method started)
        if (d >= 0 && this.rightClickDelay == 4) this.rightClickDelay = d;
    }

    @Inject(method = "startAttack", at = @At("RETURN"), require = 0)
    private void crystalpvp$attackReturn(CallbackInfoReturnable<Boolean> cir) {
        SpeedLogic.afterAttack((Minecraft) (Object) this);
    }
}
