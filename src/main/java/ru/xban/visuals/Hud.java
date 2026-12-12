package ru.xban.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

final class Hud {
    static final int WHITE = 0xFFFFFFFF;
    static final int GRAY = 0xFFA59CC8;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static float xhGap = 3f;

    private Hud() {
    }

    private static void line(DrawContext ctx, TextRenderer tr, String s, int x, int y) {
        int w = tr.getWidth(s);
        Gfx.round(ctx, x - 3, y - 3, w + 6, 13, 0x90100B20);
        ctx.drawTextWithShadow(tr, s, x, y, WHITE);
    }

    // ---------------------------------------------------------------- main

    static void render(DrawContext ctx, XBanVisuals m) {
        MinecraftClient c = MinecraftClient.getInstance();
        ClientPlayerEntity p = c.player;
        if (p == null || c.world == null || c.options.hudHidden) return;

        TextRenderer tr = c.textRenderer;
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        long now = System.currentTimeMillis();
        int acc = Config.accent();

        if (Config.on("Snowfall")) Gfx.snow(ctx, sw, sh, Config.val("Snowfall", "Плотность"), 0xA0, 100);

        int y = 5;
        if (Config.on("Watermark")) y = watermark(ctx, tr, c, p, acc) + 8;

        if (Config.on("Coordinates")) {
            line(ctx, tr, String.format("XYZ: %.1f %.1f %.1f", p.getX(), p.getY(), p.getZ()), 6, y);
            y += 15;
            if (Config.flag("Coordinates", "Биом")) {
                String biome = c.world.getBiome(p.getBlockPos()).getKey().map(k -> k.getValue().getPath()).orElse("?");
                line(ctx, tr, "Биом: " + biome, 6, y);
                y += 15;
            }
        }
        if (Config.on("Direction")) {
            if (Config.val("Direction", "Стиль") == 0) {
                compass(ctx, tr, p, sw, acc);
            } else {
                String d = switch (p.getHorizontalFacing()) {
                    case NORTH -> "Север";
                    case SOUTH -> "Юг";
                    case WEST -> "Запад";
                    default -> "Восток";
                };
                line(ctx, tr, "Смотришь: " + d, 6, y);
                y += 15;
            }
        }
        if (Config.on("CPS Counter")) {
            line(ctx, tr, "CPS: " + m.leftClicks.size() + " | " + m.rightClicks.size(), 6, y);
            y += 15;
        }
        if (Config.on("Combo Counter") && m.combo > 0) {
            line(ctx, tr, "Комбо: " + m.combo, 6, y);
            y += 15;
        }
        if (Config.on("Reach Display") && m.lastReach > 0 && now - m.lastHitTime < 5000) {
            line(ctx, tr, String.format("Дистанция удара: %.2f", m.lastReach), 6, y);
            y += 15;
        }
        if (Config.on("Health HUD")) {
            line(ctx, tr, String.format("HP: %.1f   Еда: %d", p.getHealth(), p.getHungerManager().getFoodLevel()), 6, y);
            y += 15;
        }
        if (Config.on("System Info")) {
            Runtime rt = Runtime.getRuntime();
            long used = (rt.totalMemory() - rt.freeMemory()) / 1048576L;
            long max = rt.maxMemory() / 1048576L;
            line(ctx, tr, "RAM: " + used + " / " + max + " МБ", 6, y);
            y += 15;
        }

        if (Config.on("Keystrokes")) keystrokes(ctx, tr, m, sw, sh, acc);
        if (Config.on("Potion HUD")) potions(ctx, tr, p, sw);
        if (Config.on("Armor HUD")) armor(ctx, tr, p, sw, sh);
        if (Config.on("Item Counter")) itemCounter(ctx, tr, p, sw, sh);
        if (Config.on("Target HUD")) targetHud(ctx, tr, m, sw, sh, now, acc);
        damagePopups(ctx, tr, m, sw, sh, now, acc);
    }

    // ----------------------------------------------------------- watermark

