package net.alan.gui.items;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Every item the player can get, in creative-menu order, built once per world and game mode and then
 * filtered in memory, so searching never touches the registries again.
 *
 * <p>Survival lists what the creative search tab holds (vanilla and modded items, potions, enchanted books
 * and other variants) without operator-only blocks. Creative also lists operator items (command blocks,
 * structure blocks, barriers, ...) and anything registered that no creative tab shows.
 */
public final class ItemList {
    public record Entry(ItemStack stack, String name, String path, String namespace) {}

    private static final ResourceKey<CreativeModeTab> OP_BLOCKS =
            ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("op_blocks"));

    private static List<Entry> cache = List.of();
    private static List<Object> cacheKey;

    private ItemList() {}

    public static List<Entry> all() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return List.of();
        boolean creative = mc.player.isCreative();
        FeatureFlagSet flags = mc.player.connection.enabledFeatures();
        // The same arguments the creative screen uses, so opening it afterwards doesn't rebuild the tabs again
        boolean opTab = mc.player.canUseGameMasterBlocks() && mc.options.operatorItemsTab().get();
        List<Object> key = List.of(mc.level, creative, flags, opTab);
        if (key.equals(cacheKey)) return cache;

        CreativeModeTabs.tryRebuildTabContents(flags, opTab, mc.level.registryAccess());
        Set<Item> opItems = new HashSet<>();
        for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
            if (OP_BLOCKS.equals(BuiltInRegistries.CREATIVE_MODE_TAB.getResourceKey(tab).orElse(null))) {
                for (ItemStack s : tab.getDisplayItems()) opItems.add(s.getItem());
            }
        }

        List<Entry> list = new ArrayList<>();
        Set<Item> listed = new HashSet<>();
        for (ItemStack stack : CreativeModeTabs.searchTab().getDisplayItems()) {
            if (stack.isEmpty() || (!creative && opItems.contains(stack.getItem()))) continue;
            list.add(entry(stack));
            listed.add(stack.getItem());
        }
        if (creative) {
            for (Item item : BuiltInRegistries.ITEM) {
                if (item == Items.AIR || listed.contains(item) || !item.isEnabled(flags)) continue;
                list.add(entry(new ItemStack(item)));
                listed.add(item);
            }
        }
        cache = List.copyOf(list);
        cacheKey = key;
        return cache;
    }

    private static Entry entry(ItemStack stack) {
        ItemStack copy = stack.copyWithCount(1);
        Identifier id = BuiltInRegistries.ITEM.getKey(copy.getItem());
        return new Entry(copy, copy.getHoverName().getString().toLowerCase(Locale.ROOT), id.getPath(), id.getNamespace());
    }

    /**
     * Items whose name or id contains every word of the query. "@mod" words match the mod id instead,
     * so "@create gear" finds gears from Create.
     */
    public static List<Entry> filter(List<Entry> all, String query) {
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return all;
        String[] words = q.split("\\s+");
        List<Entry> out = new ArrayList<>();
        for (Entry e : all) {
            if (matches(e, words)) out.add(e);
        }
        return out;
    }

    private static boolean matches(Entry e, String[] words) {
        for (String w : words) {
            if (w.startsWith("@")) {
                if (!e.namespace().startsWith(w.substring(1))) return false;
            } else if (!e.name().contains(w) && !e.path().contains(w) && !e.path().replace('_', ' ').contains(w)) {
                return false;
            }
        }
        return true;
    }

    /** Forget the cached list, e.g. after leaving a world. */
    public static void clear() {
        cache = List.of();
        cacheKey = null;
    }
}
