package com.myclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.entity.passive.GlowSquidEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.SpectralArrowEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkSectionPos;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Оптимизированный движок динамического света в стиле LambDynamicLights.
 * Обновляет только реально затронутые 16x16x16 секции чанков и использует квадрат дистанции без лишних аллокаций.
 */
public class DynamicLightManager {
    private static final double MAX_RADIUS = 10.5;
    private static final double MAX_RADIUS_SQ = MAX_RADIUS * MAX_RADIUS;
    private static final int SECTION_UPDATE_RADIUS = 11;

    public static volatile boolean hasActiveLights = false;
    private static volatile double[] lightX = new double[0];
    private static volatile double[] lightY = new double[0];
    private static volatile double[] lightZ = new double[0];
    private static volatile int[] lightLevel = new int[0];

    private static final Set<Long> lastLitSections = new HashSet<>();
    private static double lastPlayerX = Double.NaN;
    private static double lastPlayerY = Double.NaN;
    private static double lastPlayerZ = Double.NaN;
    private static int lastPlayerLight = -1;
    private static int tickCounter = 0;

    public static void reset() {
        hasActiveLights = false;
        lightX = new double[0];
        lightY = new double[0];
        lightZ = new double[0];
        lightLevel = new int[0];
        lastLitSections.clear();
        lastPlayerX = Double.NaN;
        lastPlayerLight = -1;
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.world == null || client.worldRenderer == null) {
            reset();
            return;
        }

        if (!ModConfig.INSTANCE.dynamicLights) {
            if (hasActiveLights || !lastLitSections.isEmpty()) {
                clearAndRefresh(client);
            }
            return;
        }

        tickCounter++;
        // Обновляем список источников каждые 2 тика (10 раз в секунду) — плавно и не сажает FPS
        if ((tickCounter & 1) != 0) return;

        PlayerEntity player = client.player;
        boolean submerged = player.isSubmergedInWater();
        int playerLight = getEntityLightLevel(player, submerged);

        List<Double> xs = new ArrayList<>(8);
        List<Double> ys = new ArrayList<>(8);
        List<Double> zs = new ArrayList<>(8);
        List<Integer> lvls = new ArrayList<>(8);

        if (playerLight > 0) {
            xs.add(player.getX());
            ys.add(player.getEyeY() - 0.25);
            zs.add(player.getZ());
            lvls.add(playerLight);
        }

        // Также ловим свет от выброшенных факелов, других игроков и горящих мобов рядом (радиус 18 блоков)
        Box searchBox = player.getBoundingBox().expand(18.0);
        for (Entity entity : client.world.getOtherEntities(player, searchBox)) {
            int lvl = getEntityLightLevel(entity, entity.isSubmergedInWater());
            if (lvl > 0 && xs.size() < 12) {
                xs.add(entity.getX());
                ys.add(entity.getY() + entity.getHeight() * 0.5);
                zs.add(entity.getZ());
                lvls.add(lvl);
            }
        }

        int count = xs.size();
        if (count == 0) {
            if (hasActiveLights || !lastLitSections.isEmpty()) {
                clearAndRefresh(client);
            }
            return;
        }

        double[] nx = new double[count];
        double[] ny = new double[count];
        double[] nz = new double[count];
        int[] nl = new int[count];
        for (int i = 0; i < count; i++) {
            nx[i] = xs.get(i);
            ny[i] = ys.get(i);
            nz[i] = zs.get(i);
            nl[i] = lvls.get(i);
        }

        lightX = nx;
        lightY = ny;
        lightZ = nz;
        lightLevel = nl;
        hasActiveLights = true;

        // Проверяем, сдвинулся ли игрок или поменялся ли свет (порог 0.45 блока — меньше пересборок чанков)
        double dx = player.getX() - lastPlayerX;
        double dy = player.getY() - lastPlayerY;
        double dz = player.getZ() - lastPlayerZ;
        boolean movedEnough = Double.isNaN(lastPlayerX)
            || (dx * dx + dy * dy + dz * dz) >= 0.20
            || playerLight != lastPlayerLight
            || count > 1;

        if (!movedEnough) return;

        lastPlayerX = player.getX();
        lastPlayerY = player.getY();
        lastPlayerZ = player.getZ();
        lastPlayerLight = playerLight;

        Set<Long> newLitSections = new HashSet<>(16);
        for (int i = 0; i < count; i++) {
            int bx = (int) Math.floor(nx[i]);
            int by = (int) Math.floor(ny[i]);
            int bz = (int) Math.floor(nz[i]);

            int minSx = ChunkSectionPos.getSectionCoord(bx - SECTION_UPDATE_RADIUS);
            int maxSx = ChunkSectionPos.getSectionCoord(bx + SECTION_UPDATE_RADIUS);
            int minSy = ChunkSectionPos.getSectionCoord(by - SECTION_UPDATE_RADIUS);
            int maxSy = ChunkSectionPos.getSectionCoord(by + SECTION_UPDATE_RADIUS);
            int minSz = ChunkSectionPos.getSectionCoord(bz - SECTION_UPDATE_RADIUS);
            int maxSz = ChunkSectionPos.getSectionCoord(bz + SECTION_UPDATE_RADIUS);

            for (int sx = minSx; sx <= maxSx; sx++) {
                for (int sy = minSy; sy <= maxSy; sy++) {
                    for (int sz = minSz; sz <= maxSz; sz++) {
                        newLitSections.add(ChunkSectionPos.asLong(sx, sy, sz));
                    }
                }
            }
        }

