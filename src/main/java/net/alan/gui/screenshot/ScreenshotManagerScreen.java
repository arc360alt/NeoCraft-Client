package net.alan.gui.screenshot;

import net.alan.gui.util.GuiCompat;
import com.mojang.blaze3d.platform.NativeImage;
import net.alan.gui.hud.screen.UiKit;
import net.alan.gui.util.McCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.alan.gui.render.DynamicImage;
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
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

/**
 * Browse, view and manage the screenshots folder: favourites and tags (with search), copying the image
 * itself to the clipboard, and cropping into a new file.
 */
public class ScreenshotManagerScreen extends Screen {
    private static final Logger LOGGER = LoggerFactory.getLogger(ScreenshotManagerScreen.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withZone(ZoneId.systemDefault());
    private static final int THUMB_W = 128;
    private static final int THUMB_H = 72;
    private static final int GAP = 8;

    private final Screen parent;
    private final Path folder;
    private final List<Path> allFiles = new ArrayList<>();
    // Files shown after the favourites filter and search
    private final List<Path> files = new ArrayList<>();
    private final ScreenshotMeta meta;
    private boolean favoritesOnly;
    private EditBox search;
    private EditBox tagBox;
    private Component status;
    private long statusUntil;
    // Crop selection in image fractions (0..1), and where the image was drawn last frame
    private boolean cropping;
    private double cropX0, cropY0, cropX1, cropY1;
    private boolean cropDragging;
    private int imgX, imgY, imgW, imgH;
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
        this.meta = new ScreenshotMeta(folder);
        refresh();
    }

    @Override
    protected void init() {
        String query = search != null ? search.getValue() : "";
        search = new EditBox(font, width - 14 - 150, UiKit.HEADER_HEIGHT + 6, 150, 18, Component.translatable("sirius_ui.screenshots.search"));
        search.setHint(Component.translatable("sirius_ui.screenshots.search"));
        search.setValue(query);
        search.setResponder(t -> { scroll = 0; applyFilter(); });
        addRenderableWidget(search);
        tagBox = new EditBox(font, width / 2 - 120, height - 52, 240, 18, Component.translatable("sirius_ui.screenshots.tags"));
        tagBox.setHint(Component.translatable("sirius_ui.screenshots.tags_hint"));
        tagBox.setMaxLength(120);
        GuiCompat.setVisible(tagBox, false);
        addRenderableWidget(tagBox);
        updateWidgets();
    }

    private void updateWidgets() {
        if (search != null) GuiCompat.setVisible(search, viewing < 0);
        if (tagBox != null && viewing < 0) GuiCompat.setVisible(tagBox, false);
    }

