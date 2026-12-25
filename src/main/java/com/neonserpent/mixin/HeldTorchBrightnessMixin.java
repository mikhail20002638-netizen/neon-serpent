package com.neonserpent.mixin;

import com.neonserpent.HeldTorchDynamicLight;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds the player's held torch to the block-light value used to bake chunk meshes.
 */
@Mixin(value = LevelRenderer.BrightnessGetter.class, priority = 900)
public interface HeldTorchBrightnessMixin {
    @Inject(
        method = {"method_68890", "lambda$static$0"},
        at = @At("TAIL"),
        cancellable = true,
        remap = false,
        allow = 1,
        require = 1
    )
    private static void neonserpent$applyHeldTorchLight(
        BlockAndTintGetter level,
        BlockPos pos,
        CallbackInfoReturnable<Integer> cir
    ) {
        double dynamicLight = HeldTorchDynamicLight.getDynamicLightLevel(level, pos);
        if (dynamicLight <= 0.0) {
            return;
        }

        int packedLight = cir.getReturnValue();
        int existingBlockLight = LightTexture.block(packedLight);
        if (dynamicLight > existingBlockLight) {
            int fractionalBlockLight = (int) (dynamicLight * 16.0);
            cir.setReturnValue((packedLight & 0xFFF00000) | (fractionalBlockLight & 0x000FFFFF));
        }
    }
}
