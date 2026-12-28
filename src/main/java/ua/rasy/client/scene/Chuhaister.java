package ua.rasy.client.scene;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import ua.rasy.client.scene.Props.Prop;

import static ua.rasy.Look.*;
import static ua.rasy.client.scene.Pix.*;

/** Сцени Чугайстра: сліди й сама сестра, табір опришків і дзвіниця, танець у колі, суперник серед менгірів, пояси гори. */
final class Chuhaister extends Act {
    /** Маятник дзвона: кут, швидкість і напрям гравця такт тому. */
    private static double swing, was, speed, facing;
    /** Пам'ять руху речей, що не істоти. */
    private static final Map<Prop, Moves.State> STATES = new WeakHashMap<>();
    private static final Moves.State[] TRIBE = new Moves.State[7];
    /** Скільки секунд дзвін летить до дзвіниці й дерево падає. */
    private static final double FLIGHT = 1.1, TIP = 1.15;

    @Override
    int lasts(int k) {
        return switch (k) { case STOMPED, DONG -> 30; case BEAT -> 12; case ROCK -> 50; case THUMPED -> 24; case TIMBER -> 84; case HUNG -> 50; case BARTKA -> 26; case SHOCK -> 32; case HURLED -> 44; case SPLIT -> 34; case TOPPLED -> 50; default -> 0; };
    }

    @Override
    void cue(Prop p) {
        Vec3 at = p.now.at();
        switch (p.now.kind()) {
            case STOMPED -> { Edge.shake(.5); Kit.sound(at, SoundEvents.WARDEN_HEARTBEAT, 2, .5); }
            case DONG -> { speed += .16; Kit.sound(at, SoundEvents.BELL_BLOCK, .6 + p.now.a() * 1.4, .8); if (p.now.a() > .6) Edge.glow(0xffe07a, .6); }
            case BEAT -> { if (p.now.n() > 0) Edge.shake(.18); else Edge.glow(0xb02020, .7); }
            case ROCK -> Kit.sound(at, SoundEvents.GRAVEL_FALL, 1.4, .6);
            case THUMPED -> { near(at, 12, .7); Kit.sound(at, SoundEvents.WARDEN_HEARTBEAT, 2.4, .5); }
            case TIMBER -> Kit.sound(at, SoundEvents.WOOD_BREAK, 2, .5);
            case SHOCK -> near(at, 16, .55);
            case HURLED -> Kit.sound(at, SoundEvents.WITHER_SHOOT, .5, .5);
            case SPLIT, TOPPLED -> { near(at, 16, .8); Kit.sound(at, SoundEvents.DEEPSLATE_BREAK, 2, .5); }
            default -> { }
        }
    }

    private static void near(Vec3 at, double range, double k) { var me = Minecraft.getInstance().player; if (me != null) Edge.shake(k * cl(1.3 - me.position().distanceTo(at) / range)); }

