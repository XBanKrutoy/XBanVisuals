package ru.xban.visuals;

/** Состояние Free Look: камера поворачивается отдельно от игрока. */
public final class FreeLook {
    public static boolean active = false;
    public static float yaw = 0f;
    public static float pitch = 0f;

    private FreeLook() {
    }
}
