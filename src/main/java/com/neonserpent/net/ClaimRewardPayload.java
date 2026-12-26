package com.neonserpent.net;

import com.neonserpent.NeonSerpent;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client request for a whitelisted Snake reward. The server validates every field. */
public record ClaimRewardPayload(Identifier itemId, int amount) implements CustomPacketPayload {
    public static final Type<ClaimRewardPayload> TYPE = new Type<>(
        Identifier.fromNamespaceAndPath(NeonSerpent.MOD_ID, "claim_reward")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, ClaimRewardPayload> CODEC =
        StreamCodec.composite(
            Identifier.STREAM_CODEC, ClaimRewardPayload::itemId,
            ByteBufCodecs.VAR_INT, ClaimRewardPayload::amount,
            ClaimRewardPayload::new
        );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
