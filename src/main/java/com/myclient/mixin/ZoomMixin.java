package com.myclient.mixin;

import com.myclient.ModConfig;
import com.myclient.MyClientMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class ZoomMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void onGetFov(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Double> cir) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (ModConfig.INSTANCE.zoomEnabled
                && mc.currentScreen == null
                && MyClientMod.zoomKey != null
                && MyClientMod.zoomKey.isPressed()) {
            cir.setReturnValue(cir.getReturnValue() * 0.28);
        }
    }
}
