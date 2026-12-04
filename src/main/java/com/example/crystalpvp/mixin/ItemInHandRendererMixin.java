package com.example.crystalpvp.mixin;

import com.example.crystalpvp.PvpConfig;
import com.example.crystalpvp.Speed;
import com.example.crystalpvp.module.TotemInspect;
import com.example.crystalpvp.module.TotemLogic;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1) Item Switch Speed (0% = vanilla, 100% = instant).
 * 2) Held totem scaling & inspect animation.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Shadow private float mainHandHeight;
    @Shadow private float oMainHandHeight;
    @Shadow private float offHandHeight;
    @Shadow private float oOffHandHeight;
    @Shadow private ItemStack mainHandItem;
    @Shadow private ItemStack offHandItem;

    @Unique private boolean crystalpvp$heldTotem;
    @Unique private float crystalpvp$side = 1.0f;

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
        if (sp >= 100) {
            this.mainHandHeight = 1.0F; this.oMainHandHeight = 1.0F;
            this.offHandHeight = 1.0F;  this.oOffHandHeight = 1.0F;
        }
    }

    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private void crystalpvp$onTick(CallbackInfo ci) { crystalpvp$sync(); }

    @Inject(method = "renderHandsWithItems", at = @At("HEAD"), require = 0)
    private void crystalpvp$onRender(CallbackInfo ci) { crystalpvp$sync(); }

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), require = 0)
    private void crystalpvp$beginHeldTotemRender(AbstractClientPlayer player, float partialTick, float pitch,
                                                 InteractionHand hand, float swing, ItemStack stack, float equip,
                                                 PoseStack matrices, SubmitNodeCollector collector, int light,
                                                 CallbackInfo ci) {
        crystalpvp$heldTotem = stack.getItem() == Items.TOTEM_OF_UNDYING;
        boolean mainRight = player.getMainArm() == HumanoidArm.RIGHT;
        crystalpvp$side = ((hand == InteractionHand.MAIN_HAND) == mainRight) ? 1.0f : -1.0f;
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"), require = 0)
    private void crystalpvp$endHeldTotemRender(AbstractClientPlayer player, float partialTick, float pitch,
                                               InteractionHand hand, float swing, ItemStack stack, float equip,
                                               PoseStack matrices, SubmitNodeCollector collector, int light,
                                               CallbackInfo ci) {
        crystalpvp$heldTotem = false;
    }

    @Redirect(
            method = "renderArmWithItem",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"),
            require = 0
    )
    private void crystalpvp$renderHeldTotem(ItemInHandRenderer renderer, LivingEntity entity, ItemStack stack,
                                            ItemDisplayContext context, PoseStack matrices,
                                            SubmitNodeCollector collector, int light) {
        if (!crystalpvp$heldTotem) {
            renderer.renderItem(entity, stack, context, matrices, collector, light);
            return;
        }
        float scale = TotemLogic.heldTotemScale();
        float inspect = TotemInspect.progress();
        if (scale == 1.0f && inspect < 0f) {
            renderer.renderItem(entity, stack, context, matrices, collector, light);
            return;
        }
        matrices.pushPose();
        if (inspect >= 0f) TotemInspect.apply(matrices, inspect, crystalpvp$side);
        if (scale != 1.0f) matrices.scale(scale, scale, scale);
        renderer.renderItem(entity, stack, context, matrices, collector, light);
        matrices.popPose();
    }
}
