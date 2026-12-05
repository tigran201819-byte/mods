package com.myclient;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.Comparator;
import java.util.List;

public class BuiltInModsScreen extends Screen {
    private final Screen parent;
    private List<ModContainer> mods;
    private boolean showLibraries = false;
    private int page = 0;
    private static final int PER_PAGE = 6;

    public BuiltInModsScreen(Screen parent) {
        super(Text.literal("MyClient — Список модов (Mod Menu)"));
        this.parent = parent;
    }

    private void reloadMods() {
        this.mods = FabricLoader.getInstance().getAllMods().stream()
            .filter(m -> {
                String id = m.getMetadata().getId();
                if (showLibraries) return true;
                return !id.startsWith("fabric-") && !id.equals("java") && !id.equals("mixinextras");
            })
            .sorted(Comparator.comparing(m -> m.getMetadata().getName().toLowerCase()))
            .toList();
        int maxPage = Math.max(0, (mods.size() - 1) / PER_PAGE);
        if (page > maxPage) page = maxPage;
    }

    @Override
    protected void init() {
        reloadMods();
        int maxPage = Math.max(0, (mods.size() - 1) / PER_PAGE);
        int bottomY = this.height - 28;

        addDrawableChild(ButtonWidget.builder(Text.literal("< Назад"), b -> {
            if (page > 0) { page--; clearAndInit(); }
        }).dimensions(this.width / 2 - 160, bottomY, 65, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Вперёд >"), b -> {
            if (page < maxPage) { page++; clearAndInit(); }
        }).dimensions(this.width / 2 - 90, bottomY, 65, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Библиотеки: " + (showLibraries ? "ВКЛ" : "ВЫКЛ")), b -> {
            showLibraries = !showLibraries;
            page = 0;
            clearAndInit();
        }).dimensions(this.width / 2 - 20, bottomY, 105, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Закрыть"), b -> close())
            .dimensions(this.width / 2 + 90, bottomY, 70, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, 0xEB09090B);
        int maxPage = Math.max(0, (mods.size() - 1) / PER_PAGE);
        String header = "Установленные моды (" + mods.size() + ") — стр. " + (page + 1) + "/" + (maxPage + 1);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(header), this.width / 2, 10, 0xFFFFFFFF);

        int start = page * PER_PAGE;
        int end = Math.min(mods.size(), start + PER_PAGE);
        int boxW = Math.min(340, this.width - 24);
        int x = (this.width - boxW) / 2;
        int y = 28;

        for (int i = start; i < end; i++) {
            ModMetadata meta = mods.get(i).getMetadata();
            ctx.fill(x, y, x + boxW, y + 28, 0xCC18181B);
            ctx.drawBorder(x, y, boxW, 28, 0xFF27272A);

            String title = meta.getName() + "  v" + meta.getVersion().getFriendlyString();
            ctx.drawText(textRenderer, title, x + 8, y + 5, 0xFFFFFFFF, true);

            String desc = meta.getDescription();
            if (desc == null || desc.isBlank()) desc = "ID: " + meta.getId();
            desc = desc.replace('\n', ' ').replace('\r', ' ');
            if (textRenderer.getWidth(desc) > boxW - 16) {
                while (desc.length() > 3 && textRenderer.getWidth(desc + "...") > boxW - 16) {
                    desc = desc.substring(0, desc.length() - 1);
                }
                desc += "...";
            }
            ctx.drawText(textRenderer, desc, x + 8, y + 16, 0xFFA1A1AA, true);
            y += 32;
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }
}
