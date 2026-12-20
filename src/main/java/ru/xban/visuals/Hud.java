package ru.xban.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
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
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;

final class Hud {
    static final int WHITE = 0xFFFFFFFF;
    static final int GRAY = 0xFFA59CC8;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
    private static final float[] SCALES = {0.8f, 1.0f, 1.3f};
    private static final String[] SCALE_NAMES = {"Малый", "Средний", "Большой"};
    private static float xhGap = 3f;

    static final class Box {
        String id;
        int defX, defY, x, y, w, h;
        float s = 1f;

        int sw() {
            return Math.round(w * s);
        }

        int sh() {
            return Math.round(h * s);
        }
    }

    private static final List<Box> BOXES = new ArrayList<>();
    private static Box dragBox, selected;
    private static int grabX, grabY;
    private static boolean prevDown, prevRight;
    private static final Deque<Integer> FPS_SAMPLES = new ArrayDeque<>();
    private static long lastSample = 0;

    private Hud() {
    }

    // ------------------------------------------------------------ коробки

    private static Box place(String id, int defX, int defY, int w, int h, int sw, int sh) {
        Box b = new Box();
        b.id = id;
        b.defX = defX;
        b.defY = defY;
        b.w = w;
        b.h = h;
        int sc = Config.POS.getOrDefault(id + ".s", 1);
        b.s = SCALES[Math.max(0, Math.min(2, sc))];
        int ox = Config.POS.getOrDefault(id + ".x", 0);
        int oy = Config.POS.getOrDefault(id + ".y", 0);
        b.x = Math.max(0, Math.min(Math.max(0, sw - b.sw()), defX + ox));
        b.y = Math.max(0, Math.min(Math.max(0, sh - b.sh()), defY + oy));
        BOXES.add(b);
        return b;
    }

    private static void begin(DrawContext ctx, Box b) {
        ctx.getMatrices().pushMatrix();
        if (b.s != 1f) {
            ctx.getMatrices().translate((float) b.x, (float) b.y);
            ctx.getMatrices().scale(b.s, b.s);
            ctx.getMatrices().translate((float) -b.x, (float) -b.y);
        }
    }

    private static void end(DrawContext ctx) {
        ctx.getMatrices().popMatrix();
    }

    // --------------------------------------------------------- рисование

    private static void panel(DrawContext ctx, int x, int y, int w, int h) {
        Gfx.round(ctx, x - 1, y - 1, w + 2, h + 2, 0x26FFFFFF);
        Gfx.round(ctx, x, y, w, h, 0xD2101014);
    }

    /** Карточка с заголовком (как в RealVisuals). Возвращает y первой строки. */
    private static int card(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, String title, int acc) {
        panel(ctx, x, y, w, h);
        Gfx.round(ctx, x + 6, y + 6, 10, 10, Gfx.alpha(acc, 0x40));
        Gfx.circle(ctx, x + 11, y + 11, 2, acc);
        ctx.drawTextWithShadow(tr, title, x + 21, y + 7, WHITE);
        if (dragBox != null || MinecraftClient.getInstance().currentScreen instanceof ChatScreen) {
            Gfx.line(ctx, x + w - 12, y + 8, x + w - 7, y + 13, 0xFF70707E);
            Gfx.line(ctx, x + w - 7, y + 8, x + w - 12, y + 13, 0xFF70707E);
        }
        ctx.fill(x + 6, y + 20, x + w - 6, y + 21, 0x18FFFFFF);
        return y + 24;
    }

    private static void line(DrawContext ctx, TextRenderer tr, String id, String s, int x, int y, int sw, int sh) {
        int w = tr.getWidth(s) + 10;
        Box b = place(id, x - 3, y - 3, w, 15, sw, sh);
        begin(ctx, b);
        Gfx.pill(ctx, b.x - 1, b.y - 1, b.w + 2, b.h + 2, 0x22FFFFFF);
        Gfx.pill(ctx, b.x, b.y, b.w, b.h, 0xD2101014);
        ctx.drawTextWithShadow(tr, s, b.x + 5, b.y + 4, WHITE);
        end(ctx);
    }

    // ------------------------------------------------------ режим перетаскивания

