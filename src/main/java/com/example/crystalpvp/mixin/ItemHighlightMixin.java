package com.example.crystalpvp.mixin;

import com.example.crystalpvp.PvpConfig;
import com.example.crystalpvp.module.TotemLogic;
import com.example.crystalpvp.ui.Gfx;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
public abstract class ItemHighlightMixin {
    @Inject(
            method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;III)V",
            at = @At("HEAD"),
            require = 0
    )
    private void crystalpvp$highlightTotem(LivingEntity entity, Level level, ItemStack stack,
                                           int x, int y, int seed, CallbackInfo ci) {
        if (stack.isEmpty() || stack.getItem() != Items.TOTEM_OF_UNDYING) return;
        if (!TotemLogic.enabled() || !PvpConfig.I.highlightTotems) return;
        int col = (Gfx.ACCENT & 0xFFFFFF) | 0x5C000000;
        GuiGraphics g = (GuiGraphics) (Object) this;
        g.fill(x + 1, y, x + 15, y + 16, col);
        g.fill(x, y + 1, x + 1, y + 15, col);
        g.fill(x + 15, y + 1, x + 16, y + 15, col);
    }
}
