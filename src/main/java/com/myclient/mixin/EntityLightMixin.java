package com.myclient.mixin;

import com.myclient.DynamicLightManager;
import com.myclient.ModConfig;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Освещает мобов, игроков и предметы рядом с факелом каждый кадр без пересборки чанков.
 */
@Mixin(EntityRenderDispatcher.class)
public class EntityLightMixin {
    @Inject(method = "getLight", at = @At("RETURN"), cancellable = true)
    private <T extends Entity> void onGetEntityLight(T entity, float tickDelta, CallbackInfoReturnable<Integer> cir) {
        if (ModConfig.INSTANCE.fullbright || !ModConfig.INSTANCE.dynamicLights || !DynamicLightManager.hasActiveLights) {
            return;
        }
        int dynLight = DynamicLightManager.getDynamicLightAt(entity.getBlockPos());
        if (dynLight <= 0) return;

        int vanilla = cir.getReturnValue();
        int blockLight = Math.max(LightmapTextureManager.getBlockLightCoordinates(vanilla), dynLight);
        int skyLight = LightmapTextureManager.getSkyLightCoordinates(vanilla);
        cir.setReturnValue(LightmapTextureManager.pack(blockLight, skyLight));
    }
}
