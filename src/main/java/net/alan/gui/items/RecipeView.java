package net.alan.gui.items;

import com.mojang.blaze3d.platform.InputConstants;
import net.alan.gui.hud.screen.UiKit;
import net.alan.gui.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.item.crafting.display.StonecutterRecipeDisplay;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The window that opens when an item is clicked: its recipes or its uses, one card per recipe, with
 * give buttons when the player can give themselves items. Clicking an item in a recipe moves to that
 * item; Backspace or the back arrow goes back.
 */
final class RecipeView {
    enum Mode { RECIPES, USES }

    private record Page(ItemStack focus, Mode mode, int scroll) {}

    /** An item drawn this frame, for tooltips and clicks. */
    private record Hit(int x, int y, ItemStack stack) {}

    private static final int SLOT = 18;
    private static final int CARD_GAP = 4;
    private static final int LABEL_H = 12;
    private static final int BAR_W = 4;

    private final Deque<Page> history = new ArrayDeque<>();
    private final Map<SlotDisplay, List<ItemStack>> resolved = new HashMap<>();
    // Per recipe, so modded recipes (read by reflection) aren't inspected again every frame
    private final Map<RecipeDisplay, List<SlotDisplay>> inputs = new IdentityHashMap<>();
    private final Map<RecipeDisplay, Integer> heights = new IdentityHashMap<>();
    private final List<Hit> hits = new ArrayList<>();
    private ContextMap context;
    private ItemStack focus;
    private Mode mode;
    private List<RecipeDisplay> recipes = List.of();
    private List<RecipeDisplay> uses = List.of();
    private int scroll;
    private boolean draggingBar;

    // Layout of the last frame
    private int x, y, w, h, bodyX, bodyY, bodyW, bodyH, contentH;
    private int giveY = -1;

    RecipeView(ItemStack focus, Mode mode) {
        show(focus, mode, false);
    }

    private void show(ItemStack stack, Mode newMode, boolean remember) {
        if (remember && focus != null) history.push(new Page(focus, mode, scroll));
        focus = stack.copyWithCount(1);
        recipes = RecipeLookup.recipesFor(focus);
        uses = RecipeLookup.usesOf(focus);
        mode = newMode;
        scroll = 0;
        resolved.clear();
        inputs.clear();
        heights.clear();
    }

    private List<RecipeDisplay> current() {
        return mode == Mode.RECIPES ? recipes : uses;
    }

    private void back() {
        Page page = history.pop();
        show(page.focus(), page.mode(), false);
        scroll = page.scroll();
    }

    // ---- layout ----

    private void layout(int screenW, int screenH) {
        w = Math.min(210, screenW - 16);
        h = Math.min(screenH - 16, 270);
        x = (screenW - w) / 2;
        y = (screenH - h) / 2;
        int top = y + 48;
        giveY = -1;
        if (ItemGiver.canGive()) {
            giveY = top;
            top += 20;
        }
        bodyX = x + 6;
        bodyY = top;
        bodyW = w - 12 - BAR_W - 2;
        bodyH = y + h - 6 - bodyY;
    }

    // ---- drawing ----

    void render(GuiGraphicsExtractor g, int screenW, int screenH, int mx, int my) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (context == null) context = RecipeLookup.context();
        layout(screenW, screenH);
        Font font = mc.font;
        hits.clear();

        g.nextStratum();
        g.fill(0, 0, screenW, screenH, 0x90000000);
        UiKit.panel(g, x, y, w, h);

        // Header: back, item, name, close
        int hx = x + 6;
        if (!history.isEmpty()) {
            boolean hover = UiKit.inside(mx, my, x + 4, y + 4, 20, 20);
            g.blitSprite(RenderPipelines.GUI_TEXTURED, UiKit.sprite(hover ? "buttons/options/back_highlighted" : "buttons/options/back"), x + 4, y + 4, 20, 20);
            hx = x + 28;
        }
        g.item(focus, hx, y + 6);
        hits.add(new Hit(hx - 1, y + 5, focus));
        int nameX = hx + 20;
        String name = font.plainSubstrByWidth(focus.getHoverName().getString(), x + w - 22 - nameX);
        g.text(font, name, nameX, y + 10, UiKit.TEXT, true);
        boolean closeHover = UiKit.inside(mx, my, x + w - 18, y + 6, 12, 12);
        g.text(font, "×", x + w - 15, y + 8, closeHover ? 0xFFFFFFFF : UiKit.SUBTLE, true);

