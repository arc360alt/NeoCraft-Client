package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.ChoiceSetting;
import net.alan.gui.hud.setting.NumberSetting;
import net.alan.gui.screen.JsonScreen;
import net.alan.gui.theme.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/** Fade, slide or zoom menus in when they open. Applied around a screen's content by ScreenAnimationMixin. */
public class MenuAnimationsModule extends HudModule {
    private final ChoiceSetting style = add(new ChoiceSetting("style", "sirius_ui.setting.animation_style", "fade", "fade", "slide", "zoom", "slide_up"));
    private final NumberSetting duration = add(new NumberSetting("duration", "sirius_ui.setting.animation_duration", 220, 80, 600, 20));
    private final ChoiceSetting scope = add(new ChoiceSetting("scope", "sirius_ui.setting.animation_scope", "neocraft", "neocraft", "all"));

    public MenuAnimationsModule() {
        super("menu_animations", Category.VISUAL, true);
    }

    @Override public boolean hasHud() { return false; }

    public boolean appliesTo(Screen screen) {
        // Chat should just appear; animating it flashes the world behind it
        if (screen instanceof net.minecraft.client.gui.screens.ChatScreen) return false;
        if (scope.is("all")) return true;
        return screen instanceof JsonScreen || screen.getClass().getName().startsWith("net.alan.gui.");
    }

    /** 0..1 eased progress of the opening animation; 1 when finished. */
    public float progress(long openedAt) {
        float t = Math.min(1, (System.currentTimeMillis() - openedAt) / duration.getFloat());
        return 1 - (float) Math.pow(1 - t, 3); // ease-out cubic
    }

    /** Moves/scales the content for this frame; must be followed by {@link #end}. */
    public void begin(GuiGraphicsExtractor g, float p) {
        g.pose().pushMatrix();
        float rest = 1 - p;
        switch (style.get()) {
            case "slide" -> g.pose().translate(rest * 24, 0);
            case "slide_up" -> g.pose().translate(0, rest * 18);
            case "zoom" -> {
                float s = 0.94F + 0.06F * p;
                float cx = g.guiWidth() / 2F, cy = g.guiHeight() / 2F;
                g.pose().translate(cx, cy);
                g.pose().scale(s, s);
                g.pose().translate(-cx, -cy);
            }
            default -> {}
        }
    }

    /** Moves the background part of a screen (e.g. an inventory's panel) the same way as its content. */
    public void beginBackground(GuiGraphicsExtractor g, float p) {
        begin(g, p);
    }

    public void endBackground(GuiGraphicsExtractor g) {
        g.pose().popMatrix();
    }

    /** Restores the pose and fades the content in. */
    public void end(GuiGraphicsExtractor g, float p) {
        g.pose().popMatrix();
        // Over the game world a dark layer reads as a black flash: only "fade" uses one there, and lightly
        boolean inWorld = net.minecraft.client.Minecraft.getInstance().level != null;
        float strength = style.is("fade") ? (inWorld ? 0.45F : 0.9F) : (inWorld ? 0F : 0.5F);
        int alpha = Math.round(255 * (1 - p) * strength);
        if (alpha > 0) g.fill(0, 0, g.guiWidth(), g.guiHeight(), alpha << 24 | (Theme.remap(0xFF0E1014) & 0xFFFFFF));
    }
}
