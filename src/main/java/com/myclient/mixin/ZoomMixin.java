package com.myclient.mixin;

import com.myclient.MyClientMod;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class ZoomMixin {
    private static double currentMultiplier = 1.0;

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void onGetFov(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Double> cir) {
        double target = MyClientMod.isZoomHeld() ? 0.25 : 1.0;
        currentMultiplier += (target - currentMultiplier) * 0.25;
        if (Math.abs(currentMultiplier - 1.0) < 0.002 && target == 1.0) {
            currentMultiplier = 1.0;
            return;
        }
        cir.setReturnValue(cir.getReturnValue() * currentMultiplier);
    }
}
