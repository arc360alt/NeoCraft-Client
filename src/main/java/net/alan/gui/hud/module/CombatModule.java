package net.alan.gui.hud.module;

import net.alan.gui.hud.SessionTracker;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.NumberSetting;
import net.minecraft.client.resources.language.I18n;

/** Reach of your last hit and your current hit combo. */
public class CombatModule extends TextModule {
    private final BooleanSetting showReach = add(new BooleanSetting("show_reach", "sirius_ui.setting.show_reach", true));
    private final BooleanSetting showCombo = add(new BooleanSetting("show_combo", "sirius_ui.setting.show_combo", true));
    private final NumberSetting decimals = add(new NumberSetting("decimals", "sirius_ui.setting.decimals", 2, 0, 3, 1));

    public CombatModule() {
        super("combat", false, 0.5F, 0.62F);
    }

    @Override
    protected String label() { return ""; }

    @Override
    protected String value() {
        StringBuilder sb = new StringBuilder();
        if (showReach.get()) {
            double reach = SessionTracker.lastReach();
            sb.append(I18n.get("sirius_ui.combat.reach")).append(": ")
                    .append(reach < 0 ? "-" : String.format("%." + decimals.getInt() + "f", reach));
        }
        if (showCombo.get()) {
            if (!sb.isEmpty()) sb.append("  ");
            sb.append(I18n.get("sirius_ui.combat.combo")).append(": ").append(SessionTracker.combo());
        }
        return sb.toString();
    }

    @Override
    protected String previewValue() {
        return I18n.get("sirius_ui.combat.reach") + ": 2.87  " + I18n.get("sirius_ui.combat.combo") + ": 3";
    }
}
