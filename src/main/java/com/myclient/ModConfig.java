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
    public String selectedPhotoName = "";
    public int crosshairSize = 5;
    public int crosshairThickness = 1;
    public int crosshairGap = 2;
    public boolean crosshairDot = true;
    public boolean crosshairOutline = true;
    public int crosshairColorIndex = 0;

    public boolean fpsCounter = true;
    public boolean jadeHud = true;
    public boolean appleSkinHud = true;
    public boolean armorHud = true;
    public boolean potionHud = true;
    public boolean combatHud = true;
    public boolean betterNearHud = true;
    public boolean waypointsEnabled = true;
    public boolean darkInventory = true;
    public boolean dynamicLights = true;
    public boolean fullbright = false;
    public boolean autoSprint = true;
    public boolean zoomEnabled = true;
    public boolean smoothZoomCamera = true;
    public boolean noFog = true;
    public boolean lowFire = true;
    public boolean fpsBoost = true;

    public static final int[] COLORS = {
        0xFF00FF66, // Зелёный CS
        0xFFFFFFFF, // Белый
        0xFF00E5FF, // Голубой
        0xFFFF3355, // Красный
        0xFFFFEA00, // Жёлтый
        0xFFFF77FF  // Розовый
    };

    public static final String[] COLOR_NAMES = {
        "Зелёный",
        "Белый",
        "Голубой",
        "Красный",
        "Жёлтый",
        "Розовый"
    };

    public int getCrosshairColor() {
        return COLORS[Math.abs(crosshairColorIndex) % COLORS.length];
    }

    public String getCrosshairColorName() {
        return COLOR_NAMES[Math.abs(crosshairColorIndex) % COLOR_NAMES.length];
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
