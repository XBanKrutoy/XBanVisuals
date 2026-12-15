package ru.xban.visuals;

import java.util.HashMap;
import java.util.Map;

/** Плавные анимации (переключатели, нажатия клавиш, наведение). */
final class Anim {
    private static final Map<String, Float> VAL = new HashMap<>();
    private static final Map<String, Long> TIME = new HashMap<>();
    private static final Map<String, Long> STAMP = new HashMap<>();

    private Anim() {
    }

    /** Возвращает 0..1 со сглаживанием. target — куда стремится значение, dur — время в секундах. */
    static float value(String key, boolean target, double dur) {
        long now = System.nanoTime();
        Long lt = TIME.put(key, now);
        float dt = lt == null ? 0.016f : Math.min(0.1f, (now - lt) / 1e9f);
        Float cur = VAL.get(key);
        float v = cur == null ? (target ? 1f : 0f) : cur;
        float prev = v;
        float step = (float) (dt / dur);
        v = target ? Math.min(1f, v + step) : Math.max(0f, v - step);
        if (target && prev <= 0.02f && v > 0.02f) STAMP.put(key, System.currentTimeMillis());
        VAL.put(key, v);
        return v * v * (3f - 2f * v);
    }

    static long since(String key) {
        Long s = STAMP.get(key);
        return s == null ? 100000L : System.currentTimeMillis() - s;
    }
}
