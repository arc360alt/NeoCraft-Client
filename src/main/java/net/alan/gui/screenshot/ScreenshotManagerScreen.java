package net.alan.gui.screenshot;

import com.mojang.blaze3d.platform.NativeImage;
import net.alan.gui.hud.screen.UiKit;
import net.alan.gui.util.McCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

/** Browse, view and manage the screenshots folder. */
public class ScreenshotManagerScreen extends Screen {
    private static final Logger LOGGER = LoggerFactory.getLogger(ScreenshotManagerScreen.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withZone(ZoneId.systemDefault());
    private static final int THUMB_W = 128;
    private static final int THUMB_H = 72;
    private static final int GAP = 8;

    private final Screen parent;
    private final Path folder;
    private final List<Path> files = new ArrayList<>();
    private final Map<Path, Thumb> thumbs = new HashMap<>();
    private final ExecutorService loader = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "SIRIUS Ui screenshot loader");
        t.setDaemon(true);
        return t;
    });
    private double scroll;
    private int viewing = -1;
    private Thumb viewer;
    private int textureCounter;

    private static final class Thumb {
        Identifier id;
        int w;
        int h;
        boolean loading;
        boolean failed;
    }

    public ScreenshotManagerScreen(Screen parent) {
        super(Component.translatable("sirius_ui.screenshots.title"));
        this.parent = parent;
        this.folder = Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots");
        refresh();
    }

    private void refresh() {
        files.clear();
        if (Files.isDirectory(folder)) {
            try (Stream<Path> stream = Files.list(folder)) {
                stream.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".png"))
                        .sorted(Comparator.comparingLong(ScreenshotManagerScreen::modified).reversed())
                        .forEach(files::add);
            } catch (IOException e) {
                LOGGER.error("Failed to list screenshots", e);
            }
        }
    }

    private static long modified(Path p) {
        try { return Files.getLastModifiedTime(p).toMillis(); } catch (IOException e) { return 0; }
    }

    // ---- layout ----

    private int columns() { return Math.max(1, (width - 28 + GAP) / (THUMB_W + GAP)); }
    private int gridLeft() { int c = columns(); return (width - (c * THUMB_W + (c - 1) * GAP)) / 2; }
    private int gridTop() { return UiKit.HEADER_HEIGHT + 10; }
    private int gridBottom() { return height - 36; }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        UiKit.backdrop(g, width, height, true);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        if (viewing >= 0) {
            renderViewer(g, mx, my);
            super.extractRenderState(g, mx, my, delta);
            return;
        }
        UiKit.header(g, width, title, mx, my);
        int cols = columns();
        int rows = (files.size() + cols - 1) / cols;
        int maxScroll = Math.max(0, rows * (THUMB_H + GAP + 10) - (gridBottom() - gridTop()));
        scroll = Math.max(0, Math.min(maxScroll, scroll));

        g.enableScissor(0, gridTop(), width, gridBottom());
        Path hovered = null;
        for (int i = 0; i < files.size(); i++) {
            int x = gridLeft() + (i % cols) * (THUMB_W + GAP);
            int y = gridTop() + (i / cols) * (THUMB_H + GAP + 10) - (int) scroll;
            if (y + THUMB_H < gridTop() || y > gridBottom()) continue;
            Path file = files.get(i);
            boolean hover = UiKit.inside(mx, my, x, y, THUMB_W, THUMB_H) && my >= gridTop() && my < gridBottom();
            if (hover) hovered = file;
            UiKit.inset(g, x - 1, y - 1, THUMB_W + 2, THUMB_H + 2);
            drawThumb(g, file, x, y, THUMB_W, THUMB_H);
            if (hover) g.fill(x, y, x + THUMB_W, y + THUMB_H, 0x30FFFFFF);
            String name = file.getFileName().toString().replace(".png", "");
            g.text(font, net.alan.gui.util.GuiCompat.ellipsize(font, name, THUMB_W), x, y + THUMB_H + 2, hover ? UiKit.TEXT : UiKit.MUTED, false);
        }
        g.disableScissor();
        if (files.isEmpty()) {
            UiKit.centered(g, Component.translatable("sirius_ui.screenshots.none"), width / 2, gridTop() + 30, UiKit.MUTED);
        }
        if (hovered != null) {
            g.setTooltipForNextFrame(font, Component.literal(DATE.format(Instant.ofEpochMilli(modified(hovered)))), mx, my);
        }

        int bw = 110;
        UiKit.button(g, width / 2 - bw - 4, height - 26, bw, 20, Component.translatable("sirius_ui.screenshots.open_folder"), mx, my, true);
        UiKit.button(g, width / 2 + 4, height - 26, bw, 20, Component.translatable("sirius_ui.client.done"), mx, my, true);
        super.extractRenderState(g, mx, my, delta);
    }

    private void drawThumb(GuiGraphicsExtractor g, Path file, int x, int y, int w, int h) {
        Thumb t = thumbs.computeIfAbsent(file, f -> new Thumb());
        if (t.id == null && !t.loading && !t.failed) load(file, t, 256);
        if (t.id == null) {
            UiKit.centered(g, Component.literal(t.failed ? "!" : "..."), x + w / 2, y + h / 2 - 4, UiKit.MUTED);
            return;
        }
        // Fit inside the box, keeping the aspect ratio
        float s = Math.min(w / (float) t.w, h / (float) t.h);
        int dw = Math.round(t.w * s), dh = Math.round(t.h * s);
        g.blit(RenderPipelines.GUI_TEXTURED, t.id, x + (w - dw) / 2, y + (h - dh) / 2, 0, 0, dw, dh, t.w, t.h, t.w, t.h);
    }

    /** Reads and downscales the image off the render thread, then uploads it. */
    private void load(Path file, Thumb t, int maxWidth) {
        t.loading = true;
        loader.execute(() -> {
            try (InputStream in = Files.newInputStream(file); NativeImage full = NativeImage.read(in)) {
                int tw = Math.min(maxWidth, full.getWidth());
                int th = Math.max(1, Math.round(full.getHeight() * (tw / (float) full.getWidth())));
                NativeImage small = new NativeImage(tw, th, false);
                for (int y = 0; y < th; y++) {
                    int y0 = y * full.getHeight() / th, y1 = Math.max(y0 + 1, (y + 1) * full.getHeight() / th);
                    for (int x = 0; x < tw; x++) {
                        int x0 = x * full.getWidth() / tw, x1 = Math.max(x0 + 1, (x + 1) * full.getWidth() / tw);
                        long a = 0, r = 0, gr = 0, b = 0;
                        int n = 0;
                        for (int yy = y0; yy < y1; yy++) for (int xx = x0; xx < x1; xx++) {
                            int p = full.getPixel(xx, yy);
                            a += p >>> 24; r += (p >> 16) & 0xFF; gr += (p >> 8) & 0xFF; b += p & 0xFF; n++;
                        }
                        small.setPixel(x, y, (int) (a / n) << 24 | (int) (r / n) << 16 | (int) (gr / n) << 8 | (int) (b / n));
                    }
                }
                Minecraft.getInstance().execute(() -> {
                    Identifier id = Identifier.fromNamespaceAndPath("sirius_ui", "dynamic/screenshot_" + (textureCounter++));
                    Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, small));
                    t.id = id;
                    t.w = tw;
                    t.h = th;
                    t.loading = false;
                });
            } catch (Exception e) {
                LOGGER.warn("Failed to load screenshot {}", file, e);
                t.failed = true;
                t.loading = false;
            }
        });
    }

    // ---- viewer ----

    private void open(int index) {
        releaseViewer();
        viewing = index;
        viewer = new Thumb();
        int pixels = Minecraft.getInstance().getWindow().getWidth();
        load(files.get(index), viewer, Math.max(256, pixels));
    }

    private void releaseViewer() {
        if (viewer != null && viewer.id != null) Minecraft.getInstance().getTextureManager().release(viewer.id);
        viewer = null;
    }

    private void renderViewer(GuiGraphicsExtractor g, int mx, int my) {
        Path file = files.get(viewing);
        UiKit.header(g, width, Component.literal(file.getFileName().toString()), mx, my);
        int top = UiKit.HEADER_HEIGHT + 6, bottom = height - 38;
        if (viewer != null && viewer.id != null) {
            float s = Math.min((width - 60) / (float) viewer.w, (bottom - top) / (float) viewer.h);
            int dw = Math.round(viewer.w * s), dh = Math.round(viewer.h * s);
            int x = (width - dw) / 2, y = top + (bottom - top - dh) / 2;
            g.blit(RenderPipelines.GUI_TEXTURED, viewer.id, x, y, 0, 0, dw, dh, viewer.w, viewer.h, viewer.w, viewer.h);
        } else {
            UiKit.centered(g, Component.literal("..."), width / 2, (top + bottom) / 2, UiKit.MUTED);
        }
        UiKit.button(g, 6, (top + bottom) / 2 - 15, 20, 30, Component.literal("‹"), mx, my, viewing > 0);
        UiKit.button(g, width - 26, (top + bottom) / 2 - 15, 20, 30, Component.literal("›"), mx, my, viewing < files.size() - 1);

        String[] keys = {"open", "copy", "delete", "back"};
        int bw = 80, total = keys.length * bw + (keys.length - 1) * 6;
        int bx = (width - total) / 2;
        for (String key : keys) {
            UiKit.button(g, bx, height - 26, bw, 20, Component.translatable("sirius_ui.screenshots." + key), mx, my, true);
            bx += bw + 6;
        }
    }

    private boolean viewerClick(double mx, double my) {
        int top = UiKit.HEADER_HEIGHT + 6, bottom = height - 38;
        if (UiKit.backHovered(mx, my)) { closeViewer(); return true; }
        if (UiKit.inside(mx, my, 6, (top + bottom) / 2 - 15, 20, 30) && viewing > 0) { open(viewing - 1); return true; }
        if (UiKit.inside(mx, my, width - 26, (top + bottom) / 2 - 15, 20, 30) && viewing < files.size() - 1) { open(viewing + 1); return true; }
        String[] keys = {"open", "copy", "delete", "back"};
        int bw = 80, total = keys.length * bw + (keys.length - 1) * 6;
        int bx = (width - total) / 2;
        for (String key : keys) {
            if (UiKit.inside(mx, my, bx, height - 26, bw, 20)) {
                Path file = files.get(viewing);
                switch (key) {
                    case "open" -> McCompat.openFolder(file);
                    case "copy" -> Minecraft.getInstance().keyboardHandler.setClipboard(file.toAbsolutePath().toString());
                    case "delete" -> confirmDelete(file);
                    default -> closeViewer();
                }
                return true;
            }
            bx += bw + 6;
        }
        return false;
    }

    private void confirmDelete(Path file) {
        McCompat.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed) {
                try {
                    Files.deleteIfExists(file);
                } catch (IOException e) {
                    LOGGER.error("Failed to delete {}", file, e);
                }
                Thumb t = thumbs.remove(file);
                if (t != null && t.id != null) Minecraft.getInstance().getTextureManager().release(t.id);
                closeViewer();
                refresh();
            }
            McCompat.setScreen(this);
        }, Component.translatable("sirius_ui.screenshots.delete_title"),
                Component.translatable("sirius_ui.screenshots.delete_question", file.getFileName().toString())));
    }

    private void closeViewer() {
        releaseViewer();
        viewing = -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
        double mx = event.x(), my = event.y();
        if (viewing >= 0) {
            if (viewerClick(mx, my)) { click(); return true; }
            return super.mouseClicked(event, doubleClick);
        }
        if (UiKit.backHovered(mx, my)) { onClose(); return true; }
        int bw = 110;
        if (UiKit.inside(mx, my, width / 2 - bw - 4, height - 26, bw, 20)) { click(); McCompat.openFolder(folder); return true; }
        if (UiKit.inside(mx, my, width / 2 + 4, height - 26, bw, 20)) { click(); onClose(); return true; }
        if (my >= gridTop() && my < gridBottom()) {
            int cols = columns();
            for (int i = 0; i < files.size(); i++) {
                int x = gridLeft() + (i % cols) * (THUMB_W + GAP);
                int y = gridTop() + (i / cols) * (THUMB_H + GAP + 10) - (int) scroll;
                if (UiKit.inside(mx, my, x, y, THUMB_W, THUMB_H)) { click(); open(i); return true; }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (viewing >= 0) {
            if (event.isEscape()) { closeViewer(); return true; }
            if (event.isLeft() && viewing > 0) { open(viewing - 1); return true; }
            if (event.isRight() && viewing < files.size() - 1) { open(viewing + 1); return true; }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (viewing < 0) scroll -= scrollY * 24;
        return true;
    }

    private static void click() {
        net.alan.gui.hud.screen.ClientSettingsScreen.click();
    }

    @Override
    public void onClose() {
        // Free every texture this screen uploaded (not in removed(): the delete confirmation also "removes" this screen)
        for (Thumb t : thumbs.values()) {
            if (t.id != null) Minecraft.getInstance().getTextureManager().release(t.id);
        }
        thumbs.clear();
        releaseViewer();
        loader.shutdownNow();
        McCompat.setScreen(parent);
    }
}
