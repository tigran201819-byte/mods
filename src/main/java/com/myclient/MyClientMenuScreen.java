package com.myclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class MyClientMenuScreen extends Screen {
    private final Screen parent;

    public MyClientMenuScreen(Screen parent) {
        super(Text.literal("MyClient — Функции и Настройки"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        ModConfig c = ModConfig.INSTANCE;
        int left = this.width / 2 - 160;
        int right = this.width / 2 + 10;
        boolean compact = this.height < 295;
        int btnH = compact ? 15 : 18;
        int step = compact ? 17 : 20;
        int y = compact ? 17 : 22;

        // Верхний ряд — 3 быстрые кнопки
        addDrawableChild(ButtonWidget.builder(Text.literal("✦ Прицел"), b -> {
            if (client != null) client.setScreen(new CrosshairEditorScreen(this));
        }).dimensions(left, y, 102, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("📍 Метка (B)"), b -> {
            if (client != null) client.setScreen(new WaypointAddScreen(this));
        }).dimensions(left + 109, y, 102, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("⌨ Бинды"), b -> {
            if (client != null) client.setScreen(new KeybindsScreen(this));
        }).dimensions(left + 218, y, 102, btnH).build());

        int rowY = y + step + 4;

        // Левая колонка модулей
        addDrawableChild(ButtonWidget.builder(Text.literal("FPS + XYZ (CS): " + onOff(c.fpsCounter)), b -> {
            c.fpsCounter = !c.fpsCounter; refresh();
        }).dimensions(left, rowY, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("BetterNear (100m): " + onOff(c.betterNearHud)), b -> {
            c.betterNearHud = !c.betterNearHud; refresh();
        }).dimensions(left, rowY + step, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Метки (Waypoints): " + onOff(c.waypointsEnabled)), b -> {
            c.waypointsEnabled = !c.waypointsEnabled; refresh();
        }).dimensions(left, rowY + step * 2, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Jade (блоки/HP): " + onOff(c.jadeHud)), b -> {
            c.jadeHud = !c.jadeHud; refresh();
        }).dimensions(left, rowY + step * 3, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("AppleSkin (еда): " + onOff(c.appleSkinHud)), b -> {
            c.appleSkinHud = !c.appleSkinHud; refresh();
        }).dimensions(left, rowY + step * 4, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Зелья HUD: " + onOff(c.potionHud)), b -> {
            c.potionHud = !c.potionHud; refresh();
        }).dimensions(left, rowY + step * 5, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Тотемы/Ябл/Зелья: " + onOff(c.combatHud)), b -> {
            c.combatHud = !c.combatHud; refresh();
        }).dimensions(left, rowY + step * 6, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Свет факела: " + onOff(c.dynamicLights)), b -> {
            c.dynamicLights = !c.dynamicLights; refresh();
        }).dimensions(left, rowY + step * 7, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Fullbright (G): " + onOff(c.fullbright)), b -> {
            c.fullbright = !c.fullbright; refresh();
        }).dimensions(left, rowY + step * 8, 150, btnH).build());

        // Правая колонка модулей
        addDrawableChild(ButtonWidget.builder(Text.literal("Тёмный инвентарь: " + onOff(c.darkInventory)), b -> {
            c.darkInventory = !c.darkInventory; refresh();
        }).dimensions(right, rowY, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Зум (C + колёс.): " + onOff(c.zoomEnabled)), b -> {
            c.zoomEnabled = !c.zoomEnabled; refresh();
        }).dimensions(right, rowY + step, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Плавная камера: " + onOff(c.smoothZoomCamera)), b -> {
            c.smoothZoomCamera = !c.smoothZoomCamera; refresh();
        }).dimensions(right, rowY + step * 2, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Убрать туман: " + onOff(c.noFog)), b -> {
            c.noFog = !c.noFog; refresh();
        }).dimensions(right, rowY + step * 3, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Низкий огонь: " + onOff(c.lowFire)), b -> {
            c.lowFire = !c.lowFire; refresh();
        }).dimensions(right, rowY + step * 4, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Авто-спринт: " + onOff(c.autoSprint)), b -> {
            c.autoSprint = !c.autoSprint; refresh();
        }).dimensions(right, rowY + step * 5, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("HUD брони: " + onOff(c.armorHud)), b -> {
            c.armorHud = !c.armorHud; refresh();
        }).dimensions(right, rowY + step * 6, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Оптимизация FPS: " + onOff(c.fpsBoost)), b -> {
            c.fpsBoost = !c.fpsBoost; refresh();
        }).dimensions(right, rowY + step * 7, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Список модов (M)"), b -> {
            if (client != null) client.setScreen(new BuiltInModsScreen(this));
        }).dimensions(right, rowY + step * 8, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> close())
            .dimensions(this.width / 2 - 75, rowY + step * 9 + 3, 150, btnH).build());
    }

    private String onOff(boolean v) {
        return v ? "ВКЛ" : "ВЫКЛ";
    }

    private void refresh() {
        ModConfig.save();
        clearAndInit();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, 0xE609090B);
        ctx.drawCenteredTextWithShadow(textRenderer, this.title, this.width / 2, 6, 0xFFFFFFFF);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        ModConfig.save();
        if (client != null) client.setScreen(parent);
    }
}
