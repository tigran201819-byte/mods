package com.myclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class CrosshairEditorScreen extends Screen {
    private final Screen parent;

    public CrosshairEditorScreen(Screen parent) {
        super(Text.literal("MyClient — Функции, Прицел и Моды"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        ModConfig c = ModConfig.INSTANCE;
        int left = this.width / 2 - 160;
        int right = this.width / 2 + 10;

        boolean compact = this.height < 260;
        int y = compact ? 20 : 26;
        int btnH = compact ? 17 : 19;
        int step = compact ? 19 : 21;

        // Левая колонка — прицел + зум + список модов
        addDrawableChild(ButtonWidget.builder(Text.literal("Свой прицел: " + onOff(c.customCrosshair)), b -> {
            c.customCrosshair = !c.customCrosshair; refresh();
        }).dimensions(left, y, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Прицел PNG: " + onOff(c.useImageCrosshair)), b -> {
            c.useImageCrosshair = !c.useImageCrosshair;
            CrosshairManager.loadImageCrosshair();
            refresh();
        }).dimensions(left, y + step, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Размер: " + c.crosshairSize + " (+)"), b -> {
            c.crosshairSize = (c.crosshairSize % 12) + 2; refresh();
        }).dimensions(left, y + step * 2, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Толщина: " + c.crosshairThickness + " (+)"), b -> {
            c.crosshairThickness = (c.crosshairThickness % 4) + 1; refresh();
        }).dimensions(left, y + step * 3, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Зазор: " + c.crosshairGap + " (+)"), b -> {
            c.crosshairGap = (c.crosshairGap + 1) % 8; refresh();
        }).dimensions(left, y + step * 4, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Точка в центре: " + onOff(c.crosshairDot)), b -> {
            c.crosshairDot = !c.crosshairDot; refresh();
        }).dimensions(left, y + step * 5, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Сменить цвет прицела"), b -> {
            c.crosshairColorIndex++; refresh();
        }).dimensions(left, y + step * 6, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Обновить crosshair.png"), b -> {
            CrosshairManager.loadImageCrosshair();
        }).dimensions(left, y + step * 7, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Зум (C): " + onOff(c.zoomEnabled)), b -> {
            c.zoomEnabled = !c.zoomEnabled; refresh();
        }).dimensions(left, y + step * 8, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Список модов (Mod Menu)"), b -> {
            if (client != null) client.setScreen(new BuiltInModsScreen(this));
        }).dimensions(left, y + step * 9, 150, btnH).build());

        // Правая колонка — модули
        addDrawableChild(ButtonWidget.builder(Text.literal("FPS как в CS: " + onOff(c.fpsCounter)), b -> {
            c.fpsCounter = !c.fpsCounter; refresh();
        }).dimensions(right, y, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Jade (блоки/HP): " + onOff(c.jadeHud)), b -> {
            c.jadeHud = !c.jadeHud; refresh();
        }).dimensions(right, y + step, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("AppleSkin (еда): " + onOff(c.appleSkinHud)), b -> {
            c.appleSkinHud = !c.appleSkinHud; refresh();
        }).dimensions(right, y + step * 2, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Свет факела: " + onOff(c.dynamicLights)), b -> {
            c.dynamicLights = !c.dynamicLights; refresh();
        }).dimensions(right, y + step * 3, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Чёрная тема: " + onOff(c.darkTheme)), b -> {
            c.darkTheme = !c.darkTheme; refresh();
        }).dimensions(right, y + step * 4, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Авто-спринт: " + onOff(c.autoSprint)), b -> {
            c.autoSprint = !c.autoSprint; refresh();
        }).dimensions(right, y + step * 5, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("HUD брони: " + onOff(c.armorHud)), b -> {
            c.armorHud = !c.armorHud; refresh();
        }).dimensions(right, y + step * 6, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Fullbright (G): " + onOff(c.fullbright)), b -> {
            c.fullbright = !c.fullbright;
            if (client != null && client.world != null && client.worldRenderer != null) {
                client.worldRenderer.reload();
            }
            refresh();
        }).dimensions(right, y + step * 7, 150, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Назад / Готово"), b -> close())
            .dimensions(right, y + step * 9, 150, btnH).build());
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
        ctx.fill(0, 0, this.width, this.height, 0xEB09090B);
        ctx.drawCenteredTextWithShadow(textRenderer, this.title, this.width / 2, 7, 0xFFFFFFFF);

        int px = this.width - 28;
        int py = 28;
        ctx.fill(px - 20, py - 20, px + 20, py + 20, 0xFF18181B);
        ctx.drawBorder(px - 20, py - 20, 40, 40, 0xFF3F3F46);
        CrosshairManager.drawCrosshair(ctx, px, py);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        ModConfig.save();
        if (client != null) client.setScreen(parent);
    }
}
