package com.example.crystalpvp.mixin;

import com.example.crystalpvp.module.ParticleColors;
import net.minecraft.client.particle.TotemParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(TotemParticle.class)
public abstract class TotemParticleMixin {
    @Redirect(
            method = "<init>",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/TotemParticle;setColor(FFF)V"),
            require = 0
    )
    private void crystalpvp$tintParticle(TotemParticle instance, float r, float g, float b) {
        if (!ParticleColors.isTinted()) {
            instance.setColor(r, g, b);
            return;
        }
        int c = ParticleColors.sample();
        instance.setColor(((c >> 16) & 255) / 255.0f, ((c >> 8) & 255) / 255.0f, (c & 255) / 255.0f);
    }
}
