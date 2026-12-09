package net.alan.gui.hud.screen;

import com.mojang.blaze3d.platform.InputConstants;
import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.module.CrosshairModule;
import net.alan.gui.hud.setting.ColorSetting;
import net.alan.gui.hud.setting.PixelGridSetting;
import net.alan.gui.util.McCompat;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Paint your own crosshair pixel by pixel: left-drag draws, right-drag erases, with mirror modes,
 * a colour palette, opacity, ready-made shapes to start from, undo, and a live preview.
 */
public class CrosshairEditorScreen extends Screen {
    private static final int N = CrosshairModule.GRID;
    private static final String[] MIRRORS = {"off", "x", "y", "both"};
    private static final String[] TEMPLATES = {"cross", "dot", "circle", "x", "t", "square", "clear"};

    private final Screen parent;
    private final CrosshairModule module;
    private final PixelGridSetting grid;
    private int color = 0xFFFFFFFF;
    private int mirror = 3;
    private final Deque<int[]> undo = new ArrayDeque<>();
    private boolean draggingAlpha;
    // Which button is held over the grid: paint (true) or erase (false), null when not drawing
    private Boolean painting;

    public CrosshairEditorScreen(Screen parent, CrosshairModule module) {
        super(Component.translatable("sirius_ui.crosshair_editor.title"));
        this.parent = parent;
        this.module = module;
        this.grid = module.pixels();
        this.color = module.color().get();
    }

    // ---- layout ----

    private int cell() { return Math.max(5, Math.min(16, Math.min((height - 90) / N, (width / 2 - 30) / N))); }
    private int gridX() { return Math.max(14, width / 2 - 20 - cell() * N); }
    private int gridY() { return 36 + Math.max(0, (height - 72 - cell() * N) / 2); }
    private int panelX() { return gridX() + cell() * N + 18; }
    private int panelW() { return Math.min(200, width - panelX() - 14); }

    // Panel rows
    private int rowMirror() { return gridY(); }
    private int rowColors() { return rowMirror() + 34; }
    private int rowAlpha() { return rowColors() + 3 * 16 + 4; }
    private int rowTemplates() { return rowAlpha() + 24; }
    private int rowOutline() { return rowTemplates() + 2 * 20 + 6; }
    private int rowPreview() { return rowOutline() + 22; }

    @Override
    public void extractBackground(GuiGraphicsExtractor g/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/) {
        /*? if >=26.4 {*//*int mouseX = g.mouseX(), mouseY = g.mouseY(); float delta = g.partialTicks();*//*?}*/
        UiKit.backdrop(g, width, height, true);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g/*? if <26.4 {*/, int mx, int my, float delta/*?}*/) {
        /*? if >=26.4 {*//*int mx = g.mouseX(), my = g.mouseY(); float delta = g.partialTicks();*//*?}*/
        UiKit.header(g, width, title, mx, my);
        drawGrid(g, mx, my);
        drawPanel(g, mx, my);

        int bw = 100;
        UiKit.button(g, width / 2 - bw - 4, height - 26, bw, 20, Component.translatable("sirius_ui.crosshair_editor.undo"), mx, my, !undo.isEmpty());
        UiKit.button(g, width / 2 + 4, height - 26, bw, 20, Component.translatable("sirius_ui.client.done"), mx, my, true);
        super.extractRenderState(g/*? if <26.4 {*/, mx, my, delta/*?}*/);
    }

