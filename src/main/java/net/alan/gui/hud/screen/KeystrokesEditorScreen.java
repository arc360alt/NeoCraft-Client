package net.alan.gui.hud.screen;

import net.alan.gui.util.GuiCompat;
import com.mojang.blaze3d.platform.InputConstants;
import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.module.KeystrokesModule;
import net.alan.gui.hud.module.KeystrokesModule.Slot;
import net.alan.gui.hud.setting.KeyListSetting;
import net.alan.gui.util.McCompat;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Lays out the keystrokes overlay: drag custom keys anywhere on the grid, and give a selected key an
 * alias or a different width. Built-in keys are fixed and only shown for reference.
 */
public class KeystrokesEditorScreen extends Screen {
    private static final int ROW = KeystrokesModule.KEY + KeystrokesModule.GAP;
    private static final int MARGIN_COLS = 4;
    private static final int MARGIN_ROWS = 1;
    private static final int AREA_TOP = 34;
    private static final int PANEL_H = 30;

    private final Screen parent;
    private final KeystrokesModule module;
    private final KeyListSetting keys;
    private KeyListSetting.Entry selected;
    private KeyListSetting.Entry dragging;
    private double dragX, dragY, grabX, grabY;
    private boolean listening;
    private EditBox aliasBox;

    // Grid placement of the current frame
    private float scale;
    private int originX, originY, minCol, minRow, cols, rows;

    public KeystrokesEditorScreen(Screen parent, KeystrokesModule module) {
        super(Component.translatable("sirius_ui.keystrokes.editor"));
        this.parent = parent;
        this.module = module;
        this.keys = module.customKeys();
    }

    @Override
    protected void init() {
        aliasBox = new EditBox(font, 0, 0, 110, 18, Component.translatable("sirius_ui.keystrokes.alias"));
        aliasBox.setMaxLength(16);
        aliasBox.setHint(Component.translatable("sirius_ui.keystrokes.alias_hint"));
        aliasBox.setResponder(text -> {
            if (selected != null) selected.alias = text.trim();
        });
        addRenderableWidget(aliasBox);
        select(selected);
    }

    private void select(KeyListSetting.Entry entry) {
        selected = entry;
        GuiCompat.setVisible(aliasBox, entry != null);
        // Unfocus through the screen: unfocusing only the box leaves the screen thinking it is still
        // focused, and the next click on the box would then not focus it again
        setFocused(null);
        if (entry != null) aliasBox.setValue(entry.alias);
    }

    private int panelY() { return height - 34 - PANEL_H; }

    /** Fits the used part of the grid plus a margin into the area between the header and the panel. */
    private void computeGrid(List<Slot> slots) {
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE, top = Integer.MAX_VALUE, bottom = Integer.MIN_VALUE;
        for (Slot s : slots) {
            lo = Math.min(lo, s.col());
            hi = Math.max(hi, s.col() + s.width());
            top = Math.min(top, s.row());
            bottom = Math.max(bottom, s.row() + 1);
        }
        minCol = lo - MARGIN_COLS;
        minRow = top - MARGIN_ROWS;
        cols = hi - lo + MARGIN_COLS * 2;
        rows = bottom - top + MARGIN_ROWS * 2;
        int areaH = panelY() - 4 - AREA_TOP;
        // Zoom in up to 3x, or out when the layout is taller/wider than the space (large GUI scales)
        scale = Math.max(0.5F, Math.min(3F, Math.min((width - 28) / (float) (cols * KeystrokesModule.COL), areaH / (float) (rows * ROW))));
        originX = Math.round((width - cols * KeystrokesModule.COL * scale) / 2);
        originY = AREA_TOP + Math.round((areaH - rows * ROW * scale) / 2);
    }

    private int cellX(int col) { return originX + Math.round((col - minCol) * KeystrokesModule.COL * scale); }
    private int cellY(int row) { return originY + Math.round((row - minRow) * ROW * scale); }
    private int slotW(int width) { return Math.round((width * KeystrokesModule.COL - KeystrokesModule.GAP) * scale); }
    private int slotH(boolean thin) { return Math.round((thin ? KeystrokesModule.THIN : KeystrokesModule.KEY) * scale); }

