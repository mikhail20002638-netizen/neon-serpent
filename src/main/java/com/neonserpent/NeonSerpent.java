package com.neonserpent;

import com.neonserpent.world.NeonArcadeBlock;
import com.neonserpent.game.SnakeGame;
import com.neonserpent.net.ClaimRewardPayload;
import com.neonserpent.net.DailyRewardLimitStore;
import com.neonserpent.net.RewardLimitPayload;
import com.neonserpent.net.GameAchievementPayload;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.time.LocalDate;
import java.time.ZoneOffset;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Common entrypoint: registers the craftable arcade cabinet. */
public final class NeonSerpent implements ModInitializer {
    public static final String MOD_ID = "neon_serpent";
    private static final long REWARD_COOLDOWN_NANOS = 1_500_000_000L;
    private static final Map<UUID, Long> REWARD_COOLDOWNS = new HashMap<>();
    private static DailyRewardLimitStore DAILY_REWARD_LIMITS;
    private static LocalDate REWARD_DAY = LocalDate.now(ZoneOffset.UTC);
    private static final Map<GlobalPos, Integer> ARCADE_PULSES = new HashMap<>();
    private static final Map<UUID, GlobalPos> PLAYER_ARCADES = new HashMap<>();

    public static final ResourceKey<Block> NEON_ARCADE_BLOCK_KEY = ResourceKey.create(
        Registries.BLOCK, Identifier.fromNamespaceAndPath(MOD_ID, "neon_arcade")
    );
    public static final ResourceKey<Item> NEON_ARCADE_ITEM_KEY = ResourceKey.create(
        Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "neon_arcade")
    );
    public static final ResourceKey<Block> NEON_TROPHY_BLOCK_KEY = ResourceKey.create(
        Registries.BLOCK, Identifier.fromNamespaceAndPath(MOD_ID, "neon_trophy")
    );
    public static final ResourceKey<Item> NEON_TROPHY_ITEM_KEY = ResourceKey.create(
        Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "neon_trophy")
    );

    public static final Block NEON_ARCADE_BLOCK = Registry.register(
        BuiltInRegistries.BLOCK,
        NEON_ARCADE_BLOCK_KEY,
        new NeonArcadeBlock(BlockBehaviour.Properties.of()
            .strength(3.5F)
            .lightLevel(state -> state.getValue(NeonArcadeBlock.PLAYING) ? 12 : 5)
            .setId(NEON_ARCADE_BLOCK_KEY))
    );

    public static final Item NEON_ARCADE_ITEM = Registry.register(
        BuiltInRegistries.ITEM,
        NEON_ARCADE_ITEM_KEY,
        new BlockItem(NEON_ARCADE_BLOCK,
            new Item.Properties().useBlockDescriptionPrefix().setId(NEON_ARCADE_ITEM_KEY))
    );

    public static final Block NEON_TROPHY_BLOCK = Registry.register(
        BuiltInRegistries.BLOCK, NEON_TROPHY_BLOCK_KEY,
        new Block(BlockBehaviour.Properties.of().strength(1.5F).lightLevel(state -> 7).setId(NEON_TROPHY_BLOCK_KEY))
    );
    public static final Item NEON_TROPHY_ITEM = Registry.register(
        BuiltInRegistries.ITEM, NEON_TROPHY_ITEM_KEY,
        new BlockItem(NEON_TROPHY_BLOCK,
            new Item.Properties().useBlockDescriptionPrefix().setId(NEON_TROPHY_ITEM_KEY))
    );

    private static void sendRewardAllowance(ServerPlayer player) {
        ServerPlayNetworking.send(player,
            new RewardLimitPayload(DAILY_REWARD_LIMITS.remaining(player.getUUID())));
    }

    @Override
    public void onInitialize() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
            .register(entries -> {
                entries.accept(NEON_ARCADE_ITEM);
                entries.accept(NEON_TROPHY_ITEM);
            });

        DAILY_REWARD_LIMITS = new DailyRewardLimitStore();
        PayloadTypeRegistry.playC2S().register(ClaimRewardPayload.TYPE, ClaimRewardPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(RewardLimitPayload.TYPE, RewardLimitPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(GameAchievementPayload.TYPE, GameAchievementPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(GameAchievementPayload.TYPE,(payload,context)->{
            if(!GameAchievementPayload.ALLOWED_ADVANCEMENTS.contains(payload.advancementId())) return;
            context.server().execute(()->{
                GlobalPos arcade=PLAYER_ARCADES.get(context.player().getUUID());
                if(arcade!=null){
                    ServerLevel level=context.server().getLevel(arcade.dimension());
                    if(level!=null && level.getBlockState(arcade.pos()).hasProperty(NeonArcadeBlock.PLAYING)){
                        level.setBlock(arcade.pos(),level.getBlockState(arcade.pos()).setValue(NeonArcadeBlock.PLAYING,true),Block.UPDATE_ALL);
                        ARCADE_PULSES.put(arcade,20);
                    }
                }
                if(!payload.advancementId().equals("neon_serpent:new_record")){
                    var advancement=context.server().getAdvancements().get(Identifier.parse(payload.advancementId()));
                    if(advancement!=null) context.player().getAdvancements().award(advancement,"event");
                }
            });
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
            sendRewardAllowance(handler.player)
        );

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            var pulseIterator = ARCADE_PULSES.entrySet().iterator();
            while (pulseIterator.hasNext()) {
                var pulse = pulseIterator.next();
                int ticks = pulse.getValue() - 1;
                if (ticks <= 0) {
                    ServerLevel level = server.getLevel(pulse.getKey().dimension());
                    if (level != null) {
                        BlockPos pos = pulse.getKey().pos();
                        if (level.getBlockState(pos).hasProperty(NeonArcadeBlock.PLAYING)) {
                            level.setBlock(pos, level.getBlockState(pos).setValue(NeonArcadeBlock.PLAYING, false), Block.UPDATE_ALL);
                        }
                    }
                    pulseIterator.remove();
                } else pulse.setValue(ticks);
            }
            LocalDate currentDay = LocalDate.now(ZoneOffset.UTC);
            if (!currentDay.equals(REWARD_DAY)) {
                REWARD_DAY = currentDay;
                for (ServerPlayer onlinePlayer : server.getPlayerList().getPlayers()) {
                    sendRewardAllowance(onlinePlayer);
                }
            }
        });

        ServerPlayNetworking.registerGlobalReceiver(ClaimRewardPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            long now = System.nanoTime();
            Long lastClaim = REWARD_COOLDOWNS.get(player.getUUID());
            if (lastClaim != null && now - lastClaim < REWARD_COOLDOWN_NANOS) {
                return;
            }

            Item item = BuiltInRegistries.ITEM.getValue(payload.itemId());
            if (!SnakeGame.isValidReward(item, payload.amount())) {
                return;
            }

            if (!DAILY_REWARD_LIMITS.tryConsume(player.getUUID())) {
                ServerPlayNetworking.send(player, new RewardLimitPayload(0));
                return;
            }

            REWARD_COOLDOWNS.put(player.getUUID(), now);
            ItemStack stack = new ItemStack(item, payload.amount());
            player.getInventory().add(stack);
            if (!stack.isEmpty()) {
                player.drop(stack, false);
            }
            sendRewardAllowance(player);
        });
        // The client opens the UI locally. The server only consumes the
        // matching interaction so normal block use does not run afterwards.
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (hand != InteractionHand.MAIN_HAND || player.isSpectator()
                || world.getBlockState(hitResult.getBlockPos()).getBlock() != NEON_ARCADE_BLOCK) {
                return InteractionResult.PASS;
            }
            if (world.isClientSide()) return InteractionResult.PASS;
            BlockPos pos = hitResult.getBlockPos();
            world.setBlock(pos, world.getBlockState(pos).setValue(NeonArcadeBlock.PLAYING, true), Block.UPDATE_ALL);
            GlobalPos arcade=GlobalPos.of(world.dimension(),pos);
            ARCADE_PULSES.put(arcade,20);
            PLAYER_ARCADES.put(player.getUUID(),arcade);
            return InteractionResult.SUCCESS;
        });

    }
}
