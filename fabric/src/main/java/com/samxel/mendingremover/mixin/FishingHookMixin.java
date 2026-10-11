package com.samxel.mendingremover.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.samxel.mendingremover.MendingRemoverConfig;
import com.samxel.mendingremover.MendingUtil;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.LootParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

@Mixin(FishingHook.class)
public abstract class FishingHookMixin {

    /** Fishing loot: strip Mending, and drop catches that were only Mending. */
    @WrapOperation(
            method = "retrieve",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)Ljava/util/List;")
    )
    private List<ItemStack> mendingremover$filterFishingLoot(LootTable table, LootParams params, Operation<List<ItemStack>> original) {
        List<ItemStack> items = original.call(table, params);
        if (MendingRemoverConfig.foundInChests()) {
            return items;
        }
        List<ItemStack> result = new ArrayList<>(items.size());
        for (ItemStack stack : items) {
            if (MendingUtil.hasMendingAny(stack)) {
                boolean only = MendingUtil.isOnlyMending(stack);
                MendingUtil.stripMending(stack);
                if (only) {
                    continue;
                }
            }
            result.add(stack);
        }
        return result;
    }
}
