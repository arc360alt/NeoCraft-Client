package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.ChoiceSetting;
import net.alan.gui.hud.setting.ColorSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A bar for every item on cooldown: ender pearls, shields, chorus fruit, wind charges... */
public class CooldownsModule extends HudModule {
    private final ChoiceSetting layout = add(new ChoiceSetting("layout", "sirius_ui.setting.layout", "vertical", "vertical", "horizontal"));
    private final ColorSetting barColor = add(new ColorSetting("bar_color", "sirius_ui.setting.bar_color", 0xFF5599FF));
    private final BoxStyle style = new BoxStyle(this, this::add);

    private record Entry(ItemStack stack, float progress) {}

    public CooldownsModule() {
        super("cooldowns", Category.HUD, false, 0.62F, 0.9F);
    }

    private List<Entry> entries(float delta) {
        List<Entry> list = new ArrayList<>();
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return list;
        ItemCooldowns cooldowns = p.getCooldowns();
        // Items you carry plus the usual cooldown items; one bar per cooldown group
        List<ItemStack> candidates = new ArrayList<>();
        for (int i = 0; i < 9; i++) candidates.add(p.getInventory().getItem(i));
        candidates.add(p.getOffhandItem());
        for (var item : new net.minecraft.world.item.Item[]{Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.SHIELD, Items.WIND_CHARGE, Items.GOAT_HORN}) {
            candidates.add(new ItemStack(item));
        }
        Set<Identifier> seen = new HashSet<>();
        for (ItemStack s : candidates) {
            if (s.isEmpty() || !cooldowns.isOnCooldown(s)) continue;
            if (!seen.add(cooldowns.getCooldownGroup(s))) continue;
            list.add(new Entry(s, cooldowns.getCooldownPercent(s, delta)));
        }
        return list;
    }

    @Override
    public void render(GuiGraphicsExtractor g, float delta, boolean preview) {
        List<Entry> list = entries(delta);
        if (list.isEmpty() && preview && itemsReady()) {
            list = List.of(new Entry(new ItemStack(Items.ENDER_PEARL), 0.6F), new Entry(new ItemStack(Items.SHIELD), 0.3F));
        }
        boolean vertical = layout.is("vertical");
        int cellW = vertical ? 70 : 22, cellH = vertical ? 20 : 26;
        if (list.isEmpty()) { width = vertical ? cellW : cellW * 2; height = cellH; return; }
        width = vertical ? cellW : cellW * list.size();
        height = vertical ? cellH * list.size() : cellH;
        style.box(g, 0, 0, width, height);
        for (int i = 0; i < list.size(); i++) {
            Entry e = list.get(i);
            int x = vertical ? 0 : i * cellW, y = vertical ? i * cellH : 0;
            g.item(e.stack(), x + 2, y + 2);
            int bx = vertical ? x + 21 : x + 3, by = vertical ? y + 8 : y + 20;
            int bw = vertical ? cellW - 25 : cellW - 6;
            g.fill(bx, by, bx + bw, by + 3, 0x80000000);
            g.fill(bx, by, bx + Math.round(bw * e.progress()), by + 3, barColor.get());
        }
    }
}
