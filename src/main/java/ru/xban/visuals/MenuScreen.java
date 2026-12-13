package ru.xban.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public class MenuScreen extends Screen {

    private static final Map<String, String[]> TABS = new LinkedHashMap<>();
    private static final Map<String, String> DESC = new LinkedHashMap<>();

    static {
        TABS.put("Визуал", new String[]{"Target ESP", "Jump Circles", "Trails", "Hit Bubbles", "Kill Effects", "Particles", "Fireflies",
                "Atmosphere", "Weather", "Breadcrumbs", "Trajectories", "Vignette", "Fullbright", "Zoom", "Custom Hand"});
        TABS.put("HUD", new String[]{"Watermark", "Coordinates", "Direction", "Keystrokes", "Armor HUD", "Potion HUD", "Cooldowns HUD",
                "Saturation HUD", "Inventory HUD", "Item Counter", "Modules List", "Health HUD", "System Info", "Snowfall"});
        TABS.put("Бой", new String[]{"CPS Counter", "Combo Counter", "Reach Display", "Target HUD", "Damage Indicators", "Custom Crosshair"});
        TABS.put("Косметика", new String[]{"China Hat", "Wings", "Head Cosmetic", "Back Sword", "Companion", "Emotes"});
        TABS.put("Утилиты", new String[]{"Auto Command", "Markers", "Death Marker", "Chat Tweaks", "Discord RPC"});
        TABS.put("RW", new String[]{"RW Joiner", "RW Helper", "Streamer Mode"});
        TABS.put("Метки", new String[0]);

        DESC.put("Target ESP", "Подсветка текущей цели (5 режимов и более)");
        DESC.put("Jump Circles", "Эффект под ногами при прыжке");
        DESC.put("Trails", "Шлейф за тобой");
        DESC.put("Hit Bubbles", "Эффект при ударе");
        DESC.put("Kill Effects", "Эффект при убийстве");
        DESC.put("Particles", "Аура частиц вокруг игрока");
        DESC.put("Fireflies", "Светлячки вокруг");
        DESC.put("Atmosphere", "Зима, метель, сакура, магия, пыль");
        DESC.put("Weather", "Дождь и гроза только у тебя");
        DESC.put("Breadcrumbs", "Светящаяся нить твоего пути");
        DESC.put("Trajectories", "Дуга полёта перла, зелья, лука");
        DESC.put("Vignette", "Затемнение по краям экрана");
        DESC.put("Fullbright", "Яркость без факелов");
        DESC.put("Zoom", "Приближение на клавишу Z");
        DESC.put("Custom Hand", "Скорость анимации взмаха");
        DESC.put("Watermark", "Логотип, ник, пинг и FPS");
        DESC.put("Coordinates", "Координаты и биом");
        DESC.put("Direction", "Компас или сторона света");
        DESC.put("Keystrokes", "WASD, мышь и пробел");
        DESC.put("Armor HUD", "Отображение прочности брони");
        DESC.put("Potion HUD", "Активные эффекты зелий");
        DESC.put("Cooldowns HUD", "Отображение кулдауна предметов");
        DESC.put("Saturation HUD", "Уровень насыщения");
        DESC.put("Inventory HUD", "Инвентарь на экране");
        DESC.put("Item Counter", "Сколько у тебя предметов");
        DESC.put("Modules List", "Список включённых функций");
        DESC.put("Health HUD", "Здоровье и еда");
        DESC.put("System Info", "Память игры");
        DESC.put("Snowfall", "Снег на экране");
        DESC.put("CPS Counter", "Клики в секунду");
        DESC.put("Combo Counter", "Серия ударов подряд");
        DESC.put("Reach Display", "Дистанция последнего удара");
        DESC.put("Target HUD", "Ник и здоровье цели");
        DESC.put("Damage Indicators", "Цифры урона над целью");
        DESC.put("Custom Crosshair", "Свой прицел");
        DESC.put("China Hat", "Шляпа из частиц");
        DESC.put("Wings", "Крылья из частиц (18 видов)");
        DESC.put("Head Cosmetic", "Короны, колпак, нимб, рожки, тыква");
        DESC.put("Back Sword", "Меч на спине");
        DESC.put("Companion", "Летающий спутник");
        DESC.put("Emotes", "Эффекты-эмоции на клавишу B");
        DESC.put("Auto Command", "Автоотправка команд с заданным интервалом");
        DESC.put("Markers", "Показ меток на экране");
        DESC.put("Death Marker", "Метка на месте смерти");
        DESC.put("Chat Tweaks", "Время в сообщениях чата");
        DESC.put("Discord RPC", "Активность в Discord");
        DESC.put("RW Joiner", "Авто-заход на выбранный гриф из хаба");
        DESC.put("RW Helper", "Автозакрытие меню и фильтр сообщений");
        DESC.put("Streamer Mode", "Свой визуальный ник и скрытие данных");
    }

    // ---- состояние
    private static String currentTab = "Визуал";
    private static final Set<String> expanded = new HashSet<>();
    private static String searchText = "";
    private static String pendingScroll = null;

    private static String mkName = "", mkX = "", mkY = "", mkZ = "";
    private static int mkColor = 0xFF7B1D;
    private static final int[] MK_COLORS = {0xFF7B1D, 0xFF3B3B, 0x4CD964, 0x4FC3FF, 0xB06CFF, 0xFF7ACC, 0xFFFFFF, 0xFFE066};

    private static final int SIDE = 118, TOP = 34;

    private static final class Hit {
        int x, y, w, h;
        boolean content;
        Runnable click;
        Config.Def slider;
        String module;
    }

    private int px, py, pw, ph;
    private int vx, vy, vw, vh;
    private double scroll = 0;
    private int contentH = 0;
    private TextFieldWidget search;
    private final Map<String, TextFieldWidget> fields = new LinkedHashMap<>();
    private final Set<String> usedFields = new HashSet<>();
    private final List<Hit> hits = new ArrayList<>();
    private boolean prevDown, prevF;
    private Hit dragSlider;
    private String flashModule;
    private long flashUntil;

    public MenuScreen() {
        super(Text.literal("xVisuals"));
    }

    // ------------------------------------------------------------------ init

    private TextFieldWidget makeField(String key, String initial, int maxLen, Consumer<String> onChange) {
        TextFieldWidget f = new TextFieldWidget(this.textRenderer, -2000, -2000, 100, 16, Text.empty());
        f.setMaxLength(maxLen);
        f.setText(initial);
        f.setChangedListener(onChange);
        this.addDrawableChild(f);
        fields.put(key, f);
        return f;
    }

    @Override
    protected void init() {
        pw = Math.min(this.width - 16, 640);
        ph = Math.min(this.height - 12, 336);
        px = (this.width - pw) / 2;
        py = (this.height - ph) / 2;
        vx = px + SIDE + 8;
        vy = py + TOP + 2;
        vw = pw - SIDE - 16;
        vh = ph - TOP - 8;

        fields.clear();
        search = new TextFieldWidget(this.textRenderer, -2000, -2000, 130, 16, Text.literal("Поиск"));
        search.setPlaceholder(Text.literal("Поиск (Ctrl+F)"));
        search.setMaxLength(32);
        search.setText(searchText);
        search.setChangedListener(this::onSearch);
        this.addDrawableChild(search);

        for (Map.Entry<String, List<Config.Def>> e : Config.DEFS.entrySet()) {
            for (Config.Def d : e.getValue()) {
                if (!d.text) continue;
                final String key = e.getKey() + "." + d.name;
                makeField(key, Config.TEXTS.getOrDefault(key, d.defText), 64, s -> Config.TEXTS.put(key, s));
            }
        }
        makeField("mk.name", mkName, 24, s -> mkName = s);
        makeField("mk.x", mkX, 9, s -> mkX = s);
        makeField("mk.y", mkY, 9, s -> mkY = s);
        makeField("mk.z", mkZ, 9, s -> mkZ = s);
    }

    private void onSearch(String s) {
        searchText = s;
        String q = s.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return;
        for (Map.Entry<String, String[]> e : TABS.entrySet()) {
            for (String m : e.getValue()) {
                String desc = DESC.getOrDefault(m, "").toLowerCase(Locale.ROOT);
                if (m.toLowerCase(Locale.ROOT).contains(q) || desc.contains(q)) {
                    currentTab = e.getKey();
                    expanded.add(m);
                    flashModule = m;
                    flashUntil = System.currentTimeMillis() + 2500;
                    pendingScroll = m;
                    return;
                }
            }
        }
    }

    // ---------------------------------------------------------------- helpers

    private boolean visibleRect(int y, int h) {
        return y + h > vy && y < vy + vh;
    }

    private Hit hit(int x, int y, int w, int h, boolean content, Runnable click) {
        Hit ht = new Hit();
        ht.x = x;
        ht.y = y;
        ht.w = w;
        ht.h = h;
        ht.content = content;
        ht.click = click;
        hits.add(ht);
        return ht;
    }

    private void placeField(String key, int x, int y, int w, int mx, int my, float delta, DrawContext ctx) {
        TextFieldWidget f = fields.get(key);
        if (f == null) return;
        usedFields.add(key);
        if (y + 16 <= vy || y >= vy + vh) {
            f.setX(-2000);
            f.setY(-2000);
            return;
        }
        f.setX(x);
        f.setY(y);
        f.setWidth(w);
    }

    private void renderFieldsClipped(DrawContext ctx, int mx, int my, float delta) {
        ctx.enableScissor(vx, vy, vx + vw, vy + vh);
        for (String key : usedFields) {
            TextFieldWidget f = fields.get(key);
            if (f != null && f.getX() > -1000) f.render(ctx, mx, my, delta);
        }
        ctx.disableScissor();
    }

    // ------------------------------------------------------------------ render

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        hits.clear();
        usedFields.clear();
        for (TextFieldWidget f : fields.values()) {
            f.setX(-2000);
            f.setY(-2000);
        }
        search.setX(-2000);
        search.setY(-2000);

        int acc = Config.accent();
        long window = MinecraftClient.getInstance().getWindow().getHandle();

        ctx.fillGradient(0, 0, this.width, this.height, 0xC8050509, 0xD60A0A14);
        Gfx.snow(ctx, this.width, this.height, 50, 0x90, 0);

        for (int g = 3; g >= 1; g--) Gfx.round(ctx, px - g * 2, py - g * 2, pw + g * 4, ph + g * 4, Gfx.alpha(acc, 0x0C));
        Gfx.round(ctx, px - 1, py - 1, pw + 2, ph + 2, Gfx.alpha(acc, 0x70));
        Gfx.round(ctx, px, py, pw, ph, 0xFF0D0D12);

        // ---- боковая панель
        ctx.fill(px + 1, py + 1, px + SIDE, py + ph - 1, 0xFF0A0A0F);
        ctx.fill(px + SIDE, py + 1, px + SIDE + 1, py + ph - 1, 0xFF1C1C24);
        Gfx.circle(ctx, px + 24, py + 24, 15, Gfx.alpha(acc, 0x30));
        Gfx.logo(ctx, px + 10, py + 10, 28);
        ctx.drawTextWithShadow(this.textRenderer, "xVisuals", px + 44, py + 14, 0xFFFFFFFF);
        ctx.drawTextWithShadow(this.textRenderer, XBanVisuals.VERSION, px + 44, py + 25, 0xFF6C6C7C);

        int ty = py + 48;
        for (String tab : TABS.keySet()) {
            final String tb = tab;
            boolean sel = tab.equals(currentTab);
            boolean hov = Gfx.inside(mx, my, px + 8, ty, SIDE - 16, 22);
            if (sel) Gfx.pill(ctx, px + 8, ty, SIDE - 16, 22, acc);
            else if (hov) Gfx.pill(ctx, px + 8, ty, SIDE - 16, 22, 0xFF1A1A22);
            Gfx.circle(ctx, px + 20, ty + 11, 2, sel ? 0xFF000000 : 0xFF6C6C7C);
            ctx.drawTextWithShadow(this.textRenderer, tab, px + 30, ty + 7, sel ? 0xFF000000 : 0xFFC8C8D6);
            hit(px + 8, ty, SIDE - 16, 22, false, () -> {
                currentTab = tb;
                scroll = 0;
            });
            ty += 26;
        }

        // карточка игрока и цвет темы
        int uy = py + ph - 40;
        ctx.fill(px + 10, uy - 6, px + SIDE - 10, uy - 5, 0xFF1C1C24);
        Gfx.round(ctx, px + 10, uy, 26, 26, Gfx.alpha(acc, 0xB0));
        MinecraftClient mc = MinecraftClient.getInstance();
        String real = mc.player != null ? mc.player.getName().getString() : mc.getSession().getUsername();
        String nick = Rw.displayNick(real);
        String first = nick.isEmpty() ? "?" : nick.substring(0, 1).toUpperCase();
        ctx.drawTextWithShadow(this.textRenderer, first, px + 23 - this.textRenderer.getWidth(first) / 2, py + ph - 31, 0xFFFFFFFF);
        ctx.drawTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(nick, 54), px + 42, uy + 3, 0xFFFFFFFF);
        ctx.drawTextWithShadow(this.textRenderer, "User", px + 42, uy + 14, 0xFF6C6C7C);
        Gfx.circle(ctx, px + SIDE - 14, uy + 13, 5, acc);
        hit(px + SIDE - 22, uy + 5, 16, 16, false, Config::nextAccent);

        // ---- верхняя панель
        ctx.drawTextWithShadow(this.textRenderer, currentTab, px + SIDE + 14, py + 13, 0xFFFFFFFF);
        ctx.fill(px + SIDE + 1, py + TOP - 1, px + pw - 1, py + TOP, 0xFF1C1C24);
        int sx = px + pw - 36 - 134;
        search.setX(sx);
        search.setY(py + 9);
        search.setWidth(134);
        boolean xh = Gfx.inside(mx, my, px + pw - 28, py + 8, 18, 18);
        Gfx.round(ctx, px + pw - 28, py + 8, 18, 18, xh ? 0xFF3A1A22 : 0xFF16161C);
        ctx.drawTextWithShadow(this.textRenderer, "x", px + pw - 22, py + 13, xh ? 0xFFFF6A7A : 0xFFB0B0C0);
        hit(px + pw - 28, py + 8, 18, 18, false, this::close);

        // ---- содержимое
        if (currentTab.equals("Метки")) {
            renderMarkers(ctx, mx, my, delta, acc);
        } else {
            renderCards(ctx, mx, my, delta, acc);
        }

        int maxScroll = Math.max(0, contentH - vh);
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        if (maxScroll > 0) {
            int trackH = vh - 4;
            int kh = Math.max(16, trackH * vh / contentH);
            int ky = vy + 2 + (int) ((trackH - kh) * (scroll / maxScroll));
            Gfx.pill(ctx, px + pw - 7, ky, 3, kh, Gfx.alpha(acc, 0xA0));
        }

        renderFieldsClipped(ctx, mx, my, delta);
        search.render(ctx, mx, my, delta);

        // ---- ввод мышью (опрос GLFW, чтобы не зависеть от сигнатур событий)
        boolean down = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (down && !prevDown) {
            boolean inView = Gfx.inside(mx, my, vx, vy, vw, vh);
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit h = hits.get(i);
                if (!Gfx.inside(mx, my, h.x, h.y, h.w, h.h)) continue;
                if (h.content && !inView) continue;
                if (h.slider != null) {
                    dragSlider = h;
                    applySlider(h, mx);
                } else if (h.click != null) {
                    h.click.run();
                }
                break;
            }
        }
        if (down && dragSlider != null) applySlider(dragSlider, mx);
        if (!down && prevDown && dragSlider != null) {
            dragSlider = null;
            Config.save();
        }
        prevDown = down;

        boolean ctrl = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS;
        boolean f = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_F) == GLFW.GLFW_PRESS;
        if (ctrl && f && !prevF) {
            this.setFocused(search);
            search.setFocused(true);
        }
        prevF = f;
    }

    private void applySlider(Hit h, int mx) {
        Config.Def d = h.slider;
        double frac = Math.max(0.0, Math.min(1.0, (mx - h.x) / (double) h.w));
        double raw = d.min + frac * (d.max - d.min);
        int v = d.min + (int) Math.round((raw - d.min) / d.step) * d.step;
        Config.setVal(h.module, d.name, Math.max(d.min, Math.min(d.max, v)));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scroll -= verticalAmount * 22;
        return true;
    }

    // ------------------------------------------------------------ карточки

    private int defHeight(String m, Config.Def d, int w) {
        return drawDef(null, 0, 0, m, d, 0, 0, w, false);
    }

    private int cardHeight(String m, int w) {
        List<Config.Def> defs = Config.DEFS.get(m);
        if (defs == null || !expanded.contains(m)) return 38;
        int h = 46;
        for (Config.Def d : defs) h += defHeight(m, d, w - 20) + 6;
        return h + 2;
    }

    private void renderCards(DrawContext ctx, int mx, int my, float delta, int acc) {
        String[] mods = TABS.get(currentTab);
        int colW = (vw - 8) / 2;
        int[] colY = {0, 0};
        int[] cx = new int[mods.length], cyy = new int[mods.length], chh = new int[mods.length];
        for (int i = 0; i < mods.length; i++) {
            int col = colY[0] <= colY[1] ? 0 : 1;
            cx[i] = col * (colW + 8);
            cyy[i] = colY[col];
            chh[i] = cardHeight(mods[i], colW);
            colY[col] += chh[i] + 8;
        }
        contentH = Math.max(colY[0], colY[1]);

        if (pendingScroll != null) {
            for (int i = 0; i < mods.length; i++) {
                if (mods[i].equals(pendingScroll)) scroll = Math.max(0, cyy[i] - 4);
            }
            pendingScroll = null;
        }
        scroll = Math.max(0, Math.min(Math.max(0, contentH - vh), scroll));

        ctx.enableScissor(vx, vy, vx + vw, vy + vh);
        for (int i = 0; i < mods.length; i++) {
            int x = vx + cx[i];
            int y = vy + cyy[i] - (int) scroll;
            if (visibleRect(y, chh[i])) drawCard(ctx, mx, my, mods[i], x, y, colW, chh[i], acc, delta);
        }
        ctx.disableScissor();
    }

    private void drawCard(DrawContext ctx, int mx, int my, String m, int x, int y, int w, int h, int acc, float delta) {
        boolean on = Config.on(m);
        List<Config.Def> defs = Config.DEFS.get(m);
        boolean open = defs != null && expanded.contains(m);
        boolean flash = m.equals(flashModule) && System.currentTimeMillis() < flashUntil;
        boolean hov = Gfx.inside(mx, my, x, y, w, 38) && Gfx.inside(mx, my, vx, vy, vw, vh);

        int border = flash ? Gfx.alpha(acc, 0xFF) : (on ? Gfx.alpha(acc, 0x60) : 0xFF22222B);
        Gfx.round(ctx, x, y, w, h, border);
        Gfx.round(ctx, x + 1, y + 1, w - 2, h - 2, hov ? 0xFF181820 : 0xFF14141A);

        ctx.drawTextWithShadow(this.textRenderer, m, x + 10, y + 8, 0xFFFFFFFF);
        ctx.drawTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(DESC.getOrDefault(m, ""), w - 74), x + 10, y + 22, 0xFF6E6E7E);

        int tx = x + w - 54, tyy = y + 11;
        Gfx.pill(ctx, tx, tyy, 28, 14, on ? acc : 0xFF30303A);
        Gfx.circle(ctx, on ? tx + 21 : tx + 7, tyy + 7, 5, 0xFFFFFFFF);
        if (defs != null) {
            int ax = x + w - 17, ay = y + 17;
            int col = open ? 0xFFFFFFFF : 0xFF8A8A9A;
            if (open) {
                Gfx.line(ctx, ax - 4, ay + 2, ax, ay - 2, col);
                Gfx.line(ctx, ax, ay - 2, ax + 4, ay + 2, col);
            } else {
                Gfx.line(ctx, ax - 4, ay - 2, ax, ay + 2, col);
                Gfx.line(ctx, ax, ay + 2, ax + 4, ay - 2, col);
            }
        }

        // область кликов: переключатель и заголовок
        final String mod = m;
        hit(tx - 2, tyy - 2, 32, 18, true, () -> Config.MODULES.put(mod, !Config.on(mod)));
        hit(x, y, w, 38, true, () -> {
            if (Config.DEFS.get(mod) != null) {
                if (!expanded.remove(mod)) expanded.add(mod);
            } else {
                Config.MODULES.put(mod, !Config.on(mod));
            }
        });

        if (open) {
            ctx.fill(x + 10, y + 38, x + w - 10, y + 39, 0xFF22222B);
            int cy = y + 46;
            for (Config.Def d : defs) {
                cy += drawDef(ctx, mx, my, m, d, x + 10, cy, w - 20, true) + 6;
            }
        }
    }

    /** Рисует (или только измеряет) одну настройку. Возвращает высоту. */
    private int drawDef(DrawContext ctx, int mx, int my, String m, Config.Def d, int x, int y, int w, boolean draw) {
        int acc = Config.accent();
        if (d.text) {
            if (draw) {
                ctx.drawTextWithShadow(this.textRenderer, d.name, x, y, 0xFFE0E0EC);
                placeField(m + "." + d.name, x, y + 12, w, mx, my, 0f, ctx);
            }
            return 32;
        }
        if (d.numeric) {
            if (draw) {
                int v = Config.val(m, d.name);
                ctx.drawTextWithShadow(this.textRenderer, d.name, x, y, 0xFFE0E0EC);
                String vs = String.valueOf(v);
                ctx.drawTextWithShadow(this.textRenderer, vs, x + w - this.textRenderer.getWidth(vs), y, acc);
                int ty = y + 16;
                Gfx.pill(ctx, x, ty, w, 4, 0xFF2A2A34);
                double frac = (v - d.min) / (double) Math.max(1, d.max - d.min);
                int fw = Math.max(4, (int) (w * frac));
                Gfx.pill(ctx, x, ty, fw, 4, acc);
                Gfx.circle(ctx, x + Math.min(w - 3, fw), ty + 2, 4, 0xFFFFFFFF);
                if (visibleRect(y, 26)) {
                    Hit h = hit(x - 4, y + 10, w + 8, 18, true, null);
                    h.slider = d;
                    h.module = m;
                    h.x = x;
                    h.w = w;
                }
            }
            return 26;
        }
        if (d.isOnOff()) {
            if (draw) {
                boolean v = Config.flag(m, d.name);
                ctx.drawTextWithShadow(this.textRenderer, d.name, x, y + 2, 0xFFE0E0EC);
                Gfx.pill(ctx, x + w - 28, y, 28, 14, v ? acc : 0xFF30303A);
                Gfx.circle(ctx, v ? x + w - 7 : x + w - 21, y + 7, 5, 0xFFFFFFFF);
                final String mod = m;
                final Config.Def def = d;
                if (visibleRect(y, 14)) hit(x, y - 2, w, 18, true, () -> Config.change(mod, def, 1));
            }
            return 16;
        }
        // выбор из вариантов (чипы)
        boolean colorDots = d.name.startsWith("Цвет");
        int cx = x, cy = y + 14;
        if (draw) ctx.drawTextWithShadow(this.textRenderer, d.name, x, y, 0xFFE0E0EC);
        int cur = Config.val(m, d.name);
        for (int i = 0; i < d.options.length; i++) {
            String o = d.options[i];
            int cw = this.textRenderer.getWidth(o) + 12 + (colorDots ? 8 : 0);
            if (cx + cw > x + w && cx > x) {
                cx = x;
                cy += 17;
            }
            if (draw) {
                boolean sel = i == cur;
                boolean hov = Gfx.inside(mx, my, cx, cy, cw, 14);
                Gfx.round(ctx, cx, cy, cw, 14, sel ? acc : (hov ? 0xFF2A2A34 : 0xFF1E1E26));
                int tx = cx + 6;
                if (colorDots) {
                    Gfx.circle(ctx, cx + 8, cy + 7, 3, 0xFF000000 | Gfx.colorByName(o, (int) (System.currentTimeMillis() / 10)));
                    tx += 8;
                }
                ctx.drawTextWithShadow(this.textRenderer, o, tx, cy + 3, sel ? 0xFF000000 : 0xFFC8C8D6);
                final String mod = m;
                final String dn = d.name;
                final int idx = i;
                if (visibleRect(cy, 14)) hit(cx, cy, cw, 14, true, () -> Config.setVal(mod, dn, idx));
            }
            cx += cw + 4;
        }
        return (cy + 14) - y;
    }

    // --------------------------------------------------------------- метки

    private void renderMarkers(DrawContext ctx, int mx, int my, float delta, int acc) {
        int rowH = 24;
        int createH = 150;
        int listH = 24 + Config.MARKERS.size() * (rowH + 4);
        contentH = createH + 12 + listH;
        scroll = Math.max(0, Math.min(Math.max(0, contentH - vh), scroll));
        int base = vy - (int) scroll;

        ctx.enableScissor(vx, vy, vx + vw, vy + vh);

        // карточка создания
        int x = vx, y = base, w = vw;
        Gfx.round(ctx, x, y, w, createH, 0xFF22222B);
        Gfx.round(ctx, x + 1, y + 1, w - 2, createH - 2, 0xFF14141A);
        ctx.drawTextWithShadow(this.textRenderer, "Создание метки", x + 10, y + 8, 0xFFFFFFFF);
        ctx.drawTextWithShadow(this.textRenderer, "Создавайте новые метки в одно касание!", x + 10, y + 20, 0xFF6E6E7E);
        ctx.fill(x + 10, y + 32, x + w - 10, y + 33, 0xFF22222B);

        ctx.drawTextWithShadow(this.textRenderer, "Название метки", x + 10, y + 40, 0xFFE0E0EC);
        placeField("mk.name", x + 10, y + 52, w - 20, mx, my, delta, ctx);

        ctx.drawTextWithShadow(this.textRenderer, "Цвет метки", x + 10, y + 74, 0xFFE0E0EC);
        int sxx = x + 90;
        for (int c : MK_COLORS) {
            boolean sel = c == mkColor;
            if (sel) Gfx.border(ctx, sxx - 2, y + 71, 16, 16, 0xFFFFFFFF);
            Gfx.round(ctx, sxx, y + 73, 12, 12, 0xFF000000 | c);
            final int cc = c;
            if (visibleRect(y + 71, 16)) hit(sxx - 2, y + 71, 16, 16, true, () -> mkColor = cc);
            sxx += 18;
        }

        ctx.drawTextWithShadow(this.textRenderer, "Координаты", x + 10, y + 94, 0xFFE0E0EC);
        int fw = (w - 20 - 12) / 3;
        placeField("mk.x", x + 10, y + 106, fw, mx, my, delta, ctx);
        placeField("mk.y", x + 10 + fw + 6, y + 106, fw, mx, my, delta, ctx);
        placeField("mk.z", x + 10 + 2 * (fw + 6), y + 106, fw, mx, my, delta, ctx);

        int by = y + 128;
        button(ctx, mx, my, x + 10, by, 110, 16, "Моя позиция", false, acc, () -> {
            MinecraftClient c = MinecraftClient.getInstance();
            if (c.player != null) {
                mkX = String.valueOf(c.player.getBlockX());
                mkY = String.valueOf(c.player.getBlockY());
                mkZ = String.valueOf(c.player.getBlockZ());
                fields.get("mk.x").setText(mkX);
                fields.get("mk.y").setText(mkY);
                fields.get("mk.z").setText(mkZ);
            }
        });
        button(ctx, mx, my, x + 126, by, 120, 16, "Добавить метку", true, acc, () -> {
            try {
                int px2 = (int) Math.floor(Double.parseDouble(mkX.trim()));
                int py2 = (int) Math.floor(Double.parseDouble(mkY.trim()));
                int pz2 = (int) Math.floor(Double.parseDouble(mkZ.trim()));
                String nm = mkName.isBlank() ? "Метка " + (Config.MARKERS.size() + 1) : mkName.trim();
                Config.MARKERS.add(new Config.Marker(nm, px2, py2, pz2, mkColor));
                Config.save();
            } catch (NumberFormatException ignored) {
            }
        });

        // список
        int ly = y + createH + 12;
        ctx.drawTextWithShadow(this.textRenderer, "Метки (" + Config.MARKERS.size() + ")", x + 2, ly, 0xFFFFFFFF);
        ly += 16;
        MinecraftClient mc = MinecraftClient.getInstance();
        for (int i = 0; i < Config.MARKERS.size(); i++) {
            Config.Marker mk = Config.MARKERS.get(i);
            Gfx.round(ctx, x, ly, w, rowH, 0xFF22222B);
            Gfx.round(ctx, x + 1, ly + 1, w - 2, rowH - 2, 0xFF14141A);
            Gfx.circle(ctx, x + 14, ly + rowH / 2, 4, 0xFF000000 | mk.color);
            ctx.drawTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(mk.name, w / 3), x + 26, ly + 8, 0xFFFFFFFF);
            String coords = mk.x + "  " + mk.y + "  " + mk.z;
            if (mc.player != null) {
                coords += "   (" + (int) Math.sqrt(mc.player.squaredDistanceTo(mk.x + 0.5, mk.y + 0.5, mk.z + 0.5)) + " м)";
            }
            ctx.drawTextWithShadow(this.textRenderer, coords, x + w - 30 - this.textRenderer.getWidth(coords), ly + 8, 0xFF9A9AAA);
            boolean dh = Gfx.inside(mx, my, x + w - 24, ly + 4, 16, 16);
            Gfx.round(ctx, x + w - 24, ly + 4, 16, 16, dh ? 0xFF3A1A22 : 0xFF1E1E26);
            ctx.drawTextWithShadow(this.textRenderer, "x", x + w - 19, ly + 8, dh ? 0xFFFF6A7A : 0xFFB0B0C0);
            final int idx = i;
            if (visibleRect(ly, rowH)) hit(x + w - 24, ly + 4, 16, 16, true, () -> {
                if (idx < Config.MARKERS.size()) Config.MARKERS.remove(idx);
                Config.save();
            });
            ly += rowH + 4;
        }
        ctx.disableScissor();
    }

    private void button(DrawContext ctx, int mx, int my, int x, int y, int w, int h, String label, boolean primary, int acc, Runnable click) {
        boolean hov = Gfx.inside(mx, my, x, y, w, h);
        int bg = primary ? (hov ? Gfx.alpha(acc, 0xFF) : Gfx.alpha(acc, 0xD0)) : (hov ? 0xFF2A2A34 : 0xFF1E1E26);
        Gfx.round(ctx, x, y, w, h, bg);
        ctx.drawTextWithShadow(this.textRenderer, label, x + (w - this.textRenderer.getWidth(label)) / 2, y + (h - 8) / 2 + 1,
                primary ? 0xFF000000 : 0xFFE0E0EC);
        if (visibleRect(y, h)) hit(x, y, w, h, true, click);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void removed() {
        Config.save();
    }
}