    @Override
    public void extractBackground(GuiGraphicsExtractor g/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/) {
        /*? if >=26.4 {*//*int mouseX = g.mouseX(), mouseY = g.mouseY(); float delta = g.partialTicks();*//*?}*/
        UiKit.backdrop(g, width, height, true);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g/*? if <26.4 {*/, int mx, int my, float delta/*?}*/) {
        /*? if >=26.4 {*//*int mx = g.mouseX(), my = g.mouseY(); float delta = g.partialTicks();*//*?}*/
        UiKit.header(g, width, title, mx, my);
        List<Slot> slots = module.slots();
        computeGrid(slots);

        // Grid (lines every full key width)
        g.enableScissor(0, AREA_TOP, width, panelY() - 4);
        int gw = cellX(minCol + cols) - originX, gh = cellY(minRow + rows) - originY;
        for (int c = 0; c <= cols; c += 2) g.fill(cellX(minCol + c), originY, cellX(minCol + c) + 1, originY + gh, 0x14FFFFFF);
        for (int r = 0; r <= rows; r++) g.fill(originX, cellY(minRow + r), originX + gw, cellY(minRow + r) + 1, 0x14FFFFFF);

        for (Slot s : slots) {
            if (s.entry() != null && s.entry() == dragging) continue;
            int x = cellX(s.col()), y = cellY(s.row()), w = slotW(s.width()), h = slotH(s.thin());
            if (s.entry() == null) {
                if (s.visible()) {
                    g.fill(x, y, x + w, y + h, 0x60222830);
                } else {
                    outline(g, x, y, w, h, 0x30FFFFFF);
                }
                label(g, s.label(), x, y, w, h, s.visible() ? UiKit.MUTED : 0x40FFFFFF);
            } else {
                boolean hover = UiKit.inside(mx, my, x, y, w, h);
                boolean isSelected = s.entry() == selected;
                g.fill(x, y, x + w, y + h, isSelected ? 0xE03A4250 : hover ? 0xCC2E3440 : 0xCC1E222A);
                outline(g, x, y, w, h, isSelected ? UiKit.TEXT : 0x30FFFFFF);
                label(g, s.label(), x, y, w, h, UiKit.TEXT);
            }
        }

        if (dragging != null) {
            int[] cell = dropCell();
            int w = slotW(dragging.width), h = slotH(false);
            boolean free = KeystrokesModule.isFree(slots, cell[0], cell[1], dragging.width, dragging);
            outline(g, cellX(cell[0]), cellY(cell[1]), w, h, free ? UiKit.ON : 0xFFE05555);
            int x = (int) (dragX - grabX), y = (int) (dragY - grabY);
            g.fill(x, y, x + w, y + h, 0xE02E3440);
            label(g, dragging.label(), x, y, w, h, UiKit.TEXT);
        }
        g.disableScissor();

        drawPanel(g, mx, my);

        if (listening) {
            g.fill(0, 0, width, height, 0xB0000000);
            UiKit.centered(g, Component.translatable("sirius_ui.client.press_key"), width / 2, height / 2 - 4, UiKit.TEXT);
        }
        super.extractRenderState(g/*? if <26.4 {*/, mx, my, delta/*?}*/);
    }

    private void drawPanel(GuiGraphicsExtractor g, int mx, int my) {
        int y = panelY();
        int px = 14, pw = width - 28;
        UiKit.panel(g, px, y, pw, PANEL_H);
        if (selected == null) {
            Component hint = Component.translatable(keys.get().isEmpty() ? "sirius_ui.keystrokes.empty" : "sirius_ui.keystrokes.hint");
            UiKit.centered(g, hint, width / 2, y + 11, UiKit.MUTED);
        } else {
            int x = px + 8;
            Component name = Component.literal(selected.key() != null ? selected.key().getDisplayName().getString() : selected.keyName);
            g.text(font, name, x, y + 11, UiKit.TEXT, true);
            x += Math.max(70, font.width(name) + 10);
            aliasBox.setRectangle(110, 18, x, y + 6);
            x += 118;
            g.text(font, Component.translatable("sirius_ui.keystrokes.width"), x, y + 11, UiKit.SUBTLE, true);
            x += font.width(Component.translatable("sirius_ui.keystrokes.width")) + 4;
            UiKit.button(g, x, y + 7, 16, 16, Component.literal("-"), mx, my, selected.width > 2);
            UiKit.centered(g, Component.literal(String.valueOf(selected.width / 2.0).replace(".0", "")), x + 28, y + 11, UiKit.TEXT);
            UiKit.button(g, x + 40, y + 7, 16, 16, Component.literal("+"), mx, my, selected.width < 6);
            UiKit.button(g, px + pw - 68, y + 7, 60, 16, Component.translatable("sirius_ui.client.remove"), mx, my, true);
        }

        int bw = 120;
        UiKit.button(g, width / 2 - bw - 4, height - 26, bw, 20,
                Component.translatable(keys.isFull() ? "sirius_ui.client.keys_full" : "sirius_ui.client.add_key"), mx, my, !keys.isFull());
        UiKit.button(g, width / 2 + 4, height - 26, bw, 20, Component.translatable("sirius_ui.client.done"), mx, my, true);
    }

