package com.example.crystalpvp.mixin;

import com.example.crystalpvp.module.Fullbright;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps the Fullbright boost out of options.txt, exactly like the reference mod. */
@Mixin(value = Options.class, priority = 1001)
public abstract class OptionsMixin {
    @Inject(method = "save()V", at = @At("HEAD"))
    private void crystalpvp$fullbrightSaveStart(CallbackInfo ci) {
        Fullbright.onOptionsSaveStart((Options) (Object) this);
    }

    @Inject(method = "save()V", at = @At("RETURN"))
    private void crystalpvp$fullbrightSaveEnd(CallbackInfo ci) {
        Fullbright.onOptionsSaveEnd((Options) (Object) this);
    }
}
