package net.alan.gui.compat;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import sereneseasons.api.season.ISeasonState;
import sereneseasons.api.season.Season;
import sereneseasons.api.season.SeasonHelper;

import java.lang.reflect.Method;

/**
 * The only class that touches Serene Seasons. It is loaded only when that mod is installed
 * (the Seasons module is registered only then), so NeoCraft runs fine without it.
 *
 * <p>Compiled against the 26.1.2 build's API, which every supported build has. {@code hasSeasons}
 * only exists in newer builds, so it is looked up reflectively.
 */
public final class SereneSeasonsCompat {
    public static final String MOD_ID = "sereneseasons";

    /** Everything the HUD module shows, already worked out. Day numbers start at 1. */
    public record Info(boolean tropical, String seasonKey, String phaseKey, String nextSeasonKey,
                       int dayInSeason, int daysPerSeason, int daysToNext,
                       int dayOfYear, int daysPerYear, float progress, int iconIndex) {}

    private static Method hasSeasons;
    private static boolean hasSeasonsLooked;

    private SereneSeasonsCompat() {}

    public static boolean isLoaded() {
        return FabricLoader.getInstance().isModLoaded(MOD_ID);
    }

    /** The season where the player stands, or null outside a world or in a dimension without seasons. */
    public static Info current(boolean useBiome) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return null;
        try {
            if (!hasSeasons(mc.level)) return null;
            ISeasonState state = SeasonHelper.getSeasonState(mc.level);
            if (state == null) return null;
            boolean tropical = useBiome && SeasonHelper.usesTropicalSeasons(mc.level.getBiome(mc.player.blockPosition()));
            return tropical ? tropical(state) : standard(state);
        } catch (Throwable t) {
            // A Serene Seasons build with a different API: show nothing rather than crash the HUD
            return null;
        }
    }

    private static Info standard(ISeasonState state) {
        int day = Math.max(1, state.getDayDuration());
        int seasonLen = Math.max(1, state.getSeasonDuration());
        int cycle = Math.max(1, state.getCycleDuration());
        int t = Math.floorMod(state.getSeasonCycleTicks(), cycle);
        int inSeason = t % seasonLen;
        Season season = state.getSeason();
        Season.SubSeason sub = state.getSubSeason();
        Season next = Season.values()[(season.ordinal() + 1) % Season.values().length];
        return new Info(false,
                season.name().toLowerCase(java.util.Locale.ROOT),
                PHASES[sub.ordinal() % 3],
                next.name().toLowerCase(java.util.Locale.ROOT),
                inSeason / day + 1, Math.max(1, seasonLen / day),
                ceilDiv(seasonLen - inSeason, day),
                t / day + 1, Math.max(1, cycle / day),
                inSeason / (float) seasonLen, sub.ordinal());
    }

    /**
     * Tropical biomes have a dry and a wet season, each three tropical sub-seasons long; one tropical
     * sub-season spans two normal ones and starts on an odd normal sub-season (Serene Seasons' SeasonTime).
     */
    private static Info tropical(ISeasonState state) {
        int day = Math.max(1, state.getDayDuration());
        int sub = Math.max(1, state.getSubSeasonDuration());
        int cycle = Math.max(1, state.getCycleDuration());
        int t = Math.floorMod(state.getSeasonCycleTicks(), cycle);
        int s = t / sub;
        int tropicalIndex = state.getTropicalSeason().ordinal(); // 0-2 dry, 3-5 wet
        int startSub = (s % 2 == 1) ? s : s - 1;
        int inTropicalSub = Math.floorMod(t - startSub * sub, cycle);
        int seasonLen = 6 * sub;
        int inSeason = (tropicalIndex % 3) * 2 * sub + inTropicalSub;
        boolean wet = tropicalIndex >= 3;
        return new Info(true,
                wet ? "wet" : "dry", PHASES[tropicalIndex % 3], wet ? "dry" : "wet",
                inSeason / day + 1, Math.max(1, seasonLen / day),
                ceilDiv(seasonLen - inSeason, day),
                t / day + 1, Math.max(1, cycle / day),
                inSeason / (float) seasonLen, tropicalIndex);
    }

    private static final String[] PHASES = {"early", "mid", "late"};

    private static int ceilDiv(int a, int b) {
        return Math.max(1, (a + b - 1) / b);
    }

    private static boolean hasSeasons(Level level) {
        if (!hasSeasonsLooked) {
            hasSeasonsLooked = true;
            try {
                hasSeasons = SeasonHelper.class.getMethod("hasSeasons", Level.class);
            } catch (NoSuchMethodException e) {
                hasSeasons = null; // older build: every dimension counts as seasonal
            }
        }
        if (hasSeasons == null) return true;
        try {
            return (boolean) hasSeasons.invoke(null, level);
        } catch (Exception e) {
            return true;
        }
    }
}
