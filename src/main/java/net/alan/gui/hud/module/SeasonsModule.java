package net.alan.gui.hud.module;

import net.alan.gui.compat.SereneSeasonsCompat;
import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.ChoiceSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Serene Seasons: the current season with an icon, how far into it you are and how long until the next.
 * Only registered when Serene Seasons is installed (see ClientModules).
 */
public class SeasonsModule extends HudModule {
    private static final int PAD = 4;

    private final ChoiceSetting icon = add(new ChoiceSetting("icon", "sirius_ui.setting.seasons_icon", "calendar", "calendar", "simple", "none"));
    private final BooleanSetting showPhase = add(new BooleanSetting("show_phase", "sirius_ui.setting.seasons_phase", true));
    private final BooleanSetting colorName = add(new BooleanSetting("color_name", "sirius_ui.setting.seasons_color", true));
    private final BooleanSetting showDay = add(new BooleanSetting("show_day", "sirius_ui.setting.seasons_day", true));
    private final BooleanSetting showDaysLeft = add(new BooleanSetting("show_days_left", "sirius_ui.setting.seasons_days_left", true));
    private final BooleanSetting showYearDay = add(new BooleanSetting("show_year_day", "sirius_ui.setting.seasons_year_day", false));
    private final BooleanSetting showProgress = add(new BooleanSetting("show_progress", "sirius_ui.setting.seasons_progress", true));
    private final BooleanSetting useBiome = add(new BooleanSetting("use_biome", "sirius_ui.setting.seasons_tropical", true));
    private final BoxStyle style = new BoxStyle(this, this::add);

    /** Shown in the HUD editor outside a world. */
    private static final SereneSeasonsCompat.Info SAMPLE =
            new SereneSeasonsCompat.Info(false, "autumn", "mid", "winter", 5, 24, 20, 53, 96, 0.19F, 7);

    public SeasonsModule() {
        super("seasons", Category.HUD, true, 0.0F, 0.35F);
    }

    @Override
    public void render(GuiGraphicsExtractor g, float delta, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        SereneSeasonsCompat.Info info = SereneSeasonsCompat.current(useBiome.get());
        if (info == null && preview) info = SAMPLE;
        if (info == null) {
            // Not in a world, or a dimension without seasons: nothing to show
            width = 110;
            height = 26;
            return;
        }
        Font font = mc.font;

        MutableComponent name = Component.empty();
        if (showPhase.get()) name.append(Component.translatable("sirius_ui.seasons.phase." + info.phaseKey())).append(" ");
        name.append(Component.translatable("sirius_ui.seasons." + info.seasonKey()));
        int nameColor = colorName.get() ? seasonColor(info.seasonKey()) : style.textColor.get();

        List<String> details = new ArrayList<>();
        if (showDay.get()) details.add(Component.translatable("sirius_ui.seasons.day_of", info.dayInSeason(), info.daysPerSeason()).getString());
        if (showDaysLeft.get()) {
            String next = Component.translatable("sirius_ui.seasons." + info.nextSeasonKey()).getString();
            details.add(Component.translatable(info.daysToNext() == 1 ? "sirius_ui.seasons.day_until" : "sirius_ui.seasons.days_until",
                    info.daysToNext(), next).getString());
        }
        if (showYearDay.get()) details.add(Component.translatable("sirius_ui.seasons.year_day", info.dayOfYear(), info.daysPerYear()).getString());
        String detail = String.join("  ·  ", details);

        // ---- measure ----
        boolean hasIcon = !icon.is("none");
        int textX = PAD + (hasIcon ? 20 : 0);
        int textW = Math.max(font.width(name), detail.isEmpty() ? 0 : font.width(detail));
        int textH = 10 + (detail.isEmpty() ? 0 : 10);
        int headH = Math.max(hasIcon ? 16 : 0, textH);
        boolean bar = showProgress.get();
        width = textX + Math.max(textW, bar ? 60 : 0) + PAD;
        height = PAD + headH + (bar ? 5 : 0) + PAD;

        // ---- draw ----
        style.box(g, 0, 0, width, height);
        if (hasIcon) drawIcon(g, info, PAD, PAD + (headH - 16) / 2);
        int ty = PAD + (headH - textH) / 2 + 1;
        g.text(font, name, textX, ty, nameColor, true);
        if (!detail.isEmpty()) g.text(font, detail, textX, ty + 10, 0xFF8A93A3, true);
        if (bar) {
            int by = PAD + headH + 2;
            int bw = width - textX - PAD;
            g.fill(textX, by, textX + bw, by + 3, 0xFF000000);
            int filled = Math.round((bw - 2) * Math.max(0, Math.min(1, info.progress())));
            g.fill(textX + 1, by + 1, textX + bw - 1, by + 2, 0xFF303540);
            if (filled > 0) g.fill(textX + 1, by + 1, textX + 1 + filled, by + 2, seasonColor(info.seasonKey()));
        }
    }

