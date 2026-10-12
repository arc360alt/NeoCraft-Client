package net.alan.gui.hud.module;

import net.minecraft.client.Minecraft;

/** How long you have been in this world. */
public class SessionTimeModule extends TextModule {
    private long joined = -1;

    public SessionTimeModule() {
        super("session_time", false, 1F, 0.36F);
    }

    @Override
    protected String value() {
        if (joined < 0) return null;
        long s = (System.currentTimeMillis() - joined) / 1000;
        return s >= 3600 ? String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format("%d:%02d", s / 60, s % 60);
    }

    @Override
    protected String previewValue() {
        return "12:34";
    }

    @Override
    public void tick() {
        boolean inWorld = Minecraft.getInstance().level != null;
        if (inWorld && joined < 0) joined = System.currentTimeMillis();
        if (!inWorld) joined = -1;
    }
}
