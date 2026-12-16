package com.samxel.mendingremover.mixin;

import com.samxel.mendingremover.MendingRules;
import com.samxel.mendingremover.MendingUtil;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {

    @Shadow
    @Final
    private DataSlot cost;

    /** Blocks results that would hand out Mending where the config does not allow it. */
    @Inject(method = "createResult", at = @At("RETURN"))
    private void mendingremover$limitMending(CallbackInfo ci) {
        AbstractContainerMenu self = (AbstractContainerMenu) (Object) this;
        ItemStack left = self.getSlot(0).getItem();
        ItemStack right = self.getSlot(1).getItem();
        ItemStack result = self.getSlot(2).getItem();
        boolean rightBook = right.is(Items.ENCHANTED_BOOK) && MendingUtil.hasMending(right);
        if (MendingRules.anvilBlocks(MendingUtil.hasMending(left), rightBook, MendingUtil.hasMending(result), MendingUtil.id(result))) {
            self.getSlot(2).set(ItemStack.EMPTY);
            this.cost.set(0);
        }
    }
}
