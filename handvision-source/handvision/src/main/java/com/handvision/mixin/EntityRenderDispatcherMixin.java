package com.handvision.mixin;

import com.handvision.VisionState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void handvision$filter(E entity, Frustum frustum, double x, double y, double z,
                                                      CallbackInfoReturnable<Boolean> cir) {
        if (!VisionState.restricted || entity == Minecraft.getInstance().player) return;
        boolean visible = VisionState.entities.contains(entity.getType())
                || entity instanceof ItemEntity item && VisionState.items.contains(item.getItem().getItem())
                || entity instanceof FallingBlockEntity falling && !VisionState.hides(falling.getBlockState());
        // Подходящих мобов показываем на всей прогруженной дистанции.
        cir.setReturnValue(visible && frustum.isVisible(entity.getBoundingBoxForCulling().inflate(0.5)));
    }
}
