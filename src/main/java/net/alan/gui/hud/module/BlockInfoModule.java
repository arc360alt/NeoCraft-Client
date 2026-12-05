package net.alan.gui.hud.module;

import net.alan.gui.hud.FurnaceTracker;
import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.GrowingPlantBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.ComparatorMode;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * "What Am I Looking At": the targeted block, its id, the tools that mine it and whether the held item can;
 * or the targeted mob, its id and how much health it has left.
 */
public class BlockInfoModule extends HudModule {
    // Each tool type from weakest to strongest; the first tier that harvests a block is the one shown
    private static final Item[][] TOOLS = {
            {Items.WOODEN_PICKAXE, Items.GOLDEN_PICKAXE, Items.STONE_PICKAXE, Items.COPPER_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE},
            {Items.WOODEN_AXE, Items.GOLDEN_AXE, Items.STONE_AXE, Items.COPPER_AXE, Items.IRON_AXE, Items.DIAMOND_AXE, Items.NETHERITE_AXE},
            {Items.WOODEN_SHOVEL, Items.GOLDEN_SHOVEL, Items.STONE_SHOVEL, Items.COPPER_SHOVEL, Items.IRON_SHOVEL, Items.DIAMOND_SHOVEL, Items.NETHERITE_SHOVEL},
            {Items.WOODEN_HOE, Items.GOLDEN_HOE, Items.STONE_HOE, Items.COPPER_HOE, Items.IRON_HOE, Items.DIAMOND_HOE, Items.NETHERITE_HOE},
            {Items.WOODEN_SWORD, Items.GOLDEN_SWORD, Items.STONE_SWORD, Items.COPPER_SWORD, Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.NETHERITE_SWORD},
            {Items.SHEARS},
    };
    private static final int PAD = 4;
    private static final int OK = 0xFF4CC86E;
    private static final int BAD = 0xFFE05555;

    private final BooleanSetting showId = add(new BooleanSetting("show_id", "sirius_ui.setting.show_id", true));
    private final BooleanSetting showTools = add(new BooleanSetting("show_tools", "sirius_ui.setting.show_tools", true));
    private final BooleanSetting showHarvest = add(new BooleanSetting("show_harvest", "sirius_ui.setting.show_harvest", true));
    private final BooleanSetting showGrowth = add(new BooleanSetting("show_growth", "sirius_ui.setting.show_growth", true));
    private final BooleanSetting showDetails = add(new BooleanSetting("show_details", "sirius_ui.setting.show_block_details", true));
    private final BooleanSetting showEntities = add(new BooleanSetting("show_entities", "sirius_ui.setting.show_entities", true));
    private final BooleanSetting showHealth = add(new BooleanSetting("show_health", "sirius_ui.setting.show_health", true));
    private final NumberSetting entityRange = add(new NumberSetting("entity_range", "sirius_ui.setting.entity_range", 16, 3, 64, 1));
    private final BooleanSetting showArmor = add(new BooleanSetting("show_armor", "sirius_ui.setting.show_target_armor", true));
    private final BooleanSetting showLastHit = add(new BooleanSetting("show_last_hit", "sirius_ui.setting.show_last_hit", true));
    private final NumberSetting lastHitSeconds = add(new NumberSetting("last_hit_seconds", "sirius_ui.setting.last_hit_seconds", 5, 1, 30, 1));
    private final BooleanSetting showFurnace = add(new BooleanSetting("show_furnace", "sirius_ui.setting.show_furnace", true));
    private final BoxStyle style = new BoxStyle(this, this::add);

    /** One extra line about the block: text, and a progress bar in front of it when progress >= 0. */
    private record Detail(Component text, float progress, int color) {}

    private static final int DETAIL_H = 11;
    private static final int BAR_W = 50;

    // Tool list only changes with the target, so it isn't rebuilt every frame
    private BlockState cachedState;
    private List<ItemStack> cachedTools = List.of();

    public BlockInfoModule() {
        super("block_info", Category.HUD, false, 0.5F, 0.02F);
    }

