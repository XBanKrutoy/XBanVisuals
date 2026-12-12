package ru.xban.visuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class XBanVisuals implements ClientModInitializer {

    static final String VERSION = "2.0.0";

    // Категорию можно создать только один раз, иначе игра падает при запуске
    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of("xvisuals", "main"));

    private KeyBinding menuKey;
    private KeyBinding zoomKey;

    // состояние, которым пользуются Hud и Fx
    final Deque<Long> leftClicks = new ArrayDeque<>();
    final Deque<Long> rightClicks = new ArrayDeque<>();
    boolean prevLeft, prevRight;
    int combo = 0;
    long lastHitTime = 0;
    double lastReach = 0;
    LivingEntity lastTarget;
    long lastTargetTime = 0;
    boolean prevGround = true;
    final List<double[]> damagePopups = new ArrayList<>(); // {урон, время, смещение}

    private LivingEntity trackedTarget;
    private float trackedHealth = 0;
    private boolean deathHandled = false;

    private int tickCount = 0;
    private boolean fullbrightApplied = false;
    private int welcomeTicks = -1;
    private boolean welcomedOnce = false;
    private boolean openMenuNext = false;
    private boolean zooming = false;
    private int savedFov = 70;
    private boolean prevRawKey = false;

    private final Fx fx = new Fx(this);

    @Override
    public void onInitializeClient() {
        Config.load();

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            fx.reset();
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
                "key.xvisuals.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_CONTROL, CATEGORY));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.xvisuals.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY));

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
            if (Config.on("Hit Bubbles")) fx.hit(entity);
            return ActionResult.PASS;
        });

        // Кнопка «xVisuals» и зелёная надпись-индикатор на главном экране и в меню паузы (Esc)
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof GameMenuScreen || screen instanceof TitleScreen) {
                Screens.getButtons(screen).add(
                        ButtonWidget.builder(Text.literal("§dxVisuals"), b -> client.setScreen(new MenuScreen()))
                                .dimensions(6, 6, 110, 20).build());
                ScreenEvents.afterRender(screen).register((scr, ctx, mouseX, mouseY, tickDelta) ->
                        ctx.drawTextWithShadow(client.textRenderer, "xVisuals " + VERSION + " загружен", 8, 30, 0xFF55FF55));
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.MISC_OVERLAYS,
                Identifier.of("xvisuals", "hud"),
                (ctx, tickCounter) -> Hud.render(ctx, this));

        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, prev -> (ctx, tickCounter) -> {
            if (Config.on("Custom Crosshair")) {
                Hud.crosshair(ctx);
            } else {
                prev.render(ctx, tickCounter);
            }
        });
    }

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
            client.player.sendMessage(Text.literal("§d[xVisuals] §fзагружен. Меню: §bRight Ctrl §f(или команда §b/xvisuals§f, или кнопка §bxVisuals§f в меню Esc), зум: §bZ§f."), false);
            client.player.sendMessage(Text.literal("§dxVisuals §fзагружен • меню: §bRight Ctrl"), true);
        }

        while (menuKey.wasPressed()) {
            if (client.currentScreen == null) client.setScreen(new MenuScreen());
        }

        // Запасной способ: Right Ctrl напрямую, даже если клавиши нет в списке управления
        boolean rawKey = GLFW.glfwGetKey(client.getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS;
        if (rawKey && !prevRawKey && client.currentScreen == null && client.player != null) {
            client.setScreen(new MenuScreen());
        }
        prevRawKey = rawKey;

        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) return;

        tickCount++;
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
            client.options.getFov().setValue(Config.val("Zoom", "FOV зума"));
        } else if (zooming) {
            client.options.getFov().setValue(savedFov);
            zooming = false;
        }

        // Погода (только у тебя на экране)
        if (Config.on("Weather")) {
            int w = Config.val("Weather", "Погода");
            client.world.setRainGradient(w == 0 ? 0f : 1f);
            client.world.setThunderGradient(w == 2 ? 1f : 0f);
        }

        trackTarget(client, now);
        fx.tick(client, player, now, tickCount);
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
                fx.killBurst(client, lastTarget);
            }
        }
    }
}
