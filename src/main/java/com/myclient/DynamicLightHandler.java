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

public final class DynamicLightHandler {
    private static final int MAX_SOURCES = 10;
    private static final int MAX_RADIUS = 14;
    private static final double MAX_RADIUS_SQ = MAX_RADIUS * MAX_RADIUS;

    private static volatile boolean active = false;
    private static volatile double[] lightX = new double[0];
    private static volatile double[] lightY = new double[0];
    private static volatile double[] lightZ = new double[0];
    private static volatile int[] lightLevel = new int[0];

    private static final LongOpenHashSet lastSections = new LongOpenHashSet(32);
    private static final LongOpenHashSet nextSections = new LongOpenHashSet(32);

    private static double lastRebuildX = Double.NaN;
    private static double lastRebuildY = Double.NaN;
    private static double lastRebuildZ = Double.NaN;
    private static int lastPlayerLevel = 0;
    private static int lastSourceCount = 0;
    private static int tickCounter = 0;

    private static final double[] tmpX = new double[MAX_SOURCES];
    private static final double[] tmpY = new double[MAX_SOURCES];
    private static final double[] tmpZ = new double[MAX_SOURCES];
    private static final int[] tmpL = new int[MAX_SOURCES];

    private DynamicLightHandler() {
    }

    public static boolean isActive() {
        return active && ModConfig.INSTANCE.dynamicLights;
    }

    public static void reset() {
        active = false;
        lightX = new double[0];
        lightY = new double[0];
        lightZ = new double[0];
        lightLevel = new int[0];
        lastSections.clear();
        nextSections.clear();
        lastRebuildX = Double.NaN;
        lastPlayerLevel = 0;
        lastSourceCount = 0;
    }

    public static void onClientTick(MinecraftClient client) {
        if (client.player == null || client.world == null || client.worldRenderer == null) {
            reset();
            return;
        }

        if (!ModConfig.INSTANCE.dynamicLights) {
            if (active || !lastSections.isEmpty()) {
                clearLight(client);
            }
            return;
        }

        tickCounter++;
        if ((tickCounter & 1) != 0) return;

        PlayerEntity player = client.player;
        int heldLevel = getEntityLightLevel(player, player.isSubmergedInWater());

        int count = 0;
        if (heldLevel > 0) {
            tmpX[count] = player.getX();
            tmpY[count] = player.getEyeY() - 0.25;
            tmpZ[count] = player.getZ();
            tmpL[count] = heldLevel;
            count++;
        }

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
            if (active || !lastSections.isEmpty()) {
                clearLight(client);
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
        active = true;

        double dx = player.getX() - lastRebuildX;
        double dy = player.getY() - lastRebuildY;
        double dz = player.getZ() - lastRebuildZ;
        boolean needRebuild = Double.isNaN(lastRebuildX)
            || (dx * dx + dy * dy + dz * dz) >= 0.16
            || heldLevel != lastPlayerLevel
            || count != lastSourceCount
            || (count > 1 && (tickCounter % 6 == 0));

        if (!needRebuild) return;

        lastRebuildX = player.getX();
        lastRebuildY = player.getY();
        lastRebuildZ = player.getZ();
        lastPlayerLevel = heldLevel;
        lastSourceCount = count;

        nextSections.clear();
        for (int i = 0; i < count; i++) {
            int bx = (int) Math.floor(nx[i]);
            int by = (int) Math.floor(ny[i]);
            int bz = (int) Math.floor(nz[i]);

            int minSx = ChunkSectionPos.getSectionCoord(bx - MAX_RADIUS);
            int maxSx = ChunkSectionPos.getSectionCoord(bx + MAX_RADIUS);
            int minSy = ChunkSectionPos.getSectionCoord(by - MAX_RADIUS);
            int maxSy = ChunkSectionPos.getSectionCoord(by + MAX_RADIUS);
            int minSz = ChunkSectionPos.getSectionCoord(bz - MAX_RADIUS);
            int maxSz = ChunkSectionPos.getSectionCoord(bz + MAX_RADIUS);

            for (int sx = minSx; sx <= maxSx; sx++) {
                for (int sy = minSy; sy <= maxSy; sy++) {
                    for (int sz = minSz; sz <= maxSz; sz++) {
                        nextSections.add(ChunkSectionPos.asLong(sx, sy, sz));
                    }
                }
            }
        }

        LongIterator it = nextSections.iterator();
        while (it.hasNext()) {
            long packed = it.nextLong();
            client.worldRenderer.scheduleBlockRenders(
                ChunkSectionPos.unpackX(packed),
                ChunkSectionPos.unpackY(packed),
                ChunkSectionPos.unpackZ(packed)
            );
        }

        LongIterator oldIt = lastSections.iterator();
        while (oldIt.hasNext()) {
            long packed = oldIt.nextLong();
            if (!nextSections.contains(packed)) {
                client.worldRenderer.scheduleBlockRenders(
                    ChunkSectionPos.unpackX(packed),
                    ChunkSectionPos.unpackY(packed),
                    ChunkSectionPos.unpackZ(packed)
                );
            }
        }

        lastSections.clear();
        lastSections.addAll(nextSections);
    }

    private static void clearLight(MinecraftClient client) {
        active = false;
        lightX = new double[0];
        lightY = new double[0];
        lightZ = new double[0];
        lightLevel = new int[0];
        lastRebuildX = Double.NaN;
        lastPlayerLevel = 0;
        lastSourceCount = 0;

        LongIterator it = lastSections.iterator();
        while (it.hasNext()) {
            long packed = it.nextLong();
            client.worldRenderer.scheduleBlockRenders(
                ChunkSectionPos.unpackX(packed),
                ChunkSectionPos.unpackY(packed),
                ChunkSectionPos.unpackZ(packed)
            );
        }
        lastSections.clear();
        nextSections.clear();
    }

    public static int getLightAt(BlockPos pos) {
        if (!active) return 0;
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

            int falloff = (int) Math.floor(Math.sqrt(distSq));
            int light = lvls[i] - falloff;
            if (light > maxLight) {
                maxLight = light;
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
            return 14;
        }
        if (item == Items.GLOW_BERRIES || item == Items.GLOW_INK_SAC || item == Items.GLOW_LICHEN) {
            return 9;
        }

        if (!submerged) {
            if (item == Items.TORCH || item == Items.LANTERN || item == Items.LAVA_BUCKET || item == Items.CAMPFIRE) {
                return 14;
            }
            if (item == Items.SOUL_TORCH || item == Items.SOUL_LANTERN || item == Items.SOUL_CAMPFIRE
                    || item == Items.BLAZE_ROD || item == Items.BLAZE_POWDER) {
                return 11;
            }
            if (item == Items.REDSTONE_TORCH || item == Items.MAGMA_BLOCK || item == Items.MAGMA_CREAM) {
                return 8;
            }
        }
        return 0;
    }
}
