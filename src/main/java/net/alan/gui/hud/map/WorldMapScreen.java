package net.alan.gui.hud.map;

import com.mojang.blaze3d.platform.InputConstants;
import net.alan.gui.hud.module.WorldMapModule;
import net.alan.gui.hud.screen.ClientSettingsScreen;
import net.alan.gui.hud.screen.UiKit;
import net.alan.gui.hud.waypoint.Waypoint;
import net.alan.gui.hud.waypoint.WaypointStore;
import net.alan.gui.theme.Theme;
import net.alan.gui.util.McCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/**
 * Fullscreen world map: drag to pan, scroll to zoom around the cursor, click an empty spot to add a
 * waypoint there (or a waypoint to edit it). Esc, M or the X in the corner closes it.
 */
public class WorldMapScreen extends Screen {
    private static final float MIN_ZOOM = 0.25F;
    private static final float MAX_ZOOM = 8F;
    private static final int TOP_H = 24;
    private static final int BOTTOM_H = 24;
    private static final int DRAG_THRESHOLD = 3;

    // Kept between openings so the map comes back the way it was left
    private static float savedZoom = 2F;

    /** World position at the centre of the screen, and screen pixels per block. */
    private double centerX, centerZ;
    private float zoom = savedZoom;

    private boolean pressed;
    private boolean dragging;
    private double pressX, pressY;

    private WaypointDialog dialog;

