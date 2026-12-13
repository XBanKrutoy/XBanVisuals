package ru.xban.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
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
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

final class Hud {
    static final int WHITE = 0xFFFFFFFF;
    static final int GRAY = 0xFFA59CC8;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
    private static float xhGap = 3f;

    static final class Box {
        String id;
        int defX, defY, x, y, w, h;
    }

    private static final List<Box> BOXES = new ArrayList<>();
    private static Box dragBox;
    private static int grabX, grabY;
    private static boolean prevDown, prevRight;

    private Hud() {
    }

    // ------------------------------------------------------------ перетаскивание

    private static Box place(String id, int defX, int defY, int w, int h, int sw, int sh) {
        Box b = new Box();
        b.id = id;
        b.defX = defX;
        b.defY = defY;
        b.w = w;
        b.h = h;
        int ox = Config.POS.getOrDefault(id + ".x", 0);
        int oy = Config.POS.getOrDefault(id + ".y", 0);
        b.x = Math.max(0, Math.min(sw - w, defX + ox));
        b.y = Math.max(0, Math.min(sh - h, defY + oy));
        BOXES.add(b);
        return b;
    }

    private static void line(DrawContext ctx, TextRenderer tr, String id, String s, int x, int y, int sw, int sh) {
        int w = tr.getWidth(s) + 8;
        Box b = place(id, x - 3, y - 3, w, 14, sw, sh);
        Gfx.pill(ctx, b.x, b.y, b.w, b.h, 0xB0111118);
        ctx.drawTextWithShadow(tr, s, b.x + 4, b.y + 3, WHITE);
    }

    private static void editMode(DrawContext ctx, TextRenderer tr, MinecraftClient c, int sw, int sh, int acc) {
        long handle = c.getWindow().getHandle();
        double mx = c.mouse.getX() * sw / (double) c.getWindow().getWidth();
        double my = c.mouse.getY() * sh / (double) c.getWindow().getHeight();
        boolean down = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean rdown = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;

        for (Box b : BOXES) {
            boolean hov = mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h;
            Gfx.border(ctx, b.x - 1, b.y - 1, b.w + 2, b.h + 2, Gfx.alpha(acc, (b == dragBox || hov) ? 0xFF : 0x80));
        }
        String hint = "Режим редактирования HUD: тащи элементы мышкой  •  ПКМ — сбросить позицию";
        int hw = tr.getWidth(hint);
        Gfx.pill(ctx, sw / 2 - hw / 2 - 8, sh - 56, hw + 16, 16, 0xD0111118);
        ctx.drawTextWithShadow(tr, hint, sw / 2 - hw / 2, sh - 52, WHITE);

        if (down && !prevDown) {
            dragBox = null;
            for (int i = BOXES.size() - 1; i >= 0; i--) {
                Box b = BOXES.get(i);
                if (mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h) {
                    dragBox = b;
                    grabX = (int) mx - b.x;
                    grabY = (int) my - b.y;
                    break;
                }
            }
        }
        if (down && dragBox != null) {
            int nx = Math.max(0, Math.min(sw - dragBox.w, (int) mx - grabX));
            int ny = Math.max(0, Math.min(sh - dragBox.h, (int) my - grabY));
            Config.POS.put(dragBox.id + ".x", nx - dragBox.defX);
            Config.POS.put(dragBox.id + ".y", ny - dragBox.defY);
        }
        if (!down && prevDown && dragBox != null) {
            dragBox = null;
            Config.save();
        }
        if (rdown && !prevRight) {
            for (int i = BOXES.size() - 1; i >= 0; i--) {
                Box b = BOXES.get(i);
                if (mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h) {
                    Config.POS.remove(b.id + ".x");
                    Config.POS.remove(b.id + ".y");
                    Config.save();
                    break;
                }
            }
        }
        prevDown = down;
        prevRight = rdown;
    }

    // ---------------------------------------------------------------- главный

