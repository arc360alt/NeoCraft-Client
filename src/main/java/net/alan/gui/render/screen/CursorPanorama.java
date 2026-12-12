package net.alan.gui.render.screen;

import com.mojang.blaze3d.platform.Window;
import net.alan.gui.util.McCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Panorama;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.PanoramaRenderState;

/**
 * The vanilla title panorama of the running Minecraft version, but instead of spinning on its own it
 * looks towards the cursor: left/right turns it, up/down tilts it. It eases after the cursor so it
 * glides rather than snaps. Vanilla only takes a yaw from the render state; the pitch is applied by
 * GuiRendererPanoramaMixin.
 */
public final class CursorPanorama {
    /** Degrees turned from one screen edge to the other. */
    private static final float YAW_RANGE = 90.0F;
    /** Vanilla's fixed downward tilt, and how far the cursor tilts it from there. */
    private static final float PITCH_BASE = 10.0F;
    private static final float PITCH_RANGE = 24.0F;
    /** How quickly the view catches up with the cursor (higher is snappier). */
    private static final float EASE = 5.0F;

    private static float yaw;
    private static float pitch = PITCH_BASE;
    private static long lastNanos;
    /** The state handed to vanilla this frame, so the mixin can tell our panorama from vanilla's. */
    private static PanoramaRenderState current;

    private CursorPanorama() {}

    public static void extract(GuiGraphicsExtractor g, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        Window window = mc.getWindow();
        double mx = mc.mouseHandler.getScaledXPos(window);
        double my = mc.mouseHandler.getScaledYPos(window);
        float fx = width > 0 ? (float) Math.clamp(mx / width, 0.0, 1.0) : 0.5F;
        float fy = height > 0 ? (float) Math.clamp(my / height, 0.0, 1.0) : 0.5F;
        float targetYaw = (fx - 0.5F) * YAW_RANGE;
        float targetPitch = PITCH_BASE + (fy - 0.5F) * PITCH_RANGE;

        long now = System.nanoTime();
        // After a pause (first frame, or coming back to the menu) jump straight to the cursor
        if (lastNanos == 0 || now - lastNanos > 500_000_000L) {
            yaw = targetYaw;
            pitch = targetPitch;
        } else {
            float t = 1.0F - (float) Math.exp(-EASE * (now - lastNanos) / 1.0e9);
            yaw += (targetYaw - yaw) * t;
            pitch += (targetPitch - pitch) * t;
        }
        lastNanos = now;

        current = new PanoramaRenderState(yaw);
        McCompat.guiRenderState().panoramaRenderState = current;
        // The same soft vignette vanilla draws over its panorama
        g.blit(RenderPipelines.GUI_TEXTURED, Panorama.PANORAMA_OVERLAY, 0, 0, 0.0F, 0.0F, width, height, 16, 128, 16, 128);
    }

    /** The pitch to draw {@code state} with, or {@code original} if it isn't ours. */
    public static float pitchFor(PanoramaRenderState state, float original) {
        return state != null && state == current ? pitch : original;
    }
}
