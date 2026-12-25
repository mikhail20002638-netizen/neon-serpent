package com.neonserpent.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/** Registers play-stage payloads on the common/server side. */
public final class LeaderboardNetworking {
    private LeaderboardNetworking() {
    }

    public static void initialize() {
        PayloadTypeRegistry.playC2S().register(
            LeaderboardPayloads.SubmitScore.TYPE, LeaderboardPayloads.SubmitScore.CODEC);
        PayloadTypeRegistry.playC2S().register(
            LeaderboardPayloads.RequestTop.TYPE, LeaderboardPayloads.RequestTop.CODEC);
        PayloadTypeRegistry.playS2C().register(
            LeaderboardPayloads.TopResponse.TYPE, LeaderboardPayloads.TopResponse.CODEC);
        PayloadTypeRegistry.playS2C().register(
            LeaderboardPayloads.OpenArcade.TYPE, LeaderboardPayloads.OpenArcade.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(
            LeaderboardPayloads.SubmitScore.TYPE,
            (payload, context) -> LeaderboardStorage.submit(context.player(), payload.score())
        );
        ServerPlayNetworking.registerGlobalReceiver(
            LeaderboardPayloads.RequestTop.TYPE,
            (payload, context) -> LeaderboardStorage.sendTop(context.player())
        );

        LeaderboardStorage.initialize();
    }
}