    @Override
    public void render(GuiGraphicsExtractor g, float delta, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        if (showEntities.get()) {
            Entity target = targetedEntity(mc, delta);
            if (target != null) {
                renderEntity(g, mc, target, false);
                return;
            }
        }
        // Nothing under the crosshair: keep showing the mob you just hit for a few seconds
        Entity lastHit = recentTarget(mc);
        boolean lookingAtBlock = mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK;
        if (lastHit != null && !lookingAtBlock) {
            renderEntity(g, mc, lastHit, true);
            return;
        }
        BlockState state = null;
        BlockPos pos = null;
        if (mc.level != null && mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK) {
            pos = ((BlockHitResult) mc.hitResult).getBlockPos();
            state = mc.level.getBlockState(pos);
            if (state.isAir()) state = null;
        }
        if (state == null && preview) state = Blocks.DIAMOND_ORE.defaultBlockState();
        if (state == null) {
            // Nothing targeted: draw nothing, but keep a size so the HUD editor can place it
            width = 120;
            height = 26;
            return;
        }

        Font font = mc.font;
        ItemStack icon = pos != null ? state.getCloneItemStack(mc.level, pos, false) : ItemStack.EMPTY;
        if (icon.isEmpty()) icon = stack(state.getBlock().asItem());

        Component name = state.getBlock().getName();
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        float hardness = pos != null ? state.getDestroySpeed(mc.level, pos) : 3.0F;
        boolean unbreakable = hardness < 0;
        List<ItemStack> tools = tools(state);

        ItemStack held = mc.player != null ? mc.player.getMainHandItem() : ItemStack.EMPTY;
        boolean canHarvest = !unbreakable && (!state.requiresCorrectToolForDrops() || held.isCorrectToolForDrops(state));

        // ---- measure ----
        int textX = PAD + 20;
        int lines = 1 + (showId.get() ? 1 : 0);
        int textW = font.width(name);
        if (showId.get()) textW = Math.max(textW, font.width(id));
        int toolRowW = 0;
        Component toolLabel = Component.translatable("sirius_ui.block_info.tools");
        Component noTool = Component.translatable(unbreakable ? "sirius_ui.block_info.unbreakable" : "sirius_ui.block_info.any_tool");
        boolean toolRow = showTools.get() || showHarvest.get();
        if (toolRow) {
            if (showTools.get()) {
                toolRowW += font.width(toolLabel) + 3;
                toolRowW += tools.isEmpty() || unbreakable ? font.width(noTool) : tools.size() * 17;
            }
            if (showHarvest.get()) toolRowW += (showTools.get() ? 10 : 0) + 18 + 10;
        }
        int textH = lines * 10;
        int iconH = 18;
        int headH = Math.max(iconH, textH);
        // Growth of crops and other block-specific state (honey level, redstone power, note, ...)
        List<Detail> details = details(state);
        int detailsH = details.isEmpty() ? 0 : details.size() * DETAIL_H + 2;
        int detailsW = 0;
        for (Detail d : details) detailsW = Math.max(detailsW, (d.progress() >= 0 ? BAR_W + 5 : 0) + font.width(d.text()));
        // Furnace, smoker, blast furnace: what is cooking and how long is left
        FurnaceTracker.Snapshot furnace = null;
        boolean furnaceRow = false;
        if (showFurnace.get() && state.getBlock() instanceof AbstractFurnaceBlock) {
            furnaceRow = true;
            if (pos != null) furnace = FurnaceTracker.get(pos);
        }
        Component furnaceText = furnaceRow ? furnaceStatus(mc, state, furnace) : Component.empty();
        int furnaceW = furnaceRow ? (furnace != null ? 18 + 4 + 34 + 4 + 18 + 8 + 12 + 4 : 0) + font.width(furnaceText) : 0;
        width = Math.max(Math.max(Math.max(textX + textW, PAD + toolRowW), PAD + furnaceW), PAD + detailsW) + PAD;
        height = PAD + headH + detailsH + (toolRow ? 18 + 2 : 0) + (furnaceRow ? 20 : 0) + PAD - 1;

        // ---- draw ----
        style.box(g, 0, 0, width, height);
        if (!icon.isEmpty()) g.item(icon, PAD, PAD + (headH - 16) / 2);
        int ty = PAD + (headH - textH) / 2 + 1;
        g.text(font, name, textX, ty, style.textColor.get(), true);
        if (showId.get()) g.text(font, id, textX, ty + 10, 0xFF8A93A3, true);

        if (!details.isEmpty()) {
            int y = PAD + headH + 2;
            g.fill(PAD, y - 1, width - PAD, y, 0x22FFFFFF);
            y += 2;
            for (Detail d : details) {
                int x = PAD;
                if (d.progress() >= 0) {
                    g.fill(x, y + 2, x + BAR_W, y + 7, 0xFF000000);
                    g.fill(x + 1, y + 3, x + BAR_W - 1, y + 6, 0xFF303540);
                    int filled = Math.round((BAR_W - 2) * Math.min(1, d.progress()));
                    if (filled > 0) g.fill(x + 1, y + 3, x + 1 + filled, y + 6, d.color());
                    x += BAR_W + 5;
                }
                g.text(font, d.text(), x, y + 1, d.color(), true);
                y += DETAIL_H;
            }
        }

        if (toolRow) {
            int x = PAD;
            int y = PAD + headH + 2 + detailsH;
            g.fill(PAD, y - 1, width - PAD, y, 0x22FFFFFF);
            if (showTools.get()) {
                g.text(font, toolLabel, x, y + 5, 0xFF8A93A3, true);
                x += font.width(toolLabel) + 3;
                if (tools.isEmpty() || unbreakable) {
                    g.text(font, noTool, x, y + 5, unbreakable ? BAD : style.textColor.get(), true);
                    x += font.width(noTool);
                } else {
                    for (ItemStack tool : tools) {
                        g.item(tool, x, y + 1);
                        x += 17;
                    }
                }
                x += 10;
            }
            if (showHarvest.get()) {
                // The held item with a tick or cross: does breaking it with this drop the block?
                if (held.isEmpty()) {
                    g.fill(x + 3, y + 4, x + 13, y + 14, 0x33FFFFFF);
                } else {
                    g.item(held, x, y + 1);
                }
                g.text(font, canHarvest ? "✔" : "✘", x + 18, y + 5, canHarvest ? OK : BAD, true);
            }
        }
        if (furnaceRow) {
            int y = PAD + headH + 2 + detailsH + (toolRow ? 20 : 0);
            g.fill(PAD, y - 1, width - PAD, y, 0x22FFFFFF);
            drawFurnace(g, font, mc, state, furnace, PAD, y + 1, furnaceText);
        }
    }

