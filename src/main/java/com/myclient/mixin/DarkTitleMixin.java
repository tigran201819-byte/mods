package com.myclient.mixin;

import com.myclient.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Затемняет панораму главного меню, чтобы чёрная тема сразу была видна при запуске игры.
 */
@Mixin(TitleScreen.class)
public abstract class DarkTitleMixin extends Screen {
    protected DarkTitleMixin(Text title) {
        super(title);
    }

    @Inject(
        method = "render",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/RotatingCubeMapRenderer;render(FF)V", shift = At.Shift.AFTER),
        require = 0
    )
    private void onAfterPanorama(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (ModConfig.INSTANCE.darkTheme) {
            context.fillGradient(0, 0, this.width, this.height, 0xC807070A, 0xE009090D);
        }
    }
}
