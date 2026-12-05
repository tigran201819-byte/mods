package com.myclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class MyClientMenuScreen extends Screen {
    private final Screen parent;

    public MyClientMenuScreen(Screen parent) {
        super(Text.literal("MyClient — Управление функциями"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        ModConfig c = ModConfig.INSTANCE;
        int left = this.width / 2 - 160;
        int right = this.width / 2 + 10;
        int y = Math.max(28, this.height / 2 - 84);
        int step = 24;

        // Верхняя выделенная кнопка — отдельный редактор прицела
        addDrawableChild(ButtonWidget.builder(Text.literal("✦ Открыть редактор прицела →"), b -> {
            if (client != null) client.setScreen(new CrosshairEditorScreen(this));
        }).dimensions(left, y, 320, 20).build());

        int rowY = y + 28;

        // Левая колонка модулей
        addDrawableChild(ButtonWidget.builder(Text.literal("FPS + XYZ (CS): " + onOff(c.fpsCounter)), b -> {
            c.fpsCounter = !c.fpsCounter; refresh();
        }).dimensions(left, rowY, 150, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Jade (блоки/HP): " + onOff(c.jadeHud)), b -> {
            c.jadeHud = !c.jadeHud; refresh();
        }).dimensions(left, rowY + step, 150, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("AppleSkin: " + onOff(c.appleSkinHud)), b -> {
            c.appleSkinHud = !c.appleSkinHud; refresh();
        }).dimensions(left, rowY + step * 2, 150, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Свет факела: " + onOff(c.dynamicLights)), b -> {
            c.dynamicLights = !c.dynamicLights; refresh();
        }).dimensions(left, rowY + step * 3, 150, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Fullbright (G): " + onOff(c.fullbright)), b -> {
            c.fullbright = !c.fullbright; refresh();
        }).dimensions(left, rowY + step * 4, 150, 20).build());

        // Правая колонка модулей
        addDrawableChild(ButtonWidget.builder(Text.literal("Чёрная тема: " + onOff(c.darkTheme)), b -> {
            c.darkTheme = !c.darkTheme; refresh();
        }).dimensions(right, rowY, 150, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Зум (C): " + onOff(c.zoomEnabled)), b -> {
            c.zoomEnabled = !c.zoomEnabled; refresh();
        }).dimensions(right, rowY + step, 150, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Авто-спринт: " + onOff(c.autoSprint)), b -> {
            c.autoSprint = !c.autoSprint; refresh();
        }).dimensions(right, rowY + step * 2, 150, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("HUD брони: " + onOff(c.armorHud)), b -> {
            c.armorHud = !c.armorHud; refresh();
        }).dimensions(right, rowY + step * 3, 150, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Список модов (M)"), b -> {
            if (client != null) client.setScreen(new BuiltInModsScreen(this));
        }).dimensions(right, rowY + step * 4, 150, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> close())
            .dimensions(this.width / 2 - 75, rowY + step * 5 + 4, 150, 20).build());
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
        ctx.drawCenteredTextWithShadow(textRenderer, this.title, this.width / 2, 12, 0xFFFFFFFF);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        ModConfig.save();
        if (client != null) client.setScreen(parent);
    }
}
