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
        public final boolean text;
        public final int min, max, step;
        public final String defText;

        Def(String name, String[] options) {
            this.name = name;
            this.options = options;
            this.numeric = false;
            this.text = false;
            this.min = 0;
            this.max = options.length - 1;
            this.step = 1;
            this.defText = "";
        }

        Def(String name, int min, int max, int step) {
            this.name = name;
            this.options = new String[0];
            this.numeric = true;
            this.text = false;
            this.min = min;
            this.max = max;
            this.step = step;
            this.defText = "";
        }

        Def(String name, String defText) {
            this.name = name;
            this.options = new String[0];
            this.numeric = false;
            this.text = true;
            this.min = 0;
            this.max = 0;
            this.step = 1;
            this.defText = defText;
        }

        public boolean isOnOff() {
            return !numeric && !text && options.length == 2 && options[0].equals("Вкл") && options[1].equals("Выкл");
        }
    }

    public static class Marker {
        public String name;
        public int x, y, z;
        public int color;
        public int shape = 0;
        public boolean visible = true;

        public Marker() {
        }

        public Marker(String name, int x, int y, int z, int color) {
            this.name = name;
            this.x = x;
            this.y = y;
            this.z = z;
            this.color = color;
        }
    }

    public static final Map<String, Boolean> MODULES = new LinkedHashMap<>();
    public static final Map<String, Integer> VALUES = new LinkedHashMap<>();
    public static final Map<String, String> TEXTS = new LinkedHashMap<>();
    public static final Map<String, Integer> POS = new LinkedHashMap<>();
    public static final Map<String, List<Def>> DEFS = new LinkedHashMap<>();
    public static final List<Marker> MARKERS = new ArrayList<>();
    public static final Map<String, Integer> BINDS = new LinkedHashMap<>();

    public static final int[] ACCENTS = {0xFF9B5CFF, 0xFF4CD98A, 0xFF5CC8FF, 0xFFFF4D6A, 0xFFFFC24C, 0xFFFF7ACC};
    public static int accentIndex = 0;

    public static final String[] WING_STYLES = {"Ангел", "Роза", "Дракон", "Ягуар", "Pulse", "Феникс", "Кактус", "Гуль",
            "Бабочка", "Летучая мышь", "Кристалл", "Золотые", "Тёмный ангел", "Лёд", "Огонь", "Космос", "Сакура", "Радужные"};
    public static final String[] HEAD_STYLES = {"Нимб", "Колпак Санты", "Корона", "Рожки", "Ушки", "Орбита звёзд",
            "Рубиновая корона", "Радужная корона", "Обсидиановая корона", "Алмазная корона", "Золотая корона", "Тыква"};
    public static final String[] SWORD_STYLES = {"Prism", "Regalia", "Royal", "Master Sword", "Knight Killer", "Mindshifter", "Классика"};
    public static final String[] EMOTES = {"Победный танец", "Сердечки", "Салют", "Смерч", "Звёздный дождь", "Световой столб", "Ноты"};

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

    private static void txt(String module, String name, String def) {
        DEFS.computeIfAbsent(module, k -> new ArrayList<>()).add(new Def(name, def));
        TEXTS.put(module + "." + name, def);
    }

    static {
        // ---- Визуал
        mod("Jump Circles", true);
        mod("Hit Bubbles", true);
        mod("Kill Effects", true);
        mod("Target ESP", true);
        mod("Atmosphere", false);
        mod("Fullbright", false);
        mod("Zoom", true);
        mod("Custom Hand", false);
        mod("Free Look", true);
        mod("Render Tweaks", false);
        mod("Breadcrumbs", false);
        mod("Trajectories", false);
        // ---- HUD
        mod("Watermark", true);
        mod("Coordinates", true);
        mod("Direction", true);
        mod("Keystrokes", true);
        mod("Armor HUD", true);
        mod("Potion HUD", true);
        mod("Cooldowns HUD", false);
        mod("Saturation HUD", false);
        mod("Inventory HUD", false);
        mod("Item Counter", false);
        mod("Modules List", false);
        mod("Health HUD", false);
        mod("System Info", false);
        // ---- Бой
        mod("CPS Counter", true);
        mod("Combo Counter", true);
        mod("Reach Display", true);
        mod("Target HUD", true);
        mod("Damage Indicators", true);
        mod("Custom Crosshair", false);
        // ---- Косметика
        mod("China Hat", false);
        mod("Wings", false);
        mod("Head Cosmetic", false);
        mod("Back Sword", false);
        mod("Cape", false);
        mod("Tail", false);
        // ---- Утилиты
        mod("Auto Command", false);
        mod("Hit Sounds", false);
        mod("Fake Player", false);
        mod("Markers", true);
        mod("Chat Tweaks", false);
        mod("Custom Main Menu", true);
        mod("Auto Reconnect", false);
        mod("Auto Respawn", false);
        mod("Toggle Sprint", false);
        mod("Background FPS", false);
        mod("Quick Commands", false);
        mod("Hit Marker", true);
        mod("Kill Counter", false);
        mod("Low HP Alert", false);
        mod("Hurt Flash", false);
        mod("Speedometer", false);
        mod("FPS Graph", false);
        mod("Server Info", false);
        mod("Hotkeys HUD", false);
        mod("Durability Alert", false);
        mod("Discord RPC", false);
        // ---- RW
        mod("RW Joiner", false);
        mod("RW Helper", false);
        mod("Streamer Mode", false);

        String[] onOff = {"Вкл", "Выкл"};

        // Визуал
        mode("Jump Circles", "Стиль", 0, "Круг", "Двойной", "Спираль", "Снежинка", "Звезда", "Волна", "Цветок");
        num("Jump Circles", "Размер", 4, 1, 8, 1);
        mode("Jump Circles", "Цвет", 0, "Тема", "Белый", "Радуга", "Лёд", "Огонь", "Золото");


        mode("Hit Bubbles", "Стиль", 0, "Сфера", "Кольцо", "Звёзды", "Сердца", "Тотем");


        mode("Kill Effects", "Стиль", 0, "Тотем", "Фейерверк", "Души", "Сердца");


        mode("Target ESP", "Режим", 2, "Кольцо", "Кубики", "Кристаллы", "Глитч", "Кометы", "Печать");
        num("Target ESP", "Количество", 14, 4, 40, 1);
        num("Target ESP", "Размер", 4, 1, 10, 1);
        num("Target ESP", "Скорость", 4, 1, 10, 1);
        num("Target ESP", "Время, сек", 5, 1, 15, 1);
        mode("Target ESP", "Цвет клиента", 0, onOff);
        mode("Target ESP", "Реакция на урон", 0, onOff);
        mode("Target ESP", "Цвет", 0, "Белый", "Красный", "Радуга", "Золото", "Лёд");

        mode("Atmosphere", "Режим", 0, "Зима", "Метель", "Сакура", "Магия", "Пепел", "Светлячки", "Пыль");
        num("Atmosphere", "Плотность", 5, 1, 10, 1);
        num("Atmosphere", "Радиус", 12, 6, 20, 2);
        num("Atmosphere", "Ветер", 3, 0, 10, 1);
        mode("Atmosphere", "Снежный покров", 0, onOff);
        mode("Atmosphere", "Следы", 0, onOff);
        mode("Atmosphere", "Иней по краям", 0, onOff);
        mode("Atmosphere", "Пар изо рта", 0, onOff);
        mode("Atmosphere", "Снег из-под ног", 0, onOff);

        num("Breadcrumbs", "Секунд", 45, 10, 120, 5);
        mode("Breadcrumbs", "Цвет", 0, "Тема", "Белый", "Радуга", "Золото", "Лёд");
        mode("Trajectories", "Лук и трезубец", 0, onOff);
        mode("Trajectories", "Метка падения", 0, onOff);
        num("Zoom", "FOV зума", 30, 30, 70, 5);
        num("Custom Hand", "Скорость (x0.1)", 15, 4, 30, 1);
        mode("Free Look", "Режим", 0, "Удержание", "Переключение");
        mode("Render Tweaks", "Тряска камеры", 0, onOff);
        mode("Render Tweaks", "Огонь на экране", 0, onOff);
        mode("Render Tweaks", "Вода под водой", 0, onOff);
        mode("Render Tweaks", "Оверлей в блоке", 0, onOff);
        mode("Render Tweaks", "Тошнота и портал", 0, onOff);
        mode("Render Tweaks", "Тыква и ледяной снег", 0, onOff);
        mode("Render Tweaks", "Виньетка границы мира", 0, onOff);
        mode("Render Tweaks", "Анимация тотема", 1, onOff);

        // HUD
        mode("Watermark", "Размер", 0, "Малый", "Средний");
        mode("Watermark", "Название", 0, onOff);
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

        mode("Armor HUD", "Показ", 0, "Число", "Проценты");
        mode("Potion HUD", "Стиль", 0, "Панель", "Список");
        mode("Cooldowns HUD", "Предметы", 1, "Все", "Только именные");
        mode("Item Counter", "Предмет", 0, "Тотемы", "Золотые яблоки", "Чар. яблоки", "Жемчуг", "Кристаллы", "Опыт");

        // Бой
        mode("Damage Indicators", "Цвет", 0, "Красный", "Белый", "Золото", "Тема");
        mode("Custom Crosshair", "Стиль", 0, "Крест", "Точка", "Круг");
        num("Custom Crosshair", "Размер", 5, 2, 12, 1);
        num("Custom Crosshair", "Зазор", 3, 0, 8, 1);
        mode("Custom Crosshair", "Цвет", 0, "Тема", "Белый", "Красный", "Зелёный", "Радуга");

        // Косметика
        mode("China Hat", "Тип", 0, "3D модель", "Частицы");
        mode("China Hat", "Стиль", 0, "Классика", "Купол", "Двойная", "Звёздная");
        num("China Hat", "Размер", 6, 3, 12, 1);
        num("China Hat", "Высота", 4, 1, 8, 1);
        mode("China Hat", "Цвет", 0, "Тема", "Белый", "Красный", "Золото", "Радуга");
        mode("China Hat", "Свечение", 1, onOff);
        mode("Wings", "Тип", 0, "3D модель", "Частицы");
        mode("Wings", "Стиль", 0, WING_STYLES);
        num("Wings", "Скорость", 4, 1, 10, 1);
        num("Wings", "Размах", 8, 4, 14, 1);
        num("Wings", "Плотность", 3, 1, 5, 1);
        mode("Wings", "Цвет", 0, "Оригинал", "Тема", "Радуга", "Белый", "Золото", "Лёд");
        mode("Wings", "Анимация", 0, "Взмахи", "Парение", "Статично");
        mode("Wings", "Свечение", 1, onOff);
        mode("Head Cosmetic", "Тип", 0, "3D модель", "Частицы");
        mode("Head Cosmetic", "Стиль", 1, HEAD_STYLES);
        mode("Head Cosmetic", "Свечение", 1, onOff);
        mode("Back Sword", "Тип", 0, "3D модель", "Частицы");
        mode("Back Sword", "Стиль", 0, SWORD_STYLES);
        mode("Back Sword", "Свечение", 1, onOff);
        mode("Cape", "Стиль", 0, "Королевский", "Ночь", "Лёд", "Огонь", "Pulse", "Радужный");
        num("Cape", "Размер", 10, 6, 14, 1);
        mode("Tail", "Стиль", 0, "Лиса", "Кошка", "Волк", "Дракон");
        mode("Tail", "Анимация", 0, "Виляет", "Статично");

        // Утилиты
        mode("Auto Command", "Команды", 2, "/fix all", "Своя", "Обе");
        num("Auto Command", "Интервал /fix all (сек)", 160, 10, 600, 1);
        txt("Auto Command", "Команда", "/feed");
        num("Auto Command", "Интервал своей (сек)", 125, 10, 600, 1);
        mode("Markers", "Дистанция", 0, onOff);
        mode("Markers", "Стрелки у края", 0, onOff);
        mode("Markers", "Форма", 0, "Ромб", "Круг", "Флаг", "Звезда");
        num("Markers", "Размер", 4, 2, 9, 1);
        num("Markers", "Скрывать ближе (м)", 0, 0, 30, 1);
        num("Markers", "Лимит дистанции (м)", 0, 0, 3000, 50);
        mode("Markers", "Лучи из частиц", 1, onOff);
        mode("Chat Tweaks", "Время в чате", 0, onOff);
        mode("Chat Tweaks", "Подсвечивать мой ник", 0, onOff);
        mode("Auto Reconnect", "Задержка", 1, "3 сек", "5 сек", "10 сек", "30 сек");
        num("Auto Reconnect", "Попыток", 10, 1, 50, 1);
        mode("Toggle Sprint", "Режим", 0, "Всегда бежать", "Только вперёд");
        num("Background FPS", "FPS в фоне", 15, 5, 60, 5);
        txt("Quick Commands", "Команда 1", "/hub");
        txt("Quick Commands", "Команда 2", "/home");
        txt("Quick Commands", "Команда 3", "/spawn");
        mode("Hit Sounds", "Звук", 0, "Орб", "Level-up", "Стрела", "Крит");
        num("Hit Sounds", "Громкость", 6, 1, 10, 1);
        num("Hit Sounds", "Тон (x0.1)", 12, 5, 20, 1);
        mode("Hit Sounds", "Звук при убийстве", 1, onOff);
        txt("Fake Player", "Имя", "Player");
        mode("Fake Player", "Режим", 0, "Стоит на месте", "Повторяет вас");
        mode("Hit Marker", "Стиль", 0, "Крест", "Кольцо", "Точки");
        mode("Hit Marker", "Цвет", 2, "Тема", "Белый", "Красный", "Золото", "Радуга");
        num("Low HP Alert", "Порог HP", 6, 2, 12, 1);
        mode("Hurt Flash", "Цвет", 0, "Красный", "Белый", "Тема");
        num("Hurt Flash", "Сила", 5, 1, 10, 1);
        mode("Speedometer", "Единицы", 0, "блок/с", "км/ч");
        num("FPS Graph", "Ширина", 60, 30, 120, 10);
        mode("Durability Alert", "Порог", 1, "10%", "20%", "30%");
        txt("Discord RPC", "Application ID", "");
        txt("Discord RPC", "Строка", "Играет на {server}");
        mode("Discord RPC", "Показывать сервер", 0, onOff);

        // RW
        num("RW Joiner", "Гриф", 54, 1, 60, 1);
        txt("RW Joiner", "Команда", "grief {n}");
        num("RW Joiner", "Задержка (сек)", 2, 1, 10, 1);
        mode("RW Joiner", "Автоподбор команды", 0, onOff);
        mode("RW Joiner", "Только ReallyWorld", 0, onOff);
        mode("RW Joiner", "Сообщения", 0, onOff);

        mode("RW Helper", "Закрывать меню", 1, onOff);
        mode("RW Helper", "Фильтр слов", 1, onOff);
        mode("RW Helper", "Анти-удочка на спавне", 0, onOff);
        mode("RW Helper", "Скрывать рекламу в чате", 1, onOff);
        mode("RW Helper", "Подсвечивать ник в чате", 1, onOff);
        mode("RW Helper", "Звук при упоминании ника", 1, onOff);
        mode("RW Helper", "Таймер ловушки", 0, onOff);
        num("RW Helper", "Время ловушки (сек)", 15, 5, 60, 1);
        mode("RW Helper", "Радиус действия предметов", 0, onOff);
        num("RW Helper", "Радиус (блоки)", 5, 1, 20, 1);
        txt("RW Helper", "Свои запрещённые слова", "");

        txt("Streamer Mode", "Ник", "Player");
        mode("Streamer Mode", "Заменять в чате", 0, onOff);
        mode("Streamer Mode", "Скрыть координаты", 0, onOff);
        mode("Streamer Mode", "Скрыть сервер", 0, onOff);
    }

    private static class Data {
        public Map<String, Boolean> modules;
        public Map<String, Integer> values;
        public Map<String, String> texts;
        public Map<String, Integer> pos;
        public List<Marker> markers;
        public Map<String, Integer> binds;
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

    public static String text(String module, String setting) {
        return TEXTS.getOrDefault(module + "." + setting, "");
    }

    public static String opt(String module, String setting) {
        List<Def> list = DEFS.get(module);
        if (list != null) {
            for (Def d : list) {
                if (d.name.equals(setting) && !d.numeric && !d.text && d.options.length > 0) {
                    int i = Math.max(0, Math.min(d.options.length - 1, val(module, setting)));
                    return d.options[i];
                }
            }
        }
        return "";
    }

    public static void setVal(String module, String setting, int v) {
        VALUES.put(module + "." + setting, v);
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
                    if (d.texts != null) {
                        d.texts.forEach((k, v) -> {
                            if (TEXTS.containsKey(k) && v != null) TEXTS.put(k, v);
                        });
                    }
                    if (d.pos != null) POS.putAll(d.pos);
                    if (d.markers != null) {
                        MARKERS.clear();
                        MARKERS.addAll(d.markers);
                        MARKERS.removeIf(mk -> "Смерть".equals(mk.name));
                    }
                    if (d.binds != null) {
                        BINDS.clear();
                        d.binds.forEach((k, v) -> {
                            if (MODULES.containsKey(k) && v != null && v > 0) BINDS.put(k, v);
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
            d.texts = TEXTS;
            d.pos = POS;
            d.markers = MARKERS;
            d.binds = BINDS;
            d.accent = accentIndex;
            Files.writeString(path(), GSON.toJson(d));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static Path slotPath(int n) {
        return FabricLoader.getInstance().getConfigDir().resolve("xvisuals-slot" + n + ".json");
    }

    public static boolean slotExists(int n) {
        return Files.exists(slotPath(n));
    }

    public static void saveSlot(int n) {
        try {
            save();
            Files.copy(path(), slotPath(n), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void loadSlot(int n) {
        try {
            if (!slotExists(n)) return;
            Files.copy(slotPath(n), path(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            load();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
