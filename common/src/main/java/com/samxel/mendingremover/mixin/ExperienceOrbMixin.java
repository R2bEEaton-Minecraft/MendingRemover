package com.samxel.mendingremover.mixin;

import com.samxel.mendingremover.MendingRules;
import com.samxel.mendingremover.MendingUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin {

    /** No Mending repair while it is removed: returning the full amount gives it to the player as plain XP. */
    @Inject(method = "repairPlayerItems", at = @At("HEAD"), cancellable = true)
    private void mendingremover$repair(ServerPlayer player, int value, CallbackInfoReturnable<Integer> cir) {
        if (!MendingRules.repairs()) {
            cir.setReturnValue(value);
            return;
        }
        MendingUtil.cleanInventory(player);
    }
}
