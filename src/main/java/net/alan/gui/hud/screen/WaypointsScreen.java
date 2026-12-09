package net.alan.gui.hud.screen;

import net.alan.gui.util.GuiCompat;
import com.mojang.blaze3d.platform.InputConstants;
import net.alan.gui.hud.module.WaypointsModule;
import net.alan.gui.hud.waypoint.Waypoint;
import net.alan.gui.hud.waypoint.WaypointStore;
import net.alan.gui.util.McCompat;
import net.alan.gui.widget.ListIcons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Lists the current world's waypoints: rename, recolour, show/hide, delete, and add one where you stand. */
public class WaypointsScreen extends Screen {
    private static final int ROW_H = 26;

    private final Screen parent;
    private double scroll;
    private EditBox nameBox;
    private Waypoint renaming;
    private Waypoint pendingDelete;
    private long pendingDeleteAt;

    public WaypointsScreen(Screen parent) {
        super(Component.translatable("sirius_ui.waypoints.title"));
        this.parent = parent;
    }

    private int panelW() { return Math.min(380, width - 28); }
    private int panelX() { return (width - panelW()) / 2; }
    private int listTop() { return 64; }
    private int listBottom() { return height - 36; }
    private int rowY(int i) { return listTop() + 4 + i * ROW_H - (int) scroll; }
    private int right() { return panelX() + panelW() - 8; }

    @Override
    protected void init() {
        nameBox = new EditBox(font, 0, 0, 150, 14, Component.translatable("sirius_ui.waypoints.name"));
        nameBox.setMaxLength(32);
        GuiCompat.setVisible(nameBox, false);
        addRenderableWidget(nameBox);
        if (renaming != null) startRename(renaming);
    }

    /** Waypoints sorted by distance; other dimensions after this one. */
    private List<Waypoint> rows() {
        List<Waypoint> list = new ArrayList<>(WaypointStore.all());
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return list;
        String dim = mc.level.dimension().identifier().toString();
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        list.sort(Comparator.<Waypoint>comparingInt(w -> w.dimension.equals(dim) ? 0 : 1)
                .thenComparingDouble(w -> w.distanceSq(px, py, pz)));
        return list;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/) {
        /*? if >=26.4 {*//*int mouseX = g.mouseX(), mouseY = g.mouseY(); float delta = g.partialTicks();*//*?}*/
        UiKit.backdrop(g, width, height, true);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g/*? if <26.4 {*/, int mx, int my, float delta/*?}*/) {
        /*? if >=26.4 {*//*int mx = g.mouseX(), my = g.mouseY(); float delta = g.partialTicks();*//*?}*/
        UiKit.header(g, width, title, mx, my);
        Minecraft mc = Minecraft.getInstance();
        boolean inWorld = mc.player != null && mc.level != null;

        UiKit.button(g, panelX(), 36, 120, 20, Component.translatable("sirius_ui.waypoints.add_here"), mx, my, inWorld);
        String keyHint = WaypointsModule.addKey != null && !WaypointsModule.addKey.isUnbound()
                ? Component.translatable("sirius_ui.waypoints.key_hint", WaypointsModule.addKey.getTranslatedKeyMessage()).getString() : "";
        g.text(font, keyHint, panelX() + 128, 42, UiKit.MUTED, true);

        List<Waypoint> rows = rows();
        int contentH = rows.size() * ROW_H + 8;
        int viewH = listBottom() - listTop();
        scroll = Math.max(0, Math.min(Math.max(0, contentH - viewH), scroll));
        UiKit.panel(g, panelX(), listTop(), panelW(), Math.max(40, Math.min(contentH, viewH)));

        if (!inWorld) {
            UiKit.centered(g, Component.translatable("sirius_ui.waypoints.no_world"), width / 2, listTop() + 16, UiKit.SUBTLE);
        } else if (rows.isEmpty()) {
            UiKit.centered(g, Component.translatable("sirius_ui.waypoints.empty"), width / 2, listTop() + 16, UiKit.SUBTLE);
        }

        if (pendingDelete != null && System.currentTimeMillis() - pendingDeleteAt > 3000) pendingDelete = null;
        GuiCompat.setVisible(nameBox, false);

        g.enableScissor(panelX(), listTop() + 2, panelX() + panelW(), listBottom() - 2);
        String dim = inWorld ? mc.level.dimension().identifier().toString() : "";
        for (int i = 0; i < rows.size(); i++) {
            Waypoint w = rows.get(i);
            int y = rowY(i);
            if (y + ROW_H < listTop() || y > listBottom()) continue;
            int x = panelX() + 8;
            if (i > 0) g.fill(panelX() + 8, y - 2, right(), y - 1, 0x18FFFFFF);
            boolean here = w.dimension.equals(dim);

            // Colour swatch (click to change)
            g.fill(x, y + 5, x + 12, y + 17, 0xFF000000);
            g.fill(x + 1, y + 6, x + 11, y + 16, w.color);

            int textX = x + 18;
            if (w == renaming) {
                GuiCompat.setVisible(nameBox, true);
                nameBox.setRectangle(Math.min(160, right() - 70 - textX), 12, textX, y + 1);
            } else {
                int nameColor = here ? UiKit.TEXT : UiKit.SUBTLE;
                g.text(font, fit(w.name, right() - 80 - textX), textX, y + 3, nameColor, true);
            }
            String info = w.x + ", " + w.y + ", " + w.z + "  ·  " + dimensionName(w.dimension);
            if (here && mc.player != null) {
                info += "  ·  " + Math.round(Math.sqrt(w.distanceSq(mc.player.getX(), mc.player.getY(), mc.player.getZ()))) + " m";
            }
            g.text(font, fit(info, right() - 80 - textX), textX, y + 14, UiKit.MUTED, true);

            // Show/hide switch and delete button
            UiKit.toggle(g, right() - 52, y + 6, w.visible, w.visible ? 1 : 0);
            boolean confirm = w == pendingDelete;
            int bx = right() - 20;
            UiKit.button(g, bx, y + 3, 20, 18, Component.empty(), mx, my, true);
            ListIcons.draw(g, confirm ? "check" : "cross", bx, y + 3, 20, 18, confirm ? 0xFFFF5555 : UiKit.TEXT, true);
            if (confirm && UiKit.inside(mx, my, bx, y + 3, 20, 18)) {
                g.setTooltipForNextFrame(Component.translatable("sirius_ui.waypoints.confirm_delete"), mx, my);
            }
        }
        g.disableScissor();

        UiKit.button(g, width / 2 - 50, height - 26, 100, 20, Component.translatable("sirius_ui.client.done"), mx, my, true);
        super.extractRenderState(g/*? if <26.4 {*/, mx, my, delta/*?}*/);
    }