    static void render(DrawContext ctx, XBanVisuals m) {
        MinecraftClient c = MinecraftClient.getInstance();
        ClientPlayerEntity p = c.player;
        if (p == null || c.world == null || c.options.hudHidden) return;

        BOXES.clear();
        TextRenderer tr = c.textRenderer;
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        long now = System.currentTimeMillis();
        int acc = Config.accent();

        if (Config.on("Vignette")) Overlay.vignette(ctx, sw, sh);
        if (Config.on("Atmosphere") && Config.val("Atmosphere", "Режим") <= 1 && Config.flag("Atmosphere", "Иней по краям")) {
            Overlay.frost(ctx, sw, sh);
        }
        if (Config.on("Snowfall")) Gfx.snow(ctx, sw, sh, Config.val("Snowfall", "Плотность"), 0xA0, 100);

        if (Config.on("Breadcrumbs")) Overlay.breadcrumbs(ctx, c, p, sw, sh, now);
        if (Config.on("Trajectories")) Overlay.trajectories(ctx, tr, c, p, sw, sh, acc);
        if (Config.on("Markers")) Overlay.markers(ctx, tr, c, p, sw, sh);

        int y = 6;
        if (Config.on("Watermark")) y = watermark(ctx, tr, c, p, acc, sw, sh) + 8;

        boolean hideCoords = Config.on("Streamer Mode") && Config.flag("Streamer Mode", "Скрыть координаты");
        if (Config.on("Coordinates")) {
            String s = hideCoords ? "XYZ: скрыто" : String.format("XYZ: %.1f %.1f %.1f", p.getX(), p.getY(), p.getZ());
            line(ctx, tr, "coords", s, 6, y, sw, sh);
            y += 16;
            if (Config.flag("Coordinates", "Биом")) {
                String biome = c.world.getBiome(p.getBlockPos()).getKey().map(k -> k.getValue().getPath()).orElse("?");
                line(ctx, tr, "biome", "Биом: " + biome, 6, y, sw, sh);
                y += 16;
            }
        }
        if (Config.on("Direction")) {
            if (Config.val("Direction", "Стиль") == 0) {
                compass(ctx, tr, p, sw, sh, acc);
            } else {
                String d = switch (p.getHorizontalFacing()) {
                    case NORTH -> "Север";
                    case SOUTH -> "Юг";
                    case WEST -> "Запад";
                    default -> "Восток";
                };
                line(ctx, tr, "direction", "Смотришь: " + d, 6, y, sw, sh);
                y += 16;
            }
        }
        if (Config.on("CPS Counter")) {
            line(ctx, tr, "cps", "CPS: " + m.leftClicks.size() + " | " + m.rightClicks.size(), 6, y, sw, sh);
            y += 16;
        }
        if (Config.on("Combo Counter") && m.combo > 0) {
            line(ctx, tr, "combo", "Комбо: " + m.combo, 6, y, sw, sh);
            y += 16;
        }
        if (Config.on("Reach Display") && m.lastReach > 0 && now - m.lastHitTime < 5000) {
            line(ctx, tr, "reach", String.format("Дистанция удара: %.2f", m.lastReach), 6, y, sw, sh);
            y += 16;
        }
        if (Config.on("Health HUD")) {
            line(ctx, tr, "health", String.format("HP: %.1f   Еда: %d", p.getHealth(), p.getHungerManager().getFoodLevel()), 6, y, sw, sh);
            y += 16;
        }
        if (Config.on("Saturation HUD")) {
            line(ctx, tr, "saturation", String.format("Насыщение: %.1f", p.getHungerManager().getSaturationLevel()), 6, y, sw, sh);
            y += 16;
        }
        if (Config.on("System Info")) {
            Runtime rt = Runtime.getRuntime();
            long used = (rt.totalMemory() - rt.freeMemory()) / 1048576L;
            long max = rt.maxMemory() / 1048576L;
            line(ctx, tr, "sysinfo", "RAM: " + used + " / " + max + " МБ", 6, y, sw, sh);
            y += 16;
        }

        if (Config.on("Keystrokes")) keystrokes(ctx, tr, m, sw, sh, acc);
        if (Config.on("Potion HUD")) potions(ctx, tr, p, sw, sh, acc);
        if (Config.on("Armor HUD")) armor(ctx, tr, p, sw, sh);
        if (Config.on("Item Counter")) itemCounter(ctx, tr, p, sw, sh);
        if (Config.on("Cooldowns HUD")) cooldowns(ctx, tr, p, sw, sh, acc);
        if (Config.on("Inventory HUD")) inventory(ctx, p, sw, sh);
        if (Config.on("Modules List")) modulesList(ctx, tr, sw, sh, acc);
        if (Config.on("Target HUD")) targetHud(ctx, tr, m, sw, sh, now, acc);
        trapTimer(ctx, tr, sw, sh, now, acc);
        damagePopups(ctx, tr, m, sw, sh, now, acc);

        if (c.currentScreen instanceof ChatScreen) {
            editMode(ctx, tr, c, sw, sh, acc);
        } else {
            dragBox = null;
            prevDown = false;
            prevRight = false;
        }
    }

