package com.samxel.mendingremover.mixin;

import com.samxel.mendingremover.MendingUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {

    @Unique
    private boolean mendingremover$checked;

    /** Whenever a menu is opened (chest, anvil, the inventory on join), clean the inventory and the menu slots. */
    @Inject(method = "initMenu", at = @At("HEAD"))
    private void mendingremover$onOpenMenu(AbstractContainerMenu menu, CallbackInfo ci) {
        MendingUtil.cleanInventory((ServerPlayer) (Object) this);
        MendingUtil.cleanMenu(menu);
    }

    /** On the first tick after joining, then every 200 ticks. */
    @Inject(method = "tick", at = @At("TAIL"))
    private void mendingremover$periodic(CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (!this.mendingremover$checked || self.tickCount % 200 == 0) {
            this.mendingremover$checked = true;
            MendingUtil.cleanInventory(self);
        }
    }

    /** Both opening a trade screen and the refresh after a level up send the offers through here. */
    @Inject(method = "sendMerchantOffers", at = @At("HEAD"))
    private void mendingremover$cleanOffers(int containerId, MerchantOffers offers, int level, int xp, boolean progress,
                                            boolean restock, CallbackInfo ci) {
        MendingUtil.cleanOffers(offers);
    }
}
