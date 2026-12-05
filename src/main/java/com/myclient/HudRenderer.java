package com.myclient;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.datafixers.util.Pair;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

import java.util.HashMap;
import java.util.Map;

public class HudRenderer {
    private static final Identifier GUI_ICONS = new Identifier("textures/gui/icons.png");
    private static final Identifier SATURATION_TEX = new Identifier("myclient", "textures/gui/saturation.png");

    // Кэши для нулевых лишних аллокаций на каждый кадр
    private static final Map<String, String> MOD_NAME_CACHE = new HashMap<>();
    private static Block cachedBlock = null;
    private static ItemStack cachedBlockIcon = ItemStack.EMPTY;
    private static int cachedFps = -1;
    private static String cachedFpsText = "FPS: 0";
    private static int cachedX = Integer.MIN_VALUE;
    private static int cachedY = Integer.MIN_VALUE;
    private static int cachedZ = Integer.MIN_VALUE;
    private static String cachedCoordsText = "XYZ: 0 0 0";

    public static void render(DrawContext ctx, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.options.debugEnabled || mc.options.hudHidden) return;

        ModConfig cfg = ModConfig.INSTANCE;
        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();

        // 1. FPS + координаты в стиле CS (кэшируем строки, чтобы не тратить FPS)
        if (cfg.fpsCounter) {
            int fps = mc.getCurrentFps();
            if (fps != cachedFps) {
                cachedFps = fps;
                cachedFpsText = "FPS: " + fps;
            }
            int px = (int) mc.player.getX();
            int py = (int) mc.player.getY();
            int pz = (int) mc.player.getZ();
            if (px != cachedX || py != cachedY || pz != cachedZ) {
                cachedX = px;
                cachedY = py;
                cachedZ = pz;
                cachedCoordsText = "XYZ: " + px + " " + py + " " + pz;
            }

            int fpsColor = fps >= 60 ? 0xFF4ADE80 : (fps >= 30 ? 0xFFFACC15 : 0xFFF87171);
            int boxW = Math.max(mc.textRenderer.getWidth(cachedFpsText), mc.textRenderer.getWidth(cachedCoordsText)) + 12;
            ctx.fill(6, 6, 6 + boxW, 31, 0xCC09090B);
            ctx.drawBorder(6, 6, boxW, 25, 0xFF27272A);
            ctx.drawText(mc.textRenderer, cachedFpsText, 12, 10, fpsColor, true);
            ctx.drawText(mc.textRenderer, cachedCoordsText, 12, 20, 0xFFD4D4D8, true);
        }

        // 2. Jade — блок + нужный инструмент / моб с настоящими сердцами (без слова Minecraft)
        if (cfg.jadeHud && mc.crosshairTarget != null) {
            renderJade(ctx, mc, w);
        }

        // 3. AppleSkin — правильная золотая обводка сытости + мигание еды, сердец и золотых доп. сердец от яблок
        if (cfg.appleSkinHud && mc.interactionManager != null && mc.interactionManager.hasStatusBars()) {
            renderAppleSkin(ctx, mc, w, h);
        }

        // 4. Индикатор кратности зума при активном зуме
        if (ZoomManager.isZoomHeld()) {
            String zTxt = String.format("Zoom: %.1fx (колёсико)", ZoomManager.getCurrentZoomLevel());
            int zw = mc.textRenderer.getWidth(zTxt);
            int zx = (w - zw) / 2;
            int zy = h - 64;
            ctx.fill(zx - 5, zy - 2, zx + zw + 5, zy + 10, 0xBB09090B);
            ctx.drawText(mc.textRenderer, zTxt, zx, zy, 0xFFE4E4E7, true);
        }

        // 5. HUD брони и прочности (справа снизу)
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

            Block block = state.getBlock();
            if (block != cachedBlock) {
                cachedBlock = block;
                cachedBlockIcon = new ItemStack(block);
            }

            String title = block.getName().getString();
            float hardness = state.getHardness(mc.world, bhr.getBlockPos());

            String toolLine;
            int toolColor;
            ItemStack toolIcon = ItemStack.EMPTY;

