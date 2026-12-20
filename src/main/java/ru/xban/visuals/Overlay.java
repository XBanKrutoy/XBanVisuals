package ru.xban.visuals;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** Оверлеи, привязанные к миру: метки, путь за тобой, траектории. Рисуются на HUD через проекцию. */
final class Overlay {

    static final class Crumb {
        final double x, y, z;
        final long time;

        Crumb(double x, double y, double z, long time) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.time = time;
        }
    }

    static final List<Crumb> CRUMBS = new ArrayList<>();

    private Overlay() {
    }

    /** Переводит точку мира в координаты экрана (масштаб интерфейса). Возвращает false, если точка за спиной. */
    static boolean project(MinecraftClient c, ClientPlayerEntity p, double wx, double wy, double wz, int sw, int sh, double[] out) {
        Camera cam = c.gameRenderer.getCamera();
        Vec3d eye = p.getEyePos();
        double yaw = Math.toRadians(cam.getYaw());
        double pitch = Math.toRadians(cam.getPitch());
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw), ry = 0, rz = -Math.sin(yaw);
        double ux = ry * fz - rz * fy, uy = rz * fx - rx * fz, uz = rx * fy - ry * fx;
        double dx = wx - eye.x, dy = wy - eye.y, dz = wz - eye.z;
        double zc = dx * fx + dy * fy + dz * fz;
        double xc = dx * rx + dy * ry + dz * rz;
        double yc = dx * ux + dy * uy + dz * uz;
        out[2] = zc;
        double fov = Math.toRadians(c.options.getFov().getValue());
        double th = Math.tan(fov / 2);
        double aspect = sw / (double) sh;
        if (zc < 0.05) {
            out[0] = sw / 2.0 - xc * 1000;
            out[1] = sh / 2.0 + yc * 1000;
            return false;
        }
        out[0] = sw / 2.0 + (xc / (zc * th * aspect)) * sw / 2.0;
        out[1] = sh / 2.0 - (yc / (zc * th)) * sh / 2.0;
        return true;
    }

    // ------------------------------------------------------------- маркеры

    private static void shape(DrawContext ctx, int shape, int x, int y, int size, int rgb) {
        int dark = 0xFF101018;
        switch (shape) {
            case 1 -> {
                Gfx.circle(ctx, x, y, size + 1, dark);
                Gfx.circle(ctx, x, y, size, rgb);
            }
            case 2 -> {
                ctx.fill(x - 1, y - size * 2, x + 1, y + 1, dark);
                ctx.fill(x, y - size * 2, x + 1, y, rgb);
                for (int i = 0; i < size; i++) ctx.fill(x + 1, y - size * 2 + i, x + 1 + (size * 2 - i * 2 > 0 ? size * 2 - i * 2 : 1), y - size * 2 + i + 1, rgb);
            }
            case 3 -> {
                ctx.fill(x - 1, y - size - 1, x + 2, y + size + 2, dark);
                ctx.fill(x - size - 1, y - 1, x + size + 2, y + 2, dark);
                ctx.fill(x, y - size, x + 1, y + size + 1, rgb);
                ctx.fill(x - size, y, x + size + 1, y + 1, rgb);
                Gfx.circle(ctx, x, y, 1, 0xFFFFFFFF);
            }
            default -> {
                for (int i = -size - 1; i <= size + 1; i++) {
                    int w = size + 1 - Math.abs(i);
                    ctx.fill(x - w, y + i, x + w + 1, y + i + 1, dark);
                }
                for (int i = -size; i <= size; i++) {
                    int w = size - Math.abs(i);
                    ctx.fill(x - w, y + i, x + w + 1, y + i + 1, rgb);
                }
            }
        }
    }

    private static void arrow(DrawContext ctx, int cx, int cy, double ang, int size, int rgb) {
        double tx = cx + Math.cos(ang) * size, ty = cy + Math.sin(ang) * size;
        double lx = cx + Math.cos(ang + 2.5) * size * 0.8, ly = cy + Math.sin(ang + 2.5) * size * 0.8;
        double rx = cx + Math.cos(ang - 2.5) * size * 0.8, ry = cy + Math.sin(ang - 2.5) * size * 0.8;
        Gfx.line(ctx, (int) tx, (int) ty, (int) lx, (int) ly, rgb);
        Gfx.line(ctx, (int) tx, (int) ty, (int) rx, (int) ry, rgb);
        Gfx.line(ctx, (int) lx, (int) ly, (int) rx, (int) ry, rgb);
        Gfx.circle(ctx, cx, cy, 1, rgb);
    }

    static void markers(DrawContext ctx, TextRenderer tr, MinecraftClient c, ClientPlayerEntity p, int sw, int sh) {
        if (Config.MARKERS.isEmpty()) return;
        boolean dist = Config.flag("Markers", "Дистанция");
        boolean edge = Config.flag("Markers", "Стрелки у края");
        int size = Config.val("Markers", "Размер");
        int hideNear = Config.val("Markers", "Скрывать ближе (м)");
        int limit = Config.val("Markers", "Лимит дистанции (м)");
        double[] o = new double[3];
        for (Config.Marker mk : Config.MARKERS) {
            if (!mk.visible) continue;
            double d = Math.sqrt(p.squaredDistanceTo(mk.x + 0.5, mk.y + 0.5, mk.z + 0.5));
            if (d < hideNear || (limit > 0 && d > limit)) continue;
            boolean front = project(c, p, mk.x + 0.5, mk.y + 1.0, mk.z + 0.5, sw, sh, o);
            int rgb = 0xFF000000 | (mk.color & 0xFFFFFF);
            int x = (int) o[0], y = (int) o[1];
            boolean onScreen = front && x > 8 && x < sw - 8 && y > 8 && y < sh - 8;
            if (onScreen) {
                shape(ctx, mk.shape, x, y, size, rgb);
                String label = mk.name + (dist ? "  " + (int) d + "м" : "");
                int w = tr.getWidth(label);
                int ly = y - size * 2 - 16;
                Gfx.pill(ctx, x - w / 2 - 5, ly, w + 10, 13, 0xC0101018);
                ctx.drawTextWithShadow(tr, label, x - w / 2, ly + 3, rgb);
            } else if (edge) {
                double ang = Math.atan2(front ? y - sh / 2.0 : -(y - sh / 2.0), front ? x - sw / 2.0 : -(x - sw / 2.0));
                double rx = sw / 2.0 - 16, ry = sh / 2.0 - 16;
                double k = Math.min(rx / Math.max(1e-3, Math.abs(Math.cos(ang))), ry / Math.max(1e-3, Math.abs(Math.sin(ang))));
                int ex = (int) (sw / 2.0 + Math.cos(ang) * k), ey = (int) (sh / 2.0 + Math.sin(ang) * k);
                arrow(ctx, ex, ey, ang, 7, rgb);
                String label = dist ? (int) d + "м" : mk.name;
                int lw = tr.getWidth(label);
                ctx.drawTextWithShadow(tr, label, Math.max(2, Math.min(sw - lw - 2, ex - lw / 2)), ey < sh / 2 ? ey + 9 : ey - 16, rgb);
            }
        }
    }

    // ---------------------------------------------------------- хлебные крошки

    static void recordCrumbs(ClientPlayerEntity p, long now) {
        int secs = Config.val("Breadcrumbs", "Секунд");
        if (CRUMBS.isEmpty()) {
            CRUMBS.add(new Crumb(p.getX(), p.getY() + 0.1, p.getZ(), now));
        } else {
            Crumb last = CRUMBS.get(CRUMBS.size() - 1);
            double dx = p.getX() - last.x, dy = p.getY() + 0.1 - last.y, dz = p.getZ() - last.z;
            if (dx * dx + dy * dy + dz * dz > 0.25) CRUMBS.add(new Crumb(p.getX(), p.getY() + 0.1, p.getZ(), now));
        }
        while (!CRUMBS.isEmpty() && now - CRUMBS.get(0).time > secs * 1000L) CRUMBS.remove(0);
        if (CRUMBS.size() > 2500) CRUMBS.remove(0);
    }

    static void breadcrumbs(DrawContext ctx, MinecraftClient c, ClientPlayerEntity p, int sw, int sh, long now) {
        if (CRUMBS.size() < 2) return;
        int secs = Config.val("Breadcrumbs", "Секунд");
        String colName = Config.opt("Breadcrumbs", "Цвет");
        double[] a = new double[3], b = new double[3];
        boolean haveA = false, frontA = false;
        for (int i = 0; i < CRUMBS.size(); i++) {
            Crumb cr = CRUMBS.get(i);
            boolean fb = project(c, p, cr.x, cr.y, cr.z, sw, sh, b);
            double age = (now - cr.time) / (secs * 1000.0);
            int alpha = (int) (200 * Math.max(0, 1 - age));
            if (haveA && frontA && fb && alpha > 8) {
                int rgb = Gfx.colorByName(colName, i * 6);
                Gfx.line(ctx, (int) a[0], (int) a[1], (int) b[0], (int) b[1], Gfx.alpha(rgb, alpha));
            }
            a[0] = b[0];
            a[1] = b[1];
            a[2] = b[2];
            haveA = true;
            frontA = fb;
        }
    }

    // -------------------------------------------------------------- траектории

    static void trajectories(DrawContext ctx, TextRenderer tr, MinecraftClient c, ClientPlayerEntity p, int sw, int sh, int acc) {
        ClientWorld w = c.world;
        if (w == null) return;
        ItemStack st = p.getMainHandStack();
        double power = 0, gravity = 0.03;
        if (st.isOf(Items.ENDER_PEARL) || st.isOf(Items.SNOWBALL) || st.isOf(Items.EGG)) {
            power = 1.5;
        } else if (st.isOf(Items.SPLASH_POTION) || st.isOf(Items.LINGERING_POTION)) {
            power = 0.5;
            gravity = 0.05;
        } else if (Config.flag("Trajectories", "Лук и трезубец") && p.isUsingItem()
                && (p.getActiveItem().isOf(Items.BOW) || p.getActiveItem().isOf(Items.TRIDENT))) {
            double f = p.getItemUseTime() / 20.0;
            if (p.getActiveItem().isOf(Items.BOW)) {
                f = (f * f + f * 2.0) / 3.0;
                if (f < 0.1) return;
                power = Math.min(1.0, f) * 3.0;
            } else {
                if (p.getItemUseTime() < 10) return;
                power = 2.5;
            }
            gravity = 0.05;
        }
        if (power <= 0) return;

        double yaw = Math.toRadians(p.getYaw()), pitch = Math.toRadians(p.getPitch());
        Vec3d v = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch)).multiply(power);
        Vec3d pv = p.getVelocity();
        v = v.add(pv.x, p.isOnGround() ? 0 : pv.y, pv.z);
        double x = p.getX(), y = p.getEyeY() - 0.1, z = p.getZ();

        double[] a = new double[3], b = new double[3];
        boolean haveA = false;
        boolean landed = false;
        double lx = x, ly = y, lz = z;
        int steps = 0;
        for (int i = 0; i < 160; i++) {
            double nx = x + v.x, ny = y + v.y, nz = z + v.z;
            BlockPos bp = BlockPos.ofFloored(nx, ny, nz);
            BlockState bs = w.getBlockState(bp);
            if (!bs.getCollisionShape(w, bp).isEmpty()) {
                landed = true;
                lx = x;
                ly = y;
                lz = z;
                break;
            }
            x = nx;
            y = ny;
            z = nz;
            v = v.multiply(0.99).add(0, -gravity, 0);
            steps++;
            boolean fb = project(c, p, x, y, z, sw, sh, b);
            if (haveA && fb && i % 2 == 0) {
                int alpha = (int) Math.min(230, 20 + i * 4);
                Gfx.line(ctx, (int) a[0], (int) a[1], (int) b[0], (int) b[1], Gfx.alpha(acc, alpha));
            }
            if (fb) {
                a[0] = b[0];
                a[1] = b[1];
                haveA = fb;
            } else {
                haveA = false;
            }
            if (y < w.getBottomY() - 8) break;
        }
        lx = x;
        ly = y;
        lz = z;

        if (Config.flag("Trajectories", "Метка падения")) {
            double[] q = new double[3];
            double[] prev = null;
            int n = 20;
            for (int i = 0; i <= n; i++) {
                double ang = Math.PI * 2 * i / n;
                boolean ok = project(c, p, lx + Math.cos(ang) * 0.5, ly + 0.05, lz + Math.sin(ang) * 0.5, sw, sh, q);
                if (ok && prev != null) Gfx.line(ctx, (int) prev[0], (int) prev[1], (int) q[0], (int) q[1], Gfx.alpha(acc, 0xE0));
                prev = ok ? new double[]{q[0], q[1]} : null;
            }
            if (project(c, p, lx, ly, lz, sw, sh, q)) {
                String t = String.format("%.1f c", steps / 20.0);
                ctx.drawTextWithShadow(tr, t, (int) q[0] - tr.getWidth(t) / 2, (int) q[1] - 12, 0xFFFFFFFF);
            }
        }
    }

    // ---------------------------------------------------------------- виньетка

    static void vignette(DrawContext ctx, int sw, int sh) {
        int s = Config.val("Vignette", "Сила");
        int a = 12 + s * 9;
        int e = 10 + s * 8;
        int edgeW = sw / 6, edgeH = sh / 6;
        ctx.fillGradient(0, 0, sw, edgeH, Gfx.alpha(0x000000, a), Gfx.alpha(0x000000, 0));
        ctx.fillGradient(0, sh - edgeH, sw, sh, Gfx.alpha(0x000000, 0), Gfx.alpha(0x000000, a));
        for (int i = 0; i < edgeW; i += 4) {
            int al = (int) (e * (1.0 - (double) i / edgeW));
            ctx.fill(i, edgeH, i + 4, sh - edgeH, Gfx.alpha(0x000000, al));
            ctx.fill(sw - i - 4, edgeH, sw - i, sh - edgeH, Gfx.alpha(0x000000, al));
        }
    }

    static void frost(DrawContext ctx, int sw, int sh) {
        int e = sh / 8;
        ctx.fillGradient(0, 0, sw, e, Gfx.alpha(0xDDF3FF, 46), Gfx.alpha(0xDDF3FF, 0));
        ctx.fillGradient(0, sh - e, sw, sh, Gfx.alpha(0xDDF3FF, 0), Gfx.alpha(0xDDF3FF, 38));
    }
}
