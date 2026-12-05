package com.myclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.glfw.GLFW;

public class MyClientMod implements ClientModInitializer {
    public static KeyBinding openMenuKey;
    public static KeyBinding zoomKey;
    public static KeyBinding fullbrightKey;
    public static KeyBinding modsListKey;

    private BlockPos lastLightPos = null;
    private boolean lastHeldLight = false;

    @Override
    public void onInitializeClient() {
        ModConfig.load();
        CrosshairManager.loadImageCrosshair();

        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.myclient.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.myclient"
        ));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.myclient.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "category.myclient"
        ));
        fullbrightKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.myclient.fullbright", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.myclient"
        ));
        modsListKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.myclient.mods", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_M, "category.myclient"
        ));

        HudRenderCallback.EVENT.register(HudRenderer::render);

        // Кнопка прямо в меню паузы (ESC)
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof GameMenuScreen) {
                int maxY = 0;
                for (ClickableWidget widget : Screens.getButtons(screen)) {
                    if (widget.getY() > maxY) {
                        maxY = widget.getY();
                    }
                }
                int btnW = 204;
                int btnX = scaledWidth / 2 - 102;
                int btnY = maxY + 24;

                if (btnY + 20 > scaledHeight - 6) {
                    btnW = 115;
                    btnX = scaledWidth - btnW - 8;
                    btnY = 8;
                }

                Screens.getButtons(screen).add(
                    ButtonWidget.builder(Text.literal("MyClient — Функции"), btn -> {
                        client.setScreen(new CrosshairEditorScreen(screen));
                    }).dimensions(btnX, btnY, btnW, 20).build()
                );
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null) {
                lastLightPos = null;
                lastHeldLight = false;
                return;
            }

            while (openMenuKey.wasPressed()) {
                client.setScreen(new CrosshairEditorScreen(client.currentScreen));
            }

            while (modsListKey.wasPressed()) {
                client.setScreen(new BuiltInModsScreen(client.currentScreen));
            }

            while (fullbrightKey.wasPressed()) {
                ModConfig.INSTANCE.fullbright = !ModConfig.INSTANCE.fullbright;
                ModConfig.save();
                if (client.worldRenderer != null) {
                    client.worldRenderer.reload();
                }
            }

            if (ModConfig.INSTANCE.autoSprint && client.options.forwardKey.isPressed() && !client.player.isSneaking()) {
                client.player.setSprinting(true);
            }

            if (ModConfig.INSTANCE.dynamicLights) {
                boolean holdingLight = DynamicLightHelper.getHeldLightLevel(client.player) > 0;
                BlockPos currentPos = client.player.getBlockPos();
                if ((holdingLight || lastHeldLight) && (!currentPos.equals(lastLightPos) || holdingLight != lastHeldLight)) {
                    int r = 16;
                    client.worldRenderer.scheduleBlockRenders(
                        currentPos.getX() - r, currentPos.getY() - r, currentPos.getZ() - r,
                        currentPos.getX() + r, currentPos.getY() + r, currentPos.getZ() + r
                    );
                    lastLightPos = currentPos;
                    lastHeldLight = holdingLight;
                }
            }
        });
    }
}
