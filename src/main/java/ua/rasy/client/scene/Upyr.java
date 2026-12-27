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

/** Сцени Упиря: погляд на сонце, укус, домовина на спині, вихід предка, форма кажана. */
final class Upyr {
    private static final int HOT = 0xff7a1a;

    /** Щойно прийшла разова подія. */
    static void cue(Prop p) {
        switch (p.now.kind()) {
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

    /** Домовина догори дном не буває: низ у нулі, віко з боку -z. open 0..1 — віко відлітає, jump — підскакує від стуку. */
    static void coffin(Pix x, double open, double jump, double slit) {
        x.box("dark", 0, 0, 0, 9, 8, 5); x.box("dark", 0, 8, 0, 13, 9, 5); x.box("dark", 0, 17, 0, 9, 5, 5);
        if (open > 0) { x.box(lit("#2a0409"), 0, 1.5, -2.2, 7, 7, 1); x.box(lit("#3d060d"), 0, 8, -2.2, 10.5, 8.5, 1); x.box(lit("#2a0409"), 0, 16.5, -2.2, 7, 4, 1); }
        x.in(0, 0, -3 - jump * 2 - open * 12).ry(jump * .15).rx(-1.5 * open);
        x.box("spruce_planks", 0, .5, 0, 8, 7.5, 1.4); x.box("spruce_planks", 0, 8, 0, 12, 8, 1.4); x.box("spruce_planks", 0, 16, 0, 8, 5, 1.4);
        x.box("gold", 0, 8, -1, 1.6, 9, .8); x.box("gold", 0, 12.5, -1, 6, 1.6, .8);
        x.out();
        x.box("iron", 0, 5, 0, 13.6, 1.2, 5.8); x.box("iron", 0, 14, 0, 13.6, 1.2, 5.8);
        // червона щілина під віком
        x.box(lit("#ff2036").fade(slit), 0, .8, -2.9, 9.4 * .9, 20, .5);
        x.glow("#ff2036", 0, 11, -5, 30, slit * .4);
    }

    private static void standing(Prop p, Pix x, float pt) {
        double s = p.s(pt), open = ez((s - 2.6) / 1), slit = s < 2.6 ? .3 + .5 * Math.abs(Math.sin(s * 3)) : 1 - .8 * cl((s - 5) / 3), k = p.shown(pt);
        x.in(0, -46 * (1 - k), 0).ry(Math.toRadians(-p.now.yaw()) + Math.PI);
        x.in(0, 0, 0).size(2.1); coffin(x, open, s < 2.6 ? Math.max(0, Math.sin(s * 14)) * cl(s - 1) * .5 : 0, slit); x.out();
        if (s < 9) for (int i = 0; i < 70; i++) {              // туман стягується до домовини
            double q = x.loop(i, .3), a = rnd(i, 1) * 6.283, d = 70 * (1 - q) + 6;
            x.spark(i % 3 == 0 ? "#5f5669" : "#8f8399", Math.cos(a) * d, 1 + rnd(i, 2) * 5, Math.sin(a) * d, 4 * cl(9 - s));
        }
        if (s > 2.6 && s < 4) for (int i = 0; i < 40; i++) { double q = (s - 2.6) / 1.4, a = rnd(i, 1) * 6.283; x.spark("#4a3018", Math.cos(a) * 50 * q, 24 + rnd(i, 2) * 40 * q - q * q * 50, -8 - Math.abs(Math.sin(a)) * 50 * q, 2.5); }
        x.out();
    }

    // ── предок ─────────────────────────────────────────────────────────────

    /** rise 0..1 виходить, walk — хода, strike 0..1 — удар плащем, scatter — плащ розлітається, kneel — стає на коліно. */
    private static void old(Pix x, double rise, double walk, double strike, double scatter, double kneel, double nod, double turn) {
        double step = Math.sin(x.t * 4) * .35 * walk;
        x.in(0, -7 * kneel, 0);
        for (int e = -1; e <= 1; e += 2) {
            x.in(2 * e, 12, 0).rx(e * step - (e > 0 ? 1.3 * kneel : 0));
            x.box("#160a10", 0, -7, 0, 3.9, 7, 4);
            x.in(0, -7, 0).rx(1.4 * kneel); x.box("#0d060a", 0, -5, 0, 3.8, 5, 3.9); x.out();
            x.out();
        }
        x.in(0, 12, 0).rx(.3 * (1 - rise) + .55 * kneel + .25 * strike);
        x.box("#2a0c14", 0, 0, 0, 8, 12, 4); x.box("#5a1220", 0, 2, 2.1, 3, 9, .5); x.box("gold", 0, 7.5, 2.5, 1.6, 1.6, .6);
        for (int e = -1; e <= 1; e += 2) {
            x.in(6 * e, 11, 0).rx(-1.5 * (1 - rise) - 2.2 * strike - e * step * .8 - .6 * kneel).rz(e * (.25 * strike + .08));
            x.box("#2a0c14", 0, -6, 0, 4, 7, 4); x.box("#b9aeb4", 0, -11, 0, 3.6, 5, 3.6);
            for (int f = -1; f <= 1; f++) x.box("#1a1014", f * 1.2, -13, 1.2, .8, 2.4, .8);
            x.out();
        }
        // комір і плащ: чим далі розсип, тим менше тканини й більше кажанів
        for (int e = -1; e <= 1; e += 2) x.box("#7a1020", 5 * e, 4, -3.2, 5, 9, 1);
        x.in(0, 11, -2.6).rx(.12 + .9 * strike + x.sn(2, .05) + .25 * walk);
        x.box("#3a0a14", 0, -21 * (1 - .6 * scatter), 0, 12 + 8 * strike, 21 * (1 - .6 * scatter), 1);
        x.box("#7a1020", 0, -20 * (1 - .6 * scatter), .7, 10 + 7 * strike, 20 * (1 - .6 * scatter), .4);
        x.out();
        x.in(0, 12, 0).ry(turn).rx(nod + .5 * kneel);
        x.box("#b9aeb4", 0, 0, 0, 8, 8, 8); x.box("#d9d3dc", 0, 6.5, -.3, 8.6, 2.2, 8.6); x.box("#d9d3dc", 0, -4, -4, 8.5, 11, 1.2);
        x.box("#d9d3dc", 0, -4, 4.1, 3, 5, .8);
        x.box("gold", 0, 8.4, 0, 7, 1.4, 7); for (int i = 0; i < 4; i++) { x.in(0, 9.6, 0).ry(i * 1.5708); x.box("gold", 0, 0, 3, 1.4, 2.4, .8); x.out(); }
        for (int e = -1; e <= 1; e += 2) { x.box(lit("#ff3344"), 2 * e, 3.4, 4, 1.8, 1.4, .6); x.glow("#ff2036", 2 * e, 4, 5, 9, .7); }
        for (int e = -1; e <= 1; e += 2) x.box(m("#ffffff"), 1.2 * e, .6, 4.1, .8, 1.4, .5);
        x.out();
        x.out();
        x.out();
        // половина плаща летить слідом
        int n = 5 + (int) (9 * scatter);
        for (int i = 0; i < n; i++) {
            double a = i * 2.4 + x.t * 1.3, d = 9 + 9 * rnd(i, 1) + 26 * scatter;
            x.in(Math.cos(a) * d, 10 + rnd(i, 2) * 26 + x.sn(2, 3, i), -8 - 8 * rnd(i, 3) + Math.sin(a) * d * .6).ry(-a).size(.55);
            bat(x, i);
            x.out();
        }
    }

    static void ancestor(Prop p, LivingEntity m, Pix x, float pt) {
        if (m.deathTime > 0) return;                    // далі його малює KNEEL
        double yaw = Math.toRadians(-body(m, pt));
        boolean scene = p.now.n() == 0;
        double s = p.s(pt), rise = scene ? ez((s - 3) / 2.2) : 1, come = scene ? ez((s - 5) / 3) : 1;
        if (scene && s < 2.6) return;
        double speed = m.getDeltaMovement().horizontalDistance(), blow = scene ? 0 : Math.max(0, Math.sin(x.t * 1.4)) > .92 ? Math.max(0, Math.sin(x.t * 1.4) - .92) / .08 : 0;
        double hurt = m.hurtTime > 0 ? (m.hurtTime - pt) / 10 : 0;
        x.in(0, scene ? 0 : 3 + x.sn(1.6, 2), 0).ry(yaw).in(0, 0, -26 * (1 - come)).size(1.72);
        old(x, rise, scene ? cl(Math.sin(come * 3.14) * 1.4) : Math.min(1, speed * 5) * .6, blow, cl(hurt), 0,
                Math.toRadians(Mth.lerp(pt, m.xRotO, m.getXRot())) * .6, Math.toRadians(-Mth.wrapDegrees(Mth.rotLerp(pt, m.yHeadRotO, m.getYHeadRot()) - body(m, pt))));
        x.out(); x.out();
    }

    /** Після перемоги предок стає на коліно й тане кажанами. */
    private static void kneel(Prop p, Pix x, float pt) {
        double s = p.s(pt), k = ez(s / .8), melt = cl((s - 1.7) / 1.6);
        x.in(0, 0, 0).ry(Math.toRadians(-p.now.yaw())).size(1.72);
        if (melt < 1) { x.in(0, 0, 0).size(1 - melt * .35, 1 - melt * .9, 1 - melt * .35); old(x, 1, 0, 0, melt, k, .3 * k, 0); x.out(); }
        for (int i = 0; i < 14 * Math.ceil(melt); i++) {
            double a = i * .9 + melt * 5;
            x.in(Math.cos(a) * 46 * melt, 12 + rnd(i, 1) * 20 + melt * 50, Math.sin(a) * 46 * melt).ry(-a).size(.7 * (1 - melt * .8));
            bat(x, i);
            x.out();
        }
        x.out();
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

    static void bat(Pix x, int i) {
        x.box("#3a2a34", 0, -3, 0, 4, 6, 3); x.box("#4a3540", 0, 3, 1, 4, 4, 4);
        double f = .2 + Math.sin(x.t * 18 + i) * .8;
        for (int e = -1; e <= 1; e += 2) {
            x.box("#4a3540", 1.2 * e, 6.5, 1, 1.2, 2, 1); x.box(lit("#ff3344"), e, 4.6, 3.1, .8, .8, .4);
            x.in(2 * e, 0, 0).ry(-e * f); x.box("#5a1f30", 4.5 * e, -3, 0, 9, 6, .7); x.box("#3a121e", 10 * e, -1, 0, 4, 4, .6); x.out();
        }
    }

    /** Сім малих кажанів злітаються в одного або розлітаються. */
    private static void bats(Prop p, Pix x, float pt) {
        double q = cl((p.age + pt) / 14), w = Math.sin(q * 3.14);
        for (int i = 0; i < 7; i++) {
            double a = i * .9 + q * 6;
            x.in(Math.cos(a) * 30 * w, 16 + Math.sin(i * 2) * 12 * w, Math.sin(a) * 30 * w).ry(-a).size(.8);
            bat(x, i);
            x.out();
        }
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
                double q = knock == null ? 0 : Math.max(0, Math.sin(knock.s(pt) * 16)) * cl(1.2 - knock.s(pt)), k = carry.shown(pt);
                x.in(0, -3, -6.5).rz(Math.sin(swing * .66) * .07 * amount).size(Math.max(.01, k));
                coffin(x, 0, q, .35 + .6 * q + .6 * carry.a(pt));
                x.out();
                for (int e = -1; e <= 1; e += 2) { x.box("iron", 2.6 * e, 0, 2.2, 1.2, 12, .5); x.box("iron", 2.6 * e, 11.6, -1, 1.2, .7, 6.5); }      // ланцюги на грудях і плечах
                x.box("iron", 0, 4, 2.4, 8.6, 1.2, .5);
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
