package com.myclient;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class CrosshairManager {
    private static final Identifier PNG_ID = new Identifier("myclient", "custom_crosshair");
    public static final Path IMAGE_PATH = FabricLoader.getInstance()
        .getConfigDir().resolve("myclient").resolve("crosshair.png");
    private static volatile boolean imageLoaded = false;

    public static void loadImageCrosshair() {
        try {
            Files.createDirectories(IMAGE_PATH.getParent());
            if (!Files.exists(IMAGE_PATH)) {
                imageLoaded = false;
                return;
            }
            try (InputStream in = Files.newInputStream(IMAGE_PATH)) {
                NativeImage img = NativeImage.read(in);
                MinecraftClient client = MinecraftClient.getInstance();
                if (client != null) {
                    client.execute(() -> {
                        try {
                            NativeImageBackedTexture tex = new NativeImageBackedTexture(img);
                            client.getTextureManager().registerTexture(PNG_ID, tex);
                            imageLoaded = true;
                        } catch (Exception e) {
                            img.close();
                            imageLoaded = false;
                        }
                    });
                } else {
                    img.close();
                }
            }
        } catch (Exception e) {
            imageLoaded = false;
        }
    }

    public static boolean isImageLoaded() {
        return imageLoaded;
    }

    public static void drawCrosshair(DrawContext ctx, int cx, int cy) {
        ModConfig cfg = ModConfig.INSTANCE;
        if (cfg.useImageCrosshair && imageLoaded) {
            int drawSize = Math.max(8, cfg.crosshairSize * 4);
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            ctx.drawTexture(PNG_ID, cx - drawSize / 2, cy - drawSize / 2, 0, 0, drawSize, drawSize, drawSize, drawSize);
            RenderSystem.disableBlend();
            return;
        }

        int color = cfg.getCrosshairColor();
        int s = cfg.crosshairSize;
        int t = cfg.crosshairThickness;
        int g = cfg.crosshairGap;
        int halfT = t / 2;

        ctx.fill(cx - halfT, cy - g - s, cx - halfT + t, cy - g, color);
        ctx.fill(cx - halfT, cy + g, cx - halfT + t, cy + g + s, color);
        ctx.fill(cx - g - s, cy - halfT, cx - g, cy - halfT + t, color);
        ctx.fill(cx + g, cy - halfT, cx + g + s, cy - halfT + t, color);

        if (cfg.crosshairDot) {
            ctx.fill(cx - halfT, cy - halfT, cx - halfT + t, cy - halfT + t, color);
        }
    }
}
