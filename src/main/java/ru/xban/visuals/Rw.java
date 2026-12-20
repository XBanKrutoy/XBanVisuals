package ru.xban.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** Функции для ReallyWorld: джойнер, помощник, авто-команды, режим стримера. */
final class Rw {
    static long trapEnd = 0;
    static String realNick = "";

    // RW Joiner
    private static int joinTicks = 0;      // сколько ещё тиков следим за заходом
    private static int nextCheck = 0;
    private static int attempts = 0;
    private static long lastSent = 0;
    private static boolean joinerWasOn = false;
    private static boolean manual = false;

    private static int closeMenuTicks = 0;
    private static long nextFix = 0, nextCustom = 0;

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final Pattern LINK = Pattern.compile(
            "(https?://|www\\.|[a-z0-9-]+\\.(ru|com|net|org|me|su|gg|io|xyz|club|fun|pro|world)\\b)");

    private Rw() {
    }

    static boolean onRw(MinecraftClient c) {
        return c.getCurrentServerEntry() != null && c.getCurrentServerEntry().address != null
                && c.getCurrentServerEntry().address.toLowerCase(Locale.ROOT).contains("reallyworld");
    }

    static String displayNick(String real) {
        if (Config.on("Streamer Mode")) {
            String n = Config.text("Streamer Mode", "Ник");
            if (!n.isBlank()) return n;
        }
        return real;
    }

    static String sidebarTitle(MinecraftClient c) {
        if (c.world == null) return "";
        try {
            ScoreboardObjective obj = c.world.getScoreboard().getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
            return obj == null ? "" : obj.getDisplayName().getString();
        } catch (Exception e) {
            return "";
        }
    }

    private static boolean titleIsGrief(String title) {
        String t = title.toUpperCase(Locale.ROOT);
        return t.contains("ГРИФ") || t.contains("GRIEF");
    }

    private static void say(MinecraftClient c, String msg) {
        if (c.player != null && Config.flag("RW Joiner", "Сообщения")) {
            c.player.sendMessage(Text.literal("§d[xVisuals] §fRW Joiner: " + msg), false);
        }
    }

    // ------------------------------------------------------------ RW Joiner

    private static boolean joinerApplicable(MinecraftClient c) {
        return !Config.flag("RW Joiner", "Только ReallyWorld") || onRw(c);
    }

    private static List<String> commandVariants() {
        List<String> v = new ArrayList<>();
        String custom = Config.text("RW Joiner", "Команда").trim();
        if (!custom.isEmpty()) v.add(custom);
        if (Config.flag("RW Joiner", "Автоподбор команды") || custom.isEmpty()) {
            for (String s : new String[]{"grief {n}", "server grief{n}", "gr {n}", "g {n}", "join grief{n}"}) {
                if (!v.contains(s)) v.add(s);
            }
        }
        return v;
    }

    private static String commandFor(int attempt) {
        List<String> v = commandVariants();
        String tpl = v.get(attempt % v.size());
        return tpl.replace("{n}", String.valueOf(Config.val("RW Joiner", "Гриф")));
    }

    /** Запускает слежение за заходом на гриф (после входа/выброса в хаб, при включении функции или по команде). */
    static void joinNow(MinecraftClient c, boolean immediately) {
        manual = !Config.on("RW Joiner");
        joinTicks = 900;
        attempts = 0;
        lastSent = 0;
        nextCheck = immediately ? 0 : Math.max(1, Config.val("RW Joiner", "Задержка (сек)")) * 20;
    }

    static void onJoin(MinecraftClient c) {
        if (c.player != null) realNick = c.player.getName().getString();
        closeMenuTicks = 100;
        if (Config.on("RW Joiner") && joinerApplicable(c)) joinNow(c, false);
    }

