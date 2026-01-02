package mocha.treasurebags;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;

import java.io.FileReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class Config {
    private static Map<String, JsonObject> entries = Collections.emptyMap();


    public static void load() {
        try {
            Path cfg = Path.of("config", "treasure-bags.json");
            JsonObject root;
            if (Files.exists(cfg)) {
                try (FileReader r = new FileReader(cfg.toFile())) {
                    root = JsonParser.parseReader(r).getAsJsonObject();
                }
            } else {
                String defaultJson = getDefaultConfig();
                Files.writeString(cfg, defaultJson);

                root = JsonParser.parseString(defaultJson).getAsJsonObject();
            }

            Map<String, JsonObject> map = new HashMap<>();
            for (Map.Entry<String, JsonElement> e : root.entrySet()) {
                if (e.getValue().isJsonObject()) map.put(e.getKey(), e.getValue().getAsJsonObject());
            }
            entries = Map.copyOf(map);
            TreasureBags.LOGGER.info("Loaded {} treasure bag entries", entries.size());
        } catch (Exception ex) {
            TreasureBags.LOGGER.error("Failed to load treasure-bags config", ex);
            ex.printStackTrace();
            entries = Collections.emptyMap();
        }
    }

    public static Map<String, JsonObject> getEntries() {
        return entries;
    }

    public static Optional<Integer> getColor(String entityId, int index) {
        if (!entries.containsKey(entityId)) return Optional.of(Integer.parseUnsignedInt("FFFFFF", 16));

        try {
            String hex = entries.get(entityId).get("color" + (index + 1)).toString();
            if (hex == null) return Optional.empty();

            return Optional.of(Integer.parseUnsignedInt(hex.replace("#", "").replace("\"", ""), 16));
        } catch (Exception e) {
            e.printStackTrace();
            return Optional.of(Integer.parseUnsignedInt("FFFFFF", 16));
        }

    }

    public static String getDefaultConfig() {
        return """
                {
                    "minecraft:wither": {
                        "color1": "#212121",
                        "color2": "#888888"
                    },
                    "minecraft:ender_dragon": {
                        "color1": "#212121",
                        "color2": "#9200ff"
                    },
                    "minecraft:elder_guardian": {
                        "color1": "#5e8786",
                        "color2": "#ffa700"
                    },
                    "minecraft:warden": {
                        "color1": "#003951",
                        "color2": "#00acb4"
                    }
                }
                """;
    }
}
