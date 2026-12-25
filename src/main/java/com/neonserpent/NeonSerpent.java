package com.neonserpent;

import com.neonserpent.network.LeaderboardNetworking;
import com.neonserpent.world.NeonArcadeBlock;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Common entrypoint: block registration and server-side leaderboard networking. */
public final class NeonSerpent implements ModInitializer {
    public static final String MOD_ID = "neon_serpent";

    public static final ResourceKey<Block> NEON_ARCADE_BLOCK_KEY = ResourceKey.create(
        Registries.BLOCK, Identifier.fromNamespaceAndPath(MOD_ID, "neon_arcade")
    );
    public static final ResourceKey<Item> NEON_ARCADE_ITEM_KEY = ResourceKey.create(
        Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "neon_arcade")
    );

    public static final Block NEON_ARCADE_BLOCK = Registry.register(
        BuiltInRegistries.BLOCK,
        NEON_ARCADE_BLOCK_KEY,
        new NeonArcadeBlock(BlockBehaviour.Properties.of()
            .strength(3.5F)
            .lightLevel(state -> 5)
            .setId(NEON_ARCADE_BLOCK_KEY))
    );

    public static final Item NEON_ARCADE_ITEM = Registry.register(
        BuiltInRegistries.ITEM,
        NEON_ARCADE_ITEM_KEY,
        new BlockItem(NEON_ARCADE_BLOCK,
            new Item.Properties().useBlockDescriptionPrefix().setId(NEON_ARCADE_ITEM_KEY))
    );

    @Override
    public void onInitialize() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
            .register(entries -> entries.accept(NEON_ARCADE_ITEM));
        // The client opens the UI locally. The server only consumes the
        // matching interaction so normal block use does not run afterwards.
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (hand != InteractionHand.MAIN_HAND || player.isSpectator()
                || world.getBlockState(hitResult.getBlockPos()).getBlock() != NEON_ARCADE_BLOCK) {
                return InteractionResult.PASS;
            }
            return world.isClientSide()
                ? InteractionResult.PASS
                : InteractionResult.SUCCESS;
        });

        LeaderboardNetworking.initialize();
    }
}