    private static void evaluateJoin(MinecraftClient c) {
        String title = sidebarTitle(c);
        long now = System.currentTimeMillis();
        if (titleIsGrief(title)) {
            if (attempts > 0) say(c, "вы на гриферском сервере ✓");
            joinTicks = 0;
            attempts = 0;
            return;
        }
        if (title.isEmpty() && attempts >= 1 && now - lastSent > 8000) {
            joinTicks = 0; // табло скрыто — считаем, что зашли
            return;
        }
        if (now - lastSent < 3500) {
            nextCheck = 20;
            return;
        }
        if (attempts >= 8) {
            say(c, "не получилось зайти. Проверь команду в настройках (она сейчас: /" + commandFor(attempts - 1) + ")");
            joinTicks = 0;
            return;
        }
        String cmd = commandFor(attempts);
        say(c, "пробую /" + cmd);
        sendCommand(c, cmd);
        attempts++;
        lastSent = now;
        nextCheck = 80;
    }

    // ---------------------------------------------------------------- тик

    static void tick(MinecraftClient c, ClientPlayerEntity p, int t) {
        if (realNick.isEmpty()) realNick = p.getName().getString();
        boolean rw = onRw(c);

        if ((Config.on("RW Joiner") || manual) && joinerApplicable(c)) {
            if (Config.on("RW Joiner") && !joinerWasOn) {
                joinerWasOn = true;
                joinNow(c, false);
            }
            if (joinTicks > 0) {
                joinTicks--;
                if (nextCheck > 0) nextCheck--;
                else evaluateJoin(c);
            } else {
                manual = false;
            }
        } else {
            joinerWasOn = false;
            joinTicks = 0;
            manual = false;
        }

        // RW Helper: закрывать меню сервера сразу после входа
        if (closeMenuTicks > 0) {
            closeMenuTicks--;
            if (rw && Config.on("RW Helper") && Config.flag("RW Helper", "Закрывать меню")) {
                if (c.currentScreen instanceof HandledScreen<?>
                        && !(c.currentScreen instanceof InventoryScreen)
                        && !(c.currentScreen instanceof CreativeInventoryScreen)) {
                    p.closeHandledScreen();
                }
            }
        }

        // Авто-команды
        long now = System.currentTimeMillis();
        if (Config.on("Auto Command")) {
            int mode = Config.val("Auto Command", "Команды");
            if (nextFix == 0) nextFix = now + Config.val("Auto Command", "Интервал /fix all (сек)") * 1000L;
            if (nextCustom == 0) nextCustom = now + Config.val("Auto Command", "Интервал своей (сек)") * 1000L;
            if ((mode == 0 || mode == 2) && now >= nextFix) {
                sendCommand(c, "fix all");
                nextFix = now + Config.val("Auto Command", "Интервал /fix all (сек)") * 1000L;
            }
            if ((mode == 1 || mode == 2) && now >= nextCustom) {
                sendCommand(c, Config.text("Auto Command", "Команда"));
                nextCustom = now + Config.val("Auto Command", "Интервал своей (сек)") * 1000L;
            }
        } else {
            nextFix = 0;
            nextCustom = 0;
        }
    }

    static void sendCommand(MinecraftClient c, String cmd) {
        if (cmd == null) return;
        cmd = cmd.trim();
        if (cmd.startsWith("/")) cmd = cmd.substring(1);
        if (cmd.isEmpty() || c.getNetworkHandler() == null) return;
        c.getNetworkHandler().sendChatCommand(cmd);
    }

    // --------------------------------------------------------------- чат

    static boolean allowChat(String msg) {
        if (!Config.on("RW Helper") || !Config.flag("RW Helper", "Фильтр слов")) return true;
        String low = msg.toLowerCase(Locale.ROOT);
        boolean blocked = false;
        if (LINK.matcher(low).find() && !low.contains("reallyworld")) blocked = true;
        String custom = Config.text("RW Helper", "Свои запрещённые слова");
        if (!blocked && !custom.isBlank()) {
            for (String w : custom.split(",")) {
                String ww = w.trim().toLowerCase(Locale.ROOT);
                if (!ww.isEmpty() && low.contains(ww)) {
                    blocked = true;
                    break;
                }
            }
        }
        if (blocked) {
            MinecraftClient c = MinecraftClient.getInstance();
            if (c.player != null) c.player.sendMessage(Text.literal("§c[xVisuals] Сообщение не отправлено: сработал фильтр слов."), false);
            return false;
        }
        return true;
    }

