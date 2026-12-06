package com.myclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class MyClientMod implements ClientModInitializer {
    public static KeyBinding openMenuKey;
    public static KeyBinding openCrosshairKey;
    public static KeyBinding waypointKey;
    public static KeyBinding zoomKey;
    public static KeyBinding fullbrightKey;
    public static KeyBinding dynLightKey;
    public static KeyBinding modsListKey;

    @Override
    public void onInitializeClient() {
        ModConfig.load();
        CrosshairManager.loadImageCrosshair();
        WaypointManager.load();

        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.myclient.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.myclient"
        ));
        openCrosshairKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.myclient.crosshair", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.myclient"
        ));
        waypointKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.myclient.waypoint", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "category.myclient"
        ));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.myclient.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "category.myclient"
        ));
        fullbrightKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.myclient.fullbright", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.myclient"
        ));
        dynLightKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.myclient.dynlight", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.myclient"
        ));
        modsListKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.myclient.mods", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_M, "category.myclient"
        ));

        WorldRenderEvents.LAST.register(WaypointRenderer::captureMatrices);

        HudRenderCallback.EVENT.register((ctx, tickDelta) -> {
            HudRenderer.render(ctx, tickDelta);
            BetterNearHud.render(ctx, tickDelta);
            WaypointRenderer.renderHud(ctx, tickDelta);
        });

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
                        client.setScreen(new MyClientMenuScreen(screen));
                    }).dimensions(btnX, btnY, btnW, 20).build()
                );
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null) {
                DynamicLightHandler.reset();
                ZoomManager.reset();
                return;
            }

            while (openMenuKey.wasPressed()) {
                client.setScreen(new MyClientMenuScreen(client.currentScreen));
            }

            while (openCrosshairKey.wasPressed()) {
                client.setScreen(new CrosshairEditorScreen(client.currentScreen));
            }

            while (waypointKey.wasPressed()) {
                client.setScreen(new WaypointAddScreen(client.currentScreen));
            }

            while (modsListKey.wasPressed()) {
                client.setScreen(new BuiltInModsScreen(client.currentScreen));
            }

            while (fullbrightKey.wasPressed()) {
                ModConfig.INSTANCE.fullbright = !ModConfig.INSTANCE.fullbright;
                ModConfig.save();
            }

            while (dynLightKey.wasPressed()) {
                ModConfig.INSTANCE.dynamicLights = !ModConfig.INSTANCE.dynamicLights;
                ModConfig.save();
            }

            if (ModConfig.INSTANCE.autoSprint && client.options.forwardKey.isPressed() && !client.player.isSneaking()) {
                client.player.setSprinting(true);
            }

            DynamicLightHandler.onClientTick(client);
            WaypointManager.onClientTick(client);
        });
    }
}
