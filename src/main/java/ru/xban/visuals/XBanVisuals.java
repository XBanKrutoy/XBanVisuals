package ru.xban.visuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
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
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class XBanVisuals implements ClientModInitializer {

    private static final int WHITE = 0xFFFFFFFF;
    private static final int GRAY = 0xFFA59CC8;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    // Категорию можно создать только один раз, иначе игра падает при запуске
    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of("xvisuals", "main"));

    private KeyBinding menuKey;
    private KeyBinding zoomKey;

    private final Deque<Long> leftClicks = new ArrayDeque<>();
    private final Deque<Long> rightClicks = new ArrayDeque<>();
    private boolean prevLeft, prevRight;

    private int combo = 0;
    private long lastHitTime = 0;
    private double lastReach = 0;
    private LivingEntity lastTarget;
    private long lastTargetTime = 0;

    private LivingEntity trackedTarget;
    private float trackedHealth = 0;
    private boolean deathHandled = false;

    private final List<double[]> damagePopups = new ArrayList<>(); // {amount, startMs, xOffset}
    private final List<double[]> rings = new ArrayList<>();        // {x, y, z, age}

    private boolean prevGround = true;
    private int tickCount = 0;

    private boolean fullbrightApplied = false;
    private int welcomeTicks = -1;
    private boolean welcomedOnce = false;
    private boolean openMenuNext = false;

    private boolean zooming = false;
    private boolean prevRawKey = false;
    private int savedFov = 70;

    private float xhGap = 3f;

    @Override
    public void onInitializeClient() {
        Config.load();

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (!welcomedOnce) welcomeTicks = 120;
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            for (String name : new String[]{"xvisuals", "xv"}) {
                dispatcher.register(ClientCommandManager.literal(name).executes(ctx -> {
                    openMenuNext = true;
                    return 1;
                }));
            }
        });

        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.xvisuals.menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_CONTROL,
                CATEGORY));

        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.xvisuals.zoom",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_Z,
                CATEGORY));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (!world.isClient()) return ActionResult.PASS;
            long now = System.currentTimeMillis();
            if (entity instanceof LivingEntity le) {
                lastTarget = le;
                lastTargetTime = now;
            }
            combo++;
            lastHitTime = now;
            lastReach = player.distanceTo(entity);
            if (Config.on("Hit Bubbles")) bubbles(entity);
            return ActionResult.PASS;
        });

        // Кнопка «xVisuals» и зелёная надпись-индикатор на главном экране и в меню паузы (Esc)
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof GameMenuScreen || screen instanceof TitleScreen) {
                Screens.getButtons(screen).add(
                        ButtonWidget.builder(Text.literal("§dxVisuals"), b -> client.setScreen(new MenuScreen()))
                                .dimensions(6, 6, 110, 20).build());
                ScreenEvents.afterRender(screen).register((scr, ctx, mouseX, mouseY, tickDelta) ->
                        ctx.drawTextWithShadow(client.textRenderer, "xVisuals 1.2.0 загружен", 8, 30, 0xFF55FF55));
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.MISC_OVERLAYS,
                Identifier.of("xvisuals", "hud"),
                (ctx, tickCounter) -> renderHud(ctx));

        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, prev -> (ctx, tickCounter) -> {
            if (Config.on("Custom Crosshair")) {
                drawCrosshair(ctx);
            } else {
                prev.render(ctx, tickCounter);
            }
        });
    }

    // ------------------------------------------------------------------ tick

    private void onTick(MinecraftClient client) {
        if (openMenuNext && client.currentScreen == null && client.player != null) {
            openMenuNext = false;
            client.setScreen(new MenuScreen());
        }
        if (welcomeTicks > 0) {
            welcomeTicks--;
        } else if (welcomeTicks == 0 && client.player != null) {
            welcomeTicks = -1;
            welcomedOnce = true;
            Text msg = Text.literal("§d[xVisuals] §fзагружен. Меню: §bRight Ctrl §f(или команда §b/xvisuals§f, или кнопка §bxVisuals§f в меню Esc), зум: §bZ§f.");
            client.player.sendMessage(msg, false);
            client.player.sendMessage(Text.literal("§dxVisuals §fзагружен • меню: §bRight Ctrl"), true);
        }

        while (menuKey.wasPressed()) {
            if (client.currentScreen == null) {
                client.setScreen(new MenuScreen());
            }
        }

        // Запасной способ: Right Ctrl напрямую, даже если клавиши нет в списке управления
        boolean rawKey = GLFW.glfwGetKey(client.getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS;
        if (rawKey && !prevRawKey && client.currentScreen == null && client.player != null) {
            client.setScreen(new MenuScreen());
        }
        prevRawKey = rawKey;

        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) return;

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

        if (player.hurtTime > 0 || now - lastHitTime > 3000) combo = 0;

        // Fullbright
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

        // Zoom (удерживай Z)
        boolean zoomNow = Config.on("Zoom") && zoomKey.isPressed() && client.currentScreen == null;
        if (zoomNow && !zooming) {
            savedFov = client.options.getFov().getValue();
            zooming = true;
        }
        if (zoomNow) {
            client.options.getFov().setValue(30);
        } else if (zooming) {
            client.options.getFov().setValue(savedFov);
            zooming = false;
        }

        // No Weather (только у тебя на экране)
        if (Config.on("No Weather")) {
            client.world.setRainGradient(0f);
            client.world.setThunderGradient(0f);
        }

        trackTarget(client, now);
        effects(client, player, now);
    }

    private void trackTarget(MinecraftClient client, long now) {
        if (lastTarget == null) return;
        float hp = lastTarget.getHealth();
        if (trackedTarget != lastTarget) {
            trackedTarget = lastTarget;
            trackedHealth = hp;
            deathHandled = false;
        } else if (hp < trackedHealth - 0.05f) {
            if (Config.on("Damage Indicators")) {
                damagePopups.add(new double[]{trackedHealth - hp, now, ThreadLocalRandom.current().nextInt(-10, 24)});
            }
            trackedHealth = hp;
        } else if (hp > trackedHealth) {
            trackedHealth = hp;
        }

        if (!lastTarget.isAlive() && !deathHandled) {
            deathHandled = true;
            if (Config.on("Kill Effects") && now - lastTargetTime < 6000) {
                ThreadLocalRandom r = ThreadLocalRandom.current();
                double cx = lastTarget.getX(), cy = lastTarget.getY() + lastTarget.getHeight() / 2, cz = lastTarget.getZ();
                for (int i = 0; i < 50; i++) {
                    spark(client, ParticleTypes.TOTEM_OF_UNDYING, cx, cy, cz,
                            (r.nextDouble() - 0.5) * 0.8, r.nextDouble() * 0.6, (r.nextDouble() - 0.5) * 0.8);
                }
                for (int i = 0; i < 20; i++) {
                    spark(client, ParticleTypes.END_ROD, cx, cy, cz,
                            (r.nextDouble() - 0.5) * 0.5, r.nextDouble() * 0.5, (r.nextDouble() - 0.5) * 0.5);
                }
            }
        }
    }

    // --------------------------------------------------------------- effects

    private void spark(MinecraftClient c, ParticleEffect e, double x, double y, double z, double vx, double vy, double vz) {
        c.particleManager.addParticle(e, x, y, z, vx, vy, vz);
    }

    private void dust(MinecraftClient c, int rgb, float scale, double x, double y, double z) {
        c.particleManager.addParticle(new DustParticleEffect(rgb & 0xFFFFFF, scale), x, y, z, 0, 0, 0);
    }

    private void bubbles(Entity e) {
        MinecraftClient c = MinecraftClient.getInstance();
        ThreadLocalRandom r = ThreadLocalRandom.current();
        double cx = e.getX(), cy = e.getY() + e.getHeight() * 0.5, cz = e.getZ();
        for (int i = 0; i < 28; i++) {
            double ux = r.nextGaussian(), uy = r.nextGaussian(), uz = r.nextGaussian();
            double len = Math.max(0.001, Math.sqrt(ux * ux + uy * uy + uz * uz));
            spark(c, ParticleTypes.END_ROD, cx, cy, cz, ux / len * 0.12, uy / len * 0.12, uz / len * 0.12);
        }
    }

    private void effects(MinecraftClient client, ClientPlayerEntity p, long now) {
        tickCount++;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        int acc = Config.accent();
        boolean third = !client.options.getPerspective().isFirstPerson();
        double px = p.getX(), py = p.getY(), pz = p.getZ();
        Vec3d v = p.getVelocity();
        double hs = Math.sqrt(v.x * v.x + v.z * v.z);

        // Jump Circles
        boolean ground = p.isOnGround();
        if (Config.on("Jump Circles") && prevGround && !ground && v.y > 0.2) {
            rings.add(new double[]{px, py + 0.05, pz, 0});
        }
        prevGround = ground;
        Iterator<double[]> it = rings.iterator();
        while (it.hasNext()) {
            double[] ring = it.next();
            double rad = 0.3 + ring[3] * 0.18;
            int n = 18 + (int) (ring[3] * 2);
            for (int k = 0; k < n; k++) {
                double a = Math.PI * 2 * k / n;
                dust(client, acc, 0.8f, ring[0] + Math.cos(a) * rad, ring[1], ring[2] + Math.sin(a) * rad);
            }
            ring[3]++;
            if (ring[3] > 10) it.remove();
        }

        // Trails
        if (Config.on("Trails") && hs > 0.03) {
            for (int k = 0; k < 3; k++) {
                dust(client, acc, 1.0f, px + (r.nextDouble() - 0.5) * 0.3, py + 0.1 + r.nextDouble() * 0.5, pz + (r.nextDouble() - 0.5) * 0.3);
            }
        }

        // Particles
        if (Config.on("Particles") && tickCount % 2 == 0) {
            ParticleEffect e = r.nextInt(6) == 0 ? ParticleTypes.END_ROD : ParticleTypes.SNOWFLAKE;
            spark(client, e, px + (r.nextDouble() - 0.5) * 1.6, py + r.nextDouble() * 2.0, pz + (r.nextDouble() - 0.5) * 1.6,
                    0, -0.02, 0);
        }

        // Fireflies
        if (Config.on("Fireflies") && tickCount % 3 == 0) {
            dust(client, 0xF2E96A, 0.7f, px + (r.nextDouble() - 0.5) * 14, py + r.nextDouble() * 3, pz + (r.nextDouble() - 0.5) * 14);
        }

        // China Hat
        if (Config.on("China Hat") && third) {
            double top = py + p.getHeight() + 0.1;
            for (int k = 0; k < 7; k++) {
                double h = r.nextDouble() * 0.5;
                double rad = 0.65 * (1.0 - h / 0.5) + 0.03;
                double a = r.nextDouble() * Math.PI * 2;
                dust(client, acc, 0.9f, px + Math.cos(a) * rad, top + h, pz + Math.sin(a) * rad);
            }
        }

        // Halo
        if (Config.on("Halo") && third) {
            double y = py + p.getHeight() + 0.35;
            for (int k = 0; k < 8; k++) {
                double a = r.nextDouble() * Math.PI * 2;
                dust(client, 0xFFD866, 0.7f, px + Math.cos(a) * 0.3, y, pz + Math.sin(a) * 0.3);
            }
        }

        // Wings
        if (Config.on("Wings") && third) {
            double yaw = Math.toRadians(p.getYaw());
            double fx = -Math.sin(yaw), fz = Math.cos(yaw);
            double sx = fz, sz = -fx;
            double flap = Math.sin(tickCount * 0.12) * (ground ? 0.12 : 0.28);
            for (int k = 0; k < 10; k++) {
                int side = (k % 2 == 0) ? 1 : -1;
                int feather = r.nextInt(5);
                double t = 0.25 + r.nextDouble() * 0.75;
                double len = 1.05 - feather * 0.12;
                double ang = 0.35 + feather * 0.32 + flap;
                double lateral = 0.12 + Math.cos(ang) * len * t;
                double up = 1.25 + Math.sin(ang) * len * t;
                double back = 0.22 + lateral * 0.35;
                double wx = px + side * lateral * sx - back * fx;
                double wz = pz + side * lateral * sz - back * fz;
                dust(client, (k % 4 == 0) ? 0xFFFFFF : acc, 0.8f, wx, py + up, wz);
            }
        }

        // Target ESP
        if (Config.on("Target ESP") && lastTarget != null && lastTarget.isAlive() && now - lastTargetTime < 4000) {
            for (int k = 0; k < 3; k++) {
                double a = tickCount * 0.25 + k * 2.094;
                double rad = lastTarget.getWidth() * 0.8 + 0.2;
                double yy = lastTarget.getY() + (0.5 + 0.5 * Math.sin(tickCount * 0.12)) * lastTarget.getHeight();
                dust(client, acc, 1.0f, lastTarget.getX() + Math.cos(a) * rad, yy, lastTarget.getZ() + Math.sin(a) * rad);
            }
        }
    }

    // ------------------------------------------------------------------- HUD

    private void line(DrawContext ctx, TextRenderer tr, String s, int x, int y) {
        int w = tr.getWidth(s);
        Gfx.round(ctx, x - 3, y - 3, w + 6, 13, 0x90100B20);
        ctx.drawTextWithShadow(tr, s, x, y, WHITE);
    }

    private void drawCrosshair(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden || !client.options.getPerspective().isFirstPerson()) return;
        int cx = ctx.getScaledWindowWidth() / 2;
        int cy = ctx.getScaledWindowHeight() / 2;
        Vec3d v = client.player.getVelocity();
        boolean moving = Math.sqrt(v.x * v.x + v.z * v.z) > 0.05;
        float target = 3f + (moving ? 4f : 0f) + (client.player.handSwinging ? 2f : 0f);
        xhGap += (target - xhGap) * 0.3f;
        int g = Math.round(xhGap), len = 5, col = Config.accent();
        ctx.fill(cx - g - len, cy, cx - g, cy + 1, col);
        ctx.fill(cx + g + 1, cy, cx + g + 1 + len, cy + 1, col);
        ctx.fill(cx, cy - g - len, cx + 1, cy - g, col);
        ctx.fill(cx, cy + g + 1, cx + 1, cy + g + 1 + len, col);
        ctx.fill(cx, cy, cx + 1, cy + 1, WHITE);
    }

    private void key(DrawContext ctx, TextRenderer tr, String label, int x, int y, boolean pressed, int w) {
        Gfx.round(ctx, x, y, w, 18, pressed ? Gfx.alpha(Config.accent(), 0xE0) : 0x90100B20);
        ctx.drawTextWithShadow(tr, label, x + (w - tr.getWidth(label)) / 2, y + 5, WHITE);
    }

    private void renderHud(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || client.options.hudHidden) return;

        TextRenderer tr = client.textRenderer;
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        long now = System.currentTimeMillis();
        int acc = Config.accent();

        if (Config.on("Snowfall")) Gfx.snow(ctx, sw, sh, 45, 0xA0, 100);

        // Watermark + FPS/Ping
        boolean wmOn = Config.on("Watermark");
        boolean fpsOn = Config.on("FPS & Ping");
        int y = 4;
        if (wmOn || fpsOn) {
            String info = "";
            if (fpsOn) {
                PlayerListEntry entry = client.getNetworkHandler() != null
                        ? client.getNetworkHandler().getPlayerListEntry(player.getUuid()) : null;
                int ping = entry != null ? entry.getLatency() : 0;
                info = client.getCurrentFps() + " fps  |  " + ping + " ms";
            }
            if (wmOn) info += (info.isEmpty() ? "" : "  |  ") + LocalTime.now().format(TIME_FMT);

            if (wmOn) {
                String name = "xVisuals";
                int w = Math.max(tr.getWidth(name), tr.getWidth(info)) + 42;
                Gfx.round(ctx, 2, 2, w + 2, 32, Gfx.alpha(acc, 0x60));
                Gfx.round(ctx, 3, 3, w, 30, 0xC0110C22);
                Gfx.logo(ctx, 6, 4, 26);
                ctx.drawTextWithShadow(tr, name, 36, 9, acc);
                ctx.drawTextWithShadow(tr, info, 36, 20, GRAY);
                y = 40;
            } else {
                line(ctx, tr, info, 5, y + 1);
                y = 22;
            }
        }

        if (Config.on("Coordinates")) {
            String biome = client.world.getBiome(player.getBlockPos()).getKey()
                    .map(k -> k.getValue().getPath()).orElse("?");
            line(ctx, tr, String.format("XYZ: %.1f %.1f %.1f", player.getX(), player.getY(), player.getZ()), 5, y);
            y += 15;
            line(ctx, tr, "Биом: " + biome, 5, y);
            y += 15;
        }
        if (Config.on("Direction")) {
            String d = switch (player.getHorizontalFacing()) {
                case NORTH -> "Север";
                case SOUTH -> "Юг";
                case WEST -> "Запад";
                default -> "Восток";
            };
            line(ctx, tr, "Смотришь: " + d, 5, y);
            y += 15;
        }
        if (Config.on("CPS Counter")) {
            line(ctx, tr, "CPS: " + leftClicks.size() + " | " + rightClicks.size(), 5, y);
            y += 15;
        }
        if (Config.on("Combo Counter") && combo > 0) {
            line(ctx, tr, "Комбо: " + combo, 5, y);
            y += 15;
        }
        if (Config.on("Reach Display") && lastReach > 0 && now - lastHitTime < 5000) {
            line(ctx, tr, String.format("Дистанция удара: %.2f", lastReach), 5, y);
            y += 15;
        }

        // Keystrokes
        if (Config.on("Keystrokes")) {
            int kx = 5, ky = sh / 2 - 20;
            key(ctx, tr, "W", kx + 20, ky, client.options.forwardKey.isPressed(), 18);
            key(ctx, tr, "A", kx, ky + 20, client.options.leftKey.isPressed(), 18);
            key(ctx, tr, "S", kx + 20, ky + 20, client.options.backKey.isPressed(), 18);
            key(ctx, tr, "D", kx + 40, ky + 20, client.options.rightKey.isPressed(), 18);
            key(ctx, tr, "SPACE", kx, ky + 40, client.options.jumpKey.isPressed(), 58);
        }

        // Potion HUD
        if (Config.on("Potion HUD")) {
            int py = 5;
            for (StatusEffectInstance inst : player.getStatusEffects()) {
                if (inst.getEffectType().equals(StatusEffects.NIGHT_VISION) && Config.on("Fullbright")) continue;
                int secs = inst.getDuration() / 20;
                String s = inst.getEffectType().value().getName().getString()
                        + " " + (inst.getAmplifier() + 1) + "  " + (secs / 60) + ":" + String.format("%02d", secs % 60);
                int w = tr.getWidth(s);
                line(ctx, tr, s, sw - w - 6, py);
                py += 15;
            }
        }

        // Armor HUD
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
            int tx = sw / 2 + 16, ty = sh / 2 + 16;
            String name = lastTarget.getName().getString();
            float hp = lastTarget.getHealth();
            float max = Math.max(1f, lastTarget.getMaxHealth());
            int bw = 112;
            Gfx.round(ctx, tx - 5, ty - 5, bw + 10, 34, Gfx.alpha(acc, 0x60));
            Gfx.round(ctx, tx - 4, ty - 4, bw + 8, 32, 0xC0110C22);
            ctx.drawTextWithShadow(tr, name, tx, ty, WHITE);
            ctx.fill(tx, ty + 12, tx + bw, ty + 18, 0xFF2A2342);
            ctx.fill(tx, ty + 12, tx + (int) (bw * Math.min(1f, hp / max)), ty + 18, acc);
            ctx.drawTextWithShadow(tr, String.format("%.1f / %.1f", hp, max), tx, ty + 20, GRAY);
        }

        // Damage Indicators
        if (!damagePopups.isEmpty()) {
            Iterator<double[]> it = damagePopups.iterator();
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
                ctx.drawTextWithShadow(tr, String.format("-%.1f", d[0]), px, py, (alpha << 24) | 0xFF5555);
            }
        }
    }
}
