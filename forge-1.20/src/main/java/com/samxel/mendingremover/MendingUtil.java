package com.samxel.mendingremover;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Item stack helpers for 1.20.x, where enchantments are NBT lists. */
public final class MendingUtil {

    public static final Logger LOGGER = LoggerFactory.getLogger("mendingremover");

    private static final String NORMAL = "Enchantments";
    private static final String STORED = "StoredEnchantments";

    /** The item a random enchantment is being picked for, set while the loot function runs. */
    public static final ThreadLocal<ItemStack> LOOT_ITEM = new ThreadLocal<>();

    /** Set while a villager is making new offers. */
    public static final ThreadLocal<Boolean> MAKING_OFFERS = new ThreadLocal<>();

    private MendingUtil() {
    }

    /** Enchanted books keep theirs in StoredEnchantments, everything else in Enchantments. */
    private static ListTag enchantments(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? new ListTag() : tag.getList(stack.is(Items.ENCHANTED_BOOK) ? STORED : NORMAL, Tag.TAG_COMPOUND);
    }

    private static boolean isMendingEntry(Tag entry) {
        String id = ((CompoundTag) entry).getString("id");
        return id.equals("minecraft:mending") || id.equals("mending");
    }

    /** "minecraft:elytra" and so on. */
    public static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    public static boolean hasMending(ItemStack stack) {
        return !stack.isEmpty() && enchantments(stack).stream().anyMatch(MendingUtil::isMendingEntry);
    }

    /** True if Mending is the only enchantment on the stack. */
    public static boolean isOnlyMending(ItemStack stack) {
        return hasMending(stack) && enchantments(stack).size() == 1;
    }

    /**
     * Removes Mending. Returns the stack to put back: the same instance, or a plain book when the input was an
     * enchanted book that held nothing else.
     */
    public static ItemStack withoutMending(ItemStack stack) {
        if (stack.is(Items.ENCHANTED_BOOK) && isOnlyMending(stack)) {
            return new ItemStack(Items.BOOK, stack.getCount());
        }
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return stack;
        }
        String key = stack.is(Items.ENCHANTED_BOOK) ? STORED : NORMAL;
        ListTag list = tag.getList(key, Tag.TAG_COMPOUND);
        list.removeIf(MendingUtil::isMendingEntry);
        if (list.isEmpty()) {
            tag.remove(key);
            tag.remove("RepairCost");
            if (tag.isEmpty()) {
                stack.setTag(null);
            }
        }
        return stack;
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
        return new MerchantOffer(new ItemStack(Items.EMERALD, 5), new ItemStack(Items.BOOK), 12, 1, 0.05F);
    }
}
