package com.samxel.mendingremover;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Path;

/** config/mendingremover.properties, see {@link PropertiesConfig}. */
public final class MendingRemoverConfig {

    private MendingRemoverConfig() {
    }

    public static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve(MendingRemover.MODID + ".properties");
        try {
            MendingRules.Values values = PropertiesConfig.load(file);
            MendingRules.setSource(() -> values);
        } catch (IOException | RuntimeException e) {
            MendingUtil.LOGGER.error("Could not read {}, using the defaults (Mending removed)", file, e);
        }
    }
}
