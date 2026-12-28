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
    private static final String[] GHOSTS = {"ghost_grey", "ghost_black", "ghost_horn"}, CLUES = {"clue_bush", "clue_bark", "clue_bed"};
    /** Коли людина вже стає звіром і коли звір знову людина. */
    private static final double RISEN = .5, BACK = .62;
    /** Наскільки гравець принюхався: присів, і запах стає видимим. */
    private static float sniff;

    @Override int lasts(int k) { return switch (k) { case CLANG -> 14; case PULL -> 46; case SMOKE -> 24; case CAW -> 26; case MERCY -> 110; case ASH -> 60; case SNAP -> 16; case MORPH -> 60; case HOWLED -> 48; case NETTED -> 34; case FLIPPED -> 12; case SOUL -> 26; case SNAPPED -> 16; case TORN -> 24; case GONEWHITE -> 70; case HEARTED -> 60; default -> 0; }; }

    @Override
    void cue(Prop p) {
        Vec3 at = p.now.at();
        switch (p.now.kind()) {
            case CLANG -> { Kit.sound(at, SoundEvents.ANVIL_LAND, .35, 1.9); if (p.now.a() > 0) Edge.shake(.2); }
            case CAW -> { Kit.sound(at, SoundEvents.PARROT_IMITATE_PHANTOM, 1, 1.3); Edge.flash(0x702020, .35); }
            case ASH -> Kit.sound(at, SoundEvents.SOUL_ESCAPE.value(), 2, .6);
            case SNAP -> Kit.sound(at, SoundEvents.LEASH_KNOT_BREAK, 1.4, 1.5);
            case MORPH -> { if (p.mine()) { Edge.shake(.6); Edge.flash(p.now.n() == 0 ? 0x9fb8e8 : 0x2a2433, .4); } }
            case HOWLED -> { if (p.mine()) Edge.shake(.5); }
            case MERCY -> { Props.cut(ALPHA, at, 3); Props.cut(GUISE, at, 3); }
            case SNAPPED -> { for (Prop o : Props.ALL.values()) if (o.now.kind() == TRAP && o.now.at().distanceTo(at) < 1.6) o.a = o.pa = 1; if (Minecraft.getInstance().player.position().distanceTo(at) < 1.6) { Edge.shake(.6); Edge.flash(0x702020, .4); } }
            case HEARTED -> Kit.sound(at, SoundEvents.WARDEN_HEARTBEAT, 3, 1);
            case SOUL -> Kit.sound(at, SoundEvents.SOUL_ESCAPE.value(), 1.6, 1.1);
            case GONEWHITE -> Kit.sound(at, SoundEvents.AMETHYST_BLOCK_CHIME, 2, 1.3);
            default -> { }
        }
    }

    @Override
    void tick(Prop p) {
        LocalPlayer me = Minecraft.getInstance().player;
        if (me == null) return;
        switch (p.now.kind()) {
            case SCENT -> {
                if ((p.now.n() & 1) == 1) {
                    boolean low = me.isCrouching();
                    if (low && sniff < .05f) Kit.sound(me.position(), SoundEvents.FOX_SNIFF, .8, .8);
                    sniff += ((low ? 1 : 0) - sniff) * .12f;
                }
                Edge.veil(0x46505f, sniff * .38);
                Edge.glow(0x0a1420, sniff * .9);
            }
            case ALPHA -> {
                if (p.now.n() == 0 && p.a > .2 && p.now.at().distanceTo(me.position()) < 24) {
                    Edge.glow(0x000000, .85);
                    if (p.life % 34 == 0) Kit.sound(p.at(1), SoundEvents.WOLF_PANT, 1.2, .5);
                }
            }
            // людина повернулася: звіра більше не показуємо, навіть якщо сервер ще мовчить
            case WERE -> { Prop m = p.entity() == null ? null : Props.cueOn(MORPH, p.entity()); if (m != null && m.now.n() == 1 && m.s(1) > BACK && p.gone < 0) p.gone = 13; }
            case SNARED -> { if (p.mine()) { Edge.glow(0x2a2014, .8 * p.shown(1)); Prop t = p.entity() == null ? null : Props.cueOn(TORN, p.entity()); if (t != null && p.gone < 0) p.gone = 13; } }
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
                x.in(0, 16 + q * 34, 0).ry(s * 7 * (1 - away)).size(1.1 * (1 - away * .95)); Rig.of("knife").still(x, new Moves.Pose()); x.out();
                x.glow("#cfe0ff", 0, 30 + q * 24, 0, 150 * (1 - away), 1 - away);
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
            case MORPH -> morph(p, x, s);
            case HOWLED -> howled(p, x, s);
            case NETTED -> netted(p, x, s);
            case SNARED -> snared(p, x, pt);
            case TORN -> { double q = cl(s / 1.1); for (int i = 0; i < 26; i++) { double a = rnd(i, 1) * 6.283, d = 10 + ez(q * 1.6) * (14 + rnd(i, 2) * 22); x.in(Math.cos(a) * d, Math.max(.4, rnd(i, 3) * 34 + q * 16 - q * q * 46), Math.sin(a) * d).ry(a * 3 + q * 9).rx(q * 11 + i); x.box("#c8b48a", 0, 0, 0, 5 * (1 - q * .4), .7, .7); x.box("#a8905e", 0, 0, 1, .7, .7, 4); x.out(); } }
            case SOUL -> comet(p, x, s / 1.2, "#cfe6ff", "#6ab0ff", 3.2);
            case SNAPPED -> { Kit.burst(x, "#ffffff", 26, 26, cl(s / .7), 6, 2.6); Kit.burst(x, "#ffd84a", 12, 16, cl(s / .4), 10, 1.8); }
            case TRAP -> trap(p, x, pt);
            case PACK -> pack(p, x, pt);
            case GONEWHITE -> gone(p, x, s);
            case HEARTED -> hearted(p, x, s);
            case THREAD -> thread(p, x, pt);
            case HUNTER -> hunter(p, x, pt);
            default -> { }
        }
    }

    // ── I. меч у пеньку ────────────────────────────────────────────────────

    private static void stump(Prop p, Pix x, float pt) {
        double k = p.shown(pt), wild = p.a(pt);
        int gone = p.now.n();
        Prop clang = Kit.cue(CLANG, p.now.at(), 1.5);
        double hit = clang == null ? 0 : cl(1 - clang.s(pt) * 1.6), jerk = Math.sin((clang == null ? 0 : clang.s(pt)) * 90) * hit;
        x.in(0, -30 * (1 - k), 0);
        Moves.Pose q = new Moves.Pose();
        for (int i = 0; i < 6; i++) q.r("rootlet" + i, x.sn(1.1, .035, i * 1.7) - .25 * hit * (i % 2), x.sn(.8, .05, i), 0);        // коріння ледь ворушиться
        q.s("root", 1.2 + .06 * hit, 1.2 - .14 * hit, 1.2 + .06 * hit);
        Rig.of("stump").still(x, q);
        double[] r = {9.5, 6.6, 3.7};
        for (int i = 0; i < 3; i++) if (i >= gone) {                 // кільце гасне з кожним переможеним привидом
            Mat m = lit("#cfe6ff").fade(.65 + x.sn(2, .3, i));
            x.box(m, 0, 15.7, r[i], r[i] * 2, .5, 1.2); x.box(m, 0, 15.7, -r[i], r[i] * 2, .5, 1.2); x.box(m, r[i], 15.7, 0, 1.2, .5, r[i] * 2); x.box(m, -r[i], 15.7, 0, 1.2, .5, r[i] * 2);
        }
        if (wild < .3) {                                               // ніж тремтить від удару й сам рветься вгору, коли привидів здолано
            x.in(jerk * 1.6, 11 + (gone >= 3 ? 3.4 + x.sn(3, 1.2) : 0), 0).rz(.1 + jerk * .16).ry(.5 + (gone >= 3 ? x.sn(1.4, .5) : 0));
            Rig.of("knife").still(x, new Moves.Pose()); x.out();
            x.glow("#a8ccff", 0, 26, 0, gone >= 3 ? 120 : 60, gone >= 3 ? .95 : .4 + x.sn(2, .15));
        }
        for (int i = 0; i < 14; i++) { double u = x.loop(i, .3); x.spark("#cfe0f8", (rnd(i, 1) - .5) * 22, 16 + u * 44, (rnd(i, 2) - .5) * 22, 2 * (1 - u)); }
        for (int i = 0; i < gone * 5; i++) { double a = i * 2.4 + x.t * 1.2; x.spark("#7ab8ff", Math.cos(a) * 15, 9 + x.sn(2, 3, i), Math.sin(a) * 15, 1.8); }
        x.out();
    }

    @Override boolean replaces(Prop p) { return p.now.kind() == GHOST || p.now.kind() == ALPHA || p.now.kind() == WHITE; }

    @Override
    void entity(Prop p, LivingEntity m, Pix x, float pt) {
        Prop a = Props.act(m);
        int move = a == null ? 0 : a.now.n();
        double k = p.shown(pt), u = a == null ? 0 : a.s(pt);
        Moves.State o = Rig.state(m);
        x.hurt = m.hurtTime > 0;
        x.ry(Kit.body(m, pt));
        if (p.now.kind() == WHITE) {
            double free = p.a(pt), open = p.b(pt);
            o.n = 9;
            o.feed(3, 1 - free, free > .5 ? 0 : .7 - .5 * open, 0, 0, 0);
            x.light = net.minecraft.client.renderer.LightTexture.pack(Math.max(12, net.minecraft.client.renderer.LightTexture.block(x.light)), net.minecraft.client.renderer.LightTexture.sky(x.light));
            x.size(1.15 * Math.max(.01, k));
            Rig.of("whitedeer").draw(m, x, pt, move, u);
            x.hurt = false;
            x.glow("#dff0ff", 0, 20, 0, 110, (.3 + .3 * free) * k);
            for (int i = 0; i < 12 + 14 * free; i++) { double q = x.loop(i, .3), b = rnd(i, 1) * 6.283; x.spark(i % 3 == 0 ? "#ffffff" : "#bfe0ff", Math.cos(b) * 14, 6 + q * 42, Math.sin(b) * 17, 1.7 * Math.sin(q * 3.14) * k); }
            return;
        }
        if (p.now.kind() == GHOST) {
            int n = Math.min(2, p.now.n());
            double seen = move == Moves.FADE ? 1 - ez((u - .15) / .4) : move == Moves.RISE ? ez(u / .45) : 1;       // чорний розвіюється й постає за спиною
            x.light = net.minecraft.client.renderer.LightTexture.pack(13, net.minecraft.client.renderer.LightTexture.sky(x.light));
            if (seen > .02) { x.in(0, 0, 0).size((.84 + .1 * n) * (.3 + .7 * k) * (.55 + .45 * seen), (.84 + .1 * n) * (.3 + .7 * k) * seen, (.84 + .1 * n) * (.3 + .7 * k) * (1.25 - .25 * seen)); Rig.of(GHOSTS[n]).draw(m, x, pt, move, u); x.out(); }
            x.hurt = false;
            String c = n == 1 ? "#9a7aff" : "#7ab0ff";
            x.glow(c, 0, 14, 0, 74, .4 * k * seen);
            double haste = Math.min(1, m.walkAnimation.speed(pt));
            for (int i = 0; i < 34; i++) { double q = x.loop(i, .8), w = 1 + 2 * (1 - seen); x.spark(i % 3 == 0 ? c : n == 1 ? "#4a4470" : "#cfe0f8", (rnd(i, 1) - .5) * 14 * w, 1 + rnd(i, 2) * 17 + q * 7, (rnd(i, 3) - .5) * 26 * w - q * (6 + 16 * haste), 3.2 * (1 - q)); }     // низ і хвіст розвіюються
            if (move == Moves.RAM && u > .8 && u < 2.6) for (int i = 0; i < 16; i++) { double q = x.loop(i, 2.4); x.box(lit("#dff0ff").fade(.5 * (1 - q)), (rnd(i, 1) - .5) * 26, 4 + rnd(i, 2) * 20, 12 - q * 50, .8, .8, 9); }
            if (move == Moves.DAZED && u < 3.6) stars(x, 27, 14);
            if (m.hurtTime > 0) Kit.burst(x, "#ffffff", 12, 26, 1 - m.hurtTime / 10.0, 16, 3);
            return;
        }
        boolean pack = p.now.n() == 1;
        o.feed(5, p.a(pt), 0, 0);
        x.light = net.minecraft.client.renderer.LightTexture.pack(Math.max(pack ? 5 : 8, net.minecraft.client.renderer.LightTexture.block(x.light)), net.minecraft.client.renderer.LightTexture.sky(x.light));
        x.in(0, 0, 0).size((pack ? .85 : 1.4) * Math.max(.05, k));
        Rig.of(pack ? "packwolf" : "alpha").draw(m, x, pt, move, u);
        x.out();
        x.hurt = false;
        if (pack) return;
        if (move == Moves.LEAP && u < .7) { double q = cl(u / .6); for (int i = 0; i < 14; i++) { double b = i / 14.0 * 6.283; x.spark("#8a7a66", Math.cos(b) * (12 + 12 * q), 1 + q * 4, Math.sin(b) * (12 + 12 * q) - 8, 3 * (1 - q)); } }
        if (move == Moves.CRY && u > .3 && u < 2.2) rings(x, 44, 26, u - .3, "#ffd27a");
        if (move == Moves.DAZED && u < 1.8) stars(x, 46, 20);
        if (move == Moves.SNATCH && u > .46 && u < .72) { double q = (u - .46) / .26; for (int e = -1; e <= 1; e += 2) for (int i = 0; i < 4; i++) x.box(lit("#fff2d8").fade(1 - q), (i - 1.5) * 4, 24 + e * (13 * (1 - q) + 1), 44, 1.6, 6, 1.6); }
        if (p.a(pt) > .5) signs(x, m, pt);
    }

    /** Іскри довкола оглушеної голови. */
    private static void stars(Pix x, double y, double z) { for (int i = 0; i < 5; i++) { double a = x.t * 5 + i * 1.2566; x.in(Math.cos(a) * 9, y + x.sn(6, 1, i), z + Math.sin(a) * 9).ry(-a).rz(.78); x.box(lit(i % 2 == 0 ? "#ffe68a" : "#ffffff"), 0, -1, 0, 2.4, 2.4, .8); x.out(); } }

    /** Кола виття: розходяться вперед і вгору. */
    private static void rings(Pix x, double y, double z, double s, String c) {
        for (int j = 0; j < 4; j++) {
            double q = (s - j * .28) / 1.2;
            if (q <= 0 || q >= 1) continue;
            x.in(0, y + q * 34, z + q * 22).rx(-.9);
            double r = 6 + q * 46;
            for (int i = 0; i < 20; i++) { double a = i / 20.0 * 6.283; x.in(Math.cos(a) * r, Math.sin(a) * r, 0).rz(a); x.box(lit(c).fade(.75 * (1 - q)), 0, -r * .13, 0, 1.6, r * .26, 1.2); x.out(); }
            x.out();
        }
    }

    /** Над переможеним альфою два знаки: ікло — добити, кістка — пощадити. */
    private static void signs(Pix x, LivingEntity m, float pt) {
        x.in(0, 44, 0).ry(-Kit.body(m, pt) + Kit.face(m.getPosition(pt)));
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
        wolf(p, 0, x, "alpha", 1.4 * Math.max(.02, k), lie, 0, howl, 0);
        for (int e = -1; e <= 1; e += 2) {
            double in = ez((s - 1.6) / .8) * k;
            if (in > .02) { x.in(e * 60, 0, -46).ry(-e * .6); wolf(p, 2 + e, x, "packwolf", .95 * in, 0, ez((s - 2.2) / .5), ez((s - 2.8 - (e + 1) * .15) / .4), 0); x.out(); }
        }
        rings(x, 44, 26, s - 2.2, "#cfe0ff");
        x.glow("#cfe0ff", 0, 40, 10, 120, .5 * howl);
        for (int i = 0; i < 20; i++) { double q = x.loop(i, .5); x.spark("#ffe9a8", (rnd(i, 1) - .5) * 40, 10 + q * 50, (rnd(i, 2) - .5) * 40, 2.4 * (1 - q) * k); }
    }

    // ── II. запах ──────────────────────────────────────────────────────────

    /** Кущ із клаптиком шерсті й стрічка запаху від гравця: справжній слід в'ється рівно, хибний тремтить і рветься. */
    private static void scent(Prop p, Pix x, float pt) {
        boolean good = (p.now.n() & 1) == 1;
        int kind = Math.min(2, p.now.n() >> 1);
        double k = p.shown(pt), deep = sniff * k;
        x.in(0, -16 * (1 - k), 0).ry(Kit.turn(p) + (good ? .35 : -.35)).size(1.25);
        Moves.Pose q = new Moves.Pose().r("root", 0, 0, 0);
        for (int i = 0; i < 5; i++) q.r("b" + i, x.sn(1.7, .05, i), 0, x.sn(1.3, .05, i * 2));
        q.r("tuft", x.sn(3, .3), 0, x.sn(2.3, .25));
        if (!good) q.hide("tuft");                                  // шерсть є лише на справжньому сліді
        Rig.of(CLUES[kind]).still(x, q);
        if (good) x.glow("#dfeaff", 0, kind == 2 ? 4 : 12, 4, 30, .25 + .75 * deep);
        else for (int i = 0; i < 4; i++) { double u = x.loop(i, .4); x.box("#8a9098", (rnd(i, 1) - .5) * 16, .4, (rnd(i, 2) - .5) * 16, 2.4, .5, .8); if (deep > .1) x.spark("#c04a3a", (rnd(i, 1) - .5) * 14, 4 + u * 14, (rnd(i, 2) - .5) * 14, 1.8 * (1 - u) * deep); }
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
        if ((p.now.n() & 1) != 0) { x.in(4.4, 12, -4.4).rz(-.42).rx(-.12); x.box("dark", 0, 0, 0, 1.6, 15, 1.6); x.box("#3a2a22", 0, 13, 0, 2.6, 3, 2.6); x.fire(0, 15, 0, .5); x.out(); x.glow("#ff9a4a", 8, 30, -6, 50, .5); }     // смолоскип за спиною
        else for (int i = 0; i < 3; i++) { double q = x.loop(i, .5); x.spark("#dfefff", (rnd(i, 1) - .5) * 16, 10 + q * 22, (rnd(i, 2) - .5) * 12, 1.4 * (1 - q)); }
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

    private static void morph(Prop p, Pix x, double s) {
        boolean wild = p.now.n() == 0;
        double k = Math.sin(cl(s / 1.7) * 3.14), at = wild ? RISEN : BACK;
        if (wild) {                                                    // місячне світло підіймає звіра
            x.box(lit("#cfe0ff").fade(.2 * k), 0, 0, 0, 34, 170, 34); x.box(lit("#ffffff").fade(.16 * k), 0, 0, 0, 18, 190, 18);
            x.glow("#cfe0ff", 0, 60, 0, 140, k * .6);
            Mat sh = m("#05060c").fade(.6 * k);                       // тінь стає вовчою раніше за тіло
            x.box(sh, 0, .3, 0, 10, .3, 30 * k); x.box(sh, 0, .3, 20 * k, 8, .3, 10); for (int e = -1; e <= 1; e += 2) x.box(sh, e * 3, .3, 27 * k, 2, .3, 5);
        }
        double q = s - at;
        if (q > 0) for (int i = 0; i < 70; i++) {                    // шерсть розлітається жмутами: вгору й наземь
            double a = rnd(i, 1) * 6.283, v = 16 + rnd(i, 2) * 40, d = 5 + v * ez(q * 1.1), y = Math.max(.4, 6 + rnd(i, 3) * 30 + (14 + 30 * rnd(i, 4)) * q - 74 * q * q), z = cl(3 - q * 1.5);
            if (z <= 0) break;
            x.in(Math.cos(a) * d, y, Math.sin(a) * d).ry(a + q * 6 * rnd(i, 5)).rx(q * 8 * rnd(i, 6)).size(z);
            x.box(i % 3 == 0 ? "#8b8390" : i % 3 == 1 ? "#4b4550" : "#2c2833", 0, 0, 0, 2.4, 1.2, 3.6); x.out();
        }
        if (q > 0) Kit.burst(x, wild ? "#cfe0ff" : "#8d92a0", 30, 54, cl(q / .9), 20, 3);
    }

    /** Чи гравець зараз звір і скільки секунд триває його рух: {прийом, час}; null — людина. */
    static double[] beast(net.minecraft.world.entity.player.Player m, float pt) {
        Prop w = Props.on(WERE, m), t = Props.cueOn(MORPH, m), h = Props.cueOn(HOWLED, m);
        if (t != null && t.now.n() == 1) return t.s(pt) < BACK && w != null ? new double[]{3, t.s(pt)} : null;
        if (w == null || w.gone >= 0) return null;
        if (t != null) return t.s(pt) < RISEN ? null : h != null && t.s(pt) > 2 ? new double[]{1, h.s(pt)} : new double[]{2, t.s(pt) - RISEN};
        return h != null ? new double[]{1, h.s(pt)} : new double[]{0, 0};
    }

    /** Звір замість моделі гравця. */
    static void werewolf(net.minecraft.world.entity.player.Player m, double[] act, Pix x, float pt) {
        Moves.State o = Rig.state(m);
        o.feed(8, m.isSprinting() ? 1 : 0, m.isCrouching() ? 1 : 0, m.isInWater() ? 1 : 0);
        x.hurt = m.hurtTime > 0;
        x.light = net.minecraft.client.renderer.LightTexture.pack(Math.max(8, net.minecraft.client.renderer.LightTexture.block(x.light)), net.minecraft.client.renderer.LightTexture.sky(x.light));     // місяць світить йому завжди
        x.in(0, 0, 0).ry(Kit.body(m, pt)).size(1.02 + (act[0] == 2 ? .1 * Math.sin(cl(act[1] / 1.2) * 3.14) : 0));
        Rig.of("werewolf").draw(m, x, pt, (int) act[0], act[1]);
        x.hurt = false;
        if (o.in[0] > .6 && o.go > .6 && !x.far) for (int i = 0; i < 8; i++) { double q = x.loop(i, 1.8); x.spark("#8a8078", (rnd(i, 1) - .5) * 16, 1 + q * 7, -8 - q * 26, 2.6 * (1 - q)); }        // порох з-під лап
        x.out();
    }

    /** Лапи звіра від першої особи: тягнуться з кутів екрана, б'ють по черзі. */
    static void paws(net.minecraft.world.entity.player.Player m, double[] act, Pix x, float swing, float equip, float pt) {
        Moves.State o = Rig.state(m);
        double hit = Math.sin(Math.sqrt(swing) * 3.1416), walk = m.walkAnimation.position(pt) * .66, go = Math.min(1, m.walkAnimation.speed(pt)) * (m.onGround() ? 1 : .2), run = m.isSprinting() ? 1 : 0, cry = act[0] == 1 ? Math.sin(cl(act[1] / 2.2) * 3.14) : 0, born = act[0] == 2 ? 1 - ez(act[1] / .5) : act[0] == 3 ? ez(act[1] / BACK) : 0;
        x.light = net.minecraft.client.renderer.LightTexture.pack(Math.max(9, net.minecraft.client.renderer.LightTexture.block(x.light)), net.minecraft.client.renderer.LightTexture.sky(x.light));
        if (swing > 0 && swing < .2 && o.s != 77) { o.hits++; o.s = 77; } else if (swing == 0 || swing > .5) o.s = 0;
        for (int e = -1; e <= 1; e += 2) {
            boolean mine = (o.hits % 2 == 1) == (e > 0);
            double h = mine ? hit : 0, st = Math.sin(walk + (e > 0 ? 0 : Math.PI)) * go;
            x.in(e * (9.2 - 6.5 * h + 3 * cry), -12.6 + x.sn(1.7, .22, e) + st * (.5 + 1.6 * run) + 5.4 * h * (1 - swing) - 9 * born - 6 * equip * (e > 0 ? 1 : .4) + 2 * cry, -13 - 6 * h - 1.8 * run * st).ry(e * (.1 + .6 * h)).rz(e * (.16 - .75 * h)).rx(2.42 + .1 * st - .55 * h - .3 * cry);
            x.size(e, 1, 1).size(.74);
            Moves.Pose q = new Moves.Pose().r("hand", .12 * st - .35 * h + x.sn(1.7, .04, e), 0, 0).r("thumb", .1 * h, 0, .15 * h);
            for (int i = 0; i < 3; i++) q.r("claw" + i, .22 + x.sn(2.2, .09, i + e) - .3 * h + .3 * cry, 0, (i - 1) * (.1 + .16 * Math.max(h, cry))).s("claw" + i, 1.25, 1.25, 1.1);
            Rig.of("werewolf_paw").still(x, q);
            x.out();
        }
        if (hit > .3 && swing < .6) for (int i = 0; i < 3; i++) { double q = cl(swing / .55), d = o.hits % 2 == 1 ? 1 : -1; x.in(d * (7 - 16 * q) + i * 1.4 * d, 3.5 - 8 * q - i * 1.6, -21).rz(d * .75); x.box(lit("#fff6dc").fade(.75 * (1 - q)), 0, -3.4, 0, .34, 6.8, .1); x.out(); }        // сліди кігтів у повітрі
    }

    private static void howled(Prop p, Pix x, double s) {
        if (!(p.entity() instanceof LivingEntity m)) return;
        if (Kit.eyes(p)) return;
        x.in(0, 0, 0).ry(Kit.body(m, 1)); rings(x, 34, 10, s - .25, "#cfe0ff"); x.out();
    }

    // ── сітка й капкани ────────────────────────────────────────────────────

    /** Сітка: r — радіус, dome — наскільки обвисла. */
    private static void mesh(Pix x, double r, double top, double dome, double wob) {
        Mat c = m("#e6d6ae"), d = m("#b89c68");
        double thick = dome > 30 ? .32 : .5;
        int n = 12, h = 5;
        Vec3[][] v = new Vec3[h + 1][n];
        for (int j = 0; j <= h; j++) for (int i = 0; i < n; i++) { double u = j / (double) h, a = i / (double) n * 6.283 + u * .2, R = r * Math.sqrt(Math.sin(u * 1.5708)) * (1 + .06 * Math.sin(x.t * 5 + i * 2 + j) * wob); v[j][i] = new Vec3(Math.cos(a) * R, top - dome * u * u * (1 + .05 * Math.sin(i * 1.7)), Math.sin(a) * R); }
        for (int j = 0; j < h; j++) for (int i = 0; i < n; i++) { if (j > 0) x.line(c, v[j][i], v[j][(i + 1) % n], thick); x.line(d, v[j][i], v[j + 1][(i + j % 2) % n], thick); }
        for (int i = 0; i < n; i++) { x.line(c, v[h][i], v[h][(i + 1) % n], .8); if (i % 2 == 0) x.box("anvil", v[h][i].x, v[h][i].y - 1.4, v[h][i].z, 2.6, 2.6, 2.6); }
    }

    private static void netted(Prop p, Pix x, double s) {
        double fly = Math.max(1, p.now.n()) / 20.0, q = cl(s / fly), land = ez((s - fly) / .25), out = ez((s - fly - .7) / .4);
        x.in(p.now.a() * 16 * q, p.now.yaw() * 16 * q + Math.sin(q * 3.14) * 22 + 1, p.now.b() * 16 * q).ry(s * 9 * (1 - land)).size(1 - out);
        mesh(x, 5 + 23 * ez(q * 1.2), 3 + 9 * (1 - land) + 4 * q * (1 - land), 3 + 9 * (1 - land), 1);
        x.out();
        if (land > 0 && land < 1) Kit.burst(x.in(p.now.a() * 16, p.now.yaw() * 16, p.now.b() * 16), "#c8b89a", 18, 34, land, 3, 2.4);
        if (land > 0 && land < 1) x.out();
    }

    private static void snared(Prop p, Pix x, float pt) {
        double k = p.shown(pt), low = p.entity() != null && p.entity().isShiftKeyDown() ? .8 : 1;
        x.in(x.sn(13, .6), 0, x.sn(11, .6)).size(k); mesh(x, Kit.eyes(p) ? 13 : 11, (Kit.eyes(p) ? 34 : 38) * low, (Kit.eyes(p) ? 33 : 37) * low, 1.6); x.out();
    }

    /** Капкан: дуги лежать розкриті й сяють сріблом; зачеплені, схлопуються. */
    private static void trap(Prop p, Pix x, float pt) {
        double shut = p.a(pt), k = p.shown(pt);
        x.in(0, .2, 0).ry(p.now.at().x * 2.3 + p.now.at().z).size(1.25 * Math.max(.02, k));
        Moves.Pose q = new Moves.Pose();
        for (int e = -1; e <= 1; e += 2) q.r("jaw" + e, 0, 0, e * 1.32 * shut);
        Rig.of("trap").still(x, q);
        if (p.now.b() > 0) for (int i = 0; i < 5; i++) x.box("#8a2a30", (rnd(i, 1) - .5) * 14, .1, (rnd(i, 2) - .5) * 18, 3, .3, 2.4);
        x.out();
        double blink = Math.pow(Math.max(0, Math.sin(x.t * 1.6 + p.now.at().x)), 12);
        if (shut < .5) x.glow("#eaf2ff", 4, 4, 3, 26, .25 + .7 * blink);
    }

    // ── вовки, яких немає як істот ─────────────────────────────────────────

    private static final java.util.Map<Prop, Moves.State[]> PACKS = new java.util.WeakHashMap<>();
    private static void wolf(Prop p, int i, Pix x, String rig, double size, double lie, double sit, double cry, double yaw) {
        Moves.State[] all = PACKS.computeIfAbsent(p, k -> new Moves.State[8]);
        if (all[i] == null) all[i] = new Moves.State(i * 5 + 3);
        Moves.State o = all[i];
        if (x.melt == null) o.clock(x.t);
        o.feed(5, lie, sit, cry); o.yaw += (yaw - o.yaw) * Math.min(1, o.dt * 4);
        x.in(0, 0, 0).size(size); Rig.of(rig).still(x, Moves.of(rig, o)); x.out();
    }

    /** Зграя сидить колом і дивиться двобій; альфа виє — підхоплює. */
    private static void pack(Prop p, Pix x, float pt) {
        LocalPlayer me = Minecraft.getInstance().player;
        if (me == null) return;
        boolean cry = p.now.a() > 0;
        for (Prop c : Props.CUES) if (c.now.kind() == ACTED && c.now.n() == Moves.CRY && c.s(pt) > .7 && c.s(pt) < 2.6 && c.now.at().distanceTo(p.now.at()) < 40) cry = true;
        double k = p.shown(pt);
        Vec3 to = me.getPosition(pt).subtract(p.now.at()).scale(16);
        for (int i = 0; i < 6; i++) {
            double a = i * 1.0472 + .4 + (rnd(i, 4) - .5) * .5, d = 205 + rnd(i, 5) * 34, X = Math.sin(a) * d, Z = Math.cos(a) * d, y = Kit.ground(p.now.at(), X, Z);
            if (Double.isNaN(y)) continue;
            double face = Math.atan2(-X, -Z), want = net.minecraft.util.Mth.clamp(net.minecraft.util.Mth.wrapDegrees(Math.toDegrees(Math.atan2(to.x - X, to.z - Z) - face)), -60, 60);
            boolean sings = cry && (p.now.a() <= 0 || (x.t * .5 + rnd(i, 7)) % 1 < .6);
            x.in(X, y - 14 * (1 - k), Z).ry(face);
            wolf(p, i, x, "packwolf", (.85 + .2 * rnd(i, 6)) * Math.max(.02, k), 0, 1, sings ? 1 : 0, Math.toRadians(want));
            for (int e = -1; e <= 1; e += 2) x.glow("#ffd95a", e * 2.2, 21, 12, 9, .5 * k);
            x.out();
        }
    }

    // ── душі, серця, олень ─────────────────────────────────────────────────

    /** Летить від місця речі туди, куди вказав сервер, із хвостом іскор. */
    private static void comet(Prop p, Pix x, double q, String c, String tail, double size) {
        for (int i = 0; i < 16; i++) {
            double b = ez(q * 1.1) - i * .03;
            if (b < 0 || b >= 1) continue;
            double w = Math.sin(b * 9) * 7 * (1 - b);
            x.spark(i < 3 ? c : tail, p.now.a() * 16 * b + w, p.now.yaw() * 16 * b + Math.sin(b * 3.14) * 22, p.now.b() * 16 * b - w, size * (1.4 - i * .07));
            if (i == 0) x.glow(tail, p.now.a() * 16 * b + w, p.now.yaw() * 16 * b + Math.sin(b * 3.14) * 22, p.now.b() * 16 * b - w, 44, .8);
        }
    }

    /** Серце звіра: б'ється на місці, тоді летить до Вовкулаки. */
    private static void hearted(Prop p, Pix x, double s) {
        double q = ez((s - .9) / 1.4), beat = 1 + .22 * Math.pow(Math.max(0, Math.sin(s * 9)), 6), k = ez(s / .4) * (1 - ez((q - .78) / .2));
        double X = p.now.a() * 16 * q, Y = p.now.yaw() * 16 * q + 10 * ez(s / .8) * (1 - q) + Math.sin(q * 3.14) * 18, Z = p.now.b() * 16 * q;
        x.in(X, Y, Z).ry(s * 2.4).size(1.5 * beat * k);
        String[] h = {".##.##.", "#o#####", "#######", ".#####.", "..###..", "...#..."};
        for (int j = 0; j < h.length; j++) for (int i = 0; i < 7; i++) if (h[j].charAt(i) != '.') { boolean o = h[j].charAt(i) == 'o'; x.box(lit(o ? "#ffd0c8" : (i + j) % 3 == 0 ? "#e8384a" : "#b81e34"), (i - 3) * 1.6, (3 - j) * 1.6, 0, 1.6, 1.6, j == 0 || j == 5 ? 2 : 3.6); }
        x.out();
        x.glow("#ff3a4a", X, Y, Z, 70 * beat, .8 * k);
        for (int i = 0; i < 18; i++) { double u = x.loop(i, 1.1); x.spark(i % 3 == 0 ? "#ffb0a0" : "#d8283c", X - p.now.a() * 6 * q * u + (rnd(i, 1) - .5) * 12, Y - u * 14 + (rnd(i, 2) - .5) * 10, Z - p.now.b() * 6 * q * u + (rnd(i, 3) - .5) * 12, 2.4 * (1 - u) * k); }
    }

    /** Білий олень пішов: стовп місячного світла, сніг угору й ланцюжок слідів, що гаснуть. */
    private static void gone(Prop p, Pix x, double s) {
        double k = Math.sin(cl(s / 2.6) * 3.14);
        x.box(lit("#eaf4ff").fade(.22 * k), 0, 0, 0, 30 * (1 - .6 * cl(s / 2.6)), 260, 30 * (1 - .6 * cl(s / 2.6)));
        x.glow("#dff0ff", 0, 30, 0, 170, .7 * k);
        for (int i = 0; i < 60; i++) { double q = cl(s / 2.8 * 1.5 - rnd(i, 4) * .5), a = rnd(i, 1) * 6.283 + q * 4, d = 6 + rnd(i, 2) * 20 * (1 - q * .4); x.spark(i % 4 == 0 ? "#ffffff" : "#bfe0ff", Math.cos(a) * d, rnd(i, 3) * 26 + q * 110, Math.sin(a) * d, 3 * Math.sin(q * 3.14)); }
        double w = -Math.toRadians(p.now.yaw());
        for (int i = 0; i < 9; i++) { double on = ez((s - .5 - i * .16) / .2) * (1 - ez((s - 2.4 - i * .1) / .5)), X = Math.sin(w) * (24 + i * 15) + Math.cos(w) * (i % 2 * 8 - 4), Z = Math.cos(w) * (24 + i * 15) - Math.sin(w) * (i % 2 * 8 - 4), y = Kit.ground(p.now.at(), X, Z); if (on > .02 && !Double.isNaN(y)) { x.in(X, y + .2, Z).ry(w); for (int e = -1; e <= 1; e += 2) x.box(lit("#dff0ff").fade(on), e * 1.3, 0, 0, 1.8, .3, 4.4); x.out(); } }
    }

    @Override
    void worn(Prop p, Body b, float pt) {
        if (p.now.kind() != MORPH) return;
        double s = p.s(pt), g = p.now.n() == 0 ? ez(s / RISEN) : 1 - ez((s - BACK) / .6);
        if (g < .03) return;
        for (int q = 0; q < 4; q++) {
            Pix x = q == 0 ? b.torso() : q == 1 ? b.head() : b.arm(q == 2);
            for (int i = 0; i < 12; i++) {                             // жмути пробиваються звідусіль
                double k = cl(g * 1.7 - rnd(i, q) * .7), a = rnd(i, q + 5) * 6.283, w = q == 0 ? 4.4 : q == 1 ? 4.2 : 2.2, d = q == 0 ? 2.3 : q == 1 ? 4.2 : 2.2, y = q == 0 ? rnd(i, q + 9) * 11 : q == 1 ? rnd(i, q + 9) * 8 : -rnd(i, q + 9) * 9;
                x.in(Math.sin(a) * w, y, Math.cos(a) * d).ry(a).rx(.9); x.box(i % 3 == 0 ? "#8b8390" : i % 2 == 0 ? "#4b4550" : "#2c2833", 0, 0, 0, 2.6, 4.4 * k, 1.2); x.out();
            }
            if (q == 1) for (int e = -1; e <= 1; e += 2) { x.in(2.8 * e, 7.4, 0).rz(-.2 * e); x.box("#2c2833", 0, 0, 0, 2.8, 5 * g, 1.4); x.out(); x.box(lit("#ffb52e").fade(g), 2 * e, 3.4, 4.1, 1.8, 1, .4); }
            x.ps.popPose();
        }
    }

    @Override
    void pose(Prop p, PlayerModel<?> m, float pt) {
        if (p.now.kind() == MORPH) {                                    // згинається, хапається за голову, а повернувшись, випростується
            Poses.bent(m);
            double s = p.s(pt);
            float k = (float) (p.now.n() == 0 ? ez(s / RISEN) : 1 - ez((s - BACK) / .7));
            m.body.xRot += .75f * k; m.head.xRot += .7f * k; m.head.y += 2.4f * k; m.head.z -= 2 * k; m.leftArm.y += 1.6f * k; m.rightArm.y += 1.6f * k;
            m.leftArm.xRot += (-2.5f - m.leftArm.xRot) * k; m.rightArm.xRot += (-2.5f - m.rightArm.xRot) * k; m.leftArm.zRot += .35f * k; m.rightArm.zRot -= .35f * k;
            m.leftLeg.z += 5 * k; m.rightLeg.z += 5 * k; m.body.zRot += (float) Math.sin(s * 60) * .04f * k;
        } else if (p.now.kind() == FLIPPED) {                          // згорнувся в клубок
            float k = (float) Math.sin(cl(p.s(pt) / .6) * Math.PI);
            m.head.xRot += .7f * k; m.leftArm.xRot += (-1.1f - m.leftArm.xRot) * k; m.rightArm.xRot += (-1.1f - m.rightArm.xRot) * k; m.leftLeg.xRot += (-1.5f - m.leftLeg.xRot) * k; m.rightLeg.xRot += (-1.7f - m.rightLeg.xRot) * k;
        } else if (p.now.kind() == SNARED) {                            // руки притиснуті сіткою, смикаються
            Poses.bent(m);
            float k = (float) p.shown(pt), z = (float) Math.sin(Props.time(pt) * 17) * .12f;
            m.leftArm.xRot += (-.9f + z - m.leftArm.xRot) * k; m.rightArm.xRot += (-.9f - z - m.rightArm.xRot) * k; m.leftArm.zRot += .3f * k; m.rightArm.zRot -= .3f * k; m.body.zRot += z * .3f * k; m.head.xRot += .3f * k;
        } else if (p.now.kind() == PULL) {
            float k = (float) cl(p.s(pt) * 3) * (float) cl(3 - p.s(pt) * 1.6);
            m.leftArm.xRot += (-1.9f - m.leftArm.xRot) * k; m.rightArm.xRot += (-1.9f - m.rightArm.xRot) * k; m.leftArm.yRot += .4f * k; m.rightArm.yRot -= .4f * k;
        }
    }
}
