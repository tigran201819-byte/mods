package com.myclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class KeybindsScreen extends Screen {
    private final Screen parent;
    private KeyBinding editingBind = null;

    private record BindEntry(String label, KeyBinding binding) {}

    public KeybindsScreen(Screen parent) {
        super(Text.literal("MyClient — Бинды и клавиши"));
        this.parent = parent;
    }

    private BindEntry[] getEntries() {
        return new BindEntry[] {
            new BindEntry("Главное меню MyClient", MyClientMod.openMenuKey),
            new BindEntry("Редактор прицела", MyClientMod.openCrosshairKey),
            new BindEntry("Создать метку (Waypoint)", MyClientMod.waypointKey),
            new BindEntry("Зум (колёсико +/-)", MyClientMod.zoomKey),
            new BindEntry("Fullbright (светло везде)", MyClientMod.fullbrightKey),
            new BindEntry("Свет факела в руке", MyClientMod.dynLightKey),
            new BindEntry("Список модов (Mod Menu)", MyClientMod.modsListKey)
        };
    }

    @Override
    protected void init() {
        BindEntry[] entries = getEntries();
        int totalW = 320;
        int startX = (this.width - totalW) / 2;
        int step = this.height < 260 ? 20 : 23;
        int btnH = this.height < 260 ? 18 : 20;
        int y = Math.max(28, this.height / 2 - (entries.length * step) / 2 - 10);

        for (int i = 0; i < entries.length; i++) {
            BindEntry entry = entries[i];
            int rowY = y + i * step;
            boolean isEditing = (editingBind == entry.binding);

            String keyName = isEditing
                ? "> Нажми клавишу... <"
                : entry.binding.getBoundKeyLocalizedText().getString();

            addDrawableChild(ButtonWidget.builder(Text.literal(keyName), b -> {
                editingBind = (editingBind == entry.binding) ? null : entry.binding;
                clearAndInit();
            }).dimensions(startX + 165, rowY, 100, btnH).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("Сброс"), b -> {
                entry.binding.setBoundKey(entry.binding.getDefaultKey());
                KeyBinding.updateKeysByCode();
                if (client != null) client.options.write();
                editingBind = null;
                clearAndInit();
            }).dimensions(startX + 270, rowY, 50, btnH).build());
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("← Назад"), b -> close())
            .dimensions(this.width / 2 - 75, y + entries.length * step + 10, 150, btnH).build());
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (editingBind != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                editingBind = null;
            } else {
                editingBind.setBoundKey(InputUtil.fromKeyCode(keyCode, scanCode));
                KeyBinding.updateKeysByCode();
                if (client != null) client.options.write();
                editingBind = null;
            }
            clearAndInit();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (editingBind != null && button >= 2) {
            editingBind.setBoundKey(InputUtil.Type.MOUSE.createFromCode(button));
            KeyBinding.updateKeysByCode();
            if (client != null) client.options.write();
            editingBind = null;
            clearAndInit();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, 0xEB09090B);
        ctx.drawCenteredTextWithShadow(textRenderer, this.title, this.width / 2, 10, 0xFFFFFFFF);

        BindEntry[] entries = getEntries();
        int totalW = 320;
        int startX = (this.width - totalW) / 2;
        int step = this.height < 260 ? 20 : 23;
        int btnH = this.height < 260 ? 18 : 20;
        int y = Math.max(28, this.height / 2 - (entries.length * step) / 2 - 10);

        for (int i = 0; i < entries.length; i++) {
            int rowY = y + i * step;
            ctx.fill(startX, rowY, startX + 160, rowY + btnH, 0xAA141418);
            ctx.drawBorder(startX, rowY, 160, btnH, 0xFF27272A);
            ctx.drawText(textRenderer, entries[i].label, startX + 6, rowY + (btnH - 8) / 2, 0xFFE4E4E7, true);
        }

        if (editingBind != null) {
            ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Нажми любую клавишу или боковую кнопку мыши (ESC — отмена)"),
                this.width / 2, this.height - 16, 0xFFFDE047);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        editingBind = null;
        if (client != null) client.setScreen(parent);
    }
}
