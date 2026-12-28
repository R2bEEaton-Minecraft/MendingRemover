package com.samxel.mendingremover;

import net.minecraft.world.level.storage.loot.LootContext;

/** 1.21.x villager trades are code, not loot functions, so a loot function never runs for a trade here. */
public final class TradeContext {

    private TradeContext() {
    }

    public static boolean isTrade(LootContext context) {
        return false;
    }
}
