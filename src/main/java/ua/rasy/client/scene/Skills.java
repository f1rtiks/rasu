package ua.rasy.client.scene;

import static ua.rasy.Look.*;
import static ua.rasy.client.scene.Pix.*;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import ua.rasy.client.scene.Pix.Mat;
import ua.rasy.client.scene.Props.Prop;

/** Бойові навички рас поза квестами: кувалда, шипи руди, місячний пил, начиння з комори, двері серед поля, заряджений удар. */
final class Skills extends Act {
    /** Вогонь, мороз, отрута, пара: основна барва й світліша. */
    private static final String[][] FORCE = {{"#ff7a1a", "#ffe07a"}, {"#7fd0ff", "#eefaff"}, {"#5ac83a", "#c8ff8a"}, {"#ff8a3a", "#f0f4f8"}};
    private static final String[] ORES = {"#e0b494", "#ffd84a", "#5af0e8", "#ff4a3a"};
    private static final String GHOST = "#9adcff";

    @Override int lasts(int k) { return switch (k) { case HAMMER -> 44; case ORE -> 60; case STUNNED -> 60; case RELEASED -> 22; case DUSTED -> 54; case KITCHEN -> 24; case UNSCREWED -> 20; case DOORWAY -> 40; default -> 0; }; }

    @Override
    void cue(Prop p) {
        Vec3 at = p.at(1);
        switch (p.now.kind()) {
            case HAMMER -> Kit.sound(at, SoundEvents.TRIDENT_RIPTIDE_1.value(), .8, .6);
            case RELEASED -> { Kit.sound(at, p.now.n() == 1 ? SoundEvents.GLASS_BREAK : p.now.n() == 2 ? SoundEvents.SLIME_ATTACK : SoundEvents.FIRECHARGE_USE, 1, 1.1); Kit.sound(at, SoundEvents.PLAYER_ATTACK_CRIT, 1, .8); }
            case DUSTED -> { Kit.sound(at, SoundEvents.SAND_BREAK, 1.6, .6); Kit.sound(at, SoundEvents.AMETHYST_BLOCK_CHIME, 1, .7); }
            case KITCHEN -> Kit.sound(at, SoundEvents.SNOWBALL_THROW, .9, .7 + (p.now.n() >> 8) * .08);
            case UNSCREWED -> Kit.sound(at, SoundEvents.CHAIN_BREAK, 1, 1.1 + p.now.n() * .12);
            case DOORWAY -> { Kit.sound(at, SoundEvents.WOODEN_DOOR_OPEN, 1, .9); if (Rails.near(at, 3)) Edge.flash(0xffd89a, .4); }
            default -> { }
        }
    }

