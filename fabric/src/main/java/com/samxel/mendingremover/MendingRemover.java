package com.samxel.mendingremover;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MendingRemover implements ModInitializer {

    public static final String MODID = "mendingremover";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    @Override
    public void onInitialize() {
        MendingRemoverConfig.load();
        LOGGER.info("MendingRemover loaded (foundInChests={})", MendingRemoverConfig.foundInChests());

        // Login
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (MendingRemoverConfig.isHardRemoval()) {
                MendingUtil.removeMendingFromInventory(handler.getPlayer());
            }
        });

        // Every 200 ticks
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (MendingRemoverConfig.isHardRemoval()) {
                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    if (player.tickCount % 200 == 0) {
                        MendingUtil.removeMendingFromInventory(player);
                    }
                }
            }
        });

        // On damage
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof Player player && MendingRemoverConfig.isHardRemoval()) {
                MendingUtil.removeMendingFromInventory(player);
            }
            return true;
        });

    }
}
