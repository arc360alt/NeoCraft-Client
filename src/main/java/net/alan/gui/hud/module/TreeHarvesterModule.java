package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.NumberSetting;
import net.minecraft.network.chat.Component;

/** Crouch while chopping a log to fell the whole tree (singleplayer only). Logic in BlockHarvester. */
public class TreeHarvesterModule extends HudModule {
    private final NumberSetting maxBlocks = add(new NumberSetting("max_blocks", "sirius_ui.setting.max_blocks", 256, 16, 512, 16));
    private final BooleanSetting requireAxe = add(new BooleanSetting("require_axe", "sirius_ui.setting.require_axe", true));
    private final BooleanSetting naturalOnly = add(new BooleanSetting("natural_only", "sirius_ui.setting.natural_trees_only", true));
    private final BooleanSetting breakLeaves = add(new BooleanSetting("break_leaves", "sirius_ui.setting.break_leaves", true));
    private final BooleanSetting gatherDrops = add(new BooleanSetting("gather_drops", "sirius_ui.setting.gather_drops", true));
    private final BooleanSetting protectTool = add(new BooleanSetting("protect_tool", "sirius_ui.setting.protect_tool", true));

    public TreeHarvesterModule() {
        super("tree_harvester", Category.UTILITY, false);
    }

    @Override public boolean hasHud() { return false; }
    @Override public Component unavailableReason() { return SingleplayerOnly.reason(); }

    public int maxBlocks() { return maxBlocks.getInt(); }
    public boolean requireAxe() { return requireAxe.get(); }
    public boolean onlyNaturalTrees() { return naturalOnly.get(); }
    public boolean protectTool() { return protectTool.get(); }
    public boolean breakLeaves() { return breakLeaves.get(); }
    public boolean gatherDrops() { return gatherDrops.get(); }
}
