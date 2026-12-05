package com.myclient.mixin;

import com.myclient.ModConfig;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Безопасная оптимизация FPS: не рисует мелкий мусор (дропнутые предметы > 40 блоков и сферы опыта > 32 блоков).
 */
@Mixin(EntityRenderDispatcher.class)
public class EntityCullingMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void onShouldRender(E entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (!ModConfig.INSTANCE.fpsBoost) return;
        if (entity instanceof ItemEntity) {
            if (entity.squaredDistanceTo(x, y, z) > 1600.0) {
                cir.setReturnValue(false);
            }
        } else if (entity instanceof ExperienceOrbEntity) {
            if (entity.squaredDistanceTo(x, y, z) > 1024.0) {
                cir.setReturnValue(false);
            }
        }
    }
}
