package com.example.crystalpvp.mixin;

import com.example.crystalpvp.module.TotemLogic;
import com.example.crystalpvp.module.TotemPopEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import com.example.crystalpvp.module.CrosshairOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Unique private boolean crystalpvp$isTotemEvent;

    @Inject(method = "handleGameEvent", at = @At("HEAD"), require = 0)
    private void crystalpvp$detectArrowHit(ClientboundGameEventPacket packet, CallbackInfo ci) {
        if (packet.getEvent() == ClientboundGameEventPacket.PLAY_ARROW_HIT_SOUND) {
            CrosshairOverlay.onArrowHit();
        }
    }

    /**
     * PLAY_ARROW_HIT_SOUND is only sent for arrows hitting players, so a mob hit (and some
     * servers) never showed the hitmarker. The damage event names the arrow and the entity it
     * hit, so trigger the same marker for every living target our own arrow damages.
     */
    @Inject(method = "handleDamageEvent", at = @At("HEAD"), require = 0)
    private void crystalpvp$detectArrowDamage(ClientboundDamageEventPacket packet, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null || mc.player == null) return;
        if (!(mc.level.getEntity(packet.entityId()) instanceof LivingEntity)) return;
        DamageSource source = packet.getSource(mc.level);
        Entity direct = source == null ? null : source.getDirectEntity();
        if (direct instanceof AbstractArrow arrow && arrow.getOwner() == mc.player) {
            CrosshairOverlay.onArrowHit();
        }
    }

    @Inject(method = "handleEntityEvent", at = @At("HEAD"), require = 0)
    private void crystalpvp$detectTotemEvent(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        crystalpvp$isTotemEvent = packet.getEventId() == EntityEvent.PROTECTED_FROM_DEATH;
        if (!crystalpvp$isTotemEvent) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.level != null) {
            Entity entity = packet.getEntity(mc.level);
            TotemPopEvents.onTotemPop(entity);
        }
    }

    @Inject(method = "handleEntityEvent", at = @At("RETURN"), require = 0)
    private void crystalpvp$clearTotemEvent(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        crystalpvp$isTotemEvent = false;
    }

    @Redirect(
            method = "handleEntityEvent",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/ParticleEngine;createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;I)V"),
            require = 0
    )
    private void crystalpvp$onTotemParticles(ParticleEngine engine, Entity entity, ParticleOptions particleData, int maxAge) {
        if (!crystalpvp$isTotemEvent) {
            engine.createTrackingEmitter(entity, particleData, maxAge);
            return;
        }
        int age = TotemLogic.particleMaxAge(maxAge);
        if (age > 0) engine.createTrackingEmitter(entity, particleData, age);
    }
}
