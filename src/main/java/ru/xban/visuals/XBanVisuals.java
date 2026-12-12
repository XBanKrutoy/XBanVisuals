package ru.xban.visuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.text.Text;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;

public class XBanVisuals implements ClientModInitializer {

    private static final int WHITE = 0xFFFFFFFF;

    private KeyBinding menuKey;

    private final Deque<Long> leftClicks = new ArrayDeque<>();
    private final Deque<Long> rightClicks = new ArrayDeque<>();
    private boolean prevLeft, prevRight;

    private int combo = 0;
    private long lastHitTime = 0;
    private double lastReach = 0;
    private LivingEntity lastTarget;
    private long lastTargetTime = 0;

    private boolean fullbrightApplied = false;
    private boolean pendingWelcome = false;
    private boolean openMenuNext = false;

    @Override
    public void onInitializeClient() {
        Config.load();

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> pendingWelcome = true);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("xbanvisuals").executes(ctx -> {
                    openMenuNext = true;
                    return 1;
                })));

        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.xbanvisuals.menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.create(Identifier.of("xbanvisuals", "main"))));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            long now = System.currentTimeMillis();
            if (entity instanceof LivingEntity le) {
                lastTarget = le;
                lastTargetTime = now;
            }
            combo++;
            lastHitTime = now;
            lastReach = player.distanceTo(entity);
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.MISC_OVERLAYS,
                Identifier.of("xbanvisuals", "hud"),
                (ctx, tickCounter) -> renderHud(ctx));
    }

    private void onTick(MinecraftClient client) {
        if (openMenuNext && client.currentScreen == null && client.player != null) {
            openMenuNext = false;
            client.setScreen(new MenuScreen());
        }
        if (pendingWelcome && client.player != null) {
            pendingWelcome = false;
            client.player.sendMessage(Text.literal("§9[XBanVisuals] §fзагружен. Меню: §bRight Shift §f(или команда §b/xbanvisuals§f). Клавишу можно сменить в Настройки → Управление."), false);
        }

        while (menuKey.wasPressed()) {
            if (client.currentScreen instanceof MenuScreen) {
                client.setScreen(null);
            } else if (client.currentScreen == null) {
                client.setScreen(new MenuScreen());
            }
        }

        ClientPlayerEntity player = client.player;
        if (player == null) return;

        long now = System.currentTimeMillis();

        // CPS
        boolean left = client.options.attackKey.isPressed();
        boolean right = client.options.useKey.isPressed();
        if (client.currentScreen == null) {
            if (left && !prevLeft) leftClicks.add(now);
            if (right && !prevRight) rightClicks.add(now);
        }
        prevLeft = left;
        prevRight = right;
        while (!leftClicks.isEmpty() && now - leftClicks.peekFirst() > 1000) leftClicks.pollFirst();
        while (!rightClicks.isEmpty() && now - rightClicks.peekFirst() > 1000) rightClicks.pollFirst();

        // Combo сбрасывается, если по тебе попали или давно не бил
        if (player.hurtTime > 0 || now - lastHitTime > 3000) combo = 0;

        // Fullbright (визуальный ночной эффект, только у тебя на экране)
        if (Config.on("Fullbright")) {
            StatusEffectInstance cur = player.getStatusEffect(StatusEffects.NIGHT_VISION);
            if (cur == null || cur.getDuration() < 220) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 1000, 0, false, false, false));
            }
            fullbrightApplied = true;
        } else if (fullbrightApplied) {
            player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            fullbrightApplied = false;
        }
    }

    private void line(DrawContext ctx, TextRenderer tr, String s, int x, int y) {
        int w = tr.getWidth(s);
        ctx.fill(x - 2, y - 2, x + w + 2, y + 10, 0x80000000);
        ctx.drawTextWithShadow(tr, s, x, y, WHITE);
    }

    private void renderHud(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || client.options.hudHidden) return;

        TextRenderer tr = client.textRenderer;
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        long now = System.currentTimeMillis();

        // Watermark + FPS/Ping
        StringBuilder wm = new StringBuilder();
        if (Config.on("Watermark")) wm.append("XBanVisuals");
        if (Config.on("FPS & Ping")) {
            PlayerListEntry entry = client.getNetworkHandler() != null
                    ? client.getNetworkHandler().getPlayerListEntry(player.getUuid()) : null;
            int ping = entry != null ? entry.getLatency() : 0;
            if (wm.length() > 0) wm.append(" | ");
            wm.append(client.getCurrentFps()).append(" fps | ").append(ping).append(" ms");
        }
        int y = 4;
        if (wm.length() > 0) {
            String s = wm.toString();
            int w = tr.getWidth(s);
            ctx.fill(2, 2, 2 + w + 6, 14, 0xA0000000);
            ctx.fill(2, 2, 4, 14, Config.accent());
            ctx.drawTextWithShadow(tr, s, 6, 4, Config.on("Watermark") ? Config.accent() : WHITE);
            y = 20;
        }

        if (Config.on("Coordinates")) {
            String biome = client.world.getBiome(player.getBlockPos()).getKey()
                    .map(k -> k.getValue().getPath()).orElse("?");
            line(ctx, tr, String.format("XYZ: %.1f %.1f %.1f", player.getX(), player.getY(), player.getZ()), 4, y);
            y += 13;
            line(ctx, tr, "Биом: " + biome, 4, y);
            y += 13;
        }
        if (Config.on("Direction")) {
            String d = switch (player.getHorizontalFacing()) {
                case NORTH -> "Север";
                case SOUTH -> "Юг";
                case WEST -> "Запад";
                default -> "Восток";
            };
            line(ctx, tr, "Смотришь: " + d, 4, y);
            y += 13;
        }
        if (Config.on("CPS Counter")) {
            line(ctx, tr, "CPS: " + leftClicks.size() + " | " + rightClicks.size(), 4, y);
            y += 13;
        }
        if (Config.on("Combo Counter") && combo > 0) {
            line(ctx, tr, "Комбо: " + combo, 4, y);
            y += 13;
        }
        if (Config.on("Reach Display") && lastReach > 0 && now - lastHitTime < 5000) {
            line(ctx, tr, String.format("Дистанция удара: %.2f", lastReach), 4, y);
            y += 13;
        }

        // Keystrokes
        if (Config.on("Keystrokes")) {
            int kx = 4, ky = sh / 2 - 20;
            key(ctx, tr, "W", kx + 20, ky, client.options.forwardKey.isPressed(), 18);
            key(ctx, tr, "A", kx, ky + 20, client.options.leftKey.isPressed(), 18);
            key(ctx, tr, "S", kx + 20, ky + 20, client.options.backKey.isPressed(), 18);
            key(ctx, tr, "D", kx + 40, ky + 20, client.options.rightKey.isPressed(), 18);
            key(ctx, tr, "SPACE", kx, ky + 40, client.options.jumpKey.isPressed(), 58);
        }

        // Potion HUD (справа сверху)
        if (Config.on("Potion HUD")) {
            int py = 4;
            for (StatusEffectInstance inst : player.getStatusEffects()) {
                if (inst.getEffectType().equals(StatusEffects.NIGHT_VISION) && Config.on("Fullbright")) continue;
                int secs = inst.getDuration() / 20;
                String s = inst.getEffectType().value().getName().getString()
                        + " " + (inst.getAmplifier() + 1) + "  " + (secs / 60) + ":" + String.format("%02d", secs % 60);
                int w = tr.getWidth(s);
                line(ctx, tr, s, sw - w - 6, py);
                py += 13;
            }
        }

        // Armor HUD (справа по центру)
        if (Config.on("Armor HUD")) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            int ay = sh / 2 - 30;
            for (EquipmentSlot slot : slots) {
                ItemStack st = player.getEquippedStack(slot);
                if (st.isEmpty()) continue;
                ctx.drawItem(st, sw - 60, ay);
                if (st.getMaxDamage() > 0) {
                    int left = st.getMaxDamage() - st.getDamage();
                    ctx.drawTextWithShadow(tr, String.valueOf(left), sw - 40, ay + 4, WHITE);
                }
                ay += 18;
            }
        }

        // Target HUD
        if (Config.on("Target HUD") && lastTarget != null && now - lastTargetTime < 4000 && lastTarget.isAlive()) {
            int tx = sw / 2 + 14, ty = sh / 2 + 14;
            String name = lastTarget.getName().getString();
            float hp = lastTarget.getHealth();
            float max = Math.max(1f, lastTarget.getMaxHealth());
            int bw = 110;
            ctx.fill(tx - 3, ty - 3, tx + bw + 3, ty + 26, 0xA0000000);
            ctx.drawTextWithShadow(tr, name, tx, ty, WHITE);
            ctx.fill(tx, ty + 12, tx + bw, ty + 18, 0xFF333333);
            ctx.fill(tx, ty + 12, tx + (int) (bw * Math.min(1f, hp / max)), ty + 18, Config.accent());
            ctx.drawTextWithShadow(tr, String.format("%.1f / %.1f", hp, max), tx, ty + 19, 0xFFAAAAAA);
        }
    }

    private void key(DrawContext ctx, TextRenderer tr, String label, int x, int y, boolean pressed, int w) {
        ctx.fill(x, y, x + w, y + 18, pressed ? 0xB0FFFFFF : 0x80000000);
        int c = pressed ? 0xFF000000 : WHITE;
        ctx.drawTextWithShadow(tr, label, x + (w - tr.getWidth(label)) / 2, y + 5, c);
    }
}
