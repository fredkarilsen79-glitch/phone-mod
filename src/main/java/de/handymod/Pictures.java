package de.handymod;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.*;
import java.util.Locale;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** Laedt PNG, JPG, BMP und GIF (erstes Bild); sehr grosse Bilder werden verkleinert. */
public final class Pictures {
    private Pictures() {}

    public static boolean isPicture(Path p) {
        String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
        return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".bmp") || n.endsWith(".gif");
    }

    public static NativeImage load(Path file) throws IOException {
        if (Files.size(file) > 30_000_000) throw new IOException("Bild zu gross");
        byte[] bytes = Files.readAllBytes(file);
        ByteBuffer data = MemoryUtil.memAlloc(bytes.length);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            data.put(bytes).flip();
            IntBuffer w = stack.mallocInt(1), h = stack.mallocInt(1), ch = stack.mallocInt(1);
            if (!STBImage.stbi_info_from_memory(data, w, h, ch) || (long) w.get(0) * h.get(0) > 50_000_000L)
                throw new IOException("Bild nicht lesbar");
            ByteBuffer pixels = STBImage.stbi_load_from_memory(data, w, h, ch, 4);
            if (pixels == null) throw new IOException("Bild nicht lesbar");
            try {
                int sw = w.get(0), sh = h.get(0);
                double scale = Math.min(1.0, 1280.0 / Math.max(sw, sh));
                int tw = Math.max(1, (int) (sw * scale)), th = Math.max(1, (int) (sh * scale));
                NativeImage img = new NativeImage(tw, th, false);
                for (int y = 0; y < th; y++) for (int x = 0; x < tw; x++) {
                    int o = ((int) (y / scale) * sw + (int) (x / scale)) * 4;
                    int r = pixels.get(o) & 255, g = pixels.get(o + 1) & 255, b = pixels.get(o + 2) & 255, a = pixels.get(o + 3) & 255;
                    img.setPixel(x, y, a << 24 | r << 16 | g << 8 | b);
                }
                return img;
            } finally {
                STBImage.stbi_image_free(pixels);
            }
        } finally {
            MemoryUtil.memFree(data);
        }
    }
}
