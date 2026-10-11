package com.samxel.mendingremover;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Tiny JSON config at config/mendingremover.json:
 * <pre>{ "foundInChests": false }</pre>
 * foundInChests=false (default): hard removal.
 * foundInChests=true: Mending can be found in loot and works normally
 * (only the villager trade removal still applies).
 */
public final class MendingRemoverConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String KEY = "foundInChests";

    private static volatile boolean foundInChests = false;

    private MendingRemoverConfig() {
    }

    public static boolean foundInChests() {
        return foundInChests;
    }

    public static boolean isHardRemoval() {
        return !foundInChests;
    }

    public static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve(MendingRemover.MODID + ".json");
        try {
            if (Files.exists(file)) {
                try (Reader reader = Files.newBufferedReader(file)) {
                    JsonObject json = GSON.fromJson(reader, JsonObject.class);
                    if (json != null && json.has(KEY) && json.get(KEY).isJsonPrimitive()) {
                        foundInChests = json.get(KEY).getAsBoolean();
                    }
                }
            } else {
                save(file);
            }
        } catch (IOException | RuntimeException e) {
            MendingRemover.LOGGER.error("Could not read {}, using defaults (foundInChests=false)", file, e);
        }
    }

    private static void save(Path file) throws IOException {
        JsonObject json = new JsonObject();
        json.addProperty(KEY, foundInChests);
        Files.createDirectories(file.getParent());
        try (Writer writer = Files.newBufferedWriter(file)) {
            GSON.toJson(json, writer);
        }
    }
}