            if (hardness < 0.0f) {
                toolLine = "✖ Неразрушимо";
                toolColor = 0xFFF87171;
            } else {
                ToolInfo info = getRequiredTool(state);
                boolean canHarvest = !state.isToolRequired() || mc.player.getMainHandStack().isSuitableFor(state);
                toolIcon = info.icon;
                if (info.name != null) {
                    if (canHarvest) {
                        toolLine = "✔ " + info.name;
                        toolColor = 0xFF4ADE80;
                    } else {
                        toolLine = "✖ Нужен: " + info.name;
                        toolColor = 0xFFF87171;
                    }
                } else {
                    toolLine = canHarvest ? "✔ Ломается рукой" : "✖ Нужен инструмент";
                    toolColor = canHarvest ? 0xFF4ADE80 : 0xFFF87171;
                }
            }

            Identifier id = Registries.BLOCK.getId(block);
            String modName = "minecraft".equals(id.getNamespace()) ? null : getModName(id.getNamespace());

            boolean hasBlockIcon = !cachedBlockIcon.isEmpty();
            boolean hasToolIcon = !toolIcon.isEmpty();

            int padLeft = hasBlockIcon ? 26 : 8;
            int toolLineW = mc.textRenderer.getWidth(toolLine) + (hasToolIcon ? 14 : 0);
            int textW = Math.max(mc.textRenderer.getWidth(title), toolLineW);
            if (modName != null) {
                textW = Math.max(textW, mc.textRenderer.getWidth(modName));
            }

            int boxW = padLeft + textW + 10;
            int boxH = modName != null ? 38 : 28;
            int x = (screenW - boxW) / 2;
            int y = 6;

            ctx.fill(x, y, x + boxW, y + boxH, 0xD909090B);
            ctx.drawBorder(x, y, boxW, boxH, 0xFF3F3F46);

            if (hasBlockIcon) {
                ctx.drawItem(cachedBlockIcon, x + 5, y + (boxH - 16) / 2);
            }

            ctx.drawText(mc.textRenderer, title, x + padLeft, y + 5, 0xFFFFFFFF, true);

            int toolTextX = x + padLeft;
            if (hasToolIcon) {
                ctx.getMatrices().push();
                ctx.getMatrices().translate(toolTextX, y + 14.5f, 0);
                ctx.getMatrices().scale(0.65f, 0.65f, 1.0f);
                ctx.drawItem(toolIcon, 0, 0);
                ctx.getMatrices().pop();
                toolTextX += 13;
            }
            ctx.drawText(mc.textRenderer, toolLine, toolTextX, y + 16, toolColor, true);

