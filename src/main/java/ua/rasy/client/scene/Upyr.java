package ua.rasy.client.scene;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.*;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import ua.rasy.client.scene.Props.Prop;

import static ua.rasy.Look.*;
import static ua.rasy.client.scene.Pix.*;

/** Сцени Упиря: погляд на сонце, укус, домовина на спині, вихід предка, форма кажана. Склеп малює {@link Vault}. */
final class Upyr {
    private static final int HOT = 0xff7a1a;

    /** Щойно прийшла разова подія. */
    static void cue(Prop p) {
        switch (p.now.kind()) {
            case BATS -> { if (p.now.n() == 1) Props.ALL.values().removeIf(o -> o.now.kind() == BATTED && o.now.entity() == p.now.entity()); }
            case SEAL -> { if (p.mine()) { Edge.flash(0xd1122b, .8); Edge.shake(.4); } }
            case BITE -> { if (me(p.now.n())) Edge.shake(.15); }
            case KNOCK -> {
                if (!p.mine()) return;
                double rel = Mth.wrapDegrees(p.now.yaw() - Minecraft.getInstance().player.getYRot());
                Edge.side(Math.abs(rel) < 45 ? 2 : Math.abs(rel) > 135 ? 3 : rel < 0 ? 0 : 1);
                Edge.shake(.12);
            }
            default -> { }
        }
    }

    private static boolean me(int id) { return Minecraft.getInstance().player != null && Minecraft.getInstance().player.getId() == id; }

    static void tick(Prop p) {
        Minecraft mc = Minecraft.getInstance();
        Entity e = p.entity();
        switch (p.now.kind()) {
            case GAZE -> { if (p.mine() && p.gone < 0) Edge.glow(HOT, p.a * .8); }
            case CARRY -> {
                if (p.mine() && p.gone < 0) Edge.glow(HOT, p.a * .55);
                // скрип і ланцюг у такт крокам
                if (e != null && p.gone < 0 && p.life % 16 == 0 && e.getDeltaMovement().horizontalDistanceSqr() > .002) {
                    e.level().playLocalSound(e.getX(), e.getY() + 1, e.getZ(), p.life % 32 == 0 ? SoundEvents.CHAIN_STEP : SoundEvents.WOOD_STEP, SoundSource.PLAYERS, .3f, .5f, false);
                }
            }
            case COFFIN -> {
                if (p.age < 50 && mc.player.distanceToSqr(p.now.at()) < 40 * 40) { Edge.hush(6); Edge.glow(0x000000, 1); }
                if (p.age == 58 && mc.player.distanceToSqr(p.now.at()) < 40 * 40) Edge.shake(.9);
                if (p.age > 100 && p.age < 140 && p.age % 14 == 0) Edge.shake(.35);
            }
            default -> { }
        }
    }

    static void draw(Prop p, Pix x, float pt) {
        switch (p.now.kind()) {
            case GAZE -> { for (int i = 0; i < 26 * p.a; i++) { double q = x.loop(i, .7); x.spark(i % 3 == 0 ? "#6f6266" : "#bbaeb0", (rnd(i, 1) - .5) * 14, 12 + q * 34, (rnd(i, 2) - .5) * 14, 1.6); } }
            case BITTEN -> bitten(p, x, pt);
            case CARRY -> {
                Entity e = p.entity();
                if (e == null) return;
                double a = Math.toRadians(-body(e, pt));
                x.in(0, 0, 0).ry(a);
                for (int i = 0; i < 6 + 40 * p.a(pt); i++) { double q = x.loop(i, .5); x.spark(i % 4 == 0 ? "#7d1420" : "#8f8790", (rnd(i, 1) - .5) * 14, 14 + q * 34, -9 - rnd(i, 2) * 6, 1.8); }
                x.out();
            }
            case COFFIN -> standing(p, x, pt);
            case BITE -> blood(p, x, pt);
            case KNEEL -> kneel(p, x, pt);
            case BATS -> bats(p, x, pt);
            default -> { }
        }
    }

    private static double body(Entity e, float pt) { return e instanceof LivingEntity l ? Mth.rotLerp(pt, l.yBodyRotO, l.yBodyRot) : e.getYRot(); }

    // ── домовина ───────────────────────────────────────────────────────────

