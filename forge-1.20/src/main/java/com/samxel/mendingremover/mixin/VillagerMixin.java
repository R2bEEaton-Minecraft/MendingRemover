package com.samxel.mendingremover.mixin;

import com.samxel.mendingremover.MendingUtil;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
public abstract class VillagerMixin {

    @Inject(method = "updateTrades", at = @At("HEAD"))
    private void mendingremover$startOffers(CallbackInfo ci) {
        MendingUtil.MAKING_OFFERS.set(true);
    }

    @Inject(method = "updateTrades", at = @At("RETURN"))
    private void mendingremover$endOffers(CallbackInfo ci) {
        MendingUtil.MAKING_OFFERS.remove();
    }
}