            if (modName != null) {
                ctx.drawText(mc.textRenderer, modName, x + padLeft, y + 27, 0xFF60A5FA, true);
            }

        } else if (mc.crosshairTarget.getType() == HitResult.Type.ENTITY) {
            Entity entity = ((EntityHitResult) mc.crosshairTarget).getEntity();
            String title = entity.getDisplayName().getString();
            Identifier id = Registries.ENTITY_TYPE.getId(entity.getType());
            String modName = "minecraft".equals(id.getNamespace()) ? null : getModName(id.getNamespace());

            if (entity instanceof LivingEntity living) {
                float hp = Math.max(0f, living.getHealth());
                float maxHp = Math.max(1f, living.getMaxHealth());
                int totalHearts = (int) Math.ceil(maxHp / 2.0f);
                boolean drawHeartRow = totalHearts <= 20;

                int heartsPerRow = Math.min(10, totalHearts);
                int heartRows = drawHeartRow ? ((totalHearts + 9) / 10) : 1;
                String compactHp = String.format("%.1f / %.1f", hp, maxHp);

                int hpContentW = drawHeartRow
                    ? (heartsPerRow * 9 + 2)
                    : (13 + mc.textRenderer.getWidth(compactHp));

                int contentW = Math.max(mc.textRenderer.getWidth(title), hpContentW);
                if (modName != null) contentW = Math.max(contentW, mc.textRenderer.getWidth(modName));

                int boxW = contentW + 18;
                int boxH = 17 + heartRows * 10 + (modName != null ? 11 : 3);
                int x = (screenW - boxW) / 2;
                int y = 6;

                ctx.fill(x, y, x + boxW, y + boxH, 0xD909090B);
                ctx.drawBorder(x, y, boxW, boxH, 0xFF3F3F46);
                ctx.drawText(mc.textRenderer, title, x + 9, y + 5, 0xFFFFFFFF, true);

                RenderSystem.enableBlend();
                RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

                int heartsStartY = y + 16;
                if (drawHeartRow) {
                    int hpRounded = (int) Math.ceil(hp);
                    for (int i = 0; i < totalHearts; i++) {
                        int row = i / 10;
                        int col = i % 10;
                        int hx = x + 9 + col * 9;
                        int hy = heartsStartY + row * 10;

                        ctx.drawTexture(GUI_ICONS, hx, hy, 16, 0, 9, 9);
                        int heartHp = (i + 1) * 2;
                        if (hpRounded >= heartHp) {
                            ctx.drawTexture(GUI_ICONS, hx, hy, 52, 0, 9, 9);
                        } else if (hpRounded == heartHp - 1) {
                            ctx.drawTexture(GUI_ICONS, hx, hy, 61, 0, 9, 9);
                        }
                    }
                } else {
                    ctx.drawTexture(GUI_ICONS, x + 9, heartsStartY, 16, 0, 9, 9);
                    ctx.drawTexture(GUI_ICONS, x + 9, heartsStartY, 52, 0, 9, 9);
                    ctx.drawText(mc.textRenderer, compactHp, x + 21, heartsStartY + 1, 0xFFFFFFFF, true);
                }

                RenderSystem.disableBlend();

                if (modName != null) {
                    ctx.drawText(mc.textRenderer, modName, x + 9, heartsStartY + heartRows * 10 + 1, 0xFF60A5FA, true);
                }
            } else {
                int contentW = mc.textRenderer.getWidth(title);
                if (modName != null) contentW = Math.max(contentW, mc.textRenderer.getWidth(modName));
                int boxW = contentW + 18;
                int boxH = modName != null ? 28 : 18;
                int x = (screenW - boxW) / 2;
                int y = 6;
                ctx.fill(x, y, x + boxW, y + boxH, 0xD909090B);
                ctx.drawBorder(x, y, boxW, boxH, 0xFF3F3F46);
                ctx.drawText(mc.textRenderer, title, x + 9, y + 5, 0xFFFFFFFF, true);
                if (modName != null) {
                    ctx.drawText(mc.textRenderer, modName, x + 9, y + 16, 0xFF60A5FA, true);
                }
            }
        }
    }

    private static void renderAppleSkin(DrawContext ctx, MinecraftClient mc, int screenW, int screenH) {
        int foodLevel = mc.player.getHungerManager().getFoodLevel();
        float sat = mc.player.getHungerManager().getSaturationLevel();

        boolean ridingLiving = mc.player.getVehicle() instanceof LivingEntity;
        int right = screenW / 2 + 91;
        int left = screenW / 2 - 91;
        int top = screenH - 39;

        RenderSystem.enableBlend();

        // 1. Точная золотая обводка текущей сытости по силуэту ванильной ножки
        if (!ridingLiving) {
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            for (int i = 0; i < 10; i++) {
                int iconX = right - i * 8 - 9;
                float slotFull = (i + 1) * 2.0f;
                float slotHalf = i * 2.0f;
                if (sat >= slotFull) {
                    ctx.drawTexture(SATURATION_TEX, iconX, top, 0, 0, 9, 9, 18, 9);
                } else if (sat > slotHalf) {
                    ctx.drawTexture(SATURATION_TEX, iconX, top, 9, 0, 9, 9, 18, 9);
                }
            }
        }

        // 2. Еда в руке -> мигающие ножки голода, золотая сытость, реген HP и доп. золотые сердца (золотое/чар. яблоко!)
        ItemStack held = mc.player.getMainHandStack();
        if (!held.isFood()) held = mc.player.getOffHandStack();

        if (held.isFood()) {
            FoodComponent food = held.getItem().getFoodComponent();
            if (food != null) {
                float pulse = (float) (0.25 + 0.70 * (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 220.0)));
                int addFood = food.getHunger();
                float addSat = addFood * food.getSaturationModifier() * 2.0f;
                int newFood = Math.min(20, foodLevel + addFood);
                float newSat = Math.min(newFood, sat + addSat);

                // Проверяем эффекты еды (поглощение от золотого/чар. яблока, регенерация и т.д.)
                float foodAbsorption = 0.0f;
                float regenHeal = 0.0f;
                for (Pair<StatusEffectInstance, Float> pair : food.getStatusEffects()) {
                    StatusEffectInstance effect = pair.getFirst();
                    if (effect == null) continue;
                    if (effect.getEffectType() == StatusEffects.ABSORPTION) {
                        foodAbsorption = Math.max(foodAbsorption, (effect.getAmplifier() + 1) * 4.0f);
                    } else if (effect.getEffectType() == StatusEffects.REGENERATION) {
                        int period = Math.max(1, 50 >> effect.getAmplifier());
                        regenHeal += (float) effect.getDuration() / period;
                    }
                }

                if (!ridingLiving) {
                    // Мигающее восстановление голода
                    RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, pulse);
                    for (int i = 0; i < 10; i++) {
                        int iconX = right - i * 8 - 9;
                        int slotFull = (i + 1) * 2;
                        int slotHalf = i * 2;
                        if (newFood > foodLevel && slotHalf < newFood) {
                            if (newFood >= slotFull) {
                                if (foodLevel < slotFull) {
                                    ctx.drawTexture(GUI_ICONS, iconX, top, 52, 27, 9, 9);
                                }
                            } else if (newFood == slotHalf + 1 && foodLevel <= slotHalf) {
                                ctx.drawTexture(GUI_ICONS, iconX, top, 61, 27, 9, 9);
                            }
                        }
                    }

                    // Мигающая золотая обводка будущей сытости
                    for (int i = 0; i < 10; i++) {
                        int iconX = right - i * 8 - 9;
                        float slotFull = (i + 1) * 2.0f;
                        float slotHalf = i * 2.0f;
                        if (newSat > sat && slotHalf < newSat) {
                            if (newSat >= slotFull) {
                                ctx.drawTexture(SATURATION_TEX, iconX, top, 0, 0, 9, 9, 18, 9);
                            } else if (newSat > slotHalf) {
                                ctx.drawTexture(SATURATION_TEX, iconX, top, 9, 0, 9, 9, 18, 9);
                            }
                        }
                    }
                }

                // 3. Мигающие красные сердца (лечение от сытости или регенерации яблока)
                float hp = mc.player.getHealth();
                float maxHp = mc.player.getMaxHealth();
                int maxHearts = (int) Math.ceil(maxHp / 2.0f);
                int healthRows = Math.max(1, (maxHearts + 9) / 10);
                int rowHeight = Math.max(10 - (healthRows - 2), 3);
                if (healthRows <= 2) rowHeight = 10;

                float naturalHeal = 0.0f;
                if (newFood >= 18) {
                    float healFromSat = newFood >= 20 ? (newSat / 6.0f) : 0.0f;
                    float healFromFood = Math.max(0.0f, (newFood - 17) * 0.65f);
                    naturalHeal = Math.max(1.0f, healFromSat + healFromFood);
                }

                if (hp < maxHp && (naturalHeal > 0f || regenHeal > 0f)) {
                    float potentialHp = Math.min(maxHp, hp + naturalHeal + regenHeal);
                    int curHpInt = (int) Math.ceil(hp);
                    int targetHpInt = (int) Math.ceil(potentialHp);

                    RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, pulse);
                    for (int i = 0; i < maxHearts; i++) {
                        int slotFull = (i + 1) * 2;
                        int slotHalf = i * 2;
                        if (targetHpInt <= slotHalf || curHpInt >= slotFull) continue;

                        int row = i / 10;
                        int col = i % 10;
                        int hx = left + col * 8;
                        int hy = top - row * rowHeight;

                        if (targetHpInt >= slotFull) {
                            ctx.drawTexture(GUI_ICONS, hx, hy, 52, 0, 9, 9);
                        } else if (targetHpInt == slotHalf + 1) {
                            ctx.drawTexture(GUI_ICONS, hx, hy, 61, 0, 9, 9);
                        }
                    }
                }

                // 4. Мигающие ЗОЛОТЫЕ доп. сердца (Absorption) от золотого яблока (2 сердца) и чар. яблока (8 сердец)!
                float curAbs = mc.player.getAbsorptionAmount();
                if (foodAbsorption > curAbs) {
                    int totalAbsHearts = (int) Math.ceil(foodAbsorption / 2.0f);
                    int curAbsInt = (int) Math.ceil(curAbs);
                    int targetAbsInt = (int) Math.ceil(foodAbsorption);

                    // Если у игрока уже надеты доспехи (есть полоска брони), в ванили доп. сердца рисуются прямо над сердцами здоровья
                    int absBaseY = top - healthRows * rowHeight;

                    RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, pulse);
                    for (int i = 0; i < totalAbsHearts; i++) {
                        int slotFull = (i + 1) * 2;
                        int slotHalf = i * 2;
                        if (curAbsInt >= slotFull) continue;

                        int row = i / 10;
                        int col = i % 10;
                        int hx = left + col * 8;
                        int hy = absBaseY - row * rowHeight;

                        // Контур сердца + золотое сердце (160,0 — полное, 169,0 — половина)
                        ctx.drawTexture(GUI_ICONS, hx, hy, 16, 0, 9, 9);
                        if (targetAbsInt >= slotFull) {
                            ctx.drawTexture(GUI_ICONS, hx, hy, 160, 0, 9, 9);
                        } else if (targetAbsInt == slotHalf + 1) {
                            ctx.drawTexture(GUI_ICONS, hx, hy, 169, 0, 9, 9);
                        }
                    }
                }
            }
        }

        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.disableBlend();
    }

    private record ToolInfo(String name, ItemStack icon) {}

    private static ToolInfo getRequiredTool(BlockState state) {
        String tierPrefix = "";
        int tier = 0;
        if (state.isIn(BlockTags.NEEDS_DIAMOND_TOOL)) {
            tierPrefix = "Алмазн. ";
            tier = 3;
        } else if (state.isIn(BlockTags.NEEDS_IRON_TOOL)) {
            tierPrefix = "Железн. ";
            tier = 2;
        } else if (state.isIn(BlockTags.NEEDS_STONE_TOOL)) {
            tierPrefix = "Камен. ";
            tier = 1;
        }

        if (state.isIn(BlockTags.PICKAXE_MINEABLE)) {
            Item icon = switch (tier) {
                case 3 -> Items.DIAMOND_PICKAXE;
                case 2 -> Items.IRON_PICKAXE;
                case 1 -> Items.STONE_PICKAXE;
                default -> Items.WOODEN_PICKAXE;
            };
            return new ToolInfo(tierPrefix + "Кирка", new ItemStack(icon));
        }
        if (state.isIn(BlockTags.AXE_MINEABLE)) {
            Item icon = switch (tier) {
                case 3 -> Items.DIAMOND_AXE;
                case 2 -> Items.IRON_AXE;
                case 1 -> Items.STONE_AXE;
                default -> Items.WOODEN_AXE;
            };
            return new ToolInfo(tierPrefix + "Топор", new ItemStack(icon));
        }
        if (state.isIn(BlockTags.SHOVEL_MINEABLE)) {
            Item icon = switch (tier) {
                case 3 -> Items.DIAMOND_SHOVEL;
                case 2 -> Items.IRON_SHOVEL;
                case 1 -> Items.STONE_SHOVEL;
                default -> Items.WOODEN_SHOVEL;
            };
            return new ToolInfo(tierPrefix + "Лопата", new ItemStack(icon));
        }
        if (state.isIn(BlockTags.HOE_MINEABLE)) {
            Item icon = switch (tier) {
                case 3 -> Items.DIAMOND_HOE;
                case 2 -> Items.IRON_HOE;
                case 1 -> Items.STONE_HOE;
                default -> Items.WOODEN_HOE;
            };
            return new ToolInfo(tierPrefix + "Мотыга", new ItemStack(icon));
        }
        if (state.isOf(Blocks.COBWEB) || state.isIn(BlockTags.LEAVES) || state.isIn(BlockTags.WOOL)
                || state.isOf(Blocks.VINE) || state.isOf(Blocks.GLOW_LICHEN)) {
            return new ToolInfo("Ножницы", new ItemStack(Items.SHEARS));
        }
        if (state.isOf(Blocks.BAMBOO)) {
            return new ToolInfo("Меч", new ItemStack(Items.IRON_SWORD));
        }
        return new ToolInfo(null, ItemStack.EMPTY);
    }

    private static String getModName(String namespace) {
        return MOD_NAME_CACHE.computeIfAbsent(namespace, ns ->
            FabricLoader.getInstance()
                .getModContainer(ns)
                .map(c -> c.getMetadata().getName())
                .orElse(ns)
        );
    }
}
