package com.neonserpent;

import com.mojang.brigadier.Command;
import com.neonserpent.client.SnakeScreen;
import com.neonserpent.client.LeaderboardScreen;
import com.neonserpent.network.LeaderboardPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import com.neonserpent.game.SnakeGame;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;

/** Client entrypoint for Neon Serpent. */
public final class NeonSerpentClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SnakeGame.get().loadRecords();

        ClientPlayNetworking.registerGlobalReceiver(
            LeaderboardPayloads.TopResponse.TYPE,
            (payload, context) -> Minecraft.getInstance().execute(
                () -> LeaderboardScreen.receiveServerEntries(payload.serializedEntries()))
        );

        ClientPlayNetworking.registerGlobalReceiver(
            LeaderboardPayloads.OpenArcade.TYPE,
            (payload, context) -> Minecraft.getInstance().execute(
                () -> Minecraft.getInstance().setScreen(new SnakeScreen()))
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.screen instanceof SnakeScreen) {
                SnakeGame.get().clientTick();
                if (client.player != null) {
                    for (var reward : SnakeGame.get().drainPendingRewards()) {
                        String itemId = BuiltInRegistries.ITEM.getKey(reward.item()).toString();
                        client.player.connection.sendCommand("give @s " + itemId + " " + reward.amount());
                        client.player.displayClientMessage(Component.literal(
                            "§bNeon Serpent §7» §fReward: §e" + reward.label()
                        ), false);
                    }
                }
            }

            // Submit newly recorded runs to the current world's shared TOP table.
            if (client.player != null
                && ClientPlayNetworking.canSend(LeaderboardPayloads.SubmitScore.TYPE)) {
                int pendingScore = SnakeGame.get().drainPendingServerSubmission();
                if (pendingScore > 0) {
                    ClientPlayNetworking.send(new LeaderboardPayloads.SubmitScore(pendingScore));
                }
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("snake").executes(context -> {
                var client = context.getSource().getClient();
                context.getSource().sendFeedback(Component.literal("Neon Serpent: opening arcade..."));
                client.execute(() -> client.setScreen(new SnakeScreen()));
                return Command.SINGLE_SUCCESS;
            }))
        );
    }
}