    /** Домовина стоїть, віком до +z. open 0..1 — віко падає вперед, knock — підскакує від стуку, glow — світло зсередини. */
    static void coffin(Pix x, double open, double knock, double glow) {
        Rig.of("coffin").still(x, new Moves.Pose().r("lid", 1.5 * open, 0, knock * .05).t("lid", 0, -.4 * open, knock * 1.3 + 1.5 * open));
        x.box(lit("#ff2036").fade(glow * (1 - open)), 0, 1, 3.1, 12.4, 22, .5);
        x.glow("#ff2036", 0, 12, 5, 34, glow * (open > .5 ? .7 : .35));
    }

    private static void standing(Prop p, Pix x, float pt) {
        double s = p.s(pt), open = Math.pow(cl((s - 2.6) / .55), 2), bounce = s > 3.15 ? Math.max(0, Math.sin((s - 3.15) * 14)) * .1 * cl(1 - (s - 3.15) * 2) : 0, knock = s < 2.6 ? Math.max(0, Math.sin(s * 14)) * cl(s - .4) * 1.4 : 0;
        x.in(0, 0, 0).ry(Math.toRadians(-p.now.yaw())).size(2.05 * p.shown(pt)).rz(s < 2.6 ? Math.sin(s * 28) * .025 * cl(s - 1) : 0);
        coffin(x, open - bounce, knock, s < 2.6 ? .4 + .6 * knock : 1 - .7 * cl((s - 5) / 3));
        x.out();
        if (s < 9) for (int i = 0; i < 70; i++) {              // туман стягується до домовини
            double q = x.loop(i, .3), a = rnd(i, 1) * 6.283, d = 90 * (1 - q) + 6;
            x.spark(i % 3 == 0 ? "#5f1a28" : "#3a2a33", Math.cos(a) * d, 1 + rnd(i, 2) * 5, Math.sin(a) * d, 4 * cl(9 - s));
        }
        if (s > 3.1 && s < 4.4) { double q = (s - 3.1) / 1.3, y = Math.toRadians(-p.now.yaw()); for (int i = 0; i < 60; i++) { double a = rnd(i, 1) * 6.283, d = (20 + 50 * rnd(i, 3)) * Math.sqrt(q); x.spark(i % 3 == 0 ? "#8a7a72" : "#4a3a34", Math.sin(y) * 28 + Math.cos(a) * d, 2 + rnd(i, 2) * 18 * q, Math.cos(y) * 28 + Math.sin(a) * d, 5 * (1 - q)); } }
    }

    // ── предок ─────────────────────────────────────────────────────────────

    static final int[] LONG = {0, 34, 58, 56, 40, 30, 30, 48, 94, 60};
    /** Який прийом триває: остання подія на Предкові. */
    static Prop move(Entity m) {
        Prop last = null;
        for (Prop c : Props.CUES) if (c.now.kind() == ANCIENT && c.now.entity() == m.getId()) last = c;
        return last != null && last.age <= LONG[last.now.n()] ? last : null;
    }

    static void ancestor(Prop p, LivingEntity m, Pix x, float pt) {
        if (m.deathTime > 0) return;                    // далі його малює KNEEL
        double yaw = Math.toRadians(-body(m, pt)), s = p.s(pt);
        boolean scene = p.now.n() == 0;
        if (scene && s < 2.75 && x.melt == null) return;
        Prop c = move(m);
        int n = c == null ? 0 : c.now.n();
        double u = c == null ? 0 : c.s(pt), come = scene ? ez((s - 4.2) / 1.6) : 1;
        if (n == ua.rasy.upyr.Crypt.VANISH && u > .3) return;
        double thin = n == ua.rasy.upyr.Crypt.VANISH ? 1 - cl(u / .3) : n == ua.rasy.upyr.Crypt.STRIKE ? ez(u / .25) : 1;
        x.hurt = m.hurtTime > 0;
        x.in(0, 0, 0).ry(yaw).in(0, 0, -24 * (1 - come));
        if (p.now.n() == 2) {
            double grow = n == ua.rasy.upyr.Crypt.MORPH ? .75 + .25 * ez((u - 1.5) / .3) : 1;
            x.size(1.3 * grow); Rig.of("bloodbeast").draw(m, x, pt, n == ua.rasy.upyr.Crypt.MORPH ? 0 : n, u);
        } else { x.size(1.3 * thin, 1.3 * (2 - thin), 1.3 * thin); Rig.of("ancestor").draw(m, x, pt, scene ? 21 : n, scene ? s - 2.75 : u); }
        x.out(); x.out();
        x.hurt = false;
    }

