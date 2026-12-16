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
        // STARTUP, not COMMON: NeoForge 26.3 renamed COMMON, and one jar covers 26.1 - 26.3. Same file name as before.
        modContainer.registerConfig(ModConfig.Type.STARTUP, MendingRemoverConfig.SPEC, "mendingremover-common.toml");
        MendingRules.setSource(MendingRemoverConfig::values);
        modBus.addListener((FMLCommonSetupEvent event) ->
                MendingUtil.LOGGER.info("MendingRemover loaded ({})", MendingRules.describe()));
    }
}
