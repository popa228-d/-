package com.handvision.mixin;

import com.handvision.VisionState;
import net.minecraft.world.level.LevelHeightAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Убирает чёрную нижнюю часть неба под землёй. */
@Mixin(targets = "net.minecraft.client.multiplayer.ClientLevel$ClientLevelData")
public abstract class HorizonMixin {
    @Inject(method = "getHorizonHeight", at = @At("HEAD"), cancellable = true)
    private void handvision$horizon(LevelHeightAccessor level, CallbackInfoReturnable<Double> cir) {
        if (VisionState.restricted) cir.setReturnValue(-10000.0);
    }
}
