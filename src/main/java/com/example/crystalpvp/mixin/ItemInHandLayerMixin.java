package com.example.crystalpvp.mixin;

import com.example.crystalpvp.PvpConfig;
import com.example.crystalpvp.module.TotemLogic;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {
    @Inject(
            method = "submitArmWithItem",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"),
            require = 0
    )
    private void crystalpvp$scaleThirdPersonTotem(ArmedEntityRenderState state, ItemStackRenderState itemState,
                                                  ItemStack stack, HumanoidArm arm, PoseStack matrices,
                                                  SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (stack.getItem() != Items.TOTEM_OF_UNDYING || !(state instanceof AvatarRenderState avatar)) return;
        Minecraft mc = Minecraft.getInstance();
        boolean self = mc != null && mc.player != null && avatar.id == mc.player.getId();
        if (self ? !PvpConfig.I.thirdPersonTotem : !PvpConfig.I.otherPlayersTotem) return;
        float s = TotemLogic.heldTotemScale();
        if (s != 1.0f) matrices.scale(s, s, s);
    }
}
