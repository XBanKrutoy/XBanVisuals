package ru.xban.visuals;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Все эффекты, косметика и атмосфера (на частицах). */
final class Fx {

    private static class Ring {
        double x, y, z;
        int age, style;
        double maxR;
        String color;
    }

    private final XBanVisuals m;
    private final List<Ring> rings = new ArrayList<>();

    private double cx, cy, cz;
    private boolean compInit = false;

    private final Set<Long> snowPlaced = new HashSet<>();
    private final Map<Long, Integer> footprints = new HashMap<>();
    private int snowCursor = 0;
    private boolean snowFailed = false;

    // ---- крылья: перьев, угол начала, угол конца, провисание, внутренний цвет, внешний цвет, перепонка
    private static final int[] W_N = {6, 5, 4, 5, 6, 6, 3, 3, 5, 4, 5, 6, 6, 5, 6, 6, 5, 6};
    private static final double[] W_A0 = {1.05, 0.95, 1.20, 0.85, 1.10, 1.00, 1.35, 0.80, 0.90, 1.30, 1.10, 1.00, 1.05, 1.00, 1.00, 1.10, 1.00, 1.05};
    private static final double[] W_A1 = {-0.10, 0.00, 0.10, -0.10, -0.20, -0.20, 0.75, -0.10, -0.70, 0.00, 0.10, -0.10, -0.10, 0.00, -0.20, -0.10, -0.10, -0.10};
    private static final double[] W_DROOP = {0.15, 0.12, 0.35, 0.18, 0.20, 0.22, 0.05, -0.25, 0.05, 0.40, 0.05, 0.15, 0.15, 0.10, 0.20, 0.18, 0.15, 0.15};
    private static final int[] W_IN = {0xFFFFFF, 0xFFFFFF, 0x1B3A6B, 0x2A2118, 0x3A1B66, 0xFF3B1A, 0x0F7A1E, 0x8A0E0E, 0xFF7ACC, 0x15121F,
            0x7FE9FF, 0xFFD866, 0x0A0A0F, 0xBFF2FF, 0xFF3B1A, 0x1B0F3A, 0xFFB6D9, 0xFF0000};
    private static final int[] W_OUT = {0xCFE3FF, 0xFF3B4E, 0x4FD1FF, 0xFFC21A, 0xB06CFF, 0xFFC24C, 0x4CD964, 0xFF2A2A, 0x6AD8FF, 0x4B2A6B,
            0xFFFFFF, 0xFFF3B0, 0xC01030, 0x5CC8FF, 0xFFE066, 0x9B5CFF, 0xFFFFFF, 0x0000FF};
    private static final boolean[] W_MEM = {false, false, true, false, false, true, false, true, true, true, false, false, false, true, true, true, true, false};

    Fx(XBanVisuals m) {
        this.m = m;
    }

    void reset() {
        snowPlaced.clear();
        footprints.clear();
        rings.clear();
        compInit = false;
    }

    // ------------------------------------------------------------ helpers

    private static ThreadLocalRandom rnd() {
        return ThreadLocalRandom.current();
    }

    private static boolean on(String s) {
        return Config.on(s);
    }

    private void dust(MinecraftClient c, int rgb, float scale, double x, double y, double z) {
        c.particleManager.addParticle(new DustParticleEffect(rgb & 0xFFFFFF, Math.max(0.2f, Math.min(4f, scale))), x, y, z, 0, 0, 0);
    }

    private void spark(MinecraftClient c, ParticleEffect e, double x, double y, double z, double vx, double vy, double vz) {
        c.particleManager.addParticle(e, x, y, z, vx, vy, vz);
    }

    private static double sym(double v) {
        return (ThreadLocalRandom.current().nextDouble() * 2 - 1) * v;
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }

    // --------------------------------------------------------------- tick

    void tick(MinecraftClient c, ClientPlayerEntity p, long now, int t) {
        boolean third = !c.options.getPerspective().isFirstPerson();
        Vec3d v = p.getVelocity();
        double hs = Math.sqrt(v.x * v.x + v.z * v.z);

        jump(c, p, v);
        if (third) {
            if (on("China Hat") && Config.val("China Hat", "Тип") == 1) chinaHat(c, p, t);
            if (on("Wings") && Config.val("Wings", "Тип") == 1) wings(c, p, t, p.isOnGround());
            if (on("Head Cosmetic") && (Config.val("Head Cosmetic", "Тип") == 1 || Config.val("Head Cosmetic", "Стиль") == 5)) head(c, p, t);
            if (on("Back Sword") && Config.val("Back Sword", "Тип") == 1) sword(c, p, t);
        }
        if (on("Target ESP")) targetEsp(c, now, t);
        itemRadius(c, p, t);
        markerBeams(c, p, t);
        atmosphere(c, p, t);
    }

    // ------------------------------------------------------- jump circles

    private void jump(MinecraftClient c, ClientPlayerEntity p, Vec3d v) {
        boolean ground = p.isOnGround();
        if (on("Jump Circles") && m.prevGround && !ground && v.y > 0.2) {
            Ring rg = new Ring();
            rg.x = p.getX();
            rg.y = p.getY() + 0.05;
            rg.z = p.getZ();
            rg.style = Config.val("Jump Circles", "Стиль");
            rg.maxR = Config.val("Jump Circles", "Размер") * 0.35;
            rg.color = Config.opt("Jump Circles", "Цвет");
            rings.add(rg);
        }
        m.prevGround = ground;

        Iterator<Ring> it = rings.iterator();
        while (it.hasNext()) {
            Ring rg = it.next();
            double prog = rg.age / 12.0;
            double rad = rg.maxR * (1 - Math.pow(1 - prog, 2));
            drawRing(c, rg, Math.max(0.15, rad));
            rg.age++;
            if (rg.age > 12) it.remove();
        }
    }

    private void ringPoint(MinecraftClient c, Ring rg, double x, double z, double phase) {
        dust(c, Gfx.colorByName(rg.color, (int) (phase * 57) + rg.age * 12), 0.8f, x, rg.y, z);
    }

    private void circleAt(MinecraftClient c, Ring rg, double rad) {
        int n = 14 + (int) (rad * 10);
        for (int k = 0; k < n; k++) {
            double a = Math.PI * 2 * k / n;
            ringPoint(c, rg, rg.x + Math.cos(a) * rad, rg.z + Math.sin(a) * rad, a);
        }
    }

