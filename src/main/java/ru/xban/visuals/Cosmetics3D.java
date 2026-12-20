package ru.xban.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.model.LoadedEntityModels;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** Настоящие 3D-модели косметики: крылья, плащи, хвосты, шляпы, короны, нимб, рожки, ушки, тыква, меч на спине. */
final class Cosmetics3D {

    /** Сущность-копия (Fake Player), на которой тоже рисуется косметика. */
    static volatile int extraId = Integer.MIN_VALUE;

    private static EntityModelLayer layer(String name) {
        return new EntityModelLayer(Identifier.of("xvisuals", name), "main");
    }

    static final EntityModelLayer L_BIRD = layer("wing_bird"), L_BAT = layer("wing_bat"), L_BUT = layer("wing_butterfly"),
            L_HAT = layer("hat"), L_CROWN = layer("crown"), L_GEMS = layer("gems"), L_HALO = layer("halo"), L_HORNS = layer("horns"),
            L_EARS = layer("ears"), L_SANTA_RED = layer("santa_red"), L_SANTA_WHITE = layer("santa_white"),
            L_PUMPKIN = layer("pumpkin"), L_SWORD = layer("sword"), L_CAPE = layer("cape"), L_TAIL = layer("tail");

    // геометрия крыльев по стилям: 0 — птичье, 1 — перепончатое, 2 — бабочка
    private static final int[] WING_GEO = {0, 0, 1, 1, 0, 0, 0, 1, 2, 1, 0, 0, 0, 1, 1, 1, 2, 0};

    private static final int FULL_BRIGHT = 15728880;

    private Cosmetics3D() {
    }

    // ------------------------------------------------------------ регистрация

