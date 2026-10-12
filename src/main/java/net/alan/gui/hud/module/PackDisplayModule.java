package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.server.packs.repository.Pack;

import java.util.ArrayList;
import java.util.List;

/** Names of the resource packs you have turned on. */
public class PackDisplayModule extends HudModule {
    private final BoxStyle style = new BoxStyle(this, this::add);

    public PackDisplayModule() {
        super("pack_display", Category.HUD, false, 0.0F, 0.9F);
    }

    @Override
    public void render(GuiGraphicsExtractor g, float delta, boolean preview) {
        List<String> names = new ArrayList<>();
        for (Pack pack : Minecraft.getInstance().getResourcePackRepository().getSelectedPacks()) {
            // Only packs the player added, not the built-in / mod resource packs
            if (pack.getId().startsWith("file/")) names.add(0, pack.getTitle().getString());
        }
        if (names.isEmpty() && !preview) return;
        if (names.isEmpty()) names.add("Default");
        Font font = Minecraft.getInstance().font;
        int textW = 0;
        for (String n : names) textW = Math.max(textW, font.width(n));
        width = textW + 8;
        height = names.size() * 10 + 4;
        style.box(g, 0, 0, width, height);
        for (int i = 0; i < names.size(); i++) {
            g.text(font, names.get(i), 4, 3 + i * 10, style.textColor.get(), true);
        }
    }
}
