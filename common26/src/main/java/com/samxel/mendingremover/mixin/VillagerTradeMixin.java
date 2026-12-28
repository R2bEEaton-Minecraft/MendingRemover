package com.samxel.mendingremover.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.samxel.mendingremover.MendingRules;
import com.samxel.mendingremover.MendingUtil;
import com.samxel.mendingremover.TradeContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.LootContext;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(VillagerTrade.class)
public abstract class VillagerTradeMixin {

    /**
     * Marks the offer as a trade, so the random book pool follows villagerTrades instead of the loot setting. Trades
     * that name Mending directly (for example the experimental trade rebalance data pack) become a plain Book trade.
     */
    @WrapMethod(method = "getOffer")
    private MerchantOffer mendingremover$getOffer(LootContext context, Operation<MerchantOffer> original) {
        boolean previous = TradeContext.begin();
        MerchantOffer offer;
        try {
            offer = original.call(context);
        } finally {
            TradeContext.end(previous);
        }
        if (offer == null || MendingRules.tradesAllowed()) {
            return offer;
        }
        ItemStack result = offer.getResult();
        if (result.is(Items.ENCHANTED_BOOK) && MendingUtil.hasMending(result)) {
            return MendingUtil.bookOffer();
        }
        return offer;
    }
}
