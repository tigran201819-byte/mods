package com.myclient.mixin;

import com.myclient.ModConfig;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.texture.NativeImage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Настоящий мгновенный Fullbright без пересборки чанков и без потери FPS.
 * Заполняет 16x16 карту освещения максимальной яркостью прямо перед загрузкой в GPU.
 */
@Mixin(LightmapTextureManager.class)
public class FullbrightMixin {
    @Shadow @Final private NativeImage image;

    @Inject(
        method = "update",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/texture/NativeImageBackedTexture;upload()V")
    )
    private void onBeforeUploadLightmap(float delta, CallbackInfo ci) {
        if (!ModConfig.INSTANCE.fullbright) return;
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                this.image.setColor(x, y, 0xFFFFFFFF);
            }
        }
    }
}
