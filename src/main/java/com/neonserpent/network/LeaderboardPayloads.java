package com.neonserpent.network;

import com.neonserpent.NeonSerpent;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Small custom payloads used to submit scores and request the current world's TOP 10. */
public final class LeaderboardPayloads {
    private LeaderboardPayloads() {
    }

    public record SubmitScore(int score) implements CustomPacketPayload {
        public static final Type<SubmitScore> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(NeonSerpent.MOD_ID, "submit_score")
        );
        public static final StreamCodec<RegistryFriendlyByteBuf, SubmitScore> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, SubmitScore::score, SubmitScore::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** A zero-valued request id keeps the request packet explicit and extensible. */
    public record RequestTop(int requestId) implements CustomPacketPayload {
        public static final Type<RequestTop> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(NeonSerpent.MOD_ID, "request_top")
        );
        public static final StreamCodec<RegistryFriendlyByteBuf, RequestTop> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, RequestTop::requestId, RequestTop::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server confirmation telling the client to open the arcade cabinet screen. */
    public record OpenArcade(int marker) implements CustomPacketPayload {
        public static final Type<OpenArcade> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(NeonSerpent.MOD_ID, "open_arcade")
        );
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenArcade> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, OpenArcade::marker, OpenArcade::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record TopResponse(String serializedEntries) implements CustomPacketPayload {
        public static final Type<TopResponse> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(NeonSerpent.MOD_ID, "top_response")
        );
        public static final StreamCodec<RegistryFriendlyByteBuf, TopResponse> CODEC =
            StreamCodec.composite(ByteBufCodecs.stringUtf8(2048),
                TopResponse::serializedEntries, TopResponse::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
