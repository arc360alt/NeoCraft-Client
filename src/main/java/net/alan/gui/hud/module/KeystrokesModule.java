package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.Trackers;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.ColorSetting;
import net.alan.gui.hud.setting.KeyListSetting;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;

/**
 * WASD, mouse buttons, jump and any custom keys, lighting up while held. Keys sit on a grid of
 * half-key columns ({@link #COL} px) and rows; custom keys can be placed anywhere on it.
 */
public class KeystrokesModule extends HudModule {
    public static final int KEY = 22;
    public static final int GAP = 2;
    /** Width of one grid column: half a key plus half a gap. */
    public static final int COL = (KEY + GAP) / 2;
    public static final int THIN = 12;

    private final BooleanSetting mouse = add(new BooleanSetting("mouse", "sirius_ui.setting.show_mouse", true));
    private final BooleanSetting cps = add(new BooleanSetting("cps", "sirius_ui.setting.show_cps", true));
    private final BooleanSetting space = add(new BooleanSetting("space", "sirius_ui.setting.show_space", true));
    private final KeyListSetting customKeys = add(new KeyListSetting("custom_keys", "sirius_ui.setting.custom_keys", 12));
    private final ColorSetting keyColor = add(new ColorSetting("key_color", "sirius_ui.setting.key_color", 0x99111318));
    private final ColorSetting pressedColor = add(new ColorSetting("pressed_color", "sirius_ui.setting.pressed_color", 0xCCE0E4EA));
    private final ColorSetting textColor = add(new ColorSetting("text_color", "sirius_ui.setting.text_color", 0xFFE0E4EA));
    private final ColorSetting pressedTextColor = add(new ColorSetting("pressed_text_color", "sirius_ui.setting.pressed_text_color", 0xFF111318));

    private final Map<Object, Float> fade = new HashMap<>();

    /** One key on the grid. {@code entry} is null for the built-in keys. */
    public record Slot(Object id, String label, int col, int row, int width, boolean thin, boolean visible,
                       KeyListSetting.Entry entry, BooleanSupplier down) {
        public boolean overlaps(int c, int r, int w) {
            return r == row && c < col + width && col < c + w;
        }
    }

    public KeystrokesModule() {
        super("keystrokes", Category.HUD, false, 0.0F, 0.55F);
    }

    public KeyListSetting customKeys() { return customKeys; }

    /** The built-in keys; hidden ones still reserve their place so custom keys never collide with them. */
    public List<Slot> builtInSlots() {
        Minecraft mc = Minecraft.getInstance();
        boolean showMouse = mouse.get();
        List<Slot> slots = new ArrayList<>();
        slots.add(builtIn("w", "W", 2, 0, 2, false, true, mc.options.keyUp));
        slots.add(builtIn("a", "A", 0, 1, 2, false, true, mc.options.keyLeft));
        slots.add(builtIn("s", "S", 2, 1, 2, false, true, mc.options.keyDown));
        slots.add(builtIn("d", "D", 4, 1, 2, false, true, mc.options.keyRight));
        slots.add(builtIn("lmb", cps.get() ? "LMB " + Trackers.leftCps() : "LMB", 0, 2, 3, false, showMouse, mc.options.keyAttack));
        slots.add(builtIn("rmb", cps.get() ? "RMB " + Trackers.rightCps() : "RMB", 3, 2, 3, false, showMouse, mc.options.keyUse));
        slots.add(builtIn("space", "——", 0, 3, 6, true, space.get(), mc.options.keyJump));
        return slots;
    }

    private static Slot builtIn(String id, String label, int col, int row, int width, boolean thin, boolean visible, KeyMapping mapping) {
        return new Slot(id, label, col, row, width, thin, visible, null, mapping::isDown);
    }

    /** Every key on the grid, placing any custom key that doesn't have a spot yet. */
    public List<Slot> slots() {
        List<Slot> slots = builtInSlots();
        for (KeyListSetting.Entry e : customKeys.entries()) {
            if (!e.placed()) place(e, slots);
            InputConstants.Key key = e.key();
            slots.add(new Slot(e, e.label(), e.col, e.row, e.width, false, true, e, () -> Trackers.isKeyHeld(key)));
        }
        return slots;
    }

    /** True when nothing but {@code ignore} occupies the given cells. */
    public static boolean isFree(List<Slot> slots, int col, int row, int width, KeyListSetting.Entry ignore) {
        for (Slot s : slots) {
            if (s.entry() != null && s.entry() == ignore) continue;
            if (s.overlaps(col, row, width)) return false;
        }
        return true;
    }

    /** New keys go into the first free spot below the built-in keys, sized to fit their name. */
    private static void place(KeyListSetting.Entry e, List<Slot> slots) {
        Font font = Minecraft.getInstance().font;
        int textW = font.width(e.label());
        e.width = textW <= 2 * COL - 6 ? 2 : textW <= 3 * COL - 6 ? 3 : textW <= 4 * COL - 6 ? 4 : 6;
        for (int row = 4; ; row++) {
            for (int col = 0; col + e.width <= 6; col++) {
                if (isFree(slots, col, row, e.width, e)) {
                    e.col = col;
                    e.row = row;
                    return;
                }
            }
        }
    }

    @Override
    public void render(GuiGraphicsExtractor g, float delta, boolean preview) {
        List<Slot> slots = new ArrayList<>();
        for (Slot s : slots()) if (s.visible()) slots.add(s);
        if (slots.isEmpty()) { width = KEY; height = KEY; return; }

        // Rows with only thin keys (the space bar) are shorter; empty rows take no space
        int minCol = Integer.MAX_VALUE, maxCol = Integer.MIN_VALUE;
        TreeMap<Integer, Integer> rowHeights = new TreeMap<>();
        for (Slot s : slots) {
            minCol = Math.min(minCol, s.col());
            maxCol = Math.max(maxCol, s.col() + s.width());
            rowHeights.merge(s.row(), s.thin() ? THIN : KEY, Math::max);
        }
        Map<Integer, Integer> rowY = new HashMap<>();
        int y = 0;
        for (Map.Entry<Integer, Integer> r : rowHeights.entrySet()) {
            rowY.put(r.getKey(), y);
            y += r.getValue() + GAP;
        }

        Font font = Minecraft.getInstance().font;
        for (Slot s : slots) {
            int w = s.width() * COL - GAP;
            int h = s.thin() ? THIN : rowHeights.get(s.row());
            float f = fadeTo(fade.getOrDefault(s.id(), 0F), s.down().getAsBoolean());
            fade.put(s.id(), f);
            drawKey(g, font, (s.col() - minCol) * COL, rowY.get(s.row()), w, h, fit(font, s.label(), w), f);
        }
        width = (maxCol - minCol) * COL - GAP;
        height = y - GAP;
    }

    public static String fit(Font font, String label, int w) {
        if (font.width(label) <= w - 4) return label;
        return font.plainSubstrByWidth(label, w - 4 - font.width("…")) + "…";
    }

    private static float fadeTo(float f, boolean down) {
        return Math.max(0, Math.min(1, f + (down ? 0.35F : -0.15F)));
    }

    private void drawKey(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String label, float f) {
        net.alan.gui.theme.Theme.box(g, x, y, x + w, y + h, ARGB.srgbLerp(f, net.alan.gui.theme.Theme.hud(keyColor.get()), pressedColor.get()));
        int color = ARGB.srgbLerp(f, textColor.get(), pressedTextColor.get());
        g.text(font, label, x + (w - font.width(label)) / 2, y + (h - 7) / 2, color, false);
    }
}
