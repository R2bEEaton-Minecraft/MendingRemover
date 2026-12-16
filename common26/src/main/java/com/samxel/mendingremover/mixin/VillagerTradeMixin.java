package com.samxel.mendingremover.mixin;

import com.samxel.mendingremover.MendingRules;
import com.samxel.mendingremover.MendingUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
     * The random book pool is already filtered (EnchantRandomlyFunctionMixin). This catches trades that name Mending
     * directly, for example the experimental trade rebalance data pack.
     */
    @Inject(method = "getOffer", at = @At("RETURN"), cancellable = true)
    private void mendingremover$noMendingTrades(LootContext context, CallbackInfoReturnable<MerchantOffer> cir) {
        MerchantOffer offer = cir.getReturnValue();
        if (offer == null || MendingRules.tradesAllowed()) {
            return;
        }
        ItemStack result = offer.getResult();
        if (result.is(Items.ENCHANTED_BOOK) && MendingUtil.hasMending(result)) {
            cir.setReturnValue(MendingUtil.bookOffer());
        }
    }
}