    private static int watermark(DrawContext ctx, TextRenderer tr, MinecraftClient c, ClientPlayerEntity p, int acc) {
        List<String[]> segs = new ArrayList<>();
        String nick = p.getName().getString();
        if (Config.flag("Watermark", "Ник")) segs.add(new String[]{nick, "nick"});
        if (Config.flag("Watermark", "Пинг")) {
            PlayerListEntry e = c.getNetworkHandler() != null ? c.getNetworkHandler().getPlayerListEntry(p.getUuid()) : null;
            segs.add(new String[]{String.valueOf(e != null ? e.getLatency() : 0), " ms"});
        }
        if (Config.flag("Watermark", "FPS")) segs.add(new String[]{String.valueOf(c.getCurrentFps()), " FPS"});
        if (Config.flag("Watermark", "Время")) segs.add(new String[]{LocalTime.now().format(TIME_FMT), ""});
        if (Config.flag("Watermark", "Сервер") && c.getCurrentServerEntry() != null) {
            segs.add(new String[]{c.getCurrentServerEntry().address, ""});
        }

        int x = 5, y = 5, h = 26;
        int w = 32;
        for (String[] s : segs) {
            w += 16 + tr.getWidth(s[0] + (s[1].equals("nick") ? "" : s[1])) + (s[1].equals("nick") ? 18 : 0);
        }
        if (segs.isEmpty()) w = 30;

        Gfx.pill(ctx, x - 1, y - 1, w + 2, h + 2, Gfx.alpha(acc, 0x66));
        Gfx.pill(ctx, x, y, w, h, 0xE0120D1F);
        Gfx.circle(ctx, x + 14, y + 13, 12, Gfx.alpha(acc, 0x40));
        Gfx.logo(ctx, x + 2, y + 1, 24);

        int cx = x + 32;
        for (String[] s : segs) {
            ctx.fill(cx, y + 6, cx + 1, y + h - 6, 0x40FFFFFF);
            cx += 8;
            if (s[1].equals("nick")) {
                Gfx.round(ctx, cx, y + 5, 16, 16, Gfx.alpha(acc, 0xB0));
                String first = nick.isEmpty() ? "?" : nick.substring(0, 1).toUpperCase();
                ctx.drawTextWithShadow(tr, first, cx + 8 - tr.getWidth(first) / 2, y + 9, WHITE);
                cx += 22;
                ctx.drawTextWithShadow(tr, s[0], cx, y + 9, WHITE);
                cx += tr.getWidth(s[0]) + 8;
            } else {
                ctx.drawTextWithShadow(tr, s[0], cx, y + 9, WHITE);
                cx += tr.getWidth(s[0]);
                if (!s[1].isEmpty()) {
                    ctx.drawTextWithShadow(tr, s[1], cx, y + 9, GRAY);
                    cx += tr.getWidth(s[1]);
                }
                cx += 8;
            }
        }
        return y + h;
    }

    // ------------------------------------------------------------- compass

    private static void compass(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p, int sw, int acc) {
        int cx = sw / 2, y = 6, half = 80;
        Gfx.pill(ctx, cx - half - 8, y, half * 2 + 16, 16, 0xC0120D1F);
        double heading = ((p.getYaw() + 180.0) % 360.0 + 360.0) % 360.0;
        String[] names = {"С", "СВ", "В", "ЮВ", "Ю", "ЮЗ", "З", "СЗ"};
        for (int i = 0; i < 8; i++) {
            double diff = i * 45.0 - heading;
            diff = ((diff + 540.0) % 360.0) - 180.0;
            if (Math.abs(diff) > half - 4) continue;
            String s = names[i];
            int x = cx + (int) diff;
            ctx.drawTextWithShadow(tr, s, x - tr.getWidth(s) / 2, y + 4, (i % 2 == 0) ? WHITE : GRAY);
        }
        ctx.fill(cx - 1, y + 15, cx + 2, y + 17, acc);
        ctx.fill(cx, y + 17, cx + 1, y + 18, acc);
        String deg = ((int) heading) + "°";
        ctx.drawTextWithShadow(tr, deg, cx - tr.getWidth(deg) / 2, y + 20, GRAY);
    }

    // ---------------------------------------------------------- keystrokes

    private static void key(DrawContext ctx, TextRenderer tr, String label, int x, int y, int w, int h, boolean pressed, int acc) {
        Gfx.round(ctx, x, y, w, h, pressed ? Gfx.alpha(acc, 0xE0) : 0x90100B20);
        ctx.drawTextWithShadow(tr, label, x + (w - tr.getWidth(label)) / 2, y + (h - 8) / 2, WHITE);
    }