    public WorldMapScreen() {
        super(Component.translatable("sirius_ui.world_map.title"));
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null) {
            centerX = p.getX();
            centerZ = p.getZ();
        }
    }

    @Override
    protected void init() {
        if (dialog != null) dialog.createWidgets();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- coordinates ----

    private double worldX(double sx) { return centerX + (sx - width / 2.0) / zoom; }
    private double worldZ(double sy) { return centerZ + (sy - height / 2.0) / zoom; }
    private double screenX(double wx) { return width / 2.0 + (wx - centerX) * zoom; }
    private double screenY(double wz) { return height / 2.0 + (wz - centerZ) * zoom; }

    private static String dimension() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null ? mc.level.dimension().identifier().toString() : "";
    }

    /** Waypoints of this dimension, hidden ones included (they're drawn faded). */
    private static List<Waypoint> waypoints() {
        String dim = dimension();
        return WaypointStore.all().stream().filter(w -> w.dimension.equals(dim)).toList();
    }

    private Waypoint waypointAt(double mx, double my) {
        Waypoint best = null;
        double bestD = 7 * 7;
        for (Waypoint w : waypoints()) {
            double dx = screenX(w.x + 0.5) - mx, dy = screenY(w.z + 0.5) - my;
            double d = dx * dx + dy * dy;
            if (d < bestD) {
                bestD = d;
                best = w;
            }
        }
        return best;
    }

    // ---- drawing ----

    @Override
    public void extractBackground(GuiGraphicsExtractor g/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/) {
        /*? if >=26.4 {*//*int mouseX = g.mouseX(), mouseY = g.mouseY(); float delta = g.partialTicks();*//*?}*/
        g.fill(0, 0, width, height, 0xFF0B0C0F);
    }

    @Override
    public void tick() {
        // Fill in the map faster while it is open
        WorldMapCache.scan(48);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/) {
        /*? if >=26.4 {*//*int mouseX = g.mouseX(), mouseY = g.mouseY(); float delta = g.partialTicks();*//*?}*/
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            onClose();
            return;
        }
        boolean mapHover = dialog == null && mouseY >= TOP_H && mouseY < height - BOTTOM_H;
        drawTerrain(g);
        drawPlayers(g, mc);
        Waypoint hovered = mapHover ? waypointAt(mouseX, mouseY) : null;
        drawWaypoints(g, hovered);
        drawBars(g, mouseX, mouseY, mapHover);

        if (hovered != null) {
            g.setComponentTooltipForNextFrame(font, List.of(Component.literal(hovered.name),
                    Component.literal(hovered.x + ", " + hovered.y + ", " + hovered.z).withColor(UiKit.SUBTLE),
                    Component.translatable("sirius_ui.world_map.click_edit").withColor(UiKit.MUTED)), mouseX, mouseY);
        }
        if (dialog != null) {
            g.nextStratum();
            dialog.render(g, mouseX, mouseY);
        }
        super.extractRenderState(g/*? if <26.4 {*/, mouseX, mouseY, delta/*?}*/);
    }

    private void drawTerrain(GuiGraphicsExtractor g) {
        int size = WorldMapCache.REGION_BLOCKS;
        int minRx = (int) Math.floor(worldX(0) / size), maxRx = (int) Math.floor(worldX(width) / size);
        int minRz = (int) Math.floor(worldZ(0) / size), maxRz = (int) Math.floor(worldZ(height) / size);
        for (int rx = minRx; rx <= maxRx; rx++) {
            for (int rz = minRz; rz <= maxRz; rz++) {
                WorldMapCache.Region region = WorldMapCache.region(rx, rz);
                if (region == null) continue;
                region.upload();
                g.pose().pushMatrix();
                g.pose().translate((float) screenX((double) rx * size), (float) screenY((double) rz * size));
                g.pose().scale(zoom, zoom);
                g.blit(RenderPipelines.GUI_TEXTURED, region.id, 0, 0, 0, 0, size, size, size, size);
                g.pose().popMatrix();
            }
        }
    }

    private void drawPlayers(GuiGraphicsExtractor g, Minecraft mc) {
        LocalPlayer self = mc.player;
        for (AbstractClientPlayer p : mc.level.players()) {
            if (p == self) continue;
            int x = (int) Math.round(screenX(p.getX())), y = (int) Math.round(screenY(p.getZ()));
            g.fill(x - 2, y - 2, x + 2, y + 2, 0xFF000000);
            g.fill(x - 1, y - 1, x + 1, y + 1, 0xFFFFFFFF);
            if (zoom >= 1) g.text(font, p.getName(), x - font.width(p.getName()) / 2, y + 4, 0xFFFFFFFF, true);
        }
        // You: an arrow pointing where you face
        g.pose().pushMatrix();
        g.pose().translate((float) screenX(self.getX()), (float) screenY(self.getZ()));
        g.pose().rotate((float) Math.toRadians(self.getYRot() + 180));
        int color = Theme.accent();
        for (int row = 0; row < 9; row++) {
            int w = row / 2 + 1;
            g.fill(-w - 1, row - 5, w + 1, row - 3, 0xFF000000);
        }
        for (int row = 0; row < 8; row++) {
            int w = row / 2;
            g.fill(-w, row - 4, w + 1, row - 3, color);
        }
        g.pose().popMatrix();
    }

    private void drawWaypoints(GuiGraphicsExtractor g, Waypoint hovered) {
        for (Waypoint w : waypoints()) {
            int x = (int) Math.round(screenX(w.x + 0.5)), y = (int) Math.round(screenY(w.z + 0.5));
            if (x < -50 || y < -50 || x > width + 50 || y > height + 50) continue;
            int color = w.visible ? w.color : (w.color & 0xFFFFFF) | 0x80000000;
            int r = w == hovered ? 5 : 4;
            // Diamond with a dark outline
            for (int i = -r - 1; i <= r + 1; i++) {
                int half = r + 1 - Math.abs(i);
                g.fill(x - half, y + i, x + half + 1, y + i + 1, 0xFF000000);
            }
            for (int i = -r; i <= r; i++) {
                int half = r - Math.abs(i);
                g.fill(x - half, y + i, x + half + 1, y + i + 1, color);
            }
            if (zoom >= 0.75F || w == hovered) {
                g.text(font, w.name, x - font.width(w.name) / 2, y + r + 3, w.visible ? 0xFFFFFFFF : UiKit.SUBTLE, true);
            }
        }
    }

    private void drawBars(GuiGraphicsExtractor g, int mx, int my, boolean mapHover) {
        g.fill(0, 0, width, TOP_H, Theme.remap(0xDD0E1014));
        g.fill(0, TOP_H, width, TOP_H + 1, 0x18222830);
        UiKit.centered(g, title, width / 2, 8, UiKit.TEXT);
        boolean closeHover = closeHovered(mx, my);
        Theme.box(g, width - 22, 4, width - 6, 20, closeHover ? Theme.remap(0xFF2A2E36) : Theme.remap(0xFF16191F));
        g.text(font, "×", width - 17, 8, closeHover ? 0xFFFFFFFF : UiKit.SUBTLE, true);

        g.fill(0, height - BOTTOM_H, width, height, Theme.remap(0xDD0E1014));
        g.fill(0, height - BOTTOM_H - 1, width, height - BOTTOM_H, 0x18222830);
        int ty = height - BOTTOM_H + 8;
        if (mapHover) {
            int bx = (int) Math.floor(worldX(mx)), bz = (int) Math.floor(worldZ(my));
            int h = WorldMapCache.heightAt(bx, bz);
            String pos = h == WorldMapCache.NO_HEIGHT ? "X " + bx + "   Z " + bz : "X " + bx + "   Y " + h + "   Z " + bz;
            g.text(font, pos, 8, ty, UiKit.TEXT, false);
        }
        Component hint = Component.translatable("sirius_ui.world_map.hint");
        if (width > 420) UiKit.centered(g, hint, width / 2, ty, UiKit.MUTED);
        String zoomText = zoom >= 1 ? String.format(Locale.ROOT, "%.1fx", zoom) : String.format(Locale.ROOT, "1:%.0f", 1 / zoom);
        g.text(font, zoomText, width - 86 - font.width(zoomText), ty, UiKit.SUBTLE, false);
        UiKit.button(g, width - 80, height - BOTTOM_H + 4, 74, 16, Component.translatable("sirius_ui.world_map.center"), mx, my, dialog == null);
    }

    private boolean closeHovered(double mx, double my) {
        return UiKit.inside(mx, my, width - 22, 4, 16, 16);
    }

    private boolean centerHovered(double mx, double my) {
        return UiKit.inside(mx, my, width - 80, height - BOTTOM_H + 4, 74, 16);
    }

    // ---- input ----

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (dialog != null) {
            if (dialog.mouseClicked(event.x(), event.y())) return true;
            return super.mouseClicked(event, doubleClick);
        }
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return true;
        double mx = event.x(), my = event.y();
        if (closeHovered(mx, my)) {
            ClientSettingsScreen.click();
            onClose();
            return true;
        }
        if (centerHovered(mx, my)) {
            ClientSettingsScreen.click();
            LocalPlayer p = Minecraft.getInstance().player;
            if (p != null) {
                centerX = p.getX();
                centerZ = p.getZ();
            }
            return true;
        }
        if (my < TOP_H || my >= height - BOTTOM_H) return true;
        pressed = true;
        dragging = false;
        pressX = mx;
        pressY = my;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dialog != null) return super.mouseDragged(event, dx, dy);
        if (!pressed) return false;
        if (!dragging && Math.abs(event.x() - pressX) + Math.abs(event.y() - pressY) > DRAG_THRESHOLD) dragging = true;
        if (dragging) {
            centerX -= dx / zoom;
            centerZ -= dy / zoom;
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dialog != null) return super.mouseReleased(event);
        if (!pressed || event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        pressed = false;
        if (!dragging) {
            // A click (not a drag): edit the waypoint under the cursor, or add one here
            Waypoint existing = waypointAt(event.x(), event.y());
            if (existing != null) {
                openDialog(new WaypointDialog(this, existing));
            } else {
                int bx = (int) Math.floor(worldX(event.x())), bz = (int) Math.floor(worldZ(event.y()));
                int h = WorldMapCache.heightAt(bx, bz);
                LocalPlayer p = Minecraft.getInstance().player;
                int y = h != WorldMapCache.NO_HEIGHT ? h + 1 : p != null ? p.getBlockY() : 64;
                openDialog(new WaypointDialog(this, bx, y, bz, dimension()));
            }
            ClientSettingsScreen.click();
        }
        dragging = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (dialog != null || scrollY == 0) return true;
        // Zoom around the cursor: the block under it stays put
        double wx = worldX(mx), wz = worldZ(my);
        zoom = (float) Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoom * Math.pow(1.25, scrollY)));
        savedZoom = zoom;
        centerX = wx - (mx - width / 2.0) / zoom;
        centerZ = wz - (my - height / 2.0) / zoom;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (dialog != null) {
            if (event.key() == InputConstants.KEY_ESCAPE) {
                closeDialog();
                return true;
            }
            if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER) {
                dialog.done();
                return true;
            }
            return super.keyPressed(event);
        }
        if (WorldMapModule.key != null && WorldMapModule.key.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        McCompat.setScreen(null);
    }

    // ---- dialog plumbing (the dialog lives in its own class) ----

    void openDialog(WaypointDialog d) {
        dialog = d;
        pressed = false;
        dragging = false;
        d.createWidgets();
    }

    void closeDialog() {
        if (dialog != null) dialog.removeWidgets();
        dialog = null;
    }

    <T extends net.minecraft.client.gui.components.events.GuiEventListener & net.minecraft.client.gui.components.Renderable
            & net.minecraft.client.gui.narration.NarratableEntry> T add(T widget) {
        return addRenderableWidget(widget);
    }

    void remove(EditBox box) {
        removeWidget(box);
    }

    void focus(EditBox box) {
        setFocused(box);
    }

    int screenWidth() { return width; }
    int screenHeight() { return height; }
}