    // ----------------------------------------------------------- ватермарк

    private static int watermark(DrawContext ctx, TextRenderer tr, MinecraftClient c, ClientPlayerEntity p, int acc, int sw, int sh) {
        boolean small = Config.val("Watermark", "Размер") == 0;
        List<String[]> segs = new ArrayList<>();
        String nick = Rw.displayNick(p.getName().getString());
        if (Config.flag("Watermark", "Ник")) segs.add(new String[]{nick, "nick"});
        if (Config.flag("Watermark", "Пинг")) {
            PlayerListEntry e = c.getNetworkHandler() != null ? c.getNetworkHandler().getPlayerListEntry(p.getUuid()) : null;
            segs.add(new String[]{String.valueOf(e != null ? e.getLatency() : 0), " ms"});
        }
        if (Config.flag("Watermark", "FPS")) segs.add(new String[]{String.valueOf(c.getCurrentFps()), " FPS"});
        if (Config.flag("Watermark", "Время")) segs.add(new String[]{LocalTime.now().format(TIME_FMT), ""});
        boolean hideServer = Config.on("Streamer Mode") && Config.flag("Streamer Mode", "Скрыть сервер");
        if (Config.flag("Watermark", "Сервер") && !hideServer && c.getCurrentServerEntry() != null) {
            segs.add(new String[]{c.getCurrentServerEntry().address, ""});
        }

        int h = small ? 18 : 24;
        int logo = small ? 14 : 20;
        int pad = small ? 6 : 8;
        int w = logo + 10;
        for (String[] s : segs) {
            boolean isNick = s[1].equals("nick");
            w += pad * 2 + 1 + tr.getWidth(isNick ? s[0] : s[0] + s[1]) + (isNick ? (small ? 12 : 18) : 0);
        }
        if (segs.isEmpty()) w = logo + 10;

        Box b = place("watermark", 5, 5, w, h, sw, sh);
        Gfx.pill(ctx, b.x - 1, b.y - 1, b.w + 2, b.h + 2, Gfx.alpha(acc, 0x66));
        Gfx.pill(ctx, b.x, b.y, b.w, b.h, 0xE0111118);
        Gfx.circle(ctx, b.x + h / 2, b.y + h / 2, h / 2 - 1, Gfx.alpha(acc, 0x40));
        Gfx.logo(ctx, b.x + (h - logo) / 2, b.y + (h - logo) / 2, logo);

        int ty = b.y + (h - 8) / 2;
        int cx = b.x + h + 2;
        for (String[] s : segs) {
            ctx.fill(cx, b.y + 4, cx + 1, b.y + h - 4, 0x40FFFFFF);
            cx += pad;
            if (s[1].equals("nick")) {
                int sq = small ? 10 : 14;
                Gfx.round(ctx, cx, b.y + (h - sq) / 2, sq, sq, Gfx.alpha(acc, 0xB0));
                String first = nick.isEmpty() ? "?" : nick.substring(0, 1).toUpperCase();
                ctx.drawTextWithShadow(tr, first, cx + sq / 2 - tr.getWidth(first) / 2, ty, WHITE);
                cx += sq + 4;
                ctx.drawTextWithShadow(tr, s[0], cx, ty, WHITE);
                cx += tr.getWidth(s[0]) + pad;
            } else {
                ctx.drawTextWithShadow(tr, s[0], cx, ty, WHITE);
                cx += tr.getWidth(s[0]);
                if (!s[1].isEmpty()) {
                    ctx.drawTextWithShadow(tr, s[1], cx, ty, GRAY);
                    cx += tr.getWidth(s[1]);
                }
                cx += pad;
            }
        }
        return b.y + h;
    }

