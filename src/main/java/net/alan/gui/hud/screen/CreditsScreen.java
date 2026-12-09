package net.alan.gui.hud.screen;

import net.alan.gui.Main;
import net.alan.gui.util.McCompat;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.net.URI;
import java.util.List;

/**
 * Credits for NeoCraft UI. NeoCraft is a fork of SIRIUS Ui by AlanHT520, released under the
 * HaoTianA License 1.0, which requires his name and copyright to be kept: do not remove them from here.
 */
public class CreditsScreen extends Screen {
    public static final String ORIGINAL_AUTHOR_URL = "https://github.com/" + Main.AUTHOR;
    public static final String FORK_AUTHOR = "NyxJS";
    public static final String ORIGINAL_SOURCE_URL = "https://github.com/AlanHT520/SIRIUS-Ui-Mod";

    private static final int BUTTON_W = 160;
    private static final int BUTTON_H = 20;

    private final Screen parent;
    private int authorButtonY;
    private int sourceButtonY;

    public CreditsScreen(Screen parent) {
        super(Component.translatable("sirius_ui.credits.title"));
        this.parent = parent;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/) {
        /*? if >=26.4 {*//*int mouseX = g.mouseX(), mouseY = g.mouseY(); float delta = g.partialTicks();*//*?}*/
        UiKit.backdrop(g, width, height, true);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/) {
        /*? if >=26.4 {*//*int mouseX = g.mouseX(), mouseY = g.mouseY(); float delta = g.partialTicks();*//*?}*/
        UiKit.header(g, width, title, mouseX, mouseY);
        int cx = width / 2;
        int panelW = Math.min(300, width - 20);
        int textW = panelW - 24;
        int y = UiKit.HEADER_HEIGHT + 16;

        UiKit.centered(g, Component.translatable("sirius_ui.credits.original"), cx, y, UiKit.SUBTLE);
        y += 14;
        UiKit.centered(g, Component.literal(Main.AUTHOR), cx, y, UiKit.accent());
        y += 12;
        UiKit.centered(g, Component.translatable("sirius_ui.credits.copyright", Main.AUTHOR), cx, y, UiKit.TEXT);
        y += 18;
        UiKit.centered(g, Component.translatable("sirius_ui.credits.fork_by"), cx, y, UiKit.SUBTLE);
        y += 12;
        UiKit.centered(g, Component.literal(FORK_AUTHOR), cx, y, UiKit.accent());
        y += 20;

        for (FormattedCharSequence line : wrap(Component.translatable("sirius_ui.credits.fork_note"), textW)) {
            g.text(font, line, cx - font.width(line) / 2, y, UiKit.TEXT, true);
            y += 10;
        }
        y += 6;
        for (FormattedCharSequence line : wrap(Component.translatable("sirius_ui.credits.license"), textW)) {
            g.text(font, line, cx - font.width(line) / 2, y, UiKit.MUTED, false);
            y += 10;
        }
        y += 12;

        authorButtonY = y;
        UiKit.button(g, cx - BUTTON_W / 2, authorButtonY, BUTTON_W, BUTTON_H, Component.translatable("sirius_ui.credits.author_page"), mouseX, mouseY, true);
        sourceButtonY = y + BUTTON_H + 4;
        UiKit.button(g, cx - BUTTON_W / 2, sourceButtonY, BUTTON_W, BUTTON_H, Component.translatable("sirius_ui.credits.original_source"), mouseX, mouseY, true);

        UiKit.button(g, cx - 60, height - 26, 120, 20, Component.translatable("sirius_ui.client.done"), mouseX, mouseY, true);
        super.extractRenderState(g/*? if <26.4 {*/, mouseX, mouseY, delta/*?}*/);
    }

    private List<FormattedCharSequence> wrap(Component text, int w) {
        return font.split(text, w);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
        double mx = event.x(), my = event.y();
        int cx = width / 2;
        if (UiKit.backHovered(mx, my) || UiKit.inside(mx, my, cx - 60, height - 26, 120, 20)) {
            ClientSettingsScreen.click();
            onClose();
            return true;
        }
        if (UiKit.inside(mx, my, cx - BUTTON_W / 2, authorButtonY, BUTTON_W, BUTTON_H)) {
            ClientSettingsScreen.click();
            ConfirmLinkScreen.confirmLinkNow(this, URI.create(ORIGINAL_AUTHOR_URL));
            return true;
        }
        if (UiKit.inside(mx, my, cx - BUTTON_W / 2, sourceButtonY, BUTTON_W, BUTTON_H)) {
            ClientSettingsScreen.click();
            ConfirmLinkScreen.confirmLinkNow(this, URI.create(ORIGINAL_SOURCE_URL));
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void onClose() {
        McCompat.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
