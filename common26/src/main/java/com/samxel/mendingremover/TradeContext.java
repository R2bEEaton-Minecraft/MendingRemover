package com.samxel.mendingremover;

import net.minecraft.world.level.storage.loot.LootContext;

/**
 * 26.x villager trades are data driven and enchant books with loot functions. VillagerTradeMixin marks the thread while
 * an offer is being built. (Asking the LootContext instead would not survive the 26.3 rename of its getters.)
 */
public final class TradeContext {

    private static final ThreadLocal<Boolean> BUILDING_OFFER = ThreadLocal.withInitial(() -> false);

    private TradeContext() {
    }

    /** @return the previous state, to hand back to {@link #end} */
    public static boolean begin() {
        boolean previous = BUILDING_OFFER.get();
        BUILDING_OFFER.set(true);
        return previous;
    }

    public static void end(boolean previous) {
        BUILDING_OFFER.set(previous);
    }

    public static boolean isTrade(LootContext context) {
        return BUILDING_OFFER.get();
    }
}
