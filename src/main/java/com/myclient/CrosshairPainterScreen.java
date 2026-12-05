package com.myclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/**
 * Встроенная рисовалка прицела 16x16 по пикселям прямо в игре.
 * ЛКМ — рисовать, ПКМ — стирать, режим Симметрии рисует сразу все 4 стороны.
 */
public class CrosshairPainterScreen extends Screen {
    private static final int GRID = 16;
    private static final int[] PALETTE = {
        0xFFFFFFFF, // Белый
        0xFF000000, // Чёрный (обводка)
        0xFF00FF66, // Зелёный CS
        0xFF00E5FF, // Голубой
        0xFFFF3355, // Красный
        0xFFFFEA00, // Жёлтый
        0xFFFF77FF, // Розовый
        0xFFFF8800, // Оранжевый
        0xFF8B5CF6, // Фиолетовый
        0xFF3B82F6, // Синий
        0xFF84CC16, // Лаймовый
        0xFFA1A1AA  // Серый
    };

    private final Screen parent;
    private int[][] pixels;
    private int selectedColor = 0xFF00FF66;
    private boolean eraserMode = false;
    private boolean mirrorMode = true;
    private int draggingButton = -1;
    private String statusMsg = "ЛКМ — рисовать | ПКМ — стереть";

    public CrosshairPainterScreen(Screen parent) {
        super(Text.literal("Рисовалка прицела 16×16"));
        this.parent = parent;
        this.pixels = CrosshairManager.loadDrawnGrid(GRID);
    }

    private int getCellSize() {
        return Math.max(8, Math.min(13, (this.height - 62) / GRID));
    }

    private int getGridX() {
        int gridPx = getCellSize() * GRID;
        return Math.max(14, this.width / 2 - gridPx - 8);
    }

    private int getGridY() {
        int gridPx = getCellSize() * GRID;
        return Math.max(24, (this.height - gridPx) / 2);
    }

    private int getPanelX() {
        return getGridX() + getCellSize() * GRID + 16;
    }