    // ------------------------------------------------------------- компас

    private static void compass(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p, int sw, int sh, int acc) {
        int half = 80;
        Box b = place("compass", sw / 2 - half - 8, 6, half * 2 + 16, 30, sw, sh);
        int cx = b.x + b.w / 2;
        Gfx.pill(ctx, b.x, b.y, b.w, 16, 0xC0111118);
        double heading = ((p.getYaw() + 180.0) % 360.0 + 360.0) % 360.0;
        String[] names = {"С", "СВ", "В", "ЮВ", "Ю", "ЮЗ", "З", "СЗ"};
        for (int i = 0; i < 8; i++) {
            double diff = i * 45.0 - heading;
            diff = ((diff + 540.0) % 360.0) - 180.0;
            if (Math.abs(diff) > half - 4) continue;
            String s = names[i];
            ctx.drawTextWithShadow(tr, s, cx + (int) diff - tr.getWidth(s) / 2, b.y + 4, (i % 2 == 0) ? WHITE : GRAY);
        }
        ctx.fill(cx - 1, b.y + 15, cx + 2, b.y + 17, acc);
        ctx.fill(cx, b.y + 17, cx + 1, b.y + 18, acc);
        String deg = ((int) heading) + "°";
        ctx.drawTextWithShadow(tr, deg, cx - tr.getWidth(deg) / 2, b.y + 20, GRAY);
    }

    // ---------------------------------------------------------- кейстроки

