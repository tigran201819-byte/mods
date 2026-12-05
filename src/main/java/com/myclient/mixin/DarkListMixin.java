package com.myclient.mixin;

import com.myclient.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.EntryListWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Убирает коричневый фон земли в списках миров, серверов, настроек и модов при включённой чёрной теме.
 */
@Mixin(EntryListWidget.class)
public abstract class DarkListMixin {
    @Shadow public abstract void setRenderBackground(boolean renderBackground);
    @Shadow public abstract void setRenderTopAndBottom(boolean renderTopAndBottom);

    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private void onBeforeRenderList(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        boolean showDirt = !ModConfig.INSTANCE.darkTheme;
        this.setRenderBackground(showDirt);
        this.setRenderTopAndBottom(showDirt);
    }
}
