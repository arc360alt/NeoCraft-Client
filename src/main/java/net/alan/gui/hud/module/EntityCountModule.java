package net.alan.gui.hud.module;

import net.minecraft.client.Minecraft;

/** Entities loaded around you. */
public class EntityCountModule extends TextModule {

    public EntityCountModule() {
        super("entity_count", false, 0F, 0.42F);
    }

    @Override
    protected String value() {
        if (Minecraft.getInstance().level == null) return null;
        return String.valueOf(Minecraft.getInstance().level.getEntityCount());
    }

    @Override
    protected String previewValue() {
        return "87";
    }
}
