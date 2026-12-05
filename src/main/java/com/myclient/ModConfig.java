package com.myclient;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class ModConfig {
    public static ModConfig INSTANCE = new ModConfig();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("myclient.json");

    public boolean customCrosshair = true;
    public boolean useImageCrosshair = false;
    public int crosshairSize = 5;
    public int crosshairThickness = 1;
    public int crosshairGap = 2;
    public boolean crosshairDot = true;
    public int crosshairColorIndex = 0;

    public boolean fpsCounter = true;
    public boolean jadeHud = true;
    public boolean appleSkinHud = true;
    public boolean armorHud = true;
    public boolean darkTheme = true;
    public boolean dynamicLights = true;
    public boolean fullbright = false;
    public boolean autoSprint = true;
    public boolean zoomEnabled = true;

    public static final int[] COLORS = {
        0xFF00FF66, // зелёный CS
        0xFFFFFFFF, // белый
        0xFF00E5FF, // голубой
        0xFFFF3355, // красный
        0xFFFFEA00, // жёлтый
        0xFFFF77FF  // розовый
    };

    public int getCrosshairColor() {
        return COLORS[Math.abs(crosshairColorIndex) % COLORS.length];
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                ModConfig loaded = GSON.fromJson(Files.readString(FILE), ModConfig.class);
                if (loaded != null) {
                    INSTANCE = loaded;
                }
            } else {
                save();
            }
        } catch (Exception e) {
            INSTANCE = new ModConfig();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(INSTANCE));
        } catch (Exception ignored) {
        }
    }
}
