package com.neonserpent;

import com.mojang.brigadier.Command;
import com.neonserpent.client.SnakeScreen;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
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


        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            HeldTorchLight.tick(client);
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

    /**
     * Client-only moving light source for vanilla torches held in either hand.
     * It uses an invisible light block in an otherwise empty client-side cell
     * and restores the original block state as soon as the light moves or stops.
     */
    private static final class HeldTorchLight {
        private static ClientLevel lightWorld;
        private static BlockPos lightPos;
        private static BlockState originalState;
        private static BlockState placedState;

        private static void tick(Minecraft client) {
            ClientLevel currentWorld = client.level;
            LocalPlayer player = client.player;
            if (currentWorld == null || player == null) {
                removeLight();
                return;
            }

            int lightLevel = Math.max(torchLightLevel(player.getMainHandItem().getItem()),
                torchLightLevel(player.getOffhandItem().getItem()));
            if (lightLevel == 0) {
                removeLight();
                return;
            }

            double x = player.getX();
            double y = player.getY() + player.getBbHeight() * 0.55;
            double z = player.getZ();
            BlockPos target = findLightPosition(currentWorld, x, y, z);
            if (target == null) {
                removeLight();
                return;
            }

            BlockState newLightState = Blocks.LIGHT.defaultBlockState()
                .setValue(LightBlock.LEVEL, lightLevel);
            if (lightWorld == currentWorld && target.equals(lightPos)
                && newLightState.equals(placedState)
                && currentWorld.getBlockState(target).equals(placedState)) {
                return;
            }

            removeLight();
            BlockState previous = currentWorld.getBlockState(target);
            if (!previous.isAir()) {
                return;
            }

            int updateFlags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
            if (currentWorld.setBlock(target, newLightState, updateFlags)) {
                lightWorld = currentWorld;
                lightPos = target;
                originalState = previous;
                placedState = newLightState;
            }
        }

        private static int torchLightLevel(net.minecraft.world.item.Item item) {
            if (item == Items.TORCH) return 14;
            if (item == Items.SOUL_TORCH) return 10;
            if (item == Items.REDSTONE_TORCH) return 7;
            return 0;
        }

        private static BlockPos findLightPosition(ClientLevel world, double x, double y, double z) {
            // Keep the existing source while it remains close to the player.
            if (lightWorld == world && lightPos != null && placedState != null
                && world.getBlockState(lightPos).equals(placedState)) {
                double dx = lightPos.getX() + 0.5 - x;
                double dy = lightPos.getY() + 0.5 - y;
                double dz = lightPos.getZ() + 0.5 - z;
                if (dx * dx + dy * dy + dz * dz <= 2.25) {
                    return lightPos;
                }
            }

            BlockPos center = BlockPos.containing(x, y, z);
            BlockPos best = null;
            double bestDistance = Double.MAX_VALUE;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos candidate = center.offset(dx, dy, dz);
                        if (!world.hasChunkAt(candidate) || !world.getBlockState(candidate).isAir()) {
                            continue;
                        }
                        double px = candidate.getX() + 0.5 - x;
                        double py = candidate.getY() + 0.5 - y;
                        double pz = candidate.getZ() + 0.5 - z;
                        double distance = px * px + py * py + pz * pz;
                        if (distance < bestDistance) {
                            best = candidate;
                            bestDistance = distance;
                        }
                    }
                }
            }
            return best;
        }

        private static void removeLight() {
            if (lightWorld != null && lightPos != null && originalState != null && placedState != null
                && lightWorld.getBlockState(lightPos).equals(placedState)) {
                lightWorld.setBlock(lightPos, originalState,
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            lightWorld = null;
            lightPos = null;
            originalState = null;
            placedState = null;
        }
    }

}