    private void drawRing(MinecraftClient c, Ring rg, double rad) {
        switch (rg.style) {
            case 1 -> {
                circleAt(c, rg, rad);
                circleAt(c, rg, rad * 0.6);
            }
            case 2 -> {
                for (int arm = 0; arm < 3; arm++) {
                    for (int j = 0; j <= 5; j++) {
                        double rj = rad * j / 5.0;
                        double a = arm * Math.PI * 2 / 3 + rg.age * 0.45 + j * 0.4;
                        ringPoint(c, rg, rg.x + Math.cos(a) * rj, rg.z + Math.sin(a) * rj, a);
                    }
                }
            }
            case 3 -> {
                for (int arm = 0; arm < 6; arm++) {
                    double ang = arm * Math.PI / 3;
                    for (int j = 1; j <= 6; j++) {
                        double d = rad * j / 6.0;
                        ringPoint(c, rg, rg.x + Math.cos(ang) * d, rg.z + Math.sin(ang) * d, ang);
                        if (j == 4) {
                            for (int s = -1; s <= 1; s += 2) {
                                double a2 = ang + s * 0.5;
                                double d2 = d + rad * 0.18;
                                ringPoint(c, rg, rg.x + Math.cos(a2) * d2, rg.z + Math.sin(a2) * d2, a2);
                            }
                        }
                    }
                }
            }
            case 4 -> {
                double rot = rg.age * 0.15;
                for (int i = 0; i < 10; i++) {
                    double a1 = rot + i * Math.PI / 5;
                    double a2 = rot + (i + 1) * Math.PI / 5;
                    double r1 = (i % 2 == 0) ? rad : rad * 0.45;
                    double r2 = ((i + 1) % 2 == 0) ? rad : rad * 0.45;
                    for (int s = 0; s < 3; s++) {
                        double f = s / 3.0;
                        double x = Math.cos(a1) * r1 * (1 - f) + Math.cos(a2) * r2 * f;
                        double z = Math.sin(a1) * r1 * (1 - f) + Math.sin(a2) * r2 * f;
                        ringPoint(c, rg, rg.x + x, rg.z + z, a1);
                    }
                }
            }
            case 5 -> {
                for (int k = 0; k < 3; k++) circleAt(c, rg, Math.max(0.1, rad - k * rg.maxR * 0.22));
            }
            case 6 -> {
                int n = 48;
                for (int k = 0; k < n; k++) {
                    double a = Math.PI * 2 * k / n;
                    double r = rad * Math.abs(Math.cos(2 * (a + rg.age * 0.08)));
                    ringPoint(c, rg, rg.x + Math.cos(a) * r, rg.z + Math.sin(a) * r, a);
                }
            }
            default -> circleAt(c, rg, rad);
        }
    }

    // ------------------------------------------------------------- trails

    private void trail(MinecraftClient c, ClientPlayerEntity p, int t) {
        int style = Config.val("Trails", "Стиль");
        int n = Config.val("Trails", "Плотность");
        double px = p.getX(), py = p.getY(), pz = p.getZ();
        int acc = Config.accent();
        for (int k = 0; k < n; k++) {
            double x = px + sym(0.2), y = py + 0.1 + rnd().nextDouble() * 0.5, z = pz + sym(0.2);
            switch (style) {
                case 1 -> spark(c, ParticleTypes.END_ROD, x, y, z, sym(0.01), 0.01, sym(0.01));
                case 2 -> spark(c, ParticleTypes.SNOWFLAKE, x, y, z, 0, -0.01, 0);
                case 3 -> { if (t % 3 == 0) spark(c, ParticleTypes.HEART, x, y + 0.3, z, 0, 0.02, 0); }
                case 4 -> spark(c, ParticleTypes.FLAME, x, y, z, 0, 0.005, 0);
                case 5 -> dust(c, Gfx.hsv(((t * 6 + k * 40) % 360) / 360f, 0.8f, 1f), 1.0f, x, y, z);
                case 6 -> { if (t % 4 == 0) spark(c, ParticleTypes.NOTE, x, y + 0.4, z, rnd().nextDouble(), 0, 0); }
                default -> dust(c, acc, 1.0f, x, y, z);
            }
        }
    }

    private void aura(MinecraftClient c, ClientPlayerEntity p, int t) {
        int style = Config.val("Particles", "Стиль");
        int d = Config.val("Particles", "Плотность");
        double px = p.getX(), py = p.getY(), pz = p.getZ();
        for (int k = 0; k < d; k++) {
            double x = px + sym(0.9), y = py + rnd().nextDouble() * 2.2, z = pz + sym(0.9);
            switch (style) {
                case 1 -> { if (t % 3 == 0) spark(c, ParticleTypes.HEART, x, y, z, 0, 0.02, 0); }
                case 2 -> spark(c, ParticleTypes.END_ROD, x, y, z, sym(0.01), 0.02, sym(0.01));
                case 3 -> spark(c, ParticleTypes.FLAME, x, y, z, 0, 0.01, 0);
                case 4 -> spark(c, ParticleTypes.ENCHANT, x, y + 0.5, z, sym(0.3), 0.3, sym(0.3));
                case 5 -> spark(c, ParticleTypes.CHERRY_LEAVES, x, y + 0.6, z, sym(0.01), -0.03, sym(0.01));
                case 6 -> { if (t % 5 == 0) spark(c, ParticleTypes.NOTE, x, y, z, rnd().nextDouble(), 0, 0); }
                default -> spark(c, ParticleTypes.SNOWFLAKE, x, y + 0.4, z, sym(0.01), -0.04, sym(0.01));
            }
        }
    }

    private void fireflies(MinecraftClient c, ClientPlayerEntity p, int t) {
        int d = Config.val("Fireflies", "Плотность");
        if (t % 3 != 0) return;
        int rgb = Gfx.colorByName(Config.opt("Fireflies", "Цвет"), t);
        for (int k = 0; k < d; k++) {
            dust(c, rgb, 0.6f, p.getX() + sym(7), p.getY() + rnd().nextDouble() * 3, p.getZ() + sym(7));
        }
    }

    // ----------------------------------------------------------- china hat

