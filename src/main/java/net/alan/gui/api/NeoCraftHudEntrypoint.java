package net.alan.gui.api;

/**
 * Fabric entrypoint for adding HUD elements to the NeoCraft HUD editor. Declare it in your
 * fabric.mod.json under {@code "neocraft_ui:hud"}; it is only called when NeoCraft UI is installed,
 * so NeoCraft can stay an optional dependency.
 *
 * <pre>{@code
 * "entrypoints": { "neocraft_ui:hud": [ "com.example.mymod.client.MyNeoCraftHud" ] }
 * }</pre>
 */
public interface NeoCraftHudEntrypoint {
    String KEY = "neocraft_ui:hud";

    /** Register elements here with {@link NeoCraftHudApi}. Runs once on the client during start-up. */
    void registerHudElements();
}