        // Recipes / Uses tabs
        int tabW = (w - 16) / 2;
        UiKit.tab(g, x + 6, y + 28, tabW, 16, Component.translatable("sirius_ui.all_items.recipes", recipes.size()), mode == Mode.RECIPES, mx, my);
        UiKit.tab(g, x + 10 + tabW, y + 28, tabW, 16, Component.translatable("sirius_ui.all_items.uses", uses.size()), mode == Mode.USES, mx, my);

        if (giveY >= 0) {
            int max = focus.getMaxStackSize();
            int bw = max > 1 ? tabW : w - 12;
            UiKit.button(g, x + 6, giveY, bw, 16, Component.translatable("sirius_ui.all_items.give", 1), mx, my, true);
            if (max > 1) UiKit.button(g, x + 10 + tabW, giveY, tabW, 16, Component.translatable("sirius_ui.all_items.give", max), mx, my, true);
        }

        // Recipe cards
        List<RecipeDisplay> list = current();
        contentH = 0;
        for (RecipeDisplay d : list) contentH += cardHeight(d) + CARD_GAP;
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        if (list.isEmpty()) {
            drawEmpty(g, font);
        } else {
            boolean mouseInBody = UiKit.inside(mx, my, bodyX, bodyY, bodyW, bodyH);
            g.enableScissor(bodyX, bodyY, bodyX + bodyW, bodyY + bodyH);
            int cy = bodyY - scroll;
            for (RecipeDisplay d : list) {
                int ch = cardHeight(d);
                if (cy + ch >= bodyY && cy <= bodyY + bodyH) drawCard(g, font, d, bodyX, cy, bodyW, ch, mouseInBody ? mx : -1, my);
                cy += ch + CARD_GAP;
            }
            g.disableScissor();
            drawScrollbar(g, mx, my);
        }