    private void chinaHat(MinecraftClient c, ClientPlayerEntity p, int t) {
        int style = Config.val("China Hat", "Стиль");
        double R = Config.val("China Hat", "Размер") * 0.1;
        double H = Config.val("China Hat", "Высота") * 0.1 + 0.15;
        String colName = Config.opt("China Hat", "Цвет");
        double top = p.getY() + p.getHeight() + 0.08;
        double px = p.getX(), pz = p.getZ();
        ThreadLocalRandom r = rnd();

        for (int k = 0; k < 9; k++) {
            double a = r.nextDouble() * Math.PI * 2;
            int rgb = Gfx.colorByName(colName, (int) (a * 57) + t * 4);
            double h, rad;
            switch (style) {
                case 1 -> {
                    double phi = r.nextDouble() * Math.PI / 2;
                    rad = R * Math.cos(phi);
                    h = H * Math.sin(phi);
                }
                case 2 -> {
                    if (k % 2 == 0) {
                        h = r.nextDouble() * H * 0.6;
                        rad = R * (1 - h / (H * 0.8));
                    } else {
                        h = H * 0.5 + r.nextDouble() * H * 0.5;
                        rad = R * 0.55 * (1 - (h - H * 0.5) / (H * 0.5));
                    }
                }
                default -> {
                    h = r.nextDouble() * H;
                    rad = R * (1 - h / H);
                }
            }
            dust(c, rgb, 0.9f, px + Math.cos(a) * Math.max(0.02, rad), top + h, pz + Math.sin(a) * Math.max(0.02, rad));
        }
        for (int k = 0; k < 2; k++) {
            double a = r.nextDouble() * Math.PI * 2;
            dust(c, Gfx.colorByName(colName, (int) (a * 57) + t * 4), 0.9f, px + Math.cos(a) * R, top, pz + Math.sin(a) * R);
        }
        if (style == 3 && t % 2 == 0) {
            spark(c, ParticleTypes.END_ROD, px + sym(R), top + r.nextDouble() * H, pz + sym(R), 0, 0.01, 0);
            spark(c, ParticleTypes.END_ROD, px, top + H + 0.05, pz, 0, 0.02, 0);
        }
    }

    // -------------------------------------------------------------- wings

    private void wings(MinecraftClient c, ClientPlayerEntity p, int t, boolean ground) {
        int style = Math.max(0, Math.min(W_N.length - 1, Config.val("Wings", "Стиль")));
        double speed = Config.val("Wings", "Скорость") * 0.03;
        double span = Config.val("Wings", "Размах") * 0.1;
        int dens = Config.val("Wings", "Плотность") * 7;

        int n = W_N[style];
        double yaw = Math.toRadians(p.getYaw());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double sx = fz, sz = -fx;
        double flap = Math.sin(t * speed * 4) * (ground ? 0.18 : 0.38);
        double baseY = p.getY() + p.getHeight() * 0.72;
        ThreadLocalRandom r = rnd();
        boolean rainbow = style == 17;
        boolean cosmos = style == 15;

        for (int k = 0; k < dens * 2; k++) {
            int side = (k % 2 == 0) ? 1 : -1;
            double fi = r.nextDouble() * (n - 1);
            if (!W_MEM[style] && r.nextInt(5) != 0) fi = Math.round(fi);
            double a = W_A0[style] + (W_A1[style] - W_A0[style]) * (fi / (n - 1));
            double len = span * (0.65 + 0.35 * Math.sin(Math.PI * (fi + 0.5) / n));
            double tt = 0.12 + r.nextDouble() * 0.88;

            double lat = Math.cos(a) * len * tt;
            double up = Math.sin(a) * len * tt - W_DROOP[style] * tt * tt * len;

            double cosF = Math.cos(flap), sinF = Math.sin(flap);
            double lat2 = lat * cosF - up * sinF;
            double up2 = lat * sinF + up * cosF;

            double lateral = 0.14 + lat2;
            double back = 0.2 + Math.abs(lateral) * 0.35;
            double wx = p.getX() + side * lateral * sx - back * fx;
            double wz = p.getZ() + side * lateral * sz - back * fz;
            int rgb = rainbow ? Gfx.hsv((float) (frac(tt * 0.6 + t * 0.01)), 0.8f, 1f) : Gfx.lerpColor(W_IN[style], W_OUT[style], tt);
            dust(c, rgb, 0.75f, wx, baseY + up2, wz);
            if (cosmos && k % 6 == 0) spark(c, ParticleTypes.END_ROD, wx, baseY + up2, wz, 0, 0, 0);
        }
    }

    // --------------------------------------------------------------- head

    private void crown(MinecraftClient c, ClientPlayerEntity p, int t, int c1, int c2, boolean rainbow) {
        double top = p.getY() + p.getHeight() + 0.02;
        ThreadLocalRandom r = rnd();
        for (int k = 0; k < 9; k++) {
            double s = r.nextDouble() * 4.0;
            int side = (int) s;
            double u = s - side;
            double half = 0.29;
            double lx, lz;
            switch (side) {
                case 0 -> { lx = -half + 2 * half * u; lz = -half; }
                case 1 -> { lx = half; lz = -half + 2 * half * u; }
                case 2 -> { lx = half - 2 * half * u; lz = half; }
                default -> { lx = -half; lz = half - 2 * half * u; }
            }
            boolean tooth = ((int) (u * 6)) % 2 == 0;
            double h = r.nextDouble() * (tooth ? 0.26 : 0.1);
            int rgb = rainbow ? Gfx.hsv((float) frac(s / 4.0 + t * 0.01), 0.75f, 1f) : Gfx.lerpColor(c1, c2, h / 0.26);
            dust(c, rgb, 0.7f, p.getX() + lx, top + h, p.getZ() + lz);
        }
    }

