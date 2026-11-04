package net.alan.gui.hud.screen;

import net.alan.gui.util.GuiCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.alan.gui.theme.Theme;

/** Drawing helpers so the client screens match the rest of SIRIUS Ui (same sprites and colours). */
public final class UiKit {
    public static final int TEXT = 0xFFE0E4EA;
    public static final int MUTED = 0xFF6B7380;
    public static final int SUBTLE = 0xFF8A93A3;
    /** The theme's accent colour (highlights, selected and enabled markers). */
    public static int accent() { return net.alan.gui.theme.Theme.accent(); }

    public static final int ON = 0xFF4CC86E;
    public static final int OFF = 0xFF2A2E36;
    public static final int HEADER_HEIGHT = 28;

    private static final Identifier BACK = sprite("buttons/options/back");
    private static final Identifier BACK_HOVER = sprite("buttons/options/back_highlighted");
    private static final Identifier BUTTON = sprite("buttons/default_button");
    private static final Identifier BUTTON_HOVER = sprite("buttons/default_button_highlighted");
    private static final Identifier BUTTON_DISABLED = sprite("buttons/default_button_disabled");
    private static final Identifier TAB = sprite("buttons/select/game_button");
    private static final Identifier TAB_HOVER = sprite("buttons/select/game_button_highlighted");
    private static final Identifier TAB_SELECTED = sprite("buttons/select/game_button_selected");
    private static final Identifier SLIDER = sprite("buttons/options/sliders/slider");
    private static final Identifier SLIDER_HOVER = sprite("buttons/options/sliders/slider_highlighted");
    private static final Identifier SLIDER_FILLED = sprite("buttons/options/sliders/slider_filled");
    private static final Identifier HANDLE = sprite("buttons/options/sliders/slider_handle");
    private static final Identifier HANDLE_HOVER = sprite("buttons/options/sliders/slider_handle_highlighted");
    private static final Identifier PANEL = sprite("container/panel");
    private static final Identifier INSET = sprite("container/slot");

    private UiKit() {}

    public static Identifier sprite(String path) {
        return Identifier.fromNamespaceAndPath("sirius_ui", path);
    }

    public static Font font() {
        return Minecraft.getInstance().font;
    }

    public static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    /** Dark backdrop with header and footer bars, like the JSON menus. */
    public static void backdrop(GuiGraphicsExtractor g, int w, int h, boolean footer) {
        g.fill(0, 0, w, h, Theme.remap(0xDD0E1014));
        g.fill(0, 0, w, HEADER_HEIGHT, Theme.remap(0xEE111318));
        g.fill(0, HEADER_HEIGHT, w, HEADER_HEIGHT + 1, 0x18222830);
        if (footer) {
            g.fill(0, h - 32, w, h - 31, 0x18222830);
            g.fill(0, h - 31, w, h, Theme.remap(0xEE111318));
        }
    }

    /** Back button and centred title; returns true if the back button is hovered. */
    public static boolean header(GuiGraphicsExtractor g, int w, Component title, int mx, int my) {
        boolean hover = inside(mx, my, 4, 4, 20, 20);
        g.blitSprite(RenderPipelines.GUI_TEXTURED, hover ? BACK_HOVER : BACK, 4, 4, 20, 20);
        g.text(font(), title, (w - font().width(title)) / 2, 10, TEXT, true);
        return hover;
    }

    public static boolean backHovered(double mx, double my) {
        return inside(mx, my, 4, 4, 20, 20);
    }

    public static void button(GuiGraphicsExtractor g, int x, int y, int w, int h, Component text, int mx, int my, boolean enabled) {
        boolean hover = enabled && inside(mx, my, x, y, w, h);
        g.blitSprite(RenderPipelines.GUI_TEXTURED, !enabled ? BUTTON_DISABLED : hover ? BUTTON_HOVER : BUTTON, x, y, w, h);
        GuiCompat.drawCenteredFitted(g, font(), text, x, y, w, h, enabled ? TEXT : MUTED);
    }

    public static void tab(GuiGraphicsExtractor g, int x, int y, int w, int h, Component text, boolean selected, int mx, int my) {
        boolean hover = inside(mx, my, x, y, w, h);
        g.blitSprite(RenderPipelines.GUI_TEXTURED, selected ? TAB_SELECTED : hover ? TAB_HOVER : TAB, x, y, w, h);
        GuiCompat.drawCenteredFitted(g, font(), text, x, y, w, h, selected || hover ? 0xFFFFFFFF : 0xFFAAAAAA);
    }

    public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, PANEL, x, y, w, h);
    }

    public static void inset(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, INSET, x, y, w, h);
    }

    /** On/off switch, 24x12. */
    public static void toggle(GuiGraphicsExtractor g, int x, int y, boolean on, float anim) {
        g.fill(x, y, x + 24, y + 12, 0xFF000000);
        int track = net.minecraft.util.ARGB.srgbLerp(anim, Theme.remap(OFF), accentOn());
        g.fill(x + 1, y + 1, x + 23, y + 11, track);
        int knobX = x + 2 + Math.round(anim * 12);
        g.fill(knobX, y + 2, knobX + 8, y + 10, 0xFFE0E4EA);
    }

    /** Slider using the options-menu slider sprites. */
    public static void slider(GuiGraphicsExtractor g, int x, int y, int w, int h, double progress, int mx, int my) {
        boolean hover = inside(mx, my, x, y, w, h);
        g.blitSprite(RenderPipelines.GUI_TEXTURED, hover ? SLIDER_HOVER : SLIDER, x, y, w, h);
        int fill = (int) Math.round((w - 8) * progress);
        if (fill > 0) g.blitSprite(RenderPipelines.GUI_TEXTURED, SLIDER_FILLED, x, y, fill + 4, h);
        g.blitSprite(RenderPipelines.GUI_TEXTURED, hover ? HANDLE_HOVER : HANDLE, x + fill, y, 8, h);
    }

    /** Switch colour when on: green with the default theme, otherwise the theme accent. */
    public static int accentOn() {
        return Theme.accent() == Theme.DEFAULT_ACCENT ? ON : Theme.accent();
    }

    public static void centered(GuiGraphicsExtractor g, Component text, int cx, int y, int color) {
        g.text(font(), text, cx - font().width(text) / 2, y, color, true);
    }
}
