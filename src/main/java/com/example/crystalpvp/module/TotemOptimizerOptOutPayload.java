package com.example.crystalpvp.module;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Optional server signal used by Totem Optimizer-compatible servers to disable local refreshes. */
public record TotemOptimizerOptOutPayload(boolean disabled) implements CustomPacketPayload {
    public static final Type<TotemOptimizerOptOutPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("totemoptimizer", "antighost_optout"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TotemOptimizerOptOutPayload> CODEC =
            StreamCodec.of((buf, payload) -> buf.writeBoolean(payload.disabled), buf -> new TotemOptimizerOptOutPayload(buf.readBoolean()));

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