    private void head(MinecraftClient c, ClientPlayerEntity p, int t) {
        int style = Config.val("Head Cosmetic", "Стиль");
        double top = p.getY() + p.getHeight();
        double px = p.getX(), pz = p.getZ();
        double yaw = Math.toRadians(p.getYaw());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double sx = fz, sz = -fx;
        ThreadLocalRandom r = rnd();
        int acc = Config.accent();

        switch (style) {
            case 1 -> {
                for (int k = 0; k < 8; k++) {
                    double hh = r.nextDouble();
                    double rad = 0.30 * Math.pow(1 - hh, 0.85) + 0.04;
                    double a = r.nextDouble() * Math.PI * 2;
                    double bend = -0.28 * hh * hh;
                    dust(c, 0xE02020, 0.9f,
                            px + Math.cos(a) * rad + bend * fx, top + 0.02 + 0.5 * hh, pz + Math.sin(a) * rad + bend * fz);
                }
                for (int k = 0; k < 3; k++) {
                    double a = r.nextDouble() * Math.PI * 2;
                    dust(c, 0xFFFFFF, 0.9f, px + Math.cos(a) * 0.33, top + 0.02, pz + Math.sin(a) * 0.33);
                }
                for (int k = 0; k < 2; k++) {
                    dust(c, 0xFFFFFF, 1.0f, px - 0.28 * fx + sym(0.05), top + 0.52 + sym(0.05), pz - 0.28 * fz + sym(0.05));
                }
            }
            case 2 -> crown(c, p, t, 0xFFD866, 0xFFF3B0, false);
            case 3 -> {
                for (int k = 0; k < 4; k++) {
                    int side = (k % 2 == 0) ? 1 : -1;
                    double tt = r.nextDouble();
                    double lat = 0.16 + 0.14 * tt;
                    dust(c, 0xD02030, 0.8f, px + side * lat * sx + 0.02 * fx, top + 0.02 + 0.38 * tt, pz + side * lat * sz + 0.02 * fz);
                }
            }
            case 4 -> {
                for (int k = 0; k < 6; k++) {
                    int side = (k % 2 == 0) ? 1 : -1;
                    double u = r.nextDouble() * 0.28;
                    double halfW = 0.11 * (1 - u / 0.28);
                    double lat = 0.2 + sym(halfW);
                    dust(c, (k % 3 == 0) ? 0xFFB6D9 : acc, 0.8f, px + side * lat * sx, top + 0.02 + u, pz + side * lat * sz);
                }
            }
            case 5 -> {
                for (int k = 0; k < 3; k++) {
                    double a = t * 0.12 + k * Math.PI * 2 / 3;
                    spark(c, ParticleTypes.END_ROD, px + Math.cos(a) * 0.45, top + 0.3 + Math.sin(a * 2) * 0.05, pz + Math.sin(a) * 0.45, 0, 0, 0);
                }
            }
            case 6 -> crown(c, p, t, 0xB01020, 0xFF6060, false);
            case 7 -> crown(c, p, t, 0, 0, true);
            case 8 -> crown(c, p, t, 0x2B1B4A, 0x7A4FB0, false);
            case 9 -> crown(c, p, t, 0x3FC8C0, 0xB0F5F2, false);
            case 10 -> crown(c, p, t, 0xE0A020, 0xFFE28A, false);
            case 11 -> {
                // тыквенная голова: оранжевая оболочка вокруг головы
                for (int k = 0; k < 10; k++) {
                    int face = r.nextInt(6);
                    double u = r.nextDouble() * 0.56 - 0.28, w = r.nextDouble() * 0.56 - 0.28;
                    double lx, ly, lz;
                    switch (face) {
                        case 0 -> { lx = u; ly = 0.28; lz = w; }
                        case 1 -> { lx = u; ly = -0.28; lz = w; }
                        case 2 -> { lx = 0.28; ly = u; lz = w; }
                        case 3 -> { lx = -0.28; ly = u; lz = w; }
                        case 4 -> { lx = u; ly = w; lz = 0.28; }
                        default -> { lx = u; ly = w; lz = -0.28; }
                    }
                    dust(c, ((k + face) % 3 == 0) ? 0xC85A00 : 0xFF8C1A, 0.9f, px + lx, top - 0.25 + ly + 0.28, pz + lz);
                }
                dust(c, 0x3A7D1E, 0.8f, px, top + 0.32, pz);
            }
            default -> {
                for (int k = 0; k < 9; k++) {
                    double a = r.nextDouble() * Math.PI * 2;
                    dust(c, 0xFFD866, 0.7f, px + Math.cos(a) * 0.3, top + 0.35, pz + Math.sin(a) * 0.3);
                }
            }
        }
    }

    // ---------------------------------------------------------- back sword

    private void sword(MinecraftClient c, ClientPlayerEntity p, int t) {
        int style = Config.val("Back Sword", "Стиль");
        // клинок: цвет у рукояти, цвет у острия, длина, гарда, рукоять
        int[][] pal = {
                {0xFF7AF0, 0x8A4BFF, 0xE0E0F0, 0x4B2A8A},
                {0x9BF0FF, 0xFFFFFF, 0xFFD866, 0xE0A020},
                {0xFFF3D0, 0xFFFFFF, 0xFFD866, 0x3A1B66},
                {0xE8F4FF, 0xFFFFFF, 0x2A4B9C, 0x6B4A2A},
                {0xC01818, 0xFF5A3A, 0x30201A, 0x30201A},
                {0xB06CFF, 0xFFFFFF, 0x30203A, 0x20102A},
                {0xBFBFBF, 0xFFFFFF, 0x7A5A32, 0x7A5A32}
        };
        double[] len = {1.05, 1.0, 1.0, 1.0, 1.05, 1.45, 0.95};
        int[] pl = pal[Math.max(0, Math.min(pal.length - 1, style))];
        double L = len[Math.max(0, Math.min(len.length - 1, style))];

        double yaw = Math.toRadians(p.getYaw());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double sx = fz, sz = -fx;
        double baseY = p.getY() + p.getHeight() * 0.5;
        double backOff = 0.26;
        ThreadLocalRandom r = rnd();

        // направление клинка в плоскости (поперёк тела, вверх)
        double dl = -0.55, du = 0.83;
        double baseLat = 0.22;
        for (int k = 0; k < 14; k++) {
            double s = r.nextDouble();
            double lat, up;
            int rgb;
            if (s < 0.78) {
                double q = r.nextDouble();
                double dist = 0.12 + q * L;
                double bend = (style == 4) ? 0.12 * q * q : 0.0;
                lat = baseLat + dl * dist + bend;
                up = du * dist;
                rgb = Gfx.lerpColor(pl[0], pl[1], q);
            } else if (s < 0.9) {
                double g = r.nextDouble() * 2 - 1;
                lat = baseLat + dl * 0.1 + du * 0.11 * g;
                up = du * 0.1 - dl * 0.11 * g;
                rgb = pl[2];
            } else {
                double dist = -0.16 + r.nextDouble() * 0.26;
                lat = baseLat + dl * dist;
                up = du * dist;
                rgb = pl[3];
            }
            double wx = p.getX() + lat * sx - backOff * fx;
            double wz = p.getZ() + lat * sz - backOff * fz;
            dust(c, rgb, 0.65f, wx, baseY + up, wz);
        }
    }

