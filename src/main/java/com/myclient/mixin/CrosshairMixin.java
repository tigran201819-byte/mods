package com.myclient.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.myclient.CrosshairManager;
import com.myclient.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.option.AttackIndicator;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class CrosshairMixin {
    private static final Identifier GUI_ICONS = new Identifier("textures/gui/icons.png");

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void onRenderCrosshair(DrawContext context, CallbackInfo ci) {
        if (!ModConfig.INSTANCE.customCrosshair) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!mc.options.getPerspective().isFirstPerson() || mc.options.debugEnabled || mc.options.hudHidden) {
            return;
        }

        // Точный центр экрана, совпадающий с лучом прицеливания Minecraft (убирает сдвиг на 1-2 пикселя!)
        int cx = (mc.getWindow().getScaledWidth() - 1) / 2;
        int cy = (mc.getWindow().getScaledHeight() - 1) / 2;
        CrosshairManager.drawCrosshair(context, cx, cy);

        // Сохраняем ванильный индикатор перезарядки атаки под прицелом
        if (mc.player != null && mc.options.getAttackIndicator().getValue() == AttackIndicator.CROSSHAIR) {
            float progress = mc.player.getAttackCooldownProgress(0.0f);
            boolean readyTarget = false;
            if (mc.targetedEntity instanceof LivingEntity && progress >= 1.0f) {
                readyTarget = mc.player.getAttackCooldownProgressPerTick() > 5.0f && mc.targetedEntity.isAlive();
            }

            int iy = cy + 9;
            int ix = cx - 7;
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            if (readyTarget) {
                context.drawTexture(GUI_ICONS, ix, iy, 68, 94, 16, 16);
            } else if (progress < 1.0f) {
                int fillW = (int) (progress * 17.0f);
                context.drawTexture(GUI_ICONS, ix, iy, 36, 94, 16, 4);
                context.drawTexture(GUI_ICONS, ix, iy, 52, 94, fillW, 4);
            }
            RenderSystem.disableBlend();
        }

        ci.cancel();
    }
}
