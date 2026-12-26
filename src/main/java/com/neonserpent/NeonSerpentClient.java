package com.neonserpent;

import com.mojang.brigadier.Command;
import com.neonserpent.client.SnakeScreen;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import com.neonserpent.game.SnakeGame;
import com.neonserpent.game.SnakeGame.SoundCue;
import com.neonserpent.net.ClaimRewardPayload;
import com.neonserpent.net.RewardLimitPayload;
import com.neonserpent.net.GameAchievementPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;

/** Client entrypoint for Neon Serpent. */
public final class NeonSerpentClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SnakeGame.get().loadRecords();

        ClientPlayNetworking.registerGlobalReceiver(RewardLimitPayload.TYPE, (payload, context) ->
            context.client().execute(() -> {
                boolean newlyLimited = SnakeGame.get()
                    .updateDailyRewardRemaining(payload.remainingRewards());
                if (newlyLimited && context.client().player != null) {
                    context.client().player.displayClientMessage(Component.literal(
                        "§cNeon Serpent §7» §fДневной лимит: 3 награды за сутки исчерпан. Дальше доступны очки и новые скины."
                    ), false);
                }
            })
        );
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
            client.execute(() -> SnakeGame.get().resetDailyRewardStatus())
        );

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
            HeldTorchDynamicLight.tick(client);
            if (client.screen instanceof SnakeScreen) {
                SnakeGame game = SnakeGame.get();
                game.clientTick();
                for (SoundCue cue : game.drainPendingSounds()) {
                    var sound = switch (cue) {
                        case START -> SoundEvents.UI_TOAST_IN;
                        case POWERUP -> SoundEvents.AMETHYST_BLOCK_RESONATE;
                        case EAT_APPLE -> SoundEvents.EXPERIENCE_ORB_PICKUP;
                        case EAT_GOLDEN -> SoundEvents.PLAYER_LEVELUP;
                        case EAT_CRYSTAL -> SoundEvents.AMETHYST_BLOCK_CHIME;
                        case TAIL_CUT -> SoundEvents.PLAYER_ATTACK_WEAK;
                        case BOSS_WARNING -> SoundEvents.GHAST_WARN;
                        case BOSS_START -> SoundEvents.GHAST_SCREAM;
                        case BOSS_COMPLETE -> SoundEvents.UI_TOAST_CHALLENGE_COMPLETE;
                        case REWARD -> SoundEvents.PLAYER_LEVELUP;
                        case SHIELD_GAIN -> SoundEvents.AMETHYST_BLOCK_RESONATE;
                        case SHIELD_BREAK -> SoundEvents.PLAYER_HURT;
                        case GAME_OVER -> SoundEvents.GENERIC_DEATH;
                    };
                    if (!game.muted()) client.getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0F));
                }

                if (client.player != null) {
                    for(String id:game.drainPendingAdvancements()) if(ClientPlayNetworking.canSend(GameAchievementPayload.TYPE)) ClientPlayNetworking.send(new GameAchievementPayload(id));
                    for (var reward : game.drainPendingRewards()) {
                        if (ClientPlayNetworking.canSend(ClaimRewardPayload.TYPE)) {
                            ClientPlayNetworking.send(new ClaimRewardPayload(
                                BuiltInRegistries.ITEM.getKey(reward.item()), reward.amount()
                            ));
                            client.player.displayClientMessage(Component.literal(
                                "§bNeon Serpent §7» §fReward: §e" + reward.label()
                            ), false);
                        } else {
                            client.player.displayClientMessage(Component.literal(
                                "§cNeon Serpent §7» §fЧтобы получать награды, установи мод Neon Serpent на сервер."
                            ), false);
                        }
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

}