    private void drawGrid(GuiGraphicsExtractor g, int mx, int my) {
        int c = cell(), x0 = gridX(), y0 = gridY(), size = c * N;
        g.fill(x0 - 1, y0 - 1, x0 + size + 1, y0 + size + 1, 0xFF000000);
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            // Checkerboard shows transparency
            int bg = ((x + y) & 1) == 0 ? 0xFF2A2E36 : 0xFF23262D;
            g.fill(x0 + x * c, y0 + y * c, x0 + (x + 1) * c, y0 + (y + 1) * c, bg);
            int p = grid.get(x, y);
            if (p != 0) g.fill(x0 + x * c, y0 + y * c, x0 + (x + 1) * c, y0 + (y + 1) * c, p);
        }
        // Centre guides
        int mid = N / 2;
        g.fill(x0 + mid * c, y0 - 3, x0 + (mid + 1) * c, y0 - 1, UiKit.accent());
        g.fill(x0 - 3, y0 + mid * c, x0 - 1, y0 + (mid + 1) * c, UiKit.accent());
        int[] hover = cellAt(mx, my);
        if (hover != null) outline(g, x0 + hover[0] * c, y0 + hover[1] * c, c, c, 0xFFFFFFFF);
    }

    private void drawPanel(GuiGraphicsExtractor g, int mx, int my) {
        int x = panelX(), w = panelW();
        if (w < 80) return;

        label(g, "sirius_ui.crosshair_editor.mirror", x, rowMirror() + 5);
        UiKit.button(g, x + 60, rowMirror(), w - 60, 18,
                Component.translatable("sirius_ui.crosshair_editor.mirror." + MIRRORS[mirror]), mx, my, true);

        label(g, "sirius_ui.crosshair_editor.color", x, rowColors() - 11);
        int[] palette = ColorSetting.PALETTE;
        for (int i = 0; i < palette.length; i++) {
            int sx = x + (i % 5) * 16, sy = rowColors() + (i / 5) * 16;
            g.fill(sx, sy, sx + 14, sy + 14, 0xFF000000);
            g.fill(sx + 1, sy + 1, sx + 13, sy + 13, palette[i]);
            if ((palette[i] & 0xFFFFFF) == (color & 0xFFFFFF)) outline(g, sx - 1, sy - 1, 16, 16, 0xFFFFFFFF);
        }
        // Current colour swatch
        g.fill(x + 88, rowColors(), x + 88 + 30, rowColors() + 30, 0xFF000000);
        g.fill(x + 89, rowColors() + 1, x + 117, rowColors() + 29, color);

        label(g, "sirius_ui.crosshair_editor.opacity", x, rowAlpha() + 5);
        UiKit.slider(g, x + 60, rowAlpha(), w - 60, 18, (color >>> 24) / 255.0, mx, my);

        for (int i = 0; i < TEMPLATES.length; i++) {
            int bw = (w - 6) / 4;
            int bx = x + (i % 4) * (bw + 2), by = rowTemplates() + (i / 4) * 20;
            UiKit.button(g, bx, by, bw, 18, Component.translatable("sirius_ui.crosshair_editor.template." + TEMPLATES[i]), mx, my, true);
        }

        label(g, "sirius_ui.setting.outline", x, rowOutline() + 3);
        UiKit.toggle(g, x + w - 24, rowOutline() + 1, module.outlined(), module.outlined() ? 1 : 0);

        // Preview at real size and 3x, over a sky and ground background
        int py = rowPreview();
        g.fillGradient(x, py, x + w, py + 48, 0xFF7FA8E8, 0xFF5E8C4A);
        module.drawPixels(g, x + 24 - N / 2, py + 24 - N / 2, 1, module.outlined());
        if (w >= 110) module.drawPixels(g, x + 48 + (w - 48) / 2 - N * 3 / 2, py + 24 - N * 3 / 2, 3, false);
    }

    private void label(GuiGraphicsExtractor g, String key, int x, int y) {
        g.text(font, Component.translatable(key), x, y, UiKit.SUBTLE, true);
    }

    private static void outline(GuiGraphicsExtractor g, int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + 1, c);
        g.fill(x, y + h - 1, x + w, y + h, c);
        g.fill(x, y, x + 1, y + h, c);
        g.fill(x + w - 1, y, x + w, y + h, c);
    }

    // ---- editing ----

    private int[] cellAt(double mx, double my) {
        int c = cell();
        int x = (int) Math.floor((mx - gridX()) / c), y = (int) Math.floor((my - gridY()) / c);
        return x >= 0 && y >= 0 && x < N && y < N ? new int[]{x, y} : null;
    }

    private void snapshot() {
        undo.push(grid.get().clone());
        while (undo.size() > 50) undo.removeLast();
    }

    /** Sets a pixel and its mirror images. */
    private void plot(int x, int y, int c) {
        grid.set(x, y, c);
        boolean mx = mirror == 1 || mirror == 3, my = mirror == 2 || mirror == 3;
        if (mx) grid.set(N - 1 - x, y, c);
        if (my) grid.set(x, N - 1 - y, c);
        if (mx && my) grid.set(N - 1 - x, N - 1 - y, c);
    }

    private void applyTemplate(String name) {
        snapshot();
        grid.clear();
        int m = N / 2;
        switch (name) {
            case "cross" -> { for (int i = 2; i <= 5; i++) { plot(m - i, m, color); plot(m, m - i, color); } }
            case "dot" -> { for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) if (Math.abs(x) + Math.abs(y) < 2) grid.set(m + x, m + y, color); }
            case "circle" -> {
                for (int a = 0; a < 360; a += 4) {
                    int x = (int) Math.round(m + Math.cos(Math.toRadians(a)) * 5), y = (int) Math.round(m + Math.sin(Math.toRadians(a)) * 5);
                    grid.set(x, y, color);
                }
                grid.set(m, m, color);
            }
            case "x" -> { for (int i = 2; i <= 5; i++) { grid.set(m - i, m - i, color); grid.set(m + i, m - i, color); grid.set(m - i, m + i, color); grid.set(m + i, m + i, color); } }
            case "t" -> { for (int i = 2; i <= 5; i++) { grid.set(m - i, m, color); grid.set(m + i, m, color); grid.set(m, m + i, color); } }
            case "square" -> { for (int i = -4; i <= 4; i++) { grid.set(m + i, m - 4, color); grid.set(m + i, m + 4, color); grid.set(m - 4, m + i, color); grid.set(m + 4, m + i, color); } grid.set(m, m, color); }
            default -> {}
        }
        changed();
    }

    /** Drawing switches the crosshair to the custom shape and saves. */
    private void changed() {
        module.useCustomShape();
        ClientModules.save();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        boolean left = event.button() == InputConstants.MOUSE_BUTTON_LEFT;
        boolean right = event.button() == InputConstants.MOUSE_BUTTON_RIGHT;
        int[] cellHit = cellAt(mx, my);
        if (cellHit != null && (left || right)) {
            snapshot();
            painting = left;
            plot(cellHit[0], cellHit[1], left ? color : 0);
            return true;
        }
        if (!left) return super.mouseClicked(event, doubleClick);
        if (UiKit.backHovered(mx, my)) { onClose(); return true; }

        int bw = 100;
        if (UiKit.inside(mx, my, width / 2 - bw - 4, height - 26, bw, 20)) {
            if (!undo.isEmpty()) { grid.set(undo.pop()); changed(); ClientSettingsScreen.click(); }
            return true;
        }
        if (UiKit.inside(mx, my, width / 2 + 4, height - 26, bw, 20)) { ClientSettingsScreen.click(); onClose(); return true; }

        int x = panelX(), w = panelW();
        if (UiKit.inside(mx, my, x + 60, rowMirror(), w - 60, 18)) {
            mirror = (mirror + 1) % MIRRORS.length;
            ClientSettingsScreen.click();
            return true;
        }
        int[] palette = ColorSetting.PALETTE;
        for (int i = 0; i < palette.length; i++) {
            int sx = x + (i % 5) * 16, sy = rowColors() + (i / 5) * 16;
            if (UiKit.inside(mx, my, sx, sy, 14, 14)) {
                color = (color & 0xFF000000) | (palette[i] & 0xFFFFFF);
                ClientSettingsScreen.click();
                return true;
            }
        }
        if (UiKit.inside(mx, my, x + 60, rowAlpha(), w - 60, 18)) {
            draggingAlpha = true;
            setAlpha(mx);
            return true;
        }
        for (int i = 0; i < TEMPLATES.length; i++) {
            int tw = (w - 6) / 4;
            int bx = x + (i % 4) * (tw + 2), by = rowTemplates() + (i / 4) * 20;
            if (UiKit.inside(mx, my, bx, by, tw, 18)) {
                applyTemplate(TEMPLATES[i]);
                ClientSettingsScreen.click();
                return true;
            }
        }
        if (UiKit.inside(mx, my, x + w - 24, rowOutline() + 1, 24, 12)) {
            // The outline is a regular module setting; toggle it through the settings list
            module.settings().stream().filter(s -> s.id().equals("outline")).findFirst()
                    .ifPresent(s -> ((net.alan.gui.hud.setting.BooleanSetting) s).toggle());
            ClientModules.save();
            ClientSettingsScreen.click();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void setAlpha(double mx) {
        int x = panelX() + 60, w = panelW() - 60;
        int a = (int) Math.round(Math.max(0, Math.min(1, (mx - x - 4) / (w - 8))) * 255);
        color = Math.max(16, a) << 24 | (color & 0xFFFFFF);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (draggingAlpha) { setAlpha(event.x()); return true; }
        if (painting != null) {
            int[] c = cellAt(event.x(), event.y());
            if (c != null) plot(c[0], c[1], painting ? color : 0);
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (painting != null) {
            painting = null;
            changed();
            return true;
        }
        draggingAlpha = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_Z && event.hasControlDownWithQuirk() && !undo.isEmpty()) {
            grid.set(undo.pop());
            changed();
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
