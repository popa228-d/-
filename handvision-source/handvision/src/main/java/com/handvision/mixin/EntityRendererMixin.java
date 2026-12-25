package com.handvision.mixin;

import com.handvision.VisionState;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Inject(method = "getPackedLightCoords", at = @At("HEAD"), cancellable = true)
    private void handvision$bright(Entity entity, float partialTick, CallbackInfoReturnable<Integer> cir) {
        if (VisionState.restricted) cir.setReturnValue(LightTexture.FULL_BRIGHT);
    }
}
