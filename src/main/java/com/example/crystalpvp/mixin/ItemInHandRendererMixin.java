package com.example.crystalpvp.mixin;

import com.example.crystalpvp.PvpConfig;
import com.example.crystalpvp.Speed;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Item Switch Speed. 0% = vanilla. 100% = the new item is shown instantly.
 * In between, the new item replaces the old one immediately and the hand starts
 * rising from (speed %) of its height instead of from 0 (vanilla lowers fully first).
 * Server packets are never touched.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Shadow private float mainHandHeight;
    @Shadow private float oMainHandHeight;
    @Shadow private float offHandHeight;
    @Shadow private float oOffHandHeight;
    @Shadow private ItemStack mainHandItem;
    @Shadow private ItemStack offHandItem;

    private void crystalpvp$sync() {
        int sp = PvpConfig.effectiveSpeed(Speed.ITEM_SWITCH);
        if (sp <= 0) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;

        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        float start = sp >= 100 ? 1.0F : sp / 100.0F;

        if (this.mainHandItem != main) {
            this.mainHandItem = main;
            this.mainHandHeight = start;
            this.oMainHandHeight = start;
        }
        if (this.offHandItem != off) {
            this.offHandItem = off;
            this.offHandHeight = start;
            this.oOffHandHeight = start;
        }
        if (sp >= 100) { // fully instant: also skips the re-equip dip after placing/using an item
            this.mainHandHeight = 1.0F; this.oMainHandHeight = 1.0F;
            this.offHandHeight = 1.0F;  this.oOffHandHeight = 1.0F;
        }
    }

    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private void crystalpvp$onTick(CallbackInfo ci) { crystalpvp$sync(); }

    @Inject(method = "renderHandsWithItems", at = @At("HEAD"), require = 0)
    private void crystalpvp$onRender(CallbackInfo ci) { crystalpvp$sync(); }
}