    // ---------------------------------------------------------- companion

    private void companion(MinecraftClient c, ClientPlayerEntity p, int t) {
        double yaw = Math.toRadians(p.getYaw());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double sx = fz, sz = -fx;
        double tx = p.getX() + sx * 0.9 - fx * 0.2;
        double ty = p.getY() + p.getHeight() + 0.25 + Math.sin(t * 0.1) * 0.15;
        double tz = p.getZ() + sz * 0.9 - fz * 0.2;
        if (!compInit) {
            cx = tx;
            cy = ty;
            cz = tz;
            compInit = true;
        }
        cx += (tx - cx) * 0.12;
        cy += (ty - cy) * 0.12;
        cz += (tz - cz) * 0.12;

        int style = Config.val("Companion", "Стиль");
        int rgb = Gfx.colorByName(Config.opt("Companion", "Цвет"), t * 3);
        ThreadLocalRandom r = rnd();
        switch (style) {
            case 1 -> {
                double wing = Math.abs(Math.sin(t * 0.35));
                for (int k = 0; k < 8; k++) {
                    int side = (k % 2 == 0) ? 1 : -1;
                    double a = r.nextDouble() * Math.PI * 2;
                    double lat = (0.05 + r.nextDouble() * 0.22) * wing + 0.03;
                    double up = Math.sin(a) * 0.12;
                    dust(c, rgb, 0.6f, cx + side * lat * sx, cy + up, cz + side * lat * sz);
                }
                dust(c, 0xFFFFFF, 0.5f, cx, cy, cz);
            }
            case 2 -> {
                for (int i = 0; i < 5; i++) {
                    double a = t * 0.1 + i * Math.PI * 2 / 5 * 2;
                    dust(c, rgb, 0.7f, cx + Math.cos(a) * 0.22, cy + Math.sin(a) * 0.22, cz);
                }
                spark(c, ParticleTypes.END_ROD, cx, cy, cz, 0, 0, 0);
            }
            case 3 -> {
                spark(c, ParticleTypes.SOUL_FIRE_FLAME, cx, cy, cz, sym(0.01), 0.01, sym(0.01));
                spark(c, ParticleTypes.ENCHANT, cx, cy + 0.1, cz, sym(0.2), 0.2, sym(0.2));
                dust(c, rgb, 1.0f, cx + sym(0.05), cy + sym(0.05), cz + sym(0.05));
            }
            default -> {
                for (int k = 0; k < 2; k++) dust(c, rgb, 1.1f, cx + sym(0.05), cy + sym(0.05), cz + sym(0.05));
                spark(c, ParticleTypes.END_ROD, cx, cy, cz, sym(0.01), sym(0.01), sym(0.01));
            }
        }
    }

    // --------------------------------------------------------- target esp

    private int espColor(boolean base, boolean flash, String name, int phase) {
        if (flash) return 0xFF3232;
        if (base) return Config.accent() & 0xFFFFFF;
        return Gfx.colorByName(name, phase);
    }