    private void refresh() {
        allFiles.clear();
        if (Files.isDirectory(folder)) {
            try (Stream<Path> stream = Files.list(folder)) {
                stream.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".png"))
                        .sorted(Comparator.comparingLong(ScreenshotManagerScreen::modified).reversed())
                        .forEach(allFiles::add);
            } catch (IOException e) {
                LOGGER.error("Failed to list screenshots", e);
            }
        }
        applyFilter();
    }

    /** Favourites filter plus search over file names and tags. */
    private void applyFilter() {
        files.clear();
        String q = search != null ? search.getValue().trim().toLowerCase(Locale.ROOT) : "";
        for (Path f : allFiles) {
            String name = f.getFileName().toString();
            if (favoritesOnly && !meta.isFavorite(name)) continue;
            if (!q.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(q)
                    && meta.tags(name).stream().noneMatch(t -> t.contains(q))) continue;
            files.add(f);
        }
    }

    private void showStatus(String key, Object... args) {
        status = Component.translatable(key, args);
        statusUntil = System.currentTimeMillis() + 2500;
    }

    private static long modified(Path p) {
        try { return Files.getLastModifiedTime(p).toMillis(); } catch (IOException e) { return 0; }
    }

    // ---- layout ----

    private int columns() { return Math.max(1, (width - 28 + GAP) / (THUMB_W + GAP)); }
    private int gridLeft() { int c = columns(); return (width - (c * THUMB_W + (c - 1) * GAP)) / 2; }
    private int gridTop() { return UiKit.HEADER_HEIGHT + 32; }
    private int gridBottom() { return height - 36; }

    @Override
    public void extractBackground(GuiGraphicsExtractor g/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/) {
        /*? if >=26.4 {*//*int mouseX = g.mouseX(), mouseY = g.mouseY(); float delta = g.partialTicks();*//*?}*/
        UiKit.backdrop(g, width, height, true);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g/*? if <26.4 {*/, int mx, int my, float delta/*?}*/) {
        /*? if >=26.4 {*//*int mx = g.mouseX(), my = g.mouseY(); float delta = g.partialTicks();*//*?}*/
        if (viewing >= 0) {
            renderViewer(g, mx, my);
            super.extractRenderState(g/*? if <26.4 {*/, mx, my, delta/*?}*/);
            return;
        }
        UiKit.header(g, width, title, mx, my);
        UiKit.tab(g, 14, UiKit.HEADER_HEIGHT + 6, 70, 18, Component.translatable("sirius_ui.screenshots.all"), !favoritesOnly, mx, my);
        UiKit.tab(g, 86, UiKit.HEADER_HEIGHT + 6, 90, 18, Component.translatable("sirius_ui.screenshots.favorites"), favoritesOnly, mx, my);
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
            // Favourite star in the corner: always shown when set, on hover otherwise
            boolean fav = meta.isFavorite(file.getFileName().toString());
            if (fav || hover) {
                g.fill(x + THUMB_W - 13, y + 1, x + THUMB_W - 1, y + 13, 0x90000000);
                g.text(font, "★", x + THUMB_W - 11, y + 3, fav ? 0xFFFFC21F : 0x80FFFFFF, false);
            }
            String name = file.getFileName().toString().replace(".png", "");
            g.text(font, net.alan.gui.util.GuiCompat.ellipsize(font, name, THUMB_W), x, y + THUMB_H + 2, hover ? UiKit.TEXT : UiKit.MUTED, false);
        }
        g.disableScissor();
        if (files.isEmpty()) {
            UiKit.centered(g, Component.translatable(allFiles.isEmpty() ? "sirius_ui.screenshots.none" : "sirius_ui.screenshots.no_match"),
                    width / 2, gridTop() + 30, UiKit.MUTED);
        }
        if (hovered != null) {
            String tip = DATE.format(Instant.ofEpochMilli(modified(hovered)));
            List<String> tags = meta.tags(hovered.getFileName().toString());
            if (!tags.isEmpty()) tip += "\n#" + String.join("  #", tags);
            g.setTooltipForNextFrame(font, font.split(Component.literal(tip), 220), mx, my);
        }
        drawStatus(g);

        int bw = 110;
        UiKit.button(g, width / 2 - bw - 4, height - 26, bw, 20, Component.translatable("sirius_ui.screenshots.open_folder"), mx, my, true);
        UiKit.button(g, width / 2 + 4, height - 26, bw, 20, Component.translatable("sirius_ui.client.done"), mx, my, true);
        super.extractRenderState(g/*? if <26.4 {*/, mx, my, delta/*?}*/);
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
                    DynamicImage.of(id, small);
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

    private void drawStatus(GuiGraphicsExtractor g) {
        if (status != null && System.currentTimeMillis() < statusUntil) {
            int w = font.width(status) + 12;
            g.fill(width / 2 - w / 2, height - 58, width / 2 + w / 2, height - 44, 0xD0111318);
            UiKit.centered(g, status, width / 2, height - 55, UiKit.TEXT);
        }
    }

    // ---- viewer ----

    private static final String[] VIEWER_BUTTONS = {"favorite", "tags", "copy_image", "crop", "open", "delete", "back"};
    private static final String[] CROP_BUTTONS = {"save_crop", "cancel_crop"};

    private String[] viewerButtons() {
        return cropping ? CROP_BUTTONS : VIEWER_BUTTONS;
    }

    private int viewerButtonWidth() {
        String[] keys = viewerButtons();
        return Math.min(80, (width - 20 - (keys.length - 1) * 4) / keys.length);
    }

    private void open(int index) {
        releaseViewer();
        cropping = false;
        if (tagBox != null) GuiCompat.setVisible(tagBox, false);
        viewing = index;
        updateWidgets();
        viewer = new Thumb();
        int pixels = Minecraft.getInstance().getWindow().getWidth();
        load(files.get(index), viewer, Math.max(256, pixels));
    }

    private void releaseViewer() {
        if (viewer != null && viewer.id != null) DynamicImage.release(viewer.id);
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
            imgX = x; imgY = y; imgW = dw; imgH = dh;
            if (cropping) drawCrop(g);
        } else {
            UiKit.centered(g, Component.literal("..."), width / 2, (top + bottom) / 2, UiKit.MUTED);
        }
        UiKit.button(g, 6, (top + bottom) / 2 - 15, 20, 30, Component.literal("‹"), mx, my, viewing > 0);
        UiKit.button(g, width - 26, (top + bottom) / 2 - 15, 20, 30, Component.literal("›"), mx, my, viewing < files.size() - 1);

        String name = file.getFileName().toString();
        if (cropping) {
            UiKit.centered(g, Component.translatable("sirius_ui.screenshots.crop_hint"), width / 2, height - 37, UiKit.SUBTLE);
        } else if (!GuiCompat.isVisible(tagBox)) {
            List<String> tags = meta.tags(name);
            Component line = tags.isEmpty() ? Component.translatable("sirius_ui.screenshots.no_tags")
                    : Component.literal("#" + String.join("  #", tags));
            UiKit.centered(g, line, width / 2, height - 37, tags.isEmpty() ? UiKit.MUTED : UiKit.SUBTLE);
        }

        String[] keys = viewerButtons();
        int bw = viewerButtonWidth(), total = keys.length * bw + (keys.length - 1) * 4;
        int bx = (width - total) / 2;
        for (String key : keys) {
            Component label = key.equals("favorite")
                    ? Component.literal(meta.isFavorite(name) ? "★ " : "☆ ").append(Component.translatable("sirius_ui.screenshots.favorite"))
                    : Component.translatable("sirius_ui.screenshots." + key);
            UiKit.button(g, bx, height - 26, bw, 20, label, mx, my, !key.equals("save_crop") || hasCropSelection());
            bx += bw + 4;
        }
        drawStatus(g);
    }

    // ---- crop ----

    private boolean hasCropSelection() {
        return Math.abs(cropX1 - cropX0) * imgW >= 4 && Math.abs(cropY1 - cropY0) * imgH >= 4;
    }

    private void drawCrop(GuiGraphicsExtractor g) {
        int x0 = imgX + (int) Math.round(Math.min(cropX0, cropX1) * imgW), x1 = imgX + (int) Math.round(Math.max(cropX0, cropX1) * imgW);
        int y0 = imgY + (int) Math.round(Math.min(cropY0, cropY1) * imgH), y1 = imgY + (int) Math.round(Math.max(cropY0, cropY1) * imgH);
        int shade = 0xA0000000;
        if (!hasCropSelection()) {
            g.fill(imgX, imgY, imgX + imgW, imgY + imgH, 0x50000000);
            return;
        }
        g.fill(imgX, imgY, imgX + imgW, y0, shade);
        g.fill(imgX, y1, imgX + imgW, imgY + imgH, shade);
        g.fill(imgX, y0, x0, y1, shade);
        g.fill(x1, y0, imgX + imgW, y1, shade);
        int c = UiKit.accent();
        g.fill(x0, y0, x1, y0 + 1, c);
        g.fill(x0, y1 - 1, x1, y1, c);
        g.fill(x0, y0, x0 + 1, y1, c);
        g.fill(x1 - 1, y0, x1, y1, c);
    }

    private double fracX(double mx) { return Math.max(0, Math.min(1, (mx - imgX) / Math.max(1, imgW))); }
    private double fracY(double my) { return Math.max(0, Math.min(1, (my - imgY) / Math.max(1, imgH))); }

    /** Crops the full-size image into a new file next to the original and opens it. */
    private void saveCrop() {
        Path file = files.get(viewing);
        double fx0 = Math.min(cropX0, cropX1), fx1 = Math.max(cropX0, cropX1);
        double fy0 = Math.min(cropY0, cropY1), fy1 = Math.max(cropY0, cropY1);
        cropping = false;
        loader.execute(() -> {
            try (InputStream in = Files.newInputStream(file); NativeImage full = NativeImage.read(in)) {
                int x0 = (int) Math.floor(fx0 * full.getWidth()), y0 = (int) Math.floor(fy0 * full.getHeight());
                int w = Math.max(1, (int) Math.ceil(fx1 * full.getWidth()) - x0), h = Math.max(1, (int) Math.ceil(fy1 * full.getHeight()) - y0);
                Path out = cropTarget(file);
                try (NativeImage cropped = new NativeImage(w, h, false)) {
                    full.copyRect(cropped, x0, y0, 0, 0, w, h, false, false);
                    cropped.writeToFile(out);
                }
                Minecraft.getInstance().execute(() -> {
                    refresh();
                    showStatus("sirius_ui.screenshots.cropped", out.getFileName().toString());
                    int index = files.indexOf(out);
                    if (index >= 0) open(index);
                });
            } catch (Exception e) {
                LOGGER.error("Failed to crop {}", file, e);
                Minecraft.getInstance().execute(() -> showStatus("sirius_ui.screenshots.crop_failed"));
            }
        });
    }

    private static Path cropTarget(Path file) {
        String base = file.getFileName().toString().replaceAll("\\.png$", "");
        Path out = file.resolveSibling(base + "_crop.png");
        for (int i = 2; Files.exists(out); i++) out = file.resolveSibling(base + "_crop" + i + ".png");
        return out;
    }

    private boolean viewerClick(double mx, double my) {
        int top = UiKit.HEADER_HEIGHT + 6, bottom = height - 38;
        if (UiKit.backHovered(mx, my)) { closeViewer(); return true; }
        if (UiKit.inside(mx, my, 6, (top + bottom) / 2 - 15, 20, 30) && viewing > 0) { open(viewing - 1); return true; }
        if (UiKit.inside(mx, my, width - 26, (top + bottom) / 2 - 15, 20, 30) && viewing < files.size() - 1) { open(viewing + 1); return true; }
        String[] keys = viewerButtons();
        int bw = viewerButtonWidth(), total = keys.length * bw + (keys.length - 1) * 4;
        int bx = (width - total) / 2;
        for (String key : keys) {
            if (UiKit.inside(mx, my, bx, height - 26, bw, 20)) {
                Path file = files.get(viewing);
                String name = file.getFileName().toString();
                switch (key) {
                    case "favorite" -> meta.toggleFavorite(name);
                    case "tags" -> {
                        GuiCompat.setVisible(tagBox, !GuiCompat.isVisible(tagBox));
                        if (GuiCompat.isVisible(tagBox)) {
                            tagBox.setValue(String.join(", ", meta.tags(name)));
                            setFocused(tagBox);
                            tagBox.setFocused(true);
                        } else {
                            saveTags();
                        }
                    }
                    case "copy_image" -> ImageClipboard.copy(file).thenAccept(ok -> Minecraft.getInstance().execute(() ->
                            showStatus(ok ? "sirius_ui.screenshots.copied" : "sirius_ui.screenshots.copy_failed")));
                    case "crop" -> {
                        cropping = true;
                        cropX0 = cropX1 = cropY0 = cropY1 = 0;
                        GuiCompat.setVisible(tagBox, false);
                    }
                    case "save_crop" -> { if (hasCropSelection()) saveCrop(); }
                    case "cancel_crop" -> cropping = false;
                    case "open" -> McCompat.openFolder(file);
                    case "delete" -> confirmDelete(file);
                    default -> closeViewer();
                }
                return true;
            }
            bx += bw + 4;
        }
        if (cropping && UiKit.inside(mx, my, imgX, imgY, imgW, imgH)) {
            cropDragging = true;
            cropX0 = cropX1 = fracX(mx);
            cropY0 = cropY1 = fracY(my);
            return true;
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
                meta.move(file.getFileName().toString(), null);
                Thumb t = thumbs.remove(file);
                if (t != null && t.id != null) DynamicImage.release(t.id);
                closeViewer();
                refresh();
            }
            McCompat.setScreen(this);
        }, Component.translatable("sirius_ui.screenshots.delete_title"),
                Component.translatable("sirius_ui.screenshots.delete_question", file.getFileName().toString())));
    }

    private void saveTags() {
        if (viewing >= 0 && viewing < files.size()) meta.setTags(files.get(viewing).getFileName().toString(), tagBox.getValue());
        GuiCompat.setVisible(tagBox, false);
        setFocused(null);
    }

    private void closeViewer() {
        if (tagBox != null && GuiCompat.isVisible(tagBox)) saveTags();
        releaseViewer();
        cropping = false;
        viewing = -1;
        updateWidgets();
        applyFilter();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
        double mx = event.x(), my = event.y();
        if (viewing >= 0) {
            if (GuiCompat.isVisible(tagBox) && tagBox.isMouseOver(mx, my)) return super.mouseClicked(event, doubleClick);
            if (viewerClick(mx, my)) { if (!cropDragging) click(); return true; }
            return super.mouseClicked(event, doubleClick);
        }
        if (search.isMouseOver(mx, my)) return super.mouseClicked(event, doubleClick);
        if (UiKit.inside(mx, my, 14, UiKit.HEADER_HEIGHT + 6, 70, 18) || UiKit.inside(mx, my, 86, UiKit.HEADER_HEIGHT + 6, 90, 18)) {
            favoritesOnly = mx >= 86;
            scroll = 0;
            applyFilter();
            click();
            return true;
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
                if (!UiKit.inside(mx, my, x, y, THUMB_W, THUMB_H)) continue;
                click();
                if (UiKit.inside(mx, my, x + THUMB_W - 13, y + 1, 12, 12)) {
                    meta.toggleFavorite(files.get(i).getFileName().toString());
                    if (favoritesOnly) applyFilter();
                } else {
                    open(i);
                }
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (cropDragging) {
            cropX1 = fracX(event.x());
            cropY1 = fracY(event.y());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (cropDragging) {
            cropDragging = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (viewing >= 0 && GuiCompat.isVisible(tagBox)) {
            if (event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN || event.isEscape()) {
                saveTags();
                return true;
            }
            return super.keyPressed(event);
        }
        if (viewing >= 0) {
            if (event.isEscape() && cropping) { cropping = false; return true; }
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
            if (t.id != null) DynamicImage.release(t.id);
        }
        thumbs.clear();
        releaseViewer();
        loader.shutdownNow();
        McCompat.setScreen(parent);
    }
}
