package com.example.crystalpvp.mixin;

import com.example.crystalpvp.CrystalPvpClient;
import com.example.crystalpvp.CustomSounds;
import com.example.crystalpvp.PvpConfig;
import com.example.crystalpvp.SoundCat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1) Per-group mute / volume / custom file (see SoundCat).
 * 2) Groups several explosion sounds played in the same tick (Explosion Optimizer).
 * require = 0: if the signature changes the game still starts, the feature is just inactive.
 */
@Mixin(SoundManager.class)
public abstract class SoundManagerMixin {
    private static boolean crystalpvp$replaying = false;

    @Inject(method = "play", at = @At("HEAD"), cancellable = true, require = 0)
    private void crystalpvp$handle(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        if (crystalpvp$replaying || CrystalPvpClient.bypassSoundHooks) return;
        // An exception here would be thrown inside packet handling and kick the player ("Packet handling error"),
        // so a failure must never escape: log once and fall back to the vanilla sound.
        try {
            crystalpvp$process(sound, cir);
        } catch (Throwable t) {
            if (!crystalpvp$logged) { crystalpvp$logged = true; CrystalPvpClient.LOGGER.warn("Sound hook failed, ignoring", t); }
        }
    }

    private static boolean crystalpvp$logged = false;

    private void crystalpvp$process(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        String path = sound.getIdentifier().getPath();

        SoundCat cat = SoundCat.classify(path, sound.getY());
        if (cat != null) {
            PvpConfig.SoundSetting s = PvpConfig.sound(cat);
            if (!s.enabled || s.volume <= 0) {
                cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
                return;
            }
            float range = cat == SoundCat.ANCHOR_EXPLODE || cat == SoundCat.CRYSTAL_EXPLODE ? 48f : 24f;
            if (CustomSounds.tryPlay(s, sound.getX(), sound.getY(), sound.getZ(), range)) {
                cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED); // custom file replaces the vanilla sound
                return;
            }
            if (s.volume != 100 && sound instanceof AbstractSoundInstance) {
                AbstractSoundInstanceAccessor acc = (AbstractSoundInstanceAccessor) (Object) sound;
                float mult = Math.min(1f, s.volume / 100f);
                acc.crystalpvp$setVolume(acc.crystalpvp$getVolume() * mult);
                if (s.volume > 100) crystalpvp$boost(sound, acc.crystalpvp$getPitch(), (s.volume - 100) / 100f);
            }
        }

        if (PvpConfig.I.explosionOptimizer && "entity.generic.explode".equals(path)) {
            if (++CrystalPvpClient.explosionSoundsThisTick > PvpConfig.I.explosionSoundCap) {
                cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
            }
        }
    }

    // Minecraft clamps a single sound to 100%, so values above that are made by layering a second copy.
    private void crystalpvp$boost(SoundInstance sound, float pitch, float extra) {
        try {
            crystalpvp$replaying = true;
            SoundEvent ev = SoundEvent.createVariableRangeEvent(sound.getIdentifier());
            Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(ev, sound.getSource(),
                    Math.min(1f, extra), pitch, RandomSource.create(), sound.getX(), sound.getY(), sound.getZ()));
        } catch (Throwable ignored) {
        } finally {
            crystalpvp$replaying = false;
        }
    }
}
