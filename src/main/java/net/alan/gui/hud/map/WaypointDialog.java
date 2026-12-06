package net.alan.gui.hud.map;

import net.alan.gui.hud.screen.ClientSettingsScreen;
import net.alan.gui.hud.screen.UiKit;
import net.alan.gui.hud.waypoint.Waypoint;
import net.alan.gui.hud.waypoint.WaypointStore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * The window for a new (or clicked) waypoint on the world map: name, coordinates, colour and whether
 * it shows in the world, with Done / Cancel (and Delete for an existing waypoint).
 */
final class WaypointDialog {
    private static final int W = 240;
    private static final int H = 186;
    private static final int SWATCH = 16;
    private static final int ERROR = 0xFFFF5555;

    private final WorldMapScreen screen;
    /** The waypoint being edited, or null for a new one. */
    private final Waypoint editing;
    private final String dimension;

    // Values, kept here so they survive the boxes being recreated on resize
    private String name;
    private String xs, ys, zs;
    private int color;
    private boolean visible;

    private EditBox nameBox, xBox, yBox, zBox;

    WaypointDialog(WorldMapScreen screen, int x, int y, int z, String dimension) {
        this.screen = screen;
        this.editing = null;
        this.dimension = dimension;
        this.name = WaypointStore.nextName();
        this.xs = String.valueOf(x);
        this.ys = String.valueOf(y);
        this.zs = String.valueOf(z);
        this.color = WaypointStore.nextColor();
        this.visible = true;
    }

    WaypointDialog(WorldMapScreen screen, Waypoint existing) {
        this.screen = screen;
        this.editing = existing;
        this.dimension = existing.dimension;
        this.name = existing.name;
        this.xs = String.valueOf(existing.x);
        this.ys = String.valueOf(existing.y);
        this.zs = String.valueOf(existing.z);
        this.color = existing.color;
        this.visible = existing.visible;
    }

    private int left() { return (screen.screenWidth() - W) / 2; }
    private int top() { return (screen.screenHeight() - H) / 2; }
    private int coordW() { return (W - 20 - 12) / 3; }
    private int buttonW() { return (W - 20 - 8) / 3; }

    /** (Re)creates the text boxes, e.g. after the window is resized. */
    void createWidgets() {
        if (nameBox != null) {
            saveValues();
            removeWidgets();
        }
        Font font = Minecraft.getInstance().font;
        int x = left() + 10, y = top();
        nameBox = box(font, x, y + 36, W - 20, name, 64, "sirius_ui.world_map.name");
        int cw = coordW();
        xBox = box(font, x, y + 72, cw, xs, 9, "X");
        yBox = box(font, x + cw + 6, y + 72, cw, ys, 5, "Y");
        zBox = box(font, x + 2 * (cw + 6), y + 72, cw, zs, 9, "Z");
        screen.focus(nameBox);
        nameBox.setFocused(true);
    }

    private EditBox box(Font font, int x, int y, int w, String value, int max, String hint) {
        EditBox box = new EditBox(font, x, y, w, 16, Component.translatable(hint));
        box.setMaxLength(max);
        box.setValue(value);
        // Back to normal text colour once edited after an error
        box.setResponder(s -> box.setTextColor(0xFFE0E0E0));
        return screen.add(box);
    }

    private void saveValues() {
        name = nameBox.getValue();
        xs = xBox.getValue();
        ys = yBox.getValue();
        zs = zBox.getValue();
    }

    void removeWidgets() {
        for (EditBox b : new EditBox[]{nameBox, xBox, yBox, zBox}) if (b != null) screen.remove(b);
    }

