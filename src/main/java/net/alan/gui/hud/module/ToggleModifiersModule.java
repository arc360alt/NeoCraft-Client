package net.alan.gui.hud.module;

import net.alan.gui.hud.setting.BooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;

/** Toggle sprint / toggle sneak, with a status readout. */
public class ToggleModifiersModule extends TextModule {
    private final BooleanSetting toggleSprint = add(new BooleanSetting("toggle_sprint", "sirius_ui.setting.toggle_sprint", true));
    private final BooleanSetting toggleSneak = add(new BooleanSetting("toggle_sneak", "sirius_ui.setting.toggle_sneak", false));

    public ToggleModifiersModule() {
        super("toggle_modifiers", false, 0.0F, 0.95F);
        showLabel.set(false);
    }

    @Override
    public void tick() {
        // Uses vanilla's own toggle options so the behaviour matches vanilla exactly
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.toggleSprint().get() != toggleSprint.get()) mc.options.toggleSprint().set(toggleSprint.get());
        if (mc.options.toggleCrouch().get() != toggleSneak.get()) mc.options.toggleCrouch().set(toggleSneak.get());
    }

    @Override
    protected String value() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return null;
        if (p.isShiftKeyDown()) return state("sneaking", toggleSneak.get());
        if (p.isSprinting()) return state("sprinting", toggleSprint.get());
        return null;
    }

    private static String state(String what, boolean toggled) {
        return I18n.get("sirius_ui.toggle." + what) + " (" + I18n.get(toggled ? "sirius_ui.toggle.toggled" : "sirius_ui.toggle.held") + ")";
    }

    @Override
    protected String previewValue() {
        return state("sprinting", true);
    }
}
