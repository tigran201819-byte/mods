package com.myclient;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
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

/**
 * Исправленный и оптимизированный движок динамического света (как LambDynamicLights).
 * Использует scheduleBlockRenders(sx, sy, sz) (3 аргумента = координаты секций чанков!),
 * поэтому блоки, пол и стены пещеры вокруг факела реально светятся, без лишней нагрузки на FPS.
 */
public class DynamicLightManager {
    private static final int MAX_SOURCES = 10;
    private static final double MAX_RADIUS = 13.0;
    private static final double MAX_RADIUS_SQ = MAX_RADIUS * MAX_RADIUS;
    private static final int UPDATE_RADIUS_BLOCKS = 13;

    public static volatile boolean hasActiveLights = false;
    private static volatile double[] lightX = new double[0];
    private static volatile double[] lightY = new double[0];
    private static volatile double[] lightZ = new double[0];
    private static volatile int[] lightLevel = new int[0];

    private static final LongOpenHashSet lastLitSections = new LongOpenHashSet(32);
    private static final LongOpenHashSet currentLitSections = new LongOpenHashSet(32);

    private static double lastPlayerX = Double.NaN;
    private static double lastPlayerY = Double.NaN;
    private static double lastPlayerZ = Double.NaN;
    private static int lastPlayerLight = -1;
    private static int lastSourceCount = 0;
    private static int tickCounter = 0;

    // Буферы без аллокаций каждый тик
    private static final double[] tmpX = new double[MAX_SOURCES];
    private static final double[] tmpY = new double[MAX_SOURCES];
    private static final double[] tmpZ = new double[MAX_SOURCES];
    private static final int[] tmpL = new int[MAX_SOURCES];

    public static void reset() {
        hasActiveLights = false;
        lightX = new double[0];
        lightY = new double[0];
        lightZ = new double[0];
        lightLevel = new int[0];
        lastLitSections.clear();
        currentLitSections.clear();
        lastPlayerX = Double.NaN;
        lastPlayerLight = -1;
        lastSourceCount = 0;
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
        // Проверяем каждые 2 тика (10 раз/сек) — плавно и минимальная нагрузка на CPU
        if ((tickCounter & 1) != 0) return;

        PlayerEntity player = client.player;
        int playerLight = getEntityLightLevel(player, player.isSubmergedInWater());

        int count = 0;
        if (playerLight > 0) {
            tmpX[count] = player.getX();
            tmpY[count] = player.getEyeY() - 0.2;
            tmpZ[count] = player.getZ();
            tmpL[count] = playerLight;
            count++;
        }

        // Свет от выброшенных факелов, других игроков и горящих мобов рядом
        Box searchBox = player.getBoundingBox().expand(16.0);
        for (Entity entity : client.world.getOtherEntities(player, searchBox)) {
            if (count >= MAX_SOURCES) break;
            int lvl = getEntityLightLevel(entity, entity.isSubmergedInWater());
            if (lvl > 0) {
                tmpX[count] = entity.getX();
                tmpY[count] = entity.getY() + entity.getHeight() * 0.5;
                tmpZ[count] = entity.getZ();
                tmpL[count] = lvl;
                count++;
            }
        }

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
        System.arraycopy(tmpX, 0, nx, 0, count);
        System.arraycopy(tmpY, 0, ny, 0, count);
        System.arraycopy(tmpZ, 0, nz, 0, count);
        System.arraycopy(tmpL, 0, nl, 0, count);

        lightX = nx;
        lightY = ny;
        lightZ = nz;
        lightLevel = nl;
        hasActiveLights = true;

        // Пересобираем чанки только если игрок сдвинулся >= 0.5 блока или сменил факел
        double dx = player.getX() - lastPlayerX;
        double dy = player.getY() - lastPlayerY;
        double dz = player.getZ() - lastPlayerZ;
        boolean needRebuild = Double.isNaN(lastPlayerX)
            || (dx * dx + dy * dy + dz * dz) >= 0.25
            || playerLight != lastPlayerLight
            || count != lastSourceCount
            || (count > 1 && (tickCounter % 6 == 0));

        if (!needRebuild) return;

        lastPlayerX = player.getX();
        lastPlayerY = player.getY();
        lastPlayerZ = player.getZ();
        lastPlayerLight = playerLight;
        lastSourceCount = count;

        currentLitSections.clear();
        for (int i = 0; i < count; i++) {
            int bx = (int) Math.floor(nx[i]);
            int by = (int) Math.floor(ny[i]);
            int bz = (int) Math.floor(nz[i]);

            int minSx = ChunkSectionPos.getSectionCoord(bx - UPDATE_RADIUS_BLOCKS);
            int maxSx = ChunkSectionPos.getSectionCoord(bx + UPDATE_RADIUS_BLOCKS);
            int minSy = ChunkSectionPos.getSectionCoord(by - UPDATE_RADIUS_BLOCKS);
            int maxSy = ChunkSectionPos.getSectionCoord(by + UPDATE_RADIUS_BLOCKS);
            int minSz = ChunkSectionPos.getSectionCoord(bz - UPDATE_RADIUS_BLOCKS);
            int maxSz = ChunkSectionPos.getSectionCoord(bz + UPDATE_RADIUS_BLOCKS);

            for (int sx = minSx; sx <= maxSx; sx++) {
                for (int sy = minSy; sy <= maxSy; sy++) {
                    for (int sz = minSz; sz <= maxSz; sz++) {
                        currentLitSections.add(ChunkSectionPos.asLong(sx, sy, sz));
                    }
                }
            }
        }

        // ВАЖНО: scheduleBlockRenders(sx, sy, sz) с 3 аргументами принимает именно координаты секций!
        LongIterator it = currentLitSections.iterator();
        while (it.hasNext()) {
            long packed = it.nextLong();
            client.worldRenderer.scheduleBlockRenders(
                ChunkSectionPos.unpackX(packed),
                ChunkSectionPos.unpackY(packed),
                ChunkSectionPos.unpackZ(packed)
            );
        }

        LongIterator oldIt = lastLitSections.iterator();
        while (oldIt.hasNext()) {
            long packed = oldIt.nextLong();
            if (!currentLitSections.contains(packed)) {
                client.worldRenderer.scheduleBlockRenders(
                    ChunkSectionPos.unpackX(packed),
                    ChunkSectionPos.unpackY(packed),
                    ChunkSectionPos.unpackZ(packed)
                );
            }
        }

        lastLitSections.clear();
        lastLitSections.addAll(currentLitSections);
    }

    private static void clearAndRefresh(MinecraftClient client) {
        hasActiveLights = false;
        lightX = new double[0];
        lightY = new double[0];
        lightZ = new double[0];
        lightLevel = new int[0];
        lastPlayerX = Double.NaN;
        lastPlayerLight = -1;
        lastSourceCount = 0;

        LongIterator it = lastLitSections.iterator();
        while (it.hasNext()) {
            long packed = it.nextLong();
            client.worldRenderer.scheduleBlockRenders(
                ChunkSectionPos.unpackX(packed),
                ChunkSectionPos.unpackY(packed),
                ChunkSectionPos.unpackZ(packed)
            );
        }
        lastLitSections.clear();
        currentLitSections.clear();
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

            // Реалистичное затухание как у настоящего поставленного факела (15 -> 14 -> ... -> 0)
            int distInt = (int) Math.sqrt(distSq);
            int level = lvls[i] - distInt;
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
