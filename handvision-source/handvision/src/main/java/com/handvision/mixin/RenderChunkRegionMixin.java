package com.handvision.mixin;

import com.handvision.VisionState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Главная механика: при построении чанка скрытые блоки считаются воздухом. */
@Mixin(targets = "net.minecraft.client.renderer.chunk.RenderChunkRegion")
public abstract class RenderChunkRegionMixin {
    @Inject(method = "getBlockState", at = @At("RETURN"), cancellable = true)
    private void handvision$block(BlockPos pos, CallbackInfoReturnable<BlockState> cir) {
        if (VisionState.hides(cir.getReturnValue())) cir.setReturnValue(Blocks.AIR.defaultBlockState());
    }

    @Inject(method = "getFluidState", at = @At("RETURN"), cancellable = true)
    private void handvision$fluid(BlockPos pos, CallbackInfoReturnable<FluidState> cir) {
        FluidState fluid = cir.getReturnValue();
        if (!VisionState.restricted || fluid.isEmpty()) return;
        boolean hostHidden = ((BlockAndTintGetter) (Object) this).getBlockState(pos).isAir();
        if (hostHidden || VisionState.hides(fluid.createLegacyBlock())) {
            cir.setReturnValue(Fluids.EMPTY.defaultFluidState());
        }
    }
}
