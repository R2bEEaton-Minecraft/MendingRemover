package com.samxel.mendingremover.mixins;

import com.samxel.mendingremover.MendingRemoverConfig;
import com.samxel.mendingremover.MendingUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ItemStack.class, priority = 1001)
public abstract class ItemStackMixin {

    /** Items whose only enchantment is Mending lose their enchantment glint. */
    @Inject(method = "hasFoil", at = @At("HEAD"), cancellable = true)
    private void mendingremover$hideFoilIfOnlyMending(CallbackInfoReturnable<Boolean> cir) {
        if (MendingRemoverConfig.foundInChests()) {
            return;
        }
        ItemStack self = (ItemStack) (Object) this;
        if (self.isEmpty()) {
            return;
        }
        ItemEnchantments normal = self.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        ItemEnchantments stored = self.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        boolean anyMending = MendingUtil.containsMending(normal) || MendingUtil.containsMending(stored);
        boolean anyOther = MendingUtil.containsNonMending(normal) || MendingUtil.containsNonMending(stored);
        if (anyMending && !anyOther) {
            cir.setReturnValue(false);
        }
    }
}