    private void drawIcon(GuiGraphicsExtractor g, SereneSeasonsCompat.Info info, int x, int y) {
        if (icon.is("calendar")) {
            // Serene Seasons' own calendar picture for this part of the year
            String file = info.tropical()
                    ? String.format(Locale.ROOT, "textures/item/calendar_tropical_%02d.png", info.iconIndex())
                    : String.format(Locale.ROOT, "textures/item/calendar_%02d.png", info.iconIndex());
            Identifier tex = Identifier.fromNamespaceAndPath(SereneSeasonsCompat.MOD_ID, file);
            g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 0, 0, 16, 16, 16, 16);
        } else {
            String[] art = SIMPLE_ICONS.getOrDefault(info.seasonKey(), SIMPLE_ICONS.get("summer"));
            int color = seasonColor(info.seasonKey());
            for (int r = 0; r < art.length; r++) {
                for (int c = 0; c < art[r].length(); c++) {
                    char ch = art[r].charAt(c);
                    if (ch == '.') continue;
                    int px = x + 1 + c, py = y + 1 + r;
                    g.fill(px, py, px + 1, py + 1, ch == 'o' ? 0xFF000000 : ch == '*' ? 0xFFFFFFFF : color);
                }
            }
        }
    }

    private static int seasonColor(String season) {
        return switch (season) {
            case "spring" -> 0xFF8BE07A;
            case "summer" -> 0xFFFFD84C;
            case "autumn" -> 0xFFFF9A3D;
            case "winter" -> 0xFFA8DCFF;
            case "wet" -> 0xFF5AB0FF;
            default -> 0xFFE0B84C; // dry
        };
    }

    /** 14x14 pixel icons: '#' season colour, '*' white highlight, 'o' outline. */
    private static final java.util.Map<String, String[]> SIMPLE_ICONS = java.util.Map.of(
            "spring", new String[]{
                    "..............",
                    ".....##.......",
                    "....####......",
                    "..##.##.##....",
                    ".####**####...",
                    "..##.**.##....",
                    "....####......",
                    ".....##.......",
                    "......o.......",
                    "......o..oo...",
                    "......o.oo....",
                    "......oo......",
                    "......o.......",
                    ".............."},
            "summer", new String[]{
                    "......#.......",
                    "..#...#...#...",
                    "...#.....#....",
                    ".....###......",
                    "....#####.....",
                    "#..###*###..#.",
                    "...###**##....",
                    "....#####.....",
                    ".....###......",
                    "...#.....#....",
                    "..#...#...#...",
                    "......#.......",
                    "..............",
                    ".............."},
            "autumn", new String[]{
                    "..........##..",
                    "........####..",
                    "......#####...",
                    "....######....",
                    "...######.....",
                    "..#####*#.....",
                    "..####*##.....",
                    "..###*###.....",
                    "...#*###......",
                    "...*##........",
                    "..o...........",
                    ".o............",
                    "..............",
                    ".............."},
            "winter", new String[]{
                    "......#.......",
                    "....#.#.#.....",
                    ".....###......",
                    "..#...#...#...",
                    "...#..#..#....",
                    "....#.#.#.....",
                    "#############.",
                    "....#.#.#.....",
                    "...#..#..#....",
                    "..#...#...#...",
                    ".....###......",
                    "....#.#.#.....",
                    "......#.......",
                    ".............."},
            "wet", new String[]{
                    "......#.......",
                    "......#.......",
                    ".....###......",
                    ".....###......",
                    "....#####.....",
                    "....#####.....",
                    "...###*###....",
                    "...##*####....",
                    "...##*####....",
                    "....#####.....",
                    ".....###......",
                    "..............",
                    "..............",
                    ".............."},
            "dry", new String[]{
                    "......#.......",
                    "..#...#...#...",
                    "...#.....#....",
                    ".....###......",
                    "....#####.....",
                    "#..###*###..#.",
                    "...###**##....",
                    "....#####.....",
                    ".....###......",
                    "...#.....#....",
                    "..#...#...#...",
                    "......#.......",
                    "..............",
                    ".............."}
    );
}
