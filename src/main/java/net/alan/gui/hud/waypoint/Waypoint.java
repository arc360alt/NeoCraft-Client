package net.alan.gui.hud.waypoint;

import com.google.gson.JsonObject;

/** A named spot in one dimension of one world or server. */
public final class Waypoint {
    /** Colours a new waypoint cycles through (and the colour button steps through). */
    public static final int[] COLORS = {
            0xFF55D6FF, 0xFF4CC86E, 0xFFFFD84C, 0xFFFF8A3D, 0xFFFF5555, 0xFFD36BFF, 0xFFFFFFFF
    };
    public static final int DEATH_COLOR = 0xFFE05555;

    public String name;
    public int x, y, z;
    /** Dimension id, e.g. "minecraft:overworld". */
    public String dimension;
    public int color;
    public boolean visible = true;
    /** The automatic "last death" waypoint; there is at most one per world. */
    public boolean death;

    public Waypoint(String name, int x, int y, int z, String dimension, int color) {
        this.name = name;
        this.x = x;
        this.y = y;
        this.z = z;
        this.dimension = dimension;
        this.color = color;
    }

    public double distanceSq(double px, double py, double pz) {
        double dx = x + 0.5 - px, dy = y + 0.5 - py, dz = z + 0.5 - pz;
        return dx * dx + dy * dy + dz * dz;
    }

    public void cycleColor(int direction) {
        int index = 0;
        for (int i = 0; i < COLORS.length; i++) if (COLORS[i] == color) index = i;
        color = COLORS[Math.floorMod(index + direction, COLORS.length)];
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("name", name);
        json.addProperty("x", x);
        json.addProperty("y", y);
        json.addProperty("z", z);
        json.addProperty("dimension", dimension);
        json.addProperty("color", String.format("#%08X", color));
        json.addProperty("visible", visible);
        if (death) json.addProperty("death", true);
        return json;
    }

    public static Waypoint fromJson(JsonObject json) {
        String color = json.has("color") ? json.get("color").getAsString() : "#FF55D6FF";
        int c;
        try {
            c = (int) Long.parseLong(color.replace("#", ""), 16);
        } catch (NumberFormatException e) {
            c = COLORS[0];
        }
        Waypoint w = new Waypoint(
                json.has("name") ? json.get("name").getAsString() : "Waypoint",
                json.get("x").getAsInt(), json.get("y").getAsInt(), json.get("z").getAsInt(),
                json.has("dimension") ? json.get("dimension").getAsString() : "minecraft:overworld", c);
        w.visible = !json.has("visible") || json.get("visible").getAsBoolean();
        w.death = json.has("death") && json.get("death").getAsBoolean();
        return w;
    }
}
