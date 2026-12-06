package com.myclient;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.io.File;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public final class CrosshairFilePicker {
    private static final AtomicBoolean DIALOG_OPEN = new AtomicBoolean(false);

    private CrosshairFilePicker() {
    }

    public static void openImageDialog(Consumer<File> onFileSelected) {
        openImageDialog(onFileSelected, null);
    }

    public static void openImageDialog(Consumer<File> onFileSelected, Runnable onCancel) {
        if (!DIALOG_OPEN.compareAndSet(false, true)) {
            return;
        }

        CompletableFuture.supplyAsync(() -> {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer filters = stack.mallocPointer(3);
                filters.put(stack.UTF8("*.png"));
                filters.put(stack.UTF8("*.jpg"));
                filters.put(stack.UTF8("*.jpeg"));
                filters.flip();

                String path = TinyFileDialogs.tinyfd_openFileDialog(
                    "Выбери картинку прицела",
                    "",
                    filters,
                    "Картинки (*.png, *.jpg, *.jpeg)",
                    false
                );

                if (path == null || path.isBlank()) {
                    return null;
                }
                File file = new File(path.trim());
                return (file.exists() && file.isFile()) ? file : null;
            } catch (Throwable t) {
                return null;
            } finally {
                DIALOG_OPEN.set(false);
            }
        }).thenAccept(selectedFile -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client == null) return;

            client.execute(() -> {
                if (selectedFile != null && onFileSelected != null) {
                    onFileSelected.accept(selectedFile);
                } else if (onCancel != null) {
                    onCancel.run();
                }
            });
        });
    }
}
