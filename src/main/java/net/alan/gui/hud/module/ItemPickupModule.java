package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** "Item update" feed: shows items as they are added to (or removed from) your inventory. */
public class ItemPickupModule extends HudModule {
    private final NumberSetting duration = add(new NumberSetting("duration", "sirius_ui.setting.duration_seconds", 3, 1, 10, 0.5));
    private final NumberSetting maxEntries = add(new NumberSetting("max_entries", "sirius_ui.setting.max_entries", 5, 1, 10, 1));
    private final BoxStyle style = new BoxStyle(this, this::add);

    private Map<Item, Integer> lastCounts;
    private final List<Entry> entries = new ArrayList<>();

    private static final class Entry {
        final ItemStack stack;
        int delta;
        long time;
        Entry(ItemStack stack, int delta, long time) { this.stack = stack; this.delta = delta; this.time = time; }
    }

    public ItemPickupModule() {
        super("item_pickup", Category.HUD, false, 1.0F, 0.85F);
    }

    @Override
    public void tick() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) { lastCounts = null; entries.clear(); return; }
        Map<Item, Integer> counts = new HashMap<>();
        Map<Item, ItemStack> samples = new HashMap<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.isEmpty()) continue;
            counts.merge(s.getItem(), s.getCount(), Integer::sum);
            samples.putIfAbsent(s.getItem(), s);
        }
        // Ignore changes while a container is open (moving items around is not a pickup)
        if (lastCounts != null && Minecraft.getInstance().player.containerMenu == Minecraft.getInstance().player.inventoryMenu) {
            long now = System.currentTimeMillis();
            Map<Item, Integer> all = new HashMap<>(lastCounts);
            counts.forEach((k, v) -> all.putIfAbsent(k, 0));
            for (Item item : all.keySet()) {
                int diff = counts.getOrDefault(item, 0) - lastCounts.getOrDefault(item, 0);
                if (diff == 0) continue;
                Entry existing = entries.stream().filter(e -> e.stack.getItem() == item).findFirst().orElse(null);
                if (existing != null) { existing.delta += diff; existing.time = now; }
                else entries.add(0, new Entry(samples.getOrDefault(item, new ItemStack(item)).copyWithCount(1), diff, now));
            }
        }
        lastCounts = counts;
        long expire = System.currentTimeMillis() - (long) (duration.get() * 1000);
        entries.removeIf(e -> e.time < expire || e.delta == 0);
        while (entries.size() > maxEntries.getInt()) entries.remove(entries.size() - 1);
    }

    @Override
    public void render(GuiGraphicsExtractor g, float delta, boolean preview) {
        List<Entry> shown = entries;
        if (shown.isEmpty() && preview && itemsReady()) {
            shown = List.of(new Entry(new ItemStack(Items.OAK_LOG), 12, 0), new Entry(new ItemStack(Items.COBBLESTONE), 3, 0));
        }
        Font font = Minecraft.getInstance().font;
        int textW = 0;
        for (Entry e : shown) textW = Math.max(textW, font.width(label(e)));
        width = 20 + textW + 6;
        height = Math.max(18, shown.size() * 18) + 2;
        if (shown.isEmpty()) return;
        style.box(g, 0, 0, width, height);
        for (int i = 0; i < shown.size(); i++) {
            Entry e = shown.get(i);
            int y = 1 + i * 18;
            g.item(e.stack, 2, y);
            g.text(font, label(e), 20, y + 4, e.delta > 0 ? style.textColor.get() : 0xFFFF7070, true);
        }
    }

    private static String label(Entry e) {
        return (e.delta > 0 ? "+" : "") + e.delta + " " + e.stack.getHoverName().getString();
    }
}