        for (Hit hit : hits) {
            if (UiKit.inside(mx, my, hit.x(), hit.y(), SLOT, SLOT) && (hit.y() < bodyY || UiKit.inside(mx, my, bodyX, bodyY, bodyW, bodyH))) {
                g.setTooltipForNextFrame(font, hit.stack(), mx, my);
                break;
            }
        }
    }

    private void drawEmpty(GuiGraphicsExtractor g, Font font) {
        Component text = Component.translatable(mode == Mode.RECIPES ? "sirius_ui.all_items.no_recipes" : "sirius_ui.all_items.no_uses");
        int ty = bodyY + 8;
        g.text(font, text, x + (w - font.width(text)) / 2, ty, UiKit.SUBTLE, true);
        if (!RecipeLookup.complete()) {
            ty += 14;
            for (FormattedCharSequence line : font.split(Component.translatable("sirius_ui.all_items.server_note"), w - 20)) {
                g.text(font, line, x + (w - font.width(line)) / 2, ty, UiKit.MUTED, false);
                ty += 10;
            }
        }
    }

    private int maxScroll() {
        return Math.max(0, contentH - CARD_GAP - bodyH);
    }

    private void drawScrollbar(GuiGraphicsExtractor g, int mx, int my) {
        int max = maxScroll();
        if (max <= 0) return;
        int bx = bodyX + bodyW + 2;
        g.fill(bx, bodyY, bx + BAR_W, bodyY + bodyH, 0x40000000);
        int thumbH = thumbHeight();
        int ty = bodyY + Math.round((bodyH - thumbH) * (scroll / (float) max));
        boolean hover = draggingBar || UiKit.inside(mx, my, bx, bodyY, BAR_W, bodyH);
        g.fill(bx, ty, bx + BAR_W, ty + thumbH, hover ? UiKit.accent() : UiKit.SUBTLE);
    }

    private int thumbHeight() {
        return Math.max(16, bodyH * bodyH / Math.max(bodyH, contentH));
    }

    // ---- recipe cards ----

    private List<SlotDisplay> inputsOf(RecipeDisplay d) {
        return inputs.computeIfAbsent(d, RecipeLookup::inputs);
    }

    private int cardHeight(RecipeDisplay d) {
        return heights.computeIfAbsent(d, k -> LABEL_H + contentHeight(k) + 4);
    }

    private int contentHeight(RecipeDisplay d) {
        return switch (d) {
            case ShapedCraftingRecipeDisplay s -> Math.max(1, s.height()) * SLOT;
            case ShapelessCraftingRecipeDisplay s -> Math.max(1, (s.ingredients().size() + 2) / 3) * SLOT;
            case FurnaceRecipeDisplay f -> 2 * SLOT;
            case StonecutterRecipeDisplay s -> SLOT;
            case SmithingRecipeDisplay s -> SLOT;
            default -> Math.max(1, (inputsOf(d).size() + 3) / 4) * SLOT;
        };
    }

    private void drawCard(GuiGraphicsExtractor g, Font font, RecipeDisplay d, int cx, int cy, int cw, int ch, int mx, int my) {
        Theme.box(g, cx, cy, cx + cw, cy + ch, Theme.remap(0x50000000));
        // Where it's made, e.g. "Crafting Table" or "Smoker"
        ItemStack station = first(d.craftingStation());
        Component label = station.isEmpty() ? Component.translatable("sirius_ui.all_items.recipe") : station.getHoverName();
        if (d instanceof ShapelessCraftingRecipeDisplay) {
            label = Component.translatable("sirius_ui.all_items.shapeless", label);
        }
        g.text(font, font.plainSubstrByWidth(label.getString(), cw - 8), cx + 4, cy + 3, UiKit.MUTED, false);
        int top = cy + LABEL_H;
        int left = cx + 4;
        switch (d) {
            case ShapedCraftingRecipeDisplay s -> {
                for (int r = 0; r < s.height(); r++) {
                    for (int c = 0; c < s.width(); c++) {
                        int i = r * s.width() + c;
                        slot(g, font, left + c * SLOT, top + r * SLOT, i < s.ingredients().size() ? s.ingredients().get(i) : null, mx, my);
                    }
                }
                int gridH = s.height() * SLOT;
                arrowAndResult(g, font, left + 3 * SLOT + 4, top + (gridH - SLOT) / 2, d.result(), mx, my);
            }
            case ShapelessCraftingRecipeDisplay s -> {
                List<SlotDisplay> in = s.ingredients();
                for (int i = 0; i < in.size(); i++) {
                    slot(g, font, left + (i % 3) * SLOT, top + (i / 3) * SLOT, in.get(i), mx, my);
                }
                int gridH = Math.max(1, (in.size() + 2) / 3) * SLOT;
                arrowAndResult(g, font, left + 3 * SLOT + 4, top + (gridH - SLOT) / 2, d.result(), mx, my);
            }
            case FurnaceRecipeDisplay f -> {
                slot(g, font, left, top, f.ingredient(), mx, my);
                slot(g, font, left, top + SLOT, f.fuel(), mx, my);
                int rx = arrowAndResult(g, font, left + SLOT + 4, top + SLOT / 2, d.result(), mx, my);
                String info = String.format(Locale.ROOT, "%.1fs", f.duration() / 20F);
                if (f.experience() > 0) info += String.format(Locale.ROOT, " · %.1f XP", f.experience());
                g.text(font, info, rx + 4, top + SLOT / 2 + 5, UiKit.SUBTLE, false);
            }
            case StonecutterRecipeDisplay s -> {
                slot(g, font, left, top, s.input(), mx, my);
                arrowAndResult(g, font, left + SLOT + 4, top, d.result(), mx, my);
            }
            case SmithingRecipeDisplay s -> {
                slot(g, font, left, top, s.template(), mx, my);
                slot(g, font, left + SLOT, top, s.base(), mx, my);
                slot(g, font, left + 2 * SLOT, top, s.addition(), mx, my);
                arrowAndResult(g, font, left + 3 * SLOT + 4, top, d.result(), mx, my);
            }
            default -> {
                List<SlotDisplay> in = inputsOf(d);
                for (int i = 0; i < in.size(); i++) {
                    slot(g, font, left + (i % 4) * SLOT, top + (i / 4) * SLOT, in.get(i), mx, my);
                }
                int cols = Math.max(1, Math.min(4, in.size()));
                int gridH = Math.max(1, (in.size() + 3) / 4) * SLOT;
                arrowAndResult(g, font, left + cols * SLOT + 4, top + (gridH - SLOT) / 2, d.result(), mx, my);
            }
        }
    }

    /** Arrow then result slot; returns the x just past the result. */
    private int arrowAndResult(GuiGraphicsExtractor g, Font font, int ax, int ay, SlotDisplay result, int mx, int my) {
        int color = 0xFF8A93A3;
        int midY = ay + SLOT / 2;
        g.fill(ax, midY - 1, ax + 12, midY + 1, color);
        for (int i = 0; i < 5; i++) g.fill(ax + 12 + i, midY - 5 + i, ax + 13 + i, midY + 5 - i, color);
        int rx = ax + 22;
        slot(g, font, rx, ay, result, mx, my);
        return rx + SLOT;
    }

    private void slot(GuiGraphicsExtractor g, Font font, int sx, int sy, SlotDisplay display, int mx, int my) {
        UiKit.inset(g, sx, sy, SLOT, SLOT);
        if (display == null) return;
        ItemStack stack = pick(resolve(display));
        if (stack.isEmpty()) return;
        if (UiKit.inside(mx, my, sx, sy, SLOT, SLOT)) g.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, 0x50FFFFFF);
        g.item(stack, sx + 1, sy + 1);
        g.itemDecorations(font, stack, sx + 1, sy + 1);
        hits.add(new Hit(sx, sy, stack));
    }

    private List<ItemStack> resolve(SlotDisplay display) {
        return resolved.computeIfAbsent(display, s -> {
            try {
                return s.resolveForStacks(context);
            } catch (RuntimeException e) {
                return List.of();
            }
        });
    }

    private ItemStack first(SlotDisplay display) {
        List<ItemStack> stacks = resolve(display);
        return stacks.isEmpty() ? ItemStack.EMPTY : stacks.getFirst();
    }

    /** The item a slot shows: the one being looked at if it fits, otherwise cycling through the options. */
    private ItemStack pick(List<ItemStack> stacks) {
        if (stacks.isEmpty()) return ItemStack.EMPTY;
        if (stacks.size() == 1) return stacks.getFirst();
        for (ItemStack s : stacks) if (s.is(focus.getItem())) return s;
        return stacks.get((int) ((System.currentTimeMillis() / 1000) % stacks.size()));
    }

    // ---- input ----

    /** Returns false when the window should close. */
    boolean mouseClicked(double mx, double my, int button) {
        if (!UiKit.inside(mx, my, x, y, w, h)) return false;
        if (UiKit.inside(mx, my, x + w - 18, y + 6, 12, 12)) return false;
        if (!history.isEmpty() && UiKit.inside(mx, my, x + 4, y + 4, 20, 20)) {
            back();
            return true;
        }
        int tabW = (w - 16) / 2;
        if (UiKit.inside(mx, my, x + 6, y + 28, tabW, 16)) {
            setMode(Mode.RECIPES);
            return true;
        }
        if (UiKit.inside(mx, my, x + 10 + tabW, y + 28, tabW, 16)) {
            setMode(Mode.USES);
            return true;
        }
        if (giveY >= 0) {
            int max = focus.getMaxStackSize();
            if (UiKit.inside(mx, my, x + 6, giveY, max > 1 ? tabW : w - 12, 16)) {
                ItemGiver.give(focus, 1);
                return true;
            }
            if (max > 1 && UiKit.inside(mx, my, x + 10 + tabW, giveY, tabW, 16)) {
                ItemGiver.give(focus, max);
                return true;
            }
        }
        if (maxScroll() > 0 && UiKit.inside(mx, my, bodyX + bodyW + 1, bodyY, BAR_W + 2, bodyH)) {
            draggingBar = true;
            dragTo(my);
            return true;
        }
        for (Hit hit : hits) {
            if (!UiKit.inside(mx, my, hit.x(), hit.y(), SLOT, SLOT)) continue;
            if (hit.y() >= bodyY && !UiKit.inside(mx, my, bodyX, bodyY, bodyW, bodyH)) continue;
            if (button == 0 || button == 1) {
                Mode next = button == 0 ? Mode.RECIPES : Mode.USES;
                if (!ItemStack.isSameItemSameComponents(hit.stack().copyWithCount(1), focus) || next != mode) {
                    show(hit.stack(), next, true);
                }
            }
            return true;
        }
        return true;
    }

    private void setMode(Mode m) {
        if (mode == m) return;
        mode = m;
        scroll = 0;
    }

    void mouseDragged(double my) {
        if (draggingBar) dragTo(my);
    }

    boolean mouseReleased() {
        boolean was = draggingBar;
        draggingBar = false;
        return was;
    }

    private void dragTo(double my) {
        int thumbH = thumbHeight();
        float f = (float) ((my - bodyY - thumbH / 2.0) / Math.max(1, bodyH - thumbH));
        scroll = Math.round(Math.max(0, Math.min(1, f)) * maxScroll());
    }

    void mouseScrolled(double amount) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.round(amount * 24)));
    }

    /** Returns false when the window should close. */
    boolean keyPressed(KeyEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.key() == InputConstants.KEY_ESCAPE || mc.options.keyInventory.matches(event)) return false;
        if (event.key() == InputConstants.KEY_BACKSPACE) {
            if (history.isEmpty()) return false;
            back();
        }
        return true;
    }
}
