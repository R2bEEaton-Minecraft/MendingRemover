package com.samxel.mendingremover.mixin;

import com.samxel.mendingremover.MendingRemoverConfig;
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

    /** A Mending book in the right slot produces no anvil result. */
    @Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
    private void mendingremover$blockMendingBook(CallbackInfo ci) {
        if (MendingRemoverConfig.foundInChests()) {
            return;
        }
        AbstractContainerMenu self = (AbstractContainerMenu) (Object) this;
        ItemStack right = self.getSlot(1).getItem();
        if (right.is(Items.ENCHANTED_BOOK) && MendingUtil.hasMendingAny(right)) {
            self.getSlot(2).set(ItemStack.EMPTY);
            this.cost.set(0);
            ci.cancel();
        }
    }
}