    private static final Moves.State LAST = new Moves.State(3);
    /** Після перемоги: знову людина, стає на коліно, кладе корону й розсипається. */
    private static void kneel(Prop p, Pix x, float pt) {
        double s = p.s(pt);
        if (s > 4.4) { if (p.melt == null) p.melt = new Melt(Melt.LOST, 0, p.owner); p.gone = (int) ((s - 4.4) * 20); }
        LAST.t = p.melt == null ? x.t : LAST.t; LAST.move = 20; LAST.s = s;
        if (p.gone < 40) {
            x.in(0, 0, 0).ry(Math.toRadians(-p.now.yaw())).size(1.3);
            Rig.of("ancestor").still(x, Moves.of("ancestor", LAST));
            x.out();
        }
        Melt was = x.melt; x.melt = null;
        for (int i = 0; i < 16; i++) {                         // бувша подоба злітає з нього зграєю
            double q = cl((s - i * .03) / 1.3), a = i * 2.4 + q * 3, d = 12 + 130 * q * q;
            if (q >= 1) continue;
            x.in(Math.cos(a) * d, 20 + rnd(i, 1) * 26 + q * 60, Math.sin(a) * d).ry(-a + 1.57).size(1.1 * (1 - q * q));
            bat(x, i, 0); x.out();
        }
        for (int i = 0; i < 30 * cl(s - 4.4) * cl(7 - s); i++) { double q = x.loop(i, .5); x.spark(i % 3 == 0 ? "#ff5a5a" : "#9a8a94", (rnd(i, 1) - .5) * 30, 4 + q * 70, (rnd(i, 2) - .5) * 30, 2.4 * (1 - q)); }
        x.melt = was;
    }

    // ── укус ───────────────────────────────────────────────────────────────

    /** Червоні очі й дві цятки на шиї: видно, кого вже вкушено. */
    private static void bitten(Prop p, Pix x, float pt) {
        if (!(p.entity() instanceof LivingEntity v)) return;
        double k = p.shown(pt);
        boolean asleep = Props.cueOn(BITE, v) != null;
        if (asleep) Mavka.eyes(x, v, pt, "#ff2036", k);
        x.in(0, 0, 0).ry(Math.toRadians(-body(v, pt)));
        for (int e = -1; e <= 1; e += 2) x.box(lit("#ff2036"), 4.2, 21.8, e * .9 + .4, .7 * k, 1.1, 1.1);
        x.out();
    }

    /** Нитка крові з окремих крапель: від шиї жителя до руки Упиря. */
    private static void blood(Prop p, Pix x, float pt) {
        double s = p.s(pt);
        Entity v = p.entity(), u = Minecraft.getInstance().level.getEntity(p.now.n());
        if (v == null || u == null || s > 2) return;
        Vec3 d = u.getPosition(pt).subtract(v.getPosition(pt));
        double a = Math.toRadians(-body(u, pt));
        double tx = d.x * 16 + Math.cos(a) * -6 + Math.sin(a) * 5, ty = d.y * 16 + 15, tz = d.z * 16 + Math.sin(a) * 6 + Math.cos(a) * 5;
        for (int i = 0; i < 28; i++) {
            double q = s * 1.1 - i / 28.0;
            if (q < 0 || q > 1) continue;
            x.spark(i % 4 == 0 ? "#ff5060" : "#c00e24", tx * q + (rnd(i, 1) - .5) * 1.4, 23 + (ty - 23) * q + Math.sin(q * 3.14) * 9, tz * q + (rnd(i, 2) - .5) * 1.4, 1.2 + rnd(i, 3));
        }
        x.glow("#ff2036", tx, ty, tz, 14, Math.min(1, s) * cl(2 - s));
    }

    // ── кажан ──────────────────────────────────────────────────────────────

    /** Один зі зграї; tuck 1 — склав крила. */
    static void bat(Pix x, int i, double tuck) { Rig.of("bat").still(x, Moves.bat(x.t * (19 + 5 * rnd(i, 4)) + i * 1.7, tuck, .3 * (1 - tuck))); }

    /** Де у постаті людини сидить кожен кажан. */
    private static final double[][] BODY = {{0, 25, 0}, {-5, 20, 1}, {0, 20, 2}, {5, 20, 1}, {-7, 14, 0}, {-2, 14, 2}, {3, 14, -2}, {7, 14, 0}, {-3, 9, 1}, {3, 9, 1}, {-3, 4, 0}, {3, 4, 0}, {-3, -1, 0}, {3, -1, 0}, {0, 17, -3}, {0, 22, -2}};
    private static final double FAR = 165;

