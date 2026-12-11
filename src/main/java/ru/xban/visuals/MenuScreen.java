package ru.xban.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class MenuScreen extends Screen {

    public MenuScreen() {
        super(Text.literal("XBanVisuals"));
    }

    private static Text label(String name) {
        boolean on = Config.on(name);
        return Text.literal((on ? "§a● " : "§c○ ") + "§f" + name + (on ? " §aВКЛ" : " §cВЫКЛ"));
    }

    @Override
    protected void init() {
        List<String> names = new ArrayList<>(Config.MODULES.keySet());
        int w = 140, h = 20, gap = 4;
        int x0 = this.width / 2 - w - 3;
        int y0 = this.height / 2 - 70;
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            int x = x0 + (i % 2) * (w + 6);
            int y = y0 + (i / 2) * (h + gap);
            ButtonWidget[] holder = new ButtonWidget[1];
            holder[0] = ButtonWidget.builder(label(name), b -> {
                Config.MODULES.put(name, !Config.on(name));
                holder[0].setMessage(label(name));
            }).dimensions(x, y, w, h).build();
            this.addDrawableChild(holder[0]);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        String title = "XBanVisuals";
        int tw = this.textRenderer.getWidth(title);
        ctx.drawTextWithShadow(this.textRenderer, title, this.width / 2 - tw / 2, this.height / 2 - 92, 0xFF6C7BFF);
        String hint = "Right Shift — закрыть/открыть меню";
        int hw = this.textRenderer.getWidth(hint);
        ctx.drawTextWithShadow(this.textRenderer, hint, this.width / 2 - hw / 2, this.height / 2 - 80, 0xFFAAAAAA);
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
