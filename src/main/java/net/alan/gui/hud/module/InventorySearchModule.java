package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/**
 * A search box above chests and inventories; slots that don't match are dimmed. Ctrl+F focuses it.
 * Matches the item name or id; "@minecraft" style queries match the mod. The box lives in InventorySearchMixin.
 */
public class InventorySearchModule extends HudModule {
    public final BooleanSetting keepQuery = add(new BooleanSetting("keep_query", "sirius_ui.setting.search_keep_query", false));
    public final BooleanSetting dimEmpty = add(new BooleanSetting("dim_empty", "sirius_ui.setting.search_dim_empty", true));

    /** Last search, restored on the next open when "keep search" is on. */
    public String lastQuery = "";

    public InventorySearchModule() {
        super("inventory_search", Category.UTILITY, true);
    }

    @Override public boolean hasHud() { return false; }

    public static boolean matches(ItemStack stack, String query) {
        if (stack.isEmpty()) return false;
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return true;
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (q.startsWith("@")) return id.getNamespace().startsWith(q.substring(1));
        return stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)
                || id.getPath().replace('_', ' ').contains(q) || id.getPath().contains(q);
    }
}
