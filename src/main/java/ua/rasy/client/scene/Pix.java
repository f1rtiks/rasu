package ua.rasy.client.scene;

import com.mojang.blaze3d.vertex.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import ua.rasy.Rasy;

/**
 * Пензель сцен: коробки з власними текстурами (tools/pix.py), сяйво й квадратні іскри. Одиниця — піксель Minecraft, 1/16 блока; y вгору, z уперед.
 * x і z коробки — її середина, y — низ, як у макеті механік.
 */
final class Pix {
    private static final ResourceLocation ATLAS = InventoryMenu.BLOCK_ATLAS, GLOW = Rasy.id("textures/misc/glow.png");
    /** Короткі назви матеріалів. */
    private static final Map<String, String> NAMES = Map.ofEntries(Map.entry("log", "oak_log"), Map.entry("dark", "dark_oak_planks"), Map.entry("plank", "oak_planks"), Map.entry("gold", "gold_block"),
            Map.entry("iron", "iron_block"), Map.entry("moss", "moss_block"), Map.entry("verd", "oxidized_copper"), Map.entry("copper", "copper_block"), Map.entry("brick", "stone_bricks"),
            Map.entry("cobble", "cobblestone"), Map.entry("ice", "packed_ice"), Map.entry("blue", "blue_ice"), Map.entry("amet", "amethyst_block"), Map.entry("wool", "white_wool"),
            Map.entry("nether", "netherrack"), Map.entry("black", "polished_blackstone_bricks"), Map.entry("cut", "oak_log_top"), Map.entry("bone", "bone_block_side"), Map.entry("red", "red_wool"),
            Map.entry("hay", "hay_block_side"), Map.entry("moon", "end_stone"), Map.entry("purp", "purpur_block"), Map.entry("basalt", "basalt_side"));

    /** lit — світиться сам, alpha менше 1 — просвічує. */
    record Mat(ResourceLocation tex, int r, int g, int b, boolean lit, float alpha) {
        Mat fade(double k) { return new Mat(tex, r, g, b, lit, (float) (alpha * Mth.clamp(k, 0, 1))); }
    }
    private static final Map<String, Mat> MATS = new HashMap<>();

    /** Матеріал: назва з tools/pix.py, #колір (тканина) або візерунок#колір: skin, fur, scale, membrane. */
    static Mat m(String c) { return MATS.computeIfAbsent(c, k -> make(k, false)); }
    /** Те саме, але світиться. */
    static Mat lit(String c) { return MATS.computeIfAbsent("!" + c, k -> make(c, true)); }

    private static Mat make(String c, boolean lit) {
        int h = c.indexOf('#');
        if (h < 0) return new Mat(Rasy.id("block/pix/" + NAMES.getOrDefault(c, c)), 255, 255, 255, lit, 1);
        int v = rgb(c.substring(h));
        return new Mat(Rasy.id("block/pix/" + (h == 0 ? "cloth" : c.substring(0, h))), up(v >> 16), up(v >> 8), up(v), lit, 1);
    }
    static int rgb(String c) { return Integer.parseInt(c.substring(1), 16); }
    private static int up(int v) { return Math.min(255, (int) ((v & 255) / .887)); }

    final PoseStack ps;
    final MultiBufferSource buf;
    int light;
    /** Секунди для руху. */
    final double t;
    /** Далека сцена: без іскор. */
    boolean far;
    /** Щойно вдарили: усе червоніє. */
    boolean hurt;

    Pix(PoseStack ps, MultiBufferSource buf, int light, double t) { this.ps = ps; this.buf = buf; this.light = light; this.t = t; }

    // ── місце ──────────────────────────────────────────────────────────────

    Pix in(double x, double y, double z) { ps.pushPose(); ps.translate(x, y, z); return this; }
    Pix rx(double a) { ps.mulPose(new Quaternionf().rotationX((float) a)); return this; }
    Pix ry(double a) { ps.mulPose(new Quaternionf().rotationY((float) a)); return this; }
    Pix rz(double a) { ps.mulPose(new Quaternionf().rotationZ((float) a)); return this; }
    Pix size(double k) { ps.scale((float) k, (float) k, (float) k); return this; }
    Pix size(double x, double y, double z) { ps.scale((float) x, (float) y, (float) z); return this; }
    void out() { ps.popPose(); }

