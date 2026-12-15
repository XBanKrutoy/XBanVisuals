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

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** Настоящие 3D-модели косметики: крылья, шляпы, короны, нимб, рожки, ушки, тыква, меч на спине. */
final class Cosmetics3D {

    private static EntityModelLayer layer(String name) {
        return new EntityModelLayer(Identifier.of("xvisuals", name), "main");
    }

    static final EntityModelLayer L_WING_F = layer("wing_f"), L_WING_W = layer("wing_w"), L_WING_B = layer("wing_b"),
            L_HAT = layer("hat"), L_CROWN = layer("crown"), L_HALO = layer("halo"), L_HORNS = layer("horns"),
            L_EARS = layer("ears"), L_SANTA_RED = layer("santa_red"), L_SANTA_WHITE = layer("santa_white"),
            L_PUMPKIN = layer("pumpkin"), L_SWORD = layer("sword");

    // какая геометрия крыльев у каждого из 18 стилей: 0 — перья, 1 — широкие, 2 — бабочка
    private static final int[] WING_GEO = {0, 0, 1, 1, 0, 0, 0, 1, 2, 1, 0, 0, 0, 1, 1, 1, 2, 0};

    private Cosmetics3D() {
    }

    // ------------------------------------------------------------ регистрация

    static void register() {
        reg(L_WING_F, () -> wings(0));
        reg(L_WING_W, () -> wings(1));
        reg(L_WING_B, () -> wings(2));
        reg(L_HAT, Cosmetics3D::hat);
        reg(L_CROWN, Cosmetics3D::crown);
        reg(L_HALO, Cosmetics3D::halo);
        reg(L_HORNS, Cosmetics3D::horns);
        reg(L_EARS, Cosmetics3D::ears);
        reg(L_SANTA_RED, Cosmetics3D::santaRed);
        reg(L_SANTA_WHITE, Cosmetics3D::santaWhite);
        reg(L_PUMPKIN, Cosmetics3D::pumpkin);
        reg(L_SWORD, Cosmetics3D::sword);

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

    // ------------------------------------------------------------- геометрия

    private static TexturedModelData wings(int geo) {
        ModelData md = newData();
        ModelPartData root = md.getRoot();
        for (int side = 0; side < 2; side++) {
            float s = side == 0 ? 1f : -1f;
            String pre = side == 0 ? "l" : "r";
            ModelPartData grp = root.addChild(pre + "wing", ModelPartBuilder.create(), ModelTransform.origin(s * 2.5f, 2.5f, 2.8f));
            if (geo == 2) {
                float[][] plates = {{12f, 9f, 0.20f, 0f}, {10f, 8f, 0.55f, 0.1f}, {9f, 7f, -0.25f, 2.5f}, {7.5f, 6f, -0.65f, 3.5f}};
                for (int i = 0; i < plates.length; i++) {
                    float L = plates[i][0], h = plates[i][1], a = plates[i][2], dy = plates[i][3];
                    float roll = s > 0 ? -a : a;
                    grp.addChild(pre + "p" + i, ModelPartBuilder.create().uv(0, 0).cuboid(s > 0 ? 0f : -L, -h / 2f, 0f, L, h, 1f),
                            ModelTransform.of(0f, dy, i * 0.06f, 0f, 0f, roll));
                }
            } else {
                int n = geo == 0 ? 7 : 5;
                for (int i = 0; i < n; i++) {
                    float L = geo == 0 ? 15f - i * 1.1f : 14f - i * 1.5f;
                    float h = geo == 0 ? 2.2f : 4.2f;
                    double deg = geo == 0 ? 75 - i * 15 : 70 - i * 17.5;
                    float a = (float) Math.toRadians(deg);
                    float roll = s > 0 ? -a : a;
                    grp.addChild(pre + "f" + i, ModelPartBuilder.create().uv(0, 0).cuboid(s > 0 ? 0f : -L, -h / 2f, 0f, L, h, 1f),
                            ModelTransform.of(0f, 0f, i * 0.06f, 0f, 0f, roll));
                }
            }
        }
        return TexturedModelData.of(md, 64, 32);
    }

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

    private static TexturedModelData halo() {
        ModelData md = newData();
        ModelPartData root = md.getRoot();
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * 2 * i / 10;
            boxAt(root, "h" + i, -1.4f, -0.5f, -1.4f, 2.8f, 1f, 2.8f,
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
        private final CModel wingF, wingW, wingB, hat, crown, halo, horns, ears, santaRed, santaWhite, pumpkin, sword;
        private boolean broken = false;

        Feature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> ctx, LoadedEntityModels models) {
            super(ctx);
            wingF = make(models, L_WING_F);
            wingW = make(models, L_WING_W);
            wingB = make(models, L_WING_B);
            hat = make(models, L_HAT);
            crown = make(models, L_CROWN);
            halo = make(models, L_HALO);
            horns = make(models, L_HORNS);
            ears = make(models, L_EARS);
            santaRed = make(models, L_SANTA_RED);
            santaWhite = make(models, L_SANTA_WHITE);
            pumpkin = make(models, L_PUMPKIN);
            sword = make(models, L_SWORD);
        }

        @Override
        public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state, float limbAngle, float limbDistance) {
            MinecraftClient c = MinecraftClient.getInstance();
            if (broken || c.player == null || state.id != c.player.getId() || state.invisible) return;
            try {
                draw(matrices, queue, light, state);
            } catch (Throwable t) {
                broken = true;
                t.printStackTrace();
            }
        }

        private int tint(String name, int phase) {
            return 0xFF000000 | Gfx.colorByName(name, phase);
        }

        private void draw(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state) {
            PlayerEntityModel pm = this.getContextModel();
            int phase = (int) (System.currentTimeMillis() / 12);

            // ---- крылья
            if (Config.on("Wings") && Config.val("Wings", "Тип") == 0) {
                int style = Math.max(0, Math.min(WING_GEO.length - 1, Config.val("Wings", "Стиль")));
                CModel m = WING_GEO[style] == 0 ? wingF : (WING_GEO[style] == 1 ? wingW : wingB);
                if (m != null) {
                    float t = (System.currentTimeMillis() % 1000000L) / 1000f;
                    float flap = (float) Math.sin(t * Config.val("Wings", "Скорость") * 0.9f) * 0.3f;
                    float sweep = 0.35f;
                    ModelPart root = m.getRootPart();
                    root.getChild("lwing").yaw = -(sweep + flap);
                    root.getChild("rwing").yaw = sweep + flap;
                    float k = Config.val("Wings", "Размах") / 8f;
                    matrices.push();
                    pm.body.applyTransform(matrices);
                    matrices.scale(k, k, k);
                    renderModel(m, tex("wing_" + style), matrices, queue, light, state, -1, 0);
                    matrices.pop();
                }
            }

            // ---- меч на спине
            if (Config.on("Back Sword") && Config.val("Back Sword", "Тип") == 0 && sword != null) {
                int style = Math.max(0, Math.min(6, Config.val("Back Sword", "Стиль")));
                matrices.push();
                pm.body.applyTransform(matrices);
                renderModel(sword, tex("sword_" + style), matrices, queue, light, state, -1, 0);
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
                renderModel(hat, tex("white"), matrices, queue, light, state, tint(Config.opt("China Hat", "Цвет"), phase), 0);
                matrices.pop();
            }

            // ---- головные уборы и косметика
            if (Config.on("Head Cosmetic") && Config.val("Head Cosmetic", "Тип") == 0) {
                int style = Config.val("Head Cosmetic", "Стиль");
                matrices.push();
                pm.head.applyTransform(matrices);
                switch (style) {
                    case 0 -> {
                        if (halo != null) renderModel(halo, tex("white"), matrices, queue, light, state, 0xFFFFD866, 0);
                    }
                    case 1 -> {
                        if (santaRed != null) renderModel(santaRed, tex("red"), matrices, queue, light, state, -1, 0);
                        if (santaWhite != null) renderModel(santaWhite, tex("white"), matrices, queue, light, state, -1, 0);
                    }
                    case 2 -> renderCrown(matrices, queue, light, state, 0xFFFFD866);
                    case 3 -> {
                        if (horns != null) renderModel(horns, tex("white"), matrices, queue, light, state, 0xFFD02030, 0);
                    }
                    case 4 -> {
                        if (ears != null) renderModel(ears, tex("white"), matrices, queue, light, state, 0xFF000000 | (Config.accent() & 0xFFFFFF), 0);
                    }
                    case 6 -> renderCrown(matrices, queue, light, state, 0xFFE02030);
                    case 7 -> renderCrown(matrices, queue, light, state, 0xFF000000 | Gfx.hsv((phase % 360) / 360f, 0.7f, 1f));
                    case 8 -> renderCrown(matrices, queue, light, state, 0xFF5A3A8A);
                    case 9 -> renderCrown(matrices, queue, light, state, 0xFF5FE6E0);
                    case 10 -> renderCrown(matrices, queue, light, state, 0xFFFFC030);
                    case 11 -> {
                        if (pumpkin != null) renderModel(pumpkin, tex("pumpkin"), matrices, queue, light, state, -1, 0);
                    }
                    default -> {
                    }
                }
                matrices.pop();
            }
        }

        private void renderCrown(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state, int color) {
            if (crown != null) renderModel(crown, tex("white"), matrices, queue, light, state, color, 0);
        }
    }
}
