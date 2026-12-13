package ru.xban.visuals;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

public class Gfx {
    public static final Identifier LOGO = Identifier.of("xvisuals", "textures/gui/logo.png");

    public static int alpha(int color, int a) {
        return (Math.max(0, Math.min(255, a)) << 24) | (color & 0xFFFFFF);
    }

    public static void round(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 2, y, x + w - 2, y + h, color);
        ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
        ctx.fill(x, y + 2, x + w, y + h - 2, color);
    }

    /** Таблетка с полностью скруглёнными краями. */
    public static void pill(DrawContext ctx, int x, int y, int w, int h, int color) {
        int r = h / 2;
        for (int dy = 0; dy < h; dy++) {
            double d = r - dy - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(Math.max(0.0, (double) r * r - d * d)));
            if (inset * 2 >= w) continue;
            ctx.fill(x + inset, y + dy, x + w - inset, y + dy + 1, color);
        }
    }

    public static void circle(DrawContext ctx, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.round(Math.sqrt(Math.max(0.0, (double) r * r - (double) dy * dy)));
            ctx.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, color);
        }
    }

    public static void logo(DrawContext ctx, int x, int y, int size) {
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO, x, y, 0f, 0f, size, size, 128, 128, 128, 128);
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }

    public static void snow(DrawContext ctx, int w, int h, int count, int maxAlpha, int seed) {
        double t = System.currentTimeMillis() / 1000.0;
        for (int n = 0; n < count; n++) {
            int i = n + seed;
            double rx = frac(i * 0.61803398875);
            double speed = 14 + (i * 37 % 30);
            double sway = Math.sin(t * 0.8 + i) * 8;
            double x = rx * w + sway;
            double y = ((t * speed + i * 53.0) % (h + 12)) - 6;
            int size = (i % 4 == 0) ? 2 : 1;
            int a = Math.max(40, maxAlpha - (i % 3) * 35);
            ctx.fill((int) x, (int) y, (int) x + size, (int) y + size, alpha(0xFFFFFF, a));
        }
    }

    public static void icicles(DrawContext ctx, int x1, int x2, int y, int color) {
        for (int x = x1; x < x2; x += 13) {
            int len = 5 + ((x * 7) % 9);
            for (int j = 0; j < len; j++) {
                int half = Math.max(0, 2 - (j * 3) / len);
                ctx.fill(x - half, y + j, x + half + 1, y + j + 1, color);
            }
        }
    }

    public static int hsv(float h, float s, float v) {
        h = h - (float) Math.floor(h);
        float f = h * 6f;
        int i = (int) f;
        float ff = f - i;
        float p = v * (1 - s), q = v * (1 - s * ff), t = v * (1 - s * (1 - ff));
        float r = 0, g = 0, b = 0;
        switch (i % 6) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    public static int lerpColor(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    /** Цвет по названию из настроек. phase нужен для радуги. */
    public static int colorByName(String name, int phase) {
        return switch (name) {
            case "Белый" -> 0xFFFFFF;
            case "Радуга" -> hsv((phase % 360) / 360f, 0.75f, 1f);
            case "Лёд" -> 0x9BE7FF;
            case "Огонь" -> 0xFF7A1A;
            case "Золото" -> 0xFFD866;
            case "Красный" -> 0xFF3B3B;
            case "Зелёный" -> 0x6AFF8A;
            case "Жёлтый" -> 0xF2E96A;
            case "Голубой" -> 0x6AD8FF;
            default -> Config.accent() & 0xFFFFFF;
        };
    }

    public static void border(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 1, y, x + w - 1, y + 1, color);
        ctx.fill(x + 1, y + h - 1, x + w - 1, y + h, color);
        ctx.fill(x, y + 1, x + 1, y + h - 1, color);
        ctx.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    public static void line(DrawContext ctx, int x1, int y1, int x2, int y2, int color) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        if (steps == 0) {
            ctx.fill(x1, y1, x1 + 1, y1 + 1, color);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            int x = x1 + (x2 - x1) * i / steps;
            int y = y1 + (y2 - y1) * i / steps;
            ctx.fill(x, y, x + 1, y + 1, color);
        }
    }

    public static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
