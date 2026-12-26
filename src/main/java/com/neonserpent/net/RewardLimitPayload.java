package com.neonserpent.net;

import com.neonserpent.NeonSerpent;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server-to-client update for the current player's daily reward allowance. */
public record RewardLimitPayload(int remainingRewards) implements CustomPacketPayload {
    public static final Type<RewardLimitPayload> TYPE = new Type<>(
        Identifier.fromNamespaceAndPath(NeonSerpent.MOD_ID, "reward_limit")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, RewardLimitPayload> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RewardLimitPayload::remainingRewards,
            RewardLimitPayload::new
        );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
