package net.alan.gui.hud.screen;

import net.alan.gui.util.GuiCompat;
import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.HudModule;
import net.alan.gui.util.McCompat;
import net.alan.gui.video.VideoConfig;
import net.alan.gui.video.VideoConfigModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The client's module list: turn modules on/off, open their options, or jump to the HUD editor. */
public class ClientSettingsScreen extends Screen {
    private static final int CARD_W = 132;
    private static final int CARD_H = 50;
    private static final int GAP = 6;
    private static final String[] TABS = {"all", "hud", "visual", "utility"};
    private static final String VIDEO = "video";
    private static final int PRESET_W = 190;
    private static final int PRESET_H = 58;

    private final Screen parent;
    private String tab = "all";
    private EditBox search;
    private double scroll;
    private final Map<HudModule, Float> toggleAnim = new HashMap<>();

    public ClientSettingsScreen(Screen parent) {
        super(Component.translatable("sirius_ui.client.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        String previous = search != null ? search.getValue() : "";
        search = new EditBox(font, width - 14 - 140, 34, 140, 18, Component.translatable("sirius_ui.client.search"));
        search.setHint(Component.translatable("sirius_ui.client.search"));
        search.setValue(previous);
        search.setResponder(s -> scroll = 0);
        addRenderableWidget(search);
    }

    private List<HudModule> visibleModules() {
        String query = search != null ? search.getValue().toLowerCase(Locale.ROOT) : "";
        List<HudModule> list = new ArrayList<>();
        for (HudModule m : ClientModules.all()) {
            if (!m.listed()) continue;
            if (!tab.equals("all") && !m.category().name().equalsIgnoreCase(tab)) continue;
            if (!query.isEmpty() && !I18n.get(m.nameKey()).toLowerCase(Locale.ROOT).contains(query)) continue;
            list.add(m);
        }
        return list;
    }

    /** The video section only exists with both Sodium and Sodium Extra installed. */
    private List<String> tabs() {
        List<String> tabs = new ArrayList<>(List.of(TABS));
        if (VideoConfig.available()) tabs.add(VIDEO);
        return tabs;
    }

    /** Category tabs run from the left; the video tab sits on the right, just before the search bar. */
    private int tabX(String t) {
        // On narrow screens it never overlaps the other tabs
        if (t.equals(VIDEO)) return Math.max(14 + TABS.length * 66, width - 14 - 140 - 6 - tabWidth(VIDEO));
        return 14 + List.of(TABS).indexOf(t) * 66;
    }

    private static int tabWidth(String t) { return t.equals(VIDEO) ? 84 : 64; }

    private boolean videoTab() { return tab.equals(VIDEO); }

    private int columns() {
        return Math.max(1, (width - 28 + GAP) / (CARD_W + GAP));
    }

    private int gridLeft() {
        int cols = columns();
        return (width - (cols * CARD_W + (cols - 1) * GAP)) / 2;
    }

    private int gridTop() { return 60; }
    private int gridBottom() { return height - 36; }

    private int contentHeight(int count) {
        int rows = (count + columns() - 1) / columns();
        return rows * (CARD_H + GAP);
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

        for (String t : tabs()) {
            UiKit.tab(g, tabX(t), 34, tabWidth(t), 18, Component.translatable("sirius_ui.client.tab." + t), t.equals(tab), mouseX, mouseY);
        }
        GuiCompat.setVisible(search, !videoTab());

        if (videoTab()) {
            renderVideo(g, mouseX, mouseY);
        } else {
            renderModules(g, mouseX, mouseY);
        }

        int bw = 120;
        UiKit.button(g, width / 2 - bw - 4, height - 26, bw, 20, Component.translatable("sirius_ui.client.edit_hud"), mouseX, mouseY, true);
        UiKit.button(g, width / 2 + 4, height - 26, bw, 20, Component.translatable("sirius_ui.client.done"), mouseX, mouseY, true);

        // Small credits link in the footer corner, out of the way of the main buttons
        Component credits = creditsLabel(mouseX, mouseY);
        g.text(font, credits, creditsX(), height - 20, creditsHovered(mouseX, mouseY) ? UiKit.TEXT : UiKit.MUTED, false);

        super.extractRenderState(g/*? if <26.4 {*/, mouseX, mouseY, delta/*?}*/);
    }

    private void renderModules(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        List<HudModule> modules = visibleModules();
        int maxScroll = Math.max(0, contentHeight(modules.size()) - (gridBottom() - gridTop()));
        scroll = Math.max(0, Math.min(maxScroll, scroll));

        g.enableScissor(0, gridTop(), width, gridBottom());
        int cols = columns();
        for (int i = 0; i < modules.size(); i++) {
            int x = gridLeft() + (i % cols) * (CARD_W + GAP);
            int y = gridTop() + (i / cols) * (CARD_H + GAP) - (int) scroll;
            if (y + CARD_H < gridTop() || y > gridBottom()) continue;
            drawCard(g, modules.get(i), x, y, mouseX, mouseY);
        }
        g.disableScissor();

        if (modules.isEmpty()) {
            UiKit.centered(g, Component.translatable("sirius_ui.client.none"), width / 2, gridTop() + 20, UiKit.MUTED);
        }
    }

    // ---- video configs ----

    private int presetColumns() {
        return Math.max(1, (width - 28 + GAP) / (PRESET_W + GAP));
    }

    private int presetLeft() {
        int cols = presetColumns();
        return (width - (cols * PRESET_W + (cols - 1) * GAP)) / 2;
    }

    /** Space above the cards for the restart notice, when there is one. */
    private int videoTop() {
        return gridTop() + (VideoConfig.restartNeeded() ? 16 : 0);
    }

    /** Card 0 is "Custom" (all the individual settings), then one card per preset. */
    private int[] presetCard(int index) {
        int cols = presetColumns();
        int x = presetLeft() + (index % cols) * (PRESET_W + GAP);
        int y = videoTop() + (index / cols) * (PRESET_H + GAP) - (int) scroll;
        return new int[]{x, y};
    }

    private void renderVideo(GuiGraphicsExtractor g, int mx, int my) {
        List<VideoConfig.Preset> presets = VideoConfig.presets();
        int cards = presets.size() + 1;
        int rows = (cards + presetColumns() - 1) / presetColumns();
        int maxScroll = Math.max(0, rows * (PRESET_H + GAP) - (gridBottom() - videoTop()));
        scroll = Math.max(0, Math.min(maxScroll, scroll));

        if (VideoConfig.restartNeeded()) {
            UiKit.centered(g, Component.translatable("sirius_ui.video.restart"), width / 2, gridTop() + 2, 0xFFFFC857);
        }

        boolean anyActive = false;
        boolean[] active = new boolean[presets.size()];
        for (int i = 0; i < presets.size(); i++) {
            active[i] = VideoConfig.matches(presets.get(i));
            anyActive |= active[i];
        }

        g.enableScissor(0, videoTop(), width, gridBottom());
        for (int i = 0; i < cards; i++) {
            int[] pos = presetCard(i);
            if (pos[1] + PRESET_H < videoTop() || pos[1] > gridBottom()) continue;
            if (i == 0) {
                drawPresetCard(g, pos[0], pos[1], Component.translatable("sirius_ui.video.custom"),
                        Component.translatable("sirius_ui.video.custom.desc"), !anyActive,
                        Component.translatable("sirius_ui.client.options"), mx, my);
            } else {
                VideoConfig.Preset p = presets.get(i - 1);
                drawPresetCard(g, pos[0], pos[1], Component.translatable(p.nameKey()),
                        Component.translatable(p.descriptionKey()), active[i - 1],
                        Component.translatable("sirius_ui.video.apply"), mx, my);
            }
        }
        g.disableScissor();
    }

    private void drawPresetCard(GuiGraphicsExtractor g, int x, int y, Component name, Component description,
                                boolean active, Component button, int mx, int my) {
        boolean hover = UiKit.inside(mx, my, x, y, PRESET_W, PRESET_H) && my >= videoTop() && my < gridBottom();
        UiKit.panel(g, x, y, PRESET_W, PRESET_H);
        if (hover) g.fill(x + 2, y + 2, x + PRESET_W - 2, y + PRESET_H - 2, 0x10FFFFFF);
        if (active) g.fill(x + 2, y + 2, x + 4, y + PRESET_H - 2, UiKit.ON);

        g.text(font, name, x + 9, y + 7, UiKit.TEXT, true);
        if (active) {
            Component tag = Component.translatable("sirius_ui.video.active");
            g.text(font, tag, x + PRESET_W - 9 - font.width(tag), y + 7, UiKit.ON, false);
        }
        List<FormattedCharSequence> lines = font.split(description, PRESET_W - 18);
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            g.text(font, lines.get(i), x + 9, y + 19 + i * 10, UiKit.MUTED, false);
        }
        UiKit.button(g, x + PRESET_W - 58, y + PRESET_H - 20, 50, 16, button, mx, my, true);
    }

    private boolean clickVideo(double mx, double my) {
        if (my < videoTop() || my >= gridBottom()) return false;
        List<VideoConfig.Preset> presets = VideoConfig.presets();
        for (int i = 0; i <= presets.size(); i++) {
            int[] pos = presetCard(i);
            if (!UiKit.inside(mx, my, pos[0], pos[1], PRESET_W, PRESET_H)) continue;
            click();
            if (i == 0) {
                McCompat.setScreen(new ModuleSettingsScreen(this, new VideoConfigModule()));
            } else {
                VideoConfig.apply(presets.get(i - 1));
            }
            return true;
        }
        return false;
    }

    private void drawCard(GuiGraphicsExtractor g, HudModule m, int x, int y, int mx, int my) {
        boolean hover = UiKit.inside(mx, my, x, y, CARD_W, CARD_H) && my >= gridTop() && my < gridBottom();
        UiKit.panel(g, x, y, CARD_W, CARD_H);
        if (hover) g.fill(x + 2, y + 2, x + CARD_W - 2, y + CARD_H - 2, 0x10FFFFFF);
        if (m.isEnabled()) g.fill(x + 2, y + 2, x + 4, y + CARD_H - 2, UiKit.accent());

        Component name = Component.translatable(m.nameKey());
        g.text(font, name, x + 9, y + 7, UiKit.TEXT, true);
        Component unavailable = m.unavailableReason();
        Component cat = unavailable != null ? unavailable
                : Component.translatable("sirius_ui.client.tab." + m.category().name().toLowerCase(Locale.ROOT));
        g.text(font, cat, x + 9, y + 18, unavailable != null ? 0xFFFF8080 : UiKit.MUTED, false);

        float target = m.isEnabled() ? 1 : 0;
        float anim = toggleAnim.getOrDefault(m, target);
        anim += (target - anim) * 0.35F;
        toggleAnim.put(m, anim);
        UiKit.toggle(g, x + 9, y + CARD_H - 18, m.isEnabled(), anim);
        if (unavailable != null) g.fill(x + 2, y + 2, x + CARD_W - 2, y + CARD_H - 2, 0x80111318);

        if (!m.settings().isEmpty()) {
            UiKit.button(g, x + CARD_W - 58, y + CARD_H - 21, 50, 16, Component.translatable("sirius_ui.client.options"), mx, my, true);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
            if (UiKit.backHovered(mx, my)) { onClose(); return true; }
            for (String t : tabs()) {
                if (UiKit.inside(mx, my, tabX(t), 34, tabWidth(t), 18)) { tab = t; scroll = 0; click(); return true; }
            }
            int bw = 120;
            if (UiKit.inside(mx, my, width / 2 - bw - 4, height - 26, bw, 20)) {
                click();
                McCompat.setScreen(new HudEditorScreen(this));
                return true;
            }
            if (UiKit.inside(mx, my, width / 2 + 4, height - 26, bw, 20)) { click(); onClose(); return true; }
            if (creditsHovered(mx, my)) {
                click();
                McCompat.setScreen(new CreditsScreen(this));
                return true;
            }
            if (videoTab()) return clickVideo(mx, my) || super.mouseClicked(event, doubleClick);
        }
        if (videoTab()) return super.mouseClicked(event, doubleClick);
        if (my >= gridTop() && my < gridBottom()) {
            List<HudModule> modules = visibleModules();
            int cols = columns();
            for (int i = 0; i < modules.size(); i++) {
                int x = gridLeft() + (i % cols) * (CARD_W + GAP);
                int y = gridTop() + (i / cols) * (CARD_H + GAP) - (int) scroll;
                if (!UiKit.inside(mx, my, x, y, CARD_W, CARD_H)) continue;
                HudModule m = modules.get(i);
                boolean optionsButton = !m.settings().isEmpty() && UiKit.inside(mx, my, x + CARD_W - 58, y + CARD_H - 21, 50, 16);
                if (optionsButton || event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT) {
                    if (!m.settings().isEmpty()) {
                        click();
                        McCompat.setScreen(new ModuleSettingsScreen(this, m));
                    }
                } else if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT
                        && m.unavailableReason() == null) {
                    m.setEnabled(!m.isEnabled());
                    ClientModules.save();
                    click();
                }
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= scrollY * 20;
        return true;
    }

    private Component creditsLabel(double mx, double my) {
        Component label = Component.translatable("sirius_ui.credits.link");
        return creditsHovered(mx, my) ? label.copy().withStyle(net.minecraft.ChatFormatting.UNDERLINE) : label;
    }

    private int creditsX() {
        return width - 10 - font.width(Component.translatable("sirius_ui.credits.link"));
    }

    private boolean creditsHovered(double mx, double my) {
        return UiKit.inside(mx, my, creditsX() - 2, height - 23, font.width(Component.translatable("sirius_ui.credits.link")) + 4, 14);
    }

    public static void click() {
        net.minecraft.client.Minecraft.getInstance().getSoundManager().play(
                net.alan.gui.util.McCompat.uiSound(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Override
    public void onClose() {
        ClientModules.save();
        McCompat.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
