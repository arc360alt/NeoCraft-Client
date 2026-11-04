package net.alan.gui.hud.module;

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
    private final BooleanSetting showEntities = add(new BooleanSetting("show_entities", "sirius_ui.setting.show_entities", true));
    private final BooleanSetting showHealth = add(new BooleanSetting("show_health", "sirius_ui.setting.show_health", true));
    private final NumberSetting entityRange = add(new NumberSetting("entity_range", "sirius_ui.setting.entity_range", 16, 3, 64, 1));
    private final BoxStyle style = new BoxStyle(this, this::add);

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
                renderEntity(g, mc, target);
                return;
            }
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
        if (icon.isEmpty()) icon = new ItemStack(state.getBlock().asItem());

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
        width = Math.max(textX + textW, PAD + toolRowW) + PAD;
        height = PAD + headH + (toolRow ? 18 + 2 : 0) + PAD - 1;

        // ---- draw ----
        style.box(g, 0, 0, width, height);
        g.item(icon, PAD, PAD + (headH - 16) / 2);
        int ty = PAD + (headH - textH) / 2 + 1;
        g.text(font, name, textX, ty, style.textColor.get(), true);
        if (showId.get()) g.text(font, id, textX, ty + 10, 0xFF8A93A3, true);

        if (toolRow) {
            int x = PAD;
            int y = PAD + headH + 2;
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

    private void renderEntity(GuiGraphicsExtractor g, Minecraft mc, Entity entity) {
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
        }

        // ---- measure ----
        int textX = icon.isEmpty() ? PAD : PAD + 20;
        int lines = 1 + (showId.get() ? 1 : 0);
        int textW = font.width(name);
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
