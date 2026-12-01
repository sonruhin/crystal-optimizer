package com.example.crystalpvp.mixin;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Raw field access. Do NOT call SoundInstance#getVolume()/getPitch() before the sound is resolved:
 * they dereference the not yet loaded Sound and throw a NullPointerException.
 */
@Mixin(AbstractSoundInstance.class)
public interface AbstractSoundInstanceAccessor {
    @Accessor("volume") float crystalpvp$getVolume();
    @Accessor("volume") void crystalpvp$setVolume(float v);
    @Accessor("pitch") float crystalpvp$getPitch();
}
