package ru.xban.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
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

    // ------------------------------------------------------------ данные

    private static final String[] PAGES = {"Модули", "Косметика", "Метки", "Шейдеры", "Конфиги"};
    private static final Map<String, String[]> CATS = new LinkedHashMap<>();
    private static final String[] COSMETICS = {"Wings", "Cape", "Tail", "Head Cosmetic", "China Hat", "Back Sword"};
    private static final Map<String, String> DESC = new LinkedHashMap<>();

    static {
        CATS.put("Визуал", new String[]{"Target ESP", "Jump Circles", "Hit Bubbles", "Kill Effects", "Atmosphere", "Breadcrumbs",
                "Trajectories", "Fullbright", "Zoom", "Free Look", "Render Tweaks", "Custom Hand"});
        CATS.put("HUD", new String[]{"Watermark", "Coordinates", "Direction", "Keystrokes", "Armor HUD", "Potion HUD", "Cooldowns HUD",
                "Hotkeys HUD", "Inventory HUD", "Item Counter", "Saturation HUD", "Health HUD", "Speedometer", "FPS Graph",
                "Server Info", "System Info", "Modules List"});
        CATS.put("Бой", new String[]{"CPS Counter", "Combo Counter", "Reach Display", "Target HUD", "Damage Indicators", "Custom Crosshair",
                "Hit Marker", "Hit Sounds", "Kill Counter", "Low HP Alert", "Hurt Flash", "Durability Alert"});
        CATS.put("Утилиты", new String[]{"Auto Command", "Quick Commands", "Markers", "Chat Tweaks", "Discord RPC", "Auto Reconnect",
                "Auto Respawn", "Toggle Sprint", "Background FPS", "Fake Player", "Custom Main Menu"});
        CATS.put("RW", new String[]{"RW Joiner", "RW Helper", "Streamer Mode"});

        DESC.put("Target ESP", "Подсветка цели: кольцо, кубики, кристаллы и др.");
        DESC.put("Jump Circles", "Эффект под ногами при прыжке");
        DESC.put("Hit Bubbles", "Эффект при ударе");
        DESC.put("Kill Effects", "Эффект при убийстве");
        DESC.put("Atmosphere", "Зима и метель, снег, следы, пар изо рта");
        DESC.put("Breadcrumbs", "Светящаяся нить твоего пути");
        DESC.put("Trajectories", "Дуга полёта перла, зелья, лука");
        DESC.put("Fullbright", "Яркость без факелов");
        DESC.put("Zoom", "Приближение на клавишу Z");
        DESC.put("Free Look", "Осматривайся, не поворачивая игрока");
        DESC.put("Render Tweaks", "Убирает огонь, тряску, оверлеи");
        DESC.put("Custom Hand", "Скорость анимации взмаха");
        DESC.put("Watermark", "Логотип, FPS, пинг и ник");
        DESC.put("Coordinates", "Координаты и биом");
        DESC.put("Direction", "Компас или сторона света");
        DESC.put("Keystrokes", "WASD, мышь и пробел с анимацией");
        DESC.put("Armor HUD", "Прочность брони");
        DESC.put("Potion HUD", "Активные эффекты зелий");
        DESC.put("Cooldowns HUD", "Кулдаун предметов");
        DESC.put("Hotkeys HUD", "Список клавиш мода");
        DESC.put("Inventory HUD", "Инвентарь на экране");
        DESC.put("Item Counter", "Сколько у тебя предметов");
        DESC.put("Saturation HUD", "Уровень насыщения");
        DESC.put("Health HUD", "Здоровье и еда");
        DESC.put("Speedometer", "Скорость движения");
        DESC.put("FPS Graph", "График FPS");
        DESC.put("Server Info", "Игроков на сервере");
        DESC.put("System Info", "Память игры");
        DESC.put("Modules List", "Список включённых функций");
        DESC.put("CPS Counter", "Клики в секунду");
        DESC.put("Combo Counter", "Серия ударов подряд");
        DESC.put("Reach Display", "Дистанция последнего удара");
        DESC.put("Target HUD", "Карточка цели со здоровьем");
        DESC.put("Damage Indicators", "Цифры урона над целью");
        DESC.put("Custom Crosshair", "Свой прицел");
        DESC.put("Hit Marker", "Отметка в прицеле при попадании");
        DESC.put("Hit Sounds", "Звук при ударе и убийстве");
        DESC.put("Kill Counter", "Счётчик убийств");
        DESC.put("Low HP Alert", "Красное мерцание при малом здоровье");
        DESC.put("Hurt Flash", "Вспышка экрана при уроне");
        DESC.put("Durability Alert", "Предупреждение о прочности");
        DESC.put("Auto Command", "Автоотправка команд с интервалом");
        DESC.put("Quick Commands", "Три команды на клавиши");
        DESC.put("Markers", "Метки в мире, формы, лучи");
        DESC.put("Chat Tweaks", "Время и подсветка ника в чате");
        DESC.put("Discord RPC", "Активность в Discord");
        DESC.put("Auto Reconnect", "Переподключение после вылета");
        DESC.put("Auto Respawn", "Автоматическое возрождение");
        DESC.put("Toggle Sprint", "Постоянный спринт");
        DESC.put("Background FPS", "Меньше FPS, когда окно в фоне");
        DESC.put("Fake Player", "Клиентская копия тебя (для предпросмотра)");
        DESC.put("Custom Main Menu", "Новое главное меню xVisuals");
        DESC.put("RW Joiner", "Авто-заход на выбранный гриф");
        DESC.put("RW Helper", "Закрытие меню, фильтр, анти-удочка, таймер");
        DESC.put("Streamer Mode", "Свой визуальный ник, скрытие данных");
        DESC.put("Wings", "Крылья: 18 видов, 3D");
        DESC.put("Cape", "Плащ: 6 видов, развевается");
        DESC.put("Tail", "Хвост: лиса, кошка, волк, дракон");
        DESC.put("Head Cosmetic", "Короны, колпак, нимб, рожки, тыква");
        DESC.put("China Hat", "Китайская шляпа");
        DESC.put("Back Sword", "Меч на спине: 7 видов");
    }

    private static String page = "Модули";
    private static String cat = "Визуал";
    private static final Set<String> expanded = new HashSet<>();
    private static String searchText = "";
    private static String pendingScroll = null;
    private static String shaderMsg = "";

    private static String mkName = "", mkX = "", mkY = "", mkZ = "";
    private static int mkColor = 0xFF7B1D;
    private static final int[] MK_COLORS = {0xFF7B1D, 0xFF3B3B, 0x4CD964, 0x4FC3FF, 0xB06CFF, 0xFF7ACC, 0xFFFFFF, 0xFFE066};

    private static final class Hit {
        int x, y, w, h;
        boolean content;
        Runnable click;
        Runnable rclick;
        Config.Def slider;
        String module;
    }

    private int px, py, pw, ph;       // окно
    private int topY, dockY;
    private int basePy, baseVy, baseTop, baseDock;
    private int vx, vy, vw, vh;       // область содержимого
    private double scroll = 0;
    private int contentH = 0;
    private TextFieldWidget search;
    private final Map<String, TextFieldWidget> fields = new LinkedHashMap<>();
    private final Set<String> usedFields = new HashSet<>();
    private final List<Hit> hits = new ArrayList<>();
    private boolean prevDown, prevRight, prevF;
    private Hit dragSlider;
    private String flashModule;
    private long flashUntil;
    private String bindWait = null;
    private int bindFrames = 0;
    private final long openedAt = System.currentTimeMillis();
    private double previewDrag = 0;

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
        pw = Math.min(this.width - 16, 760);
        ph = Math.max(150, Math.min(this.height - 84, 340));
        int group = ph + 70;
        baseTop = Math.max(2, (this.height - group) / 2);
        basePy = baseTop + 34;
        baseDock = basePy + ph + 8;
        px = (this.width - pw) / 2;
        py = basePy;
        topY = baseTop;
        dockY = baseDock;
        vx = px + 10;
        vw = pw - 20;
        vh = ph - 20;
        baseVy = basePy + 10;
        vy = baseVy;

        fields.clear();
        search = new TextFieldWidget(this.textRenderer, -2000, -2000, 120, 16, Text.literal("Поиск"));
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
        for (String m : COSMETICS) {
            if (matches(m, q)) {
                page = "Косметика";
                focusModule(m);
                return;
            }
        }
        for (Map.Entry<String, String[]> e : CATS.entrySet()) {
            for (String m : e.getValue()) {
                if (matches(m, q)) {
                    page = "Модули";
                    cat = e.getKey();
                    focusModule(m);
                    return;
                }
            }
        }
    }

    private boolean matches(String m, String q) {
        return m.toLowerCase(Locale.ROOT).contains(q) || DESC.getOrDefault(m, "").toLowerCase(Locale.ROOT).contains(q);
    }

    private void focusModule(String m) {
        expanded.add(m);
        flashModule = m;
        flashUntil = System.currentTimeMillis() + 2500;
        pendingScroll = m;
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

    private void placeField(String key, int x, int y, int w) {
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

    private static String keyName(int k) {
        switch (k) {
            case GLFW.GLFW_KEY_SPACE: return "Space";
            case GLFW.GLFW_KEY_ENTER: return "Enter";
            case GLFW.GLFW_KEY_TAB: return "Tab";
            case GLFW.GLFW_KEY_BACKSPACE: return "Bksp";
            case GLFW.GLFW_KEY_INSERT: return "Ins";
            case GLFW.GLFW_KEY_DELETE: return "Del";
            case GLFW.GLFW_KEY_RIGHT: return "→";
            case GLFW.GLFW_KEY_LEFT: return "←";
            case GLFW.GLFW_KEY_DOWN: return "↓";
            case GLFW.GLFW_KEY_UP: return "↑";
            case GLFW.GLFW_KEY_PAGE_UP: return "PgUp";
            case GLFW.GLFW_KEY_PAGE_DOWN: return "PgDn";
            case GLFW.GLFW_KEY_HOME: return "Home";
            case GLFW.GLFW_KEY_END: return "End";
            case GLFW.GLFW_KEY_LEFT_SHIFT: return "LShift";
            case GLFW.GLFW_KEY_RIGHT_SHIFT: return "RShift";
            case GLFW.GLFW_KEY_LEFT_CONTROL: return "LCtrl";
            case GLFW.GLFW_KEY_RIGHT_CONTROL: return "RCtrl";
            case GLFW.GLFW_KEY_LEFT_ALT: return "LAlt";
            case GLFW.GLFW_KEY_RIGHT_ALT: return "RAlt";
            default:
                break;
        }
        if (k >= GLFW.GLFW_KEY_F1 && k <= GLFW.GLFW_KEY_F12) return "F" + (k - GLFW.GLFW_KEY_F1 + 1);
        if (k >= GLFW.GLFW_KEY_KP_0 && k <= GLFW.GLFW_KEY_KP_9) return "Num" + (k - GLFW.GLFW_KEY_KP_0);
        String n = GLFW.glfwGetKeyName(k, 0);
        return n != null ? n.toUpperCase(Locale.ROOT) : "K" + k;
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

        double op = Math.min(1.0, (System.currentTimeMillis() - openedAt) / 280.0);
        double eo = 1 - Math.pow(1 - op, 3);
        int slide = (int) ((1 - eo) * 18);
        py = basePy + slide;
        vy = baseVy + slide;
        topY = baseTop + slide;
        dockY = baseDock + slide;

        int acc = Config.accent();
        long window = MinecraftClient.getInstance().getWindow().getHandle();
        MinecraftClient mc = MinecraftClient.getInstance();

        ctx.fillGradient(0, 0, this.width, this.height, Gfx.alpha(0x040408, (int) (0xCC * eo)), Gfx.alpha(0x0A0A16, (int) (0xDD * eo)));

        // ---- окно
        for (int g = 3; g >= 1; g--) Gfx.round(ctx, px - g * 2, py - g * 2, pw + g * 4, ph + g * 4, Gfx.alpha(acc, 0x0A));
        Gfx.round(ctx, px - 1, py - 1, pw + 2, ph + 2, Gfx.alpha(acc, 0x55));
        Gfx.round(ctx, px, py, pw, ph, 0xFF0F0F15);
        ctx.fillGradient(px + 1, py + 1, px + pw - 1, py + 34, Gfx.alpha(acc, 0x14), Gfx.alpha(acc, 0x00));

        // ---- верхняя панель: логотип и вкладки
        int lw = 96;
        Gfx.pill(ctx, px, topY, lw, 24, 0xE0101018);
        Gfx.pill(ctx, px - 1, topY - 1, lw + 2, 26, Gfx.alpha(acc, 0x30));
        Gfx.pill(ctx, px, topY, lw, 24, 0xFF101018);
        Gfx.logo(ctx, px + 4, topY + 3, 18);
        ctx.drawTextWithShadow(this.textRenderer, "xVisuals", px + 26, topY + 8, 0xFFFFFFFF);

        int totalTabs = 0;
        for (String pg : PAGES) totalTabs += this.textRenderer.getWidth(pg) + 20;
        int tx = this.width / 2 - totalTabs / 2;
        Gfx.pill(ctx, tx - 6, topY - 1, totalTabs + 12, 26, Gfx.alpha(acc, 0x30));
        Gfx.pill(ctx, tx - 5, topY, totalTabs + 10, 24, 0xFF101018);
        for (String pg : PAGES) {
            final String pn = pg;
            int tw = this.textRenderer.getWidth(pg) + 20;
            boolean sel = pg.equals(page);
            boolean hov = Gfx.inside(mx, my, tx, topY + 2, tw, 20);
            float av = Anim.value("page." + pg, sel, 0.14);
            if (av > 0.02f) Gfx.pill(ctx, tx, topY + 2, tw, 20, Gfx.alpha(acc, (int) (0x55 + av * 0x66)));
            else if (hov) Gfx.pill(ctx, tx, topY + 2, tw, 20, 0x22FFFFFF);
            ctx.drawTextWithShadow(this.textRenderer, pg, tx + 10, topY + 8, sel ? 0xFFFFFFFF : 0xFFB4B4C4);
            hit(tx, topY + 2, tw, 20, false, () -> {
                page = pn;
                scroll = 0;
            });
            tx += tw;
        }

        // справа: цвет темы и закрытие
        Gfx.pill(ctx, px + pw - 60, topY, 60, 24, 0xFF101018);
        Gfx.circle(ctx, px + pw - 44, topY + 12, 5, acc);
        hit(px + pw - 52, topY + 4, 16, 16, false, Config::nextAccent);
        boolean xh = Gfx.inside(mx, my, px + pw - 28, topY + 4, 20, 16);
        ctx.drawTextWithShadow(this.textRenderer, "x", px + pw - 21, topY + 8, xh ? 0xFFFF6A7A : 0xFFB0B0C0);
        hit(px + pw - 28, topY + 4, 20, 16, false, this::close);

        // ---- содержимое
        switch (page) {
            case "Косметика" -> renderCosmetics(ctx, mx, my, delta, acc);
            case "Метки" -> renderMarkers(ctx, mx, my, delta, acc);
            case "Шейдеры" -> renderShaders(ctx, mx, my, acc);
            case "Конфиги" -> renderConfigs(ctx, mx, my, acc);
            default -> renderModules(ctx, mx, my, delta, acc);
        }

        int maxScroll = Math.max(0, contentH - vh);
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        if (maxScroll > 0) {
            int trackH = vh - 4;
            int kh = Math.max(16, trackH * vh / Math.max(1, contentH));
            int ky = vy + 2 + (int) ((trackH - kh) * (scroll / maxScroll));
            Gfx.pill(ctx, px + pw - 7, ky, 3, kh, Gfx.alpha(acc, 0xA0));
        }
        renderFieldsClipped(ctx, mx, my, delta);

        // ---- док (категории и поиск)
        renderDock(ctx, mx, my, acc);
        search.render(ctx, mx, my, delta);

        // ---- ввод мышью (опрос GLFW, чтобы не зависеть от сигнатур событий)
        boolean down = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean rdown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        boolean inView = Gfx.inside(mx, my, vx, vy, vw, vh);
        if (down && !prevDown) {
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
        if (rdown && !prevRight) {
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit h = hits.get(i);
                if (!Gfx.inside(mx, my, h.x, h.y, h.w, h.h)) continue;
                if (h.content && !inView) continue;
                if (h.rclick != null) {
                    h.rclick.run();
                    break;
                }
            }
        }
        if (down && dragSlider != null) applySlider(dragSlider, mx);
        if (!down && prevDown && dragSlider != null) {
            dragSlider = null;
            Config.save();
        }
        prevDown = down;
        prevRight = rdown;

        // ---- назначение клавиши модулю
        if (bindWait != null) {
            bindFrames++;
            if (bindFrames > 6) {
                for (int k = 32; k <= 348; k++) {
                    if (GLFW.glfwGetKey(window, k) == GLFW.GLFW_PRESS) {
                        if (k == GLFW.GLFW_KEY_ESCAPE) Config.BINDS.remove(bindWait);
                        else Config.BINDS.put(bindWait, k);
                        bindWait = null;
                        Config.save();
                        break;
                    }
                }
            }
        }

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
        scroll -= verticalAmount * 24;
        return true;
    }

    // ------------------------------------------------------------------ док

    private void renderDock(DrawContext ctx, int mx, int my, int acc) {
        int icon = 24;
        int cats = CATS.size();
        int dw = cats * (icon + 4) + 12 + 132;
        int dx = this.width / 2 - dw / 2;
        Gfx.pill(ctx, dx - 1, dockY - 1, dw + 2, 30, Gfx.alpha(acc, 0x30));
        Gfx.pill(ctx, dx, dockY, dw, 28, 0xFF101018);
        int x = dx + 6;
        for (String cn : CATS.keySet()) {
            final String c = cn;
            boolean sel = page.equals("Модули") && cat.equals(cn);
            boolean hov = Gfx.inside(mx, my, x, dockY + 2, icon, icon);
            float av = Anim.value("dock." + cn, sel, 0.14);
            Gfx.circle(ctx, x + icon / 2, dockY + 14, icon / 2 - 1, av > 0.02f ? Gfx.alpha(acc, (int) (0x50 + av * 0x70)) : (hov ? 0xFF22222B : 0xFF181820));
            String g = cn.substring(0, 1);
            ctx.drawTextWithShadow(this.textRenderer, g, x + icon / 2 - this.textRenderer.getWidth(g) / 2, dockY + 10, sel ? 0xFFFFFFFF : 0xFFB0B0C0);
            if (hov) {
                int tw = this.textRenderer.getWidth(cn) + 10;
                Gfx.pill(ctx, x + icon / 2 - tw / 2, dockY - 18, tw, 14, 0xE0101018);
                ctx.drawTextWithShadow(this.textRenderer, cn, x + icon / 2 - tw / 2 + 5, dockY - 15, 0xFFFFFFFF);
            }
            hit(x, dockY + 2, icon, icon, false, () -> {
                page = "Модули";
                cat = c;
                scroll = 0;
            });
            x += icon + 4;
        }
        ctx.fill(x + 2, dockY + 6, x + 3, dockY + 22, 0xFF2A2A34);
        search.setX(x + 8);
        search.setY(dockY + 6);
        search.setWidth(120);
    }

    // --------------------------------------------------------- карточки модулей

    private int[][] layout(String[] mods, int cols, int areaX, int areaW) {
        int gap = 8;
        int colW = (areaW - (cols - 1) * gap) / cols;
        int[] colY = new int[cols];
        int[] xs = new int[mods.length], ys = new int[mods.length], hs = new int[mods.length];
        for (int i = 0; i < mods.length; i++) {
            int best = 0;
            for (int c = 1; c < cols; c++) if (colY[c] < colY[best]) best = c;
            xs[i] = areaX + best * (colW + gap);
            ys[i] = colY[best];
            hs[i] = cardHeight(mods[i], colW);
            colY[best] += hs[i] + gap;
        }
        int mxY = 0;
        for (int c : colY) mxY = Math.max(mxY, c);
        contentH = mxY;
        return new int[][]{xs, ys, hs, {colW}};
    }

    private int cardHeight(String m, int w) {
        List<Config.Def> defs = Config.DEFS.get(m);
        if (defs == null || !expanded.contains(m)) return 40;
        int h = 48;
        for (Config.Def d : defs) h += drawDef(null, 0, 0, m, d, 0, 0, w - 20, false) + 7;
        return h + 2;
    }

    private void cards(DrawContext ctx, int mx, int my, float delta, int acc, String[] mods, int cols, int areaX, int areaW) {
        int[][] L = layout(mods, cols, areaX, areaW);
        if (pendingScroll != null) {
            for (int i = 0; i < mods.length; i++) if (mods[i].equals(pendingScroll)) scroll = Math.max(0, L[1][i] - 4);
            pendingScroll = null;
        }
        scroll = Math.max(0, Math.min(Math.max(0, contentH - vh), scroll));
        ctx.enableScissor(vx, vy, vx + vw, vy + vh);
        for (int i = 0; i < mods.length; i++) {
            int y = vy + L[1][i] - (int) scroll;
            if (visibleRect(y, L[2][i])) drawCard(ctx, mx, my, mods[i], L[0][i], y, L[3][0], L[2][i], acc);
        }
        ctx.disableScissor();
    }

    private void renderModules(DrawContext ctx, int mx, int my, float delta, int acc) {
        cards(ctx, mx, my, delta, acc, CATS.get(cat), pw >= 560 ? 3 : 2, vx, vw);
    }

    private void drawCheckbox(DrawContext ctx, int x, int y, boolean on, float av, int acc, boolean hov) {
        Gfx.round(ctx, x, y, 14, 14, 0xFF000000 | Gfx.lerpColor(hov ? 0x4A4A5A : 0x34343F, acc & 0xFFFFFF, av));
        Gfx.round(ctx, x + 1, y + 1, 12, 12, 0xFF000000 | Gfx.lerpColor(0x15151B, acc & 0xFFFFFF, av));
        if (av > 0.35f) {
            Gfx.line(ctx, x + 3, y + 7, x + 6, y + 10, 0xFFFFFFFF);
            Gfx.line(ctx, x + 6, y + 10, x + 11, y + 4, 0xFFFFFFFF);
        }
    }

    private void drawCard(DrawContext ctx, int mx, int my, String m, int x, int y, int w, int h, int acc) {
        boolean on = Config.on(m);
        List<Config.Def> defs = Config.DEFS.get(m);
        boolean hasDefs = defs != null;
        boolean open = hasDefs && expanded.contains(m);
        boolean flash = m.equals(flashModule) && System.currentTimeMillis() < flashUntil;
        boolean inView = Gfx.inside(mx, my, vx, vy, vw, vh);
        boolean hov = Gfx.inside(mx, my, x, y, w, 40) && inView;
        float hv = Anim.value("card.hov." + m, hov, 0.12);
        float onv = Anim.value("card.on." + m, on, 0.18);

        int border = flash ? Gfx.alpha(acc, 0xFF) : Gfx.alpha(Gfx.lerpColor(0x22222B, acc & 0xFFFFFF, onv), (int) (0xFF * (0.35 + 0.55 * onv)));
        Gfx.round(ctx, x, y, w, h, border);
        Gfx.round(ctx, x + 1, y + 1, w - 2, h - 2, 0xFF000000 | Gfx.lerpColor(0x14141A, 0x1B1B24, hv));
        if (onv > 0.02f) ctx.fillGradient(x + 2, y + 2, x + w - 2, y + 38, Gfx.alpha(acc, (int) (onv * 0x1C)), Gfx.alpha(acc, 0));

        // правая часть шапки: [бинд] [настройки] [чекбокс]
        int cbx = x + w - 24, cby = y + 9;
        int gx = cbx - 20;
        int bw = 34;
        int bx = hasDefs ? gx - 6 - bw : cbx - 6 - bw;
        boolean waiting = m.equals(bindWait);
        String bt = waiting ? "..." : (Config.BINDS.containsKey(m) ? keyName(Config.BINDS.get(m)) : "Нет");
        int bwActual = Math.max(bw, this.textRenderer.getWidth(bt) + 10);
        bx = (hasDefs ? gx : cbx) - 6 - bwActual;
        boolean bh2 = Gfx.inside(mx, my, bx, y + 9, bwActual, 14) && inView;
        Gfx.round(ctx, bx, y + 9, bwActual, 14, waiting ? Gfx.alpha(acc, 0x80) : (bh2 ? 0xFF2A2A34 : 0xFF1E1E26));
        ctx.drawTextWithShadow(this.textRenderer, bt, bx + bwActual / 2 - this.textRenderer.getWidth(bt) / 2, y + 12, waiting ? 0xFFFFFFFF : 0xFFA0A0B0);

        ctx.drawTextWithShadow(this.textRenderer, m, x + 10, y + 9, 0xFFFFFFFF);
        ctx.drawTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(DESC.getOrDefault(m, ""), Math.max(20, bx - x - 18)), x + 10, y + 23, 0xFF6E6E7E);

        if (hasDefs) {
            boolean gh = Gfx.inside(mx, my, gx, cby, 14, 14) && inView;
            float ov = Anim.value("card.open." + m, open, 0.15);
            Gfx.round(ctx, gx, cby, 14, 14, open ? Gfx.alpha(acc, 0x60) : (gh ? 0xFF2A2A34 : 0xFF1E1E26));
            int ax = gx + 7, ay = cby + 7;
            int col = open ? 0xFFFFFFFF : 0xFF9A9AAA;
            if (ov > 0.5f) {
                Gfx.line(ctx, ax - 3, ay + 1, ax, ay - 2, col);
                Gfx.line(ctx, ax, ay - 2, ax + 3, ay + 1, col);
            } else {
                Gfx.line(ctx, ax - 3, ay - 2, ax, ay + 1, col);
                Gfx.line(ctx, ax, ay + 1, ax + 3, ay - 2, col);
            }
        }
        boolean ch = Gfx.inside(mx, my, cbx, cby, 14, 14) && inView;
        drawCheckbox(ctx, cbx, cby, on, onv, acc, ch);

        // клики: сначала заголовок, затем поверх — бинд, настройки, чекбокс
        final String mod = m;
        hit(x, y, w, 40, true, () -> Config.MODULES.put(mod, !Config.on(mod)));
        Hit bh = hit(bx, y + 9, bwActual, 14, true, () -> {
            bindWait = mod;
            bindFrames = 0;
        });
        bh.rclick = () -> {
            Config.BINDS.remove(mod);
            Config.save();
        };
        if (hasDefs) {
            hit(gx, cby, 14, 14, true, () -> {
                if (!expanded.remove(mod)) expanded.add(mod);
            });
        }
        hit(cbx - 2, cby - 2, 18, 18, true, () -> Config.MODULES.put(mod, !Config.on(mod)));

        if (open) {
            ctx.fill(x + 10, y + 40, x + w - 10, y + 41, 0xFF22222B);
            int cy = y + 48;
            for (Config.Def d : defs) {
                cy += drawDef(ctx, mx, my, m, d, x + 10, cy, w - 20, true) + 7;
            }
        }
    }

    /** Рисует (или только измеряет) одну настройку. Возвращает высоту. */
    private int drawDef(DrawContext ctx, int mx, int my, String m, Config.Def d, int x, int y, int w, boolean draw) {
        int acc = Config.accent();
        if (d.text) {
            if (draw) {
                ctx.drawTextWithShadow(this.textRenderer, d.name, x, y, 0xFFE0E0EC);
                placeField(m + "." + d.name, x, y + 12, w);
            }
            return 32;
        }
        if (d.numeric) {
            if (draw) {
                int v = Config.val(m, d.name);
                ctx.drawTextWithShadow(this.textRenderer, d.name, x, y, 0xFFE0E0EC);
                String vs = String.valueOf(v);
                int bw = this.textRenderer.getWidth(vs) + 10;
                Gfx.round(ctx, x + w - bw, y - 2, bw, 13, 0xFF1A1A22);
                ctx.drawTextWithShadow(this.textRenderer, vs, x + w - bw + 5, y + 1, acc);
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
                float av = Anim.value("def." + m + "." + d.name, v, 0.15);
                ctx.drawTextWithShadow(this.textRenderer, d.name, x, y + 3, 0xFFE0E0EC);
                boolean hv = Gfx.inside(mx, my, x + w - 14, y, 14, 14);
                drawCheckbox(ctx, x + w - 14, y, v, av, acc, hv);
                final String mod = m;
                final Config.Def def = d;
                if (visibleRect(y, 14)) hit(x, y - 2, w, 18, true, () -> Config.change(mod, def, 1));
            }
            return 16;
        }
        boolean colorDots = d.name.startsWith("Цвет");
        int cur = Math.max(0, Math.min(d.options.length - 1, Config.val(m, d.name)));
        if (d.options.length <= 6) {
            // выпадающий выбор: клик — дальше, ПКМ — назад
            if (draw) {
                ctx.drawTextWithShadow(this.textRenderer, d.name, x, y, 0xFFE0E0EC);
                int by = y + 12;
                boolean hov = Gfx.inside(mx, my, x, by, w, 16);
                Gfx.round(ctx, x, by, w, 16, hov ? 0xFF262630 : 0xFF1A1A22);
                String val = d.options[cur];
                int tx = x + 7;
                if (colorDots) {
                    Gfx.circle(ctx, x + 11, by + 8, 3, 0xFF000000 | Gfx.colorByName(val, (int) (System.currentTimeMillis() / 10)));
                    tx += 9;
                }
                ctx.drawTextWithShadow(this.textRenderer, val, tx, by + 4, 0xFFFFFFFF);
                int ax = x + w - 12;
                Gfx.line(ctx, ax - 3, by + 6, ax, by + 3, 0xFF9A9AAA);
                Gfx.line(ctx, ax, by + 3, ax + 3, by + 6, 0xFF9A9AAA);
                Gfx.line(ctx, ax - 3, by + 10, ax, by + 13, 0xFF9A9AAA);
                Gfx.line(ctx, ax, by + 13, ax + 3, by + 10, 0xFF9A9AAA);
                final String mod = m;
                final Config.Def def = d;
                if (visibleRect(by, 16)) {
                    Hit h = hit(x, by, w, 16, true, () -> Config.change(mod, def, 1));
                    h.rclick = () -> Config.change(mod, def, -1);
                }
            }
            return 30;
        }
        // много вариантов — чипы
        int cx = x, cy = y + 14;
        if (draw) ctx.drawTextWithShadow(this.textRenderer, d.name, x, y, 0xFFE0E0EC);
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

    // ---------------------------------------------------------------- косметика

    private void renderCosmetics(DrawContext ctx, int mx, int my, float delta, int acc) {
        int prevW = 150;
        // карточка предпросмотра
        Gfx.round(ctx, vx, vy, prevW, vh, 0xFF22222B);
        Gfx.round(ctx, vx + 1, vy + 1, prevW - 2, vh - 2, 0xFF12121A);
        ctx.drawTextWithShadow(this.textRenderer, "Предпросмотр", vx + 10, vy + 8, 0xFFFFFFFF);
        ctx.fill(vx + 10, vy + 20, vx + prevW - 10, vy + 21, 0xFF22222B);
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            int x1 = vx + 6, y1 = vy + 26, x2 = vx + prevW - 6, y2 = vy + vh - 30;
            boolean over = Gfx.inside(mx, my, x1, y1, x2 - x1, y2 - y1);
            boolean dragging = over && GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            if (dragging) previewDrag = Math.max(-260, Math.min(260, mx - (x1 + x2) / 2.0));
            else previewDrag += (90 - previewDrag) * 0.04;
            float fx = (float) ((x1 + x2) / 2.0 + previewDrag);
            float fy = (float) ((y1 + y2) / 2.0 - 20);
            try {
                InventoryScreen.drawEntity(ctx, x1, y1, x2, y2, Math.max(30, (y2 - y1) / 2 - 8), 0.0625f, fx, fy, mc.player);
            } catch (Throwable t) {
                ctx.drawTextWithShadow(this.textRenderer, "Предпросмотр недоступен", vx + 10, vy + 50, 0xFF8A8A9A);
            }
            ctx.drawTextWithShadow(this.textRenderer, "Тяни мышкой, чтобы повернуть", vx + 10, vy + vh - 22, 0xFF6E6E7E);
        } else {
            ctx.drawTextWithShadow(this.textRenderer, "Зайди в мир,", vx + 10, vy + 50, 0xFF8A8A9A);
            ctx.drawTextWithShadow(this.textRenderer, "чтобы увидеть себя", vx + 10, vy + 62, 0xFF8A8A9A);
        }
        cards(ctx, mx, my, delta, acc, COSMETICS, 2, vx + prevW + 8, vw - prevW - 8);
    }

    // -------------------------------------------------------------------- метки

    private void button(DrawContext ctx, int mx, int my, int x, int y, int w, int h, String label, boolean primary, int acc, Runnable click) {
        boolean hov = Gfx.inside(mx, my, x, y, w, h);
        int bg = primary ? (hov ? Gfx.alpha(acc, 0xFF) : Gfx.alpha(acc, 0xD0)) : (hov ? 0xFF2A2A34 : 0xFF1E1E26);
        Gfx.round(ctx, x, y, w, h, bg);
        ctx.drawTextWithShadow(this.textRenderer, label, x + (w - this.textRenderer.getWidth(label)) / 2, y + (h - 8) / 2 + 1,
                primary ? 0xFF000000 : 0xFFE0E0EC);
        if (visibleRect(y, h)) hit(x, y, w, h, true, click);
    }

    private void renderMarkers(DrawContext ctx, int mx, int my, float delta, int acc) {
        int rowH = 24;
        int createH = 154;
        int listH = 24 + Config.MARKERS.size() * (rowH + 4);
        contentH = createH + 12 + listH;
        scroll = Math.max(0, Math.min(Math.max(0, contentH - vh), scroll));
        int base = vy - (int) scroll;

        ctx.enableScissor(vx, vy, vx + vw, vy + vh);
        int x = vx, y = base, w = vw;
        Gfx.round(ctx, x, y, w, createH, 0xFF22222B);
        Gfx.round(ctx, x + 1, y + 1, w - 2, createH - 2, 0xFF14141A);
        ctx.drawTextWithShadow(this.textRenderer, "Создание метки", x + 10, y + 8, 0xFFFFFFFF);
        ctx.drawTextWithShadow(this.textRenderer, "Создавайте новые метки в одно касание!", x + 10, y + 20, 0xFF6E6E7E);
        ctx.fill(x + 10, y + 32, x + w - 10, y + 33, 0xFF22222B);

        ctx.drawTextWithShadow(this.textRenderer, "Название метки", x + 10, y + 40, 0xFFE0E0EC);
        placeField("mk.name", x + 10, y + 52, w - 20);

        ctx.drawTextWithShadow(this.textRenderer, "Цвет метки", x + 10, y + 76, 0xFFE0E0EC);
        int sxx = x + 90;
        for (int c : MK_COLORS) {
            boolean sel = c == mkColor;
            if (sel) Gfx.border(ctx, sxx - 2, y + 73, 16, 16, 0xFFFFFFFF);
            Gfx.round(ctx, sxx, y + 75, 12, 12, 0xFF000000 | c);
            final int cc = c;
            if (visibleRect(y + 73, 16)) hit(sxx - 2, y + 73, 16, 16, true, () -> mkColor = cc);
            sxx += 18;
        }

        ctx.drawTextWithShadow(this.textRenderer, "Координаты", x + 10, y + 98, 0xFFE0E0EC);
        int fw = (w - 20 - 12) / 3;
        placeField("mk.x", x + 10, y + 110, fw);
        placeField("mk.y", x + 10 + fw + 6, y + 110, fw);
        placeField("mk.z", x + 10 + 2 * (fw + 6), y + 110, fw);

        int by = y + 132;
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
                Config.Marker mk = new Config.Marker(nm, px2, py2, pz2, mkColor);
                Config.MARKERS.add(mk);
                Config.save();
            } catch (NumberFormatException ignored) {
            }
        });

        int ly = y + createH + 12;
        ctx.drawTextWithShadow(this.textRenderer, "Метки (" + Config.MARKERS.size() + ")", x + 2, ly, 0xFFFFFFFF);
        ly += 16;
        MinecraftClient mc = MinecraftClient.getInstance();
        for (int i = 0; i < Config.MARKERS.size(); i++) {
            final Config.Marker mk = Config.MARKERS.get(i);
            Gfx.round(ctx, x, ly, w, rowH, 0xFF22222B);
            Gfx.round(ctx, x + 1, ly + 1, w - 2, rowH - 2, 0xFF14141A);

            // глаз: видимость
            boolean eh = Gfx.inside(mx, my, x + 6, ly + 4, 16, 16);
            Gfx.round(ctx, x + 6, ly + 4, 16, 16, mk.visible ? Gfx.alpha(acc, 0x60) : (eh ? 0xFF2A2A34 : 0xFF1E1E26));
            Gfx.circle(ctx, x + 14, ly + 12, 3, mk.visible ? 0xFFFFFFFF : 0xFF70707E);
            if (visibleRect(ly, rowH)) hit(x + 6, ly + 4, 16, 16, true, () -> {
                mk.visible = !mk.visible;
                Config.save();
            });
            // форма и цвет: клик — форма, ПКМ — следующий цвет
            int cxm = x + 36;
            boolean sh = Gfx.inside(mx, my, cxm - 8, ly + 4, 16, 16);
            Gfx.round(ctx, cxm - 8, ly + 4, 16, 16, sh ? 0xFF2A2A34 : 0xFF1E1E26);
            switch (mk.shape) {
                case 1 -> Gfx.circle(ctx, cxm, ly + 12, 4, 0xFF000000 | mk.color);
                case 2 -> {
                    ctx.fill(cxm - 3, ly + 6, cxm - 2, ly + 18, 0xFF000000 | mk.color);
                    ctx.fill(cxm - 2, ly + 6, cxm + 5, ly + 11, 0xFF000000 | mk.color);
                }
                case 3 -> {
                    ctx.fill(cxm, ly + 7, cxm + 1, ly + 18, 0xFF000000 | mk.color);
                    ctx.fill(cxm - 5, ly + 12, cxm + 6, ly + 13, 0xFF000000 | mk.color);
                }
                default -> {
                    for (int d = -4; d <= 4; d++) {
                        int ww = 4 - Math.abs(d);
                        ctx.fill(cxm - ww, ly + 12 + d, cxm + ww + 1, ly + 13 + d, 0xFF000000 | mk.color);
                    }
                }
            }
            if (visibleRect(ly, rowH)) {
                Hit hh = hit(cxm - 8, ly + 4, 16, 16, true, () -> {
                    mk.shape = (mk.shape + 1) % 4;
                    Config.save();
                });
                hh.rclick = () -> {
                    int idx = 0;
                    for (int q = 0; q < MK_COLORS.length; q++) if (MK_COLORS[q] == mk.color) idx = q;
                    mk.color = MK_COLORS[(idx + 1) % MK_COLORS.length];
                    Config.save();
                };
            }
            ctx.drawTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(mk.name, w / 4), x + 52, ly + 8, 0xFFFFFFFF);
            String coords = mk.x + "  " + mk.y + "  " + mk.z;
            if (mc.player != null) {
                coords += "   (" + (int) Math.sqrt(mc.player.squaredDistanceTo(mk.x + 0.5, mk.y + 0.5, mk.z + 0.5)) + " м)";
            }
            ctx.drawTextWithShadow(this.textRenderer, coords, x + w - 64 - this.textRenderer.getWidth(coords), ly + 8, 0xFF9A9AAA);

            // копировать и удалить
            boolean ch = Gfx.inside(mx, my, x + w - 50, ly + 4, 22, 16);
            Gfx.round(ctx, x + w - 50, ly + 4, 22, 16, ch ? 0xFF2A2A34 : 0xFF1E1E26);
            ctx.drawTextWithShadow(this.textRenderer, "XYZ", x + w - 47, ly + 8, 0xFFB0B0C0);
            if (visibleRect(ly, rowH)) hit(x + w - 50, ly + 4, 22, 16, true, () ->
                    MinecraftClient.getInstance().keyboard.setClipboard(mk.x + " " + mk.y + " " + mk.z));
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

    // ------------------------------------------------------------------ шейдеры

    private void renderShaders(DrawContext ctx, int mx, int my, int acc) {
        boolean iris = Shaders.irisPresent();
        List<String> packs = Shaders.installed();
        int y = vy - (int) scroll;
        int x = vx, w = vw;
        int total = 0;
        ctx.enableScissor(vx, vy, vx + vw, vy + vh);

        // статус
        int sh = iris ? 58 : 104;
        Gfx.round(ctx, x, y, w, sh, 0xFF22222B);
        Gfx.round(ctx, x + 1, y + 1, w - 2, sh - 2, 0xFF14141A);
        ctx.drawTextWithShadow(this.textRenderer, "Шейдеры (через Iris)", x + 10, y + 8, 0xFFFFFFFF);
        if (iris) {
            ctx.drawTextWithShadow(this.textRenderer, "Iris найден  •  шейдеры " + (Shaders.enabled() ? "включены" : "выключены")
                    + (Shaders.current().isEmpty() ? "" : "  •  пак: " + Shaders.current()), x + 10, y + 22, 0xFF8AD08A);
            ctx.drawTextWithShadow(this.textRenderer, shaderMsg.isEmpty() ? "Положи пак в папку shaderpacks и нажми «Включить»." : shaderMsg, x + 10, y + 34, 0xFF9A9AAA);
            button(ctx, mx, my, x + w - 130, y + 36, 120, 16, "Выключить шейдеры", false, acc, () -> shaderMsg = Shaders.disable());
        } else {
            ctx.drawTextWithShadow(this.textRenderer, "Iris не найден. Чтобы появились шейдеры:", x + 10, y + 22, 0xFFFFB86C);
            ctx.drawTextWithShadow(this.textRenderer, "1) поставь Sodium и Iris для 1.21.11 (Modrinth)", x + 10, y + 36, 0xFFB0B0C0);
            ctx.drawTextWithShadow(this.textRenderer, "2) положи пак (.zip) в папку shaderpacks", x + 10, y + 48, 0xFFB0B0C0);
            ctx.drawTextWithShadow(this.textRenderer, "3) вернись сюда и выбери его", x + 10, y + 60, 0xFFB0B0C0);
            ctx.drawTextWithShadow(this.textRenderer, "Папка: " + this.textRenderer.trimToWidth(Shaders.packsDir().toString(), w - 70), x + 10, y + 76, 0xFF6E6E7E);
        }
        y += sh + 10;

        // установленные паки
        ctx.drawTextWithShadow(this.textRenderer, "Установленные паки (" + packs.size() + ")", x + 2, y, 0xFFFFFFFF);
        y += 14;
        if (packs.isEmpty()) {
            ctx.drawTextWithShadow(this.textRenderer, "Пока пусто — скачай пак из списка ниже", x + 2, y, 0xFF6E6E7E);
            y += 14;
        }
        for (String pk : packs) {
            Gfx.round(ctx, x, y, w, 22, 0xFF22222B);
            Gfx.round(ctx, x + 1, y + 1, w - 2, 20, 0xFF14141A);
            boolean cur = pk.equals(Shaders.current()) && Shaders.enabled();
            ctx.drawTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(pk, w - 130), x + 10, y + 7, cur ? 0xFF8AD08A : 0xFFFFFFFF);
            final String pn = pk;
            button(ctx, mx, my, x + w - 100, y + 3, 92, 16, cur ? "Включён" : "Включить", !cur, acc, () -> shaderMsg = Shaders.apply(pn));
            y += 26;
        }
        y += 8;

        // рекомендуемые
        ctx.drawTextWithShadow(this.textRenderer, "Рекомендуемые (красивые и оптимизированные)", x + 2, y, 0xFFFFFFFF);
        y += 14;
        for (String[] r : Shaders.RECOMMENDED) {
            Gfx.round(ctx, x, y, w, 32, 0xFF22222B);
            Gfx.round(ctx, x + 1, y + 1, w - 2, 30, 0xFF14141A);
            ctx.drawTextWithShadow(this.textRenderer, r[0], x + 10, y + 7, 0xFFFFFFFF);
            ctx.drawTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(r[1], w - 190), x + 10, y + 19, 0xFF6E6E7E);
            int tagCol = r[2].equals("Лёгкая") ? 0xFF8AD08A : (r[2].equals("Средняя") ? 0xFFFFD866 : 0xFFFF8A8A);
            Gfx.round(ctx, x + w - 190, y + 8, 56, 14, 0xFF1A1A22);
            ctx.drawTextWithShadow(this.textRenderer, r[2], x + w - 190 + 28 - this.textRenderer.getWidth(r[2]) / 2, y + 11, tagCol);
            final String link = "https://modrinth.com/shaders?q=" + r[0].replace(' ', '+');
            button(ctx, mx, my, x + w - 128, y + 8, 118, 16, "Копировать ссылку", false, acc, () -> {
                MinecraftClient.getInstance().keyboard.setClipboard(link);
                shaderMsg = "Ссылка на «" + r[0] + "» скопирована — вставь её в браузер";
            });
            y += 36;
        }
        total = y + (int) scroll - vy;
        contentH = total + 8;
        ctx.disableScissor();
    }

    // ------------------------------------------------------------------ конфиги

    private void renderConfigs(DrawContext ctx, int mx, int my, int acc) {
        int y = vy - (int) scroll;
        int x = vx, w = vw;
        ctx.enableScissor(vx, vy, vx + vw, vy + vh);
        ctx.drawTextWithShadow(this.textRenderer, "Слоты конфигов", x + 2, y, 0xFFFFFFFF);
        y += 14;
        for (int n = 1; n <= 5; n++) {
            final int slot = n;
            Gfx.round(ctx, x, y, w, 26, 0xFF22222B);
            Gfx.round(ctx, x + 1, y + 1, w - 2, 24, 0xFF14141A);
            boolean ex = Config.slotExists(n);
            ctx.drawTextWithShadow(this.textRenderer, "Слот " + n, x + 10, y + 5, 0xFFFFFFFF);
            ctx.drawTextWithShadow(this.textRenderer, ex ? "сохранён" : "пусто", x + 10, y + 15, ex ? 0xFF8AD08A : 0xFF6E6E7E);
            button(ctx, mx, my, x + w - 214, y + 5, 100, 16, "Сохранить", true, acc, () -> Config.saveSlot(slot));
            if (ex) button(ctx, mx, my, x + w - 108, y + 5, 98, 16, "Загрузить", false, acc, () -> Config.loadSlot(slot));
            y += 30;
        }
        y += 10;
        ctx.drawTextWithShadow(this.textRenderer, "Прочее", x + 2, y, 0xFFFFFFFF);
        y += 14;
        Gfx.round(ctx, x, y, w, 26, 0xFF22222B);
        Gfx.round(ctx, x + 1, y + 1, w - 2, 24, 0xFF14141A);
        ctx.drawTextWithShadow(this.textRenderer, "Положения и размеры HUD (двигаются в чате)", x + 10, y + 9, 0xFFE0E0EC);
        button(ctx, mx, my, x + w - 130, y + 5, 120, 16, "Сбросить HUD", false, acc, () -> {
            Config.POS.clear();
            Config.save();
        });
        y += 30;
        contentH = y + (int) scroll - vy + 8;
        ctx.disableScissor();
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
