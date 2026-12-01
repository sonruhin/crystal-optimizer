package com.example.crystalpvp.mixin;

import com.example.crystalpvp.CrystalPvpClient;
import com.example.crystalpvp.PvpConfig;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Yalnız VİZUAL partikul yaradılmasını limitləyir. Server/dünya vəziyyətinə toxunmur -> desync yoxdur.
 * Null qaytarmaq LevelRenderer tərəfindən dəstəklənir (partikul sadəcə əlavə olunmur).
 */
@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {
    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
    private void crystalpvp$limitExplosions(ParticleOptions options, double x, double y, double z,
                                            double vx, double vy, double vz,
                                            CallbackInfoReturnable<Particle> cir) {
        if (!PvpConfig.I.explosionOptimizer) return;
        var type = options.getType();
        if (type == ParticleTypes.EXPLOSION || type == ParticleTypes.EXPLOSION_EMITTER) {
            if (++CrystalPvpClient.explosionParticlesThisTick > PvpConfig.I.explosionParticleCap) {
                cir.setReturnValue(null);
            }
        }
    }
}
