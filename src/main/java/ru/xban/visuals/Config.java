package ru.xban.visuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Config {

    public static class Def {
        public final String name;
        public final String[] options;
        public final boolean numeric;
        public final int min, max, step;

        Def(String name, String[] options) {
            this.name = name;
            this.options = options;
            this.numeric = false;
            this.min = 0;
            this.max = options.length - 1;
            this.step = 1;
        }

        Def(String name, int min, int max, int step) {
            this.name = name;
            this.options = new String[0];
            this.numeric = true;
            this.min = min;
            this.max = max;
            this.step = step;
        }
    }

    public static final Map<String, Boolean> MODULES = new LinkedHashMap<>();
    public static final Map<String, Integer> VALUES = new LinkedHashMap<>();
    public static final Map<String, List<Def>> DEFS = new LinkedHashMap<>();

    public static final int[] ACCENTS = {0xFF9B5CFF, 0xFF5CC8FF, 0xFFFF4D6A, 0xFF4CD98A, 0xFFFFC24C, 0xFFFF7ACC};
    public static int accentIndex = 0;

    private static void mod(String name, boolean on) {
        MODULES.put(name, on);
    }

    private static void mode(String module, String name, int def, String... options) {
        DEFS.computeIfAbsent(module, k -> new ArrayList<>()).add(new Def(name, options));
        VALUES.put(module + "." + name, def);
    }

    private static void num(String module, String name, int def, int min, int max, int step) {
        DEFS.computeIfAbsent(module, k -> new ArrayList<>()).add(new Def(name, min, max, step));
        VALUES.put(module + "." + name, def);
    }

    static {
        // Инфо
        mod("Watermark", true);
        mod("Coordinates", true);
        mod("Direction", true);
        mod("Keystrokes", true);
        mod("Snowfall", true);
        // Бой
        mod("CPS Counter", true);
        mod("Combo Counter", true);
        mod("Reach Display", true);
        mod("Target HUD", true);
        mod("Damage Indicators", true);
        mod("Custom Crosshair", false);
        // Экипировка
        mod("Armor HUD", true);
        mod("Potion HUD", true);
        mod("Item Counter", false);
        // Эффекты
        mod("Jump Circles", true);
        mod("Trails", false);
        mod("Hit Bubbles", true);
        mod("Particles", false);
        mod("Kill Effects", true);
        mod("Fireflies", false);
        mod("Target ESP", true);
        // Косметика
        mod("China Hat", false);
        mod("Wings", false);
        mod("Head Cosmetic", false);
        mod("Companion", false);
        // Атмосфера
        mod("Atmosphere", false);
        mod("Weather", false);
        // Утилиты
        mod("Fullbright", false);
        mod("Zoom", true);
        mod("System Info", false);
        mod("Health HUD", false);

        String[] onOff = {"Вкл", "Выкл"};

        mode("Watermark", "Ник", 0, onOff);
        mode("Watermark", "Пинг", 0, onOff);
        mode("Watermark", "FPS", 0, onOff);
        mode("Watermark", "Время", 1, onOff);
        mode("Watermark", "Сервер", 1, onOff);

        mode("Coordinates", "Биом", 0, onOff);
        mode("Direction", "Стиль", 0, "Компас", "Текст");

        mode("Keystrokes", "Размер", 0, "Малый", "Средний");
        mode("Keystrokes", "Мышь", 0, onOff);
        mode("Keystrokes", "Пробел", 0, onOff);
        mode("Keystrokes", "Сторона", 0, "Слева", "Справа");

        num("Snowfall", "Плотность", 40, 10, 120, 10);

        mode("Damage Indicators", "Цвет", 0, "Красный", "Белый", "Золото", "Тема");

        mode("Custom Crosshair", "Стиль", 0, "Крест", "Точка", "Круг");
        num("Custom Crosshair", "Размер", 5, 2, 12, 1);
        num("Custom Crosshair", "Зазор", 3, 0, 8, 1);
        mode("Custom Crosshair", "Цвет", 0, "Тема", "Белый", "Красный", "Зелёный", "Радуга");

        mode("Armor HUD", "Сторона", 0, "Справа", "Слева");
        mode("Armor HUD", "Показ", 0, "Число", "Проценты");

        mode("Item Counter", "Предмет", 0, "Тотемы", "Золотые яблоки", "Чар. яблоки", "Жемчуг", "Кристаллы", "Опыт");

        mode("Jump Circles", "Стиль", 0, "Круг", "Двойной", "Спираль", "Снежинка", "Звезда");
        num("Jump Circles", "Размер", 4, 1, 8, 1);
        mode("Jump Circles", "Цвет", 0, "Тема", "Белый", "Радуга", "Лёд", "Огонь", "Золото");

        mode("Trails", "Стиль", 0, "Дым", "Искры", "Снежинки", "Сердца", "Огонь", "Радуга");
        num("Trails", "Плотность", 3, 1, 6, 1);

        mode("Hit Bubbles", "Стиль", 0, "Сфера", "Кольцо", "Звёзды", "Сердца");

        mode("Particles", "Стиль", 0, "Снежинки", "Сердца", "Искры", "Огонь", "Магия", "Лепестки");
        num("Particles", "Плотность", 2, 1, 6, 1);

        mode("Kill Effects", "Стиль", 0, "Тотем", "Фейерверк", "Души", "Сердца");

        num("Fireflies", "Плотность", 2, 1, 6, 1);
        mode("Fireflies", "Цвет", 0, "Жёлтый", "Зелёный", "Голубой", "Тема");

        mode("Target ESP", "Стиль", 0, "Кольцо", "Двойное", "Спираль");
        mode("Target ESP", "Цвет", 0, "Тема", "Белый", "Красный", "Радуга");

        mode("China Hat", "Стиль", 0, "Классика", "Купол", "Двойная", "Звёздная");
        num("China Hat", "Размер", 6, 3, 12, 1);
        num("China Hat", "Высота", 4, 1, 8, 1);
        mode("China Hat", "Цвет", 0, "Тема", "Белый", "Красный", "Золото", "Радуга");

        mode("Wings", "Стиль", 0, "Ангел", "Роза", "Дракон", "Ягуар", "Pulse", "Феникс");
        num("Wings", "Скорость", 4, 1, 10, 1);
        num("Wings", "Размах", 8, 4, 14, 1);
        num("Wings", "Плотность", 3, 1, 5, 1);

        mode("Head Cosmetic", "Стиль", 1, "Нимб", "Колпак Санты", "Корона", "Рожки", "Ушки", "Орбита звёзд");

        mode("Companion", "Стиль", 0, "Огонёк", "Бабочка", "Звезда", "Дух");
        mode("Companion", "Цвет", 0, "Тема", "Белый", "Золото", "Лёд");

        mode("Atmosphere", "Режим", 0, "Зима", "Сакура", "Магия", "Пепел", "Светлячки");
        num("Atmosphere", "Плотность", 5, 1, 10, 1);
        num("Atmosphere", "Радиус", 12, 6, 20, 2);
        mode("Atmosphere", "Снежный покров", 0, onOff);
        mode("Atmosphere", "Следы", 0, onOff);

        mode("Weather", "Погода", 1, "Ясно", "Дождь", "Гроза");

        num("Zoom", "FOV зума", 30, 30, 70, 5);
    }

    private static class Data {
        public Map<String, Boolean> modules;
        public Map<String, Integer> values;
        public int accent;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("xvisuals.json");
    }

    public static boolean on(String key) {
        return MODULES.getOrDefault(key, false);
    }

    public static int val(String module, String setting) {
        return VALUES.getOrDefault(module + "." + setting, 0);
    }

    public static boolean flag(String module, String setting) {
        return val(module, setting) == 0;
    }

    public static String opt(String module, String setting) {
        List<Def> list = DEFS.get(module);
        if (list != null) {
            for (Def d : list) {
                if (d.name.equals(setting) && !d.numeric && d.options.length > 0) {
                    int i = Math.max(0, Math.min(d.options.length - 1, val(module, setting)));
                    return d.options[i];
                }
            }
        }
        return "";
    }

    public static void change(String module, Def d, int dir) {
        int cur = val(module, d.name);
        int next;
        if (d.numeric) {
            next = Math.max(d.min, Math.min(d.max, cur + dir * d.step));
        } else {
            next = Math.floorMod(cur + dir, d.options.length);
        }
        VALUES.put(module + "." + d.name, next);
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
                    if (d.values != null) {
                        d.values.forEach((k, v) -> {
                            if (VALUES.containsKey(k) && v != null) VALUES.put(k, v);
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
            d.values = VALUES;
            d.accent = accentIndex;
            Files.writeString(path(), GSON.toJson(d));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