    private static void keystrokes(DrawContext ctx, TextRenderer tr, XBanVisuals m, int sw, int sh, int acc) {
        MinecraftClient c = MinecraftClient.getInstance();
        int k = Config.val("Keystrokes", "Размер") == 0 ? 14 : 18;
        int g = 2;
        int width = 3 * k + 2 * g;
        boolean mouse = Config.flag("Keystrokes", "Мышь");
        boolean space = Config.flag("Keystrokes", "Пробел");
        int totalH = 2 * k + g + (mouse ? k + g : 0) + (space ? 8 + g : 0);
        int x0 = Config.val("Keystrokes", "Сторона") == 0 ? 6 : sw - width - 6;
        int y0 = sh / 2 - totalH / 2;

        key(ctx, tr, "W", x0 + k + g, y0, k, k, c.options.forwardKey.isPressed(), acc);
        key(ctx, tr, "A", x0, y0 + k + g, k, k, c.options.leftKey.isPressed(), acc);
        key(ctx, tr, "S", x0 + k + g, y0 + k + g, k, k, c.options.backKey.isPressed(), acc);
        key(ctx, tr, "D", x0 + 2 * (k + g), y0 + k + g, k, k, c.options.rightKey.isPressed(), acc);

        int y1 = y0 + 2 * (k + g);
        if (mouse) {
            int bw = (width - g) / 2;
            key(ctx, tr, "Л " + m.leftClicks.size(), x0, y1, bw, k, c.options.attackKey.isPressed(), acc);
            key(ctx, tr, "П " + m.rightClicks.size(), x0 + bw + g, y1, bw, k, c.options.useKey.isPressed(), acc);
            y1 += k + g;
        }
        if (space) {
            boolean pr = c.options.jumpKey.isPressed();
            Gfx.round(ctx, x0, y1, width, 8, pr ? Gfx.alpha(acc, 0xE0) : 0x90100B20);
            ctx.fill(x0 + width / 2 - 8, y1 + 3, x0 + width / 2 + 8, y1 + 4, 0xFFFFFFFF);
        }
    }

    // ------------------------------------------------------- potions / armor

    private static void potions(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p, int sw) {
        int py = 6;
        for (StatusEffectInstance inst : p.getStatusEffects()) {
            if (inst.getEffectType().equals(StatusEffects.NIGHT_VISION) && Config.on("Fullbright")) continue;
            int secs = inst.getDuration() / 20;
            String s = inst.getEffectType().value().getName().getString()
                    + " " + (inst.getAmplifier() + 1) + "  " + (secs / 60) + ":" + String.format("%02d", secs % 60);
            int w = tr.getWidth(s);
            line(ctx, tr, s, sw - w - 7, py);
            py += 15;
        }
    }

    private static void armor(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p, int sw, int sh) {
        boolean right = Config.val("Armor HUD", "Сторона") == 0;
        boolean pct = Config.val("Armor HUD", "Показ") == 1;
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int ay = right ? sh / 2 - 30 : sh / 2 + 52;
        int ax = right ? sw - 64 : 6;
        for (EquipmentSlot slot : slots) {
            ItemStack st = p.getEquippedStack(slot);
            if (st.isEmpty()) continue;
            ctx.drawItem(st, ax, ay);
            if (st.getMaxDamage() > 0) {
                int left = st.getMaxDamage() - st.getDamage();
                String s = pct ? (int) (100.0 * left / st.getMaxDamage()) + "%" : String.valueOf(left);
                ctx.drawTextWithShadow(tr, s, ax + 20, ay + 4, WHITE);
            }
            ay += 18;
        }
    }