    private static void editMode(DrawContext ctx, TextRenderer tr, MinecraftClient c, int sw, int sh, int acc) {
        long handle = c.getWindow().getHandle();
        double mx = c.mouse.getX() * sw / (double) c.getWindow().getWidth();
        double my = c.mouse.getY() * sh / (double) c.getWindow().getHeight();
        boolean down = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean rdown = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;

        for (Box b : BOXES) {
            boolean hov = mx >= b.x && mx < b.x + b.sw() && my >= b.y && my < b.y + b.sh();
            boolean sel = selected != null && selected.id.equals(b.id);
            Gfx.border(ctx, b.x - 2, b.y - 2, b.sw() + 4, b.sh() + 4, Gfx.alpha(acc, (b == dragBox || sel) ? 0xFF : (hov ? 0xC0 : 0x60)));
        }

        // подпись режима
        Gfx.pill(ctx, 8, sh - 22, 84, 16, 0xE0101014);
        ctx.drawTextWithShadow(tr, "Dragmode", 30, sh - 18, WHITE);
        Gfx.circle(ctx, 18, sh - 14, 3, acc);
        String hint = "Тащи карточки мышкой  •  ПКМ — сбросить";
        int hw = tr.getWidth(hint);
        ctx.drawTextWithShadow(tr, hint, sw / 2 - hw / 2, sh - 44, 0xFF9A9AAA);

        // панель масштаба для выбранного элемента
        int panelX = sw - 178, panelY = sh / 2 - 40;
        boolean overPanel = false;
        if (selected != null) {
            panel(ctx, panelX, panelY, 166, 92);
            ctx.drawTextWithShadow(tr, "Масштаб", panelX + 10, panelY + 8, WHITE);
            ctx.drawTextWithShadow(tr, "Выбери размер элемента", panelX + 10, panelY + 20, 0xFF70707E);
            int cur = Config.POS.getOrDefault(selected.id + ".s", 1);
            for (int i = 0; i < 3; i++) {
                int by = panelY + 34 + i * 18;
                boolean hov = mx >= panelX + 8 && mx < panelX + 158 && my >= by && my < by + 16;
                overPanel |= hov;
                Gfx.round(ctx, panelX + 8, by, 150, 16, i == cur ? acc : (hov ? 0xFF22222A : 0xFF16161C));
                ctx.drawTextWithShadow(tr, SCALE_NAMES[i], panelX + 14, by + 4, i == cur ? 0xFF000000 : 0xFFD0D0DC);
                if (hov && down && !prevDown) {
                    Config.POS.put(selected.id + ".s", i);
                    Config.save();
                }
            }
            overPanel |= mx >= panelX && mx < panelX + 166 && my >= panelY && my < panelY + 92;
        }

        if (down && !prevDown && !overPanel) {
            dragBox = null;
            for (int i = BOXES.size() - 1; i >= 0; i--) {
                Box b = BOXES.get(i);
                if (mx >= b.x && mx < b.x + b.sw() && my >= b.y && my < b.y + b.sh()) {
                    dragBox = b;
                    selected = b;
                    grabX = (int) mx - b.x;
                    grabY = (int) my - b.y;
                    break;
                }
            }
        }
        if (down && dragBox != null) {
            int nx = Math.max(0, Math.min(sw - dragBox.sw(), (int) mx - grabX));
            int ny = Math.max(0, Math.min(sh - dragBox.sh(), (int) my - grabY));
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
                if (mx >= b.x && mx < b.x + b.sw() && my >= b.y && my < b.y + b.sh()) {
                    Config.POS.remove(b.id + ".x");
                    Config.POS.remove(b.id + ".y");
                    Config.POS.remove(b.id + ".s");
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

        if (Config.on("Atmosphere") && Config.val("Atmosphere", "Режим") <= 1 && Config.flag("Atmosphere", "Иней по краям")) {
            Overlay.frost(ctx, sw, sh);
        }
        if (Config.on("Hurt Flash") && p.hurtTime > 0) {
            int a = Math.min(120, p.hurtTime * Config.val("Hurt Flash", "Сила"));
            int rgb = switch (Config.opt("Hurt Flash", "Цвет")) {
                case "Белый" -> 0xFFFFFF;
                case "Тема" -> acc & 0xFFFFFF;
                default -> 0xFF2020;
            };
            ctx.fill(0, 0, sw, sh, Gfx.alpha(rgb, a));
        }
        if (Config.on("Low HP Alert") && p.getHealth() <= Config.val("Low HP Alert", "Порог HP") && p.getHealth() > 0) {
            int a = (int) (40 + 30 * Math.sin(now / 180.0));
            int e = sh / 5;
            ctx.fillGradient(0, 0, sw, e, Gfx.alpha(0xFF0000, a), Gfx.alpha(0xFF0000, 0));
            ctx.fillGradient(0, sh - e, sw, sh, Gfx.alpha(0xFF0000, 0), Gfx.alpha(0xFF0000, a));
        }

        if (Config.on("Breadcrumbs")) Overlay.breadcrumbs(ctx, c, p, sw, sh, now);
        if (Config.on("Trajectories")) Overlay.trajectories(ctx, tr, c, p, sw, sh, acc);
        if (Config.on("Markers")) Overlay.markers(ctx, tr, c, p, sw, sh);
        if (Config.on("Hit Marker")) hitMarker(ctx, m, sw, sh, now, acc);

        int y = 6;
        if (Config.on("Watermark")) y = watermark(ctx, tr, c, p, acc, sw, sh) + 8;

        boolean hideCoords = Config.on("Streamer Mode") && Config.flag("Streamer Mode", "Скрыть координаты");
        if (Config.on("Coordinates")) {
            String s = hideCoords ? "XYZ: скрыто" : String.format("XYZ: %.1f %.1f %.1f", p.getX(), p.getY(), p.getZ());
            line(ctx, tr, "coords", s, 6, y, sw, sh);
            y += 18;
            if (Config.flag("Coordinates", "Биом")) {
                String biome = c.world.getBiome(p.getBlockPos()).getKey().map(k -> k.getValue().getPath()).orElse("?");
                line(ctx, tr, "biome", "Биом: " + biome, 6, y, sw, sh);
                y += 18;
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
                y += 18;
            }
        }
        if (Config.on("CPS Counter")) {
            line(ctx, tr, "cps", "CPS: " + m.leftClicks.size() + " | " + m.rightClicks.size(), 6, y, sw, sh);
            y += 18;
        }
        if (Config.on("Combo Counter") && m.combo > 0) {
            line(ctx, tr, "combo", "Комбо: " + m.combo, 6, y, sw, sh);
            y += 18;
        }
        if (Config.on("Reach Display") && m.lastReach > 0 && now - m.lastHitTime < 5000) {
            line(ctx, tr, "reach", String.format("Дистанция удара: %.2f", m.lastReach), 6, y, sw, sh);
            y += 18;
        }
        if (Config.on("Kill Counter")) {
            line(ctx, tr, "kills", "Убийств: " + m.kills, 6, y, sw, sh);
            y += 18;
        }
        if (Config.on("Health HUD")) {
            line(ctx, tr, "health", String.format("HP: %.1f   Еда: %d", p.getHealth(), p.getHungerManager().getFoodLevel()), 6, y, sw, sh);
            y += 18;
        }
        if (Config.on("Saturation HUD")) {
            line(ctx, tr, "saturation", String.format("Насыщение: %.1f", p.getHungerManager().getSaturationLevel()), 6, y, sw, sh);
            y += 18;
        }
        if (Config.on("Speedometer")) {
            Vec3d v = p.getVelocity();
            double bps = Math.sqrt(v.x * v.x + v.z * v.z) * 20.0;
            String s = Config.val("Speedometer", "Единицы") == 0 ? String.format("Скорость: %.1f б/с", bps) : String.format("Скорость: %.1f км/ч", bps * 3.6);
            line(ctx, tr, "speed", s, 6, y, sw, sh);
            y += 18;
        }
        if (Config.on("Server Info") && c.getNetworkHandler() != null) {
            line(ctx, tr, "serverinfo", "Онлайн: " + c.getNetworkHandler().getPlayerList().size(), 6, y, sw, sh);
            y += 18;
        }
        if (Config.on("System Info")) {
            Runtime rt = Runtime.getRuntime();
            long used = (rt.totalMemory() - rt.freeMemory()) / 1048576L;
            long max = rt.maxMemory() / 1048576L;
            line(ctx, tr, "sysinfo", "RAM: " + used + " / " + max + " МБ", 6, y, sw, sh);
            y += 18;
        }

        if (Config.on("Keystrokes")) keystrokes(ctx, tr, m, sw, sh, acc);
        if (Config.on("Potion HUD")) potions(ctx, tr, p, sw, sh, acc);
        if (Config.on("Armor HUD")) armor(ctx, tr, p, sw, sh, acc);
        if (Config.on("Item Counter")) itemCounter(ctx, tr, p, sw, sh);
        if (Config.on("Cooldowns HUD")) cooldowns(ctx, tr, p, sw, sh, acc);
        if (Config.on("Hotkeys HUD")) hotkeys(ctx, tr, m, sw, sh, acc);
        if (Config.on("Inventory HUD")) inventory(ctx, tr, p, sw, sh, acc);
        if (Config.on("FPS Graph")) fpsGraph(ctx, tr, c, sw, sh, acc, now);
        if (Config.on("Modules List")) modulesList(ctx, tr, sw, sh, acc);
        if (Config.on("Target HUD")) targetHud(ctx, tr, m, sw, sh, now, acc);
        if (Config.on("Durability Alert")) durabilityAlert(ctx, tr, p, sw, sh);
        trapTimer(ctx, tr, sw, sh, now, acc);
        damagePopups(ctx, tr, m, sw, sh, now, acc);

        if (c.currentScreen instanceof ChatScreen) {
            editMode(ctx, tr, c, sw, sh, acc);
        } else {
            dragBox = null;
            selected = null;
            prevDown = false;
            prevRight = false;
        }
    }

    // ----------------------------------------------------------- ватермарк

    private static int watermark(DrawContext ctx, TextRenderer tr, MinecraftClient c, ClientPlayerEntity p, int acc, int sw, int sh) {
        boolean small = Config.val("Watermark", "Размер") == 0;
        List<String> segs = new ArrayList<>();
        String nick = Rw.displayNick(p.getName().getString());
        if (Config.flag("Watermark", "Название")) segs.add("xVisuals");
        if (Config.flag("Watermark", "Ник")) segs.add(nick);
        if (Config.flag("Watermark", "FPS")) segs.add(c.getCurrentFps() + " FPS");
        if (Config.flag("Watermark", "Пинг")) {
            PlayerListEntry e = c.getNetworkHandler() != null ? c.getNetworkHandler().getPlayerListEntry(p.getUuid()) : null;
            segs.add((e != null ? e.getLatency() : 0) + " ms");
        }
        if (Config.flag("Watermark", "Время")) segs.add(LocalTime.now().format(TIME_FMT));
        boolean hideServer = Config.on("Streamer Mode") && Config.flag("Streamer Mode", "Скрыть сервер");
        if (Config.flag("Watermark", "Сервер") && !hideServer && c.getCurrentServerEntry() != null) {
            segs.add(c.getCurrentServerEntry().address);
        }

        int h = small ? 18 : 24;
        int logo = small ? 14 : 20;
        int w = h + 4;
        for (String s : segs) w += tr.getWidth(s) + 14;
        w += 4;

        Box b = place("watermark", 6, 6, w, h, sw, sh);
        begin(ctx, b);
        Gfx.pill(ctx, b.x - 1, b.y - 1, b.w + 2, b.h + 2, 0x26FFFFFF);
        Gfx.pill(ctx, b.x, b.y, b.w, b.h, 0xD8101014);
        Gfx.logo(ctx, b.x + (h - logo) / 2 + 1, b.y + (h - logo) / 2, logo);
        int ty = b.y + (h - 8) / 2;
        int cx = b.x + h + 4;
        for (int i = 0; i < segs.size(); i++) {
            String s = segs.get(i);
            ctx.drawTextWithShadow(tr, s, cx, ty, i == 0 && Config.flag("Watermark", "Название") ? 0xFFFFFFFF : 0xFFE4E0F5);
            cx += tr.getWidth(s);
            if (i < segs.size() - 1) {
                Gfx.circle(ctx, cx + 6, b.y + h / 2, 1, 0xFF6C6C7C);
                cx += 12;
            }
        }
        end(ctx);
        return b.y + b.sh();
    }

    // ------------------------------------------------------------- компас

    private static void compass(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p, int sw, int sh, int acc) {
        int half = 80;
        Box b = place("compass", sw / 2 - half - 8, 6, half * 2 + 16, 30, sw, sh);
        begin(ctx, b);
        int cx = b.x + b.w / 2;
        Gfx.pill(ctx, b.x - 1, b.y - 1, b.w + 2, 18, 0x22FFFFFF);
        Gfx.pill(ctx, b.x, b.y, b.w, 16, 0xD2101014);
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
        end(ctx);
    }

    // ---------------------------------------------------------- кейстроки

    private static void key(DrawContext ctx, TextRenderer tr, String id, String label, int x, int y, int w, int h, boolean pressed, int acc) {
        float p = Anim.value("key." + id, pressed, 0.09);
        int inset = p > 0.5f ? 1 : 0;

        if (p > 0.03f) Gfx.round(ctx, x - 2, y - 2, w + 4, h + 4, Gfx.alpha(acc, (int) (p * 0x50)));
        long since = Anim.since("key." + id);
        if (since < 300) {
            float f = since / 300f;
            int r = (int) (f * 6);
            Gfx.border(ctx, x - r, y - r, w + 2 * r, h + 2 * r, Gfx.alpha(acc, (int) (0x90 * (1 - f))));
        }
        int bg = Gfx.lerpColor(0x15151B, acc & 0xFFFFFF, p * 0.9f);
        Gfx.round(ctx, x + inset, y + inset, w - 2 * inset, h - 2 * inset, Gfx.alpha(bg, (int) (0xB4 + p * 0x4A)));
        int tc = Gfx.lerpColor(0xCFCFDC, 0xFFFFFF, p);
        int col = 0xFF000000 | tc;
        if (label.indexOf('\n') >= 0) {
            String[] parts = label.split("\n", 2);
            scaledText(ctx, tr, parts[0], x + w / 2f, y + 2f + inset, 0.75f, col);
            scaledText(ctx, tr, parts[1], x + w / 2f, y + 8.5f + inset, 0.7f, Gfx.alpha(Gfx.lerpColor(0x9A9AAA, 0xFFFFFF, p), 0xFF));
        } else {
            ctx.drawTextWithShadow(tr, label, x + (w - tr.getWidth(label)) / 2, y + (h - 8) / 2 + inset, col);
        }
    }

    private static void scaledText(DrawContext ctx, TextRenderer tr, String s, float cx, float y, float sc, int color) {
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(cx - tr.getWidth(s) * sc / 2f, y);
        ctx.getMatrices().scale(sc, sc);
        ctx.drawTextWithShadow(tr, s, 0, 0, color);
        ctx.getMatrices().popMatrix();
    }

    private static void keystrokes(DrawContext ctx, TextRenderer tr, XBanVisuals m, int sw, int sh, int acc) {
        MinecraftClient c = MinecraftClient.getInstance();
        int k = Config.val("Keystrokes", "Размер") == 0 ? 15 : 19;
        int g = 2;
        int width = 3 * k + 2 * g;
        boolean mouse = Config.flag("Keystrokes", "Мышь");
        boolean space = Config.flag("Keystrokes", "Пробел");
        int totalH = 2 * k + g + (mouse ? k + g : 0) + (space ? 9 + g : 0);
        Box b = place("keys", 8, sh / 2 - totalH / 2, width, totalH, sw, sh);
        begin(ctx, b);
        int x0 = b.x, y0 = b.y;

        key(ctx, tr, "W", "W", x0 + k + g, y0, k, k, c.options.forwardKey.isPressed(), acc);
        key(ctx, tr, "A", "A", x0, y0 + k + g, k, k, c.options.leftKey.isPressed(), acc);
        key(ctx, tr, "S", "S", x0 + k + g, y0 + k + g, k, k, c.options.backKey.isPressed(), acc);
        key(ctx, tr, "D", "D", x0 + 2 * (k + g), y0 + k + g, k, k, c.options.rightKey.isPressed(), acc);

        int y1 = y0 + 2 * (k + g);
        if (mouse) {
            int bw = (width - g) / 2;
            key(ctx, tr, "L", "ЛКМ\n" + m.leftClicks.size(), x0, y1, bw, k, c.options.attackKey.isPressed(), acc);
            key(ctx, tr, "R", "ПКМ\n" + m.rightClicks.size(), x0 + bw + g, y1, bw, k, c.options.useKey.isPressed(), acc);
            y1 += k + g;
        }
        if (space) {
            float p = Anim.value("key.SPACE", c.options.jumpKey.isPressed(), 0.09);
            if (p > 0.03f) Gfx.round(ctx, x0 - 2, y1 - 2, width + 4, 13, Gfx.alpha(acc, (int) (p * 0x50)));
            Gfx.round(ctx, x0, y1, width, 9, 0xB415151B);
            int fw = (int) (width * p);
            if (fw > 4) Gfx.round(ctx, x0 + (width - fw) / 2, y1, fw, 9, Gfx.alpha(acc, 0xE0));
            ctx.fill(x0 + width / 2 - 8, y1 + 4, x0 + width / 2 + 8, y1 + 5, Gfx.alpha(0xFFFFFF, (int) (0x90 + p * 0x6F)));
        }
        end(ctx);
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
        int rowH = 18;
        int w = 130;
        String[] names = new String[list.size()];
        String[] times = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            StatusEffectInstance inst = list.get(i);
            int amp = Math.max(0, Math.min(ROMAN.length - 1, inst.getAmplifier()));
            names[i] = inst.getEffectType().value().getName().getString() + " " + ROMAN[amp];
            times[i] = fmtTime(inst.getDuration());
            w = Math.max(w, 28 + tr.getWidth(names[i]) + 18 + tr.getWidth(times[i]) + 10);
        }
        int h = 28 + list.size() * rowH + 2;
        Box b = place("potions", sw - w - 8, 8, w, h, sw, sh);
        begin(ctx, b);
        int ry = card(ctx, tr, b.x, b.y, b.w, b.h, "Эффекты", acc);
        for (int i = 0; i < list.size(); i++) {
            StatusEffectInstance inst = list.get(i);
            int col = 0xFF000000 | inst.getEffectType().value().getColor();
            Gfx.round(ctx, b.x + 7, ry + 1, 11, 11, col);
            ctx.fill(b.x + 9, ry + 3, b.x + 16, ry + 4, 0x55FFFFFF);
            ctx.drawTextWithShadow(tr, names[i], b.x + 24, ry + 3, 0xFFE4E0F5);
            boolean low = inst.getDuration() < 200;
            String tm = times[i];
            Gfx.round(ctx, b.x + b.w - 12 - tr.getWidth(tm) - 2, ry, tr.getWidth(tm) + 8, 13, 0xFF1A1A22);
            ctx.drawTextWithShadow(tr, tm, b.x + b.w - 8 - tr.getWidth(tm) - 2, ry + 3, low ? 0xFFFF6A6A : GRAY);
            ry += rowH;
        }
        end(ctx);
    }

    // ----------------------------------------------------- броня / предметы

    private static void armor(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p, int sw, int sh, int acc) {
        boolean pct = Config.val("Armor HUD", "Показ") == 1;
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int count = 0;
        for (EquipmentSlot s : slots) if (!p.getEquippedStack(s).isEmpty()) count++;
        if (count == 0) return;
        int w = 128;
        int h = 28 + count * 19;
        Box b = place("armor", sw - w - 8, sh / 2 - h / 2, w, h, sw, sh);
        begin(ctx, b);
        int ry = card(ctx, tr, b.x, b.y, b.w, b.h, "Броня", acc);
        for (EquipmentSlot slot : slots) {
            ItemStack st = p.getEquippedStack(slot);
            if (st.isEmpty()) continue;
            ctx.drawItem(st, b.x + 6, ry);
            if (st.getMaxDamage() > 0) {
                int left = st.getMaxDamage() - st.getDamage();
                double f = (double) left / st.getMaxDamage();
                String s = pct ? (int) (100.0 * f) + "%" : String.valueOf(left);
                ctx.drawTextWithShadow(tr, s, b.x + b.w - 8 - tr.getWidth(s), ry + 4, WHITE);
                int bw = b.w - 30 - tr.getWidth(s) - 14;
                Gfx.pill(ctx, b.x + 26, ry + 6, bw, 4, 0xFF2A2A34);
                Gfx.pill(ctx, b.x + 26, ry + 6, Math.max(4, (int) (bw * f)), 4, Gfx.lerpColor(0xFF4C4C, 0x4CD964, f) | 0xFF000000);
            }
            ry += 19;
        }
        end(ctx);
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
        int w = tr.getWidth(s) + 32;
        Box b = place("items", sw - w - 8, sh - 34, w, 20, sw, sh);
        begin(ctx, b);
        Gfx.pill(ctx, b.x - 1, b.y - 1, b.w + 2, b.h + 2, 0x22FFFFFF);
        Gfx.pill(ctx, b.x, b.y, b.w, b.h, 0xD2101014);
        ctx.drawItem(new ItemStack(item), b.x + 5, b.y + 2);
        ctx.drawTextWithShadow(tr, s, b.x + 25, b.y + 6, WHITE);
        end(ctx);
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
        boolean edit = MinecraftClient.getInstance().currentScreen instanceof ChatScreen;
        if (list.isEmpty() && !edit) return;
        int w = 140;
        int rows = Math.max(1, list.size());
        int h = 28 + rows * 20;
        Box b = place("cooldowns", 8, 150, w, h, sw, sh);
        begin(ctx, b);
        int ry = card(ctx, tr, b.x, b.y, b.w, b.h, "Кулдауны", acc);
        if (list.isEmpty()) {
            ctx.drawTextWithShadow(tr, "Нет активных", b.x + 8, ry + 4, 0xFF70707E);
        }
        for (int i = 0; i < list.size(); i++) {
            ctx.drawItem(list.get(i), b.x + 5, ry);
            String name = tr.trimToWidth(list.get(i).getName().getString(), 62);
            ctx.drawTextWithShadow(tr, name, b.x + 25, ry + 1, WHITE);
            ctx.fill(b.x + 25, ry + 12, b.x + b.w - 38, ry + 14, 0xFF2A2A34);
            ctx.fill(b.x + 25, ry + 12, b.x + 25 + (int) ((b.w - 63) * progs.get(i)), ry + 14, acc);
            String pct = (int) (progs.get(i) * 100) + "%";
            ctx.drawTextWithShadow(tr, pct, b.x + b.w - 8 - tr.getWidth(pct), ry + 5, GRAY);
            ry += 20;
        }
        end(ctx);
    }

    private static void hotkeys(DrawContext ctx, TextRenderer tr, XBanVisuals m, int sw, int sh, int acc) {
        String[][] rows = new String[6][];
        int n = 0;
        n = addKey(rows, n, "Меню xVisuals", m.menuKey);
        n = addKey(rows, n, "Зум", m.zoomKey);
        if (Config.on("Quick Commands")) {
            for (int i = 0; i < 3; i++) n = addKey(rows, n, "Команда " + (i + 1), m.quickKeys[i]);
        }
        int w = 132;
        int h = 28 + n * 15;
        Box b = place("hotkeys", 8, 70, w, h, sw, sh);
        begin(ctx, b);
        int ry = card(ctx, tr, b.x, b.y, b.w, b.h, "Клавиши", acc);
        for (int i = 0; i < n; i++) {
            ctx.drawTextWithShadow(tr, rows[i][0], b.x + 8, ry + 2, 0xFFE4E0F5);
            String k = rows[i][1];
            int kw = tr.getWidth(k) + 8;
            Gfx.round(ctx, b.x + b.w - 8 - kw, ry, kw, 12, 0xFF1A1A22);
            ctx.drawTextWithShadow(tr, k, b.x + b.w - 4 - kw, ry + 2, GRAY);
            ry += 15;
        }
        end(ctx);
    }

    private static int addKey(String[][] rows, int n, String label, KeyBinding kb) {
        if (kb == null || n >= rows.length) return n;
        rows[n] = new String[]{label, kb.getBoundKeyLocalizedText().getString()};
        return n + 1;
    }

    private static void inventory(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p, int sw, int sh, int acc) {
        int w = 9 * 18 + 8, h = 3 * 18 + 8;
        Box b = place("inventory", sw / 2 - w / 2, sh - h - 74, w, h, sw, sh);
        begin(ctx, b);
        panel(ctx, b.x, b.y, b.w, b.h);
        PlayerInventory inv = p.getInventory();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                ItemStack st = inv.getStack(9 + row * 9 + col);
                if (st.isEmpty()) continue;
                int x = b.x + 4 + col * 18, y = b.y + 4 + row * 18;
                ctx.drawItem(st, x, y);
                if (st.getCount() > 1) {
                    String n = String.valueOf(st.getCount());
                    ctx.drawTextWithShadow(tr, n, x + 17 - tr.getWidth(n), y + 9, WHITE);
                }
            }
        }
        end(ctx);
    }

    private static void fpsGraph(DrawContext ctx, TextRenderer tr, MinecraftClient c, int sw, int sh, int acc, long now) {
        int n = Config.val("FPS Graph", "Ширина") / 2;
        if (now - lastSample > 100) {
            lastSample = now;
            FPS_SAMPLES.addLast(c.getCurrentFps());
            while (FPS_SAMPLES.size() > n) FPS_SAMPLES.pollFirst();
        }
        int w = n * 2 + 12;
        int h = 56;
        Box b = place("fpsgraph", sw - w - 8, sh - h - 150, w, h, sw, sh);
        begin(ctx, b);
        int ry = card(ctx, tr, b.x, b.y, b.w, b.h, "FPS " + c.getCurrentFps(), acc);
        int max = 60;
        for (int v : FPS_SAMPLES) max = Math.max(max, v);
        int i = 0;
        int gh = b.y + b.h - 6 - ry;
        for (int v : FPS_SAMPLES) {
            int bh = Math.max(1, (int) (gh * (v / (double) max)));
            ctx.fill(b.x + 6 + i * 2, b.y + b.h - 6 - bh, b.x + 8 + i * 2, b.y + b.h - 6, Gfx.alpha(acc, 0xB0));
            i++;
        }
        end(ctx);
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
        begin(ctx, b);
        int y = b.y + 2;
        for (String s : on) {
            ctx.fill(b.x + b.w - 2, y, b.x + b.w, y + 11, acc);
            ctx.drawTextWithShadow(tr, s, b.x + b.w - 6 - tr.getWidth(s), y + 2, WHITE);
            y += 12;
        }
        end(ctx);
    }

    // --------------------------------------------------- цель / урон / ловушка

    private static void targetHud(DrawContext ctx, TextRenderer tr, XBanVisuals m, int sw, int sh, long now, int acc) {
        if (m.lastTarget == null || now - m.lastTargetTime >= 4000 || !m.lastTarget.isAlive()) return;
        String name = m.lastTarget.getName().getString();
        float hp = m.lastTarget.getHealth();
        float max = Math.max(1f, m.lastTarget.getMaxHealth());
        int w = 140, h = 40;
        Box b = place("target", sw / 2 + 14, sh / 2 + 14, w, h, sw, sh);
        begin(ctx, b);
        panel(ctx, b.x, b.y, b.w, b.h);
        Gfx.round(ctx, b.x + 6, b.y + 6, 20, 20, Gfx.alpha(acc, 0xB0));
        String first = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
        ctx.drawTextWithShadow(tr, first, b.x + 16 - tr.getWidth(first) / 2, b.y + 12, WHITE);
        ctx.drawTextWithShadow(tr, tr.trimToWidth(name, w - 40), b.x + 32, b.y + 7, WHITE);
        ctx.drawTextWithShadow(tr, "HP • " + (int) Math.ceil(hp), b.x + 32, b.y + 17, 0xFF8A8A9A);
        Gfx.pill(ctx, b.x + 6, b.y + 30, b.w - 12, 5, 0xFF22222A);
        Gfx.pill(ctx, b.x + 6, b.y + 30, Math.max(5, (int) ((b.w - 12) * Math.min(1f, hp / max))), 5, 0xFF4CD964);
        end(ctx);
    }

    private static void trapTimer(DrawContext ctx, TextRenderer tr, int sw, int sh, long now, int acc) {
        if (!Config.on("RW Helper") || !Config.flag("RW Helper", "Таймер ловушки")) return;
        if (Rw.trapEnd <= now) return;
        String s = String.format("Ловушка: %.1f c", (Rw.trapEnd - now) / 1000.0);
        int w = tr.getWidth(s) + 18;
        Box b = place("trap", sw / 2 - w / 2, sh / 2 + 44, w, 18, sw, sh);
        begin(ctx, b);
        Gfx.pill(ctx, b.x - 1, b.y - 1, b.w + 2, b.h + 2, Gfx.alpha(acc, 0x60));
        Gfx.pill(ctx, b.x, b.y, b.w, b.h, 0xE0101014);
        ctx.drawTextWithShadow(tr, s, b.x + 9, b.y + 5, WHITE);
        end(ctx);
    }

    private static void durabilityAlert(DrawContext ctx, TextRenderer tr, ClientPlayerEntity p, int sw, int sh) {
        double thr = switch (Config.val("Durability Alert", "Порог")) {
            case 0 -> 0.10;
            case 2 -> 0.30;
            default -> 0.20;
        };
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
        for (EquipmentSlot s : slots) {
            ItemStack st = p.getEquippedStack(s);
            if (st.isEmpty() || st.getMaxDamage() <= 0) continue;
            double f = (double) (st.getMaxDamage() - st.getDamage()) / st.getMaxDamage();
            if (f < thr) {
                String msg = "Прочность: " + st.getName().getString() + " " + (int) (f * 100) + "%";
                int w = tr.getWidth(msg) + 18;
                int y = sh / 2 + 72;
                Gfx.pill(ctx, sw / 2 - w / 2, y, w, 16, 0xD0401014);
                ctx.drawTextWithShadow(tr, msg, sw / 2 - w / 2 + 9, y + 4, 0xFFFF8A8A);
                return;
            }
        }
    }

    private static void hitMarker(DrawContext ctx, XBanVisuals m, int sw, int sh, long now, int acc) {
        long age = now - m.lastHitTime;
        if (m.lastHitTime == 0 || age > 320) return;
        float f = age / 320f;
        int a = (int) (255 * (1 - f));
        int col = Gfx.alpha(Gfx.colorByName(Config.opt("Hit Marker", "Цвет"), (int) (now / 6)), a);
        int cx = sw / 2, cy = sh / 2;
        int in = 3 + (int) (f * 3), out = in + 5;
        switch (Config.val("Hit Marker", "Стиль")) {
            case 1 -> {
                int r = 6 + (int) (f * 8);
                for (int i = 0; i < 24; i++) {
                    double ang = Math.PI * 2 * i / 24;
                    ctx.fill(cx + (int) Math.round(Math.cos(ang) * r), cy + (int) Math.round(Math.sin(ang) * r),
                            cx + (int) Math.round(Math.cos(ang) * r) + 1, cy + (int) Math.round(Math.sin(ang) * r) + 1, col);
                }
            }
            case 2 -> {
                int d = in + 3;
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) ctx.fill(cx + sx * d, cy + sy * d, cx + sx * d + 2, cy + sy * d + 2, col);
                }
            }
            default -> {
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) {
                        Gfx.line(ctx, cx + sx * in, cy + sy * in, cx + sx * out, cy + sy * out, col);
                    }
                }
            }
        }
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
