package com.samxel.mendingremover.mixin;

import com.samxel.mendingremover.MendingRules;
import com.samxel.mendingremover.MendingUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin {

    /**
     * No Mending repair while it is removed: returning the full amount gives it to the player as plain XP.
     * With slowMending the repair is done here, at the lower rate.
     */
    @Inject(method = "repairPlayerItems", at = @At("HEAD"), cancellable = true)
    private void mendingremover$repair(Player player, int value, CallbackInfoReturnable<Integer> cir) {
        if (!MendingRules.repairs()) {
            cir.setReturnValue(value);
            return;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            MendingUtil.cleanInventory(serverPlayer);
        }
        if (!MendingRules.slowed()) {
            return;
        }
        int left = value;
        while (left > 0) {
            Map.Entry<EquipmentSlot, ItemStack> entry =
                    EnchantmentHelper.getRandomItemWith(Enchantments.MENDING, player, ItemStack::isDamaged);
            if (entry == null) {
                break;
            }
            ItemStack stack = entry.getValue();
            int amount = MendingRules.scaleRepair((int) (left * stack.getXpRepairRatio()), player.getRandom().nextDouble());
            int used = Math.min(amount, stack.getDamageValue());
            if (used <= 0) {
                left = 0;
                break;
            }
            stack.setDamageValue(stack.getDamageValue() - used);
            left -= used * left / amount;
        }
        cir.setReturnValue(left);
    }
}
