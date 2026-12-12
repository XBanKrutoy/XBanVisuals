package ru.xban.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.LinkedHashMap;
import java.util.Map;

public class MenuScreen extends Screen {

    private static final Map<String, String[]> TABS = new LinkedHashMap<>();
    private static final Map<String, String> DESC = new LinkedHashMap<>();

    static {
        TABS.put("Инфо", new String[]{"Watermark", "FPS & Ping", "Coordinates", "Direction", "Keystrokes", "Snowfall"});
        TABS.put("Бой", new String[]{"CPS Counter", "Combo Counter", "Reach Display", "Target HUD", "Damage Indicators", "Custom Crosshair"});
        TABS.put("Экипировка", new String[]{"Armor HUD", "Potion HUD"});
        TABS.put("Эффекты", new String[]{"Jump Circles", "Trails", "Hit Bubbles", "Particles", "Kill Effects", "Fireflies"});
        TABS.put("Косметика", new String[]{"China Hat", "Halo", "Wings", "Target ESP"});
        TABS.put("Мир", new String[]{"Fullbright", "Zoom", "No Weather"});

        DESC.put("Watermark", "Логотип, название и время");
        DESC.put("FPS & Ping", "Кадры в секунду и задержка");
        DESC.put("Coordinates", "Координаты XYZ и биом");
        DESC.put("Direction", "Сторона света, куда смотришь");
        DESC.put("Keystrokes", "Клавиши WASD и пробел");
        DESC.put("Snowfall", "Падающий снег на экране");
        DESC.put("CPS Counter", "Клики в секунду (ЛКМ | ПКМ)");
        DESC.put("Combo Counter", "Серия ударов подряд");
        DESC.put("Reach Display", "Дистанция последнего удара");
        DESC.put("Target HUD", "Ник и здоровье цели");
        DESC.put("Damage Indicators", "Вылетающие цифры урона");
        DESC.put("Custom Crosshair", "Свой прицел цвета темы");
        DESC.put("Armor HUD", "Броня и её прочность");
        DESC.put("Potion HUD", "Эффекты зелий и время");
        DESC.put("Jump Circles", "Круги под ногами при прыжке");
        DESC.put("Trails", "Светящийся шлейф при беге");
        DESC.put("Hit Bubbles", "Сфера искр при ударе");
        DESC.put("Particles", "Снежинки и искры вокруг тебя");
        DESC.put("Kill Effects", "Взрыв частиц при убийстве");
        DESC.put("Fireflies", "Светлячки вокруг игрока");
        DESC.put("China Hat", "Китайская шляпа из частиц");
        DESC.put("Halo", "Светящийся нимб над головой");
        DESC.put("Wings", "Крылья из частиц за спиной");
        DESC.put("Target ESP", "Кольцо вокруг твоей цели");
        DESC.put("Fullbright", "Яркость без факелов");
        DESC.put("Zoom", "Приближение на клавишу Z");
        DESC.put("No Weather", "Убрать дождь и грозу у себя");
    }

    private static String currentTab = "Инфо";

    private static final int PW = 400, PH = 250, SIDE = 106, HEAD = 46, ROW_H = 25, ROW_STEP = 28;
    private int px, py;

    public MenuScreen() {
        super(Text.literal("XBanVisuals"));
    }

    private void invisible(int x, int y, int w, int h, Runnable action) {
        ButtonWidget b = ButtonWidget.builder(Text.empty(), btn -> action.run())
                .dimensions(x, y, w, h).build();
        b.setAlpha(0f);
        this.addDrawableChild(b);
    }

    private int rowX() { return px + SIDE + 10; }
    private int rowW() { return PW - SIDE - 20; }
    private int rowY(int i) { return py + 68 + i * ROW_STEP; }

