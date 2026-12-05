package com.myclient.mixin;

import com.myclient.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Чёрная тема ТОЛЬКО в инвентаре и контейнерах (сундуки, верстак, печка и т.д.).
 * Главное меню, одиночная игра, списки миров и обычные кнопки не трогаются вообще.
 */
@Mixin(Screen.class)
public class DarkThemeMixin {
    @Shadow public int width;
    @Shadow public int height;

    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void onRenderInventoryBackdrop(DrawContext context, CallbackInfo ci) {
        if (ModConfig.INSTANCE.darkInventory && ((Object) this instanceof HandledScreen<?>)) {
            context.fillGradient(0, 0, this.width, this.height, 0xC806060A, 0xDC09090E);
            ci.cancel();
        }
    }
}
