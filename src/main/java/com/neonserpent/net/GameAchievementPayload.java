package com.neonserpent.net;
import com.neonserpent.NeonSerpent; import net.minecraft.network.RegistryFriendlyByteBuf; import net.minecraft.network.codec.ByteBufCodecs; import net.minecraft.network.codec.StreamCodec; import net.minecraft.network.protocol.common.custom.CustomPacketPayload; import net.minecraft.resources.Identifier; import java.util.Set;
public record GameAchievementPayload(String advancementId) implements CustomPacketPayload {
 public static final Set<String> ALLOWED_ADVANCEMENTS=Set.of("neon_serpent:neon_novice","neon_serpent:boss_survivor","neon_serpent:self_bite_survivor","neon_serpent:crystal_master","neon_serpent:new_record");
 public static final Type<GameAchievementPayload> TYPE=new Type<>(Identifier.fromNamespaceAndPath(NeonSerpent.MOD_ID,"game_achievement"));
 public static final StreamCodec<RegistryFriendlyByteBuf,GameAchievementPayload> CODEC=StreamCodec.composite(ByteBufCodecs.STRING_UTF8,GameAchievementPayload::advancementId,GameAchievementPayload::new);
 public Type<? extends CustomPacketPayload> type(){return TYPE;}
}