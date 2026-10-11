package com.samxel.mendingremover;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Loader independent helpers for finding and stripping the Mending enchantment from item stacks. */
public final class MendingUtil {

    private MendingUtil() {
    }

    private static boolean isMending(Holder<Enchantment> holder) {
        return holder.is(Enchantments.MENDING);
    }

    private static ItemEnchantments normal(ItemStack stack) {
        return stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
    }

    private static ItemEnchantments stored(ItemStack stack) {
        return stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
    }

    public static boolean containsMending(ItemEnchantments list) {
        for (Holder<Enchantment> holder : list.keySet()) {
            if (isMending(holder)) {
                return true;
            }
        }
        return false;
    }

    public static boolean containsNonMending(ItemEnchantments list) {
        for (Holder<Enchantment> holder : list.keySet()) {
            if (!isMending(holder)) {
                return true;
            }
        }
        return false;
    }

    /** True if the stack has Mending in either its enchantments or its stored enchantments. */
    public static boolean hasMendingAny(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return containsMending(normal(stack)) || containsMending(stored(stack));
    }

    /** True if the stack carries Mending and no other enchantment at all. */
    public static boolean isOnlyMending(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ItemEnchantments ench = normal(stack);
        ItemEnchantments stor = stored(stack);
        if (ench.isEmpty() && stor.isEmpty()) {
            return false;
        }
        return !containsNonMending(ench) && !containsNonMending(stor);
    }

    /**
     * A stack that is worthless once Mending is removed: an enchanted book that held nothing but Mending.
     * Tools and armor with Mending are kept (they only lose the enchantment).
     */
    public static boolean shouldDelete(ItemStack stack) {
        return stack.is(Items.ENCHANTED_BOOK) && isOnlyMending(stack);
    }

    public static void stripMending(ItemStack stack) {
        stripFrom(stack, DataComponents.ENCHANTMENTS);
        stripFrom(stack, DataComponents.STORED_ENCHANTMENTS);
        if (normal(stack).isEmpty() && stored(stack).isEmpty()) {
            stack.remove(DataComponents.REPAIR_COST);
        }
    }

    private static void stripFrom(ItemStack stack, net.minecraft.core.component.DataComponentType<ItemEnchantments> type) {
        ItemEnchantments current = stack.getOrDefault(type, ItemEnchantments.EMPTY);
        if (current.isEmpty() || !containsMending(current)) {
            return;
        }
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(current);
        mutable.removeIf(MendingUtil::isMending);
        if (mutable.keySet().isEmpty()) {
            stack.remove(type);
        } else {
            stack.set(type, mutable.toImmutable());
        }
    }

    /** Strips Mending from every inventory slot of the player, deleting stacks that were only Mending. */
    public static void removeMendingFromInventory(Player player) {
        var inv = player.getInventory();
        boolean removed = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty() || !hasMendingAny(stack)) {
                continue;
            }
            boolean only = shouldDelete(stack);
            stripMending(stack);
            if (only) {
                inv.setItem(i, ItemStack.EMPTY);
            }
            removed = true;
        }
        if (removed) {
            MendingRemover.LOGGER.debug("Removed Mending from {}'s inventory", player.getName().getString());
        }
    }

    /** Strips Mending from all slots of an open menu (chest contents etc). */
    public static void removeMendingFromMenu(AbstractContainerMenu menu) {
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            ItemStack stack = slot.getItem();
            if (stack.isEmpty() || !hasMendingAny(stack)) {
                continue;
            }
            boolean only = shouldDelete(stack);
            stripMending(stack);
            if (only) {
                slot.set(ItemStack.EMPTY);
            }
            MendingRemover.LOGGER.debug("Removed Mending from container slot {}", i);
        }
    }
}
