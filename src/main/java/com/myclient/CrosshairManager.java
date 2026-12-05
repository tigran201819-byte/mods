package com.myclient;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

public class CrosshairManager {
    private static final Identifier PNG_ID = new Identifier("myclient", "custom_crosshair");
    public static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir().resolve("myclient");
    public static final Path GALLERY_DIR = CONFIG_DIR.resolve("crosshairs");
    public static final Path LEGACY_IMAGE = CONFIG_DIR.resolve("crosshair.png");
    public static final String DRAWN_FILENAME = "custom_drawn.png";

    private static volatile boolean imageLoaded = false;
    private static volatile String activePhotoLabel = "Нет фото";
    private static List<Path> galleryFiles = new ArrayList<>();

    public static void ensureDirs() {
        try {
            Files.createDirectories(GALLERY_DIR);
            if (Files.exists(LEGACY_IMAGE) && !Files.exists(GALLERY_DIR.resolve("crosshair.png"))) {
                Files.copy(LEGACY_IMAGE, GALLERY_DIR.resolve("crosshair.png"));
            }
        } catch (Exception ignored) {
        }
    }

    public static List<Path> refreshGallery() {
        ensureDirs();
        List<Path> found = new ArrayList<>();
        try (Stream<Path> stream = Files.list(GALLERY_DIR)) {
            stream.filter(Files::isRegularFile)
                .filter(p -> {
                    String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
                    return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".bmp");
                })
                .sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)))
                .forEach(found::add);
        } catch (Exception ignored) {
        }
        galleryFiles = found;
        return found;
    }

    public static void loadImageCrosshair() {
        List<Path> list = refreshGallery();
        Path target = null;
        String wanted = ModConfig.INSTANCE.selectedPhotoName;

        if (wanted != null && !wanted.isBlank()) {
            Path candidate = GALLERY_DIR.resolve(wanted);
            if (Files.exists(candidate)) {
                target = candidate;
            }
        }
        if (target == null && !list.isEmpty()) {
            target = list.get(0);
            ModConfig.INSTANCE.selectedPhotoName = target.getFileName().toString();
        }
        if (target == null && Files.exists(LEGACY_IMAGE)) {
            target = LEGACY_IMAGE;
        }

        if (target == null) {
            imageLoaded = false;
            activePhotoLabel = "Нет фото";
            return;
        }

        loadFromPath(target);
    }

    public static boolean saveDrawnGrid(int[][] pixels) {
        ensureDirs();
        try {
            int size = pixels.length;
            BufferedImage bi = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    bi.setRGB(x, y, pixels[y][x]);
                }
            }
            Path dest = GALLERY_DIR.resolve(DRAWN_FILENAME);
            ImageIO.write(bi, "png", dest.toFile());

            ModConfig.INSTANCE.selectedPhotoName = DRAWN_FILENAME;
            ModConfig.INSTANCE.useImageCrosshair = true;
            ModConfig.INSTANCE.customCrosshair = true;
            ModConfig.save();

            refreshGallery();
            loadFromPath(dest);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static int[][] loadDrawnGrid(int size) {
        int[][] grid = new int[size][size];
        Path p = GALLERY_DIR.resolve(DRAWN_FILENAME);
        if (!Files.exists(p)) return grid;
        try {
            BufferedImage bi = ImageIO.read(p.toFile());
            if (bi != null && bi.getWidth() == size && bi.getHeight() == size) {
                for (int y = 0; y < size; y++) {
                    for (int x = 0; x < size; x++) {
                        grid[y][x] = bi.getRGB(x, y);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return grid;
    }

    public static boolean importPhotoFromExternalFile(Path source) {
        if (source == null || !Files.exists(source) || Files.isDirectory(source)) return false;
        ensureDirs();
        try {
            BufferedImage buffered = ImageIO.read(source.toFile());
            if (buffered == null) return false;

            String baseName = source.getFileName().toString();
            int dot = baseName.lastIndexOf('.');
            if (dot > 0) baseName = baseName.substring(0, dot);
            baseName = baseName.replaceAll("[^a-zA-Z0-9._-]", "_");
            if (baseName.isBlank()) baseName = "photo";
            String fileName = baseName + ".png";

            Path dest = GALLERY_DIR.resolve(fileName);
            ImageIO.write(buffered, "png", dest.toFile());

            ModConfig.INSTANCE.selectedPhotoName = fileName;
            ModConfig.INSTANCE.useImageCrosshair = true;
            ModConfig.INSTANCE.customCrosshair = true;
            ModConfig.save();

            refreshGallery();
            loadFromPath(dest);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void cycleGalleryPhoto(int delta) {
        List<Path> list = refreshGallery();
        if (list.isEmpty()) {
            imageLoaded = false;
            activePhotoLabel = "Нет фото";
            return;
        }
        int cur = 0;
        String wanted = ModConfig.INSTANCE.selectedPhotoName;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getFileName().toString().equals(wanted)) {
                cur = i;
                break;
            }
        }
        int next = (cur + delta) % list.size();
        if (next < 0) next += list.size();

        Path chosen = list.get(next);
        ModConfig.INSTANCE.selectedPhotoName = chosen.getFileName().toString();
        ModConfig.INSTANCE.useImageCrosshair = true;
        ModConfig.save();
        loadFromPath(chosen);
    }

    private static void loadFromPath(Path path) {
        try {
            byte[] pngBytes;
            String lower = path.getFileName().toString().toLowerCase(Locale.ROOT);
            if (lower.endsWith(".png")) {
                pngBytes = Files.readAllBytes(path);
            } else {
                BufferedImage bi = ImageIO.read(path.toFile());
                if (bi == null) {
                    imageLoaded = false;
                    return;
                }
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ImageIO.write(bi, "png", baos);
                pngBytes = baos.toByteArray();
            }

            try (InputStream in = new ByteArrayInputStream(pngBytes)) {
                NativeImage img = NativeImage.read(in);
                String name = path.getFileName().toString();
                MinecraftClient client = MinecraftClient.getInstance();
                if (client != null) {
                    client.execute(() -> {
                        try {
                            NativeImageBackedTexture tex = new NativeImageBackedTexture(img);
                            client.getTextureManager().registerTexture(PNG_ID, tex);
                            imageLoaded = true;
                            activePhotoLabel = name;
                        } catch (Exception e) {
                            img.close();
                            imageLoaded = false;
                        }
                    });
                } else {
                    img.close();
                }
            }
        } catch (Exception e) {
            imageLoaded = false;
        }
    }

    public static boolean isImageLoaded() {
        return imageLoaded;
    }

    public static String getActivePhotoLabel() {
        return activePhotoLabel;
    }

    public static int getGalleryCount() {
        return galleryFiles.size();
    }

    public static void openFilePickerAsync(Runnable onSuccess, Runnable onCancel) {
        Thread t = new Thread(() -> {
            Path chosen = pickImageFileNative();
            MinecraftClient mc = MinecraftClient.getInstance();
            if (chosen != null) {
                boolean ok = importPhotoFromExternalFile(chosen);
                if (mc != null) {
                    mc.execute(ok ? onSuccess : onCancel);
                }
            } else if (mc != null) {
                mc.execute(onCancel);
            }
        }, "MyClient-PhotoPicker");
        t.setDaemon(true);
        t.start();
    }

    private static Path pickImageFileNative() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            try {
                String ps = "Add-Type -AssemblyName System.Windows.Forms; "
                    + "$d = New-Object System.Windows.Forms.OpenFileDialog; "
                    + "$d.Title = 'Выбери фото для прицела (PNG / JPG)'; "
                    + "$d.Filter = 'Картинки (*.png;*.jpg;*.jpeg;*.bmp)|*.png;*.jpg;*.jpeg;*.bmp|Все файлы (*.*)|*.*'; "
                    + "if ($d.ShowDialog() -eq [System.Windows.Forms.DialogResult]::OK) { Write-Output $d.FileName }";
                ProcessBuilder pb = new ProcessBuilder("powershell", "-NoProfile", "-STA", "-Command", ps);
                pb.redirectErrorStream(true);
                Process proc = pb.start();
                String out = new String(proc.getInputStream().readAllBytes(), "UTF-8").trim();
                proc.waitFor();
                if (!out.isBlank()) {
                    String[] lines = out.split("\r?\n");
                    String last = lines[lines.length - 1].trim();
                    Path p = Path.of(last);
                    if (Files.exists(p)) return p;
                }
                return null;
            } catch (Exception ignored) {
            }
        }
        try {
            Class<?> tfd = Class.forName("org.lwjgl.util.tinyfd.TinyFileDialogs");
            var m = tfd.getMethod("tinyfd_openFileDialog", CharSequence.class, CharSequence.class,
                org.lwjgl.PointerBuffer.class, CharSequence.class, boolean.class);
            Object res = m.invoke(null, "Выбери фото для прицела", "", null, "Image files", false);
            if (res instanceof String s && !s.isBlank()) {
                Path p = Path.of(s.trim());
                if (Files.exists(p)) return p;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public static void drawCrosshair(DrawContext ctx, int cx, int cy) {
        ModConfig cfg = ModConfig.INSTANCE;
        if (cfg.useImageCrosshair && imageLoaded) {
            int drawSize = Math.max(8, cfg.crosshairSize * 4);
            int left = cx - (drawSize - 1) / 2;
            int top = cy - (drawSize - 1) / 2;
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            ctx.drawTexture(PNG_ID, left, top, 0, 0, drawSize, drawSize, drawSize, drawSize);
            RenderSystem.disableBlend();
            return;
        }

        int color = cfg.getCrosshairColor();
        int outline = 0xCC000000;
        int s = cfg.crosshairSize;
        int t = cfg.crosshairThickness;
        int g = cfg.crosshairGap;

        int x0 = cx - (t - 1) / 2;
        int x1 = x0 + t;
        int y0 = cy - (t - 1) / 2;
        int y1 = y0 + t;

        if (cfg.crosshairOutline) {
            if (s > 0) {
                ctx.fill(x0 - 1, y0 - g - s - 1, x1 + 1, y0 - g + 1, outline);
                ctx.fill(x0 - 1, y1 + g - 1, x1 + 1, y1 + g + s + 1, outline);
                ctx.fill(x0 - g - s - 1, y0 - 1, x0 - g + 1, y1 + 1, outline);
                ctx.fill(x1 + g - 1, y0 - 1, x1 + g + s + 1, y1 + 1, outline);
            }
            if (cfg.crosshairDot) {
                ctx.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, outline);
            }
        }

        if (s > 0) {
            ctx.fill(x0, y0 - g - s, x1, y0 - g, color);
            ctx.fill(x0, y1 + g, x1, y1 + g + s, color);
            ctx.fill(x0 - g - s, y0, x0 - g, y1, color);
            ctx.fill(x1 + g, y0, x1 + g + s, y1, color);
        }

        if (cfg.crosshairDot) {
            ctx.fill(x0, y0, x1, y1, color);
        }
    }
}
