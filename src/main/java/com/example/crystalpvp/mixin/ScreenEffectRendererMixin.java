package com.example.crystalpvp.mixin;

import com.example.crystalpvp.module.TotemLogic;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.joml.Quaternionfc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {
    @ModifyConstant(method = "renderItemActivationAnimation", constant = @Constant(floatValue = 0.8f), require = 0)
    private float crystalpvp$scaleFloatingItem(float original) {
        return original * TotemLogic.popScaleMultiplier();
    }

    @ModifyConstant(method = "tick", constant = @Constant(intValue = 40), require = 0)
    private int crystalpvp$setFloatingItemDuration(int originalDuration) {
        return TotemLogic.popDurationTicks();
    }

    @ModifyConstant(method = "renderItemActivationAnimation", constant = @Constant(intValue = 40), require = 0)
    private int crystalpvp$useFloatingItemDurationForAge(int originalDuration) {
        return TotemLogic.popDurationTicks();
    }

    @ModifyConstant(method = "renderItemActivationAnimation", constant = @Constant(floatValue = 40.0f), require = 0)
    private float crystalpvp$useFloatingItemDurationForProgress(float originalDuration) {
        return (float) TotemLogic.popDurationTicks();
    }

    @Redirect(
            method = "renderItemActivationAnimation",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionfc;)V"),
            require = 0
    )
    private void crystalpvp$toggleFloatingItemRotation(PoseStack matrices, Quaternionfc quaternion) {
        if (TotemLogic.shouldRotate()) matrices.mulPose(quaternion);
    }

    @Redirect(
            method = "renderItemActivationAnimation",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"),
            require = 0
    )
    private void crystalpvp$adjustFloatingItemPosition(PoseStack matrices, float x, float y, float z) {
        float xOff = TotemLogic.popXOffset();
        float yOff = TotemLogic.popYOffset();
        if (TotemLogic.shouldFlyIn()) {
            matrices.translate(x + xOff, y + yOff, z);
        } else {
            matrices.translate(xOff, yOff, z);
        }
    }
}
