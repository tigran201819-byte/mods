package com.myclient.mixin;

import com.myclient.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class DarkThemeMixin {
    @Shadow public int width;
    @Shadow public int height;

    @Inject(method = "renderBackgroundTexture", at = @At("HEAD"), cancellable = true)
    private void onRenderDarkBackground(DrawContext context, CallbackInfo ci) {
        if (ModConfig.INSTANCE.darkTheme) {
            context.fill(0, 0, this.width, this.height, 0xFF0A0A0D);
            ci.cancel();
        }
    }
}
