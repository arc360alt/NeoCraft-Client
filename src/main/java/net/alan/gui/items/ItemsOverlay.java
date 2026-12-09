package net.alan.gui.items;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.alan.gui.client.mixin.AbstractContainerScreenAccessor;
import net.alan.gui.client.mixin.CreativeModeInventoryScreenAccessor;
import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.module.AllItemsModule;
import net.alan.gui.hud.screen.UiKit;
import net.alan.gui.theme.Theme;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.inventory.CrafterScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * All The Items: a panel to the right of inventories and crafting blocks listing every item, with a
 * search box and scrollbar. Left-click an item for its recipes, right-click for its uses; R and U do the
 * same for the item under the mouse anywhere in the screen. Shift-click or middle-click gives a stack when
 * the player can give themselves items.
 *
 * <p>Hooked into screens with Fabric's screen events rather than mixins, so it works the same on every
 * container screen (creative, recipe-book screens and modded ones) and gets input before the screen does.
 */
public final class ItemsOverlay {
    private static final int CELL = 18;
    private static final int PAD = 5;
    private static final int SEARCH_H = 14;
    private static final int BAR_W = 4;
    private static final int FOOTER_H = 12;
    private static final int MAX_COLUMNS = 12;

    private static ItemsOverlay current;

    private final AbstractContainerScreen<?> screen;
    private final EditBox search;
    private List<ItemList.Entry> source = List.of();
    private List<ItemList.Entry> shown = List.of();
    private String shownQuery;
    private int scrollRow;
    private boolean draggingBar;
    private RecipeView view;

    // Layout, recomputed every frame since the recipe book can move the screen without re-initialising it
    private boolean visible;
    private int px, py, pw, ph, cols, rows, gridX, gridY, barX, searchX, searchY, searchW;

