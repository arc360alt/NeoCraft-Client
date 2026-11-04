package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;

/** Dropped items lie flat on the ground (blocks sit still) instead of bobbing and spinning. */
public class ItemPhysicsModule extends HudModule {
    public final BooleanSetting flatItems = add(new BooleanSetting("flat_items", "sirius_ui.setting.flat_items", true));
    public final BooleanSetting stillBlocks = add(new BooleanSetting("still_blocks", "sirius_ui.setting.still_blocks", true));

    public ItemPhysicsModule() {
        super("item_physics", Category.VISUAL, false);
    }

    @Override public boolean hasHud() { return false; }
}
