package ua.rasy.client.scene;

import static ua.rasy.Look.*;
import static ua.rasy.client.scene.Pix.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import ua.rasy.client.scene.Pix.Mat;
import ua.rasy.client.scene.Props.Prop;

/** Сцени Грифона: стовпи вітру, пір'їни, гніздо, яйце в пазурах, дух вітру, пташеня на плечі. */
final class Hryfon extends Act {
    @Override int lasts(int k) { return switch (k) { case HATCH -> 70; case CRACKED -> 24; case FLAP -> 16; case DIVED -> 26; case SHRIEK -> 26; default -> 0; }; }

    @Override
    void cue(Prop p) {
        Vec3 at = p.at(1);
        switch (p.now.kind()) {
            case HATCH -> { for (Prop o : Props.ALL.values()) if (o.now.kind() == EGG && o.gone < 0) o.gone = 0; Kit.sound(at, SoundEvents.TURTLE_EGG_HATCH, 1.6, .8); Kit.sound(at, SoundEvents.PARROT_AMBIENT, 1.6, 1.6); }
            case CRACKED -> { Kit.sound(at, p.now.n() > 3 ? SoundEvents.TURTLE_EGG_BREAK : SoundEvents.TURTLE_EGG_CRACK, 1.6, .8); Kit.sound(at, SoundEvents.CHICKEN_HURT, 1, 1.7); if (p.mine()) { Edge.shake(.3); Edge.flash(0xffc85a, .3); } }
            case FLAP -> Kit.sound(at, p.now.n() == 1 ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.ENDER_DRAGON_FLAP, p.now.n() == 1 ? 1 : .55, 1.5);
            case DIVED -> { Kit.sound(at, p.now.n() == 1 ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.GRASS_FALL, 1.6, .9); if (Rails.near(at, 8)) Edge.shake(p.now.n() == 1 ? .6 : .25); }
            case SHRIEK -> { Kit.sound(at, SoundEvents.PHANTOM_BITE, 1.6, .6); Kit.sound(at, SoundEvents.PARROT_IMITATE_PHANTOM, 2.4, .5); if (p.mine()) Edge.shake(.4); }
            default -> { }
        }
    }

    @Override
    void tick(Prop p) {
        switch (p.now.kind()) {
            case THERMAL -> { if (p.life % 50 == 0) Kit.sound(p.now.at(), SoundEvents.PHANTOM_FLAP, 1.2, .4); if (p.life % 34 == 0 && Rails.near(p.now.at(), 5)) Kit.sound(p.now.at(), SoundEvents.BREEZE_IDLE_AIR, .8, .7); }
            case EGG -> { if (p.mine()) { if (p.now.b() > 0) Edge.glow(0xffc85a, .7); Edge.gauge(1 - p.now.a(), p.now.a() > .6 ? 0xff5a3a : 0xffc85a); } if (p.life % (p.now.b() > 0 ? 9 : 70) == 5) Kit.sound(p.at(1), SoundEvents.CHICKEN_AMBIENT, .5, p.now.b() > 0 ? 2 : 1.6); }
            case WINDY -> { p.last = p.last == null ? p.now.at() : p.last.lerp(p.now.at(), .22); if (p.life % 16 == 0) Kit.sound(p.last, SoundEvents.BREEZE_WHIRL, 2, 1.4); if (p.life % 90 == 40) Kit.sound(p.last, SoundEvents.WITCH_CELEBRATE, 2.4, 1.7); }
            case ALOFT -> { if (p.mine()) { Edge.gauge(p.now.a(), 0xff7a3a); if (p.now.a() < .5) Edge.glow(0xff5a2a, 1 - p.now.a()); } }
            case CHICK -> { if (p.life % 160 == 80) Kit.sound(p.at(1), SoundEvents.PARROT_AMBIENT, .25, 1.9); }
            case NEST -> { if (p.now.n() == 2 && p.life % 30 == 0) Kit.sound(p.now.at(), SoundEvents.CHICKEN_AMBIENT, 1.4, 1.8); }
            default -> { }
        }
    }

    /** Де пір'їна за стільки тактів: та сама крива, що на сервері. */
    private static Vec3 way(double t) { return ua.rasy.folk.sky.Hryfon.feather(t).scale(16); }

