package com.handvision.mixin;

import com.handvision.VisionState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Shadow private ClientLevel level;

    @Inject(method = {"renderSky", "renderClouds", "renderSnowAndRain", "tickRain"}, at = @At("HEAD"), cancellable = true)
    private void handvision$noSky(CallbackInfo ci) {
        if (VisionState.restricted) ci.cancel();
    }

    // Без полной яркости руды под землёй были бы чёрными.
    @Inject(method = "getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I",
            at = @At("HEAD"), cancellable = true)
    private static void handvision$bright(BlockAndTintGetter getter, BlockState state, BlockPos pos,
                                          CallbackInfoReturnable<Integer> cir) {
        if (VisionState.restricted) cir.setReturnValue(LightTexture.FULL_BRIGHT);
    }

    // Трещины при ломании не должны выдавать скрытый блок.
    @Inject(method = "destroyBlockProgress", at = @At("HEAD"), cancellable = true)
    private void handvision$cracks(int breakerId, BlockPos pos, int progress, CallbackInfo ci) {
        if (level != null && progress >= 0 && progress < 10 && VisionState.hides(level.getBlockState(pos))) ci.cancel();
    }
}