    void render(GuiGraphicsExtractor g, int mx, int my) {
        Font font = Minecraft.getInstance().font;
        g.fill(0, 0, screen.screenWidth(), screen.screenHeight(), 0x88000000);
        int x = left(), y = top();
        UiKit.panel(g, x, y, W, H);
        UiKit.centered(g, Component.translatable(editing == null ? "sirius_ui.world_map.new_waypoint" : "sirius_ui.world_map.edit_waypoint"),
                x + W / 2, y + 10, UiKit.TEXT);

        g.text(font, Component.translatable("sirius_ui.world_map.name"), x + 10, y + 26, UiKit.SUBTLE, false);
        int cw = coordW();
        g.text(font, "X", x + 10, y + 62, UiKit.SUBTLE, false);
        g.text(font, "Y", x + 10 + cw + 6, y + 62, UiKit.SUBTLE, false);
        g.text(font, "Z", x + 10 + 2 * (cw + 6), y + 62, UiKit.SUBTLE, false);

        // Colour swatches
        g.text(font, Component.translatable("sirius_ui.world_map.color"), x + 10, y + 96, UiKit.SUBTLE, false);
        for (int i = 0; i < Waypoint.COLORS.length; i++) {
            int sx = swatchX(i), sy = y + 106;
            boolean selected = Waypoint.COLORS[i] == color;
            boolean hover = UiKit.inside(mx, my, sx, sy, SWATCH, SWATCH);
            g.fill(sx - 1, sy - 1, sx + SWATCH + 1, sy + SWATCH + 1, selected ? 0xFFFFFFFF : hover ? 0xFF8A93A3 : 0xFF000000);
            g.fill(sx, sy, sx + SWATCH, sy + SWATCH, Waypoint.COLORS[i]);
        }

        // Show in world
        g.text(font, Component.translatable("sirius_ui.world_map.show_in_world"), x + 10, y + 136, UiKit.TEXT, false);
        UiKit.toggle(g, x + W - 34, y + 134, visible, visible ? 1 : 0);

        int by = y + H - 28, bw = buttonW();
        UiKit.button(g, x + 10, by, bw, 18, Component.translatable("gui.cancel"), mx, my, true);
        if (editing != null) {
            UiKit.button(g, x + 14 + bw, by, bw, 18, Component.translatable("sirius_ui.world_map.delete"), mx, my, true);
        }
        UiKit.button(g, x + W - 10 - bw, by, bw, 18, Component.translatable("gui.done"), mx, my, true);
    }

    private int swatchX(int i) {
        return left() + 10 + i * (SWATCH + 6);
    }

    /** Returns true when the click was handled here (not by a text box). */
    boolean mouseClicked(double mx, double my) {
        int x = left(), y = top();
        for (int i = 0; i < Waypoint.COLORS.length; i++) {
            if (UiKit.inside(mx, my, swatchX(i), y + 106, SWATCH, SWATCH)) {
                color = Waypoint.COLORS[i];
                ClientSettingsScreen.click();
                return true;
            }
        }
        if (UiKit.inside(mx, my, x + W - 34, y + 134, 24, 12) || UiKit.inside(mx, my, x + 10, y + 132, W - 50, 14)) {
            visible = !visible;
            ClientSettingsScreen.click();
            return true;
        }
        int by = y + H - 28, bw = buttonW();
        if (UiKit.inside(mx, my, x + 10, by, bw, 18)) {
            ClientSettingsScreen.click();
            screen.closeDialog();
            return true;
        }
        if (editing != null && UiKit.inside(mx, my, x + 14 + bw, by, bw, 18)) {
            ClientSettingsScreen.click();
            WaypointStore.remove(editing);
            screen.closeDialog();
            return true;
        }
        if (UiKit.inside(mx, my, x + W - 10 - bw, by, bw, 18)) {
            ClientSettingsScreen.click();
            done();
            return true;
        }
        // Clicks elsewhere on the panel don't fall through to the map
        return !UiKit.inside(mx, my, x, y, W, H) ? false : !onBox(mx, my);
    }

    private boolean onBox(double mx, double my) {
        for (EditBox b : new EditBox[]{nameBox, xBox, yBox, zBox}) {
            if (b != null && UiKit.inside(mx, my, b.getX(), b.getY(), b.getWidth(), b.getHeight())) return true;
        }
        return false;
    }

    /** Saves the waypoint, unless a coordinate isn't a whole number (that box turns red). */
    void done() {
        saveValues();
        Integer x = parse(xBox), y = parse(yBox), z = parse(zBox);
        if (x == null || y == null || z == null) return;
        String finalName = name.isBlank() ? WaypointStore.nextName() : name.trim();
        if (editing != null) {
            editing.name = finalName;
            editing.x = x;
            editing.y = y;
            editing.z = z;
            editing.color = color;
            editing.visible = visible;
            WaypointStore.save();
        } else {
            Waypoint w = new Waypoint(finalName, x, y, z, dimension, color);
            w.visible = visible;
            WaypointStore.add(w);
        }
        screen.closeDialog();
    }

    private static Integer parse(EditBox box) {
        try {
            return Integer.parseInt(box.getValue().trim());
        } catch (NumberFormatException e) {
            box.setTextColor(ERROR);
            return null;
        }
    }
}