    double sn(double f, double a) { return Math.sin(t * f) * a; }
    double sn(double f, double a, double o) { return Math.sin(t * f + o) * a; }
    static double ez(double x) { x = cl(x); return x * x * (3 - 2 * x); }
    static double cl(double x) { return Mth.clamp(x, 0, 1); }
    /** Стале випадкове число 0..1 для частинки i. */
    static double rnd(int i, int k) { double v = Math.sin(i * 127.1 + k * 311.7 + 17) * 43758.5453; return v - Math.floor(v); }
    /** Поступ частинки i по колу 0..1. */
    double loop(int i, double f) { double q = t * f + rnd(i, 3); return q - Math.floor(q); }

    // ── коробки ────────────────────────────────────────────────────────────

    void box(String c, double x, double y, double z, double w, double h, double d) { box(m(c), x, y, z, w, h, d); }

    void box(Mat m, double x, double y, double z, double w, double h, double d) {
        if (m.alpha < .02 || w == 0 || h == 0 || d == 0) return;
        if (melt != null) melt.box(this, m, x, y, z, w, h, d); else solid(m, x, y, z, w, h, d);
    }

    /** Поки річ зникає, кожна її коробка розпадається на шматки. */
    Melt melt;

    void solid(Mat m, double x, double y, double z, double w, double h, double d) {
        TextureAtlasSprite s = Minecraft.getInstance().getTextureAtlas(ATLAS).apply(m.tex);
        VertexConsumer v = buf.getBuffer(m.alpha < 1 ? RenderType.entityTranslucent(ATLAS) : RenderType.entityCutoutNoCull(ATLAS));
        float x0 = (float) (x - w / 2), x1 = (float) (x + w / 2), y0 = (float) y, y1 = (float) (y + h), z0 = (float) (z - d / 2), z1 = (float) (z + d / 2);
        float W = (float) Math.min(1, w / 16), H = (float) Math.min(1, h / 16), D = (float) Math.min(1, d / 16);
        face(v, m, s, W, H, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        face(v, m, s, W, H, 0, 0, -1, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        face(v, m, s, D, H, 1, 0, 0, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        face(v, m, s, D, H, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        face(v, m, s, W, D, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        face(v, m, s, W, D, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
    }

    private void face(VertexConsumer v, Mat m, TextureAtlasSprite s, float w, float h, float nx, float ny, float nz, float... p) {
        PoseStack.Pose pose = ps.last();
        for (int i = 0; i < 4; i++) {
            v.addVertex(pose, p[i * 3], p[i * 3 + 1], p[i * 3 + 2]).setColor(m.r, m.g, m.b, (int) (m.alpha * 255))
                    .setUv(s.getU(i == 1 || i == 2 ? w : 0), s.getV(i < 2 ? h : 0)).setOverlay(hurt ? OverlayTexture.pack(0, true) : OverlayTexture.NO_OVERLAY).setLight(m.lit ? LightTexture.FULL_BRIGHT : light);
            if (m.lit) v.setNormal(0, 1, 0); else v.setNormal(pose, nx, ny, nz);
        }
    }

    // ── світло й іскри ─────────────────────────────────────────────────────

    /** М'яке сяйво обличчям до гравця; k — яскравість. */
    void glow(String c, double x, double y, double z, double size, double k) {
        if (melt != null) k *= 1 - melt.q();
        if (k < .02) return;
        int v = rgb(c);
        quad(buf.getBuffer(RenderType.eyes(GLOW)), x, y, z, size / 2, (int) ((v >> 16 & 255) * cl(k)), (int) ((v >> 8 & 255) * cl(k)), (int) ((v & 255) * cl(k)), 0, 0, 1, 1);
    }

    /** Квадратна іскра. */
    void spark(String c, double x, double y, double z, double size) {
        if (melt != null) size *= 1 - melt.q();
        if (far || size <= 0) return;
        Mat m = lit(c);
        TextureAtlasSprite s = Minecraft.getInstance().getTextureAtlas(ATLAS).apply(m.tex);
        quad(buf.getBuffer(RenderType.entityCutoutNoCull(ATLAS)), x, y, z, size / 2, m.r, m.g, m.b, s.getU(.3f), s.getV(.3f), s.getU(.4f), s.getV(.4f));
    }

    /** Іскра в просторі іншої матриці: жаринки над купкою. */
    void ember(Matrix4f root, String c, double x, double y, double z, double size) {
        ps.pushPose(); ps.last().pose().set(root); Melt was = melt; melt = null; spark(c, x, y, z, size); melt = was; ps.popPose();
    }

    // ── намальовані моделі ─────────────────────────────────────────────────

    /** Коробка з власною розгорткою (tools/rig.py): по чотири числа на бік, null — боку немає. skin — шар, bright — світиться сам. */
    void unwrap(RenderType skin, boolean bright, float[][] uv, double x, double y, double z, double w, double h, double d) {
        if (melt == null) { sides(skin, bright, uv, x, y, z, w, h, d, null, null, 0); return; }
        if (bright) { if (melt.q() < .3) sides(skin, true, uv, x, y, z, w, h, d, null, null, 0); return; }
        melt.split(this, x, y, z, w, h, d, (cx, cy, cz, pw, ph, pd, a, b, grey) -> sides(skin, false, uv, cx, cy, cz, pw, ph, pd, a, b, grey));
    }

    private void sides(RenderType skin, boolean bright, float[][] uv, double x, double y, double z, double w, double h, double d, float[] a, float[] b, double grey) {
        VertexConsumer v = buf.getBuffer(skin);
        float x0 = (float) (x - w / 2), x1 = (float) (x + w / 2), y0 = (float) y, y1 = (float) (y + h), z0 = (float) (z - d / 2), z1 = (float) (z + d / 2);
        int g = Melt.mix(255, 120, grey);
        side(v, bright, g, uv[0], a, b, 0, false, 1, true, 0, 0, 1, x0, y1, z1, x1, y1, z1, x1, y0, z1, x0, y0, z1);
        side(v, bright, g, uv[1], a, b, 2, true, 1, true, 1, 0, 0, x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1);
        side(v, bright, g, uv[2], a, b, 0, true, 1, true, 0, 0, -1, x1, y1, z0, x0, y1, z0, x0, y0, z0, x1, y0, z0);
        side(v, bright, g, uv[3], a, b, 2, false, 1, true, -1, 0, 0, x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0);
        side(v, bright, g, uv[4], a, b, 0, false, 2, false, 0, 1, 0, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1);
        side(v, bright, g, uv[5], a, b, 0, false, 2, true, 0, -1, 0, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0);
    }

    /** Один бік. a, b — частка коробки, коли малюємо шматок; ax, ay — які осі йдуть уздовж u і v, flip — чи навпаки. П'яте число розгортки: повернута на чверть. */
    private void side(VertexConsumer v, boolean bright, int g, float[] uv, float[] a, float[] b, int ax, boolean fx, int ay, boolean fy, float nx, float ny, float nz, float... p) {
        if (uv == null) return;
        float u0 = 0, u1 = 1, v0 = 0, v1 = 1;
        if (a != null) { u0 = fx ? 1 - b[ax] : a[ax]; u1 = fx ? 1 - a[ax] : b[ax]; v0 = fy ? 1 - b[ay] : a[ay]; v1 = fy ? 1 - a[ay] : b[ay]; }
        boolean quarter = uv.length > 4;
        PoseStack.Pose pose = ps.last();
        for (int i = 0; i < 4; i++) {
            float s = i == 1 || i == 2 ? u1 : u0, t = i < 2 ? v0 : v1;
            if (quarter) { float k = s; s = t; t = k; }
            v.addVertex(pose, p[i * 3], p[i * 3 + 1], p[i * 3 + 2]).setColor(g, g, g, 255).setUv(Mth.lerp(s, uv[0], uv[2]), Mth.lerp(t, uv[1], uv[3]))
                    .setOverlay(hurt ? OverlayTexture.pack(0, true) : OverlayTexture.NO_OVERLAY).setLight(bright ? LightTexture.FULL_BRIGHT : light).setNormal(pose, nx, ny, nz);
        }
    }

    private void quad(VertexConsumer v, double x, double y, double z, double half, int r, int g, int b, float u0, float v0, float u1, float v1) {
        Matrix4f pose = ps.last().pose();
        Vector3f c = pose.transformPosition((float) x, (float) y, (float) z, new Vector3f()), k = pose.getScale(new Vector3f());
        if (c.lengthSquared() < 2.2f && half * k.y < .3) return;       // впритул до очей іскра затулила б пів екрана
        Camera cam = Minecraft.getInstance().gameRenderer.getMainCamera();
        float s = (float) half * k.y;
        Vector3f l = new Vector3f(cam.getLeftVector()).mul(s), u = new Vector3f(cam.getUpVector()).mul(s);
        float[][] at = {{1, -1, u0, v1}, {-1, -1, u1, v1}, {-1, 1, u1, v0}, {1, 1, u0, v0}};
        for (float[] a : at) v.addVertex(c.x + l.x * a[0] + u.x * a[1], c.y + l.y * a[0] + u.y * a[1], c.z + l.z * a[0] + u.z * a[1]).setColor(r, g, b, 255).setUv(a[2], a[3])
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }

    /** Полум'я як у макеті: дві коробки, що дихають. */
    void fire(double x, double y, double z, double s) {
        in(x, y, z).ry(t * 2);
        box(lit("#ff7a1a"), 0, 0, 0, 9 * s, 10 * s * (1 + sn(9, .25, x)), 9 * s);
        box(lit("#ffd84a"), 0, 0, 0, 5 * s, 13 * s * (1 + sn(13, .3, z)), 5 * s);
        out();
        glow("#ff7a1a", x, y + 7 * s, z, 46 * s, .8);
    }

    /** Коробка від точки до точки: стрічка, промінь, мотузка. */
    void line(Mat m, net.minecraft.world.phys.Vec3 a, net.minecraft.world.phys.Vec3 b, double w) {
        net.minecraft.world.phys.Vec3 d = b.subtract(a);
        double n = d.length();
        if (n < .01) return;
        in(a.x, a.y, a.z).ry(Math.atan2(-d.z, d.x)).rz(Math.asin(d.y / n));
        box(m, n / 2, -w / 2, 0, n + w * .3, w, w);
        out();
    }

    // ── блоки й предмети ───────────────────────────────────────────────────

    /** Блок гри з серединою низу в точці; k — розмір. */
    void block(BlockState s, double x, double y, double z, double k, double turn) {
        in(x, y + 8 * k, z).ry(turn).size(16 * k);
        ps.translate(-.5, -.5, -.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(s, ps, buf, light, OverlayTexture.NO_OVERLAY, net.neoforged.neoforge.client.model.data.ModelData.EMPTY, null);
        out();
    }

    /** Предмет розміром size пікселів; flat — силует цього кольору. */
    void item(ItemStack i, double x, double y, double z, double size, String flat) {
        in(x, y, z).size(size);
        MultiBufferSource b = buf;
        if (flat != null) { int c = rgb(flat); b = type -> new Flat(buf.getBuffer(type), c); }
        Minecraft.getInstance().getItemRenderer().renderStatic(i, ItemDisplayContext.FIXED, flat == null ? light : LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ps, b, Minecraft.getInstance().level, 0);
        out();
    }

    /** Зафарбовує все одним темним кольором. */
    private record Flat(VertexConsumer to, int c) implements VertexConsumer {
        @Override public VertexConsumer addVertex(float x, float y, float z) { to.addVertex(x, y, z); return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { to.setColor(c >> 16 & 255, c >> 8 & 255, c & 255, a); return this; }
        @Override public VertexConsumer setUv(float u, float v) { to.setUv(u, v); return this; }
        @Override public VertexConsumer setUv1(int u, int v) { to.setUv1(u, v); return this; }
        @Override public VertexConsumer setUv2(int u, int v) { to.setUv2(u, v); return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { to.setNormal(0, 1, 0); return this; }
    }
}
