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

/** Все эффекты на частицах и атмосфера. */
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

    // стили крыльев: перьев, угол начала, угол конца, провисание, внутренний цвет, внешний цвет
    private static final int[] W_FEATHERS = {6, 5, 4, 5, 6, 6};
    private static final double[] W_A0 = {1.05, 0.95, 1.20, 0.85, 1.10, 1.00};
    private static final double[] W_A1 = {-0.10, 0.00, 0.10, -0.10, -0.20, -0.20};
    private static final double[] W_DROOP = {0.15, 0.12, 0.35, 0.18, 0.20, 0.22};
    private static final int[] W_IN = {0xFFFFFF, 0xFFFFFF, 0x1B3A6B, 0x2A2118, 0x3A1B66, 0xFF3B1A};
    private static final int[] W_OUT = {0xCFE3FF, 0xFF3B4E, 0x4FD1FF, 0xFFC21A, 0xB06CFF, 0xFFC24C};
    private static final boolean[] W_MEMBRANE = {false, false, true, false, false, true};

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
        c.particleManager.addParticle(new DustParticleEffect(rgb & 0xFFFFFF, scale), x, y, z, 0, 0, 0);
    }

    private void spark(MinecraftClient c, ParticleEffect e, double x, double y, double z, double vx, double vy, double vz) {
        c.particleManager.addParticle(e, x, y, z, vx, vy, vz);
    }

    private static double sym(double v) {
        return (ThreadLocalRandom.current().nextDouble() * 2 - 1) * v;
    }

    // --------------------------------------------------------------- tick

    void tick(MinecraftClient c, ClientPlayerEntity p, long now, int t) {
        boolean third = !c.options.getPerspective().isFirstPerson();
        Vec3d v = p.getVelocity();
        double hs = Math.sqrt(v.x * v.x + v.z * v.z);

        jump(c, p, v);
        if (on("Trails") && hs > 0.03) trail(c, p, t);
        if (on("Particles")) aura(c, p, t);
        if (on("Fireflies")) fireflies(c, p, t);
        if (third) {
            if (on("China Hat")) chinaHat(c, p, t);
            if (on("Wings")) wings(c, p, t, p.isOnGround());
            if (on("Head Cosmetic")) head(c, p, t);
        }
        if (on("Companion")) companion(c, p, t);
        if (on("Target ESP")) targetEsp(c, now, t);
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

    private void drawRing(MinecraftClient c, Ring rg, double rad) {
        switch (rg.style) {
            case 1 -> {
                for (int pass = 0; pass < 2; pass++) {
                    double rr = pass == 0 ? rad : rad * 0.6;
                    int n = 12 + (int) (rr * 10);
                    for (int k = 0; k < n; k++) {
                        double a = Math.PI * 2 * k / n;
                        ringPoint(c, rg, rg.x + Math.cos(a) * rr, rg.z + Math.sin(a) * rr, a);
                    }
                }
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
            default -> {
                int n = 14 + (int) (rad * 10);
                for (int k = 0; k < n; k++) {
                    double a = Math.PI * 2 * k / n;
                    ringPoint(c, rg, rg.x + Math.cos(a) * rad, rg.z + Math.sin(a) * rad, a);
                }
            }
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
                default -> dust(c, acc, 1.0f, x, y, z);
            }
        }
    }

    // --------------------------------------------------------------- aura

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
                default -> spark(c, ParticleTypes.SNOWFLAKE, x, y + 0.4, z, sym(0.01), -0.04, sym(0.01));
            }
        }
    }

    // ---------------------------------------------------------- fireflies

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
        // кромка шляпы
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
        int style = Math.max(0, Math.min(5, Config.val("Wings", "Стиль")));
        double speed = Config.val("Wings", "Скорость") * 0.03;
        double span = Config.val("Wings", "Размах") * 0.1;
        int dens = Config.val("Wings", "Плотность") * 7;

        int n = W_FEATHERS[style];
        double yaw = Math.toRadians(p.getYaw());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double sx = fz, sz = -fx;
        double flap = Math.sin(t * speed * 4) * (ground ? 0.18 : 0.38);
        double baseY = p.getY() + p.getHeight() * 0.72;
        ThreadLocalRandom r = rnd();

        for (int k = 0; k < dens * 2; k++) {
            int side = (k % 2 == 0) ? 1 : -1;
            double fi = r.nextDouble() * (n - 1);
            if (!W_MEMBRANE[style] && r.nextInt(5) != 0) fi = Math.round(fi);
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
            int rgb = Gfx.lerpColor(W_IN[style], W_OUT[style], tt);
            dust(c, rgb, 0.75f, wx, baseY + up2, wz);
        }
    }

    // --------------------------------------------------------------- head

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
                // колпак Санты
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
            case 2 -> {
                // корона
                for (int k = 0; k < 5; k++) {
                    double a = r.nextDouble() * Math.PI * 2;
                    dust(c, 0xFFD866, 0.7f, px + Math.cos(a) * 0.28, top + 0.05, pz + Math.sin(a) * 0.28);
                }
                for (int k = 0; k < 3; k++) {
                    int spike = r.nextInt(5);
                    double a = spike * Math.PI * 2 / 5;
                    dust(c, 0xFFE28A, 0.7f, px + Math.cos(a) * 0.28, top + 0.05 + r.nextDouble() * 0.25, pz + Math.sin(a) * 0.28);
                }
            }
            case 3 -> {
                // рожки
                for (int k = 0; k < 4; k++) {
                    int side = (k % 2 == 0) ? 1 : -1;
                    double tt = r.nextDouble();
                    double lat = 0.16 + 0.14 * tt;
                    dust(c, 0xD02030, 0.8f, px + side * lat * sx + 0.02 * fx, top + 0.02 + 0.38 * tt, pz + side * lat * sz + 0.02 * fz);
                }
            }
            case 4 -> {
                // ушки
                for (int k = 0; k < 6; k++) {
                    int side = (k % 2 == 0) ? 1 : -1;
                    double u = r.nextDouble() * 0.28;
                    double halfW = 0.11 * (1 - u / 0.28);
                    double lat = 0.2 + sym(halfW);
                    dust(c, (k % 3 == 0) ? 0xFFB6D9 : acc, 0.8f, px + side * lat * sx, top + 0.02 + u, pz + side * lat * sz);
                }
            }
            case 5 -> {
                // орбита звёзд
                for (int k = 0; k < 3; k++) {
                    double a = t * 0.12 + k * Math.PI * 2 / 3;
                    spark(c, ParticleTypes.END_ROD, px + Math.cos(a) * 0.45, top + 0.3 + Math.sin(a * 2) * 0.05, pz + Math.sin(a) * 0.45, 0, 0, 0);
                }
            }
            default -> {
                // нимб
                for (int k = 0; k < 9; k++) {
                    double a = r.nextDouble() * Math.PI * 2;
                    dust(c, 0xFFD866, 0.7f, px + Math.cos(a) * 0.3, top + 0.35, pz + Math.sin(a) * 0.3);
                }
            }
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

    private void targetEsp(MinecraftClient c, long now, int t) {
        LivingEntity target = m.lastTarget;
        if (target == null || !target.isAlive() || now - m.lastTargetTime > 4000) return;
        int style = Config.val("Target ESP", "Стиль");
        String col = Config.opt("Target ESP", "Цвет");
        double rad = target.getWidth() * 0.8 + 0.2;
        double h = target.getHeight();
        double x = target.getX(), z = target.getZ(), y0 = target.getY();

        int rings = (style == 1) ? 2 : 1;
        for (int ring = 0; ring < rings; ring++) {
            for (int k = 0; k < 3; k++) {
                double a = t * 0.25 * (ring == 0 ? 1 : -1) + k * 2.094;
                double phase = (ring == 0) ? t * 0.12 : t * 0.12 + Math.PI;
                double yy = y0 + (0.5 + 0.5 * Math.sin(phase)) * h;
                dust(c, Gfx.colorByName(col, t * 6 + k * 40), 1.0f, x + Math.cos(a) * rad, yy, z + Math.sin(a) * rad);
            }
        }
        if (style == 2) {
            for (int k = 0; k < 4; k++) {
                double a = t * 0.3 + k * Math.PI / 2;
                double yy = y0 + ((t * 0.04 + k * 0.25) % 1.0) * h;
                dust(c, Gfx.colorByName(col, t * 6 + k * 40), 0.9f, x + Math.cos(a) * rad * 0.8, yy, z + Math.sin(a) * rad * 0.8);
            }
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
        ThreadLocalRandom r = rnd();
        double px = p.getX(), py = p.getY(), pz = p.getZ();

        int n = dens * 2;
        for (int i = 0; i < n; i++) {
            double x = px + sym(radius), z = pz + sym(radius);
            double y = py + 1 + r.nextDouble() * 8;
            switch (mode) {
                case 1 -> spark(c, ParticleTypes.CHERRY_LEAVES, x, y, z, 0.02, -0.03, 0.01);
                case 2 -> {
                    if (i % 2 == 0) spark(c, ParticleTypes.END_ROD, x, py + r.nextDouble() * 3, z, 0, 0.03, 0);
                    else spark(c, ParticleTypes.ENCHANT, x, py + 1 + r.nextDouble() * 2, z, sym(0.3), 0.3, sym(0.3));
                }
                case 3 -> spark(c, ParticleTypes.ASH, x, y, z, sym(0.01), -0.02, sym(0.01));
                case 4 -> {
                    if (i % 2 == 0) dust(c, 0xF2E96A, 0.6f, x, py + r.nextDouble() * 3, z);
                }
                default -> spark(c, ParticleTypes.SNOWFLAKE, x, y, z, sym(0.01), -0.08, sym(0.01));
            }
        }

        boolean cover = mode == 0 && Config.flag("Atmosphere", "Снежный покров");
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

        // следы: там, где ты прошёл, снег исчезает и потом возвращается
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

        // убираем снег далеко от игрока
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
