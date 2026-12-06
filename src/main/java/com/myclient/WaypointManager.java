package com.myclient;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class WaypointManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("myclient_waypoints.json");
    private static final Type LIST_TYPE = new TypeToken<List<Waypoint>>() {}.getType();

    private static final List<Waypoint> WAYPOINTS = new ArrayList<>();
    private static boolean wasDead = false;

    public static class Waypoint {
        public String name;
        public int x;
        public int y;
        public int z;
        public int color;
        public String dimension;
        public boolean isDeath;

        public Waypoint(String name, int x, int y, int z, int color, String dimension, boolean isDeath) {
            this.name = name;
            this.x = x;
            this.y = y;
            this.z = z;
            this.color = color;
            this.dimension = dimension;
            this.isDeath = isDeath;
        }
    }

    private WaypointManager() {
    }

    public static void load() {
        WAYPOINTS.clear();
        try {
            if (Files.exists(FILE)) {
                List<Waypoint> loaded = GSON.fromJson(Files.readString(FILE), LIST_TYPE);
                if (loaded != null) {
                    WAYPOINTS.addAll(loaded);
                }
            }
        } catch (Exception ignored) {
        }
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(WAYPOINTS));
        } catch (Exception ignored) {
        }
    }

    public static List<Waypoint> getAll() {
        return Collections.unmodifiableList(WAYPOINTS);
    }

    public static List<Waypoint> getForCurrentDimension(MinecraftClient client) {
        if (client.world == null) return List.of();
        String currentDim = client.world.getRegistryKey().getValue().toString();
        List<Waypoint> result = new ArrayList<>();
        for (Waypoint wp : WAYPOINTS) {
            if (currentDim.equals(wp.dimension)) {
                result.add(wp);
            }
        }
        return result;
    }

    public static void addWaypoint(String name, int x, int y, int z, int color, String dimension, boolean isDeath) {
        if (isDeath) {
            WAYPOINTS.removeIf(wp -> wp.isDeath && dimension.equals(wp.dimension));
        }
        WAYPOINTS.add(new Waypoint(name, x, y, z, color, dimension, isDeath));
        save();
    }

    public static void removeWaypoint(Waypoint wp) {
        WAYPOINTS.remove(wp);
        save();
    }

    public static void onClientTick(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            wasDead = false;
            return;
        }

        boolean deadNow = client.player.isDead();
        if (deadNow && !wasDead) {
            wasDead = true;
            String dim = client.world.getRegistryKey().getValue().toString();
            addWaypoint(
                "Смерть",
                client.player.getBlockX(),
                client.player.getBlockY(),
                client.player.getBlockZ(),
                0xFFEF4444,
                dim,
                true
            );
        } else if (!deadNow) {
            wasDead = false;
        }
    }
}
