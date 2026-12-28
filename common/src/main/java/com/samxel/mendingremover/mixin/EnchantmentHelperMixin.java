package com.samxel.mendingremover.mixin;

import com.samxel.mendingremover.MendingRules;
import com.samxel.mendingremover.MendingUtil;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.stream.Stream;

@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {

    /** The pool behind "enchant with levels" loot (fishing treasure and so on). */
    @ModifyVariable(method = "getAvailableEnchantmentResults", at = @At("HEAD"), argsOnly = true)
    private static Stream<Holder<Enchantment>> mendingremover$filterPool(Stream<Holder<Enchantment>> pool, int level, ItemStack stack) {
        if (MendingRules.lootMayHave(MendingUtil.id(stack))) {
            return pool;
        }
        return pool.filter(holder -> !MendingUtil.isMending(holder));
    }

    /** slowMending: less durability per XP. */
    @Inject(method = "modifyDurabilityToRepairFromXp", at = @At("RETURN"), cancellable = true)
    private static void mendingremover$slowRepair(ServerLevel level, ItemStack stack, int xp, CallbackInfoReturnable<Integer> cir) {
        if (MendingRules.slowed() && MendingUtil.hasMending(stack)) {
            cir.setReturnValue(MendingRules.scaleRepair(cir.getReturnValue(), level.getRandom().nextDouble()));
        }
    }
}
