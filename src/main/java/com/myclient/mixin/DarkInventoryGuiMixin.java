package com.myclient.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.myclient.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Перекрашивает саму панель инвентаря/сундуков/верстака в тёмную тему,
 * оставляя предметы и 3D-модель игрока яркими, а серые заголовки делает светлыми и читаемыми.
 */
@Mixin(DrawContext.class)
public class DarkInventoryGuiMixin {
    private boolean tintedInventoryTex = false;

    private static boolean isDarkContainerTexture(Identifier texture) {
        if (texture == null || !ModConfig.INSTANCE.darkInventory) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || !(mc.currentScreen instanceof HandledScreen<?>)) return false;
        String path = texture.getPath();
        return path.startsWith("textures/gui/container/") || path.equals("textures/gui/recipe_book.png");
    }

    @Inject(
        method = "drawTexture(Lnet/minecraft/util/Identifier;IIIIII)V",
        at = @At("HEAD"),
        require = 0
    )
    private void onDrawContainerTexHead(Identifier texture, int x, int y, int u, int v, int width, int height, CallbackInfo ci) {
        if (isDarkContainerTexture(texture)) {
            RenderSystem.setShaderColor(0.24f, 0.24f, 0.28f, 1.0f);
            tintedInventoryTex = true;
        } else {
            tintedInventoryTex = false;
        }
    }

    @Inject(
        method = "drawTexture(Lnet/minecraft/util/Identifier;IIIIII)V",
        at = @At("RETURN"),
        require = 0
    )
    private void onDrawContainerTexReturn(Identifier texture, int x, int y, int u, int v, int width, int height, CallbackInfo ci) {
        if (tintedInventoryTex) {
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            tintedInventoryTex = false;
        }
    }

    @ModifyVariable(
        method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)I",
        at = @At("HEAD"),
        argsOnly = true,
        ordinal = 2,
        require = 0
    )
    private int brightenInventoryTitleText(int color) {
        if (ModConfig.INSTANCE.darkInventory && (color & 0x00FFFFFF) == 0x404040) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null && mc.currentScreen instanceof HandledScreen<?>) {
                return 0xFFE4E4E7;
            }
        }
        return color;
    }

    @ModifyVariable(
        method = "drawText(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;IIIZ)I",
        at = @At("HEAD"),
        argsOnly = true,
        ordinal = 2,
        require = 0
    )
    private int brightenInventoryTitleString(int color) {
        if (ModConfig.INSTANCE.darkInventory && (color & 0x00FFFFFF) == 0x404040) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null && mc.currentScreen instanceof HandledScreen<?>) {
                return 0xFFE4E4E7;
            }
        }
        return color;
    }
}
