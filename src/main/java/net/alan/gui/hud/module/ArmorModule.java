package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.ChoiceSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Worn armour and held items with their durability. */
public class ArmorModule extends HudModule {
    private final ChoiceSetting layout = add(new ChoiceSetting("layout", "sirius_ui.setting.layout", "vertical", "vertical", "horizontal"));
    private final ChoiceSetting durability = add(new ChoiceSetting("durability", "sirius_ui.setting.durability", "percent", "percent", "value", "none"));
    private final BooleanSetting held = add(new BooleanSetting("held", "sirius_ui.setting.show_held", true));
    private final BoxStyle style = new BoxStyle(this, this::add);

    public ArmorModule() {
        super("armor", Category.HUD, false, 1.0F, 0.7F);
    }

    @Override
    public void render(GuiGraphicsExtractor g, float delta, boolean preview) {
        List<ItemStack> items = new ArrayList<>();
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null) {
            if (held.get()) items.add(p.getMainHandItem());
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                items.add(p.getItemBySlot(slot));
            }
            if (held.get()) items.add(p.getOffhandItem());
            items.removeIf(ItemStack::isEmpty);
        }
        if (items.isEmpty() && preview && itemsReady()) {
            items = List.of(new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE),
                    new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS));
        }
        if (items.isEmpty()) { width = 20; height = 20; return; }

        Font font = Minecraft.getInstance().font;
        boolean vertical = layout.is("vertical");
        int textW = 0;
        for (ItemStack s : items) textW = Math.max(textW, font.width(durabilityText(s)));
        int cellW = vertical ? 18 + (textW > 0 ? textW + 4 : 0) : Math.max(18, textW + 2);
        int cellH = vertical ? 18 : 18 + (textW > 0 ? 10 : 0);
        width = (vertical ? cellW : cellW * items.size()) + 4;
        height = (vertical ? cellH * items.size() : cellH) + 4;
        style.box(g, 0, 0, width, height);
        for (int i = 0; i < items.size(); i++) {
            ItemStack s = items.get(i);
            int x = 2 + (vertical ? 0 : i * cellW);
            int y = 2 + (vertical ? i * cellH : 0);
            int ix = vertical ? x : x + (cellW - 16) / 2;
            g.item(s, ix + 1, y + 1);
            String text = durabilityText(s);
            if (text.isEmpty()) continue;
            if (vertical) {
                g.text(font, text, x + 20, y + 5, style.textColor.get(), true);
            } else {
                g.text(font, text, x + (cellW - font.width(text)) / 2, y + 19, style.textColor.get(), true);
            }
        }
    }

    private String durabilityText(ItemStack stack) {
        if (durability.is("none")) return "";
        if (!stack.isDamageableItem()) return stack.getCount() > 1 ? String.valueOf(stack.getCount()) : "";
        int left = stack.getMaxDamage() - stack.getDamageValue();
        return durability.is("value") ? String.valueOf(left) : (left * 100 / Math.max(1, stack.getMaxDamage())) + "%";
    }
}