    private static Text replaceText(Text t, String from, String to) {
        MutableText out = Text.empty();
        t.visit((style, str) -> {
            out.append(Text.literal(str.replace(from, to)).setStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return out;
    }

    static boolean allowGame(Text msg, boolean overlay) {
        if (overlay || !Config.on("RW Helper") || !Config.flag("RW Helper", "Скрывать рекламу в чате")) return true;
        String low = msg.getString().toLowerCase(Locale.ROOT);
        return !(LINK.matcher(low).find() && !low.contains("reallyworld"));
    }

    private static Text highlight(Text t, String nick) {
        MutableText out = Text.empty();
        String low = nick.toLowerCase(Locale.ROOT);
        t.visit((style, str) -> {
            String ls = str.toLowerCase(Locale.ROOT);
            int from = 0;
            int idx;
            while ((idx = ls.indexOf(low, from)) >= 0) {
                if (idx > from) out.append(Text.literal(str.substring(from, idx)).setStyle(style));
                out.append(Text.literal(str.substring(idx, idx + nick.length())).setStyle(style.withColor(Formatting.YELLOW).withBold(true)));
                from = idx + nick.length();
            }
            if (from < str.length()) out.append(Text.literal(str.substring(from)).setStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return out;
    }

    static Text modifyMessage(Text msg, boolean overlay) {
        Text out = msg;
        String real = realNick;
        MinecraftClient c = MinecraftClient.getInstance();

        if (!overlay && !real.isEmpty() && Config.on("RW Helper") && Config.flag("RW Helper", "Звук при упоминании ника")
                && msg.getString().toLowerCase(Locale.ROOT).contains(real.toLowerCase(Locale.ROOT)) && c.player != null) {
            c.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.4f);
        }
        if (!real.isEmpty() && Config.on("Streamer Mode") && Config.flag("Streamer Mode", "Заменять в чате")) {
            String fake = Config.text("Streamer Mode", "Ник");
            if (!fake.isBlank()) out = replaceText(out, real, fake);
        }
        boolean hl = (Config.on("RW Helper") && Config.flag("RW Helper", "Подсвечивать ник в чате"))
                || (Config.on("Chat Tweaks") && Config.flag("Chat Tweaks", "Подсвечивать мой ник"));
        if (!overlay && hl && !real.isEmpty() && out.getString().toLowerCase(Locale.ROOT).contains(real.toLowerCase(Locale.ROOT))) {
            out = highlight(out, real);
        }
        if (!overlay && Config.on("Chat Tweaks") && Config.flag("Chat Tweaks", "Время в чате")) {
            out = Text.literal("[" + LocalTime.now().format(TIME) + "] ").formatted(Formatting.GRAY).append(out);
        }
        return out;
    }

    // ---------------------------------------------------------- предметы

    static boolean blockRod(MinecraftClient c) {
        if (!Config.on("RW Helper") || !Config.flag("RW Helper", "Анти-удочка на спавне") || !onRw(c)) return false;
        String title = sidebarTitle(c);
        return !title.isEmpty() && !titleIsGrief(title);
    }

    static void onUse(ItemStack st) {
        if (!Config.on("RW Helper") || !Config.flag("RW Helper", "Таймер ловушки")) return;
        String name = st.getName().getString().toLowerCase(Locale.ROOT);
        if (name.contains("трап") || name.contains("ловуш")) {
            trapEnd = System.currentTimeMillis() + Config.val("RW Helper", "Время ловушки (сек)") * 1000L;
        }
    }
}
