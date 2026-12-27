package ua.rasy.client.scene;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import ua.rasy.client.scene.Kit.*;
import ua.rasy.client.scene.Props.Prop;

import static ua.rasy.Look.*;
import static ua.rasy.client.scene.Pix.*;

/** Сцени Вовкулаки: меч у пеньку й привиди, стрічка запаху, альфа, загін зі смолоскипами, перевертання. */
final class Vovkulaka extends Act {
    /** Сірий, чорний і білий із рогами-гілками. */
    private static final Fur[] GHOSTS = {new Fur("#c4d8f5", "#8fa9d0", "#dfeaff", "#7ad0ff", 10, 20, 8, 9, 11, .62f, true), new Fur("#39415c", "#232a40", "#5a678c", "#9ad0ff", 11, 21, 9, 10, 12, .74f, true),
            new Fur("#f2f7ff", "#cfe0f5", "#ffffff", "#5ab8ff", 13, 23, 10, 11, 12, .7f, true)};
    private static final Fur ALPHA_FUR = new Fur("#3f4148", "#2c2e34", "#5d606b", "#ffcc33", 11, 22, 10, 10, 12, 1, false), PACK = new Fur("#777b85", "#5d616b", "#8d919b", "#ffe36b", 8, 16, 7, 7, 9, 1, false);
    /** Наскільки гравець принюхався: присів, і запах стає видимим. */
    private static float sniff;

    @Override int lasts(int k) { return switch (k) { case CLANG -> 14; case PULL -> 46; case SMOKE -> 24; case CAW -> 26; case MERCY -> 110; case ASH -> 60; case SNAP -> 16; case MORPH -> 34; default -> 0; }; }

    @Override
    void cue(Prop p) {
        Vec3 at = p.now.at();
        switch (p.now.kind()) {
            case CLANG -> { Kit.sound(at, SoundEvents.ANVIL_LAND, .35, 1.9); if (p.now.a() > 0) Edge.shake(.2); }
            case CAW -> { Kit.sound(at, SoundEvents.PARROT_IMITATE_PHANTOM, 1, 1.3); Edge.flash(0x702020, .35); }
            case ASH -> Kit.sound(at, SoundEvents.SOUL_ESCAPE.value(), 2, .6);
            case SNAP -> Kit.sound(at, SoundEvents.LEASH_KNOT_BREAK, 1.4, 1.5);
            case MORPH -> { if (p.mine()) Edge.shake(.5); }
            default -> { }
        }
    }