    private void targetEsp(MinecraftClient c, long now, int t) {
        LivingEntity e = m.espTarget;
        if (e == null || !e.isAlive() || now > m.espUntil) return;

        int mode = Config.val("Target ESP", "Режим");
        int n = Config.val("Target ESP", "Количество");
        double size = Config.val("Target ESP", "Размер");
        double spd = Config.val("Target ESP", "Скорость") * 0.04;
        boolean clientColor = Config.flag("Target ESP", "Цвет клиента");
        boolean react = Config.flag("Target ESP", "Реакция на урон");
        String cname = Config.opt("Target ESP", "Цвет");
        boolean flash = react && t < m.espFlash;

        double x = e.getX(), y0 = e.getY(), z = e.getZ(), h = e.getHeight(), w = e.getWidth();
        double rad = w * 0.9 + 0.35;
        float sc = (float) (0.45 + size * 0.1);
        ThreadLocalRandom r = rnd();

        switch (mode) {
            case 1 -> {
                for (int i = 0; i < n; i++) {
                    double a = t * spd * 2 + i * 2.399963;
                    double rr = rad + 0.25 * Math.sin(i * 1.7 + t * 0.05);
                    double yy = y0 + h * frac(i * 0.618 + t * spd * 0.25);
                    dust(c, espColor(clientColor, flash, cname, i * 25 + t * 3), sc * 1.3f, x + Math.cos(a) * rr, yy, z + Math.sin(a) * rr);
                }
            }
            case 2 -> {
                for (int i = 0; i < n; i++) {
                    double a = t * spd * 2.2 + i * Math.PI * 2 / n;
                    double rr = rad + 0.15 * Math.sin(t * 0.07 + i);
                    double yy = y0 + h * (0.15 + 0.7 * (0.5 + 0.5 * Math.sin(i * 1.3 + t * spd * 1.5)));
                    int col = espColor(clientColor, flash, cname, i * 25 + t * 3);
                    dust(c, col, sc, x + Math.cos(a) * rr, yy, z + Math.sin(a) * rr);
                    if (i % 4 == 0) spark(c, ParticleTypes.END_ROD, x + Math.cos(a) * rr, yy, z + Math.sin(a) * rr, 0, 0, 0);
                }
            }
            case 3 -> {
                for (int i = 0; i < Math.max(3, n / 2); i++) {
                    dust(c, espColor(clientColor, flash, cname, i * 40 + t * 7), sc,
                            x + sym(w + 0.3), y0 + r.nextDouble() * h, z + sym(w + 0.3));
                }
                if (r.nextInt(3) == 0) {
                    double yy = y0 + r.nextDouble() * h;
                    for (int i = 0; i < 8; i++) {
                        dust(c, espColor(clientColor, flash, cname, i * 30), sc * 0.8f, x - w - 0.2 + i * (2 * w + 0.4) / 7, yy, z + sym(0.05));
                    }
                }
            }
            case 4 -> {
                int comets = Math.max(2, n / 5);
                for (int j = 0; j < comets; j++) {
                    for (int k = 0; k < 5; k++) {
                        double a = t * spd * 3 - k * 0.16 + j * Math.PI * 2 / comets;
                        double rr = rad + 0.1 * j;
                        double yy = y0 + h * (0.3 + 0.6 * (0.5 + 0.5 * Math.sin(t * 0.05 + j))) - k * 0.01;
                        dust(c, espColor(clientColor, flash, cname, j * 60 + t * 3), sc * (1f - k * 0.15f),
                                x + Math.cos(a) * rr, yy, z + Math.sin(a) * rr);
                    }
                }
            }
            case 5 -> {
                double yG = y0 + 0.03;
                double r1 = rad + 0.5, r2 = r1 * 0.78;
                double rot = t * spd * 1.5;
                for (int i = 0; i < 20; i++) {
                    double a = Math.PI * 2 * i / 20;
                    int col = espColor(clientColor, flash, cname, i * 18);
                    dust(c, col, sc * 0.9f, x + Math.cos(a) * r1, yG, z + Math.sin(a) * r1);
                    dust(c, col, sc * 0.9f, x + Math.cos(a) * r2, yG, z + Math.sin(a) * r2);
                }
                for (int tri = 0; tri < 2; tri++) {
                    for (int k = 0; k < 3; k++) {
                        double a1 = rot + tri * Math.PI / 3 + k * Math.PI * 2 / 3;
                        double a2 = rot + tri * Math.PI / 3 + (k + 1) * Math.PI * 2 / 3;
                        for (int s = 0; s < 4; s++) {
                            double f = s / 4.0;
                            double px = (Math.cos(a1) * (1 - f) + Math.cos(a2) * f) * r2;
                            double pz = (Math.sin(a1) * (1 - f) + Math.sin(a2) * f) * r2;
                            dust(c, espColor(clientColor, flash, cname, (tri * 3 + k) * 40), sc * 0.8f, x + px, yG, z + pz);
                        }
                    }
                }
                for (int i = 0; i < 4; i++) {
                    double a = r.nextDouble() * Math.PI * 2;
                    double rr = r2 * (0.3 + r.nextDouble() * 0.6);
                    dust(c, espColor(clientColor, flash, cname, i * 50), sc * 0.7f, x + Math.cos(a) * rr, yG, z + Math.sin(a) * rr);
                }
            }
            default -> {
                for (int i = 0; i < n; i++) {
                    double a = t * spd * 3 + i * Math.PI * 2 / n;
                    double yy = y0 + h * (0.5 + 0.5 * Math.sin(t * spd * 2));
                    dust(c, espColor(clientColor, flash, cname, i * 25 + t * 3), sc, x + Math.cos(a) * rad, yy, z + Math.sin(a) * rad);
                }
            }
        }
    }

    // --------------------------------------------------------------- emote

    private void emote(MinecraftClient c, ClientPlayerEntity p, int t) {
        int k = t - m.emoteStart;
        if (k < 0 || k > 80) return;
        int type = Config.val("Emotes", "Эмоция");
        double px = p.getX(), py = p.getY(), pz = p.getZ();
        ThreadLocalRandom r = rnd();
        int acc = Config.accent();
        switch (type) {
            case 1 -> {
                for (int i = 0; i < 2; i++) {
                    double a = k * 0.35 + i * Math.PI;
                    spark(c, ParticleTypes.HEART, px + Math.cos(a) * 0.8, py + k * 0.03, pz + Math.sin(a) * 0.8, 0, 0.03, 0);
                }
            }
            case 2 -> {
                if (k % 12 == 0) {
                    for (int i = 0; i < 26; i++) {
                        spark(c, ParticleTypes.FIREWORK, px + sym(0.3), py + 2.6, pz + sym(0.3), sym(0.25), sym(0.25), sym(0.25));
                    }
                }
            }
            case 3 -> {
                for (int i = 0; i < 6; i++) {
                    double hh = r.nextDouble() * 2.6;
                    double rad = 0.15 + hh * 0.22;
                    double a = k * 0.5 + hh * 3.0 + i;
                    dust(c, 0xE8E8F0, 1.0f, px + Math.cos(a) * rad, py + hh, pz + Math.sin(a) * rad);
                }
            }
            case 4 -> {
                for (int i = 0; i < 6; i++) {
                    spark(c, ParticleTypes.END_ROD, px + sym(1.5), py + 3.2, pz + sym(1.5), 0, -0.12, 0);
                }
            }
            case 5 -> {
                for (int i = 0; i < 4; i++) {
                    spark(c, ParticleTypes.END_ROD, px + sym(0.12), py + r.nextDouble() * 6, pz + sym(0.12), 0, 0.02, 0);
                }
                for (int i = 0; i < 12; i++) {
                    double a = Math.PI * 2 * i / 12 + k * 0.1;
                    dust(c, acc, 0.9f, px + Math.cos(a) * 0.9, py + 0.1, pz + Math.sin(a) * 0.9);
                }
            }
            case 6 -> {
                for (int i = 0; i < 3; i++) {
                    double a = k * 0.4 + i * 2.1;
                    spark(c, ParticleTypes.NOTE, px + Math.cos(a) * 0.9, py + 1.0 + Math.sin(k * 0.2 + i) * 0.5, pz + Math.sin(a) * 0.9, r.nextDouble(), 0, 0);
                }
            }
            default -> {
                for (int i = 0; i < 3; i++) {
                    double a = k * 0.5 + i * 2.1;
                    spark(c, ParticleTypes.END_ROD, px + Math.cos(a) * 0.8, py + 0.2 + k * 0.025, pz + Math.sin(a) * 0.8, 0, 0.02, 0);
                }
                if (k % 10 == 0) {
                    for (int i = 0; i < 18; i++) {
                        spark(c, ParticleTypes.FIREWORK, px, py + 1.0, pz, sym(0.3), r.nextDouble() * 0.3, sym(0.3));
                    }
                }
            }
        }
    }

    // ------------------------------------------------------- лучи меток

