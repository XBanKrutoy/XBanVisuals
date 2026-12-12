package ru.xban.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MenuScreen extends Screen {

    private static final Map<String, String[]> TABS = new LinkedHashMap<>();
    private static final Map<String, String> DESC = new LinkedHashMap<>();

    static {
        TABS.put("Инфо", new String[]{"Watermark", "Coordinates", "Direction", "Keystrokes", "Snowfall"});
        TABS.put("Бой", new String[]{"CPS Counter", "Combo Counter", "Reach Display", "Target HUD", "Damage Indicators", "Custom Crosshair"});
        TABS.put("Экипировка", new String[]{"Armor HUD", "Potion HUD", "Item Counter"});
        TABS.put("Эффекты", new String[]{"Jump Circles", "Trails", "Hit Bubbles", "Particles", "Kill Effects", "Fireflies", "Target ESP"});
        TABS.put("Косметика", new String[]{"China Hat", "Wings", "Head Cosmetic", "Companion"});
        TABS.put("Атмосфера", new String[]{"Atmosphere", "Weather"});
        TABS.put("Утилиты", new String[]{"Fullbright", "Zoom", "System Info", "Health HUD"});

        DESC.put("Watermark", "Логотип, ник, пинг и FPS");
        DESC.put("Coordinates", "Координаты и биом");
        DESC.put("Direction", "Компас или сторона света");
        DESC.put("Keystrokes", "WASD, мышь и пробел");
        DESC.put("Snowfall", "Снег на экране");
        DESC.put("CPS Counter", "Клики в секунду");
        DESC.put("Combo Counter", "Серия ударов подряд");
        DESC.put("Reach Display", "Дистанция последнего удара");
        DESC.put("Target HUD", "Ник и здоровье цели");
        DESC.put("Damage Indicators", "Цифры урона над целью");
        DESC.put("Custom Crosshair", "Свой прицел");
        DESC.put("Armor HUD", "Броня и прочность");
        DESC.put("Potion HUD", "Эффекты зелий");
        DESC.put("Item Counter", "Сколько у тебя предметов");
        DESC.put("Jump Circles", "Эффект при прыжке");
        DESC.put("Trails", "Шлейф за тобой");
        DESC.put("Hit Bubbles", "Эффект при ударе");
        DESC.put("Particles", "Аура частиц вокруг");
        DESC.put("Kill Effects", "Эффект при убийстве");
        DESC.put("Fireflies", "Светлячки вокруг");
        DESC.put("Target ESP", "Кольцо вокруг цели");
        DESC.put("China Hat", "Шляпа из частиц");
        DESC.put("Wings", "Крылья из частиц");
        DESC.put("Head Cosmetic", "Нимб, колпак, корона...");
        DESC.put("Companion", "Летающий спутник");
        DESC.put("Atmosphere", "Снег, сакура, магия");
        DESC.put("Weather", "Дождь и гроза у тебя");
        DESC.put("Fullbright", "Яркость без факелов");
        DESC.put("Zoom", "Приближение на Z");
        DESC.put("System Info", "Память игры");
        DESC.put("Health HUD", "Здоровье и еда");
    }

    private static String currentTab = "Инфо";
    private static String openModule = null;

    private static final int PW = 440, PH = 252, SIDE = 104;
    private static final int CW = 156, CH = 38;
    private static final int AREA_W = PW - SIDE - 16;
    private static final int RH = 22;
    private int px, py;

    public MenuScreen() {
        super(Text.literal("xVisuals"));
    }

    private int gx() { return px + SIDE + 8; }
    private int gy() { return py + 58; }
    private int cardX(int k) { return gx() + (k % 2) * (CW + 8); }
    private int cardY(int k) { return gy() + (k / 2) * (CH + 5); }
    private int setY(int k) { return gy() + 26 + k * 26; }

    private void invisible(int x, int y, int w, int h, Runnable action) {
        ButtonWidget b = ButtonWidget.builder(Text.empty(), btn -> action.run())
                .dimensions(x, y, w, h).build();
        b.setAlpha(0f);
        this.addDrawableChild(b);
    }

    @Override
    protected void init() {
        px = (this.width - PW) / 2;
        py = (this.height - PH) / 2;

        int i = 0;
        for (String tab : TABS.keySet()) {
            final String t = tab;
            invisible(px + 8, py + 52 + i * 23, SIDE - 16, 20, () -> {
                currentTab = t;
                openModule = null;
                this.clearAndInit();
            });
            i++;
        }
        invisible(px + 8, py + PH - 32, SIDE - 16, 22, Config::nextAccent);

        if (openModule == null) {
            String[] mods = TABS.get(currentTab);
            for (int k = 0; k < mods.length; k++) {
                final String m = mods[k];
                int x = cardX(k), y = cardY(k);
                if (Config.DEFS.containsKey(m)) {
                    invisible(x + CW - 26, y + CH - 18, 24, 16, () -> {
                        openModule = m;
                        this.clearAndInit();
                    });
                }
                invisible(x, y, CW, CH, () -> Config.MODULES.put(m, !Config.on(m)));
            }
        } else {
            final String m = openModule;
            invisible(gx(), gy(), 80, 18, () -> {
                openModule = null;
                this.clearAndInit();
            });
            invisible(gx() + AREA_W - 40, gy() + 1, 38, 16, () -> Config.MODULES.put(m, !Config.on(m)));
            List<Config.Def> defs = Config.DEFS.get(m);
            if (defs != null) {
                for (int k = 0; k < defs.size(); k++) {
                    final Config.Def d = defs.get(k);
                    int y = setY(k);
                    invisible(gx() + AREA_W - 136, y, 68, RH, () -> Config.change(m, d, -1));
                    invisible(gx() + AREA_W - 68, y, 68, RH, () -> Config.change(m, d, 1));
                }
            }
        }
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void garland(DrawContext ctx) {
        int[] cols = {0xFFFF4D6A, 0xFF4CD98A, 0xFFFFC24C, 0xFF5CC8FF, 0xFFFF7ACC};
        long t = System.currentTimeMillis();
        int step = 20;
        int count = (PW - 16) / step + 1;
        int x0 = px + 8;
        for (int i = 0; i < count - 1; i++) {
            int x = x0 + i * step;
            for (int dx = 0; dx < step; dx++) {
                int yy = py + 2 + (int) (3 * Math.sin(Math.PI * dx / step));
                ctx.fill(x + dx, yy, x + dx + 1, yy + 1, 0xFF2A2842);
            }
        }
        for (int i = 0; i < count; i++) {
            int x = x0 + i * step;
            boolean lit = ((t / 450 + i) % 2) == 0;
            int c = cols[i % cols.length];
            if (lit) Gfx.round(ctx, x - 3, py + 2, 7, 10, Gfx.alpha(c, 0x30));
            ctx.fill(x - 1, py + 3, x + 2, py + 8, lit ? c : Gfx.alpha(c, 0x70));
        }
    }

    private void drawToggle(DrawContext ctx, int x, int y, boolean on, int acc) {
        Gfx.pill(ctx, x, y, 26, 12, on ? acc : 0xFF3A3358);
        Gfx.circle(ctx, on ? x + 19 : x + 7, y + 6, 4, 0xFFFFFFFF);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        int acc = Config.accent();

        ctx.fillGradient(0, 0, this.width, this.height, 0xB0060312, 0xC01A0B3A);
        Gfx.snow(ctx, this.width, this.height, 90, 0xC0, 0);

        for (int g = 3; g >= 1; g--) {
            Gfx.round(ctx, px - g * 2, py - g * 2, PW + g * 4, PH + g * 4, Gfx.alpha(acc, 0x10));
        }
        Gfx.round(ctx, px - 1, py - 1, PW + 2, PH + 2, Gfx.alpha(acc, 0xA0));
        Gfx.round(ctx, px, py, PW, PH, 0xF3110C22);

        // шапка
        ctx.fillGradient(px + 1, py + 1, px + PW - 1, py + 46, Gfx.alpha(acc, 0x55), Gfx.alpha(acc, 0x00));
        ctx.fill(px + 1, py + 46, px + PW - 1, py + 47, Gfx.alpha(acc, 0xB0));
        Gfx.icicles(ctx, px + 8, px + PW - 8, py + 47, 0xB0DCEBFF);
        garland(ctx);
        Gfx.circle(ctx, px + 27, py + 26, 19, Gfx.alpha(acc, 0x40));
        Gfx.logo(ctx, px + 8, py + 7, 38);
        ctx.drawTextWithShadow(this.textRenderer, "xVisuals", px + 54, py + 15, 0xFFFFFFFF);
        ctx.drawTextWithShadow(this.textRenderer, "New Year Edition  •  " + XBanVisuals.VERSION, px + 54, py + 27, Gfx.alpha(acc, 0xFF));
        String by = "by XBan";
        ctx.drawTextWithShadow(this.textRenderer, by, px + PW - this.textRenderer.getWidth(by) - 12, py + 15, 0xFF8F86B4);

        // боковая панель
        ctx.fill(px + 1, py + 49, px + SIDE, py + PH - 1, 0xFF0D0919);
        ctx.fill(px + SIDE, py + 49, px + SIDE + 1, py + PH - 1, 0xFF2A2145);

        int i = 0;
        for (String tab : TABS.keySet()) {
            int tx = px + 8, ty = py + 52 + i * 23, tw = SIDE - 16, th = 20;
            boolean sel = tab.equals(currentTab);
            boolean hov = inside(mx, my, tx, ty, tw, th);
            if (sel) {
                Gfx.pill(ctx, tx, ty, tw, th, Gfx.alpha(acc, 0x48));
                Gfx.circle(ctx, tx + 9, ty + 10, 2, acc);
            } else if (hov) {
                Gfx.pill(ctx, tx, ty, tw, th, 0x22FFFFFF);
            }
            ctx.drawTextWithShadow(this.textRenderer, tab, tx + 17, ty + 6, sel ? 0xFFFFFFFF : 0xFFA59CC8);
            i++;
        }

        int bx = px + 8, bby = py + PH - 32, bw = SIDE - 16, bh = 22;
        Gfx.pill(ctx, bx, bby, bw, bh, inside(mx, my, bx, bby, bw, bh) ? 0xFF2B2150 : 0xFF1B1536);
        Gfx.circle(ctx, bx + 13, bby + 11, 4, acc);
        ctx.drawTextWithShadow(this.textRenderer, "Цвет темы", bx + 24, bby + 7, 0xFFE0DAF5);

        if (openModule == null) {
            renderGrid(ctx, mx, my, acc);
        } else {
            renderSettings(ctx, mx, my, acc);
        }

        // сугроб снизу
        for (int x = px + 2; x < px + PW - 2; x++) {
            int hh = 3 + (int) (1.5 * Math.sin(x * 0.09) + 1.5 * Math.sin(x * 0.23 + 1));
            ctx.fill(x, py + PH - 1 - hh, x + 1, py + PH - 1, 0xF0E8F1FF);
        }

        Gfx.snow(ctx, this.width, this.height, 26, 0x90, 500);
    }

    private void renderGrid(DrawContext ctx, int mx, int my, int acc) {
        ctx.drawTextWithShadow(this.textRenderer, currentTab, gx(), py + 53 - 0, 0xFFFFFFFF);
        String hint = "Esc — закрыть";
        ctx.drawTextWithShadow(this.textRenderer, hint, gx() + AREA_W - this.textRenderer.getWidth(hint), py + 53, 0xFF6E6690);

        String[] mods = TABS.get(currentTab);
        for (int k = 0; k < mods.length; k++) {
            String m = mods[k];
            int x = cardX(k), y = cardY(k);
            boolean on = Config.on(m);
            boolean hov = inside(mx, my, x, y, CW, CH);

            Gfx.round(ctx, x, y, CW, CH, hov ? 0xFF261D48 : 0xFF1A1432);
            if (on) {
                ctx.fillGradient(x + 1, y + 1, x + CW - 1, y + CH - 1, Gfx.alpha(acc, 0x32), Gfx.alpha(acc, 0x06));
                ctx.fill(x, y + 6, x + 2, y + CH - 6, acc);
            }
            ctx.drawTextWithShadow(this.textRenderer, m, x + 9, y + 7, 0xFFFFFFFF);
            String desc = this.textRenderer.trimToWidth(DESC.getOrDefault(m, ""), CW - 40);
            ctx.drawTextWithShadow(this.textRenderer, desc, x + 9, y + 20, 0xFF857CA8);
            drawToggle(ctx, x + CW - 34, y + 7, on, acc);

            if (Config.DEFS.containsKey(m)) {
                boolean gh = inside(mx, my, x + CW - 26, y + CH - 18, 24, 16);
                int gc = gh ? 0xFFFFFFFF : 0xFF9A90C0;
                int gxx = x + CW - 22, gyy = y + CH - 15;
                ctx.fill(gxx, gyy, gxx + 14, gyy + 1, gc);
                ctx.fill(gxx, gyy + 4, gxx + 14, gyy + 5, gc);
                ctx.fill(gxx, gyy + 8, gxx + 14, gyy + 9, gc);
                ctx.fill(gxx + 9, gyy - 1, gxx + 11, gyy + 2, gc);
                ctx.fill(gxx + 3, gyy + 3, gxx + 5, gyy + 6, gc);
                ctx.fill(gxx + 8, gyy + 7, gxx + 10, gyy + 10, gc);
            }
        }
    }

    private void renderSettings(DrawContext ctx, int mx, int my, int acc) {
        String m = openModule;
        List<Config.Def> defs = Config.DEFS.get(m);
        int n = defs == null ? 0 : defs.size();

        Gfx.round(ctx, gx() - 3, gy() - 3, AREA_W + 6, 30 + n * 26 + 3, 0xFF171229);

        boolean backHov = inside(mx, my, gx(), gy(), 80, 18);
        ctx.drawTextWithShadow(this.textRenderer, "< Назад", gx() + 4, gy() + 5, backHov ? 0xFFFFFFFF : 0xFFA59CC8);
        String title = m;
        ctx.drawTextWithShadow(this.textRenderer, title, gx() + AREA_W / 2 - this.textRenderer.getWidth(title) / 2, gy() + 5, 0xFFFFFFFF);
        drawToggle(ctx, gx() + AREA_W - 34, gy() + 3, Config.on(m), acc);

        ctx.fill(gx(), gy() + 21, gx() + AREA_W, gy() + 22, Gfx.alpha(acc, 0x70));

        for (int k = 0; k < n; k++) {
            Config.Def d = defs.get(k);
            int y = setY(k);
            Gfx.round(ctx, gx(), y, AREA_W, RH, 0xFF1D1736);
            ctx.drawTextWithShadow(this.textRenderer, d.name, gx() + 8, y + 7, 0xFFFFFFFF);

            int cx = gx() + AREA_W - 136;
            boolean lh = inside(mx, my, cx, y, 68, RH);
            boolean rh = inside(mx, my, cx + 68, y, 68, RH);
            Gfx.round(ctx, cx, y + 2, 134, RH - 4, 0xFF2A2145);
            ctx.drawTextWithShadow(this.textRenderer, "<", cx + 7, y + 7, lh ? acc : 0xFF9A90C0);
            ctx.drawTextWithShadow(this.textRenderer, ">", cx + 134 - 13, y + 7, rh ? acc : 0xFF9A90C0);

            String val = d.numeric ? String.valueOf(Config.val(m, d.name)) : Config.opt(m, d.name);
            ctx.drawTextWithShadow(this.textRenderer, val, cx + 67 - this.textRenderer.getWidth(val) / 2, y + 7, 0xFFFFFFFF);
        }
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
