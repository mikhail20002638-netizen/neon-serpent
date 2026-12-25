package com.neonserpent;

import com.mojang.brigadier.Command;
import com.neonserpent.client.SnakeScreen;
import com.neonserpent.client.LeaderboardScreen;
import com.neonserpent.network.LeaderboardPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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

        // Open the game immediately on the client when the cabinet is used.
        // SUCCESS also sends the normal block-interaction packet to the server.
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!world.isClientSide() || hand != InteractionHand.MAIN_HAND
                || player.isSpectator()
                || world.getBlockState(hitResult.getBlockPos()).getBlock() != NeonSerpent.NEON_ARCADE_BLOCK) {
                return InteractionResult.PASS;
            }
            Minecraft.getInstance().setScreen(new SnakeScreen());
            return InteractionResult.SUCCESS;
        });


        ClientPlayNetworking.registerGlobalReceiver(
            LeaderboardPayloads.TopResponse.TYPE,
            (payload, context) -> Minecraft.getInstance().execute(
                () -> LeaderboardScreen.receiveServerEntries(payload.serializedEntries()))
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
