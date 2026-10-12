package net.alan.gui.hud.screen;

import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.VanillaElementModule;
import net.alan.gui.util.McCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Drag HUD modules (and vanilla HUD parts) around. Snaps to screen edges, the centre lines and other
 * elements; scroll to resize, right-click for options.
 */
public class HudEditorScreen extends Screen {
    private static final int SNAP = 4;

    private final Screen parent;
    private HudModule dragging;
    private int grabX;
    private int grabY;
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
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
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
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        boolean inWorld = Minecraft.getInstance().level != null;
        for (HudModule m : editable()) {
            int[] b = m.bounds(width, height);
            boolean vanilla = m instanceof VanillaElementModule;
            if (!vanilla) {
                ClientModules.drawModule(g, m, delta, true);
                b = m.bounds(width, height);
            } else if (!inWorld) {
                g.fill(b[0], b[1], b[0] + b[2], b[1] + b[3], 0x30FFFFFF);
            }
            boolean hover = m == dragging || (dragging == null && UiKit.inside(mx, my, b[0], b[1], b[2], b[3]));
            outline(g, b, hover ? UiKit.ACCENT : 0x60FFFFFF);
            if (hover || vanilla) {
                Component name = Component.translatable(m.nameKey());
                int ty = b[1] - 10 >= 0 ? b[1] - 10 : b[1] + b[3] + 2;
                g.text(font, name, b[0], ty, hover ? UiKit.ACCENT : UiKit.SUBTLE, true);
            }
        }
        if (guideX != null) g.fill(guideX, 0, guideX + 1, height, UiKit.ACCENT);
        if (guideY != null) g.fill(0, guideY, width, guideY + 1, UiKit.ACCENT);

        if (dragging == null) {
            UiKit.centered(g, Component.translatable("sirius_ui.hud_editor.hint"), width / 2, 6, UiKit.SUBTLE);
            int bw = 100;
            int by = height / 2 - 10;
            UiKit.button(g, width / 2 - bw - 4, by, bw, 20, Component.translatable("sirius_ui.hud_editor.modules"), mx, my, true);
            UiKit.button(g, width / 2 + 4, by, bw, 20, Component.translatable("sirius_ui.hud_editor.reset"), mx, my, true);
        }
        super.extractRenderState(g, mx, my, delta);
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
        if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && UiKit.inside(mx, my, width / 2 - bw - 4, by, bw, 20)) {
            ClientSettingsScreen.click();
            McCompat.setScreen(new ClientSettingsScreen(this));
            return true;
        }
        if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && UiKit.inside(mx, my, width / 2 + 4, by, bw, 20)) {
            ClientSettingsScreen.click();
            for (HudModule m : ClientModules.all()) m.resetPosition();
            ClientModules.save();
            return true;
        }
        HudModule m = moduleAt(mx, my);
        if (m == null) return super.mouseClicked(event, doubleClick);
        if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT) {
            if (!m.settings().isEmpty()) McCompat.setScreen(new ModuleSettingsScreen(this, m));
            return true;
        }
        int[] b = m.bounds(width, height);
        dragging = m;
        grabX = (int) mx - b[0];
        grabY = (int) my - b[1];
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(event, dx, dy);
        int[] b = dragging.bounds(width, height);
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
            if (other == dragging) continue;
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
        dragging.moveTo(x, y, width, height);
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

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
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
        if (m != null && m.scale != null) {
            int[] before = m.bounds(width, height);
            m.scale.set(m.scale.get() + scrollY * 0.05);
            // Keep the element where it was rather than letting it jump
            m.moveTo(before[0], before[1], width, height);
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
