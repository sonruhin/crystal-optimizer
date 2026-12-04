package com.example.crystalpvp.mixin;

import com.example.crystalpvp.module.CrosshairOverlay;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsExtractorMixin {
    @Unique private boolean crystalpvp$relocatingAttackIndicator;

    @Shadow public abstract int guiWidth();
    @Shadow public abstract int guiHeight();
    @Shadow public abstract void blitSprite(RenderPipeline pipeline, Identifier sprite, int x, int y,
                                            int width, int height, int color);
    @Shadow public abstract void blitSprite(RenderPipeline pipeline, Identifier sprite, int textureWidth,
                                            int textureHeight, int u, int v, int x, int y,
                                            int width, int height, int color);

    @Inject(method = "blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void crystalpvp$moveAttackIndicator(RenderPipeline pipeline, Identifier sprite, int x, int y,
                                                int width, int height, int color, CallbackInfo ci) {
        relocate(pipeline, sprite, x, y, width, height, color, ci);
    }

    @Inject(method = "blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIIII)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void crystalpvp$moveAttackIndicatorProgress(RenderPipeline pipeline, Identifier sprite,
                                                        int textureWidth, int textureHeight, int u, int v,
                                                        int x, int y, int width, int height, int color,
                                                        CallbackInfo ci) {
        int nextY = CrosshairOverlay.movedAttackIndicatorY(guiWidth(), guiHeight(), y);
        if (crystalpvp$relocatingAttackIndicator || !sprite.getPath().contains("hud/crosshair_attack") || nextY < 0) return;
        ci.cancel();
        crystalpvp$relocatingAttackIndicator = true;
        try {
            blitSprite(pipeline, sprite, textureWidth, textureHeight, u, v, x, nextY, width, height, color);
        } finally {
            crystalpvp$relocatingAttackIndicator = false;
        }
    }

    private void relocate(RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height,
                         int color, CallbackInfo ci) {
        int nextY = CrosshairOverlay.movedAttackIndicatorY(guiWidth(), guiHeight(), y);
        if (crystalpvp$relocatingAttackIndicator || !sprite.getPath().contains("hud/crosshair_attack") || nextY < 0) return;
        ci.cancel();
        crystalpvp$relocatingAttackIndicator = true;
        try {
            blitSprite(pipeline, sprite, x, nextY, width, height, color);
        } finally {
            crystalpvp$relocatingAttackIndicator = false;
        }
    }
}
