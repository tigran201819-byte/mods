package com.myclient;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.PotionUtil;

import java.util.Optional;

public final class ValuableItemDetector {

    public enum ValuableType {
        TOTEM("Тотем бессмертия", "#FACC15", 0xFFFACC15),
        GOLDEN_APPLE("Золотое яблоко", "#FDE047", 0xFFFDE047),
        ENCHANTED_GOLDEN_APPLE("Чар. золотое яблоко", "#E879F9", 0xFFE879F9),
        POTION("Зелье", "#38BDF8", 0xFF38BDF8),
        SPLASH_POTION("Взрывное зелье", "#60A5FA", 0xFF60A5FA),
        LINGERING_POTION("Туманное зелье", "#A78BFA", 0xFFA78BFA);

        private final String displayName;
        private final String hexColor;
        private final int argbColor;

        ValuableType(String displayName, String hexColor, int argbColor) {
            this.displayName = displayName;
            this.hexColor = hexColor;
            this.argbColor = argbColor;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getHexColor() {
            return hexColor;
        }

        public int getArgbColor() {
            return argbColor;
        }
    }

    private ValuableItemDetector() {
    }

    public static Optional<ValuableType> detect(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Optional.empty();
        }
        Item item = stack.getItem();

        if (item == Items.TOTEM_OF_UNDYING) {
            return Optional.of(ValuableType.TOTEM);
        }
        if (item == Items.ENCHANTED_GOLDEN_APPLE) {
            return Optional.of(ValuableType.ENCHANTED_GOLDEN_APPLE);
        }
        if (item == Items.GOLDEN_APPLE) {
            return Optional.of(ValuableType.GOLDEN_APPLE);
        }
        if (item == Items.POTION) {
            return Optional.of(ValuableType.POTION);
        }
        if (item == Items.SPLASH_POTION) {
            return Optional.of(ValuableType.SPLASH_POTION);
        }
        if (item == Items.LINGERING_POTION) {
            return Optional.of(ValuableType.LINGERING_POTION);
        }
        return Optional.empty();
    }

    public static int resolveDisplayColor(ItemStack stack, ValuableType type) {
        if (type == ValuableType.POTION || type == ValuableType.SPLASH_POTION || type == ValuableType.LINGERING_POTION) {
            int potionRgb = PotionUtil.getColor(stack);
            if (potionRgb != 0) {
                return 0xFF000000 | potionRgb;
            }
        }
        return type.getArgbColor();
    }

    public static String resolveLabel(ItemStack stack, ValuableType type) {
        if (type == ValuableType.POTION || type == ValuableType.SPLASH_POTION || type == ValuableType.LINGERING_POTION) {
            String custom = stack.getName().getString();
            if (custom != null && !custom.isBlank()) {
                return custom;
            }
        }
        return type.getDisplayName();
    }
}
