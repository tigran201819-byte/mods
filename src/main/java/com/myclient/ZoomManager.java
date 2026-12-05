package com.myclient;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/**
 * Плавный зум как в OptiFine + Zoomify:
 * - колёсико мыши приближает/отдаляет во время зума;
 * - плавная инерция камеры (cinematic camera) + автоматическое снижение чувствительности мыши.
 */
public class ZoomManager {
    private static final double DEFAULT_ZOOM = 0.25; // 4x
    private static final double MIN_ZOOM = 0.05;     // 20x (очень близко)
    private static final double MAX_ZOOM = 0.65;     // 1.5x

    private static double targetZoomFactor = DEFAULT_ZOOM;
    private static double currentFovMultiplier = 1.0;
    private static long lastFrameNanos = 0L;

    private static boolean wasZooming = false;
    private static boolean savedSmoothCamera = false;

    public static boolean isZoomHeld() {
        if (!ModConfig.INSTANCE.zoomEnabled || MyClientMod.zoomKey == null) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.currentScreen != null || mc.getWindow() == null) return false;

        InputUtil.Key bound = KeyBindingHelper.getBoundKeyOf(MyClientMod.zoomKey);
        if (bound == null || bound == InputUtil.UNKNOWN_KEY) return false;

        long handle = mc.getWindow().getHandle();
        if (bound.getCategory() == InputUtil.Type.KEYSYM) {
            return InputUtil.isKeyPressed(handle, bound.getCode());
        } else if (bound.getCategory() == InputUtil.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(handle, bound.getCode()) == GLFW.GLFW_PRESS;
        }
        return MyClientMod.zoomKey.isPressed();
    }

    public static boolean isZoomActive() {
        return isZoomHeld() || currentFovMultiplier < 0.995;
    }

    public static void onScroll(double vertical) {
        if (!isZoomHeld()) return;
        if (vertical > 0) {
            targetZoomFactor = Math.max(MIN_ZOOM, targetZoomFactor * 0.80);
        } else if (vertical < 0) {
            targetZoomFactor = Math.min(MAX_ZOOM, targetZoomFactor / 0.80);
        }
    }

    public static double updateAndGetMultiplier() {
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean held = isZoomHeld();

        // Управляем плавной камерой при входе/выходе из зума
        if (held && !wasZooming) {
            wasZooming = true;
            if (mc != null && mc.options != null) {
                savedSmoothCamera = mc.options.smoothCameraEnabled;
                if (ModConfig.INSTANCE.smoothZoomCamera) {
                    mc.options.smoothCameraEnabled = true;
                }
            }
        } else if (!held && wasZooming) {
            wasZooming = false;
            targetZoomFactor = DEFAULT_ZOOM;
            if (mc != null && mc.options != null) {
                mc.options.smoothCameraEnabled = savedSmoothCamera;
            }
        }

        long now = System.nanoTime();
        double dt = lastFrameNanos == 0L ? 0.016 : Math.min(0.05, (now - lastFrameNanos) / 1_000_000_000.0);
        lastFrameNanos = now;

        double target = held ? targetZoomFactor : 1.0;
        // Плавная интерполяция, не зависящая от FPS
        double speed = held ? 14.0 : 12.0;
        double alpha = 1.0 - Math.exp(-speed * dt);
        currentFovMultiplier += (target - currentFovMultiplier) * alpha;

        if (!held && Math.abs(1.0 - currentFovMultiplier) < 0.002) {
            currentFovMultiplier = 1.0;
        }
        return currentFovMultiplier;
    }

    public static double getSensitivityScale() {
        if (!isZoomActive()) return 1.0;
        // Чем сильнее приближение, тем плавнее и точнее движется прицел
        return Math.max(0.15, Math.min(1.0, Math.sqrt(currentFovMultiplier)));
    }

    public static double getCurrentZoomLevel() {
        return 1.0 / Math.max(0.04, currentFovMultiplier);
    }

    public static void reset() {
        if (wasZooming) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null && mc.options != null) {
                mc.options.smoothCameraEnabled = savedSmoothCamera;
            }
        }
        wasZooming = false;
        targetZoomFactor = DEFAULT_ZOOM;
        currentFovMultiplier = 1.0;
    }
}
