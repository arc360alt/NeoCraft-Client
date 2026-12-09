package net.alan.gui.hud.screen;

import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.VanillaElementModule;
import net.alan.gui.util.McCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Drag HUD modules (and vanilla HUD parts) around. Snaps to screen edges, the centre lines and other
 * elements; scroll to resize, right-click for options. Ctrl-click (or drag a box over empty space) to
 * select several elements, then drag any of them to move the whole group.
 */
public class HudEditorScreen extends Screen {
    private static final int SNAP = 4;

    private final Screen parent;
    private HudModule dragging;
    private int grabX;
    private int grabY;
    private final Set<HudModule> selected = new LinkedHashSet<>();
    // Bounds of every dragged element, and of the whole group, when the drag started
    private final Map<HudModule, int[]> dragStart = new HashMap<>();
    private int[] groupStart;
    // Box selection over empty space
    private boolean boxSelecting;
    private boolean boxAdds;
    private final Set<HudModule> boxBase = new LinkedHashSet<>();
    private double boxX0, boxY0, boxX1, boxY1;
    private Integer guideX;
    private Integer guideY;

    public HudEditorScreen(Screen parent) {
        super(Component.translatable("sirius_ui.client.edit_hud"));
        this.parent = parent;
    }

    private List<HudModule> editable() {
        List<HudModule> list = new ArrayList<>();
        for (HudModule m : ClientModules.all()) {
            if (m.hasHud() && m.isEnabled()) list.add(m);
        }
        return list;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/) {
        /*? if >=26.4 {*//*int mouseX = g.mouseX(), mouseY = g.mouseY(); float delta = g.partialTicks();*//*?}*/
        if (Minecraft.getInstance().level == null) {
            g.fill(0, 0, width, height, 0xFF0E1014);
            for (int x = 0; x < width; x += 20) g.fill(x, 0, x + 1, height, 0x0CFFFFFF);
            for (int y = 0; y < height; y += 20) g.fill(0, y, width, y + 1, 0x0CFFFFFF);
        } else {
            g.fill(0, 0, width, height, 0x30000000);
        }
        g.fill(width / 2, 0, width / 2 + 1, height, 0x14FFFFFF);
        g.fill(0, height / 2, width, height / 2 + 1, 0x14FFFFFF);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g/*? if <26.4 {*/, int mx, int my, float delta/*?}*/) {
        /*? if >=26.4 {*//*int mx = g.mouseX(), my = g.mouseY(); float delta = g.partialTicks();*//*?}*/
        boolean inWorld = Minecraft.getInstance().level != null;
        // Elements switched off in the module list can't stay selected
        selected.retainAll(editable());
        for (HudModule m : editable()) {
            int[] b = m.bounds(width, height);
            boolean vanilla = m instanceof VanillaElementModule;
            if (!vanilla) {
                ClientModules.drawModule(g, m, delta, true);
                b = m.bounds(width, height);
            } else if (!inWorld) {
                g.fill(b[0], b[1], b[0] + b[2], b[1] + b[3], 0x30FFFFFF);
            }
            boolean isSelected = selected.contains(m);
            boolean hover = isSelected || m == dragging || (dragging == null && !boxSelecting && UiKit.inside(mx, my, b[0], b[1], b[2], b[3]));
            if (isSelected) g.fill(b[0], b[1], b[0] + b[2], b[1] + b[3], 0x22FFFFFF);
            outline(g, b, isSelected ? 0xFFFFFFFF : hover ? UiKit.accent() : 0x60FFFFFF);
            if (hover || vanilla) {
                Component name = Component.translatable(m.nameKey());
                int ty = b[1] - 10 >= 0 ? b[1] - 10 : b[1] + b[3] + 2;
                g.text(font, name, b[0], ty, hover ? UiKit.accent() : UiKit.SUBTLE, true);
            }
        }
        if (guideX != null) g.fill(guideX, 0, guideX + 1, height, UiKit.accent());
        if (guideY != null) g.fill(0, guideY, width, guideY + 1, UiKit.accent());

        if (boxSelecting) {
            int[] r = boxRect();
            g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], 0x18FFFFFF);
            outline(g, r, 0xA0FFFFFF);
        }

        if (dragging == null && !boxSelecting) {
            UiKit.centered(g, Component.translatable("sirius_ui.hud_editor.hint"), width / 2, 6, UiKit.SUBTLE);
            Component multi = selected.size() > 1
                    ? Component.translatable("sirius_ui.hud_editor.selected", selected.size())
                    : Component.translatable("sirius_ui.hud_editor.multi_hint");
            UiKit.centered(g, multi, width / 2, 17, selected.size() > 1 ? UiKit.TEXT : UiKit.MUTED);
            int bw = 100;
            int by = height / 2 - 10;
            UiKit.button(g, width / 2 - bw - 4, by, bw, 20, Component.translatable("sirius_ui.hud_editor.modules"), mx, my, true);
            UiKit.button(g, width / 2 + 4, by, bw, 20, Component.translatable("sirius_ui.hud_editor.reset"), mx, my, true);
        }
        super.extractRenderState(g/*? if <26.4 {*/, mx, my, delta/*?}*/);
    }

    private static void outline(GuiGraphicsExtractor g, int[] b, int color) {
        g.fill(b[0] - 1, b[1] - 1, b[0] + b[2] + 1, b[1], color);
        g.fill(b[0] - 1, b[1] + b[3], b[0] + b[2] + 1, b[1] + b[3] + 1, color);
        g.fill(b[0] - 1, b[1], b[0], b[1] + b[3], color);
        g.fill(b[0] + b[2], b[1], b[0] + b[2] + 1, b[1] + b[3], color);
    }

    private HudModule moduleAt(double mx, double my) {
        List<HudModule> list = editable();
        // Topmost (last drawn) first
        for (int i = list.size() - 1; i >= 0; i--) {
            int[] b = list.get(i).bounds(width, height);
            if (UiKit.inside(mx, my, b[0], b[1], b[2], b[3])) return list.get(i);
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int bw = 100;
        int by = height / 2 - 10;
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && UiKit.inside(mx, my, width / 2 - bw - 4, by, bw, 20)) {
            ClientSettingsScreen.click();
            McCompat.setScreen(new ClientSettingsScreen(this));
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && UiKit.inside(mx, my, width / 2 + 4, by, bw, 20)) {
            ClientSettingsScreen.click();
            for (HudModule m : ClientModules.all()) m.resetPosition();
            ClientModules.save();
            return true;
        }
        HudModule m = moduleAt(mx, my);
        boolean ctrl = event.hasControlDownWithQuirk();
        if (m == null) {
            if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
            // Empty space: start a selection box (Ctrl keeps the current selection and adds to it)
            if (!ctrl) selected.clear();
            boxSelecting = true;
            boxAdds = ctrl;
            boxBase.clear();
            boxBase.addAll(selected);
            boxX0 = boxX1 = mx;
            boxY0 = boxY1 = my;
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            if (!m.settings().isEmpty()) McCompat.setScreen(new ModuleSettingsScreen(this, m));
            return true;
        }
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);

        if (ctrl) {
            // Ctrl-click toggles; only start dragging if it ended up selected
            if (!selected.remove(m)) selected.add(m);
            if (!selected.contains(m)) return true;
        } else if (!selected.contains(m)) {
            selected.clear();
            selected.add(m);
        }
        startDrag(m, mx, my);
        return true;
    }

    /** Remembers where every selected element starts, so the group moves together. */
    private void startDrag(HudModule grabbed, double mx, double my) {
        dragging = grabbed;
        dragStart.clear();
        int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE;
        for (HudModule s : selected) {
            int[] b = s.bounds(width, height);
            dragStart.put(s, b);
            x0 = Math.min(x0, b[0]);
            y0 = Math.min(y0, b[1]);
            x1 = Math.max(x1, b[0] + b[2]);
            y1 = Math.max(y1, b[1] + b[3]);
        }
        groupStart = new int[]{x0, y0, x1 - x0, y1 - y0};
        grabX = (int) mx - x0;
        grabY = (int) my - y0;
    }

    private int[] boxRect() {
        int x = (int) Math.min(boxX0, boxX1), y = (int) Math.min(boxY0, boxY1);
        return new int[]{x, y, (int) Math.abs(boxX1 - boxX0), (int) Math.abs(boxY1 - boxY0)};
    }

    private void updateBoxSelection() {
        int[] r = boxRect();
        selected.clear();
        if (boxAdds) selected.addAll(boxBase);
        for (HudModule m : editable()) {
            int[] b = m.bounds(width, height);
            boolean overlaps = b[0] < r[0] + r[2] && r[0] < b[0] + b[2] && b[1] < r[1] + r[3] && r[1] < b[1] + b[3];
            if (overlaps) selected.add(m);
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (boxSelecting) {
            boxX1 = event.x();
            boxY1 = event.y();
            updateBoxSelection();
            return true;
        }
        if (dragging == null) return super.mouseDragged(event, dx, dy);
        // The whole selection moves as one box
        int[] b = groupStart;
        int x = (int) event.x() - grabX;
        int y = (int) event.y() - grabY;
        guideX = null;
        guideY = null;

        // Snap the element's edges/centre to the screen and to other elements
        List<int[]> targetsX = new ArrayList<>();
        List<int[]> targetsY = new ArrayList<>();
        targetsX.add(new int[]{2}); targetsX.add(new int[]{width - 2}); targetsX.add(new int[]{width / 2});
        targetsY.add(new int[]{2}); targetsY.add(new int[]{height - 2}); targetsY.add(new int[]{height / 2});
        for (HudModule other : editable()) {
            if (selected.contains(other)) continue;
            int[] o = other.bounds(width, height);
            targetsX.add(new int[]{o[0]}); targetsX.add(new int[]{o[0] + o[2]});
            targetsY.add(new int[]{o[1]}); targetsY.add(new int[]{o[1] + o[3]});
        }
        int[] snapX = snap(x, b[2], targetsX);
        int[] snapY = snap(y, b[3], targetsY);
        if (snapX != null) { x = snapX[0]; guideX = snapX[1]; }
        if (snapY != null) { y = snapY[0]; guideY = snapY[1]; }

        x = Math.max(0, Math.min(width - b[2], x));
        y = Math.max(0, Math.min(height - b[3], y));
        moveGroup(x - b[0], y - b[1]);
        return true;
    }

    /** Returns {snappedPosition, guideLine} if the start, centre or end of [pos, pos+size] is near a target. */
    private static int[] snap(int pos, int size, List<int[]> targets) {
        for (int[] t : targets) {
            int target = t[0];
            if (Math.abs(pos - target) <= SNAP) return new int[]{target, target};
            if (Math.abs(pos + size - target) <= SNAP) return new int[]{target - size, target};
            if (Math.abs(pos + size / 2 - target) <= SNAP) return new int[]{target - size / 2, target};
        }
        return null;
    }

    /** Moves every selected element by the same amount from where the drag started. */
    private void moveGroup(int dx, int dy) {
        for (Map.Entry<HudModule, int[]> e : dragStart.entrySet()) {
            int[] start = e.getValue();
            e.getKey().moveTo(start[0] + dx, start[1] + dy, width, height);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        // Arrow keys nudge the selection by a pixel (Shift: 10)
        int step = event.hasShiftDown() ? 10 : 1;
        int dx = 0, dy = 0;
        if (event.key() == InputConstants.KEY_LEFT) dx = -step;
        else if (event.key() == InputConstants.KEY_RIGHT) dx = step;
        else if (event.key() == InputConstants.KEY_UP) dy = -step;
        else if (event.key() == InputConstants.KEY_DOWN) dy = step;
        if ((dx != 0 || dy != 0) && !selected.isEmpty() && dragging == null) {
            startDrag(selected.iterator().next(), 0, 0);
            int[] b = groupStart;
            int nx = Math.max(0, Math.min(width - b[2], b[0] + dx));
            int ny = Math.max(0, Math.min(height - b[3], b[1] + dy));
            moveGroup(nx - b[0], ny - b[1]);
            dragging = null;
            ClientModules.save();
            return true;
        }
        // Ctrl+A selects everything
        if (event.key() == InputConstants.KEY_A && event.hasControlDownWithQuirk()) {
            selected.clear();
            selected.addAll(editable());
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (boxSelecting) {
            boxSelecting = false;
            return true;
        }
        if (dragging != null) {
            dragging = null;
            guideX = null;
            guideY = null;
            ClientModules.save();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        HudModule m = moduleAt(mouseX, mouseY);
        if (m != null) {
            // Scrolling over a selected element resizes the whole selection
            List<HudModule> targets = selected.contains(m) ? new ArrayList<>(selected) : List.of(m);
            for (HudModule t : targets) {
                if (t.scale == null) continue;
                int[] before = t.bounds(width, height);
                t.scale.set(t.scale.get() + scrollY * 0.05);
                // Keep the element where it was rather than letting it jump
                t.moveTo(before[0], before[1], width, height);
            }
            ClientModules.save();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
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
