package com.myclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/**
 * Отдельный редактор прицела: слева вертикальная колонка кнопок, справа большой квадрат ПРЕДОСМОТР.
 */
public class CrosshairEditorScreen extends Screen {
    private final Screen parent;
    private boolean lightPreviewBg = false;
    private int previewZoom = 2;

    public CrosshairEditorScreen(Screen parent) {
        super(Text.literal("Редактор прицела"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        ModConfig c = ModConfig.INSTANCE;
        boolean compact = this.height < 260;
        int btnH = compact ? 18 : 20;
        int step = compact ? 20 : 23;

        int leftX = Math.max(16, this.width / 2 - 175);
        int leftW = 165;
        int y = compact ? 22 : 30;

        // Левая колонка — КНОПКИ настроек прицела
        addDrawableChild(ButtonWidget.builder(Text.literal("Свой прицел: " + onOff(c.customCrosshair)), b -> {
            c.customCrosshair = !c.customCrosshair; refresh();
        }).dimensions(leftX, y, leftW, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Прицел PNG: " + onOff(c.useImageCrosshair)), b -> {
            c.useImageCrosshair = !c.useImageCrosshair;
            CrosshairManager.loadImageCrosshair();
            refresh();
        }).dimensions(leftX, y + step, leftW, btnH).build());

        // Длина (- / +)
        addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> {
            c.crosshairSize = Math.max(0, c.crosshairSize - 1); refresh();
        }).dimensions(leftX, y + step * 2, 24, btnH).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Длина: " + c.crosshairSize), b -> {
            c.crosshairSize = (c.crosshairSize + 1) % 15; refresh();
        }).dimensions(leftX + 26, y + step * 2, leftW - 52, btnH).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
            c.crosshairSize = Math.min(14, c.crosshairSize + 1); refresh();
        }).dimensions(leftX + leftW - 24, y + step * 2, 24, btnH).build());

        // Толщина (- / +)
        addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> {
            c.crosshairThickness = Math.max(1, c.crosshairThickness - 1); refresh();
        }).dimensions(leftX, y + step * 3, 24, btnH).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Толщина: " + c.crosshairThickness), b -> {
            c.crosshairThickness = (c.crosshairThickness % 5) + 1; refresh();
        }).dimensions(leftX + 26, y + step * 3, leftW - 52, btnH).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
            c.crosshairThickness = Math.min(5, c.crosshairThickness + 1); refresh();
        }).dimensions(leftX + leftW - 24, y + step * 3, 24, btnH).build());

        // Зазор (- / +)
        addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> {
            c.crosshairGap = Math.max(0, c.crosshairGap - 1); refresh();
        }).dimensions(leftX, y + step * 4, 24, btnH).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Зазор: " + c.crosshairGap), b -> {
            c.crosshairGap = (c.crosshairGap + 1) % 10; refresh();
        }).dimensions(leftX + 26, y + step * 4, leftW - 52, btnH).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
            c.crosshairGap = Math.min(10, c.crosshairGap + 1); refresh();
        }).dimensions(leftX + leftW - 24, y + step * 4, 24, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Точка в центре: " + onOff(c.crosshairDot)), b -> {
            c.crosshairDot = !c.crosshairDot; refresh();
        }).dimensions(leftX, y + step * 5, leftW, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Обводка: " + onOff(c.crosshairOutline)), b -> {
            c.crosshairOutline = !c.crosshairOutline; refresh();
        }).dimensions(leftX, y + step * 6, leftW, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Цвет: " + c.getCrosshairColorName()), b -> {
            c.crosshairColorIndex++; refresh();
        }).dimensions(leftX, y + step * 7, leftW, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Обновить crosshair.png"), b -> {
            CrosshairManager.loadImageCrosshair();
        }).dimensions(leftX, y + step * 8, leftW, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("← Назад"), b -> close())
            .dimensions(leftX, y + step * 9, leftW, btnH).build());

        // Под квадратом ПРЕДОСМОТР справа — кнопки фона и масштаба превью
        int boxSize = getPreviewSize();
        int boxX = getPreviewX(boxSize);
        int boxY = getPreviewY(boxSize);

        addDrawableChild(ButtonWidget.builder(Text.literal("Фон: " + (lightPreviewBg ? "Светлый" : "Тёмный")), b -> {
            lightPreviewBg = !lightPreviewBg; clearAndInit();
        }).dimensions(boxX, boxY + boxSize + 6, boxSize / 2 - 2, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Зум: " + previewZoom + "x"), b -> {
            previewZoom = (previewZoom % 3) + 1; clearAndInit();
        }).dimensions(boxX + boxSize / 2 + 2, boxY + boxSize + 6, boxSize / 2 - 2, btnH).build());
    }

    private int getPreviewSize() {
        return Math.max(96, Math.min(156, this.height - 96));
    }

    private int getPreviewX(int boxSize) {
        return Math.min(this.width - boxSize - 16, this.width / 2 + 16);
    }

    private int getPreviewY(int boxSize) {
        return Math.max(32, (this.height - boxSize) / 2 - 8);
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
        ctx.fill(0, 0, this.width, this.height, 0xF009090B);
        ctx.drawCenteredTextWithShadow(textRenderer, this.title, this.width / 2, 8, 0xFFFFFFFF);

        // Правый блок — большой квадрат ПРЕДОСМОТР (как на макете)
        int boxSize = getPreviewSize();
        int boxX = getPreviewX(boxSize);
        int boxY = getPreviewY(boxSize);

        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("ПРЕДОСМОТР"), boxX + boxSize / 2, boxY - 12, 0xFFE4E4E7);

        int bg = lightPreviewBg ? 0xFFD4D4D8 : 0xFF18181B;
        int grid = lightPreviewBg ? 0xFFC4C4CA : 0xFF222228;
        ctx.fill(boxX, boxY, boxX + boxSize, boxY + boxSize, bg);

        // Тонкая сетка внутри квадрата предосмотра
        for (int gx = boxX + 16; gx < boxX + boxSize; gx += 16) {
            ctx.fill(gx, boxY + 1, gx + 1, boxY + boxSize - 1, grid);
        }
        for (int gy = boxY + 16; gy < boxY + boxSize; gy += 16) {
            ctx.fill(boxX + 1, gy, boxX + boxSize - 1, gy + 1, grid);
        }

        ctx.drawBorder(boxX, boxY, boxSize, boxSize, 0xFF52525B);

        // Рисуем прицел строго в центре квадрата ПРЕДОСМОТР с выбранным зумом
        float centerX = boxX + boxSize / 2.0f;
        float centerY = boxY + boxSize / 2.0f;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(centerX, centerY, 0);
        ctx.getMatrices().scale(previewZoom, previewZoom, 1.0f);
        CrosshairManager.drawCrosshair(ctx, 0, 0);
        ctx.getMatrices().pop();

        // Индикатор выбранного цвета рядом с кнопкой "Цвет"
        int color = ModConfig.INSTANCE.getCrosshairColor();
        ctx.fill(boxX + boxSize - 14, boxY + 4, boxX + boxSize - 4, boxY + 14, color);
        ctx.drawBorder(boxX + boxSize - 14, boxY + 4, 10, 10, 0xFF000000);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        ModConfig.save();
        if (client != null) client.setScreen(parent);
    }
}
