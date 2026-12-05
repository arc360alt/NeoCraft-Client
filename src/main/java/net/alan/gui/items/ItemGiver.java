package net.alan.gui.items;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.StringJoiner;

/** Puts items in the player's inventory: directly in creative, through /give when cheats are on. */
public final class ItemGiver {
    private ItemGiver() {}

    public static boolean canGive() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && (p.isCreative() || p.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
    }

    public static void give(ItemStack stack, int count) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || stack.isEmpty() || !canGive()) return;
        ItemStack given = stack.copyWithCount(Math.max(1, Math.min(count, stack.getMaxStackSize())));
        if (p.isCreative() && mc.gameMode != null) {
            Inventory inv = p.getInventory();
            int slot = inv.getFreeSlot();
            if (slot < 0 || slot >= 36) {
                p.sendOverlayMessage(Component.translatable("sirius_ui.all_items.inventory_full"));
                return;
            }
            inv.setItem(slot, given.copy());
            // Inventory slot -> inventory menu slot: hotbar 0-8 is 36-44, the rest keeps its number
            mc.gameMode.handleCreativeModeItemAdd(given, slot < 9 ? 36 + slot : slot);
        } else {
            p.connection.sendCommand("give @s " + itemArgument(given) + " " + given.getCount());
        }
        p.sendOverlayMessage(Component.translatable("sirius_ui.all_items.given", given.getCount(), given.getHoverName()));
    }

    /** The item as /give expects it: id plus any non-default components, e.g. potion[potion_contents=...]. */
    private static String itemArgument(ItemStack stack) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        DataComponentPatch patch = stack.getComponentsPatch();
        Minecraft mc = Minecraft.getInstance();
        if (patch.isEmpty() || mc.level == null) return id;
        try {
            Tag tag = DataComponentPatch.CODEC.encodeStart(mc.level.registryAccess().createSerializationContext(NbtOps.INSTANCE), patch)
                    .result().orElse(null);
            if (!(tag instanceof CompoundTag compound) || compound.isEmpty()) return id;
            StringJoiner parts = new StringJoiner(",", "[", "]");
            for (String key : compound.keySet()) {
                // Removed components are encoded as "!id": {}
                parts.add(key.startsWith("!") ? key : key + "=" + compound.get(key));
            }
            return id + parts;
        } catch (RuntimeException e) {
            return id;
        }
    }
}