    static void feather(Pix x, String c, double k) {
        x.box(m("#fff6dc"), 0, -9 * k, 0, 1 * k, 20 * k, .8 * k);
        for (int i = 0; i < 7; i++) { double w = (7 - Math.abs(i - 2.4) * 1.3) * k; x.box(i > 4 ? "#7a5a2a" : c, 0, (-5 + i * 2.2) * k, 0, w, 2.3 * k, .6 * k); }
    }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double s = p.s(pt), k = Math.max(.01, p.shown(pt));
        switch (p.now.kind()) {
            case FEATHER -> {
                boolean go = p.now.a() > .5; double t = p.age + pt; Vec3 d = go ? way(t) : new Vec3(0, x.sn(1.6, 4), 0);
                double sw = go ? Math.cos(t * .085) * .9 : x.sn(1.2, .3);
                x.in(d.x, d.y, d.z).ry(Kit.face(p.now.at().add(d.scale(1 / 16.0)))).rz(sw + .4).rx(x.sn(2, .3)).size(2.6 * k);
                feather(x, "#e8c46a", 1); feather(x, "#fff0b0", .72); x.out();
                x.glow("#ffd86a", d.x, d.y, d.z, 110, .45 * k); for (int i = 1; go && i < 12; i++) { Vec3 b = way(Math.max(0, t - i * 2.4)); x.spark("#ffe9a0", b.x, b.y, b.z, 5 * (1 - i / 12.0)); }
                if (go) x.box(lit("#ffd86a").fade(.12), d.x, d.y - 560, d.z, 5, 540, 5);
            }
            case THERMAL -> {
                double h = p.now.n() * 16; int n = x.far ? 34 : 64;
                for (int i = 0; i < n; i++) { double q = x.loop(i, .22 + rnd(i, 4) * .14), r = 34 + 14 * Math.sin(q * 9 + i), a = i * 2.4 + x.t * (1.6 + rnd(i, 5)) + q * 5; x.in(Math.cos(a) * r, q * h, Math.sin(a) * r).ry(-a); x.box(lit(i % 5 == 0 ? "#ffe9b8" : "#eef8ff").fade(Math.sin(q * 3.14) * .55 * k), 0, 0, 0, 3, 26 + 20 * rnd(i, 2), 3); x.out(); }
                Kit.ring(x, lit("#fff2c8").fade(.6 * k), 44 + x.sn(2, 4), 26, 5, .6); Kit.ring(x, lit("#fff2c8").fade(.35 * k), 24 + x.sn(2, 3, 1), 14, 4, .6);
                for (int i = 0; i < 5; i++) { double q = x.loop(i + 90, .16), a = q * 14 + i * 1.3; x.in(Math.cos(a) * 26, q * h, Math.sin(a) * 26).ry(a).rz(q * 20); feather(x, i % 2 == 0 ? "#d9b25a" : "#ffffff", .7 * k); x.out(); }
            }
            case NEST -> nest(p, x, k);
            case EGG -> { if (Kit.eyes(p)) { Kit.before(p, x, pt, 0, 9.5, 15); x.size(.5); egg(x, p.now.a() * 3, p.b(pt)); x.out(); } }
            case WINDY -> windy(p, x, pt, k);
            case HATCH -> {
                double q = s / 3.4, up = ez(cl(s * 1.4 - .6));
                x.in(0, 4, 0); if (s < .5) { x.rz(x.sn(40, .15)); egg(x, 3, 1); } else for (int i = 0; i < 14; i++) { double u = cl((s - .5) / 1.2), a = rnd(i, 1) * 6.283, r = u * (16 + 26 * rnd(i, 2)); x.in(Math.cos(a) * r, 8 + 40 * u * rnd(i, 3) - 44 * u * u, Math.sin(a) * r).rx(i + s * 6); x.box(m(i % 2 == 0 ? "#f2e8cf" : "#e0cfa0").fade(1 - u * u), 0, 0, 0, 5, 5, 1); x.out(); }
                x.out(); if (up > 0) { x.in(0, 4 + Math.abs(x.sn(7, 5)) * (q < .8 ? 1 : 0), 0).ry(Kit.face(p.now.at())).size(1.7 * up); chick(x, x.sn(9, .8)); x.out(); }
                x.glow("#ffd86a", 0, 12, 0, 180, cl(1.4 - q)); Kit.burst(x, "#ffe9a0", 26, 60, cl((s - .5) / 1.6), 12, 4);
            }
            case CRACKED -> { double q = cl(s / 1.1); Kit.before(p, x, pt, 0, 14, 14); Kit.burst(x, "#f2e8cf", 16, 20, q, 0, 2.6); x.glow("#ffc85a", 0, 2, 0, 60, 1 - q); x.out(); }
            case FLAP -> {
                double q = cl(s / .75);
                if (p.now.n() == 1) { Kit.burst(x, "#ffe9a0", 22, 34, q, 0, 3.4); return; }
                if (Kit.eyes(p)) { for (int i = 0; i < 10; i++) { double a = rnd(i, 1) * 6.283; x.in(Math.cos(a) * 26, 6 - q * 40 * rnd(i, 2), Math.sin(a) * 26).rz(i + q * 3); feather(x, "#e8c46a", .5 * (1 - q)); x.out(); } return; }
                double a = p.entity() instanceof LivingEntity m ? Kit.body(m, pt) : 0;
                x.in(0, 22, 0).ry(a); for (int e = -1; e <= 1; e += 2) { x.in(3 * e, 0, -3).rz(e * (1.1 - 2.1 * Math.sin(q * 3.14))); for (int i = 0; i < 6; i++) x.box(lit(i < 3 ? "#e8c46a" : "#fff0c8").fade(.75 * (1 - q)), e * (6 + i * 6), 0, -i * 1.4, 6, 1.4, 14 - i * 1.4); x.out(); } x.out();
                Kit.ring(x, lit("#ffffff").fade(.6 * (1 - q)), 14 + 40 * q, 20, 4, 1);
            }
            case DIVED -> {
                double q = cl(s / 1.2); boolean hit = p.now.n() == 1;
                if (hit) { Kit.ring(x, lit("#fff2c8").fade(1 - q), 80 * ez(q), 44, 7, 1); Kit.ring(x, lit("#d9b25a").fade(1 - q), 56 * ez(q), 30, 6, 2); }
                for (int i = 0; i < 34; i++) { double a = rnd(i, 1) * 6.283, r = q * (20 + 50 * rnd(i, 2)), y = 60 * rnd(i, 3) * q * 1.6 - 70 * q * q; x.in(Math.cos(a) * r, Math.max(0, y) + 1, Math.sin(a) * r).ry(i).rz(s * 5 + i); x.box(m(hit ? "dirt" : i % 2 == 0 ? "#e8c050" : "#c89a30").fade(1 - q * q), 0, 0, 0, hit ? 4 : 1.4, hit ? 4 : 9, hit ? 4 : 1.4); x.out(); }
            }
            case SHRIEK -> { double q = cl(s / 1.2), a = p.entity() == null ? 0 : -Math.toRadians(p.entity().getViewYRot(pt)); x.in(0, 24, 0).ry(a); for (int i = 0; i < 4; i++) { double u = cl(q * 1.6 - i * .16); if (u <= 0 || u >= 1) continue; x.in(0, 0, 8 + u * 90).rx(1.5708); Kit.ring(x, lit(i % 2 == 0 ? "#ffd86a" : "#fff6dc").fade(1 - u), 6 + 46 * u, 26, 4, 0); x.out(); } x.out(); }
            default -> { }
        }
    }

    private static void nest(Prop p, Pix x, double k) {
        for (int j = 0; j < 3; j++) for (int i = 0; i < 20; i++) { double a = i * .3142 + j * .16, r = 27 + j * 1.6; x.in(Math.cos(a) * r, j * 3 - .5, Math.sin(a) * r).ry(-a + (rnd(i, j) - .5) * .8).rz((rnd(i, j + 4) - .5) * .5); x.box(i % 3 == 0 ? "hay" : i % 3 == 1 ? "#c89a30" : "#8a6a2a", 0, 0, 0, 4, 3.4, 12); x.out(); }
        for (int i = 0; i < 18; i++) { double a = rnd(i, 1) * 6.283, r = rnd(i, 2) * 22; x.in(Math.cos(a) * r, .4, Math.sin(a) * r).ry(i); x.box("#f0cc60", 0, 0, 0, 1.2, 1, 11); x.out(); }
        if (p.now.n() == 2) for (int i = 0; i < 2; i++) { x.in(-9 + 18 * i, 2, -10).ry(Kit.face(p.now.at())).size(1.1); chick(x, x.sn(5, .7, i * 2)); x.out(); }
        double g = p.now.n() == 2 || p.now.a() > .5 ? 1 : .5;
        x.box(lit("#ffd23a").fade(.14 * g * k), 0, 0, 0, 12, 700, 12); Kit.ring(x, lit("#ffe07a").fade(.7 * g * k), 40 + x.sn(3, 5), 26, 4, 1); x.glow("#ffd23a", 0, 10, 0, 130, .5 * g * k);
    }

    /** Яйце: тріщини світяться, від переляку видно тінь пташеняти. */
    static void egg(Pix x, double cracks, double fear) {
        x.in(0, 0, 0).rz(x.sn(22, .1 * fear) + x.sn(1.6, .04));
        x.box("#f2e8cf", 0, 0, 0, 12, 3, 12); x.box("#f2e8cf", 0, 2, 0, 15, 10, 15); x.box("#eadcb8", 0, 11, 0, 12, 4, 12); x.box("#e0cfa0", 0, 14.6, 0, 8, 2.4, 8);
        for (int i = 0; i < 9; i++) x.box("#b08a4a", (rnd(i, 1) - .5) * 13, 3 + rnd(i, 2) * 8, i % 2 == 0 ? 7.6 : -7.6, 2, 2, .4);
        if (fear > .05) { x.box(lit("#ffdf8a").fade(fear * .8), 0, 1.4, 0, 15.4, 11, 15.4); x.box(m("#5a3a1a").fade(fear * .8), x.sn(9, 1), 4, 7.9, 7, 6, .3); x.box(m("#5a3a1a").fade(fear * .8), x.sn(9, 1) + 4, 7, 7.9, 4, 3, .3); }
        for (int i = 0; i < 3; i++) if (cracks > i + .4) for (int g = -1; g <= 1; g += 2) { x.in(-4 + i * 4, 4 + i * 2, 7.8 * g); for (int j = 0; j < 4; j++) { x.in(j % 2 * 1.8 - 1, j * 2, 0).rz(j % 2 == 0 ? .6 : -.6); x.box(lit("#ffb43a"), 0, 0, 0, .9, 3, .5); x.out(); } x.out(); }
        x.out();
        if (fear > .05) x.glow("#ffc85a", 0, 8, 0, 44, .6 * fear);
    }

    /** Пташеня грифона, дивиться в +z. */
    static void chick(Pix x, double turn) {
        x.box("#f2d890", 0, 1.4, -.6, 5.4, 4.6, 6.4); x.box("#d9b25a", 0, 2, -4, 2, 2, 2.4); for (int e = -1; e <= 1; e += 2) { x.box("#e8a030", 1.4 * e, 0, .4, 1, 1.6, 1.6); x.in(2.8 * e, 5, -.6).rz(e * (.3 + Math.abs(x.sn(8, .4)))); x.box("#c89a40", .4 * e, -3.6, 0, .9, 3.8, 4.4); x.out(); }
        x.in(0, 5.4, 1.8).ry(turn); x.box("#fff2cc", 0, 0, 0, 5, 4.6, 4.8); x.box("#e8a030", 0, 1, 3, 1.8, 1.6, 2); for (int e = -1; e <= 1; e += 2) { x.box("#1a1410", 1.8 * e, 2.2, 2.4, 1, 1.4, .4); x.box("#d9b25a", 1.8 * e, 4.4, -.6, 1.2, 1.8, 1); } x.out();
    }

    /** Дух вітру: вихор із пиловим обличчям. Озирається на гравця й висолоплює язика. */
    private static void windy(Prop p, Pix x, float pt, double k) {
        Vec3 d = (p.last == null ? p.now.at() : p.last).subtract(p.now.at()).scale(16);
        x.in(d.x, d.y, d.z).size(k * 1.4);
        for (int i = 0; i < 40; i++) { double q = i / 40.0, a = x.t * 7 + i * .8, r = 5 + 26 * q; x.in(Math.cos(a) * r, -30 + q * 58, Math.sin(a) * r).ry(-a); x.box(lit(i % 3 == 0 ? "#ffffff" : "#cfe4f8").fade(.7), 0, 0, 0, 3, 4, 13 * (.4 + q)); x.out(); }
        x.ry(Kit.face(p.last == null ? p.now.at() : p.last)); for (int e = -1; e <= 1; e += 2) { x.box("#2a3a5a", 9 * e, 8 + x.sn(1.7, 1), 27, 7, 8, 1); x.box(lit("#ffffff"), 9 * e + x.sn(2, 1.4), 12, 27.8, 3, 3, .6); x.in(9 * e, 19, 27).rz(-.35 * e); x.box("#2a3a5a", 0, 0, 0, 9, 2.4, 1); x.out(); }
        x.box("#2a3a5a", 0, -4, 27, 20, 5, 1); if (x.sn(1.1, 1) > .2) x.box(lit("#ff7a9a"), 3, -11, 27.6, 7, 9, 1);
        x.out(); x.glow("#cfe8ff", d.x, d.y, d.z, 190, .7 * k);
        for (int i = 0; i < 12; i++) { double q = x.loop(i, 1.1); x.spark("#ffffff", d.x + (rnd(i, 1) - .5) * 60, d.y - q * 60, d.z + (rnd(i, 2) - .5) * 60, 5 * (1 - q)); }
    }

    @Override
    void worn(Prop p, Body b, float pt) {
        if (p.now.kind() == EGG) { Pix x = b.torso(); x.in(0, 0, 8.4).size(.68); egg(x, p.now.a() * 3, p.b(pt)); x.out(); x.out(); }
        if (p.now.kind() == CHICK) { Pix x = b.torso(); x.in(5.6, 12, 0).size(.8); chick(x, x.sn(.7, 1)); x.out(); x.out(); }
    }
    @Override void pose(Prop p, PlayerModel<?> m, float pt) { if (p.now.kind() == EGG) { m.rightArm.xRot = m.leftArm.xRot = -.9f; m.rightArm.yRot = -.35f; m.leftArm.yRot = .35f; } }
}
