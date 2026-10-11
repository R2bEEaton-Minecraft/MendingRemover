package com.samxel.mendingremover.mixins;

import com.samxel.mendingremover.MendingRemover;
import com.samxel.mendingremover.MendingUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.LootContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(VillagerTrade.class)
public abstract class VillagerTradeMixin {

    /**
     * Villager trades are data driven since 1.21.11/26.1. The bundled tag edit removes Mending from
     * #minecraft:tradeable (the pool random librarian books are drawn from). This is the safety net for trades
     * that name Mending directly (for example the experimental trade rebalance data pack): such an offer is
     * swapped for a plain Book trade for 5 emeralds, like the original mod did.
     * This applies regardless of the foundInChests config.
     */
    @Inject(method = "getOffer", at = @At("RETURN"), cancellable = true)
    private void mendingremover$noMendingTrades(LootContext context, CallbackInfoReturnable<MerchantOffer> cir) {
        MerchantOffer offer = cir.getReturnValue();
        if (offer == null) {
            return;
        }
        ItemStack result = offer.getResult();
        if (result.is(Items.ENCHANTED_BOOK) && MendingUtil.hasMendingAny(result)) {
            MendingRemover.LOGGER.debug("Replaced a villager Mending trade with a plain Book trade");
            cir.setReturnValue(new MerchantOffer(new ItemCost(Items.EMERALD, 5), new ItemStack(Items.BOOK), 12, 1, 0.05F));
        }
    }
}