    /** Перетворення. n 0: тіло розсипається на зграю, вона розлітається й за десять блоків тане. n 1: злітається, обліплює постать і стає людиною. */
    private static void bats(Prop p, Pix x, float pt) {
        double s = p.s(pt), yaw = p.entity() == null ? 0 : Math.toRadians(-body(p.entity(), pt));
        boolean back = p.now.n() == 1, eyes = p.mine() && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        for (int i = 0; i < BODY.length; i++) {
            double[] h = BODY[i];
            double hx = h[0] * Math.cos(yaw) + h[2] * Math.sin(yaw), hz = -h[0] * Math.sin(yaw) + h[2] * Math.cos(yaw), a = i * 2.4 + .7, up = .12 + .5 * rnd(i, 2), late = i * .02;
            double q = back ? 1 - cl((s - late) / .85) : cl((s - late) / 1.7), go = back ? q * q : q * (.55 + .45 * q), turn = a + (1 - go) * (back ? 2.6 : -1.8) * (go > 0 ? 1 : 0), d = FAR * go;
            double far = cl((d - FAR * .5) / (FAR * .5)), size = back ? 1 - far : 1 - far * far * (3 - 2 * far), tuck = back ? cl((s - late - .7) / .2) : 1 - cl((s - late) / .15);
            if (back) size *= 1 - ez((s - 1.05 - late * .6) / .35); else size *= .6 + .4 * cl(s * 5);
            double px = hx + Math.cos(turn) * d, py = h[1] + up * d + Math.sin(s * 7 + i) * 3 * Math.min(1, go * 4), pz = hz + Math.sin(turn) * d;
            if (size < .02 || eyes && px * px + pz * pz < 26 * 26) continue;
            x.in(px, py, pz).ry(tuck > .5 ? yaw : back ? -turn - 1.57 : -turn + 1.57).size(size * 1.05);
            bat(x, i, tuck); x.out();
        }
        double puff = back ? cl((s - .85) / .7) : cl(s / .6);
        if (puff > 0 && puff < 1) for (int i = 0; i < 46; i++) { double a = rnd(i, 1) * 6.283, d = 5 + 22 * puff * rnd(i, 2); x.spark(i % 4 == 0 ? "#ff2036" : i % 2 == 0 ? "#3a121e" : "#1a0c12", Math.cos(a) * d, 2 + rnd(i, 3) * 30 + puff * 6, Math.sin(a) * d, 3.4 * (1 - puff)); }
    }

