package ru.xban.visuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class Config {
    public static final Map<String, Boolean> MODULES = new LinkedHashMap<>();

    static {
        for (String s : new String[]{"Watermark", "FPS & Ping", "Coordinates", "Direction", "Armor HUD",
                "Potion HUD", "Keystrokes", "CPS Counter", "Combo Counter", "Reach Display", "Target HUD"}) {
            MODULES.put(s, true);
        }
        MODULES.put("Fullbright", false);
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("xbanvisuals.json");
    }

    public static boolean on(String key) {
        return MODULES.getOrDefault(key, false);
    }

    public static void load() {
        try {
            Path p = path();
            if (Files.exists(p)) {
                Map<String, Boolean> m = GSON.fromJson(Files.readString(p), new TypeToken<Map<String, Boolean>>() {}.getType());
                if (m != null) m.forEach((k, v) -> { if (MODULES.containsKey(k)) MODULES.put(k, v); });
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        try {
            Files.writeString(path(), GSON.toJson(MODULES));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
