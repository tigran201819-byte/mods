package com.myclient;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class BetterNearHud {
    private static final double MAX_RANGE = 100.0;
    private static final double MAX_RANGE_SQ = MAX_RANGE * MAX_RANGE;
    private static final int MAX_VISIBLE_PLAYERS = 8;

    private record NearPlayer(AbstractClientPlayerEntity player, double dist, float relAngle) {}

    private BetterNearHud() {
    }

    public static void render(DrawContext ctx, float tickDelta) {
        if (!ModConfig.INSTANCE.betterNearHud) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.options.debugEnabled || mc.options.hudHidden) {
            return;
        }

        List<NearPlayer> nearby = new ArrayList<>();
        double px = mc.player.getX();
        double pz = mc.player.getZ();
        float playerYaw = mc.player.getYaw(tickDelta);

        for (AbstractClientPlayerEntity target : mc.world.getPlayers()) {
            if (target == mc.player || target.isSpectator()) continue;

            double distSq = mc.player.squaredDistanceTo(target);
            if (distSq > MAX_RANGE_SQ) continue;

            double dx = target.getX() - px;
            double dz = target.getZ() - pz;
            double angleToTarget = Math.toDegrees(Math.atan2(-dx, dz));
            float relAngle = (float) MathHelper.wrapDegrees(angleToTarget - playerYaw);

            nearby.add(new NearPlayer(target, Math.sqrt(distSq), relAngle));
        }

        if (nearby.isEmpty()) return;

        nearby.sort(Comparator.comparingDouble(NearPlayer::dist));
        int count = Math.min(MAX_VISIBLE_PLAYERS, nearby.size());

        int screenW = mc.getWindow().getScaledWidth();
        int rowH = 16;
        int headerH = 14;
        int padding = 6;

        String headerText = "Рядом (" + nearby.size() + ")";
        int maxLineW = mc.textRenderer.getWidth(headerText);
        for (int i = 0; i < count; i++) {
            NearPlayer np = nearby.get(i);
            String distStr = (int) Math.round(np.dist) + "m";
            int lineW = 16 + mc.textRenderer.getWidth(np.player.getEntityName()) + 10 + mc.textRenderer.getWidth(distStr) + 18;
            if (lineW > maxLineW) maxLineW = lineW;
        }

        int boxW = Math.max(126, maxLineW + padding * 2);
        int boxH = headerH + count * rowH + 6;
        int x = screenW - boxW - 8;
        int y = 8;

        ctx.fill(x, y, x + boxW, y + boxH, 0xBF0B0B0F);
        ctx.drawBorder(x, y, boxW, boxH, 0xFF2B2B34);
        ctx.fill(x + 1, y + headerH, x + boxW - 1, y + headerH + 1, 0x663F3F46);

        ctx.drawText(mc.textRenderer, headerText, x + padding, y + 3, 0xFFE4E4E7, true);

        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        for (int i = 0; i < count; i++) {
            NearPlayer np = nearby.get(i);
            int rowY = y + headerH + 3 + i * rowH;

            PlayerSkinDrawer.draw(ctx, np.player.getSkinTexture(), x + padding, rowY + 1, 12);

            String name = np.player.getEntityName();
            ctx.drawText(mc.textRenderer, name, x + padding + 16, rowY + 3, 0xFFFFFFFF, true);

            String distText = (int) Math.round(np.dist) + "m";
            int distColor = np.dist < 20.0 ? 0xFFF87171 : (np.dist < 50.0 ? 0xFFFACC15 : 0xFFA1A1AA);
            int distW = mc.textRenderer.getWidth(distText);
            int arrowCenterX = x + boxW - 11;
            ctx.drawText(mc.textRenderer, distText, arrowCenterX - distW - 10, rowY + 3, distColor, true);

            drawDirectionArrow(ctx, arrowCenterX, rowY + 7, np.relAngle, distColor);
        }

        RenderSystem.disableBlend();
    }

    private static void drawDirectionArrow(DrawContext ctx, int cx, int cy, float angleDeg, int color) {
        ctx.getMatrices().push();
        ctx.getMatrices().translate(cx, cy, 0);
        ctx.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angleDeg));

        ctx.fill(-1, -4, 1, -3, color);
        ctx.fill(-2, -3, 2, -2, color);
        ctx.fill(-3, -2, 3, -1, color);
        ctx.fill(-1, -1, 1, 3, color);

        ctx.getMatrices().pop();
    }
}
