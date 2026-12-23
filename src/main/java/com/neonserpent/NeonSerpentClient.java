package com.neonserpent;

import com.mojang.brigadier.Command;
import com.neonserpent.client.SnakeScreen;
import com.neonserpent.game.SnakeGame;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.network.chat.Component;

/** Client entrypoint for Neon Serpent. */
public final class NeonSerpentClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SnakeGame.get().loadRecords();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.screen instanceof SnakeScreen) {
                SnakeGame.get().clientTick();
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
