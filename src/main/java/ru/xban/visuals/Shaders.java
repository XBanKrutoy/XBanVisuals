package ru.xban.visuals;

import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** Мост к Iris (через рефлексию): список паков, включение, выключение. Сами шейдеры загружает Iris. */
final class Shaders {

    /** {название, описание, нагрузка} */
    static final String[][] RECOMMENDED = {
            {"Complementary Reimagined", "Лучший баланс красоты и FPS, очень популярный", "Средняя"},
            {"MakeUp - Ultra Fast", "Очень лёгкий, красивый даже на слабых ПК", "Лёгкая"},
            {"Solas Shader", "Мягкие стилизованные цвета, лёгкий", "Лёгкая"},
            {"Photon", "Современное освещение и атмосфера", "Средняя"},
            {"BSL Shaders", "Классика: реалистичные облака и вода", "Средняя"},
            {"Bliss", "Атмосферный, стилизованный, красивое небо", "Средняя"},
            {"Rethinking Voxels", "Трассировка света, очень красивый", "Тяжёлая"},
            {"Nostalgia Shader", "Уютная картинка, лёгкий", "Лёгкая"},
            {"Sildurs Vibrant Shaders", "Яркие цвета, есть Lite-версия", "Лёгкая"},
            {"Chocapic13 Shaders", "Старая добрая классика, быстрый", "Лёгкая"}
    };

    private Shaders() {
    }

    static boolean irisPresent() {
        try {
            Class.forName("net.irisshaders.iris.Iris");
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    static Path packsDir() {
        try {
            Object p = Class.forName("net.irisshaders.iris.Iris").getMethod("getShaderpacksDirectory").invoke(null);
            if (p instanceof Path path) return path;
        } catch (Throwable ignored) {
        }
        return FabricLoader.getInstance().getGameDir().resolve("shaderpacks");
    }

    static List<String> installed() {
        List<String> out = new ArrayList<>();
        Path dir = packsDir();
        try {
            if (Files.isDirectory(dir)) {
                try (Stream<Path> st = Files.list(dir)) {
                    st.forEach(p -> {
                        String n = p.getFileName().toString();
                        if (Files.isDirectory(p) || n.toLowerCase().endsWith(".zip")) out.add(n);
                    });
                }
            }
        } catch (Exception ignored) {
        }
        out.sort(String.CASE_INSENSITIVE_ORDER);
        return out;
    }

    private static Object config() throws Exception {
        return Class.forName("net.irisshaders.iris.Iris").getMethod("getIrisConfig").invoke(null);
    }

    static String current() {
        try {
            Object cfg = config();
            Method m = cfg.getClass().getMethod("getShaderPackName");
            Object o = m.invoke(cfg);
            if (o instanceof Optional<?> opt && opt.isPresent()) return String.valueOf(opt.get());
        } catch (Throwable ignored) {
        }
        return "";
    }

    static boolean enabled() {
        try {
            Object cfg = config();
            Object o = cfg.getClass().getMethod("areShadersEnabled").invoke(cfg);
            return o instanceof Boolean b && b;
        } catch (Throwable t) {
            return false;
        }
    }

    private static String run(String pack, boolean enable) {
        if (!irisPresent()) return "Iris не найден";
        try {
            Object cfg = config();
            if (pack != null) cfg.getClass().getMethod("setShaderPackName", String.class).invoke(cfg, pack);
            cfg.getClass().getMethod("setShadersEnabled", boolean.class).invoke(cfg, enable);
            cfg.getClass().getMethod("save").invoke(cfg);
            Class.forName("net.irisshaders.iris.Iris").getMethod("reload").invoke(null);
            return enable ? "Шейдеры включены" : "Шейдеры выключены";
        } catch (Throwable t) {
            t.printStackTrace();
            return "Не удалось применить (смотри логи)";
        }
    }

    static String apply(String pack) {
        return run(pack, true);
    }

    static String disable() {
        return run(null, false);
    }
}