    private static void key(DrawContext ctx, TextRenderer tr, String label, int x, int y, int w, int h, boolean pressed, int acc) {
        Gfx.round(ctx, x, y, w, h, pressed ? Gfx.alpha(acc, 0xE0) : 0xA0111118);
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
        Box b = place("keys", 6, sh / 2 - totalH / 2, width, totalH, sw, sh);
        int x0 = b.x, y0 = b.y;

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
            Gfx.round(ctx, x0, y1, width, 8, pr ? Gfx.alpha(acc, 0xE0) : 0xA0111118);
            ctx.fill(x0 + width / 2 - 8, y1 + 3, x0 + width / 2 + 8, y1 + 4, 0xFFFFFFFF);
        }
    }

    // --------------------------------------------------------- эффекты зелий

    private static String fmtTime(int ticks) {
        if (ticks > 20 * 3600) return "**:**";
        int secs = ticks / 20;
        return (secs / 60) + ":" + String.format("%02d", secs % 60);
    }

    private static void potions(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p, int sw, int sh, int acc) {
        List<StatusEffectInstance> list = new ArrayList<>();
        for (StatusEffectInstance inst : p.getStatusEffects()) {
            if (inst.getEffectType().equals(StatusEffects.NIGHT_VISION) && Config.on("Fullbright")) continue;
            list.add(inst);
        }
        if (list.isEmpty()) return;
        boolean panel = Config.val("Potion HUD", "Стиль") == 0;
        int rowH = 17;
        int w = 128;
        String[] names = new String[list.size()];
        String[] times = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            StatusEffectInstance inst = list.get(i);
            int amp = Math.max(0, Math.min(ROMAN.length - 1, inst.getAmplifier()));
            names[i] = inst.getEffectType().value().getName().getString() + " " + ROMAN[amp];
            times[i] = fmtTime(inst.getDuration());
            w = Math.max(w, 12 + 8 + tr.getWidth(names[i]) + 16 + tr.getWidth(times[i]) + 12);
        }
        int head = panel ? 21 : 0;
        int h = head + list.size() * rowH + 6;
        Box b = place("potions", sw - w - 6, 6, w, h, sw, sh);

        if (panel) {
            Gfx.round(ctx, b.x - 1, b.y - 1, b.w + 2, b.h + 2, Gfx.alpha(acc, 0x40));
            Gfx.round(ctx, b.x, b.y, b.w, b.h, 0xE5111118);
            // иконка колбы
            ctx.fill(b.x + 9, b.y + 5, b.x + 13, b.y + 8, 0xFF8BE36A);
            Gfx.round(ctx, b.x + 7, b.y + 8, 8, 8, 0xFF5CC24A);
            ctx.drawTextWithShadow(tr, "Эффекты", b.x + 20, b.y + 7, WHITE);
            ctx.fill(b.x + 6, b.y + 20, b.x + b.w - 6, b.y + 21, 0x30FFFFFF);
        }
        int ry = b.y + head + 3;
        for (int i = 0; i < list.size(); i++) {
            StatusEffectInstance inst = list.get(i);
            int col = 0xFF000000 | inst.getEffectType().value().getColor();
            if (!panel) Gfx.pill(ctx, b.x, ry - 1, b.w, rowH - 1, 0xB0111118);
            Gfx.round(ctx, b.x + 7, ry + 1, 11, 11, col);
            ctx.fill(b.x + 9, ry + 3, b.x + 16, ry + 4, 0x55FFFFFF);
            ctx.drawTextWithShadow(tr, names[i], b.x + 24, ry + 3, 0xFFE4E0F5);
            boolean low = inst.getDuration() < 200;
            ctx.drawTextWithShadow(tr, times[i], b.x + b.w - 8 - tr.getWidth(times[i]), ry + 3, low ? 0xFFFF6A6A : GRAY);
            ry += rowH;
        }
    }

    // ----------------------------------------------------- броня / предметы

    private static void armor(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p, int sw, int sh) {
        boolean pct = Config.val("Armor HUD", "Показ") == 1;
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int count = 0;
        for (EquipmentSlot s : slots) if (!p.getEquippedStack(s).isEmpty()) count++;
        if (count == 0) return;
        Box b = place("armor", sw - 66, sh / 2 - 30, 62, count * 18, sw, sh);
        int ay = b.y;
        for (EquipmentSlot slot : slots) {
            ItemStack st = p.getEquippedStack(slot);
            if (st.isEmpty()) continue;
            ctx.drawItem(st, b.x, ay);
            if (st.getMaxDamage() > 0) {
                int left = st.getMaxDamage() - st.getDamage();
                String s = pct ? (int) (100.0 * left / st.getMaxDamage()) + "%" : String.valueOf(left);
                ctx.drawTextWithShadow(tr, s, b.x + 20, ay + 4, WHITE);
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
        int w = tr.getWidth(s) + 30;
        Box b = place("items", sw - w - 8, sh - 34, w, 20, sw, sh);
        Gfx.pill(ctx, b.x, b.y, b.w, b.h, 0xC0111118);
        ctx.drawItem(new ItemStack(item), b.x + 4, b.y + 2);
        ctx.drawTextWithShadow(tr, s, b.x + 24, b.y + 6, WHITE);
    }

    private static void cooldowns(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p, int sw, int sh, int acc) {
        boolean onlyNamed = Config.val("Cooldowns HUD", "Предметы") == 1;
        List<ItemStack> list = new ArrayList<>();
        List<Float> progs = new ArrayList<>();
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < 9; i++) {
            ItemStack st = inv.getStack(i);
            if (st.isEmpty()) continue;
            if (onlyNamed && st.getCustomName() == null) continue;
            float pr = p.getItemCooldownManager().getCooldownProgress(st, 0f);
            if (pr > 0f) {
                list.add(st);
                progs.add(pr);
            }
        }
        if (list.isEmpty()) return;
        int w = 112, rowH = 20;
        Box b = place("cooldowns", 6, sh - 130, w, list.size() * rowH + 4, sw, sh);
        Gfx.round(ctx, b.x, b.y, b.w, b.h, 0xC0111118);
        int y = b.y + 2;
        for (int i = 0; i < list.size(); i++) {
            ctx.drawItem(list.get(i), b.x + 3, y + 1);
            String name = tr.trimToWidth(list.get(i).getName().getString(), 64);
            ctx.drawTextWithShadow(tr, name, b.x + 22, y + 2, WHITE);
            ctx.fill(b.x + 22, y + 13, b.x + b.w - 6, y + 15, 0xFF2A2A34);
            ctx.fill(b.x + 22, y + 13, b.x + 22 + (int) ((b.w - 28) * progs.get(i)), y + 15, acc);
            y += rowH;
        }
    }

    private static void inventory(DrawContext ctx, ClientPlayerEntity p, int sw, int sh) {
        int w = 9 * 18 + 6, h = 3 * 18 + 6;
        Box b = place("inventory", sw / 2 - w / 2, sh - h - 70, w, h, sw, sh);
        Gfx.round(ctx, b.x, b.y, b.w, b.h, 0xB0111118);
        PlayerInventory inv = p.getInventory();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                ItemStack st = inv.getStack(9 + row * 9 + col);
                if (!st.isEmpty()) {
                    int x = b.x + 3 + col * 18, y = b.y + 3 + row * 18;
                    ctx.drawItem(st, x, y);
                    if (st.getCount() > 1) {
                        String n = String.valueOf(st.getCount());
                        ctx.drawTextWithShadow(MinecraftClient.getInstance().textRenderer, n, x + 17 - MinecraftClient.getInstance().textRenderer.getWidth(n), y + 9, WHITE);
                    }
                }
            }
        }
    }

    private static void modulesList(DrawContext ctx, TextRenderer tr, int sw, int sh, int acc) {
        List<String> on = new ArrayList<>();
        int w = 40;
        for (String k : Config.MODULES.keySet()) {
            if (Config.on(k) && !k.equals("Modules List")) {
                on.add(k);
                w = Math.max(w, tr.getWidth(k) + 14);
            }
        }
        if (on.isEmpty()) return;
        on.sort((a, b2) -> Integer.compare(tr.getWidth(b2), tr.getWidth(a)));
        int h = on.size() * 12 + 4;
        Box b = place("modules", sw - w - 6, sh - h - 60, w, h, sw, sh);
        int y = b.y + 2;
        for (String s : on) {
            ctx.fill(b.x + b.w - 2, y, b.x + b.w, y + 11, acc);
            ctx.drawTextWithShadow(tr, s, b.x + b.w - 6 - tr.getWidth(s), y + 2, WHITE);
            y += 12;
        }
    }

    // --------------------------------------------------- цель / урон / ловушка

    private static void targetHud(DrawContext ctx, TextRenderer tr, XBanVisuals m, int sw, int sh, long now, int acc) {
        if (m.lastTarget == null || now - m.lastTargetTime >= 4000 || !m.lastTarget.isAlive()) return;
        String name = m.lastTarget.getName().getString();
        float hp = m.lastTarget.getHealth();
        float max = Math.max(1f, m.lastTarget.getMaxHealth());
        int bw = 112;
        Box b = place("target", sw / 2 + 12, sh / 2 + 12, bw + 8, 32, sw, sh);
        Gfx.round(ctx, b.x - 1, b.y - 1, b.w + 2, b.h + 2, Gfx.alpha(acc, 0x60));
        Gfx.round(ctx, b.x, b.y, b.w, b.h, 0xD0111118);
        ctx.drawTextWithShadow(tr, name, b.x + 4, b.y + 4, WHITE);
        ctx.fill(b.x + 4, b.y + 16, b.x + 4 + bw, b.y + 22, 0xFF2A2342);
        ctx.fill(b.x + 4, b.y + 16, b.x + 4 + (int) (bw * Math.min(1f, hp / max)), b.y + 22, acc);
        ctx.drawTextWithShadow(tr, String.format("%.1f / %.1f", hp, max), b.x + 4, b.y + 23, GRAY);
    }

    private static void trapTimer(DrawContext ctx, TextRenderer tr, int sw, int sh, long now, int acc) {
        if (!Config.on("RW Helper") || !Config.flag("RW Helper", "Таймер ловушки")) return;
        if (Rw.trapEnd <= now) return;
        String s = String.format("Ловушка: %.1f c", (Rw.trapEnd - now) / 1000.0);
        int w = tr.getWidth(s) + 16;
        Box b = place("trap", sw / 2 - w / 2, sh / 2 + 44, w, 18, sw, sh);
        Gfx.pill(ctx, b.x - 1, b.y - 1, b.w + 2, b.h + 2, Gfx.alpha(acc, 0x60));
        Gfx.pill(ctx, b.x, b.y, b.w, b.h, 0xE0111118);
        ctx.drawTextWithShadow(tr, s, b.x + 8, b.y + 5, WHITE);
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

    // --------------------------------------------------------------- прицел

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
