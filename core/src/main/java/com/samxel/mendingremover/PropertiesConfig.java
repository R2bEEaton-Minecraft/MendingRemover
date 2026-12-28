package com.samxel.mendingremover;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

/**
 * The Fabric config, {@code config/mendingremover.properties} - the same file the earlier 1.21 jar wrote, with its
 * {@code foundInChests} key. Missing keys are added (existing values are kept).
 */
public final class PropertiesConfig {

    private static final List<String> KEYS = List.of("foundInChests", "villagerTrades", "anvil", "keepExistingMending",
            "slowMending", "slowMendingPercent", "allowedItems");

    private PropertiesConfig() {
    }

    /** Reads (and creates or completes) the file. Never throws for bad content: bad values fall back to defaults. */
    public static MendingRules.Values load(Path file) throws IOException {
        Properties props = new Properties();
        boolean exists = Files.exists(file);
        if (exists) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                props.load(reader);
            }
        }
        MendingRules.Values d = MendingRules.DEFAULTS;
        MendingRules.Values values = new MendingRules.Values(
                bool(props, "foundInChests", d.foundInChests()),
                bool(props, "villagerTrades", d.villagerTrades()),
                MendingRules.Anvil.parse(props.getProperty("anvil")),
                bool(props, "keepExistingMending", d.keepExistingMending()),
                bool(props, "slowMending", d.slowMending()),
                integer(props, "slowMendingPercent", d.slowMendingPercent()),
                MendingRules.normalizeIds(Arrays.asList(props.getProperty("allowedItems", "").split(","))));
        if (!exists || !props.stringPropertyNames().containsAll(KEYS)) {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            Files.writeString(file, render(values), StandardCharsets.UTF_8);
        }
        return values;
    }

    private static boolean bool(Properties props, String key, boolean fallback) {
        String raw = props.getProperty(key);
        if (raw == null) {
            return fallback;
        }
        raw = raw.trim();
        return raw.equalsIgnoreCase("true") || (!raw.equalsIgnoreCase("false") && fallback);
    }

    private static int integer(Properties props, String key, int fallback) {
        try {
            return Integer.parseInt(props.getProperty(key, "").trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String render(MendingRules.Values v) {
        return """
                # MendingRemover config. Restart the server after changing it.
                # With everything left at its default, Mending is removed from the game completely.

                # Mending can be found in loot (chests, fishing, mob drops) and works.
                foundInChests=%s
                # Librarians may sell Mending books.
                villagerTrades=%s
                # Using Mending in an anvil: auto (only when Mending is in the game), on, off.
                anvil=%s
                # Gear and books players already have keep their Mending, and it keeps working.
                keepExistingMending=%s
                # Keep Mending in the game, but make it repair slower.
                slowMending=%s
                # Repair speed while slowMending is true, 1-100 percent of normal.
                slowMendingPercent=%s
                # Keep Mending in the game, but only on these items (comma separated), e.g. minecraft:elytra
                allowedItems=%s
                """.formatted(v.foundInChests(), v.villagerTrades(), v.anvil().name().toLowerCase(java.util.Locale.ROOT),
                v.keepExistingMending(), v.slowMending(), v.slowMendingPercent(), String.join(",", v.allowedItems()));
    }
}
