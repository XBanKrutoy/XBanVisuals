package ru.xban.visuals;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class XBanVisuals implements ClientModInitializer {

    static final String VERSION = "5.0.0";

    // Категорию можно создать только один раз, иначе игра падает при запуске
    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of("xvisuals", "main"));

    KeyBinding menuKey, zoomKey, freeLookKey;
    final KeyBinding[] quickKeys = new KeyBinding[3];

    // состояние, которым пользуются Hud, Fx и Overlay
    final Deque<Long> leftClicks = new ArrayDeque<>();
    final Deque<Long> rightClicks = new ArrayDeque<>();
    boolean prevLeft, prevRight;
    int combo = 0;
    int kills = 0;
    long lastHitTime = 0;
    double lastReach = 0;
    LivingEntity lastTarget;
    long lastTargetTime = 0;
    boolean prevGround = true;
    final List<double[]> damagePopups = new ArrayList<>(); // {урон, время, смещение}

    LivingEntity espTarget;
    long espUntil = 0;
    int espFlash = 0;
    int emoteStart = -1000;

    private LivingEntity trackedTarget;
    private float trackedHealth = 0;
    private boolean deathHandled = false;
    private float espHealth = 0;

    private int tickCount = 0;
    private boolean fullbrightApplied = false;
    private int welcomeTicks = -1;
    private boolean welcomedOnce = false;
    private boolean openMenuNext = false;
    private boolean zooming = false;
    private int savedFov = 70;
    private boolean prevRawKey = false;
    private double handAcc = 0;

    private ServerInfo lastServer;
    private long reconnectAt = 0;
    private int reconnectTries = 0;
    private boolean bgActive = false;
    private int savedMaxFps = 120;

    private OtherClientPlayerEntity fake;
    private boolean flToggle = false;
    private final Map<String, Boolean> prevBind = new HashMap<>();

    private final Fx fx = new Fx(this);

    @Override
    public void onInitializeClient() {
        Config.load();
        Cosmetics3D.register();

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            fx.reset();
            fake = null;
            Cosmetics3D.extraId = Integer.MIN_VALUE;
            Overlay.CRUMBS.clear();
            Rw.onJoin(client);
            reconnectTries = 0;
            reconnectAt = 0;
            if (!welcomedOnce) welcomeTicks = 120;
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            for (String name : new String[]{"xvisuals", "xv"}) {
                dispatcher.register(ClientCommandManager.literal(name)
                        .executes(ctx -> {
                            openMenuNext = true;
                            return 1;
                        })
                        .then(ClientCommandManager.literal("join")
                                .executes(ctx -> {
                                    Rw.joinNow(MinecraftClient.getInstance(), true);
                                    return 1;
                                })
                                .then(ClientCommandManager.argument("n", IntegerArgumentType.integer(1, 60)).executes(ctx -> {
                                    Config.setVal("RW Joiner", "Гриф", IntegerArgumentType.getInteger(ctx, "n"));
                                    Config.save();
                                    Rw.joinNow(MinecraftClient.getInstance(), true);
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("fake").executes(ctx -> {
                            Config.MODULES.put("Fake Player", !Config.on("Fake Player"));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("copy").executes(ctx -> {
                            MinecraftClient c = MinecraftClient.getInstance();
                            if (c.player != null) {
                                c.keyboard.setClipboard(c.player.getBlockX() + " " + c.player.getBlockY() + " " + c.player.getBlockZ());
                                c.player.sendMessage(Text.literal("§d[xVisuals] §fКоординаты скопированы."), false);
                            }
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("mark")
                                .then(ClientCommandManager.argument("name", StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            MinecraftClient c = MinecraftClient.getInstance();
                                            if (c.player != null) {
                                                String nm = StringArgumentType.getString(ctx, "name");
                                                Config.MARKERS.add(new Config.Marker(nm, c.player.getBlockX(), c.player.getBlockY(),
                                                        c.player.getBlockZ(), 0xFF7B1D));
                                                Config.save();
                                                c.player.sendMessage(Text.literal("§d[xVisuals] §fМетка «" + nm + "» создана."), false);
                                            }
                                            return 1;
                                        }))));
            }
        });

        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.xvisuals.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_CONTROL, CATEGORY));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.xvisuals.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY));
        freeLookKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.xvisuals.freelook", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, CATEGORY));
        for (int i = 0; i < 3; i++) {
            quickKeys[i] = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                    "key.xvisuals.quick" + (i + 1), InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, CATEGORY));
        }

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (!world.isClient()) return ActionResult.PASS;
            long now = System.currentTimeMillis();
            if (entity instanceof LivingEntity le) {
                lastTarget = le;
                lastTargetTime = now;
                espTarget = le;
                espUntil = now + Config.val("Target ESP", "Время, сек") * 1000L;
            }
            combo++;
            lastHitTime = now;
            lastReach = player.distanceTo(entity);
            if (Config.on("Hit Bubbles")) fx.hit(entity);
            if (Config.on("Hit Sounds")) playHit(player, 1.0f);
            return ActionResult.PASS;
        });

        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (!world.isClient()) return ActionResult.PASS;
            ItemStack st = player.getStackInHand(hand);
            if (st.isOf(Items.FISHING_ROD) && Rw.blockRod(MinecraftClient.getInstance())) return ActionResult.FAIL;
            Rw.onUse(st);
            return ActionResult.PASS;
        });

        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> Rw.allowGame(message, overlay));
        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> Rw.modifyMessage(message, overlay));
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> Rw.allowChat(message));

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
        // Главное меню xVisuals вместо стандартного
        if (Config.on("Custom Main Menu") && client.world == null && client.currentScreen != null
                && client.currentScreen.getClass() == TitleScreen.class) {
            client.setScreen(new XTitleScreen());
        }

        if (openMenuNext && client.currentScreen == null && client.player != null) {
            openMenuNext = false;
            client.setScreen(new MenuScreen());
        }
        if (welcomeTicks > 0) {
            welcomeTicks--;
        } else if (welcomeTicks == 0 && client.player != null) {
            welcomeTicks = -1;
            welcomedOnce = true;
            client.player.sendMessage(Text.literal("§d[xVisuals] §fзагружен. Меню: §bRight Ctrl §f(или §b/xvisuals§f, или кнопка в меню Esc). Зум: §bZ§f. HUD можно двигать мышкой при открытом чате."), false);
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
        Discord.tick(client, tickCount);
        utilities(client);
        if (player == null || client.world == null) {
            FreeLook.active = false;
            return;
        }

        tickCount++;
        long now = System.currentTimeMillis();

        for (int i = 0; i < 3; i++) {
            while (quickKeys[i].wasPressed()) {
                if (Config.on("Quick Commands") && client.currentScreen == null) {
                    Rw.sendCommand(client, Config.text("Quick Commands", "Команда " + (i + 1)));
                }
            }
        }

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
        if (player.getHealth() <= 0f) kills = 0;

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

        // Free Look: камера отдельно от направления игрока
        if (Config.val("Free Look", "Режим") == 1) {
            while (freeLookKey.wasPressed()) flToggle = !flToggle;
        } else {
            while (freeLookKey.wasPressed()) {
                // сбрасываем счётчик нажатий
            }
            flToggle = false;
        }
        boolean flWant = Config.on("Free Look") && client.currentScreen == null
                && (Config.val("Free Look", "Режим") == 1 ? flToggle : freeLookKey.isPressed());
        if (flWant && !FreeLook.active) {
            FreeLook.yaw = player.getYaw();
            FreeLook.pitch = player.getPitch();
        }
        FreeLook.active = flWant;

        // Клавиши-бинды модулей
        long handle = client.getWindow().getHandle();
        for (Map.Entry<String, Integer> e : Config.BINDS.entrySet()) {
            boolean down = GLFW.glfwGetKey(handle, e.getValue()) == GLFW.GLFW_PRESS;
            boolean prev = prevBind.getOrDefault(e.getKey(), false);
            if (down && !prev && client.currentScreen == null) Config.MODULES.put(e.getKey(), !Config.on(e.getKey()));
            prevBind.put(e.getKey(), down);
        }

        fakePlayer(client, player);

        // Toggle Sprint
        if (Config.on("Toggle Sprint") && client.currentScreen == null
                && (Config.val("Toggle Sprint", "Режим") == 0 || client.options.forwardKey.isPressed())) {
            client.options.sprintKey.setPressed(true);
        }

        // Custom Hand: скорость анимации взмаха (только визуально)
        if (Config.on("Custom Hand") && player.handSwinging) {
            handAcc += Config.val("Custom Hand", "Скорость (x0.1)") / 10.0 - 1.0;
            while (handAcc >= 1.0) {
                player.handSwingTicks++;
                handAcc -= 1.0;
            }
            while (handAcc <= -1.0) {
                if (player.handSwingTicks > 0) player.handSwingTicks--;
                handAcc += 1.0;
            }
        }

        // Target ESP: достаточно навести прицел на игрока — цель держится N секунд
        if (Config.on("Target ESP") && client.targetedEntity instanceof PlayerEntity pe && pe != player) {
            espTarget = pe;
            espUntil = now + Config.val("Target ESP", "Время, сек") * 1000L;
        }
        if (espTarget != null) {
            float hp = espTarget.getHealth();
            if (hp < espHealth - 0.05f) espFlash = tickCount + 10;
            espHealth = hp;
        }

        if (Config.on("Breadcrumbs")) Overlay.recordCrumbs(player, now);
        Rw.tick(client, player, tickCount);
        trackTarget(client, now);
        fx.tick(client, player, now, tickCount);
    }

    /** Утилиты, которым не нужен игрок: автореконнект, автореспавн, FPS в фоне. */
    private void utilities(MinecraftClient client) {
        if (client.getCurrentServerEntry() != null) lastServer = client.getCurrentServerEntry();

        // Auto Respawn
        if (Config.on("Auto Respawn") && client.player != null && client.currentScreen instanceof DeathScreen) {
            client.player.requestRespawn();
        }

        // Auto Reconnect
        if (Config.on("Auto Reconnect") && lastServer != null && client.world == null
                && client.currentScreen instanceof DisconnectedScreen) {
            long now = System.currentTimeMillis();
            int[] delays = {3, 5, 10, 30};
            if (reconnectAt == 0) reconnectAt = now + delays[Math.max(0, Math.min(3, Config.val("Auto Reconnect", "Задержка")))] * 1000L;
            if (now >= reconnectAt && reconnectTries < Config.val("Auto Reconnect", "Попыток")) {
                reconnectTries++;
                reconnectAt = 0;
                ConnectScreen.connect(client.currentScreen, client, ServerAddress.parse(lastServer.address), lastServer, false, null);
            }
        }

        // FPS в фоне
        if (Config.on("Background FPS")) {
            boolean focused = client.isWindowFocused();
            if (!focused && !bgActive) {
                savedMaxFps = client.options.getMaxFps().getValue();
                client.options.getMaxFps().setValue(Config.val("Background FPS", "FPS в фоне"));
                bgActive = true;
            } else if (focused && bgActive) {
                client.options.getMaxFps().setValue(savedMaxFps);
                bgActive = false;
            }
        } else if (bgActive) {
            client.options.getMaxFps().setValue(savedMaxFps);
            bgActive = false;
        }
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
            if (now - lastTargetTime < 6000) {
                kills++;
                if (Config.on("Kill Effects")) fx.killBurst(client, lastTarget);
                if (Config.on("Hit Sounds") && Config.flag("Hit Sounds", "Звук при убийстве") && client.player != null) {
                    client.player.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f, 1.5f);
                }
            }
        }
    }

    private void playHit(PlayerEntity player, float mul) {
        SoundEvent[] evs = {SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundEvents.ENTITY_PLAYER_LEVELUP,
                SoundEvents.ENTITY_ARROW_HIT_PLAYER, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT};
        SoundEvent ev = evs[Math.max(0, Math.min(evs.length - 1, Config.val("Hit Sounds", "Звук")))];
        player.playSound(ev, Config.val("Hit Sounds", "Громкость") / 10f * mul, Config.val("Hit Sounds", "Тон (x0.1)") / 10f);
    }

    /** Fake Player: клиентская копия игрока (видна только тебе). */
    private void fakePlayer(MinecraftClient c, ClientPlayerEntity p) {
        boolean want = Config.on("Fake Player");
        if (want && fake == null && c.world != null) {
            try {
                String name = Config.text("Fake Player", "Имя").isBlank() ? "Player" : Config.text("Fake Player", "Имя");
                fake = new OtherClientPlayerEntity(c.world, new GameProfile(UUID.randomUUID(), name));
                fake.setId(-8731);
                fake.refreshPositionAndAngles(p.getX(), p.getY(), p.getZ(), p.getYaw(), p.getPitch());
                c.world.addEntity(fake);
                Cosmetics3D.extraId = -8731;
            } catch (Throwable t) {
                t.printStackTrace();
                fake = null;
                Config.MODULES.put("Fake Player", false);
            }
        } else if (!want && fake != null) {
            try {
                if (c.world != null) c.world.removeEntity(fake.getId(), Entity.RemovalReason.DISCARDED);
            } catch (Throwable ignored) {
            }
            fake = null;
            Cosmetics3D.extraId = Integer.MIN_VALUE;
        }
        if (fake != null && tickCount % 4 == 0) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                try {
                    fake.equipStack(slot, p.getEquippedStack(slot).copy());
                } catch (Throwable ignored) {
                }
            }
            if (Config.val("Fake Player", "Режим") == 1) {
                fake.setYaw(p.getYaw());
                fake.setPitch(p.getPitch());
            }
        }
    }
}