    private ItemsOverlay(AbstractContainerScreen<?> screen) {
        this.screen = screen;
        Font font = Minecraft.getInstance().font;
        search = new EditBox(font, 0, 0, 80, 10, Component.translatable("sirius_ui.all_items.search"));
        search.setBordered(false);
        search.setMaxLength(64);
        search.setTextColor(UiKit.TEXT);
        search.setHint(Component.translatable("sirius_ui.all_items.search"));
        AllItemsModule module = module();
        if (module != null && module.keepQuery.get()) search.setValue(module.lastQuery);
        search.setResponder(q -> scrollRow = 0);
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> container) || !shouldShow(container)) {
                if (current != null && current.screen == screen) current = null;
                return;
            }
            // init runs again on resize: keep the search and scroll position for the same screen
            if (current == null || current.screen != screen) current = new ItemsOverlay(container);
            current.hook();
        });
    }

    private static AllItemsModule module() {
        return ClientModules.get("all_items");
    }

    private static boolean shouldShow(AbstractContainerScreen<?> screen) {
        if (!ClientModules.active("all_items") || Minecraft.getInstance().player == null) return false;
        AllItemsModule module = module();
        if (module != null && module.everywhere.get()) return true;
        return screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen
                || screen instanceof CraftingScreen || screen instanceof AbstractFurnaceScreen<?>
                || screen instanceof StonecutterScreen || screen instanceof SmithingScreen || screen instanceof CrafterScreen;
    }

    /** Fabric clears a screen's events on every init, so they are registered again each time. */
    private void hook() {
        ScreenEvents.afterExtract(screen).register((s, g/*? if <26.4 {*/, mx, my, delta/*?}*/) -> render(g, /*? if >=26.4 {*//*g.partialTicks()*//*?} else {*/delta/*?}*/));
        ScreenMouseEvents.allowMouseClick(screen).register((s, e) -> !mouseClicked(e));
        ScreenMouseEvents.allowMouseRelease(screen).register((s, e) -> !mouseReleased());
        ScreenMouseEvents.allowMouseDrag(screen).register((s, e, dx, dy) -> !mouseDragged(e.y()));
        ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, h, v) -> !mouseScrolled(mx, my, v));
        ScreenKeyboardEvents.allowKeyPress(screen).register((s, e) -> !keyPressed(e));
        ScreenEvents.remove(screen).register(s -> removed());
    }

    /** True while the screen under the overlay should not react to the mouse (see ItemsOverlayMouseMixin). */
    public static boolean capturesMouse(Screen screen) {
        ItemsOverlay o = current;
        if (o == null || o.screen != screen) return false;
        if (o.view != null) return true;
        o.layout();
        double[] m = mouse();
        return o.visible && UiKit.inside(m[0], m[1], o.px, o.py, o.pw, o.ph);
    }

    private static double[] mouse() {
        Minecraft mc = Minecraft.getInstance();
        Window window = mc.getWindow();
        return new double[]{mc.mouseHandler.getScaledXPos(window), mc.mouseHandler.getScaledYPos(window)};
    }

    private void layout() {
        AbstractContainerScreenAccessor a = (AbstractContainerScreenAccessor) screen;
        int left = a.sirius$getLeftPos() + a.sirius$getImageWidth() + 6;
        int right = screen.width - 4;
        cols = Math.min(MAX_COLUMNS, (right - left - 2 * PAD - BAR_W - 3) / CELL);
        visible = cols >= 3 && screen.height >= 100;
        if (!visible) return;
        pw = cols * CELL + 2 * PAD + BAR_W + 3;
        px = right - pw;
        py = 4;
        ph = screen.height - 8;
        searchX = px + PAD;
        searchY = py + PAD;
        searchW = pw - 2 * PAD;
        gridX = px + PAD;
        gridY = searchY + SEARCH_H + 4;
        rows = Math.max(1, (py + ph - PAD - FOOTER_H - gridY) / CELL);
        barX = gridX + cols * CELL + 3;
    }

    private void refresh() {
        List<ItemList.Entry> all = ItemList.all();
        String query = search.getValue();
        if (all != source || !query.equals(shownQuery)) {
            source = all;
            shownQuery = query;
            shown = ItemList.filter(all, query);
        }
        scrollRow = Math.max(0, Math.min(scrollRow, maxRow()));
    }

    private int totalRows() {
        return cols <= 0 ? 0 : (shown.size() + cols - 1) / cols;
    }

    private int maxRow() {
        return Math.max(0, totalRows() - rows);
    }

    // ---- drawing ----

    private void render(GuiGraphicsExtractor g, float delta) {
        layout();
        double[] m = mouse();
        int mx = (int) m[0], my = (int) m[1];
        if (visible) {
            refresh();
            drawPanel(g, view == null ? mx : -1, view == null ? my : -1, delta);
        }
        if (view != null) view.render(g, screen.width, screen.height, mx, my);
    }

    private void drawPanel(GuiGraphicsExtractor g, int mx, int my, float delta) {
        Font font = Minecraft.getInstance().font;
        UiKit.panel(g, px, py, pw, ph);

        // Search box
        boolean focused = search.isFocused();
        Theme.box(g, searchX, searchY, searchX + searchW, searchY + SEARCH_H, focused ? UiKit.accent() : Theme.remap(0xFF2A2E36));
        Theme.box(g, searchX + 1, searchY + 1, searchX + searchW - 1, searchY + SEARCH_H - 1, Theme.remap(0xFF0E1014));
        search.setRectangle(searchW - 8, SEARCH_H - 4, searchX + 4, searchY + 3);
        search.extractRenderState(g/*? if <26.4 {*/, mx, my, delta/*?}*/);

        // Item grid: only the visible rows are drawn, however long the list is
        ItemStack hovered = null;
        int start = scrollRow * cols;
        int count = Math.min(rows * cols, shown.size() - start);
        for (int i = 0; i < count; i++) {
            int cx = gridX + (i % cols) * CELL;
            int cy = gridY + (i / cols) * CELL;
            ItemStack stack = shown.get(start + i).stack();
            if (UiKit.inside(mx, my, cx, cy, CELL, CELL)) {
                g.fill(cx, cy, cx + CELL, cy + CELL, 0x50FFFFFF);
                hovered = stack;
            }
            g.item(stack, cx + 1, cy + 1);
        }
        if (shown.isEmpty()) {
            Component none = Component.translatable("sirius_ui.all_items.none");
            g.text(font, none, gridX + (cols * CELL - font.width(none)) / 2, gridY + 6, UiKit.MUTED, false);
        }

        // Scrollbar
        int trackH = rows * CELL;
        g.fill(barX, gridY, barX + BAR_W, gridY + trackH, 0x40000000);
        if (maxRow() > 0) {
            int thumbH = thumbHeight();
            int ty = gridY + Math.round((trackH - thumbH) * (scrollRow / (float) maxRow()));
            boolean hover = draggingBar || UiKit.inside(mx, my, barX - 1, gridY, BAR_W + 2, trackH);
            g.fill(barX, ty, barX + BAR_W, ty + thumbH, hover ? UiKit.accent() : UiKit.SUBTLE);
        }

        // Item count
        Component footer = Component.translatable("sirius_ui.all_items.count", shown.size());
        g.text(font, footer, px + (pw - font.width(footer)) / 2, gridY + trackH + 3, UiKit.MUTED, false);

        if (hovered != null) g.setTooltipForNextFrame(font, hovered, mx, my);
    }

    private int thumbHeight() {
        int trackH = rows * CELL;
        return Math.max(12, trackH * rows / Math.max(rows, totalRows()));
    }

    // ---- input ----

    private ItemStack itemAt(double mx, double my) {
        if (!visible || !UiKit.inside(mx, my, gridX, gridY, cols * CELL, rows * CELL)) return ItemStack.EMPTY;
        int index = (scrollRow + (int) ((my - gridY) / CELL)) * cols + (int) ((mx - gridX) / CELL);
        return index >= 0 && index < shown.size() ? shown.get(index).stack() : ItemStack.EMPTY;
    }

    private void open(ItemStack stack, RecipeView.Mode mode) {
        if (stack.isEmpty()) return;
        setSearchFocused(false);
        view = new RecipeView(stack, mode);
    }

    private void setSearchFocused(boolean focused) {
        search.setFocused(focused);
        // Only one text box may take typing: drop focus from the screen's own (e.g. Inventory Search)
        if (focused) screen.setFocused(null);
    }

    /** Returns true when the click was for the overlay and the screen should not see it. */
    private boolean mouseClicked(MouseButtonEvent e) {
        double mx = e.x(), my = e.y();
        int button = e.button();
        if (view != null) {
            if (!view.mouseClicked(mx, my, button)) view = null;
            return true;
        }
        layout();
        if (!visible) return false;
        if (UiKit.inside(mx, my, searchX, searchY, searchW, SEARCH_H)) {
            if (button == 1) search.setValue("");
            setSearchFocused(true);
            return true;
        }
        if (search.isFocused()) setSearchFocused(false);
        if (!UiKit.inside(mx, my, px, py, pw, ph)) return false;
        if (maxRow() > 0 && UiKit.inside(mx, my, barX - 1, gridY, BAR_W + 2, rows * CELL)) {
            draggingBar = true;
            dragTo(my);
            return true;
        }
        ItemStack stack = itemAt(mx, my);
        if (stack.isEmpty()) return true;
        boolean give = ItemGiver.canGive() && (button == 2 || (button == 0 && e.hasShiftDown()));
        if (give) {
            ItemGiver.give(stack, stack.getMaxStackSize());
        } else if (button == 0) {
            open(stack, RecipeView.Mode.RECIPES);
        } else if (button == 1) {
            open(stack, RecipeView.Mode.USES);
        }
        return true;
    }

    private boolean mouseReleased() {
        if (view != null) {
            view.mouseReleased();
            return true;
        }
        boolean was = draggingBar;
        draggingBar = false;
        return was;
    }

    private boolean mouseDragged(double my) {
        if (view != null) {
            view.mouseDragged(my);
            return true;
        }
        if (!draggingBar) return false;
        dragTo(my);
        return true;
    }

    private void dragTo(double my) {
        int trackH = rows * CELL;
        int thumbH = thumbHeight();
        float f = (float) ((my - gridY - thumbH / 2.0) / Math.max(1, trackH - thumbH));
        scrollRow = Math.round(Math.max(0, Math.min(1, f)) * maxRow());
    }

    private boolean mouseScrolled(double mx, double my, double amount) {
        if (view != null) {
            view.mouseScrolled(amount);
            return true;
        }
        layout();
        if (!visible || !UiKit.inside(mx, my, px, py, pw, ph)) return false;
        scrollRow = Math.max(0, Math.min(maxRow(), scrollRow - (int) Math.signum(amount)));
        return true;
    }

    private boolean keyPressed(KeyEvent e) {
        if (view != null) {
            if (!view.keyPressed(e)) view = null;
            return true;
        }
        if (search.isFocused()) {
            if (e.key() == InputConstants.KEY_ESCAPE || e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_NUMPADENTER) {
                setSearchFocused(false);
            } else {
                search.keyPressed(e);
            }
            // Typing must not close the screen (E) or swap hotbar slots (1-9)
            return true;
        }
        if (!visible || typingElsewhere()) return false;
        if (e.key() == InputConstants.KEY_R || e.key() == InputConstants.KEY_U) {
            ItemStack stack = hoveredStack();
            if (stack.isEmpty()) return false;
            open(stack, e.key() == InputConstants.KEY_R ? RecipeView.Mode.RECIPES : RecipeView.Mode.USES);
            return true;
        }
        return false;
    }

    /** Called from ItemsOverlayCharMixin; returns true when the character was for the overlay. */
    public static boolean charTyped(Screen screen, CharacterEvent e) {
        ItemsOverlay o = current;
        if (o == null || o.screen != screen) return false;
        if (o.view != null) return true;
        if (!o.search.isFocused()) return false;
        o.search.charTyped(e);
        return true;
    }

    /** Whether a text box of the screen itself (Inventory Search, creative search) is taking keys. */
    private boolean typingElsewhere() {
        if (screen.getFocused() instanceof EditBox box && box.isFocused()) return true;
        if (screen instanceof CreativeModeInventoryScreen) {
            CreativeModeTab tab = CreativeModeInventoryScreenAccessor.sirius$getSelectedTab();
            return tab != null && tab.getType() == CreativeModeTab.Type.SEARCH;
        }
        return false;
    }

    /** The item under the mouse: in the panel, or in a slot of the screen. */
    private ItemStack hoveredStack() {
        double[] m = mouse();
        ItemStack stack = itemAt(m[0], m[1]);
        if (!stack.isEmpty()) return stack;
        //? if >=26.4 {
        /*var widget = ((AbstractContainerScreenAccessor) screen).sirius$getHoveredSlot();
        Slot slot = widget == null ? null : widget.slot();
        *///?} else {
        Slot slot = ((AbstractContainerScreenAccessor) screen).sirius$getHoveredSlot();
        //?}
        return slot != null && slot.hasItem() ? slot.getItem() : ItemStack.EMPTY;
    }

    private void removed() {
        AllItemsModule module = module();
        if (module != null) module.lastQuery = search.getValue();
        if (current == this) current = null;
    }

    /** Drops cached lists when leaving a world. */
    public static void resetWorld() {
        current = null;
        ItemList.clear();
        RecipeLookup.clear();
    }
}
