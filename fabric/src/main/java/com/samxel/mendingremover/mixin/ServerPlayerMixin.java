package com.samxel.mendingremover.mixin;

import com.samxel.mendingremover.MendingRemoverConfig;
import com.samxel.mendingremover.MendingUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {

    /** Whenever a menu is opened (chest, anvil, ...), strip Mending from the inventory and from the menu slots. */
    @Inject(method = "initMenu", at = @At("HEAD"))
    private void mendingremover$onOpenMenu(AbstractContainerMenu menu, CallbackInfo ci) {
        if (MendingRemoverConfig.isHardRemoval()) {
            ServerPlayer self = (ServerPlayer) (Object) this;
            MendingUtil.removeMendingFromInventory(self);
            MendingUtil.removeMendingFromMenu(menu);
        }
    }
}