    /** Один раз, коли сцена дійшла до удару. */
    private static boolean now(Prop p, boolean yes) { if (!yes || p.turn != 0) return false; p.turn = 1; return true; }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double s = p.s(pt);
        switch (p.now.kind()) {
            case HAMMER -> hammer(p, x, s);
            case ORE -> ore(p, x, s);
            case STUNNED -> { double k = Math.min(cl(s * 6), cl((p.now.n() / 20.0 - s) * 4)); if (k <= 0) return; double y = p.now.a() * 16 + 5; for (int i = 0; i < 5; i++) { double a = i * 1.2566 + s * 5; x.in(Math.cos(a) * 9, y + Math.sin(s * 6 + i) * 1.2, Math.sin(a) * 9).ry(Kit.face(p.at(pt))).size(k); star(x, lit(i % 2 == 0 ? "#ffe07a" : "#fff6c8")); x.out(); } }
            case RELEASED -> { double q = cl(s / 1.1), y = p.now.a() * 8; String[] c = FORCE[p.now.n() & 3]; Kit.burst(x, c[0], 34, 40, q, y, 4); Kit.burst(x, c[1], 18, 26, q, y, 3); x.glow(c[0], 0, y, 0, 40 + 90 * q, 1 - q);
                if (p.now.n() == 1) for (int i = 0; i < 9; i++) { double a = i * .698, r = 8 + 14 * ez(q * 2); x.in(Math.cos(a) * r, y - 6 - 30 * q * q, Math.sin(a) * r).ry(-a).rz(.6 + s * 3); x.box(m("blue").fade(1 - q), 0, 0, 0, 2.4, 8, 2.4); x.out(); } }
            case DUSTED -> dust(p, x, s);
            case KITCHEN -> kitchen(p, x, s);
            case UNSCREWED -> { double q = cl(s); int n = 3 + 2 * Math.min(5, p.now.n()); for (int i = 0; i < n; i++) { double a = rnd(i + p.now.n(), 1) * 6.283, r = 5 + 26 * q; x.in(Math.cos(a) * r, Math.max(1, p.now.a() * 10 + 26 * q - 62 * q * q), Math.sin(a) * r).ry(i).rx(s * 14 + i).size(1 - .4 * q); screw(x, i % 2 == 0); x.out(); } Kit.burst(x, "#ffd84a", 10, 18, q, p.now.a() * 10, 2); }
            case DOORWAY -> door(p, x, s);
            case CHARGED -> { if (Kit.eyes(p)) { Kit.before(p, x, pt, -8, 17, 13); aura(x, p.now.n() & 3, 7, .6); x.out(); } }
            default -> { }
        }
    }

    /** Стихія довкола правої руки. */
    @Override
    void worn(Prop p, Body b, float pt) {
        if (p.now.kind() != CHARGED) return;
        Pix x = b.arm(true);
        x.in(-1, -9, 0); aura(x, p.now.n() & 3, 6, p.shown(pt)); x.out();
        x.out();
    }

    private static void aura(Pix x, int kind, double r, double k) {
        String[] c = FORCE[kind];
        for (int i = 0; i < 5; i++) { double a = i * 1.2566 + x.t * 4, y = x.sn(3, 2, i); x.in(Math.cos(a) * r * .7, y, Math.sin(a) * r * .7).ry(-a).rz(x.t * 3 + i);
            Mat m = kind == 1 ? m("blue") : kind == 3 && i % 2 == 0 ? m("#f0f4f8").fade(.7) : lit(c[i % 2]); double z = (1.3 + .5 * Math.sin(x.t * 7 + i)) * k; x.box(m, 0, 0, 0, z, z * (kind == 1 ? 2.2 : 1), z); x.out(); }
        for (int i = 0; i < 9; i++) { double q = x.loop(i, 1.2), a = rnd(i, 1) * 6.283; x.spark(c[i % 2], Math.cos(a) * r * .6, -4 + q * 12, Math.sin(a) * r * .6, 2 * (1 - q) * k); }
        x.glow(c[0], 0, 0, 0, r * 5, .55 * k);
    }

    private static void star(Pix x, Mat c) { for (int i = 0; i < 2; i++) { x.in(0, 0, 0).rz(i * .785); x.box(c, 0, -1.7, 0, 3.4, 3.4, .9); x.out(); } }

    private static void screw(Pix x, boolean nut) {
        if (nut) { for (int i = 0; i < 2; i++) { x.in(0, 0, 0).ry(i * .785); x.box("iron", 0, 0, 0, 3.2, 1.6, 3.2); x.out(); } x.box("dark", 0, -.1, 0, 1.4, 1.8, 1.4); return; }
        x.box("gold", 0, 2.4, 0, 3, 1.4, 3); x.box("iron", 0, -2.4, 0, 1.3, 5, 1.3); x.box("dark", 0, 3.7, 0, 2.2, .2, .6);
    }

    // ── Коваль ─────────────────────────────────────────────────────────────

    /** Примарна кувалда: здіймається за спиною удару, падає дугою, лишає вм'ятину й тане. */
    private static void hammer(Prop p, Pix x, double s) {
        double hit = p.now.n() / 20.0, after = s - hit;
        if (now(p, after >= 0)) { Kit.sound(p.now.at(), SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.6, .7); Kit.sound(p.now.at(), SoundEvents.ANVIL_LAND, .8, .6); if (Rails.near(p.now.at(), 12)) Edge.shake(.5); }
        double back = cl(s / (hit * .45)), drop = cl((s - hit * .45) / (hit * .55)), a = after >= 0 ? -Math.max(0, .16 * Math.sin(after * 14) * Math.exp(-after * 7)) : -1.75 - .25 * ez(back) + 2 * drop * drop * drop;
        double k = Math.min(cl(s * 9), 1 - cl((after - .5) / .7));
        x.in(0, 0, 0).ry(-Math.toRadians(p.now.yaw()));
        if (k > .01) {
            Mat body = m("iron").fade(.92 * k), edge = lit(GHOST).fade(.8 * k), wood = m("dark").fade(.95 * k);
            x.in(0, 9, -58).rx(a);
            x.box(wood, 0, -2.2, 26, 4.4, 4.4, 58); for (int i = 0; i < 5; i++) x.box(m("#6a2a1a").fade(k), 0, -2.8, 2 + i * 5, 5.4, 5.6, 2);
            x.box(m("gold").fade(k), 0, -3.4, -3, 6.6, 6.8, 5);
            x.in(0, 0, 58); x.box(body, 0, -9, 0, 18, 26, 17); x.box(edge, 0, -10, 0, 20, 3, 19); x.box(edge, 0, 14.5, 0, 20, 3, 19);
            x.box(m("gold").fade(k), 0, 0, 0, 18.8, 4, 17.8); for (int e = -1; e <= 1; e += 2) { x.box(lit("#ffffff").fade(.8 * k), 9.3 * e, 6, 0, .6, 5, 1.4); x.box(lit("#ffffff").fade(.8 * k), 9.3 * e, 7.8, 0, .6, 1.4, 5); }      // знак майстра
            x.glow(GHOST, 0, 2, 0, 90, .5 * k); x.out();
            x.out();
            if (after < 0 && drop > .1) for (int i = 1; i < 7; i++) { x.in(0, 9, -58).rx(a - i * .11 * drop); x.box(lit(GHOST).fade(.22 * (1 - i / 7.0)), 0, -8, 58, 17, 24, 15); x.out(); }
        }
        if (after < 0) Kit.ring(x, lit(GHOST).fade(.35 + .5 * drop), 48 - 6 * (1 - back), 36, 3.4, .3);
        else {
            double q = cl(after / 1.1), r = 48 * ez(cl(after * 5));
            for (int i = 0; i < 9; i++) { double w = i * .698 + .2, len = r * (.65 + .35 * rnd(i, 1)); x.in(0, .2, 0).ry(w); for (int j = 0; j < 4; j++) { x.in((rnd(i * 4 + j, 2) - .5) * 5, 0, 7 + j * len / 4).ry((rnd(i * 4 + j, 3) - .5) * .8); x.box(m("#141218").fade(1 - q), 0, 0, 0, 2.8 - j * .5, .3, len / 4 + 2); x.box(lit(GHOST).fade(.8 * (1 - q)), 0, .1, 0, 1 - j * .15, .35, len / 4 + 2); x.out(); } x.out(); }
            Kit.ring(x, lit("#e8f8ff").fade(1 - q), 20 + 60 * ez(q), 40, 5, .5);
            for (int i = 0; i < 22; i++) { double w = rnd(i, 4) * 6.283, d = 12 + 44 * q * (.4 + rnd(i, 5)), y = 6 + 60 * rnd(i, 6) * q - 78 * q * q; if (y < 0) continue; x.in(Math.cos(w) * d, y, Math.sin(w) * d).ry(i).rx(after * 8 + i); double z = 2 + 4 * rnd(i, 7); x.box(m(i % 3 == 0 ? "cobble" : "stone").fade(1 - q * q), 0, 0, 0, z, z, z); x.out(); }
            Kit.burst(x, GHOST, 24, 60, q, 6, 3.4);
        }
        x.out();
    }

    /** Земля горбиться, тоді з неї вистрілює кам'яний шип із жилою руди. */
    private static void ore(Prop p, Pix x, double s) {
        double hit = (p.now.n() & 255) / 20.0, after = s - hit; int c = p.now.n() >> 8 & 3;
        if (now(p, after >= 0)) { Kit.sound(p.now.at(), SoundEvents.DEEPSLATE_BREAK, 1.6, .6); Kit.sound(p.now.at(), SoundEvents.AMETHYST_CLUSTER_BREAK, 1, .8); if (Rails.near(p.now.at(), 6)) Edge.shake(.2); }
        double tall = 20 + 11 * Math.min(4, p.now.a());
        if (after < 0) { double q = cl(s / hit); for (int i = 0; i < 7; i++) { double a = i * .9, r = 9; x.in(Math.cos(a) * r, -2.4 + 3 * q + x.sn(40, .5, i), Math.sin(a) * r).ry(-a).rz(.5 * q); x.box("cobble", 0, 0, 0, 5, 3, 5); x.out(); } x.glow(ORES[c], 0, 2, 0, 46, .7 * q); return; }
        double up = Math.min(ez(after / .12), 1 - ez((after - 1.1) / .5));
        if (up > .01) for (int i = 0; i < 6; i++) {
            double a = i * 1.2566 + .4, d = i == 0 ? 0 : 7.5, h = (i == 0 ? tall : tall * (.4 + .25 * rnd(i, 1))) * up, w = i == 0 ? 9 : 6;
            x.in(Math.cos(a) * d, -1, Math.sin(a) * d).rx(i == 0 ? 0 : Math.sin(a) * .38).rz(i == 0 ? 0 : -Math.cos(a) * .38).ry(a);
            x.box("deepslate", 0, 0, 0, w, h * .5, w); x.box("stone", 0, h * .42, 0, w * .72, h * .34, w * .72); x.box(lit(ORES[c]), 0, h * .7, 0, w * .4, h * .3, w * .4);
            for (int j = 0; j < 4; j++) { double g = j * 1.57 + i; x.in(0, h * (.1 + .16 * j), 0).ry(g); x.box(lit(ORES[c]), 0, 0, w * (j < 3 ? .48 : .36), w * .36, w * .3, 1.6); x.out(); }
            x.out();
        }
        x.glow(ORES[c], 0, tall * .6 * up, 0, 70, up * .5);
        if (after < .9) { double q = after / .9; for (int i = 0; i < 16; i++) { double a = rnd(i, 1) * 6.283, d = 8 + 34 * q * (.4 + rnd(i, 2)), y = 4 + 62 * rnd(i, 3) * q - 74 * q * q; if (y < 0) continue; x.in(Math.cos(a) * d, y, Math.sin(a) * d).ry(i).rx(after * 9); double z = 1.6 + 3 * rnd(i, 4); x.box(i % 3 == 0 ? lit(ORES[c]).fade(1 - q) : m("cobble").fade(1 - q), 0, 0, 0, z, z, z); x.out(); } }
    }

    // ── Селеніт ────────────────────────────────────────────────────────────

    /** Сріблястий пил котиться колом, висить і осідає. */
    private static void dust(Prop p, Pix x, double s) {
        double q = cl(s / 2.6), r = p.now.a() * 16 * (1 - Math.pow(1 - cl(s / .9), 3));
        for (int i = 0; i < 130; i++) {
            double a = i * 2.39996, d = r * Math.sqrt((i + 1) / 130.0), z = (2.4 + 4.6 * rnd(i, 1)) * (.5 + .5 * cl(s * 3)), y = 1 + (6 + 20 * rnd(i, 2)) * Math.sin(cl(s / 1.1) * 1.57) - 16 * q * q;
            x.in(Math.cos(a) * d, Math.max(0, y), Math.sin(a) * d).ry(a + s * .5); x.box(m(i % 3 == 0 ? "#f2f4ff" : i % 3 == 1 ? "#c4cade" : "#9aa2c0").fade((1 - q) * .62), 0, 0, 0, z, z * .7, z); x.out();
        }
        if (s < .9) Kit.ring(x, lit("#dfe8ff").fade(1 - s / .9), r, 44, 4, .6);
        for (int i = 0; i < 40; i++) { double a = rnd(i, 3) * 6.283, d = r * Math.sqrt(rnd(i, 4)); x.spark(i % 2 == 0 ? "#ffffff" : "#b8ccff", Math.cos(a) * d, 4 + 26 * rnd(i, 5) * cl(s * 2) + x.sn(2, 2, i), Math.sin(a) * d, 2.2 * (1 - q) * (.5 + .5 * Math.sin(s * 9 + i))); }
    }

    // ── Домовик ────────────────────────────────────────────────────────────

    /** Пательня, горщик, качалка, черпак, тарілка, мітла. */
    private static void ware(Pix x, int n) {
        switch (n % 6) {
            case 0 -> { for (int i = 0; i < 2; i++) { x.in(0, 0, 0).ry(i * .785); x.box(m("#2c2c34"), 0, 0, 0, 10, 1.4, 10); x.out(); } x.box(m("#4a4a56"), 0, 1.1, 0, 8, .5, 8); x.box(m("#2c2c34"), 0, .3, 10, 2, 1.4, 11); x.box("dark", 0, .1, 15, 2.6, 1.8, 5); }
            case 1 -> { x.box("terracotta", 0, -4, 0, 7, 2, 7); x.box("terracotta", 0, -2, 0, 10, 6, 10); x.box("terracotta", 0, 4, 0, 7, 2, 7); x.box(m("#2f62aa"), 0, 0, 0, 10.4, 1.4, 10.4); x.box(m("#1a100a"), 0, 5.9, 0, 5, .3, 5); }
            case 2 -> { x.box("plank", 0, -2, 0, 4.4, 4.4, 14); for (int e = -1; e <= 1; e += 2) { x.box("dark", 0, -1, 9 * e, 2.2, 2.2, 5); } }
            case 3 -> { x.box("iron", 0, 0, -4, 6, 3, 6); x.box(m("#2c2c34"), 0, 2.6, -4, 4.4, .6, 4.4); x.box("iron", 0, 2, 5, 1.4, 1.2, 14); x.box("dark", 0, 1.7, 12, 2, 1.8, 4); }
            case 4 -> { for (int i = 0; i < 2; i++) { x.in(0, 0, 0).ry(i * .785); x.box(m("#f0ead8"), 0, 0, 0, 10, 1.2, 10); x.box(m("#b03a2a"), 0, .5, 0, 7.6, .9, 7.6); x.out(); } x.box(m("#f0ead8"), 0, 1.2, 0, 5, .5, 5); }
            default -> { x.box("plank", 0, -.9, 4, 1.8, 1.8, 20); x.box("hay", 0, -2.4, -9, 6, 4.8, 8); x.box(m("#a02a1a"), 0, -2, -5, 4.6, 4, 1.4); }
        }
    }

    private static void kitchen(Prop p, Pix x, double s) {
        double fly = (p.now.n() & 255) / 20.0, q = cl(s / fly), after = s - fly; int n = p.now.n() >> 8;
        double dx = p.now.a() * 16, dy = p.now.yaw() * 16, dz = p.now.b() * 16, a = Math.atan2(dx, dz);
        if (now(p, after >= 0)) Kit.sound(p.now.at().add(p.now.a(), p.now.yaw(), p.now.b()), n % 6 == 1 || n % 6 == 4 ? SoundEvents.DECORATED_POT_SHATTER : n % 6 == 0 || n % 6 == 3 ? SoundEvents.ANVIL_LAND : SoundEvents.WOOD_HIT, .8, 1.5);
        if (after < 0) {
            x.in(dx * q, dy * q + 14 * Math.sin(q * 3.1416), dz * q).ry(a).rx(s * 17).size(1.15 * cl(s * 12 + .3)); ware(x, n); x.out();
            for (int i = 1; i < 5; i++) { double u = q - i * .05; if (u > 0) x.spark("#ffd89a", dx * u, dy * u + 14 * Math.sin(u * 3.1416), dz * u, 3 - i * .5); }
            return;
        }
        double k = cl(after / .7);
        if (n % 6 == 1 || n % 6 == 4) for (int i = 0; i < 10; i++) { double w = rnd(i, 1) * 6.283, d = 20 * k; x.in(dx + Math.cos(w) * d, dy + 14 * rnd(i, 2) * k - 40 * k * k, dz + Math.sin(w) * d).ry(i).rx(after * 11); x.box(m(n % 6 == 1 ? "terracotta" : "#f0ead8").fade(1 - k), 0, 0, 0, 3.4, 1.2, 3); x.out(); }
        else { x.in(dx - Math.sin(a) * 16 * k, dy + 18 * k - 46 * k * k, dz - Math.cos(a) * 16 * k).ry(a).rx(-after * 10).size(1.15 * (1 - k)); ware(x, n); x.out(); }
        x.in(dx, dy, dz); Kit.burst(x, "#fff0c0", 10, 18, k, 0, 3); x.out();
    }

    /** Двері виростають просто там, де стояв Домовик, світять хатнім теплом і гримають. */
    private static void door(Prop p, Pix x, double s) {
        if (now(p, s >= .9)) { Kit.sound(p.now.at(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, .8, .8); Kit.sound(p.now.at(), SoundEvents.WOODEN_DOOR_CLOSE, 1.4, .7); if (Rails.near(p.now.at(), 8)) Edge.shake(.2); }
        double k = Math.min(ez(cl(s / .2)), 1 - ez(cl((s - 1.55) / .4))), open = s < .9 ? ez(cl((s - .05) / .25)) * (1 - ez(cl((s - .78) / .12))) : 0, jolt = s > .9 ? Math.sin((s - .9) * 60) * Math.exp(-(s - .9) * 9) : 0;
        if (k > .01) {
            x.in(jolt, 0, 0).ry(-Math.toRadians(p.now.yaw())).size(1, k, 1);
            for (int e = -1; e <= 1; e += 2) x.box("log", 11 * e, 0, 0, 5, 38, 6); x.box("log", 0, 36, 0, 30, 5, 7); x.in(0, 41, 0); for (int i = 0; i < 3; i++) x.box("hay", 0, i * 2.4, 0, 34 - i * 9, 2.6, 14 - i * 2); x.out();
            if (open > .02) x.box(lit("#ffd89a"), 0, 0, -1.6, 17, 36, .5);
            x.in(-8.4, 0, 0).ry(-1.9 * open); x.box("dark", 8.4, 0, 0, 16.8, 36, 2.4); x.box("iron", 8.4, 6, 0, 15, 1.6, 3); x.box("iron", 8.4, 28, 0, 15, 1.6, 3); x.box("gold", 14.6, 16, 0, 1.8, 1.8, 5); x.out();
            x.glow("#ffc86a", 0, 18, 4, 60, .7 * open); x.out();
        }
        Kit.smoke(x, "#c8bcae", 12, 0, 0, 0, 34, 22, .9, 1.5 * (1 - cl(s / 2)));
        if (s > .9) Kit.burst(x, "#ffe0a0", 18, 30, cl((s - .9) / .8), 18, 2.6);
    }
}
