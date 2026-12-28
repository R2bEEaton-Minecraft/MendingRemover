package com.samxel.mendingremover.mixin;

import com.samxel.mendingremover.MendingRules;
import com.samxel.mendingremover.MendingUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enchantment.class)
public abstract class EnchantmentMixin {

    /** Random loot draws from the discoverable enchantments. */
    @Inject(method = "isDiscoverable", at = @At("HEAD"), cancellable = true)
    private void mendingremover$noMendingLoot(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this != Enchantments.MENDING) {
            return;
        }
        ItemStack stack = MendingUtil.LOOT_ITEM.get();
        if (!MendingRules.lootAllowed() || stack != null && !MendingRules.lootMayHave(MendingUtil.id(stack))) {
            cir.setReturnValue(false);
        }
    }

    /**
     * Librarians draw their random books from the tradeable enchantments. Only filtered while a villager is making
     * offers: from 1.20.2 the list is otherwise built once at startup, which would freeze the config value in it
     * (those offers are replaced when the trade screen opens instead).
     */
    @Inject(method = "isTradeable", at = @At("HEAD"), cancellable = true)
    private void mendingremover$noMendingTrades(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this == Enchantments.MENDING && MendingUtil.MAKING_OFFERS.get() != null && !MendingRules.tradesAllowed()) {
            cir.setReturnValue(false);
        }
    }
}
