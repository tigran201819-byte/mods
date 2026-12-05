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

    /**
     * Рисует идеально симметричный прицел с точкой ровно по центру (cx, cy).
     * Исправлен ванильный сдвиг на 1-2 пикселя вниз/вправо.
     */
    public static void drawCrosshair(DrawContext ctx, int cx, int cy) {
        ModConfig cfg = ModConfig.INSTANCE;
        if (cfg.useImageCrosshair && imageLoaded) {
            int drawSize = Math.max(8, cfg.crosshairSize * 4);
            int left = cx - (drawSize - 1) / 2;
            int top = cy - (drawSize - 1) / 2;
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            ctx.drawTexture(PNG_ID, left, top, 0, 0, drawSize, drawSize, drawSize, drawSize);
            RenderSystem.disableBlend();
            return;
        }

        int color = cfg.getCrosshairColor();
        int outline = 0xCC000000;
        int s = cfg.crosshairSize;
        int t = cfg.crosshairThickness;
        int g = cfg.crosshairGap;

        // Идеально симметричные границы центральной точки [x0, x1) и [y0, y1)
        int x0 = cx - (t - 1) / 2;
        int x1 = x0 + t;
        int y0 = cy - (t - 1) / 2;
        int y1 = y0 + t;

        if (cfg.crosshairOutline) {
            // Обводка линий
            if (s > 0) {
                ctx.fill(x0 - 1, y0 - g - s - 1, x1 + 1, y0 - g + 1, outline);
                ctx.fill(x0 - 1, y1 + g - 1, x1 + 1, y1 + g + s + 1, outline);
                ctx.fill(x0 - g - s - 1, y0 - 1, x0 - g + 1, y1 + 1, outline);
                ctx.fill(x1 + g - 1, y0 - 1, x1 + g + s + 1, y1 + 1, outline);
            }
            if (cfg.crosshairDot) {
                ctx.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, outline);
            }
        }

        // Верхняя, нижняя, левая, правая линии на одинаковом расстоянии g от центра
        if (s > 0) {
            ctx.fill(x0, y0 - g - s, x1, y0 - g, color);
            ctx.fill(x0, y1 + g, x1, y1 + g + s, color);
            ctx.fill(x0 - g - s, y0, x0 - g, y1, color);
            ctx.fill(x1 + g, y0, x1 + g + s, y1, color);
        }

        // Точка строго по центру
        if (cfg.crosshairDot) {
            ctx.fill(x0, y0, x1, y1, color);
        }
    }
}
