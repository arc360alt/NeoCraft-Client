package net.alan.gui.render;

import net.alan.gui.Config;
import net.alan.gui.Main;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Shared look for the world loading / saving / connecting screens: menu background, logo and progress bar. */
public final class LoadingStyle {
    private static final Identifier BACKGROUND = Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/images/backgrounds/background.png");
    private static final Identifier TRACK = Identifier.fromNamespaceAndPath(Main.MOD_ID, "container/slot");
    private static final ScaledImage LOGO = new ScaledImage(
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/images/title/minecraft_white.png"),
            Identifier.fromNamespaceAndPath(Main.MOD_ID, "dynamic/loading_logo"));
    private static final int BG_WIDTH = 1920;
    private static final int BG_HEIGHT = 1080;

    private LoadingStyle() {}

    public static boolean enabled() {
        return Config.ENABLE_CUSTOM_UI.get();
    }

    /** Background image (cover-scaled), a dark tint and the logo near the top. */
    public static void background(GuiGraphicsExtractor g, int w, int h) {
        backgroundOnly(g, w, h);
        logo(g, w, h / 2 - 20);
    }

    /** The cursor-following panorama (or the background image while in a world) with a dark tint. */
    public static void backgroundOnly(GuiGraphicsExtractor g, int w, int h) {
        if (net.minecraft.client.Minecraft.getInstance().level == null) {
            net.alan.gui.render.screen.CursorPanorama.extract(g, w, h);
            g.fill(0, 0, w, h, 0xA00E1014);
            return;
        }
        float texAspect = (float) BG_WIDTH / BG_HEIGHT;
        int rw, rh;
        if ((float) w / h > texAspect) { rw = w; rh = (int) (w / texAspect); }
        else { rh = h; rw = (int) (h * texAspect); }
        g.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, (w - rw) / 2, (h - rh) / 2, 0.0F, 0.0F, rw, rh, rw, rh);
        g.fill(0, 0, w, h, 0xB00E1014);
    }

    /** Logo centred horizontally in the space above {@code limitY}. */
    public static void logo(GuiGraphicsExtractor g, int w, int limitY) {
        int space = limitY - 8;
        if (space < 16) return;
        int logoHeight = Math.min(44, space - 8);
        int[] size = LOGO.measure(logoHeight);
        LOGO.draw(g, (w - size[0]) / 2, Math.max(4, (space - logoHeight) / 2 + 4), logoHeight, 1.0F, 1.0F);
    }

    /** Inset frame in the menu style. */
    public static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, TRACK, x, y, w, h);
    }

    /** Progress bar for work with no known length (e.g. connecting): an accent segment sweeping across the track. */
    public static void busyBar(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, long timeMs) {
        int w = x1 - x0;
        int h = Math.max(8, y1 - y0);
        int y = y0 + (y1 - y0 - h) / 2;
        g.blitSprite(RenderPipelines.GUI_TEXTURED, TRACK, x0, y, w, h);
        int inner = w - 4;
        int segment = inner / 4;
        // Eased back-and-forth sweep, one pass every 1.2 seconds
        double t = (timeMs % 2400L) / 1200.0;
        double pos = t <= 1.0 ? t : 2.0 - t;
        pos = pos * pos * (3 - 2 * pos);
        int start = x0 + 2 + (int) Math.round((inner - segment) * pos);
        g.fill(start, y + 2, start + segment, y + h - 2, 0xFFD946EF);
        g.fill(start, y + 2, start + segment, y + 3, 0x40FFFFFF);
    }

    /** Progress bar in the menu style: inset track, accent fill and a percentage. */
    public static void progressBar(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, float progress) {
        int w = x1 - x0;
        int h = Math.max(8, y1 - y0);
        int y = y0 + (y1 - y0 - h) / 2;
        g.blitSprite(RenderPipelines.GUI_TEXTURED, TRACK, x0, y, w, h);
        int fill = Math.round((w - 4) * Math.max(0, Math.min(1, progress)));
        if (fill > 0) {
            g.fill(x0 + 2, y + 2, x0 + 2 + fill, y + h - 2, 0xFFD946EF);
            g.fill(x0 + 2, y + 2, x0 + 2 + fill, y + 3, 0x40FFFFFF);
        }
        Font font = Minecraft.getInstance().font;
        String percent = Math.round(progress * 100) + "%";
        g.text(font, percent, x0 + (w - font.width(percent)) / 2, y + h + 4, 0xFF8A93A3, true);
    }
}
