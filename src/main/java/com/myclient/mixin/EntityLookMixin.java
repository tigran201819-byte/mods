package com.myclient.mixin;

import com.myclient.ZoomManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Entity.class)
public class EntityLookMixin {
    @ModifyVariable(method = "changeLookDirection", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private double scaleZoomYaw(double cursorDeltaX) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && (Object) this == mc.player && ZoomManager.isZoomActive()) {
            return cursorDeltaX * ZoomManager.getSensitivityScale();
        }
        return cursorDeltaX;
    }

    @ModifyVariable(method = "changeLookDirection", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private double scaleZoomPitch(double cursorDeltaY) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && (Object) this == mc.player && ZoomManager.isZoomActive()) {
            return cursorDeltaY * ZoomManager.getSensitivityScale();
        }
        return cursorDeltaY;
    }
}
