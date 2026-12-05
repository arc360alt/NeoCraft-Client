package net.alan.gui.items;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.item.crafting.display.StonecutterRecipeDisplay;

import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Recipes by result ("how do I make this?") and by ingredient ("what is this used for?").
 *
 * <p>In singleplayer every recipe of the world is read from the integrated server, mods' included. On a
 * server the client only ever receives the recipes the player has unlocked, so only those can be shown.
 */
public final class RecipeLookup {
    private static Map<Item, List<RecipeDisplay>> byResult = Map.of();
    private static Map<Item, List<RecipeDisplay>> byInput = Map.of();
    private static List<Object> key;
    private static boolean complete;

    private RecipeLookup() {}

    public static List<RecipeDisplay> recipesFor(ItemStack stack) {
        ensure();
        return byResult.getOrDefault(stack.getItem(), List.of());
    }

    public static List<RecipeDisplay> usesOf(ItemStack stack) {
        ensure();
        return byInput.getOrDefault(stack.getItem(), List.of());
    }

    /** False on servers, where only unlocked recipes are known. */
    public static boolean complete() {
        ensure();
        return complete;
    }

    public static ContextMap context() {
        return SlotDisplayContext.fromLevel(Minecraft.getInstance().level);
    }

    public static void clear() {
        byResult = Map.of();
        byInput = Map.of();
        key = null;
    }

    private static void ensure() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            clear();
            return;
        }
        IntegratedServer server = mc.getSingleplayerServer();
        List<RecipeDisplay> displays = new ArrayList<>();
        List<Object> newKey;
        if (server != null) {
            Collection<RecipeHolder<?>> recipes = server.getRecipeManager().getRecipes();
            newKey = List.of(mc.level, "server", recipes.size());
            if (newKey.equals(key)) return;
            for (RecipeHolder<?> holder : recipes) {
                try {
                    displays.addAll(holder.value().display());
                } catch (RuntimeException ignored) {
                    // A broken modded recipe shouldn't hide all the others
                }
            }
        } else {
            List<RecipeCollection> collections = mc.player.getRecipeBook().getCollections();
            newKey = List.of(mc.level, "book", System.identityHashCode(collections), collections.size());
            if (newKey.equals(key)) return;
            for (RecipeCollection collection : collections) {
                for (RecipeDisplayEntry entry : collection.getRecipes()) displays.add(entry.display());
            }
        }
        index(displays, mc.player.connection.enabledFeatures());
        complete = server != null;
        key = newKey;
    }

    private static void index(List<RecipeDisplay> displays, FeatureFlagSet flags) {
        ContextMap ctx = context();
        Map<Item, Set<RecipeDisplay>> results = new HashMap<>();
        Map<Item, Set<RecipeDisplay>> inputs = new HashMap<>();
        // Tag ingredients repeat a lot (#planks, #logs); resolve each slot display once
        Map<SlotDisplay, List<ItemStack>> resolved = new HashMap<>();
        for (RecipeDisplay display : displays) {
            try {
                if (!display.isEnabled(flags)) continue;
                for (ItemStack s : resolve(display.result(), ctx, resolved)) {
                    results.computeIfAbsent(s.getItem(), k -> new LinkedHashSet<>()).add(display);
                }
                for (SlotDisplay slot : inputs(display)) {
                    for (ItemStack s : resolve(slot, ctx, resolved)) {
                        inputs.computeIfAbsent(s.getItem(), k -> new LinkedHashSet<>()).add(display);
                    }
                }
            } catch (RuntimeException ignored) {
                // Skip a display that can't be resolved rather than failing the whole index
            }
        }
        byResult = freeze(results);
        byInput = freeze(inputs);
    }

    private static List<ItemStack> resolve(SlotDisplay slot, ContextMap ctx, Map<SlotDisplay, List<ItemStack>> cache) {
        return cache.computeIfAbsent(slot, s -> s.resolveForStacks(ctx));
    }

    private static Map<Item, List<RecipeDisplay>> freeze(Map<Item, Set<RecipeDisplay>> map) {
        Map<Item, List<RecipeDisplay>> out = new IdentityHashMap<>();
        map.forEach((item, set) -> out.put(item, List.copyOf(set)));
        return out;
    }

    /** The ingredient slots of a recipe (not its fuel, result or crafting station). */
    public static List<SlotDisplay> inputs(RecipeDisplay display) {
        return switch (display) {
            case ShapedCraftingRecipeDisplay d -> d.ingredients();
            case ShapelessCraftingRecipeDisplay d -> d.ingredients();
            case FurnaceRecipeDisplay d -> List.of(d.ingredient());
            case StonecutterRecipeDisplay d -> List.of(d.input());
            case SmithingRecipeDisplay d -> List.of(d.template(), d.base(), d.addition());
            default -> recordInputs(display);
        };
    }

    /**
     * Modded recipe displays are usually records too: their SlotDisplay fields (other than result, station
     * and fuel) are taken as the ingredients.
     */
    private static List<SlotDisplay> recordInputs(RecipeDisplay display) {
        Class<?> type = display.getClass();
        if (!type.isRecord()) return List.of();
        List<SlotDisplay> out = new ArrayList<>();
        for (RecordComponent c : type.getRecordComponents()) {
            String name = c.getName();
            if (name.equals("result") || name.equals("craftingStation") || name.equals("fuel")) continue;
            try {
                Object value = c.getAccessor().invoke(display);
                if (value instanceof SlotDisplay s) {
                    out.add(s);
                } else if (value instanceof List<?> list) {
                    for (Object o : list) if (o instanceof SlotDisplay s) out.add(s);
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // Not readable: leave this component out
            }
        }
        return out;
    }
}
