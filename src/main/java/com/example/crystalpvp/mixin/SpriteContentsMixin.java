package com.example.crystalpvp.mixin;

import com.example.crystalpvp.module.TotemSkins;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Optional;

@Mixin(SpriteContents.class)
public abstract class SpriteContentsMixin {
    @Inject(
            method = "<init>(Lnet/minecraft/resources/Identifier;Lnet/minecraft/client/resources/metadata/animation/FrameSize;Lcom/mojang/blaze3d/platform/NativeImage;Ljava/util/Optional;Ljava/util/List;Ljava/util/Optional;)V",
            at = @At("TAIL"),
            require = 0
    )
    private void crystalpvp$paintTotemSkin(Identifier id, FrameSize frameSize, NativeImage image,
                                           Optional<?> animation, List<?> supplementary,
                                           Optional<?> metadata, CallbackInfo ci) {
        TotemSkins.paint(id, image, frameSize.width(), frameSize.height());
    }
}
