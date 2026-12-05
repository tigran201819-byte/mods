package com.myclient;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

public class HudRenderer {
    public static void render(DrawContext ctx, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.options.debugEnabled || mc.options.hudHidden) return;

        ModConfig cfg = ModConfig.INSTANCE;
        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();

        // 1. FPS + координаты в стиле CS (слева сверху, без F3)
        if (cfg.fpsCounter) {
            int fps = mc.getCurrentFps();
            int fpsColor = fps >= 60 ? 0xFF4ADE80 : (fps >= 30 ? 0xFFFACC15 : 0xFFF87171);
            String fpsText = "FPS: " + fps;
            String coords = String.format("XYZ: %d %d %d",
                (int) mc.player.getX(), (int) mc.player.getY(), (int) mc.player.getZ());

            int boxW = Math.max(mc.textRenderer.getWidth(fpsText), mc.textRenderer.getWidth(coords)) + 12;
            ctx.fill(6, 6, 6 + boxW, 31, 0xCC09090B);
            ctx.drawBorder(6, 6, boxW, 25, 0xFF27272A);
            ctx.drawText(mc.textRenderer, fpsText, 12, 10, fpsColor, true);
            ctx.drawText(mc.textRenderer, coords, 12, 20, 0xFFD4D4D8, true);
        }

        // 2. Jade — иконка блока + название + статус добычи + мод / полоска HP моба
        if (cfg.jadeHud && mc.crosshairTarget != null) {
            renderJade(ctx, mc, w);
        }

        // 3. AppleSkin — золотая обводка сытости на шкале голода + предпросмотр еды в руке
        if (cfg.appleSkinHud && !mc.player.isCreative() && !mc.player.isSpectator()) {
            renderAppleSkin(ctx, mc, w, h);
        }

