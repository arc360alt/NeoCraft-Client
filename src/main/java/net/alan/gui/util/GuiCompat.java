package net.alan.gui.util;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Keeps the pre-1.21.6 text drawing semantics: shadow on by default, and colors without an
 * alpha channel (e.g. 0xFFFFFF) are drawn opaque instead of invisible.
 */
public final class GuiCompat {
    private GuiCompat() {}

    public static int textColor(int color) {
        return (color & 0xFC000000) == 0 ? color | 0xFF000000 : color;
    }

    public static void drawString(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color) {
        drawString(g, font, text, x, y, color, true);
    }

    public static void drawString(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color, boolean shadow) {
        if (text != null) g.text(font, text, x, y, textColor(color), shadow);
    }

    public static void drawString(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int color) {
        drawString(g, font, text, x, y, color, true);
    }

    public static void drawString(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int color, boolean shadow) {
        if (text != null) g.text(font, text, x, y, textColor(color), shadow);
    }

    public static void drawString(GuiGraphicsExtractor g, Font font, FormattedCharSequence text, int x, int y, int color) {
        drawString(g, font, text, x, y, color, true);
    }

    public static void drawString(GuiGraphicsExtractor g, Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        if (text != null) g.text(font, text, x, y, textColor(color), shadow);
    }

    public static void drawCenteredString(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color) {
        if (text != null) g.centeredText(font, text, x, y, textColor(color));
    }

    public static void drawCenteredString(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int color) {
        if (text != null) g.centeredText(font, text, x, y, textColor(color));
    }

    /** Cuts text to fit {@code maxWidth} pixels, ending it with "..." when shortened. */
    public static String ellipsize(Font font, String text, int maxWidth) {
        if (text == null || font.width(text) <= maxWidth) return text;
        if (maxWidth <= 0) return "";
        String dots = "...";
        return font.plainSubstrByWidth(text, Math.max(0, maxWidth - font.width(dots))) + dots;
    }

    /**
     * Draws text centered in a box, shrinking it to fit the box width (minus padding) so long
     * labels or translations never spill outside a button.
     */
    public static void drawCenteredFitted(GuiGraphicsExtractor g, Font font, Component text,
                                          int boxX, int boxY, int boxW, int boxH, int color) {
        if (text == null) return;
        int textW = font.width(text);
        int maxW = Math.max(1, boxW - 6);
        float scale = textW > maxW ? (float) maxW / textW : 1.0F;
        float drawnW = textW * scale;
        float drawnH = font.lineHeight * scale;
        g.pose().pushMatrix();
        g.pose().translate(boxX + (boxW - drawnW) / 2.0F, boxY + (boxH - drawnH) / 2.0F + scale);
        g.pose().scale(scale, scale);
        g.text(font, text, 0, 0, textColor(color), true);
        g.pose().popMatrix();
    }

    /** Widget visibility (a public field before 26.4, accessors since). */
    public static void setVisible(AbstractWidget widget, boolean visible) {
        //? if >=26.4 {
        /*widget.setVisible(visible);
        *///?} else {
        widget.visible = visible;
        //?}
    }

    public static boolean isVisible(AbstractWidget widget) {
        //? if >=26.4 {
        /*return widget.isVisible();
        *///?} else {
        return widget.visible;
        //?}
    }

    public static MouseButtonEvent mouseEvent(double mouseX, double mouseY, int button) {
        return new MouseButtonEvent(mouseX, mouseY, new MouseButtonInfo(button, 0));
    }

    public static boolean mouseClicked(GuiEventListener listener, double mouseX, double mouseY, int button) {
        return listener.mouseClicked(mouseEvent(mouseX, mouseY, button), false);
    }

    public static boolean mouseReleased(GuiEventListener listener, double mouseX, double mouseY, int button) {
        return listener.mouseReleased(mouseEvent(mouseX, mouseY, button));
    }

    public static boolean mouseDragged(GuiEventListener listener, double mouseX, double mouseY, int button, double dragX, double dragY) {
        return listener.mouseDragged(mouseEvent(mouseX, mouseY, button), dragX, dragY);
    }

    public static boolean keyPressed(GuiEventListener listener, int keyCode, int scanCode, int modifiers) {
        //? if >=26.4 {
        /*return listener.keyPressed(new KeyEvent(keyCode, scanCode, modifiers, false));
        *///?} else {
        return listener.keyPressed(new KeyEvent(keyCode, scanCode, modifiers));
        //?}
    }

    public static boolean charTyped(GuiEventListener listener, char codePoint, int modifiers) {
        return listener.charTyped(new CharacterEvent(codePoint));
    }
}
