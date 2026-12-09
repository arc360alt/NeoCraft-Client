package net.alan.gui.render;

import com.mojang.blaze3d.platform.NativeImage;
//? if >=26.4 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.util.ARGB;
*///?} else {
import net.minecraft.client.renderer.texture.DynamicTexture;
//?}

/** Holds the entity overlay texture (registered by OverlayTextureMixin) so its hurt tint can be recoloured. */
public final class HitColor {
    //? if >=26.4 {
    /*private static GpuTextureView texture;

    public static void setTexture(GpuTextureView overlay) {
        texture = overlay;
    }

    /^* Recolours the hurt tint; returns false if the texture doesn't exist yet. *^/
    public static boolean apply(int argb) {
        if (texture == null || texture.isClosed()) return false;
        // 26.4 keeps no CPU copy of the overlay, so rebuild all of it: the tint on top, and the
        // white flash fade below exactly as vanilla's OverlayTexture draws it
        try (NativeImage pixels = new NativeImage(16, 16, false)) {
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    pixels.setPixel(x, y, y < 8 ? argb : ARGB.white((int) ((1.0F - x / 15.0F * 0.75F) * 255.0F)));
                }
            }
            pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture.texture());
        }
        return true;
    }
    *///?} else {
    private static DynamicTexture texture;

    public static void setTexture(DynamicTexture overlay) {
        texture = overlay;
    }

    /** Recolours the hurt tint; returns false if the texture doesn't exist yet. */
    public static boolean apply(int argb) {
        if (texture == null) return false;
        NativeImage pixels = texture.getPixels();
        if (pixels == null) return false;
        for (int y = 0; y < 8; y++) for (int x = 0; x < 16; x++) pixels.setPixel(x, y, argb);
        texture.upload();
        return true;
    }
    //?}

    private HitColor() {}
}
