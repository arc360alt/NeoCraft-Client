package net.alan.gui.render;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.ARGB;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.util.Optional;

/**
 * Draws a large image (like the client logo) crisply at small sizes. GUI textures are sampled without
 * smoothing, so the image is trimmed to its visible part, downscaled once to the exact on-screen pixel size,
 * and drawn 1:1. It is rebuilt when that size changes.
 */
public final class ScaledImage {
    private static final Logger LOGGER = LoggerFactory.getLogger(ScaledImage.class);

    private final Identifier source;
    private final Identifier texture;
    private int builtPixelHeight = -1;
    private int pixelWidth;
    private int pixelHeight;
    private boolean registered;
    private boolean failed;

    public ScaledImage(Identifier source, Identifier texture) {
        this.source = source;
        this.texture = texture;
    }

    public void invalidate() {
        builtPixelHeight = -1;
        failed = false;
    }

    /**
     * Draws the image {@code height} GUI pixels tall at (x, y). {@code poseScale} is any scale already applied
     * by the caller, so the texture matches real screen pixels. Returns {width, height} in GUI pixels.
     */
    public int[] draw(GuiGraphicsExtractor graphics, int x, int y, int height, float opacity, float poseScale) {
        int guiScale = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
        int targetPixels = Math.max(1, Math.round(height * guiScale * poseScale));
        if (targetPixels != builtPixelHeight && !failed) {
            rebuild(targetPixels);
        }
        if (!registered || failed) return new int[]{0, 0};
        int w = Math.max(1, Math.round(height * pixelWidth / (float) pixelHeight));
        if (graphics == null) return new int[]{w, height};
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0.0F, 0.0F, w, height,
                pixelWidth, pixelHeight, pixelWidth, pixelHeight, ARGB.white(opacity));
        return new int[]{w, height};
    }

    /** Width and height in GUI pixels the image will have when drawn {@code height} tall (0x0 until loaded). */
    public int[] measure(int height) {
        if (!registered || pixelHeight == 0) {
            draw(null, 0, 0, height, 1.0F, 1.0F);
        }
        if (!registered || pixelHeight == 0) return new int[]{0, height};
        return new int[]{Math.max(1, Math.round(height * pixelWidth / (float) pixelHeight)), height};
    }

    private void rebuild(int targetHeight) {
        builtPixelHeight = targetHeight;
        Minecraft mc = Minecraft.getInstance();
        Optional<Resource> resource = mc.getResourceManager().getResource(source);
        if (resource.isEmpty()) {
            LOGGER.warn("Image {} not found", source);
            failed = true;
            return;
        }
        try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
            int[] b = opaqueBounds(image);
            int srcW = b[2] - b[0], srcH = b[3] - b[1];
            int targetWidth = Math.max(1, Math.round(srcW * (targetHeight / (float) srcH)));
            NativeImage scaled = downscale(image, b[0], b[1], srcW, srcH, targetWidth, targetHeight);
            mc.getTextureManager().register(texture, new DynamicTexture(texture::toString, scaled));
            registered = true;
            pixelWidth = targetWidth;
            pixelHeight = targetHeight;
        } catch (Exception e) {
            LOGGER.error("Failed to load image {}", source, e);
            failed = true;
        }
    }

    /** Bounds of the non-transparent part of the image: {minX, minY, maxX + 1, maxY + 1}. */
    private static int[] opaqueBounds(NativeImage image) {
        int minX = image.getWidth(), minY = image.getHeight(), maxX = -1, maxY = -1;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getPixel(x, y) >>> 24) != 0) {
                    minX = Math.min(minX, x); minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x); maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < 0) return new int[]{0, 0, image.getWidth(), image.getHeight()};
        return new int[]{minX, minY, maxX + 1, maxY + 1};
    }

    /** Area-average downscale with alpha weighting, so edges stay smooth instead of jagged. */
    private static NativeImage downscale(NativeImage src, int sx, int sy, int sw, int sh, int tw, int th) {
        NativeImage out = new NativeImage(tw, th, false);
        for (int ty = 0; ty < th; ty++) {
            int y0 = sy + ty * sh / th;
            int y1 = Math.max(y0 + 1, sy + (ty + 1) * sh / th);
            for (int tx = 0; tx < tw; tx++) {
                int x0 = sx + tx * sw / tw;
                int x1 = Math.max(x0 + 1, sx + (tx + 1) * sw / tw);
                long a = 0, c1 = 0, c2 = 0, c3 = 0;
                int count = 0;
                for (int y = y0; y < y1; y++) {
                    for (int x = x0; x < x1; x++) {
                        int p = src.getPixel(x, y);
                        int pa = p >>> 24;
                        a += pa;
                        c1 += (long) ((p >> 16) & 0xFF) * pa;
                        c2 += (long) ((p >> 8) & 0xFF) * pa;
                        c3 += (long) (p & 0xFF) * pa;
                        count++;
                    }
                }
                int pixel = 0;
                if (a > 0) {
                    pixel = ((int) (a / count) << 24) | ((int) (c1 / a) << 16) | ((int) (c2 / a) << 8) | (int) (c3 / a);
                }
                out.setPixel(tx, ty, pixel);
            }
        }
        return out;
    }
}
