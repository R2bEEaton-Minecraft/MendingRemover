package com.samxel.mendingremover.mixin;

import com.samxel.mendingremover.MendingUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantRandomlyFunction.class)
public abstract class EnchantRandomlyFunctionMixin {

    /*
     * Remember which item is being enchanted while the random pool is built, so EnchantmentMixin can keep Mending
     * out of it. The pool itself moved into a lambda in 1.20.2, so it cannot be edited in a way that fits one jar.
     */
    @Inject(method = "run", at = @At("HEAD"))
    private void mendingremover$startPool(ItemStack stack, LootContext context, CallbackInfoReturnable<ItemStack> cir) {
        MendingUtil.LOOT_ITEM.set(stack);
    }

    @Inject(method = "run", at = @At("RETURN"))
    private void mendingremover$endPool(ItemStack stack, LootContext context, CallbackInfoReturnable<ItemStack> cir) {
        MendingUtil.LOOT_ITEM.remove();
    }
}