    private void markerBeams(MinecraftClient c, ClientPlayerEntity p, int t) {
        if (!on("Markers") || !Config.flag("Markers", "Лучи из частиц") || t % 4 != 0) return;
        for (Config.Marker mk : Config.MARKERS) {
            if (!mk.visible) continue;
            double dx = mk.x + 0.5 - p.getX(), dz = mk.z + 0.5 - p.getZ();
            if (dx * dx + dz * dz > 80 * 80) continue;
            for (int i = 0; i < 6; i++) {
                spark(c, ParticleTypes.END_ROD, mk.x + 0.5 + sym(0.1), mk.y + 1 + rnd().nextDouble() * 24, mk.z + 0.5 + sym(0.1), 0, 0.01, 0);
            }
            dust(c, mk.color, 1.0f, mk.x + 0.5, mk.y + 1.2, mk.z + 0.5);
        }
    }

    // ---------------------------------------------------- RW: item radius

    private void itemRadius(MinecraftClient c, ClientPlayerEntity p, int t) {
        if (!on("RW Helper") || !Config.flag("RW Helper", "Радиус действия предметов")) return;
        if (t % 2 != 0) return;
        if (p.getMainHandStack().getCustomName() == null) return;
        double rad = Config.val("RW Helper", "Радиус (блоки)");
        int n = (int) Math.min(90, Math.max(24, rad * 8));
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            dust(c, Config.accent(), 0.6f, p.getX() + Math.cos(a) * rad, p.getY() + 0.1, p.getZ() + Math.sin(a) * rad);
        }
    }

    // ---------------------------------------------------- hit / kill fx

    void hit(Entity e) {
        MinecraftClient c = MinecraftClient.getInstance();
        int style = Config.val("Hit Bubbles", "Стиль");
        double cx0 = e.getX(), cy0 = e.getY() + e.getHeight() * 0.5, cz0 = e.getZ();
        ThreadLocalRandom r = rnd();
        switch (style) {
            case 1 -> {
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24;
                    spark(c, ParticleTypes.END_ROD, cx0, cy0, cz0, Math.cos(a) * 0.14, 0.0, Math.sin(a) * 0.14);
                }
            }
            case 2 -> {
                for (int i = 0; i < 20; i++) {
                    spark(c, ParticleTypes.CRIT, cx0, cy0, cz0, sym(0.4), r.nextDouble() * 0.4, sym(0.4));
                }
            }
            case 3 -> {
                for (int i = 0; i < 7; i++) {
                    spark(c, ParticleTypes.HEART, cx0 + sym(0.3), cy0 + sym(0.3), cz0 + sym(0.3), 0, 0.05, 0);
                }
            }
            case 4 -> {
                for (int i = 0; i < 16; i++) {
                    spark(c, ParticleTypes.TOTEM_OF_UNDYING, cx0, cy0, cz0, sym(0.3), r.nextDouble() * 0.4, sym(0.3));
                }
            }
            default -> {
                for (int i = 0; i < 28; i++) {
                    double ux = r.nextGaussian(), uy = r.nextGaussian(), uz = r.nextGaussian();
                    double len = Math.max(0.001, Math.sqrt(ux * ux + uy * uy + uz * uz));
                    spark(c, ParticleTypes.END_ROD, cx0, cy0, cz0, ux / len * 0.12, uy / len * 0.12, uz / len * 0.12);
                }
            }
        }
    }

    void killBurst(MinecraftClient c, LivingEntity t) {
        int style = Config.val("Kill Effects", "Стиль");
        double x = t.getX(), y = t.getY() + t.getHeight() / 2, z = t.getZ();
        ThreadLocalRandom r = rnd();
        switch (style) {
            case 1 -> {
                for (int i = 0; i < 40; i++) {
                    spark(c, ParticleTypes.FIREWORK, x, y, z, sym(0.5), r.nextDouble() * 0.5, sym(0.5));
                }
            }
            case 2 -> {
                for (int i = 0; i < 36; i++) {
                    spark(c, ParticleTypes.SOUL_FIRE_FLAME, x + sym(0.3), y, z + sym(0.3), sym(0.03), 0.06 + r.nextDouble() * 0.08, sym(0.03));
                }
                for (int i = 0; i < 10; i++) {
                    spark(c, ParticleTypes.CLOUD, x + sym(0.3), y, z + sym(0.3), 0, 0.05, 0);
                }
            }
            case 3 -> {
                for (int i = 0; i < 25; i++) {
                    spark(c, ParticleTypes.HEART, x + sym(0.4), y + sym(0.4), z + sym(0.4), 0, 0.08, 0);
                }
            }
            default -> {
                for (int i = 0; i < 50; i++) {
                    spark(c, ParticleTypes.TOTEM_OF_UNDYING, x, y, z, sym(0.4), r.nextDouble() * 0.6, sym(0.4));
                }
                for (int i = 0; i < 20; i++) {
                    spark(c, ParticleTypes.END_ROD, x, y, z, sym(0.25), r.nextDouble() * 0.25, sym(0.25));
                }
            }
        }
    }

    // --------------------------------------------------------- atmosphere

    private void atmosphere(MinecraftClient c, ClientPlayerEntity p, int t) {
        if (!on("Atmosphere")) {
            cleanupSnow(c);
            return;
        }
        int mode = Config.val("Atmosphere", "Режим");
        int dens = Config.val("Atmosphere", "Плотность");
        int radius = Config.val("Atmosphere", "Радиус");
        double wind = Config.val("Atmosphere", "Ветер") * 0.012;
        boolean blizzard = mode == 1;
        if (blizzard) wind = wind * 2.5 + 0.03;
        double wa = t * 0.004;
        double wx = wind * Math.sin(wa) + wind * 0.6;
        double wz = wind * Math.cos(wa * 0.8);

        ThreadLocalRandom r = rnd();
        double px = p.getX(), py = p.getY(), pz = p.getZ();
        int n = dens * (blizzard ? 5 : 2);
        for (int i = 0; i < n; i++) {
            double x = px + sym(radius) - wx * 60, z = pz + sym(radius) - wz * 60;
            double y = py + 1.5 + r.nextDouble() * (blizzard ? 5 : 9);
            switch (mode) {
                case 2 -> spark(c, ParticleTypes.CHERRY_LEAVES, x, y, z, wx + 0.01, -0.03, wz);
                case 3 -> {
                    if (i % 2 == 0) spark(c, ParticleTypes.END_ROD, x, py + r.nextDouble() * 3, z, 0, 0.03, 0);
                    else spark(c, ParticleTypes.ENCHANT, x, py + 1 + r.nextDouble() * 2, z, sym(0.3), 0.3, sym(0.3));
                }
                case 4 -> spark(c, ParticleTypes.ASH, x, y, z, wx + sym(0.01), -0.02, wz + sym(0.01));
                case 5 -> {
                    if (i % 2 == 0) dust(c, 0xF2E96A, 0.6f, x, py + r.nextDouble() * 3, z);
                }
                case 6 -> dust(c, 0xFFF4D6, 0.25f, px + sym(radius * 0.6), py + 0.5 + r.nextDouble() * 3, pz + sym(radius * 0.6));
                default -> spark(c, ParticleTypes.SNOWFLAKE, x, y, z,
                        wx + sym(0.006), -0.05 - r.nextDouble() * 0.05, wz + sym(0.006));
            }
        }

        boolean winter = mode == 0 || mode == 1;
        if (winter) {
            boolean third = !c.options.getPerspective().isFirstPerson();
            if (third && Config.flag("Atmosphere", "Пар изо рта") && t % 36 == 0) {
                double yaw = Math.toRadians(p.getYaw()), pit = Math.toRadians(p.getPitch());
                double lx = -Math.sin(yaw) * Math.cos(pit), ly = -Math.sin(pit), lz = Math.cos(yaw) * Math.cos(pit);
                for (int i = 0; i < 3; i++) {
                    spark(c, ParticleTypes.CLOUD, px + lx * 0.35, p.getEyeY() - 0.12 + ly * 0.35, pz + lz * 0.35,
                            lx * 0.04 + sym(0.004), 0.012, lz * 0.04 + sym(0.004));
                }
            }
            Vec3d vv = p.getVelocity();
            if (Config.flag("Atmosphere", "Снег из-под ног") && p.isOnGround() && vv.x * vv.x + vv.z * vv.z > 0.002 && t % 3 == 0) {
                for (int i = 0; i < 3; i++) {
                    spark(c, ParticleTypes.SNOWFLAKE, px + sym(0.2), py + 0.1, pz + sym(0.2), sym(0.03), 0.04, sym(0.03));
                }
            }
        }
        boolean cover = winter && Config.flag("Atmosphere", "Снежный покров");
        if (cover && !snowFailed) {
            try {
                snowCover(c, p, radius, Config.flag("Atmosphere", "Следы"), t);
            } catch (Exception e) {
                snowFailed = true;
                e.printStackTrace();
            }
        } else {
            cleanupSnow(c);
        }
    }

    private static int hash(int x, int z) {
        int h = x * 374761393 + z * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return (h ^ (h >>> 16)) & 0x7fffffff;
    }

    private void snowCover(MinecraftClient c, ClientPlayerEntity p, int radius, boolean footprintsOn, int t) {
        ClientWorld w = c.world;
        if (w == null) return;
        int bx = p.getBlockX(), bz = p.getBlockZ();
        int side = radius * 2 + 1;
        int total = side * side;
        BlockPos.Mutable pos = new BlockPos.Mutable();
        BlockPos.Mutable below = new BlockPos.Mutable();

        for (int n = 0; n < 64; n++) {
            snowCursor = (snowCursor + 1) % total;
            int dx = snowCursor % side - radius;
            int dz = snowCursor / side - radius;
            if (dx * dx + dz * dz > radius * radius) continue;
            int x = bx + dx, z = bz + dz;
            if (hash(x, z) % 100 < 5) continue; // естественные проплешины
            if (!w.getChunkManager().isChunkLoaded(x >> 4, z >> 4)) continue;
            int top = w.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
            pos.set(x, top, z);
            below.set(x, top - 1, z);
            long key = pos.asLong();
            if (footprints.containsKey(key)) continue;
            if (!w.getBlockState(pos).isAir()) continue;
            BlockState b = w.getBlockState(below);
            if (!b.getFluidState().isEmpty() || !b.isFullCube(w, below) || b.isOf(Blocks.SNOW)) continue;
            w.setBlockState(pos.toImmutable(), Blocks.SNOW.getDefaultState(), Block.NOTIFY_LISTENERS);
            snowPlaced.add(key);
        }

        if (footprintsOn && p.isOnGround()) {
            Vec3d v = p.getVelocity();
            if (v.x * v.x + v.z * v.z > 0.0005) {
                pos.set(p.getBlockX(), p.getBlockY(), p.getBlockZ());
                long key = pos.asLong();
                if (snowPlaced.contains(key) && w.getBlockState(pos).isOf(Blocks.SNOW)) {
                    w.setBlockState(pos.toImmutable(), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                    snowPlaced.remove(key);
                    footprints.put(key, t + 1200);
                }
            }
        }

        if (t % 20 == 0) {
            Iterator<Map.Entry<Long, Integer>> it = footprints.entrySet().iterator();
            while (it.hasNext()) {
                if (t > it.next().getValue()) it.remove();
            }
        }

        if (t % 40 == 0) {
            Iterator<Long> it = snowPlaced.iterator();
            double lim = (radius + 3) * (radius + 3);
            while (it.hasNext()) {
                long key = it.next();
                BlockPos bp = BlockPos.fromLong(key);
                double ddx = bp.getX() - p.getX(), ddz = bp.getZ() - p.getZ();
                if (ddx * ddx + ddz * ddz > lim) {
                    if (w.getBlockState(bp).isOf(Blocks.SNOW)) {
                        w.setBlockState(bp, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                    }
                    it.remove();
                }
            }
        }
    }

    void cleanupSnow(MinecraftClient c) {
        if (snowPlaced.isEmpty() && footprints.isEmpty()) return;
        ClientWorld w = c.world;
        if (w != null) {
            for (long key : snowPlaced) {
                BlockPos bp = BlockPos.fromLong(key);
                try {
                    if (w.getBlockState(bp).isOf(Blocks.SNOW)) {
                        w.setBlockState(bp, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                    }
                } catch (Exception ignored) {
                }
            }
        }
        snowPlaced.clear();
        footprints.clear();
    }
}
