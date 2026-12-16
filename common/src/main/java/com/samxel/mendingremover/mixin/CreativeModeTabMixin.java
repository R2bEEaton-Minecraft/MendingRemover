package com.samxel.mendingremover.mixin;

import com.samxel.mendingremover.MendingRules;
import com.samxel.mendingremover.MendingUtil;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;
import java.util.Set;

@Mixin(CreativeModeTab.class)
public abstract class CreativeModeTabMixin {

    @Shadow
    private Collection<ItemStack> displayItems;

    @Shadow
    private Set<ItemStack> displayItemsSearchTab;

    /** Hide Mending enchanted books from the creative tabs and search while Mending is not in the game. */
    @Inject(method = "buildContents", at = @At("TAIL"))
    private void mendingremover$hideMendingBooks(CreativeModeTab.ItemDisplayParameters parameters, CallbackInfo ci) {
        if (MendingRules.inGame()) {
            return;
        }
        this.displayItems.removeIf(stack -> stack.is(Items.ENCHANTED_BOOK) && MendingUtil.hasMending(stack));
        this.displayItemsSearchTab.removeIf(stack -> stack.is(Items.ENCHANTED_BOOK) && MendingUtil.hasMending(stack));
    }
}
