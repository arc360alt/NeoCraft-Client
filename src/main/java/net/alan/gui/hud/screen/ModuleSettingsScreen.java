package net.alan.gui.hud.screen;

import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.ChoiceSetting;
import net.alan.gui.hud.setting.ColorSetting;
import net.alan.gui.hud.module.KeystrokesModule;
import net.alan.gui.hud.setting.KeyListSetting;
import net.alan.gui.hud.setting.NumberSetting;
import net.alan.gui.hud.setting.Setting;
import net.alan.gui.util.McCompat;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Options for one module, built from its settings. */
public class ModuleSettingsScreen extends Screen {
    private static final int ROW_H = 24;
    private static final int CONTROL_W = 150;

    private final Screen parent;
    private final HudModule module;
    private double scroll;
    private NumberSetting draggingNumber;
    private ColorSetting draggingAlpha;
    private int dragX;
    private int dragW;
    /** One list row: a setting, or (keyIndex >= 0) one entry of a key list setting. */
    private record Row(Setting<?> setting, int keyIndex) {}

    private List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        for (Setting<?> s : module.settings()) {
            if (!s.visible()) continue;
            rows.add(new Row(s, -1));
            if (s instanceof KeyListSetting k) {
                for (int i = 0; i < k.entries().size(); i++) rows.add(new Row(s, i));
            }
        }
        return rows;
    }

    public ModuleSettingsScreen(Screen parent, HudModule module) {
        super(Component.translatable(module.nameKey()));
        this.parent = parent;
        this.module = module;
    }

    private int panelW() { return Math.min(340, width - 28); }
    private int panelX() { return (width - panelW()) / 2; }
    private int listTop() { return 40; }
    private int listBottom() { return height - 36; }
    private int controlX() { return panelX() + panelW() - CONTROL_W - 10; }

    /** Row 0 is the module's on/off switch (when it has one), then one row per setting. */
    private int firstRow() { return module.hasToggle() ? 1 : 0; }

    private int rowY(int row) {
        return listTop() + 6 + row * ROW_H - (int) scroll;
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
        List<Row> rows = rows();
        int contentH = (rows.size() + firstRow()) * ROW_H + 12;
        int viewH = listBottom() - listTop();
        scroll = Math.max(0, Math.min(Math.max(0, contentH - viewH), scroll));

        UiKit.panel(g, panelX(), listTop(), panelW(), Math.min(contentH, viewH));
        g.enableScissor(panelX(), listTop() + 2, panelX() + panelW(), listBottom() - 2);

        int y = rowY(0);
        if (module.hasToggle()) {
            Component unavailable = module.unavailableReason();
            g.text(font, unavailable != null ? unavailable : Component.translatable("sirius_ui.client.enabled"),
                    panelX() + 10, y + 6, unavailable != null ? 0xFFFF8080 : UiKit.TEXT, true);
            UiKit.toggle(g, controlX() + CONTROL_W - 24, y + 4, module.isEnabled(), module.isEnabled() ? 1 : 0);
        }

        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            y = rowY(i + firstRow());
            if (row.keyIndex() >= 0) {
                KeyListSetting.Entry entry = ((KeyListSetting) row.setting()).entries().get(row.keyIndex());
                String keyName = entry.key().getDisplayName().getString();
                String text = entry.alias.isBlank() ? keyName : entry.alias + "  (" + keyName + ")";
                g.text(font, "• " + text, panelX() + 20, y + 6, UiKit.SUBTLE, true);
                UiKit.button(g, controlX() + CONTROL_W - 70, y + 1, 70, 18,
                        Component.translatable("sirius_ui.client.remove"), mx, my, true);
                continue;
            }
            Setting<?> s = row.setting();
            if (i + firstRow() > 0) g.fill(panelX() + 8, y - 2, panelX() + panelW() - 8, y - 1, 0x18FFFFFF);
            g.text(font, Component.translatable(s.nameKey()), panelX() + 10, y + 6, UiKit.TEXT, true);
            drawControl(g, s, controlX(), y + 1, mx, my);
        }
        g.disableScissor();

        int bw = 100;
        UiKit.button(g, width / 2 - bw - 4, height - 26, bw, 20, Component.translatable("sirius_ui.client.reset"), mx, my, true);
        UiKit.button(g, width / 2 + 4, height - 26, bw, 20, Component.translatable("sirius_ui.client.done"), mx, my, true);
        super.extractRenderState(g/*? if <26.4 {*/, mx, my, delta/*?}*/);
    }

    private void drawControl(GuiGraphicsExtractor g, Setting<?> s, int x, int y, int mx, int my) {
        if (s instanceof BooleanSetting b) {
            UiKit.toggle(g, x + CONTROL_W - 24, y + 3, b.get(), b.get() ? 1 : 0);
        } else if (s instanceof NumberSetting n) {
            UiKit.slider(g, x, y, CONTROL_W - 34, 18, n.progress(), mx, my);
            g.text(font, n.display(), x + CONTROL_W - 30, y + 5, UiKit.SUBTLE, true);
        } else if (s instanceof ChoiceSetting c) {
            UiKit.button(g, x, y, CONTROL_W, 18, Component.literal("‹  ").append(Component.translatable(c.optionKey())).append("  ›"), mx, my, true);
        } else if (s instanceof ColorSetting c) {
            g.fill(x, y, x + 18, y + 18, 0xFF000000);
            // Checkerboard behind the swatch so transparency is visible
            for (int cy = 0; cy < 16; cy += 4) for (int cx = 0; cx < 16; cx += 4) {
                g.fill(x + 1 + cx, y + 1 + cy, x + 5 + cx, y + 5 + cy, ((cx + cy) / 4) % 2 == 0 ? 0xFF555555 : 0xFF333333);
            }
            g.fill(x + 1, y + 1, x + 17, y + 17, c.get());
            UiKit.button(g, x + 22, y, 18, 18, Component.literal("‹"), mx, my, true);
            UiKit.button(g, x + 42, y, 18, 18, Component.literal("›"), mx, my, true);
            UiKit.slider(g, x + 64, y, CONTROL_W - 64, 18, c.alpha() / 255.0, mx, my);
        } else if (s instanceof net.alan.gui.hud.setting.ActionSetting a) {
            UiKit.button(g, x, y, CONTROL_W, 18, Component.translatable(a.buttonKey()), mx, my, true);
        } else if (s instanceof KeyListSetting k) {
            UiKit.button(g, x, y, CONTROL_W, 18, Component.translatable("sirius_ui.keystrokes.edit"), mx, my,
                    module instanceof KeystrokesModule);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        if (event.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
        if (UiKit.backHovered(mx, my)) { onClose(); return true; }
        int bw = 100;
        if (UiKit.inside(mx, my, width / 2 - bw - 4, height - 26, bw, 20)) {
            boolean enabled = module.isEnabled();
            module.resetAll();
            module.setEnabled(enabled);
            ClientModules.save();
            ClientSettingsScreen.click();
            return true;
        }
        if (UiKit.inside(mx, my, width / 2 + 4, height - 26, bw, 20)) { ClientSettingsScreen.click(); onClose(); return true; }
        if (my < listTop() || my >= listBottom()) return super.mouseClicked(event, doubleClick);

        int x = controlX();
        if (module.hasToggle() && UiKit.inside(mx, my, x, rowY(0), CONTROL_W, ROW_H) && module.unavailableReason() == null) {
            module.setEnabled(!module.isEnabled());
            ClientSettingsScreen.click();
            return true;
        }
        List<Row> rows = rows();
        for (int i = 0; i < rows.size(); i++) {
            int y = rowY(i + firstRow()) + 1;
            if (!UiKit.inside(mx, my, x, y, CONTROL_W, 18)) continue;
            Row row = rows.get(i);
            Setting<?> s = row.setting();
            if (row.keyIndex() >= 0) {
                if (mx >= x + CONTROL_W - 70) {
                    KeyListSetting k = (KeyListSetting) s;
                    k.remove(k.entries().get(row.keyIndex()));
                    ClientModules.save();
                    ClientSettingsScreen.click();
                }
            } else if (s instanceof net.alan.gui.hud.setting.ActionSetting a) {
                ClientSettingsScreen.click();
                ClientModules.save();
                a.run(this);
            } else if (s instanceof KeyListSetting) {
                if (module instanceof KeystrokesModule keystrokes) {
                    ClientSettingsScreen.click();
                    McCompat.setScreen(new KeystrokesEditorScreen(this, keystrokes));
                }
            } else if (s instanceof BooleanSetting b) {
                b.toggle();
                ClientSettingsScreen.click();
            } else if (s instanceof NumberSetting n) {
                draggingNumber = n;
                dragX = x;
                dragW = CONTROL_W - 34;
                n.setProgress((mx - x - 4) / (dragW - 8));
            } else if (s instanceof ChoiceSetting c) {
                c.cycle(mx < x + CONTROL_W / 2.0 ? -1 : 1);
                ClientSettingsScreen.click();
            } else if (s instanceof ColorSetting c) {
                if (mx < x + 40 && mx >= x + 22) { c.cycle(-1); ClientSettingsScreen.click(); }
                else if (mx < x + 60 && mx >= x + 42) { c.cycle(1); ClientSettingsScreen.click(); }
                else if (mx >= x + 64) {
                    draggingAlpha = c;
                    dragX = x + 64;
                    dragW = CONTROL_W - 64;
                    c.setAlpha((int) Math.round((mx - dragX - 4) / (dragW - 8) * 255));
                }
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (draggingNumber != null) {
            draggingNumber.setProgress((event.x() - dragX - 4) / (dragW - 8));
            return true;
        }
        if (draggingAlpha != null) {
            draggingAlpha.setAlpha((int) Math.round((event.x() - dragX - 4) / (dragW - 8) * 255));
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (draggingNumber != null || draggingAlpha != null) {
            draggingNumber = null;
            draggingAlpha = null;
            ClientModules.save();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= scrollY * 20;
        return true;
    }

    @Override
    public void onClose() {
        module.onSettingsClosed();
        ClientModules.save();
        McCompat.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
