package com.myclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class WaypointAddScreen extends Screen {
    private static final int[] PALETTE = {
        0xFFF97316, // Оранжевый (Ивент)
        0xFFEF4444, // Красный
        0xFF22C55E, // Зелёный
        0xFF38BDF8, // Голубой
        0xFFEAB308, // Жёлтый
        0xFFA855F7, // Фиолетовый
        0xFFEC4899, // Розовый
        0xFFFFFFFF  // Белый
    };

    private final Screen parent;
    private TextFieldWidget nameField;
    private TextFieldWidget xField;
    private TextFieldWidget yField;
    private TextFieldWidget zField;
    private int selectedColor = PALETTE[0];

    public WaypointAddScreen(Screen parent) {
        super(Text.literal("Новая метка (Waypoint)"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int top = Math.max(28, this.height / 2 - 86);

        this.nameField = new TextFieldWidget(this.textRenderer, cx - 100, top + 12, 200, 18, Text.literal("Название"));
        this.nameField.setMaxLength(28);
        this.nameField.setText("Ивент");
        addDrawableChild(this.nameField);

        this.xField = new TextFieldWidget(this.textRenderer, cx - 100, top + 46, 62, 18, Text.literal("X"));
        this.yField = new TextFieldWidget(this.textRenderer, cx - 31, top + 46, 62, 18, Text.literal("Y"));
        this.zField = new TextFieldWidget(this.textRenderer, cx + 38, top + 46, 62, 18, Text.literal("Z"));
        addDrawableChild(this.xField);
        addDrawableChild(this.yField);
        addDrawableChild(this.zField);

        addDrawableChild(ButtonWidget.builder(Text.literal("Создать метку"), b -> createAndClose())
            .dimensions(cx - 100, top + 106, 98, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Отмена"), b -> close())
            .dimensions(cx + 2, top + 106, 98, 20).build());

        if (this.client != null) {
            List<WaypointManager.Waypoint> dimList = WaypointManager.getForCurrentDimension(this.client);
            if (!dimList.isEmpty()) {
                WaypointManager.Waypoint last = dimList.get(dimList.size() - 1);
                addDrawableChild(ButtonWidget.builder(Text.literal("Удалить: " + last.name + " (" + last.x + ", " + last.z + ")"), b -> {
                    WaypointManager.removeWaypoint(last);
                    clearAndInit();
                }).dimensions(cx - 100, top + 132, 200, 18).build());
            }
        }

        setInitialFocus(this.nameField);
    }

    private void createAndClose() {
        if (this.client == null || this.client.player == null || this.client.world == null) {
            close();
            return;
        }

        String name = this.nameField.getText().trim();
        if (name.isEmpty()) name = "Метка";

        int x = parseOrDefault(this.xField.getText(), this.client.player.getBlockX());
        int y = parseOrDefault(this.yField.getText(), this.client.player.getBlockY());
        int z = parseOrDefault(this.zField.getText(), this.client.player.getBlockZ());
        String dim = this.client.world.getRegistryKey().getValue().toString();

        WaypointManager.addWaypoint(name, x, y, z, this.selectedColor, dim, false);
        close();
    }

    private static int parseOrDefault(String text, int fallback) {
        if (text == null || text.isBlank()) return fallback;
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            createAndClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int cx = this.width / 2;
            int top = Math.max(28, this.height / 2 - 86);
            int palY = top + 78;
            int startX = cx - (PALETTE.length * 22) / 2;

            for (int i = 0; i < PALETTE.length; i++) {
                int sx = startX + i * 22;
                if (mouseX >= sx && mouseX <= sx + 18 && mouseY >= palY && mouseY <= palY + 18) {
                    this.selectedColor = PALETTE[i];
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, 0xCC09090B);
        int cx = this.width / 2;
        int top = Math.max(28, this.height / 2 - 86);

        ctx.fill(cx - 114, top - 16, cx + 114, top + 160, 0xEE111116);
        ctx.drawBorder(cx - 114, top - 16, 228, 176, 0xFF2B2B34);

        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, cx, top - 9, 0xFFFFFFFF);
        ctx.drawText(this.textRenderer, "Название:", cx - 100, top + 2, 0xFFA1A1AA, true);
        ctx.drawText(this.textRenderer, "X / Y / Z (пусто = твои координаты):", cx - 100, top + 35, 0xFFA1A1AA, true);
        ctx.drawText(this.textRenderer, "Цвет:", cx - 100, top + 67, 0xFFA1A1AA, true);

        int palY = top + 78;
        int startX = cx - (PALETTE.length * 22) / 2;
        for (int i = 0; i < PALETTE.length; i++) {
            int sx = startX + i * 22;
            ctx.fill(sx, palY, sx + 18, palY + 18, PALETTE[i]);
            int border = (this.selectedColor == PALETTE[i]) ? 0xFFFFFFFF : 0xFF27272A;
            ctx.drawBorder(sx, palY, 18, 18, border);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }
}
