package com.riley.freecam.client.feature;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import net.neoforged.fml.loading.FMLPaths;

import com.riley.freecam.SushiFreecam;

// Keybinds are matched by Feature name; unmatched saved entries are kept, not dropped, since a
// disabled feature may be re-enabled later.
final class KeybindStorage {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Integer>>() {}.getType();
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("sushifreecam-keybinds.json");

    private KeybindStorage() {}

    static void load(List<Feature> features) {
        Map<String, Integer> saved = read();
        for (Feature feature : features) {
            Integer keyCode = saved.get(feature.getName());
            if (keyCode != null) {
                feature.setKeyCode(keyCode);
            }
        }
    }

    static void save(List<Feature> features) {
        Map<String, Integer> merged = read();
        for (Feature feature : features) {
            if (feature.hasKeyBound()) {
                merged.put(feature.getName(), feature.getKeyCode());
            } else {
                merged.remove(feature.getName());
            }
        }

        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
                GSON.toJson(merged, writer);
            }
        } catch (IOException e) {
            SushiFreecam.LOGGER.error("Failed to save keybinds to {}", FILE, e);
        }
    }

    private static Map<String, Integer> read() {
        if (!Files.isRegularFile(FILE)) {
            return new HashMap<>();
        }

        try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
            Map<String, Integer> map = GSON.fromJson(reader, MAP_TYPE);
            return map != null ? new HashMap<>(map) : new HashMap<>();
        } catch (IOException e) {
            SushiFreecam.LOGGER.error("Failed to load keybinds from {}", FILE, e);
            return new HashMap<>();
        }
    }
}
