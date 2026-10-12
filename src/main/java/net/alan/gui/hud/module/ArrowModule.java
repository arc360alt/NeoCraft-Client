package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Arrows left in your inventory. */
public class ArrowModule extends HudModule {
    private final BooleanSetting onlyWithBow = add(new BooleanSetting("only_with_bow", "sirius_ui.setting.only_with_bow", true));
    private final BoxStyle style = new BoxStyle(this, this::add);

    public ArrowModule() {
        super("arrow", Category.HUD, false, 0.62F, 1.0F);
    }

    @Override
    public void render(GuiGraphicsExtractor g, float delta, boolean preview) {
        LocalPlayer p = Minecraft.getInstance().player;
        int count = 0;
        if (p != null) {
            Item held = p.getMainHandItem().getItem();
            Item off = p.getOffhandItem().getItem();
            boolean bow = held instanceof BowItem || held instanceof CrossbowItem || off instanceof BowItem || off instanceof CrossbowItem;
            if (onlyWithBow.get() && !bow && !preview) return;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (s.is(Items.ARROW) || s.is(Items.SPECTRAL_ARROW) || s.is(Items.TIPPED_ARROW)) count += s.getCount();
            }
        } else if (preview) {
            count = 64;
        }
        Font font = Minecraft.getInstance().font;
        String text = String.valueOf(count);
        width = 18 + font.width(text) + 6;
        height = 20;
        style.box(g, 0, 0, width, height);
        g.item(new ItemStack(Items.ARROW), 2, 2);
        g.text(font, text, 20, 6, style.textColor.get(), true);
    }
}
