package com.samxel.mendingremover.mixin;

import com.samxel.mendingremover.MendingUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.Consumer;

@Mixin(LootTable.class)
public abstract class LootTableMixin {

    /** Every loot table output (chests, fishing, mob drops) passes through here: the safety net for fixed loot. */
    @ModifyVariable(method = "getRandomItemsRaw(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), argsOnly = true)
    private Consumer<ItemStack> mendingremover$cleanLoot(Consumer<ItemStack> output) {
        return stack -> output.accept(MendingUtil.cleanLoot(stack));
    }
}
