package ru.xban.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Новое главное меню xVisuals. */
public class XTitleScreen extends Screen {

    private static final String[] LABELS = {"Одиночная игра", "Сетевая игра", "ReallyWorld", "xVisuals", "Настройки"};
    private final long openMs = System.currentTimeMillis();
    private boolean prevDown;

    public XTitleScreen() {
        super(Text.literal("xVisuals"));
    }

    @Override
    protected void init() {
        long w = MinecraftClient.getInstance().getWindow().getHandle();
        prevDown = GLFW.glfwGetMouseButton(w, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }

    private void background(DrawContext ctx, int acc, double t) {
        int w = this.width, h = this.height;
        int top = Gfx.lerpColor(0x070510, acc & 0xFFFFFF, 0.10);
        ctx.fillGradient(0, 0, w, h, 0xFF000000 | top, 0xFF020208);

        int cx = w / 2;
        // свечение сверху
        for (int i = 6; i >= 1; i--) {
            Gfx.circle(ctx, cx, -8, 20 + i * 18, Gfx.alpha(acc, 6 + (6 - i) * 2));
        }
        // лучи света
        int rays = 14;
        for (int k = 0; k < rays; k++) {
            double ang = (k - (rays - 1) / 2.0) * 0.085 + Math.sin(t * 0.35 + k * 1.3) * 0.025;
            double slope = Math.tan(ang);
            double base = 26 + 20 * (0.5 + 0.5 * Math.sin(t * 0.7 + k));
            for (int y = 0; y < h; y += 3) {
                double x = cx + slope * (y + 10);
                double half = 1 + y * 0.012 * (1 + 0.5 * Math.sin(k));
                double fade = Math.pow(Math.max(0, 1 - y / (h * 0.95)), 1.6);
                int a = (int) (base * fade);
                if (a < 2) continue;
                ctx.fill((int) (x - half), y, (int) (x + half) + 1, y + 3, Gfx.alpha(Gfx.lerpColor(acc & 0xFFFFFF, 0xFFFFFF, 0.35), a));
            }
        }
        // плавающая пыль
        for (int i = 0; i < 70; i++) {
            double x = frac(i * 0.61803398875) * w + Math.sin(t * 0.4 + i) * 10;
            double y = h - ((t * 8 * (0.5 + frac(i * 0.37)) + i * 37) % (h + 10));
            int a = (int) (40 + Math.sin(t * 1.3 + i) * 30);
            ctx.fill((int) x, (int) y, (int) x + 1, (int) y + 1, Gfx.alpha(0xFFFFFF, a));
        }
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        double t = (System.currentTimeMillis() - openMs) / 1000.0 + 100;
        int acc = Config.accent();
        MinecraftClient mc = MinecraftClient.getInstance();

        background(ctx, acc, t);
        int cx = this.width / 2;

        double open = Math.min(1.0, (System.currentTimeMillis() - openMs) / 700.0);
        double eo = 1 - Math.pow(1 - open, 3);

        // логотип
        int logo = 64;
        int logoY = (int) (this.height * 0.12 + Math.sin(t * 1.2) * 2 - (1 - eo) * 16);
        for (int i = 4; i >= 1; i--) Gfx.circle(ctx, cx, logoY + logo / 2, 30 + i * 6, Gfx.alpha(acc, 8));
        Gfx.logo(ctx, cx - logo / 2, logoY, logo);
        String title = "xVisuals";
        ctx.drawTextWithShadow(this.textRenderer, title, cx - this.textRenderer.getWidth(title) / 2, logoY + logo + 4, 0xFFFFFFFF);
        String sub = "New Year Edition";
        ctx.drawTextWithShadow(this.textRenderer, sub, cx - this.textRenderer.getWidth(sub) / 2, logoY + logo + 15, Gfx.alpha(acc, 0xFF));

        // кнопки
        int bw = 190, bh = 24, gap = 7;
        int y0 = logoY + logo + 38;
        boolean down = GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean click = down && !prevDown && System.currentTimeMillis() - openMs > 250;
        prevDown = down;

        for (int i = 0; i < LABELS.length; i++) {
            double delay = Math.max(0, Math.min(1, ((System.currentTimeMillis() - openMs) / 1000.0 - 0.12 * i) / 0.45));
            double ease = 1 - Math.pow(1 - delay, 3);
            int y = y0 + i * (bh + gap) + (int) ((1 - ease) * 18);
            int x = cx - bw / 2;
            int w = (i == 4) ? bw - bh - 6 : bw;
            boolean hov = Gfx.inside(mx, my, x, y, w, bh) && delay > 0.8;
            float hv = Anim.value("title." + i, hov, 0.15);
            drawButton(ctx, x, y, w, bh, LABELS[i], hv, acc);
            if (click && hov) onButton(i);
            if (i == 4) {
                int qx = x + w + 6;
                boolean qh = Gfx.inside(mx, my, qx, y, bh, bh) && delay > 0.8;
                float qv = Anim.value("title.q", qh, 0.15);
                drawButton(ctx, qx, y, bh, bh, "x", qv, 0xFFFF4D6A);
                if (click && qh) mc.scheduleStop();
            }
        }

        String foot = "xVisuals " + XBanVisuals.VERSION + "  •  by XBan";
        ctx.drawTextWithShadow(this.textRenderer, foot, 8, this.height - 14, 0xFF6C6C7C);
        String nick = Rw.displayNick(mc.getSession().getUsername());
        ctx.drawTextWithShadow(this.textRenderer, nick, this.width - this.textRenderer.getWidth(nick) - 8, this.height - 14, 0xFF9A9AAA);
    }

    private void drawButton(DrawContext ctx, int x, int y, int w, int h, String label, float hv, int acc) {
        if (hv > 0.02f) Gfx.round(ctx, x - 2, y - 2, w + 4, h + 4, Gfx.alpha(acc, (int) (hv * 0x40)));
        Gfx.round(ctx, x, y, w, h, Gfx.alpha(Gfx.lerpColor(0x30303C, acc & 0xFFFFFF, hv), (int) (0x60 + hv * 0x90)));
        Gfx.round(ctx, x + 1, y + 1, w - 2, h - 2, Gfx.lerpColor(0x10101A, Gfx.lerpColor(0x10101A, acc & 0xFFFFFF, 0.25), hv) | 0xE0000000);
        int col = Gfx.lerpColor(0xB8B8C8, 0xFFFFFF, hv);
        ctx.drawTextWithShadow(this.textRenderer, label, x + (w - this.textRenderer.getWidth(label)) / 2, y + (h - 8) / 2 + 1, 0xFF000000 | col);
        if (hv > 0.02f) ctx.fill(x + w / 2 - (int) (hv * (w / 2 - 6)), y + h - 2, x + w / 2 + (int) (hv * (w / 2 - 6)), y + h - 1, Gfx.alpha(acc, 0xB0));
    }

    private void onButton(int i) {
        MinecraftClient mc = MinecraftClient.getInstance();
        switch (i) {
            case 0 -> mc.setScreen(new SelectWorldScreen(this));
            case 1 -> mc.setScreen(new MultiplayerScreen(this));
            case 2 -> ConnectScreen.connect(this, mc, ServerAddress.parse("mc.reallyworld.ru"),
                    new ServerInfo("ReallyWorld", "mc.reallyworld.ru", ServerInfo.ServerType.OTHER), false, null);
            case 3 -> mc.setScreen(new MenuScreen());
            default -> mc.setScreen(new OptionsScreen(this, mc.options));
        }
    }
}
