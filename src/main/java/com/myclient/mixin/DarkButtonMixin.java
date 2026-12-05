package com.myclient.mixin;

import com.myclient.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.gui.widget.TexturedButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Перекрашивает стандартные серые кнопки меню Minecraft в минималистичный чёрно-белый тёмный стиль.
 */
@Mixin(PressableWidget.class)
public abstract class DarkButtonMixin extends ClickableWidget {
    protected DarkButtonMixin(int x, int y, int width, int height, Text message) {
        super(x, y, width, height, message);
    }

    @Inject(method = "renderButton", at = @At("HEAD"), cancellable = true)
    private void onRenderDarkButton(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!ModConfig.INSTANCE.darkTheme) return;
        Object self = this;
        if (self instanceof TexturedButtonWidget) return;
        if (!(self instanceof ButtonWidget) && !(self instanceof CyclingButtonWidget<?>)) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        int x = this.getX();
        int y = this.getY();
        int w = this.getWidth();
        int h = this.getHeight();
        boolean hovered = this.isSelected();

        int bg;
        int border;
        int textColor;
        if (!this.active) {
            bg = 0xCC0D0D11;
            border = 0xFF1F1F26;
            textColor = 0xFF71717A;
        } else if (hovered) {
            bg = 0xE6262630;
            border = 0xFFE4E4E7;
            textColor = 0xFFFFFFFF;
        } else {
            bg = 0xDD14141A;
            border = 0xFF3A3A46;
            textColor = 0xFFE4E4E7;
        }

        context.fill(x, y, x + w, y + h, bg);
        context.drawBorder(x, y, w, h, border);

        context.enableScissor(x + 3, y, x + w - 3, y + h);
        context.drawCenteredTextWithShadow(mc.textRenderer, this.getMessage(), x + w / 2, y + (h - 8) / 2, textColor);
        context.disableScissor();

        ci.cancel();
    }
}