    /** Гравець у формі кажана. */
    static void flying(LivingEntity e, Pix x, float pt) {
        double v = e.getDeltaMovement().horizontalDistance(), yaw = Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot), calm = 1 - cl(v * 3), vy = e.getY() - e.yo;
        double turn = Mth.wrapDegrees(e.yBodyRot - e.yBodyRotO);
        x.in(0, 1 + x.sn(3.1, 1.2) * calm, 0).ry(Math.toRadians(-yaw)).rz(cl(Math.abs(turn) / 20) * Math.signum(turn) * .6).size(1.15);
        Rig.of("bat").still(x, Moves.bat(x.t * (15 + 9 * cl(vy * 3) + 6 * calm), vy < -.12 ? .35 : 0, .1 + .75 * cl(v * 2)).r("head", 0, Math.toRadians(-Mth.wrapDegrees(Mth.rotLerp(pt, e.yHeadRotO, e.getYHeadRot()) - yaw)), 0));
        x.out();
    }

    // ── чорне сонце ────────────────────────────────────────────────────────

    /** Сонце на мить стає чорним диском у кривавому обідку: лише для того, хто на нього дивився. */
    static void sky(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Prop p = Props.cueOn(SEAL, mc.player);
        if (p == null || mc.player.level().dimension() != net.minecraft.world.level.Level.OVERWORLD) return;
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        double s = p.s(pt), k = Math.min(1, s * 6) * cl((2.4 - s) * 2);
        if (k <= 0) return;
        float a = mc.level.getSunAngle(pt);
        Vec3 d = new Vec3(-Math.sin(a), Math.cos(a), 0).scale(100), v = new Vec3(Math.cos(a), Math.sin(a), 0);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        double beat = 1 + .12 * Math.max(0, 1 - Math.abs(s - .35) * 3);
        for (int i = 6; i >= 0; i--) disc(e.getModelViewMatrix(), d, v, (i == 0 ? 15 : 17 + i * 2.6 * beat), i == 0 ? 0x060206 : 0xd1122b, i == 0 ? k : i == 1 ? k : k * (.32 - i * .045));
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void disc(Matrix4f m, Vec3 d, Vec3 v, double r, int c, double a) {
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int[][] q = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int[] i : q) b.addVertex(m, (float) (d.x + v.x * r * i[0]), (float) (d.y + v.y * r * i[0]), (float) (r * i[1])).setColor((int) (cl(a) * 255) << 24 | c);
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    /** Те, що гравець носить на собі: домовина на ланцюгах, печатка на руці, червоні очі. */
    static final class Worn extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        Worn(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> r) { super(r); }

        @Override
        public void render(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer p, float swing, float amount, float pt, float age, float yaw, float pitch) {
            Prop carry = Props.on(CARRY, p), gaze = Props.on(GAZE, p), seal = Props.cueOn(SEAL, p), knock = Props.cueOn(KNOCK, p);
            if (p.isInvisible() || carry == null && gaze == null && seal == null) return;
            Pix x = new Pix(ps, buf, light, Props.time(pt));
            if (carry != null) {
                ps.pushPose();
                getParentModel().body.translateAndRotate(ps);
                flip(ps, 12);
                double q = knock == null ? 0 : Math.max(0, Math.sin(knock.s(pt) * 16)) * cl(1.2 - knock.s(pt)), k = carry.shown(pt), turn = Mth.clamp(Mth.wrapDegrees(p.yBodyRot - p.yBodyRotO), -12, 12), step = Math.abs(Math.sin(swing * .666)) * amount;
                carry.look += (turn * .02 - carry.look) * .12;                     // важка: відстає на поворотах і осідає на кожному кроці
                x.in(0, -7.5 - step * .5, -5.4).rz(Math.sin(swing * .666 - .5) * .05 * amount + carry.look).rx(.07 + step * .03).ry(Math.PI).size(Math.max(.01, .98 * k));
                coffin(x, 0, q, .25 + .6 * q + .7 * carry.a(pt));
                x.out();
                String L = "#4a2d1b", D = "#33200f";
                for (int e = -1; e <= 1; e += 2) {                                 // шкіряні лямки: через плече, по грудях, під руку
                    x.box(L, 2.7 * e, 4, 2.35, 1.6, 8.4, .7); x.box(D, 2.7 * e, 12, -.4, 1.6, .7, 6.4); x.box("gold", 2.7 * e, 7.6, 2.8, 2, 1.6, .4);
                    x.in(2.7 * e, 4.2, 2.3).rz(e * .85); x.box(L, 0, -4, 0, 1.5, 4.4, .65); x.out();
                    x.box(L, 4.4 * e, 1, -.6, .7, 1.6, 6);
                }
                x.box("iron", 0, 6.2, 2.7, 4.6, .7, .5); x.box("iron", 0, 5.8, 2.9, 1.4, 1.5, .5);
                ps.popPose();
            }
            if (gaze != null || seal != null) {
                ps.pushPose();
                getParentModel().head.translateAndRotate(ps);
                flip(ps, 0);
                double k = seal != null ? 1 : gaze.a(pt);
                for (int e = -1; e <= 1; e += 2) x.box(lit("#ff3344").fade(k), 2 * e, 3.2, 4.05, 1.8, 1.1, .3);
                ps.popPose();
            }
            if (seal != null) {
                ps.pushPose();
                getParentModel().rightArm.translateAndRotate(ps);
                flip(ps, 0);
                x.box(lit("#ff3b3b"), 1, -7, 2.1, 3, 3, .4); x.box(lit("#2a0409"), 1, -6.2, 2.2, 1.4, 1.4, .5);
                x.glow("#ff2036", 1, -6, 3, 16, 1 - cl(seal.s(pt) - 2));
                ps.popPose();
            }
        }

        /** Модель гравця дивиться вниз і назад; тут знову y вгору, а z уперед. */
        private static void flip(PoseStack ps, double y) {
            ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
            ps.translate(0, y, 0);
            ps.mulPose(Axis.XP.rotationDegrees(180));
        }
    }

    private Upyr() {}
}
