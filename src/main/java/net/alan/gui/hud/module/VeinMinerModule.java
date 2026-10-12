package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.NumberSetting;
import net.minecraft.network.chat.Component;

/** Crouch while mining an ore to mine the whole vein (singleplayer only). Logic in BlockHarvester. */
public class VeinMinerModule extends HudModule {
    private final NumberSetting maxBlocks = add(new NumberSetting("max_blocks", "sirius_ui.setting.max_blocks", 64, 8, 256, 8));
    private final BooleanSetting requirePickaxe = add(new BooleanSetting("require_pickaxe", "sirius_ui.setting.require_pickaxe", true));
    private final BooleanSetting gatherDrops = add(new BooleanSetting("gather_drops", "sirius_ui.setting.gather_drops", true));
    private final BooleanSetting protectTool = add(new BooleanSetting("protect_tool", "sirius_ui.setting.protect_tool", true));

    public VeinMinerModule() {
        super("vein_miner", Category.UTILITY, false);
    }

    @Override public boolean hasHud() { return false; }
    @Override public Component unavailableReason() { return SingleplayerOnly.reason(); }

    public int maxBlocks() { return maxBlocks.getInt(); }
    public boolean requirePickaxe() { return requirePickaxe.get(); }
    public boolean protectTool() { return protectTool.get(); }
    public boolean gatherDrops() { return gatherDrops.get(); }
}
