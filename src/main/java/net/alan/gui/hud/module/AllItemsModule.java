package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;

/**
 * All The Items: a searchable, scrollable list of every item next to inventories and crafting blocks.
 * Click an item for its recipes, right-click for what it's used in; in creative (or with cheats) items
 * can be given to yourself. The panel itself lives in {@link net.alan.gui.items.ItemsOverlay}.
 */
public class AllItemsModule extends HudModule {
    public final BooleanSetting everywhere = add(new BooleanSetting("everywhere", "sirius_ui.setting.all_items_everywhere", false));
    public final BooleanSetting keepQuery = add(new BooleanSetting("keep_query", "sirius_ui.setting.search_keep_query", true));

    /** Last search, restored on the next open when "keep search" is on. */
    public String lastQuery = "";

    public AllItemsModule() {
        super("all_items", Category.UTILITY, true);
    }

    @Override public boolean hasHud() { return false; }
}
