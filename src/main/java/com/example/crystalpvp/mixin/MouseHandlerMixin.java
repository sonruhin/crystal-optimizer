package com.example.crystalpvp.mixin;

import com.example.crystalpvp.module.HudOverlay;
import com.example.crystalpvp.module.ZoomModule;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Inject(method = "handleAccumulatedMovement", at = @At("HEAD"), require = 0)
    private void crystalpvp$scaleMouseMovement(CallbackInfo ci) {
        float f = ZoomModule.mouseFactor();
        if (f != 1f) {
            MouseHandlerAccessor self = (MouseHandlerAccessor) this;
            self.setAccumulatedDX(self.accumulatedDX() * f);
            self.setAccumulatedDY(self.accumulatedDY() * f);
        }
    }

    @Inject(method = "onButton", at = @At("HEAD"), require = 0)
    private void crystalpvp$onButton(long window, MouseButtonInfo input, int action, CallbackInfo ci) {
        if (action == GLFW.GLFW_PRESS && input != null) HudOverlay.onClick(input.button());
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true, require = 0)
    private void crystalpvp$onScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (vertical != 0.0 && ZoomModule.onScroll(vertical)) {
            ci.cancel();
        }
    }
}
