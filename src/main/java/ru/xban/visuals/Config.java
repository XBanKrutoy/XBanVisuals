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

    // фиолетовый (как логотип), ледяной, красный, зелёный, золотой, розовый
    public static final int[] ACCENTS = {0xFF9B5CFF, 0xFF5CC8FF, 0xFFFF4D6A, 0xFF4CD98A, 0xFFFFC24C, 0xFFFF7ACC};
    public static int accentIndex = 0;

    private static void def(String name, boolean on) {
        MODULES.put(name, on);
    }

    static {
        // Инфо
        def("Watermark", true);
        def("FPS & Ping", true);
        def("Coordinates", true);
        def("Direction", true);
        def("Keystrokes", true);
        def("Snowfall", true);
        // Бой
        def("CPS Counter", true);
        def("Combo Counter", true);
        def("Reach Display", true);
        def("Target HUD", true);
        def("Damage Indicators", true);
        def("Custom Crosshair", false);
        // Экипировка
        def("Armor HUD", true);
        def("Potion HUD", true);
        // Эффекты
        def("Jump Circles", true);
        def("Trails", false);
        def("Hit Bubbles", true);
        def("Particles", false);
        def("Kill Effects", true);
        def("Fireflies", false);
        // Косметика
        def("China Hat", false);
        def("Halo", false);
        def("Wings", false);
        def("Target ESP", true);
        // Мир
        def("Fullbright", false);
        def("Zoom", true);
        def("No Weather", false);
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
                    if (d.modules != null) {
                        d.modules.forEach((k, v) -> {
                            if (MODULES.containsKey(k) && v != null) MODULES.put(k, v);
                        });
                    }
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