    @Override
    void tick(Prop p) {
        LocalPlayer me = Minecraft.getInstance().player;
        if (me == null) return;
        switch (p.now.kind()) {
            case SCENT -> {
                if (p.now.n() == 1) {
                    boolean low = me.isCrouching();
                    if (low && sniff < .05f) Kit.sound(me.position(), SoundEvents.FOX_SNIFF, .8, .8);
                    sniff += ((low ? 1 : 0) - sniff) * .12f;
                }
                Edge.veil(0x46505f, sniff * .38);
                Edge.glow(0x0a1420, sniff * .9);
            }
            case ALPHA -> {
                if (p.a > .2 && p.now.at().distanceTo(me.position()) < 24) {
                    Edge.glow(0x000000, .85);
                    if (p.life % 34 == 0) Kit.sound(p.at(1), SoundEvents.WOLF_PANT, 1.2, .5);
                }
            }
            case HUNTER -> { Entity2 e = near(p, me); if (e != null) Edge.glow(0xff8a3a, e.k * .4); }
            default -> { }
        }
    }
    private record Entity2(double k) {}
    private static Entity2 near(Prop p, LocalPlayer me) { double d = p.at(1).distanceTo(me.position()); return d > 14 ? null : new Entity2(1 - d / 14); }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double s = p.s(pt);
        switch (p.now.kind()) {
            case STUMP -> stump(p, x, pt);
            case SCENT -> scent(p, x, pt);
            case CLANG -> Kit.burst(x, "#e8f2ff", 14, 18, cl(s / .6), 34, 2);
            case PULL -> { if (p.now.entity() >= 0) return;
                double q = ez(s / .8), away = ez((s - 1.4) / .9);
                x.in(0, 14 + q * 34, 0).ry(s * 5 * (1 - away)).size(1 - away * .9); sword(x); x.out();
                x.glow("#cfe0ff", 0, 34 + q * 20, 0, 150 * (1 - away), 1 - away);
                Kit.burst(x, "#cfe6ff", 40, 60, cl(s / 1.6), 30, 3);
            }
            case SMOKE -> { double q = cl(s / 1.1); for (int i = 0; i < 34; i++) { double a = rnd(i, 1) * 6.283, r = (4 + rnd(i, 2) * 22) * (1 - q * .4); x.spark(i % 3 == 0 ? "#8fa9d0" : "#cfe0f8", Math.cos(a + q * 3) * r, rnd(i, 3) * 30 + q * 14, Math.sin(a + q * 3) * r, 5 * (1 - q)); } }
            case CAW -> { double q = cl(s / 1.2); for (int i = 0; i < 26; i++) x.spark("#c02a2a", (rnd(i, 1) - .5) * 30 * (1 + q), 6 + rnd(i, 2) * 30 + q * 20, (rnd(i, 3) - .5) * 30 * (1 + q), 3 * (1 - q)); }
            case MERCY -> mercy(p, x, s);
            case ASH -> {
                double q = cl(s / 3);
                for (int i = 0; i < 90; i++) { double u = cl(q * 1.5 - rnd(i, 4) * .5); x.spark(i % 4 == 0 ? "#6a6d78" : "#2c2e34", (rnd(i, 1) - .5) * 34 + u * 16, rnd(i, 2) * 22 + u * 40, (rnd(i, 3) - .5) * 44, 4 * (1 - u)); }
                x.in(0, 0, 0).ry(-Math.toRadians(p.now.yaw()));               // очі гаснуть останніми
                for (int e = -1; e <= 1; e += 2) x.box(lit("#ffcc33").fade(cl(2 - s)), 3 * e, 14, 34, 2, 2, 1);
                x.out();
            }
            case SNAP -> Kit.burst(x, "#ffe68a", 16, 24, cl(s / .7), 26, 2.4);
            case MORPH -> morph(x, s);
            case THREAD -> thread(p, x, pt);
            case HUNTER -> hunter(p, x, pt);
            default -> { }
        }
    }

    // ── I. меч у пеньку ────────────────────────────────────────────────────

    private static void sword(Pix x) { x.box("iron", 0, 0, 0, 3.4, 20, 1.4); x.box("dark", 0, 20, 0, 10, 2, 3); x.box("dark", 0, 22, 0, 2.4, 7, 2.4); x.box("gold", 0, 29, 0, 3, 2, 3); }

    private static void stump(Prop p, Pix x, float pt) {
        double k = p.shown(pt);
        x.in(0, -34 * (1 - k), 0);
        x.box("log", 0, 0, 0, 14, 15, 26); x.box("log", 0, 0, 0, 26, 15, 14); x.box("log", 0, 0, 0, 22, 15.2, 22); x.box("cut", 0, 15.2, 0, 22, .8, 22);
        int[][] root = {{15, 4}, {-15, 3}, {3, 16}, {-4, -15}};
        for (int[] a : root) { x.box("log", a[0], 0, a[1], 9, 5, 7); x.box("moss", a[0], 5, a[1], 6, .6, 5); }
        int gone = p.now.n();
        double[] r = {10, 7, 4};
        for (int i = 0; i < 3; i++) if (i >= gone) {               // кільце гасне з кожним переможеним привидом
            Mat m = lit("#cfe6ff").fade(.65 + x.sn(2, .3, i));
            x.box(m, 0, 16.1, r[i], r[i] * 2, .5, 1.3); x.box(m, 0, 16.1, -r[i], r[i] * 2, .5, 1.3); x.box(m, r[i], 16.1, 0, 1.3, .5, r[i] * 2); x.box(m, -r[i], 16.1, 0, 1.3, .5, r[i] * 2);
        }
        Prop clang = null;
        for (Prop c : Props.CUES) if (c.now.kind() == CLANG && c.now.at().distanceToSqr(p.now.at()) < 2) clang = c;
        double jerk = clang == null ? 0 : Math.sin(clang.s(pt) * 90) * 1.4 * cl(1 - clang.s(pt) * 1.6);
        x.in(jerk, 12 + (gone >= 3 ? 3 + x.sn(3, 1) : 0), 0); sword(x); x.out();
        x.glow("#a8ccff", 0, 20, 0, gone >= 3 ? 110 : 60, gone >= 3 ? .95 : .5 + x.sn(2, .2));
        for (int i = 0; i < 14; i++) { double q = x.loop(i, .3); x.spark("#cfe0f8", (rnd(i, 1) - .5) * 20, 16 + q * 40, (rnd(i, 2) - .5) * 20, 2 * (1 - q)); }
        x.out();
    }

    @Override boolean replaces(Prop p) { return p.now.kind() == GHOST || p.now.kind() == ALPHA; }

    @Override
    void entity(Prop p, LivingEntity m, Pix x, float pt) {
        double k = p.shown(pt), die = m.deathTime > 0 ? cl((m.deathTime + pt) / 18) : 0;
        x.ry(Kit.body(m, pt));
        if (p.now.kind() == GHOST) {
            int n = Math.min(2, p.now.n());
            Fur f = GHOSTS[n].fade(k * (1 - die));
            x.size((.9 + .25 * n) * (.4 + .6 * k));
            Kit.beast(x, f, Kit.walk(m, pt, 0, .1 + m.getViewXRot(pt) / 90), n < 2 ? y -> { } : y -> antlers(y, f.alpha()));
            x.glow("#7ab0ff", 0, 16, 0, 70, .5 * k * (1 - die));
            for (int i = 0; i < 26; i++) { double q = x.loop(i, .7); x.spark("#cfe0f8", (rnd(i, 1) - .5) * 14, 4 + rnd(i, 2) * 18 + q * 8 + die * 20, (rnd(i, 3) - .5) * 26 - q * 12, 3 * (1 - q)); }
            if (m.hurtTime > 0) Kit.burst(x, "#ffffff", 12, 26, 1 - m.hurtTime / 10.0, 16, 3);
            return;
        }
        double lie = ez(p.a(pt));
        x.size(1.55);
        Kit.beast(x, ALPHA_FUR, Kit.walk(m, pt, lie, lie * .35 + x.sn(1.5, .05)), Vovkulaka::scar);
        if (lie > .5) signs(x, m, pt);
    }

    private static void scar(Pix x) { x.box(lit("#c03a3a"), 1.8, -1, 5.8, .8, 6, .4); }

    private static void antlers(Pix x, float alpha) {
        for (int e = -1; e <= 1; e += 2) {
            x.in(e * 2, 4, 1).rz(-e * .45);
            Mat m = lit("#e8f4ff").fade(alpha);
            x.box(m, 0, 0, 0, 1.4, 13, 1.4); x.box(m, e * 2.5, 5, 0, 5, 1.3, 1.3); x.box(m, e * -1.5, 8, 2, 1.3, 5, 1.3); x.box(m, e * 1.8, 10, 0, 1.3, 4, 1.3);
            x.out();
        }
    }

    /** Над переможеним альфою два знаки: ікло — добити, кістка — пощадити. */
    private static void signs(Pix x, LivingEntity m, float pt) {
        x.in(0, 38, 0).ry(-Kit.body(m, pt) + Kit.face(m.getPosition(pt)));
        Mat red = lit("#ff4a4a"), white = lit("#f5f1e2");
        double y = x.sn(3, 1.4);
        x.in(-13, y, 0); x.box(red, 0, 0, 0, 5, 5, 3); x.box(red, .8, -5, 0, 3.4, 5, 3); x.box(red, 1.6, -9, 0, 1.8, 4, 3); x.out();
        x.in(13, -y, 0); x.box(white, 0, -6, 0, 3, 12, 3); for (int a = -1; a <= 1; a += 2) { x.box(white, 2 * a, -8, 0, 3.4, 3.4, 3); x.box(white, 2 * a, 4, 0, 3.4, 3.4, 3); } x.out();
        x.glow("#ff3a3a", -13, y, 0, 34, .5); x.glow("#fff2c8", 13, -y, 0, 34, .5);
        x.out();
    }

    /** Пощада: встав, торкнувся чолом, завив; зграя відповіла. */
    private static void mercy(Prop p, Pix x, double s) {
        double lie = 1 - ez(s / 1.2), howl = ez((s - 2) / .5) * (1 - ez((s - 4.6) / .6)), k = 1 - ez((s - 4.8) / .6);
        x.ry(-Math.toRadians(p.now.yaw()));
        x.in(0, 0, 0).size(1.55); Kit.beast(x, ALPHA_FUR.fade(k), new Gait(0, 0, lie, .5 * ez(s) * (1 - howl) - howl, 1), Vovkulaka::scar); x.out();
        for (int e = -1; e <= 1; e += 2) {
            double in = ez((s - 1.6) / .8) * k;
            x.in(e * 60, 0, -46).ry(-e * .6); Kit.beast(x, PACK.fade(in), new Gait(0, 0, 0, -.9 * ez((s - 2.8 - (e + 1) * .15) / .4), 1)); x.out();
        }
        x.glow("#cfe0ff", 0, 40, 10, 120, .5 * howl);
        for (int i = 0; i < 20; i++) { double q = x.loop(i, .5); x.spark("#ffe9a8", (rnd(i, 1) - .5) * 40, 10 + q * 50, (rnd(i, 2) - .5) * 40, 2.4 * (1 - q) * k); }
    }

    // ── II. запах ──────────────────────────────────────────────────────────

    /** Кущ із клаптиком шерсті й стрічка запаху від гравця: справжній слід в'ється рівно, хибний тремтить і рветься. */
    private static void scent(Prop p, Pix x, float pt) {
        boolean good = p.now.n() == 1;
        double k = p.shown(pt), deep = sniff * k;
        x.in(0, -16 * (1 - k), 0); x.box("#5a4a34", 0, 0, 0, 2, 13, 2); x.in(0, 5, 0).ry(.6); x.box("#5a4a34", 4, 0, 0, 8, 1.8, 1.8); x.box("#5a4a34", -3, 3, 0, 6, 1.6, 1.6); x.box("#4a3c2a", 0, 5, 3, 1.6, 1.6, 7); x.out();
        if (good) { x.box("#f2f6ff", 7, 5 + Math.abs(x.sn(3, 1)), 0, 3.4, 3.4, 2); if (deep > .1) x.glow("#dfeaff", 7, 7, 0, 24, deep); }
        x.out();
        LocalPlayer me = Minecraft.getInstance().player;
        if (deep < .05 || me == null) return;
        Vec3 to = me.getPosition(pt).subtract(p.now.at()).scale(16);
        double len = Math.max(1, Math.hypot(to.x, to.z));
        Vec3 side = new Vec3(-to.z / len, 0, to.x / len), was = null;
        int n = Math.min(70, (int) (len / 7));
        for (int i = 0; i <= n; i++) {
            double u = i / (double) n, j = good ? 0 : Math.sin(i * 7 + x.t * 20) * 4, w = Math.sin(u * 9 + x.t * 2) * 9;
            Vec3 now = new Vec3(to.x * u + side.x * w, to.y * u + 10 + Math.sin(u * 11 + x.t * 2) * 4 + j, to.z * u + side.z * w);
            if (was != null && (good || i * 7 % 5 > 1)) x.line(lit(good ? "#2f9bff" : "#5f86ff").fade(deep * .8 * Math.min(1, (1 - u) * len / 48)), was, now, 2.2);
            was = now;
        }
        for (int i = 0; i < 12; i++) {                              // ямки слідів до куща
            double u = (i + .5) / 12, w = (i % 2 - .5) * 7, gx = to.x * u + side.x * w, gz = to.z * u + side.z * w, y = Kit.ground(p.now.at(), gx, gz);
            if (Double.isNaN(y)) continue;
            x.in(gx, y + .2, gz).ry(Math.atan2(-to.x, -to.z) + (good ? 0 : rnd(i, 1) * 2));
            for (int e = -1; e <= 1; e += 2) x.box(lit("#9fd4ff").fade(deep * .8), e * 1.6, 0, 0, 2, .3, 5);
            x.out();
        }
    }

    // ── IV. загін ──────────────────────────────────────────────────────────

    private static void hunter(Prop p, Pix x, float pt) {
        if (!(p.entity() instanceof LivingEntity m) || !m.isAlive()) return;
        x.ry(Kit.body(m, pt));
        if ((p.now.n() & 1) != 0) {
            x.in(-7.5, 17 + Math.sin(m.walkAnimation.position(pt) * .66), 5).rx(.35);
            x.box("plank", 0, 0, 0, 1.6, 10, 1.6); x.fire(0, 9, 0, .42);
            x.out();
        }
        if ((p.now.n() & 2) != 0) {                                 // прапор ватажка
            x.in(0, 14, -4); x.box("dark", 0, 0, 0, 2, 42, 2);
            for (int i = 0; i < 4; i++) x.box("red", 3 + i * 4, 23, Math.sin(x.t * 5 - i * .8) * i * .7, 4, 17, 1);
            x.box(lit("#f0e6d0"), 8, 28, Math.sin(x.t * 5 - 1.4) + .8, 6, 6, .6);
            x.out();
        }
        x.box(lit("#dfefff"), 8, 19 + x.sn(3, .3), 8, 1.4, 1.4, 5);   // срібний наконечник блищить
    }

    private static void thread(Prop p, Pix x, float pt) {
        var to = Minecraft.getInstance().level.getEntity(p.now.n());
        if (to == null || p.entity() == null) return;
        Vec3 d = to.getPosition(pt).subtract(p.at(pt)).scale(16), was = new Vec3(0, 22, 0);
        for (int i = 1; i <= 14; i++) {
            double u = i / 14.0;
            Vec3 now = new Vec3(d.x * u, d.y * u + 22 + Math.sin(u * 3.14) * 8 + Math.sin(u * 12 - x.t * 8) * 1.6, d.z * u);
            x.line(lit("#ffe68a").fade(.85), was, now, 1.4);
            was = now;
        }
        for (int i = 0; i < 8; i++) { double q = x.loop(i, .9); x.spark("#fff6c8", d.x * q, d.y * q + 24 + Math.sin(q * 3.14) * 8, d.z * q, 2.4); }
    }

    // ── перевертання ───────────────────────────────────────────────────────

    private static void morph(Pix x, double s) {
        double k = Math.sin(cl(s / 1.7) * 3.14);
        x.box(lit("#cfe0ff").fade(.22 * k), 0, 0, 0, 30, 150, 30); x.box(lit("#ffffff").fade(.2 * k), 0, 0, 0, 16, 170, 16);
        x.glow("#cfe0ff", 0, 60, 0, 130, k * .7);
        Kit.burst(x, "#8d92a0", 44, 46, cl((s - .4) / 1.2), 18, 3.4);
        Mat sh = m("#05060c").fade(.6 * k);                         // тінь стає вовчою раніше за тіло
        x.box(sh, 0, .3, 0, 10, .3, 30 * k); x.box(sh, 0, .3, 20 * k, 8, .3, 10);
        for (int e = -1; e <= 1; e += 2) x.box(sh, e * 3, .3, 27 * k, 2, .3, 5);
    }

    @Override
    void pose(Prop p, PlayerModel<?> m, float pt) {
        if (p.now.kind() == MORPH) {
            float k = (float) Math.sin(cl(p.s(pt) / 1) * Math.PI);
            m.body.xRot += .7f * k; m.head.xRot += .5f * k; m.leftArm.xRot -= 1.5f * k; m.rightArm.xRot -= 1.5f * k;
        } else if (p.now.kind() == PULL) {
            float k = (float) cl(p.s(pt) * 3) * (float) cl(3 - p.s(pt) * 1.6);
            m.leftArm.xRot += (-1.9f - m.leftArm.xRot) * k; m.rightArm.xRot += (-1.9f - m.rightArm.xRot) * k; m.leftArm.yRot += .4f * k; m.rightArm.yRot -= .4f * k;
        }
    }
}