    static void register() {
        reg(L_BIRD, Cosmetics3D::wingBird);
        reg(L_BAT, Cosmetics3D::wingBat);
        reg(L_BUT, Cosmetics3D::wingButterfly);
        reg(L_HAT, Cosmetics3D::hat);
        reg(L_CROWN, Cosmetics3D::crown);
        reg(L_GEMS, Cosmetics3D::gems);
        reg(L_HALO, Cosmetics3D::halo);
        reg(L_HORNS, Cosmetics3D::horns);
        reg(L_EARS, Cosmetics3D::ears);
        reg(L_SANTA_RED, Cosmetics3D::santaRed);
        reg(L_SANTA_WHITE, Cosmetics3D::santaWhite);
        reg(L_PUMPKIN, Cosmetics3D::pumpkin);
        reg(L_SWORD, Cosmetics3D::sword);
        reg(L_CAPE, Cosmetics3D::cape);
        reg(L_TAIL, Cosmetics3D::tail);

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof PlayerEntityRenderer pr) {
                helper.register(new Feature(pr, ctx.getEntityModels()));
            }
        });
    }

    private static void reg(EntityModelLayer l, Supplier<TexturedModelData> s) {
        EntityModelLayerRegistry.registerModelLayer(l, () -> {
            try {
                return s.get();
            } catch (Throwable t) {
                t.printStackTrace();
                return fallback();
            }
        });
    }

    private static ModelData newData() {
        return new ModelData(new ModelPartData(List.of(), ModelTransform.NONE));
    }

    private static TexturedModelData fallback() {
        ModelData md = newData();
        md.getRoot().addChild("x", ModelPartBuilder.create().uv(0, 0).cuboid(0f, 0f, 0f, 1f, 1f, 1f), ModelTransform.NONE);
        return TexturedModelData.of(md, 64, 64);
    }

    private static void box(ModelPartData parent, String name, float x, float y, float z, float w, float h, float d) {
        parent.addChild(name, ModelPartBuilder.create().uv(0, 0).cuboid(x, y, z, w, h, d), ModelTransform.NONE);
    }

    private static void boxAt(ModelPartData parent, String name, float x, float y, float z, float w, float h, float d,
                              float px, float py, float pz, float rx, float ry, float rz) {
        parent.addChild(name, ModelPartBuilder.create().uv(0, 0).cuboid(x, y, z, w, h, d), ModelTransform.of(px, py, pz, rx, ry, rz));
    }

    // ------------------------------------------------------------- крылья
    // Геометрия задана в «двойных» единицах (масштаб 0.5 при рендере) — больше деталей на текстуре.

    private static TexturedModelData wingBird() {
        ModelData md = newData();
        ModelPartData root = md.getRoot();
        for (int side = 0; side < 2; side++) {
            float s = side == 0 ? 1f : -1f;
            String pre = side == 0 ? "l" : "r";
            ModelPartData g = root.addChild(pre + "wing", ModelPartBuilder.create(), ModelTransform.origin(s * 5f, 5f, 5.6f));
            float armA = 0.35f;
            g.addChild(pre + "arm", ModelPartBuilder.create().uv(0, 0).cuboid(s > 0 ? 0f : -14f, -1.5f, 0f, 14f, 3f, 2f),
                    ModelTransform.rotation(0f, 0f, s > 0 ? -armA : armA));
            float wx = (float) (14 * Math.cos(armA)), wy = (float) (-14 * Math.sin(armA));
            for (int i = 0; i < 9; i++) {
                float L = 34f - i * 1.6f;
                float a = (float) Math.toRadians(60 - i * 12.5);
                g.addChild(pre + "p" + i, ModelPartBuilder.create().uv(0, 0).cuboid(s > 0 ? 0f : -L, -2.7f, 0f, L, 5.4f, 1.6f),
                        ModelTransform.of(s * wx, wy, i * 0.12f, 0f, 0f, s > 0 ? -a : a));
            }
            for (int j = 0; j < 6; j++) {
                float t = 0.12f + 0.15f * j;
                float L = 20f - j * 1.2f;
                float a = (float) Math.toRadians(-30 - j * 7);
                g.addChild(pre + "s" + j, ModelPartBuilder.create().uv(0, 0).cuboid(s > 0 ? 0f : -L, -2.5f, 0f, L, 5f, 1.6f),
                        ModelTransform.of(s * wx * t, wy * t, -0.3f - j * 0.1f, 0f, 0f, s > 0 ? -a : a));
            }
        }
        return TexturedModelData.of(md, 128, 64);
    }

    private static TexturedModelData wingBat() {
        ModelData md = newData();
        ModelPartData root = md.getRoot();
        double[] deg = {65, 28, -8, -42};
        float[] len = {30f, 34f, 30f, 22f};
        for (int side = 0; side < 2; side++) {
            float s = side == 0 ? 1f : -1f;
            String pre = side == 0 ? "l" : "r";
            ModelPartData g = root.addChild(pre + "wing", ModelPartBuilder.create(), ModelTransform.origin(s * 5f, 5f, 5.6f));
            float armA = 0.5f;
            g.addChild(pre + "arm", ModelPartBuilder.create().uv(0, 0).cuboid(s > 0 ? 0f : -16f, -1.5f, 0f, 16f, 3f, 2f),
                    ModelTransform.rotation(0f, 0f, s > 0 ? -armA : armA));
            float wx = (float) (16 * Math.cos(armA)), wy = (float) (-16 * Math.sin(armA));
            for (int i = 0; i < 4; i++) {
                float a = (float) Math.toRadians(deg[i]);
                g.addChild(pre + "f" + i, ModelPartBuilder.create().uv(0, 0).cuboid(s > 0 ? 0f : -len[i], -1.1f, 0f, len[i], 2.2f, 1.8f),
                        ModelTransform.of(s * wx, wy, 0f, 0f, 0f, s > 0 ? -a : a));
            }
            for (int k = 0; k < 3; k++) {
                float a1 = (float) Math.toRadians(deg[k]), a2 = (float) Math.toRadians(deg[k + 1]);
                float bis = (a1 + a2) / 2f;
                float lc = 0.9f * Math.min(len[k], len[k + 1]);
                float hh = (float) (2 * lc * Math.sin(Math.abs(a1 - a2) / 2));
                g.addChild(pre + "m" + k, ModelPartBuilder.create().uv(0, 24).cuboid(s > 0 ? 0f : -lc, -hh / 2f, 0f, lc, hh, 0.8f),
                        ModelTransform.of(s * wx, wy, -0.4f, 0f, 0f, s > 0 ? -bis : bis));
            }
        }
        return TexturedModelData.of(md, 128, 64);
    }

    private static TexturedModelData wingButterfly() {
        ModelData md = newData();
        ModelPartData root = md.getRoot();
        float[][] pl = {{24f, 18f, 0.35f, -1f}, {20f, 15f, 0.8f, -3f}, {18f, 14f, -0.45f, 3f}, {14f, 11f, -0.9f, 4f}};
        for (int side = 0; side < 2; side++) {
            float s = side == 0 ? 1f : -1f;
            String pre = side == 0 ? "l" : "r";
            ModelPartData g = root.addChild(pre + "wing", ModelPartBuilder.create(), ModelTransform.origin(s * 5f, 6f, 5.6f));
            for (int i = 0; i < pl.length; i++) {
                float L = pl[i][0], h = pl[i][1], a = pl[i][2], dy = pl[i][3];
                g.addChild(pre + "p" + i, ModelPartBuilder.create().uv(0, 0).cuboid(s > 0 ? 0f : -L, -h / 2f, 0f, L, h, 1f),
                        ModelTransform.of(0f, dy, i * 0.1f, 0f, 0f, s > 0 ? -a : a));
            }
        }
        return TexturedModelData.of(md, 128, 64);
    }

    // ---------------------------------------------------------- головные уборы

    private static TexturedModelData hat() {
        ModelData md = newData();
        ModelPartData root = md.getRoot();
        ModelPartData cone = root.addChild("cone", ModelPartBuilder.create(), ModelTransform.NONE);
        for (int k = 0; k < 6; k++) {
            float s = 14f - k * 2.4f;
            box(cone, "c" + k, -s / 2f, -9f - k, -s / 2f, s, 1f, s);
        }
        ModelPartData dome = root.addChild("dome", ModelPartBuilder.create(), ModelTransform.NONE);
        for (int k = 0; k < 6; k++) {
            float s = (float) (14.0 * Math.sqrt(Math.max(0.05, 1.0 - Math.pow(k / 6.0, 2))));
            box(dome, "d" + k, -s / 2f, -9f - k, -s / 2f, s, 1f, s);
        }
        ModelPartData cone2 = root.addChild("cone2", ModelPartBuilder.create(), ModelTransform.NONE);
        for (int k = 0; k < 4; k++) {
            float s = 7f - k * 1.6f;
            box(cone2, "e" + k, -s / 2f, -15f - k, -s / 2f, s, 1f, s);
        }
        return TexturedModelData.of(md, 64, 64);
    }

    private static TexturedModelData crown() {
        ModelData md = newData();
        ModelPartData root = md.getRoot();
        box(root, "front", -4.5f, -11f, -4.5f, 9f, 3f, 1f);
        box(root, "back", -4.5f, -11f, 3.5f, 9f, 3f, 1f);
        box(root, "left", 3.5f, -11f, -3.5f, 1f, 3f, 7f);
        box(root, "right", -4.5f, -11f, -3.5f, 1f, 3f, 7f);
        for (int i = 0; i < 5; i++) {
            box(root, "tf" + i, -4.5f + i * 2f, -13f, -4.5f, 1f, 2f, 1f);
            box(root, "tb" + i, -4.5f + i * 2f, -13f, 3.5f, 1f, 2f, 1f);
        }
        for (int i = 0; i < 2; i++) {
            box(root, "tl" + i, 3.5f, -13f, -2.5f + i * 4f, 1f, 2f, 1f);
            box(root, "tr" + i, -4.5f, -13f, -2.5f + i * 4f, 1f, 2f, 1f);
        }
        return TexturedModelData.of(md, 64, 64);
    }

    private static TexturedModelData gems() {
        ModelData md = newData();
        ModelPartData root = md.getRoot();
        box(root, "front", -1f, -10.6f, -5.1f, 2f, 2f, 1f);
        box(root, "back", -1f, -10.6f, 4.1f, 2f, 2f, 1f);
        box(root, "left", 4.1f, -10.6f, -1f, 1f, 2f, 2f);
        box(root, "right", -5.1f, -10.6f, -1f, 1f, 2f, 2f);
        for (int i = 0; i < 5; i += 2) {
            box(root, "gt" + i, -4.5f + i * 2f, -14f, -4.5f, 1f, 1f, 1f);
        }
        return TexturedModelData.of(md, 64, 64);
    }

    private static TexturedModelData halo() {
        ModelData md = newData();
        ModelPartData root = md.getRoot();
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            boxAt(root, "h" + i, -1.2f, -0.5f, -1.2f, 2.4f, 1f, 2.4f,
                    (float) (Math.sin(a) * 5.5), -13f, (float) (Math.cos(a) * 5.5), 0f, (float) a, 0f);
        }
        return TexturedModelData.of(md, 64, 64);
    }

    private static TexturedModelData horns() {
        ModelData md = newData();
        ModelPartData root = md.getRoot();
        float[][] seg = {{2.6f, -8.2f, 2f, 3f}, {3.3f, -10.8f, 1.6f, 3f}, {4.2f, -13.2f, 1.2f, 2.5f}};
        for (int side = 0; side < 2; side++) {
            float s = side == 0 ? 1f : -1f;
            for (int i = 0; i < seg.length; i++) {
                float w = seg[i][2], h = seg[i][3];
                boxAt(root, (side == 0 ? "l" : "r") + i, -w / 2f, -h, -w / 2f, w, h, w, s * seg[i][0], seg[i][1], -1f, 0f, 0f, s * -0.2f * i);
            }
        }
        return TexturedModelData.of(md, 64, 64);
    }

    private static TexturedModelData ears() {
        ModelData md = newData();
        ModelPartData root = md.getRoot();
        for (int side = 0; side < 2; side++) {
            float s = side == 0 ? 1f : -1f;
            String p = side == 0 ? "l" : "r";
            ModelPartData g = root.addChild(p + "ear", ModelPartBuilder.create(), ModelTransform.of(s * 2.8f, -8f, -1f, 0f, 0f, s * 0.25f));
            box(g, p + "a", -1.5f, -3f, -0.5f, 3f, 3f, 1f);
            box(g, p + "b", -0.75f, -5f, -0.5f, 1.5f, 2f, 1f);
        }
        return TexturedModelData.of(md, 64, 64);
    }

    private static TexturedModelData santaRed() {
        ModelData md = newData();
        ModelPartData root = md.getRoot();
        for (int k = 0; k < 5; k++) {
            float s = 9f - k * 1.6f;
            box(root, "r" + k, -s / 2f, -11f - 3f * k, -s / 2f + 1.2f * k, s, 3f, s);
        }
        return TexturedModelData.of(md, 64, 64);
    }

    private static TexturedModelData santaWhite() {
        ModelData md = newData();
        ModelPartData root = md.getRoot();
        box(root, "brim", -5f, -10f, -5f, 10f, 3f, 10f);
        box(root, "pom", -1.5f, -26.5f, 3.3f, 3f, 3f, 3f);
        return TexturedModelData.of(md, 64, 64);
    }

    private static TexturedModelData pumpkin() {
        ModelData md = newData();
        box(md.getRoot(), "p", -4.5f, -8.5f, -4.5f, 9f, 9f, 9f);
        return TexturedModelData.of(md, 64, 64);
    }

    private static TexturedModelData sword() {
        ModelData md = newData();
        ModelPartData g = md.getRoot().addChild("sword", ModelPartBuilder.create(), ModelTransform.of(-3.5f, 9.5f, 3.0f, 0f, 0f, 0.6f));
        g.addChild("blade", ModelPartBuilder.create().uv(0, 0).cuboid(-1f, -19f, -0.5f, 2f, 17f, 1f), ModelTransform.NONE);
        g.addChild("guard", ModelPartBuilder.create().uv(12, 0).cuboid(-3.5f, -2.2f, -0.5f, 7f, 1.2f, 1f), ModelTransform.NONE);
        g.addChild("grip", ModelPartBuilder.create().uv(24, 0).cuboid(-0.8f, -1f, -0.5f, 1.6f, 5f, 1f), ModelTransform.NONE);
        return TexturedModelData.of(md, 32, 32);
    }

    // ------------------------------------------------------- плащ и хвост

    private static TexturedModelData cape() {
        ModelData md = newData();
        md.getRoot().addChild("cape", ModelPartBuilder.create().uv(0, 0).cuboid(-5f, 0f, 0f, 10f, 16f, 1f), ModelTransform.origin(0f, 0.4f, 2.2f));
        return TexturedModelData.of(md, 64, 32);
    }

    private static final float[][] TAIL_SEG = {{3f, 4f}, {3.6f, 4f}, {3.6f, 4f}, {3f, 4f}, {2.2f, 3.5f}};

    private static TexturedModelData tail() {
        ModelData md = newData();
        ModelPartData parent = md.getRoot();
        for (int i = 0; i < TAIL_SEG.length; i++) {
            float w = TAIL_SEG[i][0], d = TAIL_SEG[i][1];
            ModelTransform tr = i == 0
                    ? ModelTransform.of(0f, 10.5f, 2f, 0.55f, 0f, 0f)
                    : ModelTransform.of(0f, 0f, TAIL_SEG[i - 1][1], -0.22f, 0f, 0f);
            parent = parent.addChild("tail" + i, ModelPartBuilder.create().uv(0, 12 * i).cuboid(-w / 2f, -w / 2f, 0f, w, w, d), tr);
        }
        return TexturedModelData.of(md, 64, 64);
    }

    // ---------------------------------------------------------------- рендер

    static final class CModel extends Model {
        CModel(ModelPart root) {
            super(root, factory());
        }

        private static Function<Identifier, RenderLayer> factory() {
            return id -> RenderLayers.entityCutoutNoCull(id);
        }
    }

    private static CModel make(LoadedEntityModels models, EntityModelLayer l) {
        try {
            return new CModel(models.getModelPart(l));
        } catch (Throwable t) {
            t.printStackTrace();
            return null;
        }
    }

    private static Identifier tex(String name) {
        return Identifier.of("xvisuals", "textures/cosmetic/" + name + ".png");
    }

    static final class Feature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
        private final CModel bird, bat, butterfly, hat, crown, gems, halo, horns, ears, santaRed, santaWhite, pumpkin, sword, cape, tail;
        private boolean broken = false;

        Feature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> ctx, LoadedEntityModels models) {
            super(ctx);
            bird = make(models, L_BIRD);
            bat = make(models, L_BAT);
            butterfly = make(models, L_BUT);
            hat = make(models, L_HAT);
            crown = make(models, L_CROWN);
            gems = make(models, L_GEMS);
            halo = make(models, L_HALO);
            horns = make(models, L_HORNS);
            ears = make(models, L_EARS);
            santaRed = make(models, L_SANTA_RED);
            santaWhite = make(models, L_SANTA_WHITE);
            pumpkin = make(models, L_PUMPKIN);
            sword = make(models, L_SWORD);
            cape = make(models, L_CAPE);
            tail = make(models, L_TAIL);
        }

        @Override
        public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state, float limbAngle, float limbDistance) {
            MinecraftClient c = MinecraftClient.getInstance();
            if (broken || c.player == null || state.invisible) return;
            boolean local = state.id == c.player.getId();
            if (!local && state.id != extraId) return;
            try {
                draw(matrices, queue, light, state, local ? c.player.getVelocity() : Vec3d.ZERO, local && !c.player.isOnGround());
            } catch (Throwable t) {
                broken = true;
                t.printStackTrace();
            }
        }

        private int tint(String name, int phase) {
            return 0xFF000000 | Gfx.colorByName(name, phase);
        }

        private int lt(String module, int light) {
            return Config.flag(module, "Свечение") ? FULL_BRIGHT : light;
        }

        private void draw(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state, Vec3d vel, boolean air) {
            PlayerEntityModel pm = this.getContextModel();
            long now = System.currentTimeMillis();
            int phase = (int) (now / 12);
            float t = (now % 1000000L) / 1000f;

            // ---- крылья
            if (Config.on("Wings") && Config.val("Wings", "Тип") == 0) {
                int style = Math.max(0, Math.min(WING_GEO.length - 1, Config.val("Wings", "Стиль")));
                int geo = WING_GEO[style];
                CModel m = geo == 0 ? bird : (geo == 1 ? bat : butterfly);
                if (m != null) {
                    double hs = Math.sqrt(vel.x * vel.x + vel.z * vel.z);
                    float spd = Config.val("Wings", "Скорость") * 0.9f;
                    int anim = Config.val("Wings", "Анимация");
                    float flap;
                    if (anim == 2) flap = 0f;
                    else if (anim == 1) flap = (float) Math.sin(t * spd * 0.5f) * 0.07f;
                    else flap = (float) Math.sin(t * spd * (air ? 1.6f : 1f)) * (air ? 0.5f : (hs > 0.03 ? 0.26f : 0.13f));
                    float sweep = geo == 2 ? 0.5f : 0.3f;
                    ModelPart root = m.getRootPart();
                    ModelPart lw = root.getChild("lwing"), rw = root.getChild("rwing");
                    lw.yaw = -(sweep + flap);
                    rw.yaw = sweep + flap;
                    lw.roll = -flap * 0.45f;
                    rw.roll = flap * 0.45f;
                    float k = Config.val("Wings", "Размах") / 8f * 0.5f;
                    String col = Config.opt("Wings", "Цвет");
                    int color = col.equals("Оригинал") ? -1 : tint(col, phase);
                    matrices.push();
                    pm.body.applyTransform(matrices);
                    matrices.scale(k, k, k);
                    renderModel(m, tex("wing_" + style), matrices, queue, lt("Wings", light), state, color, 0);
                    matrices.pop();
                }
            }

            // ---- плащ
            if (Config.on("Cape") && cape != null) {
                int style = Math.max(0, Math.min(5, Config.val("Cape", "Стиль")));
                double hs = Math.sqrt(vel.x * vel.x + vel.z * vel.z);
                float swing = 0.12f + (float) Math.min(0.9, hs * 1.8) + (float) Math.sin(t * 3f) * 0.03f + (air ? 0.2f : 0f);
                cape.getRootPart().getChild("cape").pitch = swing;
                matrices.push();
                pm.body.applyTransform(matrices);
                matrices.scale(1f, Config.val("Cape", "Размер") / 10f, 1f);
                renderModel(cape, tex("cape_" + style), matrices, queue, light, state, -1, 0);
                matrices.pop();
            }

            // ---- хвост
            if (Config.on("Tail") && tail != null) {
                int style = Math.max(0, Math.min(3, Config.val("Tail", "Стиль")));
                ModelPart seg = tail.getRootPart();
                boolean wag = Config.val("Tail", "Анимация") == 0;
                for (int i = 0; i < TAIL_SEG.length; i++) {
                    seg = seg.getChild("tail" + i);
                    seg.yaw = wag ? (float) Math.sin(t * 4f + i * 0.6f) * 0.12f * (i + 1) : 0f;
                }
                matrices.push();
                pm.body.applyTransform(matrices);
                renderModel(tail, tex("tail_" + style), matrices, queue, light, state, -1, 0);
                matrices.pop();
            }

            // ---- меч на спине
            if (Config.on("Back Sword") && Config.val("Back Sword", "Тип") == 0 && sword != null) {
                int style = Math.max(0, Math.min(6, Config.val("Back Sword", "Стиль")));
                matrices.push();
                pm.body.applyTransform(matrices);
                renderModel(sword, tex("sword_" + style), matrices, queue, lt("Back Sword", light), state, -1, 0);
                matrices.pop();
            }

            // ---- китайская шляпа
            if (Config.on("China Hat") && Config.val("China Hat", "Тип") == 0 && hat != null) {
                int style = Config.val("China Hat", "Стиль");
                double r = Config.val("China Hat", "Размер") * 0.1;
                double h = Config.val("China Hat", "Высота") * 0.1 + 0.15;
                ModelPart root = hat.getRootPart();
                root.getChild("cone").visible = style != 1;
                root.getChild("dome").visible = style == 1;
                root.getChild("cone2").visible = style == 2;
                matrices.push();
                pm.head.applyTransform(matrices);
                matrices.scale((float) (r / 0.7), (float) (h / 0.4), (float) (r / 0.7));
                renderModel(hat, tex("white"), matrices, queue, lt("China Hat", light), state, tint(Config.opt("China Hat", "Цвет"), phase), 0);
                matrices.pop();
            }

            // ---- головные уборы и косметика
            if (Config.on("Head Cosmetic") && Config.val("Head Cosmetic", "Тип") == 0) {
                int style = Config.val("Head Cosmetic", "Стиль");
                int hl = lt("Head Cosmetic", light);
                matrices.push();
                pm.head.applyTransform(matrices);
                switch (style) {
                    case 0 -> {
                        if (halo != null) {
                            halo.getRootPart().yaw = t * 1.2f;
                            renderModel(halo, tex("white"), matrices, queue, FULL_BRIGHT, state, 0xFFFFD866, 0);
                        }
                    }
                    case 1 -> {
                        if (santaRed != null) renderModel(santaRed, tex("red"), matrices, queue, hl, state, -1, 0);
                        if (santaWhite != null) renderModel(santaWhite, tex("white"), matrices, queue, hl, state, -1, 0);
                    }
                    case 2 -> renderCrown(matrices, queue, hl, state, 0xFFFFD866, 0xFFE02030);
                    case 3 -> {
                        if (horns != null) renderModel(horns, tex("white"), matrices, queue, hl, state, 0xFFD02030, 0);
                    }
                    case 4 -> {
                        if (ears != null) renderModel(ears, tex("white"), matrices, queue, hl, state, 0xFF000000 | (Config.accent() & 0xFFFFFF), 0);
                    }
                    case 6 -> renderCrown(matrices, queue, hl, state, 0xFFE02030, 0xFFFFFFFF);
                    case 7 -> renderCrown(matrices, queue, hl, state, 0xFF000000 | Gfx.hsv((phase % 360) / 360f, 0.7f, 1f), 0xFFFFFFFF);
                    case 8 -> renderCrown(matrices, queue, hl, state, 0xFF5A3A8A, 0xFFB060FF);
                    case 9 -> renderCrown(matrices, queue, hl, state, 0xFF5FE6E0, 0xFF3060FF);
                    case 10 -> renderCrown(matrices, queue, hl, state, 0xFFFFC030, 0xFF30D060);
                    case 11 -> {
                        if (pumpkin != null) renderModel(pumpkin, tex("pumpkin"), matrices, queue, hl, state, -1, 0);
                    }
                    default -> {
                    }
                }
                matrices.pop();
            }
        }

        private void renderCrown(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state, int color, int gem) {
            if (crown != null) renderModel(crown, tex("white"), matrices, queue, light, state, color, 0);
            if (gems != null) renderModel(gems, tex("white"), matrices, queue, FULL_BRIGHT, state, gem, 0);
        }
    }
}
