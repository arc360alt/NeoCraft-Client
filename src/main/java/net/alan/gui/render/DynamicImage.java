package net.alan.gui.render;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
//? if >=26.4 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
*///?} else {
import net.minecraft.client.renderer.texture.DynamicTexture;
//?}

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * A CPU-side image registered as a texture that can be changed and re-uploaded. Wraps vanilla's
 * DynamicTexture, which 26.4 removed in favour of TextureResources + ExternalTextureProvider.
 */
public final class DynamicImage {
    /** Every live image by id, so it can also be released by id alone. */
    private static final Map<Identifier, DynamicImage> LIVE = new HashMap<>();

    private final Identifier id;
    private final NativeImage pixels;
    //? if >=26.4 {
    /*private final TextureResources resources;
    *///?} else {
    private final DynamicTexture texture;
    //?}

    private DynamicImage(Identifier id, Supplier<String> label, NativeImage pixels) {
        this.id = id;
        this.pixels = pixels;
        DynamicImage old = LIVE.put(id, this);
        if (old != null) old.free();
        //? if >=26.4 {
        /*resources = TextureResources.from2dImage(label, pixels);
        Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(resources));
        *///?} else {
        texture = new DynamicTexture(label, pixels);
        Minecraft.getInstance().getTextureManager().register(id, texture);
        //?}
    }

    /** Registers a blank (fully transparent) image of the given size under {@code id}. */
    public static DynamicImage create(Identifier id, String label, int width, int height) {
        return new DynamicImage(id, () -> label, new NativeImage(width, height, true));
    }

    /** Registers {@code image} under {@code id}; the image is owned (and later closed) by this texture. */
    public static DynamicImage of(Identifier id, NativeImage image) {
        return new DynamicImage(id, id::toString, image);
    }

    public Identifier id() {
        return id;
    }

    public NativeImage getPixels() {
        return pixels;
    }

    /** Sends the current pixels to the GPU. */
    public void upload() {
        //? if >=26.4 {
        /*pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), resources.texture());
        *///?} else {
        texture.upload();
        //?}
    }

    /** Unregisters the texture and frees its memory. */
    public void release() {
        if (LIVE.get(id) == this) {
            LIVE.remove(id);
            Minecraft.getInstance().getTextureManager().release(id);
        }
        free();
    }

    /** Releases the image registered under {@code id}, or any other texture registered there. */
    public static void release(Identifier id) {
        DynamicImage image = LIVE.get(id);
        if (image != null) image.release();
        else Minecraft.getInstance().getTextureManager().release(id);
    }

    private void free() {
        //? if >=26.4 {
        /*resources.close();
        pixels.close();
        *///?}
    }
}
