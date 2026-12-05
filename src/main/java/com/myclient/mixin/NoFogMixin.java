package com.myclient.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.myclient.ModConfig;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Убирает туман в обычном мире, Незере и Энде (безопасный визуал, не вызывает NaN в шейдере).
 */
@Mixin(BackgroundRenderer.class)
public class NoFogMixin {
    @Inject(method = "applyFog", at = @At("RETURN"), require = 0)
    private static void onAfterApplyFog(Camera camera, BackgroundRenderer.FogType fogType, float viewDistance, boolean thickFog, float tickDelta, CallbackInfo ci) {
        if (ModConfig.INSTANCE.noFog) {
            RenderSystem.setShaderFogStart(10000.0f);
            RenderSystem.setShaderFogEnd(20000.0f);
        }
    }
}
