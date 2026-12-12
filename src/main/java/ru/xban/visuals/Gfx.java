package ru.xban.visuals;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

public class Gfx {
    public static final Identifier LOGO = Identifier.of("xbanvisuals", "textures/gui/logo.png");

    public static int alpha(int color, int a) {
        return (Math.max(0, Math.min(255, a)) << 24) | (color & 0xFFFFFF);
    }

    public static void round(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 2, y, x + w - 2, y + h, color);
        ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
        ctx.fill(x, y + 2, x + w, y + h - 2, color);
    }

    public static void logo(DrawContext ctx, int x, int y, int size) {
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO, x, y, 0f, 0f, size, size, 128, 128, 128, 128);
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }

    /** Падающий снег. seed сдвигает узор, чтобы слои не совпадали. */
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

    /** Сосульки, свисающие с линии y. */
    public static void icicles(DrawContext ctx, int x1, int x2, int y, int color) {
        for (int x = x1; x < x2; x += 13) {
            int len = 5 + ((x * 7) % 9);
            for (int j = 0; j < len; j++) {
                int half = Math.max(0, 2 - (j * 3) / len);
                ctx.fill(x - half, y + j, x + half + 1, y + j + 1, color);
            }
        }
    }
}
