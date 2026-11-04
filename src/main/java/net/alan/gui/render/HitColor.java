package net.alan.gui.render;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;

/** Holds the entity overlay texture (registered by OverlayTextureMixin) so its hurt tint can be recoloured. */
public final class HitColor {
    private static DynamicTexture texture;

    private HitColor() {}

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
}
