package com.example.crystalpvp.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MouseHandler.class)
public interface MouseHandlerAccessor {
    @Accessor("accumulatedDX")
    void setAccumulatedDX(double value);

    @Accessor("accumulatedDX")
    double accumulatedDX();

    @Accessor("accumulatedDY")
    void setAccumulatedDY(double value);

    @Accessor("accumulatedDY")
    double accumulatedDY();
}
