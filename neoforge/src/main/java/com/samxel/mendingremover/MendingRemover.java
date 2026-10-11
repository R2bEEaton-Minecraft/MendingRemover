package com.samxel.mendingremover;

import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.slf4j.Logger;

import java.util.List;

/**
 * Villager trades are not handled here: since 26.1 they are data driven. See VillagerTradeMixin and the bundled
 * data/minecraft/tags/enchantment/tradeable.json.
 */
@Mod(MendingRemover.MODID)
public final class MendingRemover {

    public static final String MODID = "mendingremover";

    public static final Logger LOGGER = LogUtils.getLogger();

    public MendingRemover(IEventBus modBus, ModContainer modContainer) {
        modBus.addListener(this::onBuildCreative);
        NeoForge.EVENT_BUS.register(this);

        modContainer.registerConfig(ModConfig.Type.STARTUP, MendingRemoverConfig.COMMON_SPEC);
    }

    @SubscribeEvent
    public void onAnvilUpdate(AnvilUpdateEvent event) {
        if (MendingRemoverConfig.foundInChests()) {
            return;
        }

        ItemStack right = event.getRight();
        if (right.is(Items.ENCHANTED_BOOK) && MendingUtil.hasMendingAny(right)) {
            event.setCanceled(true);
            LOGGER.debug("Blocked anvil operation with Mending book");
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (MendingRemoverConfig.isHardRemoval()) {
            MendingUtil.removeMendingFromInventory(event.getEntity());
        }
    }

    public void onBuildCreative(BuildCreativeModeTabContentsEvent event) {
        if (MendingRemoverConfig.isHardRemoval()) {
            for (ItemStack stack : event.getParentEntries()) {
                if (stack.is(Items.ENCHANTED_BOOK) && MendingUtil.hasMendingAny(stack)) {
                    event.remove(stack, CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
                }
            }
            for (ItemStack stack : event.getSearchEntries()) {
                if (stack.is(Items.ENCHANTED_BOOK) && MendingUtil.hasMendingAny(stack)) {
                    event.remove(stack, CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY);
                }
            }
        }
    }

    @SubscribeEvent
    public void onLivingTick(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof Player player) {
            if (MendingRemoverConfig.isHardRemoval() && !player.level().isClientSide() && player.tickCount % 200 == 0) {
                MendingUtil.removeMendingFromInventory(player);
            }
        }
    }

    @SubscribeEvent
    public void onPlayerOpenContainer(PlayerContainerEvent.Open event) {
        if (MendingRemoverConfig.foundInChests()) {
            return;
        }

        MendingUtil.removeMendingFromInventory(event.getEntity());
        MendingUtil.removeMendingFromMenu(event.getContainer());
    }

    @SubscribeEvent
    public void onItemFished(ItemFishedEvent event) {
        if (MendingRemoverConfig.foundInChests()) {
            return;
        }

        List<ItemStack> drops = event.getDrops();
        if (drops.isEmpty()) {
            return;
        }

        ItemStack caught = drops.get(0);
        if (MendingUtil.hasMendingAny(caught)) {
            boolean only = MendingUtil.isOnlyMending(caught);
            MendingUtil.stripMending(caught);
            if (only) {
                drops.clear();
            }
            LOGGER.debug("Removed Mending book from fishing loot");
        }
    }

    @SubscribeEvent
    public void onLivingHurt(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player && MendingRemoverConfig.isHardRemoval()) {
            MendingUtil.removeMendingFromInventory(player);
        }
    }
}