    @Override
    protected void init() {
        int px = getPanelX();
        int py = getGridY();
        int btnW = Math.min(148, Math.max(118, this.width - px - 12));
        int ctrlY = py + 58;

        addDrawableChild(ButtonWidget.builder(Text.literal("Симметрия: " + (mirrorMode ? "ВКЛ" : "ВЫКЛ")), b -> {
            mirrorMode = !mirrorMode; clearAndInit();
        }).dimensions(px, ctrlY, btnW, 18).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Ластик: " + (eraserMode ? "ВКЛ" : "ВЫКЛ")), b -> {
            eraserMode = !eraserMode; clearAndInit();
        }).dimensions(px, ctrlY + 21, btnW, 18).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Очистить холст"), b -> {
            pixels = new int[GRID][GRID];
            statusMsg = "Холст очищен";
        }).dimensions(px, ctrlY + 42, btnW, 18).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("💾 Сохранить и применить"), b -> {
            if (CrosshairManager.saveDrawnGrid(pixels)) {
                statusMsg = "Сохранено как custom_drawn.png!";
                close();
            } else {
                statusMsg = "Ошибка сохранения PNG";
            }
        }).dimensions(px, ctrlY + 66, btnW, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("← Назад"), b -> close())
            .dimensions(px, ctrlY + 90, btnW, 18).build());
    }

    private void paintAt(double mouseX, double mouseY, int button) {
        int cell = getCellSize();
        int gx = (int) Math.floor((mouseX - getGridX()) / cell);
        int gy = (int) Math.floor((mouseY - getGridY()) / cell);
        if (gx < 0 || gx >= GRID || gy < 0 || gy >= GRID) return;

        int color = (button == 1 || eraserMode) ? 0x00000000 : selectedColor;
        pixels[gy][gx] = color;

        if (mirrorMode) {
            int mx = GRID - 1 - gx;
            int my = GRID - 1 - gy;
            pixels[gy][mx] = color;
            pixels[my][gx] = color;
            pixels[my][mx] = color;
        }
    }

    private boolean tryPickPalette(double mouseX, double mouseY) {
        int px = getPanelX();
        int py = getGridY() + 14;
        for (int i = 0; i < PALETTE.length; i++) {
            int col = i % 6;
            int row = i / 6;
            int sx = px + col * 20;
            int sy = py + row * 20;
            if (mouseX >= sx && mouseX < sx + 17 && mouseY >= sy && mouseY < sy + 17) {
                selectedColor = PALETTE[i];
                eraserMode = false;
                clearAndInit();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && tryPickPalette(mouseX, mouseY)) {
            return true;
        }
        if (button == 0 || button == 1) {
            int cell = getCellSize();
            int gx = getGridX();
            int gy = getGridY();
            int gridPx = cell * GRID;
            if (mouseX >= gx && mouseX < gx + gridPx && mouseY >= gy && mouseY < gy + gridPx) {
                draggingButton = button;
                paintAt(mouseX, mouseY, button);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (draggingButton == 0 || draggingButton == 1) {
            paintAt(mouseX, mouseY, draggingButton);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingButton = -1;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, 0xF009090B);
        ctx.drawCenteredTextWithShadow(textRenderer, this.title, this.width / 2, 7, 0xFFFFFFFF);

        int cell = getCellSize();
        int gx = getGridX();
        int gy = getGridY();
        int gridPx = cell * GRID;

        // Шахматный фон прозрачности + нарисованные пиксели
        for (int y = 0; y < GRID; y++) {
            for (int x = 0; x < GRID; x++) {
                int cx = gx + x * cell;
                int cy = gy + y * cell;
                int checker = ((x + y) & 1) == 0 ? 0xFF18181D : 0xFF22222A;
                ctx.fill(cx, cy, cx + cell, cy + cell, checker);

                int argb = pixels[y][x];
                if ((argb >>> 24) != 0) {
                    ctx.fill(cx, cy, cx + cell, cy + cell, argb);
                }
            }
        }

        // Тонкие линии сетки + подсветка центра
        for (int i = 0; i <= GRID; i++) {
            int lineColor = (i == GRID / 2) ? 0x66FFFFFF : 0x33FFFFFF;
            ctx.fill(gx + i * cell, gy, gx + i * cell + 1, gy + gridPx, lineColor);
            ctx.fill(gx, gy + i * cell, gx + gridPx, gy + i * cell + 1, lineColor);
        }
        ctx.drawBorder(gx - 1, gy - 1, gridPx + 2, gridPx + 2, 0xFF71717A);

        // Правая панель: Палитра цветов
        int px = getPanelX();
        int py = getGridY();
        ctx.drawText(textRenderer, "Палитра цветов:", px, py + 2, 0xFFE4E4E7, true);
        for (int i = 0; i < PALETTE.length; i++) {
            int col = i % 6;
            int row = i / 6;
            int sx = px + col * 20;
            int sy = py + 14 + row * 20;
            ctx.fill(sx, sy, sx + 17, sy + 17, PALETTE[i]);
            boolean selected = !eraserMode && selectedColor == PALETTE[i];
            ctx.drawBorder(sx, sy, 17, 17, selected ? 0xFFFFFFFF : 0xFF3F3F46);
        }

        // Мини-превью 1:1 внизу слева под сеткой
        int prevX = gx;
        int prevY = gy + gridPx + 6;
        ctx.fill(prevX, prevY, prevX + 24, prevY + 24, 0xFF18181B);
        ctx.drawBorder(prevX, prevY, 24, 24, 0xFF52525B);
        for (int y = 0; y < GRID; y++) {
            for (int x = 0; x < GRID; x++) {
                int argb = pixels[y][x];
                if ((argb >>> 24) != 0) {
                    ctx.fill(prevX + 4 + x, prevY + 4 + y, prevX + 5 + x, prevY + 5 + y, argb);
                }
            }
        }
        ctx.drawText(textRenderer, statusMsg, prevX + 30, prevY + 8, 0xFFA1A1AA, true);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }
}
