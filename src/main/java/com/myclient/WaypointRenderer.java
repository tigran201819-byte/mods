package com.myclient;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.List;

public final class WaypointRenderer {
    private static final Matrix4f LAST_VIEW = new Matrix4f();
    private static final Matrix4f LAST_PROJ = new Matrix4f();
    private static Vec3d lastCameraPos = Vec3d.ZERO;
    private static boolean matricesValid = false;

    private WaypointRenderer() {
    }

    public static void captureMatrices(WorldRenderContext context) {
        LAST_VIEW.set(context.matrixStack().peek().getPositionMatrix());
        LAST_PROJ.set(context.projectionMatrix());
        lastCameraPos = context.camera().getPos();
        matricesValid = true;
    }

    public static void renderHud(DrawContext ctx, float tickDelta) {
        if (!ModConfig.INSTANCE.waypointsEnabled || !matricesValid) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.options.hudHidden) return;

        List<WaypointManager.Waypoint> waypoints = WaypointManager.getForCurrentDimension(mc);
        if (waypoints.isEmpty()) return;

        int screenW = mc.getWindow().getScaledWidth();
        int screenH = mc.getWindow().getScaledHeight();

        for (WaypointManager.Waypoint wp : waypoints) {
            double wx = wp.x + 0.5;
            double wy = wp.y + 1.5;
            double wz = wp.z + 0.5;

            float relX = (float) (wx - lastCameraPos.x);
            float relY = (float) (wy - lastCameraPos.y);
            float relZ = (float) (wz - lastCameraPos.z);

            Vector4f clip = new Vector4f(relX, relY, relZ, 1.0f);
            LAST_VIEW.transform(clip);
            LAST_PROJ.transform(clip);

            if (clip.w <= 0.001f) continue;

            float ndcX = clip.x / clip.w;
            float ndcY = clip.y / clip.w;
            if (ndcX < -1.15f || ndcX > 1.15f || ndcY < -1.15f || ndcY > 1.15f) continue;

            int sx = Math.round((ndcX * 0.5f + 0.5f) * screenW);
            int sy = Math.round((0.5f - ndcY * 0.5f) * screenH);

            double dist = Math.sqrt(mc.player.squaredDistanceTo(wx, wy, wz));
            String distText = (int) Math.round(dist) + "m";

            drawWaypointCard(ctx, mc, sx, sy, wp, distText);
        }
    }

    private static void drawWaypointCard(DrawContext ctx, MinecraftClient mc, int cx, int cy, WaypointManager.Waypoint wp, String distText) {
        int color = wp.color;
        int nameW = mc.textRenderer.getWidth(wp.name);
        int distW = mc.textRenderer.getWidth(distText);

        // 1. Сверху: цветная иконка + название
        int iconSize = 8;
        int topRowW = iconSize + 4 + nameW;
        int topX = cx - topRowW / 2;
        int topY = cy - 26;

        drawWaypointIcon(ctx, topX, topY, color, wp.isDeath);
        ctx.drawText(mc.textRenderer, wp.name, topX + iconSize + 4, topY, 0xFFFFFFFF, true);

        // 2. Посередине: тёмная плашка с расстоянием (200m)
        int pillW = Math.max(34, distW + 12);
        int pillH = 14;
        int pillX = cx - pillW / 2;
        int pillY = cy - 14;

        ctx.fill(pillX + 1, pillY, pillX + pillW - 1, pillY + pillH, 0xD916161B);
        ctx.fill(pillX, pillY + 1, pillX + pillW, pillY + pillH - 1, 0xD916161B);
        ctx.drawText(mc.textRenderer, distText, cx - distW / 2, pillY + 3, 0xFFFFFFFF, true);

        // 3. Снизу: цветная точка выбранного цвета
        drawCircleDot(ctx, cx, cy + 5, color);
    }

    private static void drawWaypointIcon(DrawContext ctx, int x, int y, int color, boolean isDeath) {
        if (isDeath) {
            ctx.fill(x + 1, y + 1, x + 7, y + 7, color);
            ctx.fill(x + 2, y + 3, x + 3, y + 4, 0xFF09090B);
            ctx.fill(x + 5, y + 3, x + 6, y + 4, 0xFF09090B);
            ctx.fill(x + 3, y + 6, x + 5, y + 7, 0xFF09090B);
        } else {
            ctx.fill(x + 3, y, x + 5, y + 2, color);
            ctx.fill(x + 1, y + 2, x + 7, y + 6, color);
            ctx.fill(x + 2, y + 6, x + 6, y + 8, color);
            ctx.fill(x + 3, y + 4, x + 5, y + 6, 0xFF141418);
        }
    }

    private static void drawCircleDot(DrawContext ctx, int cx, int cy, int color) {
        ctx.fill(cx - 2, cy - 3, cx + 2, cy + 3, color);
        ctx.fill(cx - 3, cy - 2, cx + 3, cy + 2, color);
    }
}