    @Override
    protected void init() {
        px = (this.width - PW) / 2;
        py = (this.height - PH) / 2;

        int i = 0;
        for (String tab : TABS.keySet()) {
            final String t = tab;
            invisible(px + 7, py + 54 + i * 26, SIDE - 14, 22, () -> {
                currentTab = t;
                this.clearAndInit();
            });
            i++;
        }
        invisible(px + 7, py + PH - 34, SIDE - 14, 22, Config::nextAccent);

        String[] mods = TABS.get(currentTab);
        for (int r = 0; r < mods.length; r++) {
            final String m = mods[r];
            invisible(rowX(), rowY(r), rowW(), ROW_H, () -> Config.MODULES.put(m, !Config.on(m)));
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

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        int acc = Config.accent();

        // ночной фон и снег
        ctx.fillGradient(0, 0, this.width, this.height, 0xB0060312, 0xC01A0B3A);
        Gfx.snow(ctx, this.width, this.height, 90, 0xC0, 0);

        // свечение и панель
        for (int g = 3; g >= 1; g--) {
            Gfx.round(ctx, px - g * 2, py - g * 2, PW + g * 4, PH + g * 4, Gfx.alpha(acc, 0x10));
        }
        Gfx.round(ctx, px - 1, py - 1, PW + 2, PH + 2, Gfx.alpha(acc, 0xA0));
        Gfx.round(ctx, px, py, PW, PH, 0xF3110C22);

        // шапка
        ctx.fillGradient(px + 1, py + 1, px + PW - 1, py + HEAD, Gfx.alpha(acc, 0x55), Gfx.alpha(acc, 0x00));
        ctx.fill(px + 1, py + HEAD, px + PW - 1, py + HEAD + 1, Gfx.alpha(acc, 0xB0));
        Gfx.icicles(ctx, px + 8, px + PW - 8, py + HEAD + 1, 0xB0DCEBFF);
        garland(ctx);
        Gfx.logo(ctx, px + 8, py + 6, 38);
        ctx.drawTextWithShadow(this.textRenderer, "XBanVisuals", px + 52, py + 15, 0xFFFFFFFF);
        ctx.drawTextWithShadow(this.textRenderer, "New Year Edition  •  1.21.11", px + 52, py + 27, Gfx.alpha(acc, 0xFF));
        String by = "by XBan";
        ctx.drawTextWithShadow(this.textRenderer, by, px + PW - this.textRenderer.getWidth(by) - 12, py + 15, 0xFF8F86B4);

        // боковая панель
        ctx.fill(px + 1, py + HEAD + 8, px + SIDE, py + PH - 1, 0xFF0D0919);
        ctx.fill(px + SIDE, py + HEAD + 8, px + SIDE + 1, py + PH - 1, 0xFF2A2145);

        int i = 0;
        for (String tab : TABS.keySet()) {
            int tx = px + 7, ty = py + 54 + i * 26, tw = SIDE - 14, th = 22;
            boolean sel = tab.equals(currentTab);
            boolean hov = inside(mx, my, tx, ty, tw, th);
            if (sel) {
                Gfx.round(ctx, tx, ty, tw, th, Gfx.alpha(acc, 0x48));
                ctx.fill(tx, ty + 4, tx + 2, ty + th - 4, acc);
            } else if (hov) {
                Gfx.round(ctx, tx, ty, tw, th, 0x22FFFFFF);
            }
            ctx.drawTextWithShadow(this.textRenderer, tab, tx + 11, ty + 7, sel ? 0xFFFFFFFF : 0xFFA59CC8);
            i++;
        }

        // кнопка смены цвета
        int bx = px + 7, bby = py + PH - 34, bw = SIDE - 14, bh = 22;
        Gfx.round(ctx, bx, bby, bw, bh, inside(mx, my, bx, bby, bw, bh) ? 0xFF2B2150 : 0xFF1B1536);
        ctx.fill(bx + 9, bby + 8, bx + 15, bby + 14, acc);
        ctx.drawTextWithShadow(this.textRenderer, "Цвет темы", bx + 21, bby + 7, 0xFFE0DAF5);

        // заголовок вкладки
        ctx.drawTextWithShadow(this.textRenderer, currentTab, rowX(), py + HEAD + 12, 0xFFFFFFFF);
        ctx.fill(rowX(), py + HEAD + 23, rowX() + 24, py + HEAD + 24, acc);
        String esc = "Esc — закрыть";
        ctx.drawTextWithShadow(this.textRenderer, esc, rowX() + rowW() - this.textRenderer.getWidth(esc), py + HEAD + 12, 0xFF6E6690);

        // карточки функций
        String[] mods = TABS.get(currentTab);
        for (int r = 0; r < mods.length; r++) {
            String m = mods[r];
            int x = rowX(), y = rowY(r), w = rowW();
            boolean on = Config.on(m);
            boolean hov = inside(mx, my, x, y, w, ROW_H);

            Gfx.round(ctx, x, y, w, ROW_H, hov ? 0xFF261D48 : 0xFF1A1432);
            if (on) {
                ctx.fill(x, y + 5, x + 2, y + ROW_H - 5, acc);
                ctx.fillGradient(x + 2, y + 1, x + 60, y + ROW_H - 1, Gfx.alpha(acc, 0x22), Gfx.alpha(acc, 0x00));
            }
            ctx.drawTextWithShadow(this.textRenderer, m, x + 10, y + 4, 0xFFFFFFFF);
            ctx.drawTextWithShadow(this.textRenderer, DESC.getOrDefault(m, ""), x + 10, y + 14, 0xFF857CA8);

            int sx = x + w - 38, sy = y + 6;
            Gfx.round(ctx, sx, sy, 26, 13, on ? acc : 0xFF3A3358);
            Gfx.round(ctx, on ? sx + 15 : sx + 2, sy + 2, 9, 9, 0xFFFFFFFF);
        }

        // сугроб снизу
        for (int x = px + 2; x < px + PW - 2; x++) {
            int hh = 3 + (int) (1.5 * Math.sin(x * 0.09) + 1.5 * Math.sin(x * 0.23 + 1));
            ctx.fill(x, py + PH - 1 - hh, x + 1, py + PH - 1, 0xF0E8F1FF);
        }

        // снег поверх всего
        Gfx.snow(ctx, this.width, this.height, 26, 0x90, 500);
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
