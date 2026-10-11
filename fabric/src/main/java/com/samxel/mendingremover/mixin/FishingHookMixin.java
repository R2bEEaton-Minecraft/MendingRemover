package com.samxel.mendingremover.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.samxel.mendingremover.MendingRemoverConfig;
import com.samxel.mendingremover.MendingUtil;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FishingHook.class)
public abstract class FishingHookMixin {

    /** Fishing loot: strip Mending, and drop catches that were only Mending. */
    @WrapOperation(
            method = "retrieve",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;")
    )
    private ObjectArrayList<ItemStack> mendingremover$filterFishingLoot(LootTable table, LootParams params, Operation<ObjectArrayList<ItemStack>> original) {
        ObjectArrayList<ItemStack> items = original.call(table, params);
        if (MendingRemoverConfig.foundInChests()) {
            return items;
        }
        items.removeIf(stack -> {
            if (!MendingUtil.hasMendingAny(stack)) {
                return false;
            }
            boolean only = MendingUtil.shouldDelete(stack);
            MendingUtil.stripMending(stack);
            return only;
        });
        return items;
    }
}
