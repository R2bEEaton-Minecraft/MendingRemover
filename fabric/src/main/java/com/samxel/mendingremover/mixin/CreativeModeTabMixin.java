package com.samxel.mendingremover.mixin;

import com.samxel.mendingremover.MendingRemoverConfig;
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

    /** Hide Mending enchanted books from the creative tabs and from creative search. */
    @Inject(method = "buildContents", at = @At("TAIL"))
    private void mendingremover$hideMendingBooks(CreativeModeTab.ItemDisplayParameters parameters, CallbackInfo ci) {
        if (MendingRemoverConfig.foundInChests()) {
            return;
        }
        this.displayItems.removeIf(CreativeModeTabMixin::mendingremover$isMendingBook);
        this.displayItemsSearchTab.removeIf(CreativeModeTabMixin::mendingremover$isMendingBook);
    }

    private static boolean mendingremover$isMendingBook(ItemStack stack) {
        return stack.is(Items.ENCHANTED_BOOK) && MendingUtil.hasMendingAny(stack);
    }
}