    private static void itemCounter(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p, int sw, int sh) {
        Item[] items = {Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE,
                Items.ENDER_PEARL, Items.END_CRYSTAL, Items.EXPERIENCE_BOTTLE};
        Item item = items[Math.max(0, Math.min(items.length - 1, Config.val("Item Counter", "Предмет")))];
        PlayerInventory inv = p.getInventory();
        int count = 0;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack st = inv.getStack(i);
            if (st.isOf(item)) count += st.getCount();
        }
        String s = "x" + count;
        int w = tr.getWidth(s) + 28;
        Gfx.pill(ctx, sw - w - 8, sh - 34, w, 20, 0xC0120D1F);
        ctx.drawItem(new ItemStack(item), sw - w - 4, sh - 32);
        ctx.drawTextWithShadow(tr, s, sw - w + 16, sh - 28, WHITE);
    }

    // ------------------------------------------------------- target / damage

    private static void targetHud(DrawContext ctx, TextRenderer tr, XBanVisuals m, int sw, int sh, long now, int acc) {
        if (m.lastTarget == null || now - m.lastTargetTime >= 4000 || !m.lastTarget.isAlive()) return;
        int tx = sw / 2 + 16, ty = sh / 2 + 16;
        String name = m.lastTarget.getName().getString();
        float hp = m.lastTarget.getHealth();
        float max = Math.max(1f, m.lastTarget.getMaxHealth());
        int bw = 112;
        Gfx.round(ctx, tx - 5, ty - 5, bw + 10, 34, Gfx.alpha(acc, 0x60));
        Gfx.round(ctx, tx - 4, ty - 4, bw + 8, 32, 0xD0120D1F);
        ctx.drawTextWithShadow(tr, name, tx, ty, WHITE);
        ctx.fill(tx, ty + 12, tx + bw, ty + 18, 0xFF2A2342);
        ctx.fill(tx, ty + 12, tx + (int) (bw * Math.min(1f, hp / max)), ty + 18, acc);
        ctx.drawTextWithShadow(tr, String.format("%.1f / %.1f", hp, max), tx, ty + 20, GRAY);
    }

    private static void damagePopups(DrawContext ctx, TextRenderer tr, XBanVisuals m, int sw, int sh, long now, int acc) {
        if (m.damagePopups.isEmpty()) return;
        String colName = Config.opt("Damage Indicators", "Цвет");
        int rgb = switch (colName) {
            case "Белый" -> 0xFFFFFF;
            case "Золото" -> 0xFFD866;
            case "Тема" -> acc & 0xFFFFFF;
            default -> 0xFF5555;
        };
        Iterator<double[]> it = m.damagePopups.iterator();
        while (it.hasNext()) {
            double[] d = it.next();
            double frac = (now - d[1]) / 1200.0;
            if (frac >= 1.0) {
                it.remove();
                continue;
            }
            int alpha = (int) (255 * (1.0 - frac));
            if (alpha < 8) continue;
            int px = sw / 2 + 18 + (int) d[2];
            int py = sh / 2 - 14 - (int) (frac * 32);
            ctx.drawTextWithShadow(tr, String.format("-%.1f", d[0]), px, py, (alpha << 24) | rgb);
        }
    }

    // ----------------------------------------------------------- crosshair

    static void crosshair(DrawContext ctx) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (c.player == null || c.options.hudHidden || !c.options.getPerspective().isFirstPerson()) return;
        int cx = ctx.getScaledWindowWidth() / 2;
        int cy = ctx.getScaledWindowHeight() / 2;
        Vec3d v = c.player.getVelocity();
        boolean moving = Math.sqrt(v.x * v.x + v.z * v.z) > 0.05;
        int baseGap = Config.val("Custom Crosshair", "Зазор");
        float target = baseGap + (moving ? 3f : 0f) + (c.player.handSwinging ? 2f : 0f);
        xhGap += (target - xhGap) * 0.3f;
        int g = Math.round(xhGap);
        int len = Config.val("Custom Crosshair", "Размер");
        int col = 0xFF000000 | Gfx.colorByName(Config.opt("Custom Crosshair", "Цвет"), (int) (System.currentTimeMillis() / 8));
        int style = Config.val("Custom Crosshair", "Стиль");

        if (style == 0) {
            ctx.fill(cx - g - len, cy, cx - g, cy + 1, col);
            ctx.fill(cx + g + 1, cy, cx + g + 1 + len, cy + 1, col);
            ctx.fill(cx, cy - g - len, cx + 1, cy - g, col);
            ctx.fill(cx, cy + g + 1, cx + 1, cy + g + 1 + len, col);
            ctx.fill(cx, cy, cx + 1, cy + 1, WHITE);
        } else if (style == 1) {
            Gfx.circle(ctx, cx, cy, Math.max(1, len / 3), col);
        } else {
            int r = g + len / 2 + 2;
            for (int i = 0; i < 28; i++) {
                double a = Math.PI * 2 * i / 28;
                int x = cx + (int) Math.round(Math.cos(a) * r);
                int y = cy + (int) Math.round(Math.sin(a) * r);
                ctx.fill(x, y, x + 1, y + 1, col);
            }
            ctx.fill(cx, cy, cx + 1, cy + 1, WHITE);
        }
    }
}
