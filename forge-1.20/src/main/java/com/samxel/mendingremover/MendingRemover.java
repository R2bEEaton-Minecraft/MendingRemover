package com.samxel.mendingremover;

import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(MendingRemover.MODID)
public final class MendingRemover {

    public static final String MODID = "mendingremover";

    public MendingRemover() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, MendingRemoverConfig.SPEC);
        MendingRules.setSource(MendingRemoverConfig::values);
        FMLJavaModLoadingContext.get().getModEventBus().addListener((FMLCommonSetupEvent event) ->
                MendingUtil.LOGGER.info("MendingRemover loaded ({})", MendingRules.describe()));
    }
}