        // 4. HUD брони и прочности (справа снизу)
        if (cfg.armorHud) {
            int yPos = h - 22;
            for (ItemStack armor : mc.player.getArmorItems()) {
                if (!armor.isEmpty()) {
                    int xPos = w - 22;
                    ctx.drawItem(armor, xPos, yPos);
                    if (armor.isDamageable()) {
                        int left = armor.getMaxDamage() - armor.getDamage();
                        String dur = String.valueOf(left);
                        int color = left < armor.getMaxDamage() * 0.25 ? 0xFFF87171 : 0xFFE4E4E7;
                        int dw = mc.textRenderer.getWidth(dur);
                        ctx.drawText(mc.textRenderer, dur, xPos - dw - 4, yPos + 4, color, true);
                    }
                    yPos -= 18;
                }
            }
        }
    }

    private static void renderJade(DrawContext ctx, MinecraftClient mc, int screenW) {
        if (mc.crosshairTarget.getType() == HitResult.Type.BLOCK) {
            BlockHitResult bhr = (BlockHitResult) mc.crosshairTarget;
            BlockState state = mc.world.getBlockState(bhr.getBlockPos());
            if (state.isAir()) return;

            String title = state.getBlock().getName().getString();
            boolean canHarvest = !state.isToolRequired() || mc.player.getMainHandStack().isSuitableFor(state);
            String harvestText = canHarvest ? "✔ Можно добыть" : "✖ Нужен инструмент";
            int harvestColor = canHarvest ? 0xFF4ADE80 : 0xFFF87171;

            Identifier id = Registries.BLOCK.getId(state.getBlock());
            String modName = getModName(id.getNamespace());

            ItemStack icon = new ItemStack(state.getBlock());
            boolean hasIcon = !icon.isEmpty();

            int textW = Math.max(
                mc.textRenderer.getWidth(title),
                Math.max(mc.textRenderer.getWidth(harvestText), mc.textRenderer.getWidth(modName))
            );
            int padLeft = hasIcon ? 26 : 8;
            int boxW = padLeft + textW + 10;
            int boxH = 36;
            int x = (screenW - boxW) / 2;
            int y = 6;

            ctx.fill(x, y, x + boxW, y + boxH, 0xD909090B);
            ctx.drawBorder(x, y, boxW, boxH, 0xFF3F3F46);

            if (hasIcon) {
                ctx.drawItem(icon, x + 5, y + 10);
            }
            ctx.drawText(mc.textRenderer, title, x + padLeft, y + 5, 0xFFFFFFFF, true);
            ctx.drawText(mc.textRenderer, harvestText, x + padLeft, y + 15, harvestColor, true);
            ctx.drawText(mc.textRenderer, modName, x + padLeft, y + 25, 0xFF60A5FA, true);

        } else if (mc.crosshairTarget.getType() == HitResult.Type.ENTITY) {
            Entity entity = ((EntityHitResult) mc.crosshairTarget).getEntity();
            String title = entity.getDisplayName().getString();
            Identifier id = Registries.ENTITY_TYPE.getId(entity.getType());
            String modName = getModName(id.getNamespace());

            String hpText = null;
            float hpRatio = 0f;
            if (entity instanceof LivingEntity living) {
                float hp = Math.max(0f, living.getHealth());
                float maxHp = Math.max(1f, living.getMaxHealth());
                hpRatio = Math.min(1f, hp / maxHp);
                hpText = String.format("HP: %.1f / %.1f", hp, maxHp);
            }

            int textW = Math.max(mc.textRenderer.getWidth(title), mc.textRenderer.getWidth(modName));
            if (hpText != null) textW = Math.max(textW, Math.max(96, mc.textRenderer.getWidth(hpText)));

            int boxW = textW + 18;
            int boxH = hpText != null ? 40 : 26;
            int x = (screenW - boxW) / 2;
            int y = 6;

            ctx.fill(x, y, x + boxW, y + boxH, 0xD909090B);
            ctx.drawBorder(x, y, boxW, boxH, 0xFF3F3F46);
            ctx.drawText(mc.textRenderer, title, x + 9, y + 5, 0xFFFFFFFF, true);

            if (hpText != null) {
                int barX = x + 9;
                int barY = y + 16;
                int barW = boxW - 18;
                ctx.fill(barX, barY, barX + barW, barY + 6, 0xFF27272A);
                int fillW = (int) (barW * hpRatio);
                int barColor = hpRatio > 0.5f ? 0xFFEF4444 : (hpRatio > 0.25f ? 0xFFF59E0B : 0xFFDC2626);
                if (fillW > 0) ctx.fill(barX, barY, barX + fillW, barY + 6, barColor);
                ctx.drawText(mc.textRenderer, hpText, x + 9, y + 24, 0xFFE4E4E7, true);
                ctx.drawText(mc.textRenderer, modName, x + boxW - mc.textRenderer.getWidth(modName) - 9, y + 24, 0xFF60A5FA, true);
            } else {
                ctx.drawText(mc.textRenderer, modName, x + 9, y + 15, 0xFF60A5FA, true);
            }
        }
    }

    private static void renderAppleSkin(DrawContext ctx, MinecraftClient mc, int screenW, int screenH) {
        int right = screenW / 2 + 91;
        int top = screenH - 39;
        int foodLevel = mc.player.getHungerManager().getFoodLevel();
        float sat = mc.player.getHungerManager().getSaturationLevel();

        // 1. Золотые полоски насыщения (сытости) прямо поверх шкалы голода
        for (int i = 0; i < 10; i++) {
            float needed = (i + 1) * 2.0f;
            int iconX = right - i * 8 - 9;
            if (sat >= needed) {
                ctx.drawBorder(iconX, top, 9, 9, 0xFFFACC15);
            } else if (sat > i * 2.0f) {
                ctx.fill(iconX + 4, top, iconX + 9, top + 1, 0xFFFACC15);
                ctx.fill(iconX + 4, top + 8, iconX + 9, top + 9, 0xFFFACC15);
                ctx.fill(iconX + 8, top, iconX + 9, top + 9, 0xFFFACC15);
            }
        }

        // 2. Мигающий предпросмотр еды в руке прямо на шкале голода
        ItemStack held = mc.player.getMainHandStack();
        if (!held.isFood()) held = mc.player.getOffHandStack();

        String info = String.format("Сытость: %.1f", sat);
        if (held.isFood()) {
            FoodComponent food = held.getItem().getFoodComponent();
            if (food != null) {
                int addFood = food.getHunger();
                float addSat = addFood * food.getSaturationModifier() * 2.0f;
                int newFood = Math.min(20, foodLevel + addFood);
                float newSat = Math.min(newFood, sat + addSat);

                float pulse = (float) (0.35 + 0.55 * (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 220.0)));
                int alpha = ((int) (pulse * 255)) << 24;
                int foodPreviewColor = alpha | 0x4ADE80;
                int satPreviewColor = alpha | 0xFDE047;

                for (int i = 0; i < 10; i++) {
                    int iconX = right - i * 8 - 9;
                    int slotMax = (i + 1) * 2;
                    if (slotMax > foodLevel && i * 2 < newFood) {
                        ctx.fill(iconX + 1, top + 1, iconX + 8, top + 8, foodPreviewColor);
                    }
                    if (slotMax > sat && i * 2 < newSat) {
                        ctx.drawBorder(iconX, top, 9, 9, satPreviewColor);
                    }
                }
                info += String.format("  (+%d гол. / +%.1f сыт.)", addFood, addSat);
            }
        }

        int sw = mc.textRenderer.getWidth(info);
        int tx = screenW / 2 + 10;
        int ty = screenH - 51;
        ctx.fill(tx - 3, ty - 2, tx + sw + 3, ty + 10, 0xBB09090B);
        ctx.drawText(mc.textRenderer, info, tx, ty, 0xFFFDE047, true);
    }

    private static String getModName(String namespace) {
        if ("minecraft".equals(namespace)) return "Minecraft";
        return FabricLoader.getInstance()
            .getModContainer(namespace)
            .map(c -> c.getMetadata().getName())
            .orElse(namespace);
    }
}
