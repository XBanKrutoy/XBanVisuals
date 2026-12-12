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
        TABS.put("Инфо", new String[]{"Watermark", "FPS & Ping", "Coordinates", "Direction"});
        TABS.put("Бой", new String[]{"CPS Counter", "Combo Counter", "Reach Display", "Target HUD", "Keystrokes"});
        TABS.put("Экипировка", new String[]{"Armor HUD", "Potion HUD"});
        TABS.put("Мир", new String[]{"Fullbright"});

        DESC.put("Watermark", "Название мода в углу экрана");
        DESC.put("FPS & Ping", "Кадры в секунду и задержка");
        DESC.put("Coordinates", "Координаты XYZ и биом");
        DESC.put("Direction", "Сторона света, куда смотришь");
        DESC.put("CPS Counter", "Клики в секунду (ЛКМ | ПКМ)");
        DESC.put("Combo Counter", "Серия ударов подряд");
        DESC.put("Reach Display", "Дистанция последнего удара");
        DESC.put("Target HUD", "Здоровье противника");
        DESC.put("Keystrokes", "Клавиши WASD и пробел");
        DESC.put("Armor HUD", "Броня и её прочность");
        DESC.put("Potion HUD", "Эффекты зелий и время");
        DESC.put("Fullbright", "Яркость без факелов");
    }

    private static String currentTab = "Инфо";

    private static final int PW = 390, PH = 252, SIDE = 96, ROW_H = 32, ROW_GAP = 4;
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

    @Override
    protected void init() {
        px = (this.width - PW) / 2;
        py = (this.height - PH) / 2;

        int i = 0;
        for (String tab : TABS.keySet()) {
            final String t = tab;
            invisible(px + 8, py + 46 + i * 28, SIDE - 16, 24, () -> {
                currentTab = t;
                this.clearAndInit();
            });
            i++;
        }

        invisible(px + 8, py + PH - 34, SIDE - 16, 24, Config::nextAccent);

        String[] mods = TABS.get(currentTab);
        for (int r = 0; r < mods.length; r++) {
            final String m = mods[r];
            invisible(rowX(), rowY(r), rowW(), ROW_H, () -> Config.MODULES.put(m, !Config.on(m)));
        }
    }

    private int rowX() { return px + SIDE + 10; }
    private int rowW() { return PW - SIDE - 20; }
    private int rowY(int i) { return py + 46 + i * (ROW_H + ROW_GAP); }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static int alpha(int color, int a) {
        return (a << 24) | (color & 0xFFFFFF);
    }

    private static void round(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 2, y, x + w - 2, y + h, color);
        ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
        ctx.fill(x, y + 2, x + w, y + h - 2, color);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        int acc = Config.accent();

        // тень и основа панели
        round(ctx, px - 2, py - 2, PW + 4, PH + 4, 0x50000000);
        round(ctx, px, py, PW, PH, 0xF2111119);

        // шапка
        ctx.fillGradient(px + 1, py + 1, px + PW - 1, py + 34, alpha(acc, 0x48), 0x00111119);
        ctx.fill(px + 1, py + 34, px + PW - 1, py + 35, alpha(acc, 0xB0));
        ctx.fill(px + 10, py + 10, px + 13, py + 24, acc);
        ctx.drawTextWithShadow(this.textRenderer, "XBanVisuals", px + 19, py + 11, 0xFFFFFFFF);
        String by = "by XBan  •  1.21.11";
        ctx.drawTextWithShadow(this.textRenderer, by, px + PW - this.textRenderer.getWidth(by) - 12, py + 11, 0xFF8A8A9A);

        // боковая панель
        ctx.fill(px + 1, py + 35, px + SIDE, py + PH - 1, 0xFF0D0D14);
        ctx.fill(px + SIDE, py + 35, px + SIDE + 1, py + PH - 1, 0xFF22222E);

        int i = 0;
        for (String tab : TABS.keySet()) {
            int tx = px + 8, ty = py + 46 + i * 28, tw = SIDE - 16, th = 24;
            boolean sel = tab.equals(currentTab);
            boolean hov = inside(mx, my, tx, ty, tw, th);
            if (sel) {
                round(ctx, tx, ty, tw, th, alpha(acc, 0x40));
                ctx.fill(tx, ty + 4, tx + 2, ty + th - 4, acc);
            } else if (hov) {
                round(ctx, tx, ty, tw, th, 0x20FFFFFF);
            }
            ctx.drawTextWithShadow(this.textRenderer, tab, tx + 10, ty + 8, sel ? 0xFFFFFFFF : 0xFF9A9AAC);
            i++;
        }

        // кнопка смены цвета
        int bx = px + 8, by2 = py + PH - 34, bw = SIDE - 16, bh = 24;
        round(ctx, bx, by2, bw, bh, inside(mx, my, bx, by2, bw, bh) ? 0xFF262636 : 0xFF1A1A26);
        ctx.fill(bx + 9, by2 + 9, bx + 15, by2 + 15, acc);
        ctx.drawTextWithShadow(this.textRenderer, "Цвет темы", bx + 21, by2 + 8, 0xFFDDDDE8);

        // карточки функций
        String[] mods = TABS.get(currentTab);
        for (int r = 0; r < mods.length; r++) {
            String m = mods[r];
            int x = rowX(), y = rowY(r), w = rowW();
            boolean on = Config.on(m);
            boolean hov = inside(mx, my, x, y, w, ROW_H);

            round(ctx, x, y, w, ROW_H, hov ? 0xFF1F1F2D : 0xFF181822);
            if (on) ctx.fill(x, y + 5, x + 2, y + ROW_H - 5, acc);
            ctx.drawTextWithShadow(this.textRenderer, m, x + 11, y + 7, 0xFFFFFFFF);
            ctx.drawTextWithShadow(this.textRenderer, DESC.getOrDefault(m, ""), x + 11, y + 19, 0xFF7C7C8E);

            // переключатель
            int sx = x + w - 40, sy = y + 9;
            round(ctx, sx, sy, 28, 14, on ? acc : 0xFF3A3A4A);
            int kx = on ? sx + 16 : sx + 2;
            round(ctx, kx, sy + 2, 10, 10, 0xFFFFFFFF);
        }

        String hint = "Esc — закрыть  •  клавишу меню меняй в Управлении";
        ctx.drawTextWithShadow(this.textRenderer, hint, rowX(), py + PH - 14, 0xFF5E5E70);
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
