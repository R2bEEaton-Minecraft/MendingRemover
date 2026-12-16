package com.samxel.mendingremover;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod(MendingRemover.MODID)
public final class MendingRemover {

    public static final String MODID = "mendingremover";

    public MendingRemover(IEventBus modBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, MendingRemoverConfig.SPEC);
        MendingRules.setSource(MendingRemoverConfig::values);
        modBus.addListener((FMLCommonSetupEvent event) ->
                MendingUtil.LOGGER.info("MendingRemover loaded ({})", MendingRules.describe()));
    }
}
