package com.myclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.nio.file.Path;
import java.util.List;

/**
 * Отдельный редактор прицела:
 * - слева колонка кнопок (включая выбор фото с ПК прямо в игре + переключение галереи);
 * - справа большой квадрат ПРЕДОСМОТР;
 * - поддерживает Drag & Drop (просто перетащи PNG/JPG картинку на окно игры!).
 */
public class CrosshairEditorScreen extends Screen {
    private final Screen parent;
    private boolean lightPreviewBg = false;
    private int previewZoom = 2;
    private String statusText = "";

    public CrosshairEditorScreen(Screen parent) {
        super(Text.literal("Редактор прицела"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        ModConfig c = ModConfig.INSTANCE;
        CrosshairManager.refreshGallery();

        boolean compact = this.height < 270;
        int btnH = compact ? 17 : 19;
        int step = compact ? 19 : 21;

        int leftX = Math.max(14, this.width / 2 - 178);
        int leftW = 168;
        int y = compact ? 20 : 26;

        // Левая колонка — КНОПКИ
        addDrawableChild(ButtonWidget.builder(Text.literal("Свой прицел: " + onOff(c.customCrosshair)), b -> {
            c.customCrosshair = !c.customCrosshair; refresh();
        }).dimensions(leftX, y, leftW, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Режим фото: " + onOff(c.useImageCrosshair)), b -> {
            c.useImageCrosshair = !c.useImageCrosshair;
            CrosshairManager.loadImageCrosshair();
            refresh();
        }).dimensions(leftX, y + step, leftW, btnH).build());

        // Выбор фото прямо в игре (открывает окно проводника)
        addDrawableChild(ButtonWidget.builder(Text.literal("📁 Выбрать фото с ПК"), b -> {
            statusText = "Выбери картинку в открывшемся окне...";
            CrosshairManager.openFilePickerAsync(
                () -> {
                    statusText = "Фото загружено: " + CrosshairManager.getActivePhotoLabel();
                    clearAndInit();
                },
                () -> {
                    statusText = "";
                    clearAndInit();
                }
            );
        }).dimensions(leftX, y + step * 2, leftW, btnH).build());

        // Переключатель сохранённых фото в игре (< Фото >)
        addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> {
            CrosshairManager.cycleGalleryPhoto(-1);
            statusText = "Фото: " + CrosshairManager.getActivePhotoLabel();
            clearAndInit();
        }).dimensions(leftX, y + step * 3, 22, btnH).build());

        String photoBtnLabel = CrosshairManager.getGalleryCount() > 0
            ? shorten(CrosshairManager.getActivePhotoLabel(), 15)
            : "Папка фото";
        addDrawableChild(ButtonWidget.builder(Text.literal(photoBtnLabel), b -> {
            CrosshairManager.ensureDirs();
            Util.getOperatingSystem().open(CrosshairManager.GALLERY_DIR.toFile());
            statusText = "Папка открыта (или кинь фото сюда)";
        }).dimensions(leftX + 24, y + step * 3, leftW - 48, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> {
            CrosshairManager.cycleGalleryPhoto(1);
            statusText = "Фото: " + CrosshairManager.getActivePhotoLabel();
            clearAndInit();
        }).dimensions(leftX + leftW - 22, y + step * 3, 22, btnH).build());

