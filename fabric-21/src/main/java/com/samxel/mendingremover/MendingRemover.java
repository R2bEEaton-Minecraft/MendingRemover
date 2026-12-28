package com.samxel.mendingremover;

import net.fabricmc.api.ModInitializer;

public final class MendingRemover implements ModInitializer {

    public static final String MODID = "mendingremover";

    @Override
    public void onInitialize() {
        MendingRemoverConfig.load();
        MendingUtil.LOGGER.info("MendingRemover loaded ({})", MendingRules.describe());
    }
}