    private String fit(String text, int maxWidth) {
        return net.alan.gui.util.GuiCompat.ellipsize(font, text, Math.max(20, maxWidth));
    }

    private static String dimensionName(String id) {
        return switch (id) {
            case "minecraft:overworld" -> "Overworld";
            case "minecraft:the_nether" -> "Nether";
            case "minecraft:the_end" -> "End";
            default -> {
                String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
                path = path.replace('_', ' ');
                yield path.isEmpty() ? id : Character.toUpperCase(path.charAt(0)) + path.substring(1);
            }
        };
    }

    private void startRename(Waypoint w) {
        renaming = w;
        nameBox.setValue(w.name);
        GuiCompat.setVisible(nameBox, true);
        setFocused(nameBox);
        nameBox.setFocused(true);
    }

    private void finishRename() {
        if (renaming != null) {
            String name = nameBox.getValue().trim();
            if (!name.isEmpty()) renaming.name = name;
            WaypointStore.save();
        }
        renaming = null;
        GuiCompat.setVisible(nameBox, false);
        nameBox.setFocused(false);
        setFocused(null);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        if (renaming != null && nameBox.isMouseOver(mx, my)) return super.mouseClicked(event, doubleClick);
        if (renaming != null) finishRename();
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
        if (UiKit.backHovered(mx, my) || UiKit.inside(mx, my, width / 2 - 50, height - 26, 100, 20)) {
            ClientSettingsScreen.click();
            onClose();
            return true;
        }
        if (UiKit.inside(mx, my, panelX(), 36, 120, 20) && Minecraft.getInstance().player != null) {
            ClientSettingsScreen.click();
            WaypointsModule.addHere();
            return true;
        }
        if (my < listTop() || my >= listBottom()) return super.mouseClicked(event, doubleClick);

        List<Waypoint> rows = rows();
        for (int i = 0; i < rows.size(); i++) {
            int y = rowY(i);
            if (my < y || my >= y + ROW_H - 2) continue;
            Waypoint w = rows.get(i);
            int x = panelX() + 8;
            if (UiKit.inside(mx, my, x, y + 5, 12, 12)) {
                w.cycleColor(1);
                WaypointStore.save();
                ClientSettingsScreen.click();
            } else if (UiKit.inside(mx, my, right() - 52, y + 4, 26, 16)) {
                w.visible = !w.visible;
                WaypointStore.save();
                ClientSettingsScreen.click();
            } else if (UiKit.inside(mx, my, right() - 20, y + 3, 20, 18)) {
                ClientSettingsScreen.click();
                if (pendingDelete == w) {
                    WaypointStore.remove(w);
                    pendingDelete = null;
                } else {
                    pendingDelete = w;
                    pendingDeleteAt = System.currentTimeMillis();
                }
            } else if (mx >= x + 18 && mx < right() - 60) {
                startRename(w);
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (renaming != null) {
            if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER) {
                finishRename();
                return true;
            }
            if (event.key() == InputConstants.KEY_ESCAPE) {
                renaming = null;
                GuiCompat.setVisible(nameBox, false);
                setFocused(null);
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (renaming != null) finishRename();
        scroll -= scrollY * 20;
        return true;
    }

    @Override
    public void onClose() {
        if (renaming != null) finishRename();
        McCompat.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
