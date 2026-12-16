package com.samxel.mendingremover.mixin;

import com.samxel.mendingremover.MendingRules;
import com.samxel.mendingremover.MendingUtil;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ItemStack.class, priority = 1001)
public abstract class ItemStackMixin {

    /** Items whose only enchantment is a Mending they may not keep lose their glint. */
    @Inject(method = "hasFoil", at = @At("HEAD"), cancellable = true)
    private void mendingremover$hideFoil(CallbackInfoReturnable<Boolean> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (MendingUtil.isOnlyMending(self) && !MendingRules.keeps(MendingUtil.id(self))) {
            cir.setReturnValue(false);
        }
    }
}