    @Override
    void tick(Prop p) {
        var me = Minecraft.getInstance().player;
        switch (p.now.kind()) {
            case BELL -> {
                if (!p.mine() || !(p.entity() instanceof LivingEntity e)) return;
                was = swing;
                double turn = Mth.wrapDegrees(e.getYRot() - facing);
                facing = e.getYRot();
                speed += -swing * .1 + Mth.clamp(turn, -40, 40) * .0032 + Math.sin(e.walkAnimation.position() * .66) * .006 * e.walkAnimation.speed();
                speed *= .95;
                swing = Mth.clamp(swing + speed, -1.2, 1.2);
            }
            case SISTER -> {
                int t = p.age;
                if (t < 34 && t % 8 == 1) { Kit.sound(p.now.at(), SoundEvents.ROOTED_DIRT_BREAK, 2, .5); near(p.now.at(), 20, .4); }
                if (p.now.n() == 0 && t == 72) { near(p.now.at(), 24, .9); Kit.sound(p.now.at(), SoundEvents.WARDEN_HEARTBEAT, 3, .5); Kit.sound(p.now.at(), SoundEvents.GENERIC_EXPLODE.value(), .7, .6); }
                if (p.now.n() == 1 && t > 86 && t < 170 && t % 11 == 0) { near(p.now.at(), 24, .3); Kit.sound(p.now.at(), SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 2, .7); Kit.sound(p.now.at(), SoundEvents.NOTE_BLOCK_FLUTE.value(), 2, new float[]{1, 1.26f, 1.5f, 1.26f}[t / 11 % 4]); }
            }
            case BELFRY -> { if (p.now.a() > .5 && p.age % 14 == 0) Kit.sound(p.now.at(), SoundEvents.BELL_BLOCK, 2.4, p.age % 28 == 0 ? .8 : 1.05); }
            case CAMP -> { if (p.now.n() == 1 && p.age % 34 == 0) Kit.sound(p.now.at(), SoundEvents.CAMPFIRE_CRACKLE, 1, 1); }
            case BELT -> {
                if (!p.mine() || me == null) return;
                if (p.now.n() == 2) Edge.glow(0xdff2ff, .25 + .6 * p.a);
                if (p.now.n() == 3) { Edge.glow(0xffffff, p.a > .1 ? .55 + Math.sin(p.age * .15) * .35 : .15); if (p.a > .1) { Edge.hush(3); if (p.age % 26 == 0) Kit.sound(me.position(), SoundEvents.WARDEN_HEARTBEAT, 5, 1); } }
            }
            default -> { }
        }
    }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double s = p.s(pt);
        switch (p.now.kind()) {
            case TRACK -> track(p, x, pt);
            case SISTER -> sister(p, x, pt);
            case BELFRY -> belfry(p, x, pt);
            case CAMP -> camp(p, x, pt);
            case DANCE -> dance(p, x, pt);
            case MENHIR -> menhir(p, x, pt);
            case BELT -> { if (p.mine()) belt(p, x, pt); }
            case DONG -> { double r = 160 * p.now.a() * ez(s / 1.4) + 10; Kit.ring(x, lit("#ffe07a").fade(1 - cl(s / 1.5)), r, 44, 5, 1); }
            case STOMPED -> { double q = cl(s / 1.3); heave(p, x, 1 + 4 * q, 9 * (1 - q)); x.glow("#d8ff7a", 0, 6, 0, 160 * q, 1 - q); Kit.burst(x, "#7a6a4a", 26, 50, q, 6, 4); }
            case THUMPED -> { double q = cl(s / 1.1); for (int i = 0; i < 2; i++) { double r = 1 + 10 * ez(q * 1.25 - i * .2); if (q * 1.25 > i * .2) heave(p, x, r, 11 * (1 - q)); } Kit.burst(x, "#8a7a5a", 44, 120, q, 8, 5); }
            case SHOCK -> { double r = 1 + s * 10, left = cl((p.now.a() - r) / 5); if (left <= 0) return; heave(p, x, r, 5 + 9 * left); double gy = Kit.ground(p.now.at(), 0, 0); Kit.ring(x, lit("#ff9a4a").fade(.75 * left), r * 16, (int) (20 + r * 6), 6, 1.4 + (Double.isNaN(gy) ? 0 : gy)); if (s < .7) Kit.burst(x, "#8a8278", 34, 70, s / .7, 8, 5); }
            case BEAT -> { double q = cl(s / .55); if (p.now.n() > 0) { Kit.ring(x, lit("#ffe07a").fade(1 - q), 12 + 24 * q, 20, 5, .5); x.glow("#ffb43a", 0, 4, 0, 90, 1 - q); } else Kit.burst(x, "#6a4a3a", 14, 26, q, 4, 3); }
            case ROCK -> rock(x, s);
            case HURLED -> hurled(p, x, s);
            case BARTKA -> bartka(p, x, s);
            case HUNG -> hung(p, x, s);
            case SPLIT -> { double q = cl(s / 1.5); x.in(0, 0, 0).ry(-Math.toRadians(p.now.yaw())); for (int i = 0; i < 5; i++) { double b = rnd(i, 1) * 6.283, d = 14 + 70 * q; x.in(Math.cos(b) * d, Math.max(3, 40 + 50 * q - 130 * q * q), Math.sin(b) * d).rx(q * 9 + i).rz(q * 7).size((.26 + .16 * rnd(i, 2)) * cl((1 - q) * 3)); Rig.of("boulder").still(x, new Moves.Pose()); x.out(); } x.out(); Kit.burst(x, "#ff9a4a", 30, 70, q, 36, 4); x.glow("#ff8a3a", 0, 36, 0, 130, 1 - q * 1.6); }
            case TOPPLED -> toppled(p, x, s);
            case TIMBER -> timber(p, x, s);
            default -> { }
        }
    }

    /** Земля здіймається колом: справжні блоки під ногами підстрибують; r у блоках. */
    private static void heave(Prop p, Pix x, double r, double lift) {
        if (lift < .4) return;
        Set<Long> seen = new HashSet<>();
        int n = (int) (r * 7) + 6;
        for (int i = 0; i < n; i++) {
            double a = i * 6.2832 / n, X = Math.floor(p.now.at().x + Math.cos(a) * r), Z = Math.floor(p.now.at().z + Math.sin(a) * r);
            if (!seen.add((long) X << 32 ^ (long) Z & 0xffffffffL)) continue;
            double gx = (X + .5 - p.now.at().x) * 16, gz = (Z + .5 - p.now.at().z) * 16, gy = Kit.ground(p.now.at(), gx, gz);
            if (!Double.isNaN(gy)) x.block(Kit.under(p.now.at(), gx, gz, gy), gx, gy - 16 + lift, gz, 1.002, 0);
        }
    }

    // ── I. слід сестри ─────────────────────────────────────────────────────

    /** Втоптаний слід завбільшки з воза; від тупоту в ньому спалахує світло й росте квітка, а земля хвилею показує, куди далі. */
    private static void track(Prop p, Pix x, float pt) {
        double k = p.shown(pt), on = p.a(pt), y = Kit.ground(p.now.at(), 0, 0);
        x.in(0, (Double.isNaN(y) ? 0 : y) + .1, 0).ry(-Math.toRadians(p.yaw(pt)));
        Moves.Pose q0 = new Moves.Pose();
        double pulse = on > .05 ? 1 : x.t * .7 % 1 < .35 ? 1 : 0;
        if (pulse == 0) q0.hide("light");
        x.in(0, 0, 0).size(Math.max(.01, k)); Rig.of("track").still(x, q0); x.out();
        if (on > .3) {
            double g = ez((on - .3) / .7);
            Moves.Pose f = new Moves.Pose();
            for (int i = 0; i < 6; i++) f.r("petal" + i, -1.35 * (1 - g) - .25 + x.sn(1.5, .08, i), 0, 0);
            f.r("root", x.sn(1.1, .05), 0, x.sn(.9, .05));
            x.in(0, 1, 2).size(1.5 * Math.max(.01, g)).ry(x.t * .15); Rig.of("stoneflower").still(x, f); x.out();
            x.glow("#ff9ad0", 0, 26, 0, 80, .55 * g);
        }
        x.glow("#c8f07a", 0, 4, 0, 110, on > .3 ? .35 : .2 + .25 * pulse);
        for (int i = 0; i < 16; i++) { double q = x.loop(i, .25); x.spark(i % 4 == 0 && on > .3 ? "#ffb6dc" : "#d8ff9a", (rnd(i, 1) - .5) * 40, q * 42, (rnd(i, 2) - .5) * 80, 2.2 * (1 - q)); }
        x.out();
        if (on < .5 || p.now.b() <= 0) return;
        double yaw = Math.toRadians(p.now.yaw()), dx = -Math.sin(yaw), dz = Math.cos(yaw), head = x.t * 90 % 420;      // хвиля блоків біжить до наступного сліду
        for (int i = 3; i < 24; i++) {
            double d = i * 16, lift = Math.max(0, 1 - Math.abs(d - head) / 34) * 10;
            if (lift < .5) continue;
            for (int j = -1; j <= 1; j++) {
                double gx = Math.floor((p.now.at().x * 16 + dx * d - dz * j * 16) / 16) * 16 + 8 - p.now.at().x * 16, gz = Math.floor((p.now.at().z * 16 + dz * d + dx * j * 16) / 16) * 16 + 8 - p.now.at().z * 16, gy = Kit.ground(p.now.at(), gx, gz);
                if (!Double.isNaN(gy)) x.block(Kit.under(p.now.at(), gx, gz, gy), gx, gy - 16 + lift, gz, 1.002, 0);
            }
        }
    }

    /** Земля розходиться, і велетка підводиться з неї; після вітання йде назад у скелю. */
    private static void sister(Prop p, Pix x, float pt) {
        Moves.State o = STATES.computeIfAbsent(p, k -> new Moves.State(3));
        double s = p.s(pt), end = p.now.n() == 0 ? ez((s - 5.9) / 1.1) : 0, up = ez(s / 1.5) * (1 - end), k = p.now.n() == 0 ? 1.3 : 2;
        if (x.melt == null) { o.clock(x.t); o.s = s; o.n = p.now.n(); }
        double shake = up > .02 && up < .98 ? Math.sin(x.t * 60) * .6 : 0;
        x.light = LightTexture.pack(Math.max(9, LightTexture.block(x.light)), LightTexture.sky(x.light));
        x.in(shake, -74 * k * (1 - up), 0).ry(-Math.toRadians(p.now.yaw())).size(k);
        if (up > .01) Rig.of("sister").still(x, Moves.of("sister", o));
        x.out();
        double dig = Math.min(1, s * 3) * (1 - end);
        for (int i = 0; i < 10; i++) { double a = i * .628 + .2, r = 13 * k + 3 * rnd(i, 1); x.in(Math.cos(a) * r, -5 + 5 * dig, Math.sin(a) * r).ry(a * 3).rz(.3).size((.2 + .14 * rnd(i, 2)) * Math.max(.01, dig) * k); Rig.of("boulder").still(x, new Moves.Pose()); x.out(); }
        if (up > .02 && up < .98) for (int i = 0; i < 40; i++) { double q = x.loop(i, 1.6), a = rnd(i, 1) * 6.283, r = 10 * k + 14 * q; x.spark(i % 3 == 0 ? "#7a9a3a" : "#8a7050", Math.cos(a) * r, q * 26 - q * q * 20, Math.sin(a) * r, 4 * (1 - q)); }
        x.glow("#d8ff9a", 0, 60 * k * up, 0, 150 * k, .22 * up);
        if (p.now.n() != 1) return;
        for (int i = 0; i < 26; i++) {                               // вершина зацвітає колами від її ніг
            double a = rnd(i, 4) * 6.283, r = 34 + rnd(i, 5) * 120, g = ez((s - 2.4 - r / 60) / .8), y = Kit.ground(p.now.at(), Math.cos(a) * r, Math.sin(a) * r);
            if (g <= 0 || Double.isNaN(y)) continue;
            Moves.Pose f = new Moves.Pose();
            for (int j = 0; j < 6; j++) f.r("petal" + j, -1.2 * (1 - g) - .2, 0, 0);
            x.in(Math.cos(a) * r, y, Math.sin(a) * r).ry(i).size(g * (.7 + .5 * rnd(i, 6))); Rig.of("stoneflower").still(x, f); x.out();
        }
        for (int i = 0; i < 50; i++) { double q = x.loop(i, .2), a = rnd(i, 1) * 6.283 + x.t * .4, r = 20 + rnd(i, 2) * 130; x.spark(i % 3 == 0 ? "#ffb6dc" : i % 3 == 1 ? "#fff0a0" : "#d8ff9a", Math.cos(a) * r, q * 130, Math.sin(a) * r, 3.4 * Math.sin(q * 3.14) * cl(s - 2.5)); }
    }

    // ── II. дзвони ─────────────────────────────────────────────────────────

    private static void camp(Prop p, Pix x, float pt) {
        double k = p.shown(pt);
        Moves.Pose q = new Moves.Pose();
        x.in(0, 0, 0).ry(-Math.toRadians(p.now.yaw())).size(Math.max(.01, k));
        switch (p.now.n()) {
            case 0 -> { q.r("side1", 0, 0, x.sn(1.3, .02)).r("side-1", 0, 0, x.sn(1.3, -.02, 1)).r("flag", 0, .2 + x.sn(3.1, .35), 0).s("flag", 1 - .1 * Math.abs(x.sn(3.1, 1)), 1, 1); Rig.of("tent").still(x, q); }
            case 1 -> {
                Rig.of("hearth").still(x, q);
                x.fire(0, 3, 0, 1.3);
                x.glow("#ff9a3a", 0, 24, 0, 52, .3 + x.sn(7, .05) + x.sn(11, .04));
                for (int i = 0; i < 12; i++) { double u = x.loop(i, .5); x.spark("#ffb43a", (rnd(i, 1) - .5) * 14 + x.sn(2, 3, i), 10 + u * 56, (rnd(i, 2) - .5) * 14, 2 * (1 - u)); }
            }
            default -> { double a = x.sn(1.4, .05); q.r("bell", 0, 0, a).r("clapper", 0, 0, -a * 2); Rig.of("bellrack").still(x, q); x.glow("#ffd84a", 0, 16, 0, 34, .2 + x.sn(2, .06)); for (int i = 0; i < 6; i++) { double u = x.loop(i, .4); x.spark("#ffe9a0", (rnd(i, 1) - .5) * 20, 8 + u * 22, (rnd(i, 2) - .5) * 20, 1.8 * Math.sin(u * 3.14)); } }
        }
        x.out();
    }

    /** Дзвіниця: порожня чекає, з кожним принесеним дзвоном оживає. */
    private static void belfry(Prop p, Pix x, float pt) {
        double k = p.shown(pt), ring = p.a(pt), y = Kit.ground(p.now.at(), 0, 0);
        Moves.Pose q = new Moves.Pose();
        for (int i = 0; i < 2; i++) {
            boolean here = i < p.now.n();
            for (Prop c : Props.CUES) if (c.now.kind() == HUNG && c.now.n() == i && c.s(pt) < FLIGHT) here = false;
            if (!here) { q.hide("bell" + i); continue; }
            double f = 4.5, a = x.sn(1.2, .03, i) + ring * Math.sin(x.t * f + i * 1.5) * .55;
            q.r("bell" + i, a, 0, 0).r("clapper" + i, -a * 1.2 + ring * Math.sin(x.t * f + i * 1.5 - .9) * .7, 0, 0);
        }
        x.in(0, Double.isNaN(y) ? 0 : y, 0).size(1.25 * Math.max(.01, k)); Rig.of("belfry").still(x, q); x.out();
        if (ring > .05) {
            x.glow("#ffe07a", 0, 46, 0, 190, .6 * ring);
            for (int n = 0; n < 3; n++) { double u = (x.t * .7 + n / 3.0) % 1; Kit.ring(x, lit("#ffe07a").fade((1 - u) * ring), 30 + 150 * u, 46, 5, 1); }
            for (int i = 0; i < 34; i++) { double u = x.loop(i, .3), a = rnd(i, 1) * 6.283, r = 30 + 60 * u; x.spark(i % 2 == 0 ? "#ffe9a0" : "#ffffff", Math.cos(a) * r, 40 + u * 60, Math.sin(a) * r, 3 * Math.sin(u * 3.14) * ring); }
        } else x.glow("#ffe07a", 0, 46, 0, 90, .12 + .1 * p.now.n());
    }

    private static void hung(Prop p, Pix x, double s) {
        double q = ez(s / FLIGHT), X = p.now.a() * 16 * q, Y = p.now.yaw() * 16 * q + Math.sin(q * 3.14) * 26, Z = p.now.b() * 16 * q;
        if (s < FLIGHT) {
            Moves.Pose o = new Moves.Pose().r("bell", Math.sin(s * 9) * .25, 0, 0);
            x.in(X, Y, Z).ry(s * 3); Rig.of("bell").still(x, o); x.out();
            x.glow("#ffe07a", X, Y - 8, Z, 90, .6);
            for (int i = 0; i < 16; i++) { double u = x.loop(i, 1.5); x.spark("#ffe9a0", X - p.now.a() * 5 * u + (rnd(i, 1) - .5) * 14, Y - 8 - u * 10, Z - p.now.b() * 5 * u + (rnd(i, 2) - .5) * 14, 2.6 * (1 - u)); }
            return;
        }
        if (p.life == 0 && s < FLIGHT + .06) { p.life = 1; Kit.sound(p.now.at(), SoundEvents.BELL_BLOCK, 2.5, .8); }
        double u = cl((s - FLIGHT) / 1.2);
        x.in(p.now.a() * 16, p.now.yaw() * 16 - 38, p.now.b() * 16); Kit.ring(x, lit("#ffe07a").fade(1 - u), 20 + 120 * u, 40, 5, 1); Kit.burst(x, "#ffe9a0", 26, 50, u, 30, 3); x.out();
    }

    /** Топірець крутиться туди й назад у руку. */
    private static void bartka(Prop p, Pix x, double s) {
        double leg = p.now.n() / 20.0, u = s / leg, q = u < 1 ? u : Math.max(0, 2 - u), X = p.now.a() * 16 * q, Y = p.now.yaw() * 16 * q + Math.sin(q * 3.14) * 6, Z = p.now.b() * 16 * q;
        if (u > 2) return;
        x.in(X, Y, Z).ry(Math.atan2(p.now.a(), p.now.b())).rx(s * 26); Rig.of("bartka").still(x, new Moves.Pose()); x.out();
        for (int i = 1; i < 9; i++) { double v = q - i * .035 * (u < 1 ? 1 : -1); if (v > 0 && v < 1) x.spark("#e8f2ff", p.now.a() * 16 * v, p.now.yaw() * 16 * v + Math.sin(v * 3.14) * 6 + Math.sin(i + s * 26) * 7, p.now.b() * 16 * v, 2.6 - i * .25); }
        if (u > .95 && u < 1.5) { x.in(p.now.a() * 16, p.now.yaw() * 16 - 10, p.now.b() * 16); Kit.burst(x, "#ffffff", 14, 24, (u - .95) / .55, 8, 2.4); x.out(); }
    }

    @Override
    void worn(Prop p, Body b, float pt) {
        if (p.now.kind() == BELL) {
            double k = p.shown(pt), a = p.mine() ? Mth.lerp(pt, was, swing) : Math.sin(b.swing * .66) * .12;
            Pix x = b.torso();
            x.in(0, 10, -8).size(.82 * Math.max(.01, k));
            Rig.of("bell").still(x, new Moves.Pose().r("root", 0, 0, a * .06).r("bell", 0, 0, a * .9).r("clapper", 0, 0, a * .8));
            x.out(); x.out();
        } else if (p.now.kind() == BELT) {                          // камінь сестри: чим вище, тим ширше розплющені очі
            double open = new double[]{.2, .45, .7, 1}[Math.min(3, p.now.n())] * (Math.sin(x(b).t * 1.3) > .97 ? .1 : 1);
            Pix x = b.torso();
            x.in(0, 2, 7.5).size(Math.max(.01, p.shown(pt)) * .76);
            Rig.of("sisterstone").still(x, new Moves.Pose().s("lid1", 1, Math.max(.02, 1 - open), 1).s("lid-1", 1, Math.max(.02, 1 - open), 1));
            x.glow("#d8ff7a", 0, 9, 8, 30, .35 * open);
            x.out(); x.out();
        }
    }
    private static Pix x(Body b) { return b.x; }

    @Override
    void pose(Prop p, PlayerModel<?> m, float pt) {
        if (p.now.kind() == BELL) {
            float k = (float) p.shown(pt), a = (float) (p.mine() ? Mth.lerp(pt, was, swing) : 0);
            m.leftArm.xRot += (-2.5f - m.leftArm.xRot) * k; m.rightArm.xRot += (-2.5f - m.rightArm.xRot) * k; m.leftArm.zRot += (-.5f + a * .1f) * k; m.rightArm.zRot += (.5f + a * .1f) * k;
            if (!m.crouching) { Poses.bent(m); m.body.zRot += a * .07f * k; }
        } else if (p.now.kind() == BELT) {
            float k = (float) p.shown(pt);                         // обидві руки тримають камінь перед собою
            m.leftArm.xRot += (-1 - m.leftArm.xRot) * k; m.rightArm.xRot += (-1 - m.rightArm.xRot) * k;
            m.leftArm.yRot += (.08f - m.leftArm.yRot) * k; m.rightArm.yRot += (-.08f - m.rightArm.yRot) * k;
            if (p.now.n() == 2 && p.a > .3) { m.leftArm.xRot = -1.9f; m.leftArm.yRot = .55f; }   // затуляється від вітру
        }
    }

    // ── III. танець ────────────────────────────────────────────────────────

    /** Плем'я показує рух, кільце стискається до ніг, а плита, на яку ступати, горить. */
    private static void dance(Prop p, Pix x, float pt) {
        int n = p.now.n(), no = n & 15, period = Math.max(1, n >> 4 & 255), move = n >> 12 & 3, tile = n >> 14 & 3, next = n >> 16 & 3;
        double k = p.shown(pt), rest = p.b(pt), at = (p.age + pt) % period / period, off = at - .5, hit = Math.exp(-off * off * 60) * (1 - rest), y0 = .3;
        // куди вже видно: по удару показуємо наступний рух
        int soon = off > .2 ? next : move;
        String[] hue = {"#5ad0ff", "#8aff7a", "#ffb43a"};
        for (int i = 0; i < 2; i++) { double v = cl(off <= 0 ? at * 2 - i * .5 : 0); if (v > 0 && rest < .5) Kit.ring(x, lit(v > .93 ? "#ffffff" : hue[move]).fade(k * (.25 + .75 * v)), 12 + (1 - v) * 70, 34, 4, y0); }
        for (int i = 0; i < 16; i++) { double a = i / 16.0 * 6.283; x.in(Math.cos(a) * 74, y0, Math.sin(a) * 74).ry(-a); x.box(i < p.a(pt) * 16 ? lit(i % 2 == 0 ? "#ff8a2a" : "#ffe07a") : m("#8a7a4a"), 0, 0, 0, 5, .8 * k, 12); x.out(); }
        if (no == 2) for (int i = 0; i < 4; i++) {
            double a = i * 1.5708 + .785; boolean on = i == tile && rest < .5;
            Moves.Pose q = new Moves.Pose(); if (!on) q.hide("sign");
            x.in(Math.cos(a) * 41.6, 0, Math.sin(a) * 41.6).size(1.5 * k); Rig.of("tile").still(x, q); x.out();
            if (on) { x.glow("#ffb43a", Math.cos(a) * 41.6, 5, Math.sin(a) * 41.6, 80, move == 2 ? .9 : .4 + x.sn(5, .1)); for (int j = 0; j < 10; j++) { double u = x.loop(j, .9); x.spark("#ffe07a", Math.cos(a) * 41.6 + (rnd(j, 1) - .5) * 26, u * 30, Math.sin(a) * 41.6 + (rnd(j, 2) - .5) * 26, 2.2 * (1 - u)); } }
        }
        // знаки руху довкола: стрілка вниз, угору або ромб
        if (rest < .5) for (int i = 0; i < 4; i++) {
            double a = i * 1.5708, up = soon == 1 ? 1 : -1;
            x.in(Math.cos(a) * 96, 34 + (soon == 1 ? 6 : soon == 0 ? -6 : 0) * hit + x.sn(3, 1, i), Math.sin(a) * 96).ry(-a - 1.5708).size(k * (1 + .35 * hit));
            Mat c = lit(hue[soon]);
            if (soon < 2) for (int j = -3; j <= 3; j++) x.box(c, j * 2.6, (3 - Math.abs(j)) * 2.6 * up, 0, 2.6, 3.6, 2); else for (int j = -2; j <= 2; j++) x.box(c, j * 2.6, -(2 - Math.abs(j)) * 2.6, 0, 2.6, (2 - Math.abs(j)) * 5.2 + 2.6, 2);
            x.out();
        }
        for (int i = 0; i < 6; i++) {
            Moves.State o = TRIBE[i] == null ? TRIBE[i] = new Moves.State(i) : TRIBE[i];
            if (x.melt == null) { o.clock(x.t); o.n = i % 4; o.in[0] = hit; o.in[1] = move; o.in[2] = rest; o.in[3] = no; }
            double a = i / 6.0 * 6.283 + .52 + (rest < .5 ? Math.sin(x.t * .25) * .2 : 0), r = 112 + 26 * rest, y = Kit.ground(p.now.at(), Math.cos(a) * r, Math.sin(a) * r);
            x.in(Math.cos(a) * r, Double.isNaN(y) ? 0 : y, Math.sin(a) * r).ry(Math.atan2(-Math.cos(a), -Math.sin(a))).size(Math.max(.01, k) * 1.15);
            Rig.of("dancer").still(x, Moves.of("dancer", o));
            x.out();
        }
        // барабанник і вогнище
        double y = Kit.ground(p.now.at(), 0, -150);
        x.in(0, Double.isNaN(y) ? 0 : y, -150).size(k);
        x.in(-34, 0, 14).size(1.2); Rig.of("drum").still(x, new Moves.Pose().s("skin", 1 + .08 * hit, 1 - .4 * hit, 1 + .08 * hit)); x.out();
        Moves.State d = TRIBE[6] == null ? TRIBE[6] = new Moves.State(6) : TRIBE[6];
        if (x.melt == null) { d.clock(x.t); d.n = 1; d.in[2] = rest; }
        Moves.Pose q = Moves.of("dancer", d);
        double lift = off < 0 ? ez(at * 2.2) * (1 - ez((at - .42) / .08)) : 0;
        for (int e = -1; e <= 1; e += 2) { String z = e < 0 ? "r" : "l"; q.to("arm_" + z, 1 - rest, -.75 - 1.6 * lift, 0, .1 * e).to("fore_" + z, 1 - rest, -.7 - .5 * lift, 0, 0); }
        x.in(-34, 0, -4).size(1.2); Rig.of("dancer").still(x, q); x.out();
        x.in(26, 0, 0).size(1.7); Rig.of("hearth").still(x, new Moves.Pose()); if (x.melt == null) x.fire(0, 4, 0, (1.2 + no * .3) * (1 + .15 * hit) * (1 - .5 * rest)); x.out();
        x.glow("#ff9a3a", 26, 24, 0, 230, .55 + .3 * hit);
        for (int i = 0; i < 26; i++) { double u = x.loop(i, .5); x.spark("#ffb43a", 26 + (rnd(i, 1) - .5) * 30, 14 + u * 100, (rnd(i, 2) - .5) * 30, 2.8 * (1 - u)); }
        x.out();
    }

    // ── IV. суперник ───────────────────────────────────────────────────────

    @Override boolean replaces(Prop p) { return p.now.kind() == RIVAL; }

    @Override
    void entity(Prop p, LivingEntity m, Pix x, float pt) {
        Prop a = Props.act(m);
        int move = a == null ? 0 : a.now.n();
        double u = a == null ? 0 : a.s(pt), k = Math.max(.05, p.shown(pt));
        Moves.State o = Rig.state(m);
        o.n = p.now.n();
        x.hurt = m.hurtTime > 0 && m.isAlive();
        x.light = LightTexture.pack(Math.max(7, LightTexture.block(x.light)), LightTexture.sky(x.light));
        x.ry(Kit.body(m, pt));
        x.in(0, 0, 0).size(1.12 * k); Rig.of("rival").draw(m, x, pt, move, u); x.out();
        x.hurt = false;
        double heat = .16 + .14 * (3 - o.n);
        x.glow("#ff8a3a", 0, 30, 8, 100, heat + x.sn(2.2, .04));
        for (int i = 0; i < 4 + 5 * (3 - o.n); i++) { double q = x.loop(i, .7); x.spark("#ff9a4a", (rnd(i, 1) - .5) * 30, 14 + rnd(i, 2) * 26 + q * 22, (rnd(i, 3) - .5) * 24, 2.4 * (1 - q)); }
        if (move == HillMoves.HURL && u > .5 && u < 1) { double q = ez((u - .5) / .3); x.in(0, 18 + 42 * q, 16 - 14 * q).size(.9); Rig.of("boulder").still(x, new Moves.Pose()); x.out(); for (int i = 0; i < 12; i++) x.spark("#8a7a5a", (rnd(i, 1) - .5) * 24, 10 + 40 * q * rnd(i, 2), 12 + (rnd(i, 3) - .5) * 20, 3 * (1 - q)); }
        if (move == HillMoves.CHARGE && u > .15 && u < 2.3) { double run = u > 1 ? 1 : 0; for (int i = 0; i < 22; i++) { double q = x.loop(i, 2); x.spark(i % 3 == 0 ? "#b8ada0" : "#8a7a66", (rnd(i, 1) - .5) * 32, 1 + q * 14, -10 - q * (12 + 40 * run), 4.6 * (1 - q)); } for (int e = -1; e <= 1; e += 2) { double q = x.loop(e + 3, 1.4); x.spark("#e8e0d8", 5 * e, 38 + q * 4, 24 + q * 16, 4 * (1 - q)); } }
        if (move == HillMoves.STUN && u < 4) for (int i = 0; i < 5; i++) { double q = i * 1.2566 + x.t * 3.2; x.in(Math.cos(q) * 17, 58 + Math.sin(q * 2) * 2, 12 + Math.sin(q) * 17).ry(-q); x.box(lit("#ffe07a"), 0, 0, 0, 4, 4, 1.4); x.box(lit("#fff6c8"), 0, -1, 0, 1.6, 6, 1.6); x.out(); }
    }

    private static void menhir(Prop p, Pix x, float pt) {
        boolean down = p.now.a() > .5;
        x.in(0, 0, 0).ry(-Math.toRadians(p.now.yaw())).size(1, Math.max(.01, p.shown(pt)), 1);
        Rig.of(down ? "menhir_stub" : "menhir").still(x, new Moves.Pose());
        x.out();
        if (!down) { x.glow("#a8e05a", 0, 26, 0, 80, .22 + x.sn(1.4, .08, p.now.n())); for (int i = 0; i < 5; i++) { double q = x.loop(i, .3); x.spark("#c8f07a", (rnd(i, 1) - .5) * 24, q * 54, (rnd(i, 2) - .5) * 20, 1.9 * Math.sin(q * 3.14)); } }
    }

    /** Менгір ламається при корені й валиться туди, куди його вдарили. */
    private static void toppled(Prop p, Pix x, double s) {
        double q = cl(s / .55), a = 1.5 * q * q, gone = ez((s - 1.3) / 1);
        x.in(0, 9, 0).ry(-Math.toRadians(p.now.yaw())).rx(a).in(0, 0, 0).size(1 - gone);
        Rig.of("menhir").still(x, new Moves.Pose());
        x.out(); x.out();
        Kit.burst(x, "#8d9086", 40, 60, cl(s / .8), 12, 5);
        if (s > .5) { double yaw = Math.toRadians(p.now.yaw()); x.in(-Math.sin(yaw) * 36, 0, Math.cos(yaw) * 36); Kit.burst(x, "#a8a090", 34, 60, cl((s - .5) / .9), 4, 5); x.out(); }
    }

    /** Брила летить дугою; червоне коло показує, куди. */
    private static void hurled(Prop p, Pix x, double s) {
        double fly = Math.max(1, p.now.n()) / 20.0, q = cl(s / fly), after = s - fly, X = p.now.a() * 16, Y = p.now.yaw() * 16, Z = p.now.b() * 16;
        if (after < 0) { x.in(X, Y, Z); Kit.ring(x, lit("#ff5a3a").fade(.5 + .5 * q), 36 - 6 * Math.sin(s * 20), 26, 4, .6); x.box(m("#000000").fade(.45 * q), 0, .4, 0, 34 * q, .4, 34 * q); x.out(); }
        x.in(X * q, Y * q + Math.sin(q * 3.14) * 34 + 10, Z * q).ry(Math.atan2(X, Z)).rx(s * 8 * (after < 0 ? 1 : 0)).size(cl(2.4 - after * 3)); Rig.of("boulder").still(x, new Moves.Pose()); x.out();
        if (after > 0) { x.in(X, Y, Z); Kit.burst(x, "#9a9288", 44, 70, cl(after / .9), 4, 5); Kit.ring(x, m("#8a7a5a").fade(1 - cl(after / .6)), 12 + 60 * cl(after / .6), 30, 6, .5); x.out(); }
        else for (int i = 0; i < 10; i++) { double u = x.loop(i, 2), v = Math.max(0, q - u * .15); x.spark("#a89a88", X * v + (rnd(i, 1) - .5) * 16, Y * v + Math.sin(v * 3.14) * 34 + 10 + (rnd(i, 2) - .5) * 16, Z * v + (rnd(i, 3) - .5) * 16, 3.6 * (1 - u)); }
    }

    // ── V. гора ────────────────────────────────────────────────────────────

    private static void belt(Prop p, Pix x, float pt) {
        double a = p.a(pt), yaw = Math.toRadians(p.now.yaw()), dx = -Math.sin(yaw), dz = Math.cos(yaw);
        if (p.now.n() == 0) for (int i = 0; i < 30; i++) { double q = x.loop(i, .12); x.spark(i % 3 == 0 ? "#d8e86a" : "#5d8a34", (rnd(i, 1) - .5) * 200, 90 - q * 90, (rnd(i, 2) - .5) * 200 + x.sn(1, 10, i), 2.4); }
        if (p.now.n() == 1) for (int i = 0; i < 24; i++) { double q = x.loop(i, .5); x.spark("#a89a88", (rnd(i, 1) - .5) * 200, 100 - q * 100, (rnd(i, 2) - .5) * 200, 2); }
        if (p.now.n() == 2) for (int i = 0; i < 40 + 130 * a; i++) {     // вітер видно смугами снігу
            double q = x.loop(i, .5 + a), along = (q - .5) * 260, across = (rnd(i, 1) - .5) * 200, y = rnd(i, 2) * 80 + Math.sin(q * 9 + i) * 4;
            Vec3 at = new Vec3(dx * along - dz * across, y, dz * along + dx * across);
            if (i % 5 == 0 && a > .2) x.line(lit("#f4faff").fade(.5 * a), at, at.add(dx * 26, 0, dz * 26), .8); else x.spark("#f4faff", at.x, at.y, at.z, 2.6);
        }
        if (p.now.n() == 3) for (int i = 0; i < 40; i++) { double q = x.loop(i, .06); x.spark("#e8f6ff", (rnd(i, 1) - .5) * 200, 110 - q * 110, (rnd(i, 2) - .5) * 200, 1.8); }
    }

    /** Пил, тінь на землі, а тоді брила; скочується й розсипається. */
    private static void rock(Pix x, double s) {
        double fall = cl(s / 1.25), y = 224 * (1 - fall * fall), roll = Math.max(0, s - 1.25);
        if (roll == 0) { x.box(m("#000000").fade(.5 * fall), 0, .4, 0, 34 * fall, .4, 34 * fall); Kit.ring(x, lit("#ff5a3a").fade(.35 + .5 * fall), 28, 22, 3, .6); }
        for (int i = 0; i < 20; i++) { double q = x.loop(i, 1.4); x.spark("#b8ada0", (rnd(i, 1) - .5) * 24, 200 * (1 - q), (rnd(i, 2) - .5) * 24, 3 * cl(1.4 - s)); }
        x.in(roll * 60, y + 11 + Math.abs(Math.sin(roll * 9)) * 6, 0).rz(-roll * 6 - s * 2).size(cl(5 - s * 2.3)); Rig.of("boulder").still(x, new Moves.Pose()); x.out();
        if (s > 1.25) Kit.burst(x, "#9a9288", 40, 60, cl((s - 1.25) / .9), 4, 5);
    }

    // ── навичка: лісоруб ───────────────────────────────────────────────────

    /** Кого придавило деревом, той лежить поперек стовбура й борсається, доки дерево не розсиплеться. */
    static void pinned(LivingEntity m, com.mojang.blaze3d.vertex.PoseStack ps, float pt) {
        if (m == Minecraft.getInstance().player || !m.isAlive()) return;
        for (Prop p : Props.CUES) {
            if (p.now.kind() != TIMBER) continue;
            double s = p.s(pt) - TIP, k = ez(s / .1) * (1 - ez((s - 2.1) / .5));
            if (k <= 0) continue;
            double a = Math.toRadians(p.now.yaw()), dx = -Math.sin(a), dz = Math.cos(a), X = m.getX() - p.now.at().x, Z = m.getZ() - p.now.at().z, along = X * dx + Z * dz, aside = X * dz - Z * dx;
            if (along < 0 || along > p.now.a() + 1 || Math.abs(aside) - m.getBbWidth() / 2 > (along > p.now.a() - 4 ? 2.6 : 1.3) || Math.abs(m.getY() - p.now.at().y) > 4) continue;
            int e = m.getId() % 2 == 0 ? 1 : -1; double half = m.getBbHeight() * .5 * k * e, kick = Math.sin(Props.time(pt) * 17 + m.getId()) * .07 * k;
            ps.translate(dz * half, .12 * k, -dx * half);
            ps.mulPose(new org.joml.Quaternionf().rotationAxis((float) (1.5 * k * e + kick), (float) dx, 0, (float) dz));
            return;
        }
    }

    /** Дерево валиться цілим, підстрибує й осипається листям. */
    private static void timber(Prop p, Pix x, double s) {
        var log = Block.stateById(p.now.n());
        var leaf = Block.stateById((int) p.now.b());
        int h = Math.min(24, Math.max(1, (int) p.now.a()));
        double q = cl(s / TIP), a = 1.5 * q * q * q - .06 * Math.sin(cl((s - TIP) / .25) * 3.14), creak = s < .3 ? Math.sin(s * 60) * .012 : 0, gone = ez((s - TIP - 2.1) / .7);
        if (p.life == 0 && s > TIP) { p.life = 1; Kit.sound(p.now.at(), SoundEvents.GENERIC_EXPLODE.value(), .8, .7); near(p.now.at(), 16, .8); }
        if (s < .7) Kit.burst(x, "#c8a06a", 26, 34, s / .7, 14, 3.4);
        x.in(0, 9 * q * q, 0).ry(-Math.toRadians(p.now.yaw())).rx(a + creak);
        if (gone < 1) {
            for (int i = 0; i < h; i++) x.block(log, 0, i * 16, 0, 1 - gone, 0);
            for (int i = 0; i < 4; i++) { int r = i < 2 ? 2 : 1; for (int X = -r; X <= r; X++) for (int Z = -r; Z <= r; Z++) if ((X != 0 || Z != 0 || i == 3) && Math.abs(X) + Math.abs(Z) < 2 * r + (i % 2)) x.block(leaf, X * 16, (h - 3 + i) * 16, Z * 16, 1 - gone, 0); }
        }
        x.out();
        double yaw = Math.toRadians(p.now.yaw());
        if (s > TIP) for (int i = 0; i < 60; i++) { double u = cl((s - TIP) / 1), d = rnd(i, 1) * h * 16; x.spark(i % 3 == 0 ? "#8a6a42" : "#6f9a3a", -Math.sin(yaw) * d + (rnd(i, 2) - .5) * (30 + 60 * u), 4 + rnd(i, 3) * 40 * Math.sin(u * 3.14), Math.cos(yaw) * d + (rnd(i, 4) - .5) * (30 + 60 * u), 4 * (1 - u)); }
        double u = (s - TIP) / .7;                                       // земля вздовж стовбура підстрибує й курить
        if (u > 0 && u < 1) for (int i = 1; i < h; i++) for (int e = -1; e <= 1; e += 2) {
            double gx = -Math.sin(yaw) * i * 16 + e * 20 * Math.cos(yaw), gz = Math.cos(yaw) * i * 16 + e * 20 * Math.sin(yaw), X = Math.floor(p.now.at().x + gx / 16) + .5, Z = Math.floor(p.now.at().z + gz / 16) + .5, lift = (3 + 9 * rnd(i, e + 5)) * Math.sin(cl(u * 1.3 - .3 * rnd(i, e + 9)) * 3.14);
            if (lift < .3) continue;
            gx = (X - p.now.at().x) * 16; gz = (Z - p.now.at().z) * 16;
            double gy = Kit.ground(p.now.at(), gx, gz);
            if (!Double.isNaN(gy)) x.block(Kit.under(p.now.at(), gx, gz, gy), gx, gy - 16 + lift, gz, 1.002, 0);
        }
    }
}
