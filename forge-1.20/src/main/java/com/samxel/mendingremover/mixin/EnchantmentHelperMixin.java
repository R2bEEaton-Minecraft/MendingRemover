package com.samxel.mendingremover.mixin;

import com.samxel.mendingremover.MendingRules;
import com.samxel.mendingremover.MendingUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {

    /** The pool behind "enchant with levels" loot (fishing treasure and so on). */
    @Inject(method = "getAvailableEnchantmentResults", at = @At("RETURN"))
    private static void mendingremover$filterPool(int level, ItemStack stack, boolean treasure,
                                                  CallbackInfoReturnable<List<EnchantmentInstance>> cir) {
        if (!MendingRules.lootMayHave(MendingUtil.id(stack))) {
            cir.getReturnValue().removeIf(instance -> instance.enchantment == Enchantments.MENDING);
        }
    }
}