    /** Widths are in half keys, so x position of the "-" button follows the selected name and alias box. */
    private int widthButtonsX() {
        Component name = Component.literal(selected.key() != null ? selected.key().getDisplayName().getString() : selected.keyName);
        int x = 14 + 8 + Math.max(70, font.width(name) + 10) + 118;
        return x + font.width(Component.translatable("sirius_ui.keystrokes.width")) + 4;
    }

    private void outline(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    private void label(GuiGraphicsExtractor g, String text, int x, int y, int w, int h, int color) {
        String fitted = KeystrokesModule.fit(font, text, w);
        g.text(font, fitted, x + (w - font.width(fitted)) / 2, y + (h - 7) / 2, color, false);
    }

    /** The grid cell the dragged key's top-left corner snaps to. */
    private int[] dropCell() {
        double x = dragX - grabX - originX, y = dragY - grabY - originY;
        int col = (int) Math.round(x / (KeystrokesModule.COL * scale)) + minCol;
        int row = (int) Math.round(y / (ROW * scale)) + minRow;
        return new int[]{col, row};
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        if (listening) {
            // Left click cancels; any other mouse button is added
            if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) addKey(InputConstants.Type.MOUSE.getOrCreate(event.button()));
            listening = false;
            ClientSettingsScreen.click();
            return true;
        }
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
        if (UiKit.backHovered(mx, my)) { onClose(); return true; }

        int bw = 120;
        if (UiKit.inside(mx, my, width / 2 - bw - 4, height - 26, bw, 20)) {
            if (!keys.isFull()) { listening = true; ClientSettingsScreen.click(); }
            return true;
        }
        if (UiKit.inside(mx, my, width / 2 + 4, height - 26, bw, 20)) { ClientSettingsScreen.click(); onClose(); return true; }

        if (selected != null && my >= panelY() && my < panelY() + PANEL_H) {
            int y = panelY() + 7;
            int x = widthButtonsX();
            if (UiKit.inside(mx, my, x, y, 16, 16)) { resize(-1); return true; }
            if (UiKit.inside(mx, my, x + 40, y, 16, 16)) { resize(1); return true; }
            if (UiKit.inside(mx, my, width - 14 - 68, y, 60, 16)) {
                keys.remove(selected);
                select(null);
                ClientModules.save();
                ClientSettingsScreen.click();
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        for (Slot s : module.slots()) {
            if (s.entry() == null) continue;
            int x = cellX(s.col()), y = cellY(s.row());
            if (!UiKit.inside(mx, my, x, y, slotW(s.width()), slotH(false))) continue;
            select(s.entry());
            dragging = s.entry();
            grabX = mx - x;
            grabY = my - y;
            dragX = mx;
            dragY = my;
            return true;
        }
        if (my < panelY()) select(null);
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging != null) {
            dragX = event.x();
            dragY = event.y();
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging != null) {
            int[] cell = dropCell();
            if (KeystrokesModule.isFree(module.slots(), cell[0], cell[1], dragging.width, dragging)) {
                dragging.col = cell[0];
                dragging.row = cell[1];
                ClientModules.save();
            }
            dragging = null;
            return true;
        }
        return super.mouseReleased(event);
    }

    /** Grows or shrinks the selected key by half a key, if the new size fits where it is. */
    private void resize(int direction) {
        int width = selected.width + direction;
        if (width < 2 || width > 6) return;
        if (direction > 0 && !KeystrokesModule.isFree(module.slots(), selected.col, selected.row, width, selected)) return;
        selected.width = width;
        ClientModules.save();
        ClientSettingsScreen.click();
    }

    private void addKey(InputConstants.Key key) {
        KeyListSetting.Entry entry = keys.add(key);
        if (entry != null) {
            module.slots(); // gives the new key a spot
            select(entry);
            ClientModules.save();
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (listening) {
            if (event.key() != InputConstants.KEY_ESCAPE) addKey(InputConstants.getKey(event));
            listening = false;
            ClientSettingsScreen.click();
            return true;
        }
        // Enter/Escape in the alias box just finishes editing
        if (aliasBox.isFocused() && (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_ESCAPE)) {
            setFocused(null);
            return true;
        }
        return super.keyPressed(event);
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
