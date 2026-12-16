package com.samxel.mendingremover;

import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** 26.x villager trades are data driven and enchant books with loot functions, with the villager as THIS_ENTITY. */
public final class TradeContext {

    private TradeContext() {
    }

    public static boolean isTrade(LootContext context) {
        return context.getOptionalParameter(LootContextParams.THIS_ENTITY) instanceof Merchant;
    }
}
