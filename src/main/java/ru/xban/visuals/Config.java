package ru.xban.visuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class Config {
    public static final Map<String, Boolean> MODULES = new LinkedHashMap<>();

    public static final int[] ACCENTS = {0xFF6C7BFF, 0xFFB06CFF, 0xFF4CD98A, 0xFFFF6C8A, 0xFF4CCBFF, 0xFFFFB84C};
    public static int accentIndex = 0;

    static {
        for (String s : new String[]{"Watermark", "FPS & Ping", "Coordinates", "Direction", "Armor HUD",
                "Potion HUD", "Keystrokes", "CPS Counter", "Combo Counter", "Reach Display", "Target HUD"}) {
            MODULES.put(s, true);
        }
        MODULES.put("Fullbright", false);
    }

    private static class Data {
        public Map<String, Boolean> modules;
        public int accent;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("xbanvisuals.json");
    }

    public static boolean on(String key) {
        return MODULES.getOrDefault(key, false);
    }

    public static int accent() {
        return ACCENTS[Math.floorMod(accentIndex, ACCENTS.length)];
    }

    public static void nextAccent() {
        accentIndex = (accentIndex + 1) % ACCENTS.length;
    }

    public static void load() {
        try {
            Path p = path();
            if (Files.exists(p)) {
                Data d = GSON.fromJson(Files.readString(p), Data.class);
                if (d != null) {
                    if (d.modules != null) d.modules.forEach((k, v) -> { if (MODULES.containsKey(k) && v != null) MODULES.put(k, v); });
                    accentIndex = d.accent;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        try {
            Data d = new Data();
            d.modules = MODULES;
            d.accent = accentIndex;
            Files.writeString(path(), GSON.toJson(d));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
