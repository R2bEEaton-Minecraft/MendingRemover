package com.samxel.mendingremover.mixins;

import com.samxel.mendingremover.MendingRemoverConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin {

    /** Skip Mending repair. Returning the full amount makes the caller give it to the player as plain XP. */
    @Inject(method = "repairPlayerItems", at = @At("HEAD"), cancellable = true)
    private void mendingremover$skipRepair(ServerPlayer player, int value, CallbackInfoReturnable<Integer> cir) {
        if (!MendingRemoverConfig.foundInChests()) {
            cir.setReturnValue(value);
        }
    }
}
