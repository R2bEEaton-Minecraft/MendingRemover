package com.samxel.mendingremover;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Item stack helpers for the data component versions (1.21 and newer). The 1.21 jars are compiled against 1.21.1
 * and run up to 1.21.11, so nothing here may use a class that was renamed or moved in between
 * (ResourceLocation/Identifier, Util, the villager package).
 */
public final class MendingUtil {

    public static final Logger LOGGER = LoggerFactory.getLogger("mendingremover");

    private MendingUtil() {
    }

    public static boolean isMending(Holder<Enchantment> holder) {
        return holder.is(Enchantments.MENDING);
    }

    private static ItemEnchantments get(ItemStack stack, DataComponentType<ItemEnchantments> type) {
        return stack.getOrDefault(type, ItemEnchantments.EMPTY);
    }

    private static boolean containsMending(ItemEnchantments list) {
        for (Holder<Enchantment> holder : list.keySet()) {
            if (isMending(holder)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsOther(ItemEnchantments list) {
        for (Holder<Enchantment> holder : list.keySet()) {
            if (!isMending(holder)) {
                return true;
            }
        }
        return false;
    }

    /** "minecraft:elytra" and so on. */
    public static String id(ItemStack stack) {
        return stack.getItem().builtInRegistryHolder().getRegisteredName();
    }

    /** True if the stack has Mending in either its enchantments or its stored enchantments. */
    public static boolean hasMending(ItemStack stack) {
        return !stack.isEmpty() && (containsMending(get(stack, DataComponents.ENCHANTMENTS))
                || containsMending(get(stack, DataComponents.STORED_ENCHANTMENTS)));
    }

    /** True if Mending is the only enchantment on the stack. */
    public static boolean isOnlyMending(ItemStack stack) {
        return hasMending(stack) && !containsOther(get(stack, DataComponents.ENCHANTMENTS))
                && !containsOther(get(stack, DataComponents.STORED_ENCHANTMENTS));
    }

    /**
     * Removes Mending. Returns the stack to put back: the same instance, or a plain book when the input was an
     * enchanted book that held nothing else.
     */
    public static ItemStack withoutMending(ItemStack stack) {
        if (stack.is(Items.ENCHANTED_BOOK) && isOnlyMending(stack)) {
            return new ItemStack(Items.BOOK, stack.getCount());
        }
        strip(stack, DataComponents.ENCHANTMENTS);
        strip(stack, DataComponents.STORED_ENCHANTMENTS);
        if (get(stack, DataComponents.ENCHANTMENTS).isEmpty() && get(stack, DataComponents.STORED_ENCHANTMENTS).isEmpty()) {
            stack.set(DataComponents.REPAIR_COST, 0);
        }
        return stack;
    }

    private static void strip(ItemStack stack, DataComponentType<ItemEnchantments> type) {
        ItemEnchantments current = get(stack, type);
        if (!containsMending(current)) {
            return;
        }
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(current);
        mutable.removeIf(MendingUtil::isMending);
        // ENCHANTMENTS and STORED_ENCHANTMENTS are default components of tools and enchanted books: set, never remove.
        stack.set(type, mutable.toImmutable());
    }

    /** Strips every inventory slot whose item may not keep its Mending under the current config. */
    public static void cleanInventory(ServerPlayer player) {
        if (!MendingRules.stripping()) {
            return;
        }
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (hasMending(stack) && !MendingRules.keeps(id(stack))) {
                inventory.setItem(i, withoutMending(stack));
            }
        }
    }

    /** Same for the slots of an open menu (chest contents and so on). */
    public static void cleanMenu(AbstractContainerMenu menu) {
        if (!MendingRules.stripping()) {
            return;
        }
        for (Slot slot : menu.slots) {
            ItemStack stack = slot.getItem();
            if (hasMending(stack) && !MendingRules.keeps(id(stack))) {
                slot.set(withoutMending(stack));
            }
        }
    }

    /** Safety net for freshly generated loot (the enchantment pools are filtered first). */
    public static ItemStack cleanLoot(ItemStack stack) {
        if (hasMending(stack) && !MendingRules.lootMayHave(id(stack))) {
            return withoutMending(stack);
        }
        return stack;
    }

    /** Replaces Mending book offers with a plain Book for 5 emeralds, as the original mod did. */
    public static void cleanOffers(MerchantOffers offers) {
        if (MendingRules.tradesAllowed()) {
            return;
        }
        for (int i = 0; i < offers.size(); i++) {
            ItemStack result = offers.get(i).getResult();
            if (result.is(Items.ENCHANTED_BOOK) && hasMending(result)) {
                offers.set(i, bookOffer());
                LOGGER.debug("Replaced a villager Mending trade with a plain Book trade");
            }
        }
    }

    public static MerchantOffer bookOffer() {
        return new MerchantOffer(new ItemCost(Items.EMERALD, 5), new ItemStack(Items.BOOK), 12, 1, 0.05F);
    }
}
