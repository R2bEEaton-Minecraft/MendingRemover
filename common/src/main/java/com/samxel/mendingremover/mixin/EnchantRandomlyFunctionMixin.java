package com.samxel.mendingremover.mixin;

import com.samxel.mendingremover.MendingRules;
import com.samxel.mendingremover.MendingUtil;
import com.samxel.mendingremover.TradeContext;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

@Mixin(EnchantRandomlyFunction.class)
public abstract class EnchantRandomlyFunctionMixin {

    /** Keep Mending out of the random pool, so loot rolls a different enchantment instead. */
    @ModifyVariable(method = "run", at = @At("STORE"), ordinal = 0)
    private List<Holder<Enchantment>> mendingremover$filterPool(List<Holder<Enchantment>> pool, ItemStack stack, LootContext context) {
        boolean allowed = TradeContext.isTrade(context) ? MendingRules.tradesAllowed() : MendingRules.lootMayHave(MendingUtil.id(stack));
        return allowed ? pool : pool.stream().filter(holder -> !MendingUtil.isMending(holder)).toList();
    }
}
