package com.samxel.mendingremover;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.Arrays;

/** config/mendingremover-common.toml, the same file the earlier 1.21 jar wrote. */
public final class MendingRemoverConfig {

    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue FOUND_IN_CHESTS;
    private static final ModConfigSpec.BooleanValue VILLAGER_TRADES;
    private static final ModConfigSpec.ConfigValue<String> ANVIL;
    private static final ModConfigSpec.BooleanValue KEEP_EXISTING;
    private static final ModConfigSpec.BooleanValue SLOW;
    private static final ModConfigSpec.IntValue SLOW_PERCENT;
    private static final ModConfigSpec.ConfigValue<String> ALLOWED_ITEMS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("With everything left at its default, Mending is removed from the game completely.");
        builder.push("general");
        FOUND_IN_CHESTS = builder.comment("Mending can be found in loot (chests, fishing, mob drops) and works.")
                .define("foundInChests", false);
        VILLAGER_TRADES = builder.comment("Librarians may sell Mending books.").define("villagerTrades", false);
        ANVIL = builder.comment("Using Mending in an anvil: auto (only when Mending is in the game), on, off.")
                .define("anvil", "auto");
        KEEP_EXISTING = builder.comment("Gear and books players already have keep their Mending, and it keeps working.")
                .define("keepExistingMending", false);
        SLOW = builder.comment("Keep Mending in the game, but make it repair slower.").define("slowMending", false);
        SLOW_PERCENT = builder.comment("Repair speed while slowMending is true, percent of normal.")
                .defineInRange("slowMendingPercent", 50, 1, 100);
        ALLOWED_ITEMS = builder.comment("Keep Mending in the game, but only on these items (comma separated),",
                        "for example \"minecraft:elytra\". Empty = no restriction.")
                .define("allowedItems", "");
        builder.pop();
        SPEC = builder.build();
    }

    private MendingRemoverConfig() {
    }

    /** Falls back to the defaults while the config is not loaded. */
    public static MendingRules.Values values() {
        if (!SPEC.isLoaded()) {
            return MendingRules.DEFAULTS;
        }
        return new MendingRules.Values(FOUND_IN_CHESTS.get(), VILLAGER_TRADES.get(), MendingRules.Anvil.parse(ANVIL.get()),
                KEEP_EXISTING.get(), SLOW.get(), SLOW_PERCENT.get(),
                MendingRules.normalizeIds(Arrays.asList(ALLOWED_ITEMS.get().split(","))));
    }
}