        // Длина (- / +)
        addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> {
            c.crosshairSize = Math.max(0, c.crosshairSize - 1); refresh();
        }).dimensions(leftX, y + step * 4, 22, btnH).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Размер: " + c.crosshairSize), b -> {
            c.crosshairSize = (c.crosshairSize + 1) % 15; refresh();
        }).dimensions(leftX + 24, y + step * 4, leftW - 48, btnH).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
            c.crosshairSize = Math.min(14, c.crosshairSize + 1); refresh();
        }).dimensions(leftX + leftW - 22, y + step * 4, 22, btnH).build());

        // Толщина (- / +)
        addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> {
            c.crosshairThickness = Math.max(1, c.crosshairThickness - 1); refresh();
        }).dimensions(leftX, y + step * 5, 22, btnH).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Толщина: " + c.crosshairThickness), b -> {
            c.crosshairThickness = (c.crosshairThickness % 5) + 1; refresh();
        }).dimensions(leftX + 24, y + step * 5, leftW - 48, btnH).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
            c.crosshairThickness = Math.min(5, c.crosshairThickness + 1); refresh();
        }).dimensions(leftX + leftW - 22, y + step * 5, 22, btnH).build());

        // Зазор (- / +)
        addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> {
            c.crosshairGap = Math.max(0, c.crosshairGap - 1); refresh();
        }).dimensions(leftX, y + step * 6, 22, btnH).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Зазор: " + c.crosshairGap), b -> {
            c.crosshairGap = (c.crosshairGap + 1) % 10; refresh();
        }).dimensions(leftX + 24, y + step * 6, leftW - 48, btnH).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
            c.crosshairGap = Math.min(10, c.crosshairGap + 1); refresh();
        }).dimensions(leftX + leftW - 22, y + step * 6, 22, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Точка: " + onOff(c.crosshairDot)), b -> {
            // Клик переключает точку, Shift+клик — обводку (или отдельная кнопка ниже)
            c.crosshairDot = !c.crosshairDot; refresh();
        }).dimensions(leftX, y + step * 7, leftW / 2 - 2, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Обводка: " + onOff(c.crosshairOutline)), b -> {
            c.crosshairOutline = !c.crosshairOutline; refresh();
        }).dimensions(leftX + leftW / 2 + 2, y + step * 7, leftW / 2 - 2, btnH).build());

        // Fix label on left half of row 7
        // (пересоздаём чисто ниже: let's keep it clean!)
        addDrawableChild(ButtonWidget.builder(Text.literal("Цвет: " + c.getCrosshairColorName()), b -> {
            c.crosshairColorIndex++; refresh();
        }).dimensions(leftX, y + step * 8, leftW, btnH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("← Назад"), b -> close())
            .dimensions(leftX, y + step * 9, leftW, btnH).build());

        // Правая часть — управление под квадратом ПРЕДОСМОТР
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

    @Override
    public void filesDragged(List<Path> paths) {
        if (paths == null || paths.isEmpty()) return;
        for (Path p : paths) {
            if (CrosshairManager.importPhotoFromExternalFile(p)) {
                statusText = "Добавлено фото: " + CrosshairManager.getActivePhotoLabel();
                clearAndInit();
                return;
            }
        }
        statusText = "Нужен файл PNG, JPG или BMP";
    }

    private static String shorten(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 2) + "..";
    }

    private int getPreviewSize() {
        return Math.max(96, Math.min(156, this.height - 96));
    }

    private int getPreviewX(int boxSize) {
        return Math.min(this.width - boxSize - 14, this.width / 2 + 14);
    }

    private int getPreviewY(int boxSize) {
        return Math.max(30, (this.height - boxSize) / 2 - 10);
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
        ctx.drawCenteredTextWithShadow(textRenderer, this.title, this.width / 2, 7, 0xFFFFFFFF);

        int boxSize = getPreviewSize();
        int boxX = getPreviewX(boxSize);
        int boxY = getPreviewY(boxSize);

        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("ПРЕДОСМОТР"), boxX + boxSize / 2, boxY - 12, 0xFFE4E4E7);

        int bg = lightPreviewBg ? 0xFFD4D4D8 : 0xFF18181B;
        int grid = lightPreviewBg ? 0xFFC4C4CA : 0xFF222228;
        ctx.fill(boxX, boxY, boxX + boxSize, boxY + boxSize, bg);

        for (int gx = boxX + 16; gx < boxX + boxSize; gx += 16) {
            ctx.fill(gx, boxY + 1, gx + 1, boxY + boxSize - 1, grid);
        }
        for (int gy = boxY + 16; gy < boxY + boxSize; gy += 16) {
            ctx.fill(boxX + 1, gy, boxX + boxSize - 1, gy + 1, grid);
        }

        ctx.drawBorder(boxX, boxY, boxSize, boxSize, 0xFF52525B);

        float centerX = boxX + boxSize / 2.0f;
        float centerY = boxY + boxSize / 2.0f;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(centerX, centerY, 0);
        ctx.getMatrices().scale(previewZoom, previewZoom, 1.0f);
        CrosshairManager.drawCrosshair(ctx, 0, 0);
        ctx.getMatrices().pop();

        // Индикатор цвета
        int color = ModConfig.INSTANCE.getCrosshairColor();
        ctx.fill(boxX + boxSize - 14, boxY + 4, boxX + boxSize - 4, boxY + 14, color);
        ctx.drawBorder(boxX + boxSize - 14, boxY + 4, 10, 10, 0xFF000000);

        // Подсказка Drag & Drop / статус под кнопками справа
        String hint = statusText.isEmpty() ? "Или перетащи PNG/JPG прямо сюда" : statusText;
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(hint), boxX + boxSize / 2, boxY + boxSize + 30, 0xFFA1A1AA);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        ModConfig.save();
        if (client != null) client.setScreen(parent);
    }
}
