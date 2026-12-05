package com.myclient;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

public class DynamicLightHelper {
    public static int getHeldLightLevel(PlayerEntity player) {
        if (player == null) return 0;
        return Math.max(
            getItemLight(player.getMainHandStack().getItem()),
            getItemLight(player.getOffHandStack().getItem())
        );
    }

    private static int getItemLight(Item item) {
        if (item == Items.TORCH
                || item == Items.LANTERN
                || item == Items.LAVA_BUCKET
                || item == Items.GLOWSTONE
                || item == Items.SHROOMLIGHT
                || item == Items.SEA_LANTERN
                || item == Items.JACK_O_LANTERN
                || item == Items.OCHRE_FROGLIGHT
                || item == Items.VERDANT_FROGLIGHT
                || item == Items.PEARLESCENT_FROGLIGHT) {
            return 14;
        }
        if (item == Items.SOUL_TORCH
                || item == Items.SOUL_LANTERN
                || item == Items.BLAZE_ROD
                || item == Items.END_ROD
                || item == Items.CAMPFIRE
                || item == Items.SOUL_CAMPFIRE) {
            return 10;
        }
        if (item == Items.REDSTONE_TORCH
                || item == Items.GLOW_BERRIES
                || item == Items.GLOW_INK_SAC
                || item == Items.MAGMA_BLOCK) {
            return 7;
        }
        return 0;
    }
}
