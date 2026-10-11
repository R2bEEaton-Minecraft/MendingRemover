package com.samxel.mendingremover;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class MendingRemoverConfig {

    public static final ModConfigSpec COMMON_SPEC;
    public static final ModConfigSpec.BooleanValue FOUND_IN_CHESTS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("general");
        FOUND_IN_CHESTS = builder
                .comment("If true, Mending can be found in chests (and works normally). "
                        + "Villagers never offer Mending trades either way.")
                .define("foundInChests", false);
        builder.pop();

        COMMON_SPEC = builder.build();
    }

    private MendingRemoverConfig() {
    }

    /** True when Mending is allowed. Falls back to the default (false) if the config is not loaded yet. */
    public static boolean foundInChests() {
        try {
            return FOUND_IN_CHESTS.get();
        } catch (IllegalStateException notLoadedYet) {
            return false;
        }
    }

    public static boolean isHardRemoval() {
        return !foundInChests();
    }
}