        // Обновляем только затронутые секции чанков (координаты секций >> 4!)
        Set<Long> toUpdate = new HashSet<>(newLitSections);
        toUpdate.addAll(lastLitSections);
        for (long packed : toUpdate) {
            int sx = ChunkSectionPos.unpackX(packed);
            int sy = ChunkSectionPos.unpackY(packed);
            int sz = ChunkSectionPos.unpackZ(packed);
            client.worldRenderer.scheduleBlockRenders(sx, sy, sz, sx, sy, sz);
        }

        lastLitSections.clear();
        lastLitSections.addAll(newLitSections);
    }

    private static void clearAndRefresh(MinecraftClient client) {
        hasActiveLights = false;
        lightX = new double[0];
        lightY = new double[0];
        lightZ = new double[0];
        lightLevel = new int[0];
        lastPlayerX = Double.NaN;
        lastPlayerLight = -1;

        for (long packed : lastLitSections) {
            int sx = ChunkSectionPos.unpackX(packed);
            int sy = ChunkSectionPos.unpackY(packed);
            int sz = ChunkSectionPos.unpackZ(packed);
            client.worldRenderer.scheduleBlockRenders(sx, sy, sz, sx, sy, sz);
        }
        lastLitSections.clear();
    }

    public static int getDynamicLightAt(BlockPos pos) {
        if (!hasActiveLights) return 0;
        double[] xs = lightX;
        double[] ys = lightY;
        double[] zs = lightZ;
        int[] lvls = lightLevel;
        int len = Math.min(xs.length, lvls.length);
        if (len == 0) return 0;

        double px = pos.getX() + 0.5;
        double py = pos.getY() + 0.5;
        double pz = pos.getZ() + 0.5;

        int maxLight = 0;
        for (int i = 0; i < len; i++) {
            double dx = px - xs[i];
            double dy = py - ys[i];
            double dz = pz - zs[i];
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq >= MAX_RADIUS_SQ) continue;

            double dist = Math.sqrt(distSq);
            double factor = 1.0 - (dist / MAX_RADIUS);
            int level = (int) Math.round(factor * lvls[i]);
            if (level > maxLight) {
                maxLight = level;
                if (maxLight >= 15) return 15;
            }
        }
        return maxLight;
    }

    private static int getEntityLightLevel(Entity entity, boolean submerged) {
        if (entity.isOnFire()) return 15;
        if (entity instanceof BlazeEntity) return 14;
        if (entity instanceof MagmaCubeEntity) return 10;
        if (entity instanceof GlowSquidEntity) return 10;
        if (entity instanceof SpectralArrowEntity) return 10;

        if (entity instanceof ItemEntity itemEntity) {
            return getItemLight(itemEntity.getStack(), submerged);
        }

        if (entity instanceof PlayerEntity p) {
            return Math.max(
                getItemLight(p.getMainHandStack(), submerged),
                getItemLight(p.getOffHandStack(), submerged)
            );
        }
        return 0;
    }

    private static int getItemLight(ItemStack stack, boolean submerged) {
        if (stack == null || stack.isEmpty()) return 0;
        Item item = stack.getItem();

        // Светят даже под водой
        if (item == Items.GLOWSTONE
                || item == Items.SEA_LANTERN
                || item == Items.SHROOMLIGHT
                || item == Items.JACK_O_LANTERN
                || item == Items.OCHRE_FROGLIGHT
                || item == Items.VERDANT_FROGLIGHT
                || item == Items.PEARLESCENT_FROGLIGHT
                || item == Items.BEACON
                || item == Items.CONDUIT
                || item == Items.END_ROD) {
            return 15;
        }
        if (item == Items.GLOW_BERRIES || item == Items.GLOW_INK_SAC || item == Items.GLOW_LICHEN) {
            return 10;
        }

        // Огненные источники (не светят под водой)
        if (!submerged) {
            if (item == Items.TORCH
                    || item == Items.LANTERN
                    || item == Items.LAVA_BUCKET
                    || item == Items.CAMPFIRE) {
                return 15;
            }
            if (item == Items.SOUL_TORCH
                    || item == Items.SOUL_LANTERN
                    || item == Items.SOUL_CAMPFIRE
                    || item == Items.BLAZE_ROD
                    || item == Items.BLAZE_POWDER) {
                return 12;
            }
            if (item == Items.REDSTONE_TORCH || item == Items.MAGMA_BLOCK || item == Items.MAGMA_CREAM) {
                return 9;
            }
        }
        return 0;
    }
}
