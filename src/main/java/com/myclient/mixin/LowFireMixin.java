package com.myclient.mixin;

import com.myclient.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Опускает пламя на экране при горении, чтобы оно не закрывало обзор в PvP и Незере.
 */
@Mixin(InGameOverlayRenderer.class)
public class LowFireMixin {
    private static boolean pushedLowFire = false;

    @Inject(method = "renderFireOverlay", at = @At("HEAD"), require = 0)
    private static void onFireHead(MinecraftClient client, MatrixStack matrices, CallbackInfo ci) {
        if (ModConfig.INSTANCE.lowFire) {
            matrices.push();
            matrices.translate(0.0f, -0.32f, 0.0f);
            pushedLowFire = true;
        } else {
            pushedLowFire = false;
        }
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"), require = 0)
    private static void onFireReturn(MinecraftClient client, MatrixStack matrices, CallbackInfo ci) {
        if (pushedLowFire) {
            matrices.pop();
            pushedLowFire = false;
        }
    }
}