    // ---- block details ----

    private List<Detail> details(BlockState state) {
        List<Detail> out = new ArrayList<>();
        if (showGrowth.get()) {
            Detail growth = growth(state);
            if (growth != null) out.add(growth);
        }
        if (showDetails.get()) blockState(state, out);
        return out;
    }

    /** How far a crop, stem, sapling or other plant has grown; null for anything that isn't a plant. */
    private static Detail growth(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof AttachedStemBlock) return done(Component.translatable("sirius_ui.block_info.grown"));
        int age, max;
        if (block instanceof CropBlock crop) {
            // Covers vanilla crops and nearly every modded crop
            age = crop.getAge(state);
            max = crop.getMaxAge();
        } else if (block instanceof SaplingBlock && state.hasProperty(BlockStateProperties.STAGE)) {
            age = state.getValue(BlockStateProperties.STAGE);
            max = maxOf(BlockStateProperties.STAGE);
        } else if (block instanceof CactusBlock || block instanceof SugarCaneBlock || block instanceof GrowingPlantBlock
                || block instanceof BambooStalkBlock || block instanceof ChorusFlowerBlock) {
            // Their "age" is a hidden timer until the next block grows, not visible growth
            return null;
        } else if (block instanceof BonemealableBlock || block instanceof NetherWartBlock || block instanceof VegetationBlock) {
            IntegerProperty ageProperty = ageProperty(state);
            if (ageProperty == null) return null;
            age = state.getValue(ageProperty);
            max = maxOf(ageProperty);
        } else {
            return null;
        }
        if (max <= 0) return null;
        // Sweet berries can be picked from age 2
        boolean ready = age >= max || (block instanceof SweetBerryBushBlock && age >= 2);
        float progress = age / (float) max;
        if (age >= max) return new Detail(Component.translatable("sirius_ui.block_info.grown"), 1, OK);
        Component text = ready
                ? Component.translatable("sirius_ui.block_info.growth_ready", Math.round(progress * 100), age, max)
                : Component.translatable("sirius_ui.block_info.growth", Math.round(progress * 100), age, max);
        return new Detail(text, progress, ready ? OK : 0xFFE0B84C);
    }

    private static Detail done(Component text) {
        return new Detail(text, 1, OK);
    }

    private static IntegerProperty ageProperty(BlockState state) {
        for (Property<?> p : state.getProperties()) {
            if (p instanceof IntegerProperty ip && p.getName().equals("age")) return ip;
        }
        return null;
    }

    private static int maxOf(IntegerProperty p) {
        int max = 0;
        for (int v : p.getPossibleValues()) max = Math.max(max, v);
        return max;
    }

    /** Readouts for block states that change how a block behaves: fill levels, redstone, note, ... */
    private static void blockState(BlockState state, List<Detail> out) {
        level(state, BlockStateProperties.MOISTURE, "moisture", out);
        level(state, BlockStateProperties.LEVEL_HONEY, "honey", out);
        level(state, BlockStateProperties.LEVEL_COMPOSTER, "compost", out);
        level(state, BlockStateProperties.LEVEL_CAULDRON, "cauldron", out);
        level(state, BlockStateProperties.RESPAWN_ANCHOR_CHARGES, "charges", out);
        level(state, BlockStateProperties.HATCH, "hatch", out);
        level(state, BlockStateProperties.DRIED_GHAST_HYDRATION_LEVELS, "hydration", out);
        level(state, BlockStateProperties.LAYERS, "layers", out);
        if (state.hasProperty(BlockStateProperties.BITES)) {
            int max = maxOf(BlockStateProperties.BITES) + 1;
            int left = max - state.getValue(BlockStateProperties.BITES);
            out.add(new Detail(Component.translatable("sirius_ui.block_info.slices", left, max), left / (float) max, TEXT));
        }
        count(state, BlockStateProperties.CANDLES, "candles", out);
        count(state, BlockStateProperties.PICKLES, "pickles", out);
        count(state, BlockStateProperties.EGGS, "eggs", out);
        count(state, BlockStateProperties.FLOWER_AMOUNT, "amount", out);
        count(state, BlockStateProperties.SEGMENT_AMOUNT, "amount", out);
        if (state.hasProperty(BlockStateProperties.POWER)) {
            int power = state.getValue(BlockStateProperties.POWER);
            out.add(new Detail(Component.translatable("sirius_ui.block_info.power", power), power / 15F, power > 0 ? 0xFFFF5555 : TEXT));
        }
        if (state.hasProperty(BlockStateProperties.DELAY)) {
            out.add(text(Component.translatable("sirius_ui.block_info.delay", state.getValue(BlockStateProperties.DELAY))));
        }
        if (state.hasProperty(BlockStateProperties.MODE_COMPARATOR)) {
            boolean subtract = state.getValue(BlockStateProperties.MODE_COMPARATOR) == ComparatorMode.SUBTRACT;
            out.add(text(Component.translatable(subtract ? "sirius_ui.block_info.mode_subtract" : "sirius_ui.block_info.mode_compare")));
        }
        if (state.hasProperty(BlockStateProperties.NOTE) && state.hasProperty(BlockStateProperties.NOTEBLOCK_INSTRUMENT)) {
            int note = state.getValue(BlockStateProperties.NOTE);
            String instrument = pretty(state.getValue(BlockStateProperties.NOTEBLOCK_INSTRUMENT).getSerializedName());
            out.add(text(Component.translatable("sirius_ui.block_info.note", noteName(note), note, instrument)));
        }
        int books = 0;
        boolean shelf = false;
        for (BooleanProperty slot : new BooleanProperty[]{BlockStateProperties.SLOT_0_OCCUPIED, BlockStateProperties.SLOT_1_OCCUPIED,
                BlockStateProperties.SLOT_2_OCCUPIED, BlockStateProperties.SLOT_3_OCCUPIED, BlockStateProperties.SLOT_4_OCCUPIED,
                BlockStateProperties.SLOT_5_OCCUPIED}) {
            if (!state.hasProperty(slot)) continue;
            shelf = true;
            if (state.getValue(slot)) books++;
        }
        if (shelf) out.add(new Detail(Component.translatable("sirius_ui.block_info.books", books, 6), books / 6F, TEXT));
        flag(state, BlockStateProperties.BERRIES, "berries", out);
        flag(state, BlockStateProperties.HAS_RECORD, "has_record", out);
        flag(state, BlockStateProperties.HAS_BOOK, "has_book", out);
        flag(state, BlockStateProperties.INVERTED, "inverted", out);
        if (!state.hasProperty(BlockStateProperties.POWER)) flag(state, BlockStateProperties.POWERED, "powered", out);
        // Furnaces show their own progress row; for them "lit" says nothing new
        if (!(state.getBlock() instanceof AbstractFurnaceBlock)) flag(state, BlockStateProperties.LIT, "lit", out);
        flag(state, BlockStateProperties.WATERLOGGED, "waterlogged", out);
    }

    private static final int TEXT = 0xFFE0E4EA;

    private static Detail text(Component text) {
        return new Detail(text, -1, TEXT);
    }

    /** A fill level with a bar, e.g. "Honey 3/5"; full is shown in green. */
    private static void level(BlockState state, IntegerProperty p, String key, List<Detail> out) {
        if (!state.hasProperty(p)) return;
        int value = state.getValue(p), max = maxOf(p);
        if (max <= 0) return;
        out.add(new Detail(Component.translatable("sirius_ui.block_info." + key, value, max), value / (float) max, value >= max ? OK : TEXT));
    }

    private static void count(BlockState state, IntegerProperty p, String key, List<Detail> out) {
        if (!state.hasProperty(p)) return;
        out.add(text(Component.translatable("sirius_ui.block_info." + key, state.getValue(p), maxOf(p))));
    }

    /** A yes/no state, only mentioned while it is on. */
    private static void flag(BlockState state, BooleanProperty p, String key, List<Detail> out) {
        if (state.hasProperty(p) && state.getValue(p)) out.add(text(Component.translatable("sirius_ui.block_info." + key)));
    }

    private static final String[] NOTES = {"F#", "G", "G#", "A", "A#", "B", "C", "C#", "D", "D#", "E", "F"};

    /** Note block pitch 0..24 as a note name: 0 is F#3, 24 is F#5. */
    private static String noteName(int note) {
        return NOTES[note % 12] + (3 + (note + 6) / 12);
    }

    private static String pretty(String id) {
        StringBuilder b = new StringBuilder();
        for (String word : id.split("_")) {
            if (word.isEmpty()) continue;
            if (!b.isEmpty()) b.append(' ');
            b.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return b.toString();
    }

    // ---- furnaces ----

    /**
     * {lit time, cook progress, items left in the input}, moved on by the time since the reading
     * (on servers the reading is from when the furnace was last opened, so this is an estimate).
     */
    private static int[] furnaceTimes(Minecraft mc, BlockState state, FurnaceTracker.Snapshot f) {
        int lit = f.litTime(), cook = f.cookProgress(), input = f.input().getCount();
        if (!FurnaceTracker.isLive() && mc.level != null) {
            long elapsed = Math.max(0, mc.level.getGameTime() - f.gameTime());
            boolean burning = state.hasProperty(AbstractFurnaceBlock.LIT) && state.getValue(AbstractFurnaceBlock.LIT);
            lit = (int) Math.max(0, lit - elapsed);
            if (burning && input > 0 && f.cookTotal() > 0) {
                long raw = cook + elapsed;
                input = (int) Math.max(0, input - raw / f.cookTotal());
                cook = input > 0 ? (int) (raw % f.cookTotal()) : 0;
            }
        }
        return new int[]{lit, cook, input};
    }

    private static Component furnaceStatus(Minecraft mc, BlockState state, FurnaceTracker.Snapshot f) {
        if (f == null) return Component.translatable("sirius_ui.block_info.furnace_unknown");
        boolean burning = state.hasProperty(AbstractFurnaceBlock.LIT) && state.getValue(AbstractFurnaceBlock.LIT);
        if (!burning || f.input().isEmpty() || f.cookTotal() <= 0) return Component.translatable("sirius_ui.block_info.furnace_idle");
        int[] t = furnaceTimes(mc, state, f);
        if (t[2] <= 0) return Component.translatable("sirius_ui.block_info.furnace_idle");
        int left = Math.max(0, f.cookTotal() - t[1]);
        // The current item plus every one still waiting in the input slot
        int total = left + (t[2] - 1) * f.cookTotal();
        String time = formatTicks(total);
        return Component.translatable(FurnaceTracker.isLive() ? "sirius_ui.block_info.furnace_left" : "sirius_ui.block_info.furnace_left_estimate", time);
    }

    private static String formatTicks(int ticks) {
        int seconds = (ticks + 19) / 20;
        return seconds >= 60 ? seconds / 60 + "m " + seconds % 60 + "s" : seconds + "s";
    }

    private void drawFurnace(GuiGraphicsExtractor g, Font font, Minecraft mc, BlockState state, FurnaceTracker.Snapshot f,
                             int x, int y, Component status) {
        if (f == null) {
            g.text(font, status, x, y + 5, 0xFF8A93A3, true);
            return;
        }
        int[] t = furnaceTimes(mc, state, f);
        // input -> progress -> output
        ItemStack input = t[2] > 0 ? f.input().copyWithCount(t[2]) : ItemStack.EMPTY;
        if (input.isEmpty()) g.fill(x + 3, y + 3, x + 13, y + 13, 0x33FFFFFF); else g.item(input, x, y);
        g.itemDecorations(font, input, x, y);
        int bx = x + 22, by = y + 6;
        float progress = f.cookTotal() > 0 && !input.isEmpty() ? Math.min(1, t[1] / (float) f.cookTotal()) : 0;
        g.fill(bx, by, bx + 34, by + 5, 0xFF000000);
        g.fill(bx + 1, by + 1, bx + 33, by + 4, 0xFF303540);
        int filled = Math.round(32 * progress);
        if (filled > 0) g.fill(bx + 1, by + 1, bx + 1 + filled, by + 4, 0xFFE0E4EA);
        int ox = bx + 38;
        if (f.output().isEmpty()) g.fill(ox + 3, y + 3, ox + 13, y + 13, 0x33FFFFFF); else g.item(f.output(), ox, y);
        g.itemDecorations(font, f.output(), ox, y);
        // Flame: how much of the current fuel is left
        int fx = ox + 18 + 8;
        float fuel = f.litDuration() > 0 ? Math.min(1, t[0] / (float) f.litDuration()) : 0;
        g.fill(fx, y + 2, fx + 8, y + 14, 0xFF000000);
        g.fill(fx + 1, y + 3, fx + 7, y + 13, 0xFF303540);
        int flame = Math.round(10 * fuel);
        if (flame > 0) g.fill(fx + 1, y + 13 - flame, fx + 7, y + 13, 0xFFFF9A3D);
        g.text(font, status, fx + 12, y + 5, progress > 0 ? 0xFFE0E4EA : 0xFF8A93A3, true);
    }

    /** The mob you hit last, while it is alive, nearby and was hit within the configured time. */
    private Entity recentTarget(Minecraft mc) {
        if (!showLastHit.get() || mc.level == null || mc.player == null) return null;
        Entity e = net.alan.gui.hud.SessionTracker.lastTarget();
        if (e == null || e.isRemoved() || e.level() != mc.level) return null;
        if (e instanceof LivingEntity l && l.isDeadOrDying()) return null;
        if (System.currentTimeMillis() - net.alan.gui.hud.SessionTracker.lastTargetTime() > lastHitSeconds.get() * 1000) return null;
        if (e.distanceToSqr(mc.player) > 64 * 64) return null;
        return e;
    }

    /**
     * The entity under the crosshair. Vanilla only targets entities within attack reach, so this looks
     * further, stopping at the first block in the way so mobs behind walls are never picked.
     */
    private Entity targetedEntity(Minecraft mc, float delta) {
        if (mc.level == null || mc.player == null) return null;
        if (mc.hitResult instanceof EntityHitResult hit) return hit.getEntity();
        Entity viewer = mc.getCameraEntity() != null ? mc.getCameraEntity() : mc.player;
        double range = entityRange.get();
        Vec3 eye = viewer.getEyePosition(delta);
        HitResult blockHit = viewer.pick(range, delta, false);
        double reach = blockHit.getType() == HitResult.Type.MISS ? range : blockHit.getLocation().distanceTo(eye);
        Vec3 end = eye.add(viewer.getViewVector(delta).scale(reach));
        AABB area = viewer.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(viewer, eye, end, area,
                e -> !e.isSpectator() && e.isPickable() && !e.isInvisibleTo(mc.player), reach * reach);
        return hit != null ? hit.getEntity() : null;
    }

    private void renderEntity(GuiGraphicsExtractor g, Minecraft mc, Entity entity, boolean lastHit) {
        Font font = mc.font;
        ItemStack icon = SpawnEggItem.byId(entity.getType()).map(h -> new ItemStack(h.value())).orElse(ItemStack.EMPTY);
        if (icon.isEmpty()) {
            ItemStack pick = entity.getPickResult();
            if (pick != null) icon = pick;
        }
        Component name = entity.getDisplayName();
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        LivingEntity living = entity instanceof LivingEntity l ? l : null;
        boolean healthRow = showHealth.get() && living != null;

        float health = 0, max = 1;
        String healthText = "";
        if (healthRow) {
            health = Math.max(0, living.getHealth());
            max = Math.max(1, living.getMaxHealth());
            healthText = "❤ " + formatHp(health) + " / " + formatHp(max);
            float absorption = living.getAbsorptionAmount();
            if (absorption > 0) healthText += " +" + formatHp(absorption);
            if (showArmor.get() && living.getArmorValue() > 0) {
                healthText += "  " + Component.translatable("sirius_ui.block_info.armor", living.getArmorValue()).getString();
            }
        }
        Component tag = lastHit ? Component.translatable("sirius_ui.block_info.last_hit") : null;

        // ---- measure ----
        int textX = icon.isEmpty() ? PAD : PAD + 20;
        int lines = 1 + (showId.get() ? 1 : 0);
        int textW = font.width(name) + (tag != null ? 6 + font.width(tag) : 0);
        if (showId.get()) textW = Math.max(textW, font.width(id));
        int textH = lines * 10;
        int headH = Math.max(icon.isEmpty() ? 0 : 18, textH);
        int barW = 80;
        int healthW = healthRow ? barW + 6 + font.width(healthText) : 0;
        width = Math.max(textX + textW, PAD + healthW) + PAD;
        height = PAD + headH + (healthRow ? 14 : 0) + PAD - 1;

        // ---- draw ----
        style.box(g, 0, 0, width, height);
        if (!icon.isEmpty()) g.item(icon, PAD, PAD + (headH - 16) / 2);
        int ty = PAD + (headH - textH) / 2 + 1;
        g.text(font, name, textX, ty, style.textColor.get(), true);
        if (tag != null) g.text(font, tag, textX + font.width(name) + 6, ty, 0xFF8A93A3, true);
        if (showId.get()) g.text(font, id, textX, ty + 10, 0xFF8A93A3, true);

        if (healthRow) {
            int y = PAD + headH + 2;
            g.fill(PAD, y - 1, width - PAD, y, 0x22FFFFFF);
            float fraction = Math.min(1, health / max);
            int color = fraction > 0.5F ? OK : fraction > 0.25F ? 0xFFE0B84C : BAD;
            int bx = PAD, by = y + 4;
            g.fill(bx, by, bx + barW, by + 5, 0xFF000000);
            g.fill(bx + 1, by + 1, bx + barW - 1, by + 4, 0xFF3A2020);
            int filled = Math.round((barW - 2) * fraction);
            if (filled > 0) g.fill(bx + 1, by + 1, bx + 1 + filled, by + 4, color);
            g.text(font, healthText, bx + barW + 6, y + 3, color, true);
        }
    }

    /** Health in hearts-agnostic points: whole numbers stay whole, otherwise one decimal. */
    private static String formatHp(float hp) {
        return hp == Math.floor(hp) ? String.valueOf((int) hp) : String.format(java.util.Locale.ROOT, "%.1f", hp);
    }

    /** The cheapest tier of every tool type that is meant for this block. */
    private List<ItemStack> tools(BlockState state) {
        // Outside a world tools can't be made or asked about; don't cache that, so it fills in once in a world
        if (!itemsReady()) return List.of();
        if (state == cachedState) return cachedTools;
        List<ItemStack> result = new ArrayList<>();
        for (Item[] tiers : TOOLS) {
            ItemStack best = new ItemStack(tiers[tiers.length - 1]);
            // A tool "is for" a block when it is required for drops or mines it faster than a hand
            boolean suited = best.isCorrectToolForDrops(state) || best.getDestroySpeed(state) > 1.0F;
            if (!suited) continue;
            ItemStack pick = null;
            if (state.requiresCorrectToolForDrops()) {
                for (Item tier : tiers) {
                    ItemStack candidate = new ItemStack(tier);
                    if (candidate.isCorrectToolForDrops(state)) { pick = candidate; break; }
                }
            } else {
                pick = new ItemStack(tiers[0]);
            }
            if (pick != null) result.add(pick);
        }
        cachedState = state;
        cachedTools = result;
        return result;
    }
}
