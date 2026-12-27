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

/** Сцени Левітана: платформи на ланцюгах, зміна тяжіння, хитка плита з вантажами, якорі із замками, острів. */
final class Levitan extends Act {
    private static final String GLOW = "#c0a8ff";
    private static final String[] LOADS = {"stone", "iron", "gold"}, PULL = {"#a89ac8", "#8a6af0", "#ffe9a0", "#8ad8ff"};

    @Override int lasts(int k) { return switch (k) { case FLIP -> 30; case CHIME -> 22; case FREED -> 56; case SHOVE -> 26; default -> 0; }; }

    @Override
    void cue(Prop p) {
        Vec3 at = p.now.at(); int n = p.now.n();
        switch (p.now.kind()) {
            case FLIP -> { Kit.sound(p.at(1), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 1, (n & 15) == 1 ? .5 : (n & 15) == 3 ? 1.8 : 1.3); if (p.mine()) { Edge.flash(rgb(PULL[n & 3]), .3); Edge.shake((n & 15) == 1 ? .4 : .15); } }
            case CHIME -> Kit.sound(at, SoundEvents.NOTE_BLOCK_CHIME.value(), 1.4, Math.pow(2, new int[]{0, 3, 5, 7, 10, 12, 15, 17}[n & 7] / 12.0) * .6);
            case FREED -> { Props.drop(n == 1 ? LOCK : SCALE, at, n == 1 ? 1 : 30); Props.drop(LEVEL, at, 30); Kit.sound(at, SoundEvents.CHAIN_BREAK, 3, .6); Kit.sound(at, SoundEvents.BELL_RESONATE, 2, 1.2); if (Rails.near(at, 24)) Edge.shake(.3); }
            case SHOVE -> { Props.drop(LOAD, at, .3); Kit.sound(at, SoundEvents.GRINDSTONE_USE, .8, .8); }
            default -> { }
        }
    }

    @Override
    void tick(Prop p) {
        switch (p.now.kind()) {
            case PULLED -> {
                if (!p.mine()) return;
                int now = p.now.n() & 15, next = p.now.n() >> 4 & 15;
                Edge.gauge(p.now.a(), rgb(PULL[now & 3])); if (now != 0) Edge.glow(rgb(PULL[now & 3]), .25);
                if (p.now.b() > .5) Edge.glow(rgb(PULL[next & 3]), .5 + .4 * Math.sin(p.life * .7));
            }
            case SCALE -> { double y = p.a(1); if (Math.abs(y - p.look) > .004 && p.life % 7 == 0) Kit.sound(p.now.at().add(0, y * 10, 0), SoundEvents.CHAIN_PLACE, .7, .6); p.look += (y - p.look) * .5; }
            case TILT -> { double lean = Math.hypot(p.now.a(), p.now.b()); if (Rails.near(p.now.at(), 9)) { Edge.gauge(1 - lean / 1.4, lean > 1 ? 0xff5a3a : 0xc0a8ff); if (lean > 1) { Edge.glow(0xff5a3a, .8); if (p.life % 8 == 0) Edge.shake(.15); } } if (p.life % Math.max(8, (int) (50 - lean * 34)) == 0) Kit.sound(p.now.at(), SoundEvents.CHAIN_STEP, .5 + lean * .6, .5); }
            case LOAD -> { if (p.age == 43) { Kit.sound(p.now.at(), SoundEvents.MACE_SMASH_GROUND, .5 + (p.now.n() & 3) * .3, 1.2 - (p.now.n() & 3) * .2); if (Rails.near(p.now.at(), 6)) Edge.shake(.12 * (p.now.n() & 3)); } if (p.age < 40 && p.life % 8 == 0) Kit.sound(p.now.at(), SoundEvents.BELL_BLOCK, .15, 1.8); }
            case LOCK -> {                                                             // кільця докручуються до свого місця
                Vec3 was = p.last == null ? new Vec3(0, 0, 0) : p.last; double[] v = {was.x, was.y, was.z}; int n = p.now.n();
                for (int i = 0; i < 3; i++) { double d = ((n >> 2 * i & 3) - v[i] % 4 + 8) % 4; if (d > 3.97) d = 0; if (p.last == null) v[i] = n >> 2 * i & 3; else v[i] += Math.min(d, .14); }
                p.last = new Vec3(v[0], v[1], v[2]);
            }
            case ISLE -> { if (p.life % 22 == 0) Kit.sound(p.now.at(), SoundEvents.STONE_BREAK, .8, .4); if (p.life % 80 == 0) { Kit.sound(p.now.at(), SoundEvents.WARDEN_HEARTBEAT, 2, .5); if (Rails.near(p.now.at(), 24)) Edge.shake(.18); } }
            default -> { }
        }
    }

    private static void cube(Pix x, int w, double k) { String c = LOADS[Math.max(0, Math.min(2, w - 1))]; double z = (9 + w * 1.6) * k; x.box(c, 0, 0, 0, z, z, z); x.box("dark", 0, z * .42, 0, z + .8, z * .16, z + .8); for (int i = 0; i < w; i++) for (int g = -1; g <= 1; g += 2) x.box(lit("#fff2c8"), (i - (w - 1) / 2.0) * 3 * k, z * .16, (z / 2 + .2) * g, 1.8 * k, 1.8 * k, .5); }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double s = p.s(pt), k = Math.max(.01, p.shown(pt)); int n = p.now.n();
        switch (p.now.kind()) {
            case SCALE -> {
                double y = (p.a(pt) * 10 + 1) * 16, even = p.b(pt);
                x.in(0, y + x.sn(1.5, .3, p.now.at().x), 0);
                x.box("purp", 0, -8, 0, 47.5, 6, 47.5); x.box("end_stone_bricks", 0, -2, 0, 44, 2, 44); x.box("purp", 0, -14, 0, 30, 6, 30); x.box("amet", 0, -20, 0, 12, 6, 12); for (int e = -1; e <= 1; e += 2) { x.box(lit(even > .5 ? "#e8dcff" : "#5a4a8a"), 0, -6, 23.9 * e, 30, 1.6, .6); x.box(lit(even > .5 ? "#e8dcff" : "#5a4a8a"), 23.9 * e, -6, 0, .6, 1.6, 30); }
                for (int e = -1; e <= 1; e += 2) for (int g = -1; g <= 1; g += 2) { x.box("gold", 21 * e, -1, 21 * g, 4, 3, 4); for (int i = 0; i < (x.far ? 18 : 40); i++) { double u = 1 - i / 40.0; x.in(21 * e, 2 + i * 6.2, 21 * g).ry(i % 2 * 1.5708); x.box(m("iron").fade(.2 + .8 * u), 0, 0, 0, 2.6, 6.8, .9); x.out(); } }
                int i = 0; for (int l = n; l > 0; l >>= 2, i++) { x.in(-14 + i % 3 * 14, 0, -13 + i / 3 * 26).ry(rnd(i, 4) * .6 - .3); cube(x, l & 3, 1); x.out(); }
                x.glow(GLOW, 0, -16, 0, 130, .25 + .75 * even);
                for (int j = 0; j < 8; j++) { double q = x.loop(j, .5); x.spark("#e0d0ff", (rnd(j, 1) - .5) * 46, -14 - q * 34, (rnd(j, 2) - .5) * 46, 3 * (1 - q)); }
                x.out();
            }
            case LEVEL -> {
                double y = (p.a(pt) * 10 + 1) * 16; x.box(lit("#c8b4ff").fade(.13 + x.sn(2, .03)), 0, y + .4, 0, 190, .5, 190);
                for (int e = -1; e <= 1; e += 2) { x.box(lit("#e8dcff").fade(.8), 95 * e, y, 0, 2, 1.4, 192); x.box(lit("#e8dcff").fade(.8), 0, y, 95 * e, 192, 1.4, 2); }
                x.in(0, y + 60, 0).ry(x.t * .4); for (int i = 0; i < 4; i++) { x.in(0, 0, 0).ry(i * 1.5708); x.box(i < Math.round(p.b(pt) * 4) ? lit("#ffe07a") : m("#4a3a6a"), 14, 0, 0, 7, 7, 7); x.out(); } x.out();
                for (int i = 0; i < 24; i++) { double q = x.loop(i, .12); x.spark("#d8c8ff", (rnd(i, 1) - .5) * 190, q * 170, (rnd(i, 2) - .5) * 190, 3); }
            }
            case BURDEN -> { if (n > 0 && Kit.eyes(p)) { Kit.before(p, x, pt, 0, 13.5, 15); x.size(.55); cube(x, n, 1); x.out(); } }
            case PULLED -> {
                int now = n & 15, next = n >> 4 & 15; boolean soon = p.b(pt) > .5; int d = soon ? next : now; String c = PULL[d & 3];
                double v = d == 3 ? 1.5 : d == 2 ? .4 : d == 1 ? -2 : -.3;
                for (int i = 0; i < 46; i++) { double a = rnd(i, 1) * 6.283, r = 34 + 80 * rnd(i, 2), q = x.t * v * .35 + rnd(i, 3); q -= Math.floor(q); x.box(lit(c).fade(Math.sin(q * 3.14) * (soon ? .9 : .5)), Math.cos(a) * r, -12 + q * 90, Math.sin(a) * r, 1.4, soon ? 12 : 3 + Math.abs(v) * 4, 1.4); }
                if (soon) for (int i = 0; i < 3; i++) { double q = x.t * 1.6 + i / 3.0; q -= Math.floor(q); Kit.ring(x, lit(c).fade(1 - q), 40, 26, 4, d == 1 ? 60 * (1 - q) : 60 * q); }
            }
            case TILT -> {
                x.in(0, 0, 0).rz(-p.a(pt) * .1).rx(p.b(pt) * .1);
                for (int i = -5; i <= 5; i++) for (int j = -5; j <= 5; j++) if (Math.abs(i) + Math.abs(j) < 9) x.box((i + j & 1) == 0 ? "purp" : "end_stone_bricks", i * 16, -6, j * 16, 15.8, 6, 15.8);
                x.box("purp", 0, -14, 0, 120, 8, 120); x.box("moon", 0, -26, 0, 70, 12, 70); x.box("amet", 0, -42, 0, 26, 16, 26);
                for (int e = -1; e <= 1; e += 2) { x.box("gold", 88 * e, -7, 0, 2, 8, 110); x.box("gold", 0, -7, 88 * e, 110, 8, 2); }
                double lean = Math.hypot(p.a(pt), p.b(pt)); Kit.ring(x, lit(lean > 1 ? "#ff5a3a" : GLOW).fade(.7), 24, 24, 4, .4); if (lean > .1) { x.in(0, .5, 0).ry(Math.atan2(p.a(pt), p.b(pt))); x.box(lit(lean > 1 ? "#ff5a3a" : "#ffe07a"), 0, 0, 12 + 26 * Math.min(1.4, lean) / 2, 4, .8, 26 * Math.min(1.4, lean)); x.out(); }
                x.out(); x.glow(lean > 1 ? "#ff5a3a" : GLOW, 0, -34, 0, 260, .6);
                for (int i = 0; i < 16; i++) { double q = x.loop(i, .3); x.in((rnd(i, 1) - .5) * 150, -20 - q * 200, (rnd(i, 2) - .5) * 150).ry(i + q * 4); x.box(m("moon").fade(1 - q), 0, 0, 0, 5, 5, 5); x.out(); }
            }
            case LOAD -> {
                int w = n & 3; double t = p.age + pt, q = cl(t / 44), fx = (n >> 4 & 255) / 10.0 - 10, fz = (n >> 12 & 255) / 10.0 - 10, y = (-fx * p.a(pt) - fz * p.b(pt)) * 1.6;
                if (q < 1) { double r = 11 + w * 3; Kit.ring(x, lit("#ff7a5a").fade(.4 + .6 * q), r * (2.2 - 1.2 * q), 22, 3, y + .8); Kit.ring(x, lit("#ffffff").fade(.5), r, 18, 2, y + .7); x.box(lit("#ffb49a").fade(.12 + .1 * q), 0, y, 0, 5, 380 * (1 - q * q), 5); }
                double h = q < 1 ? 380 * (1 - q * q) : 0, sq = q < 1 ? 0 : Math.max(0, 1 - (t - 44) / 7);
                x.in(0, y + h, 0).rz(q < 1 ? t * .09 : -p.a(pt) * .1).rx(q < 1 ? t * .05 : p.b(pt) * .1).size(1.9 * (1 + sq * .2), 1.9 * (1 - sq * .3), 1.9 * (1 + sq * .2)); cube(x, w, 1); x.out();
                if (sq > 0) { Kit.ring(x, lit("#ffffff").fade(sq), 16 + 30 * (1 - sq), 22, 4, y + 1); Kit.burst(x, "#c8b8e8", 14, 34, 1 - sq, y + 2, 4); }
            }
            case LOCK -> lock(p, x, pt, k, n);
            case ISLE -> {
                for (int i = 0; i < 40; i++) { double q = x.loop(i, .2 + rnd(i, 5) * .12), a = rnd(i, 1) * 6.283, r = 90 + rnd(i, 2) * 150; x.in(Math.cos(a) * r, 40 + (p.a(pt) > .02 ? -q * 190 : 0), Math.sin(a) * r).ry(i + q * 6).rx(q * 5); double z = 3 + rnd(i, 4) * 7; x.box(m(i % 3 == 0 ? "stone" : i % 3 == 1 ? "dirt" : "cobble").fade(Math.sin(q * 3.14)), 0, 0, 0, z, z, z); x.out(); }
                for (int j = 0; j < 3; j++) { double u = x.t * .25 + j / 3.0; u -= Math.floor(u); Kit.ring(x, lit(GLOW).fade(.6 * (1 - u)), 80 + u * 90, 44, 6, 2 + u * 50); }
                x.in(0, 60 + x.sn(1.3, 4), 0).ry(x.t * .7).rz(.785).rx(.6); x.box(lit(p.b(pt) > .35 ? "#d8c8ff" : "#ff8a7a"), 0, -7, 0, 14, 14, 14); x.box("amet", 0, -5, 0, 17, 10, 10); x.out(); x.glow(GLOW, 0, 60, 0, 160, .9); x.box(lit(GLOW).fade(.15), 0, 0, 0, 10, 900, 10);
                for (int i = 0; i < 5; i++) x.box(i < p.a(pt) * 5 ? lit("#ffe07a") : m("#4a3a6a"), -20 + i * 10, 88, 0, 7, 4, 4);
            }
            case FLIP -> {
                boolean wave = (n & 16) != 0; String c = PULL[n & 3]; double q = cl(s / 1.4);
                if (wave) { Kit.ring(x, lit(c).fade(1 - q), 130 * ez(q), 60, 9, 12); Kit.ring(x, lit("#ffffff").fade(.7 * (1 - q)), 100 * ez(q), 46, 5, 18); for (int i = 0; i < 20; i++) { double a = i * .314; x.in(Math.cos(a) * 110 * q, 60 * q * rnd(i, 1), Math.sin(a) * 110 * q).ry(i + s * 4); x.box(m("dirt").fade(1 - q), 0, 0, 0, 6, 6, 6); x.out(); } }
                else for (int j = 0; j < 4; j++) { double u = cl(q * 1.5 - j * .15); Kit.ring(x, lit(c).fade(1 - u), 18 + 8 * j, 22, 3.4, (n & 3) == 1 ? 60 * (1 - u) : 60 * u); }
            }
            case CHIME -> { double q = cl(s); Kit.ring(x, lit("#e8dcff").fade(1 - q), 8 + 40 * q, 22, 3, 18); x.glow(GLOW, 0, 18, 0, 90 * (1 - q) + 10, 1 - q); }
            case FREED -> {
                double q = s / 2.8; int m = n == 1 ? 26 : 60;
                for (int i = 0; i < m; i++) { double a = rnd(i, 1) * 6.283, r = (n == 1 ? 6 : 70) + 30 * q * rnd(i, 2), y0 = 40 + rnd(i, 3) * 200, y = y0 + 20 * q - 260 * q * q; if (y < 0) continue; x.in(Math.cos(a) * r, y, Math.sin(a) * r).rx(s * 5 + i).rz(i); x.box(m(i % 6 == 0 ? "gold" : "iron").fade(1 - q * .7), 0, 0, 0, 2.6, 7, 1); x.out(); }
                Kit.ring(x, lit("#ffe9a0").fade(1 - cl(q)), 150 * ez(q), 60, 6, 40); x.glow("#e8dcff", 0, 60, 0, 300, 1 - cl(q)); Kit.burst(x, "#ffe9a0", 26, 110, cl(q), 50, 5);
            }
            case SHOVE -> { double q = cl(s / 1.3), a = Math.toRadians(p.now.yaw()), d = 150 * q; x.in(Math.sin(a) * d, 4 - 300 * q * q, Math.cos(a) * d).rx(s * 3).rz(s * 2).size(1.9); cube(x, n, 1); x.out(); for (int i = 0; i < 8; i++) x.box(lit(GLOW).fade(.5 * (1 - q)), Math.sin(a) * d * i / 8, 8 - 300 * q * q * i / 8, Math.cos(a) * d * i / 8, 4, 4, 4); }
            default -> { }
        }
    }

    /** Якір острова: ланцюг у небо й замок із трьох кілець. Золотий знак кожного кільця має стати під стрілку. */
    private static void lock(Prop p, Pix x, float pt, double k, int n) {
        x.in(0, 0, 0).ry(Kit.turn(p));
        x.box("iron", 0, -1, 0, 20, 3, 20); x.box("dark", 0, 0, 0, 5, 50, 5);
        Vec3 l = p.last == null ? Vec3.ZERO : p.last; double[] v = {l.x, l.y, l.z};
        for (int i = 0; i < 3; i++) {
            x.in(0, 33.5 - i * 16, 0).ry(v[i] * 1.5708); boolean ok = (n >> 2 * i & 3) == 0;
            x.box("purp", 0, 0, 0, 15, 13, 15); x.box(ok ? "gold" : "iron", 0, -.4, 0, 16, 1.6, 16); x.box(ok ? "gold" : "iron", 0, 11.8, 0, 16, 1.6, 16);
            for (int j = 0; j < 4; j++) { x.in(0, 6.5, 0).ry(j * 1.5708); x.in(0, 0, 7.8); if (j == 0) { for (int e = 0; e < 2; e++) { x.in(0, 0, 0).rz(e * .785); x.box(lit("#ffd84a"), 0, -4, 0, 2.4, 8, .8); x.box(lit("#ffd84a"), 0, -1.2, 0, 8, 2.4, .8); x.out(); } x.box(lit("#ffffff"), 0, -1, .3, 2, 2, .8); } else { Mat c = m("#4a3a78"); if (j == 1) { x.box(c, 0, -3, 0, 6, 1.6, .8); x.box(c, 0, 1, 0, 6, 1.6, .8); } else if (j == 2) { x.box(c, -2, -3, 0, 1.6, 6, .8); x.box(c, 2, -3, 0, 1.6, 6, .8); } else { x.box(c, 0, -3, 0, 1.6, 6, .8); x.box(c, 0, -3, 0, 6, 1.6, .8); } } x.out(); x.out(); }
            x.out();
        }
        for (int e = -1; e <= 1; e += 2) { x.box("gold", 9 * e, 0, 10.4, 1.8, 50, 1.8); x.box("gold", 9 * e, 49, 5, 1.8, 1.8, 12); } x.in(0, 52 + x.sn(4, 1), 11); for (int i = 0; i < 4; i++) x.box(lit("#ffd84a"), 0, i * 1.8, 0, 1.8 + i * 2.2, 1.8, 1.6); x.out();
        for (int i = 0; i < (x.far ? 30 : 70); i++) { double sw = Math.sin(x.t * 1.1 + i * .08) * i * .06; x.in(sw, 58 + i * 11, 0).ry(i % 2 * 1.5708); for (int e = -1; e <= 1; e += 2) x.box("iron", 3 * e, 0, 0, 1.8, 11, 1.8); for (int g = 0; g < 2; g++) x.box("iron", 0, g * 11, 0, 7.6, 1.8, 1.8); x.out(); }
        x.out(); x.glow(GLOW, 0, 24, 0, 120, .5 * k);
    }

    @Override
    void worn(Prop p, Body b, float pt) { if (p.now.kind() == BURDEN && p.now.n() > 0) { Pix x = b.torso(); x.in(0, 2, 9.4).size(.6); cube(x, p.now.n(), 1); x.out(); x.out(); } }
    @Override void pose(Prop p, PlayerModel<?> m, float pt) { if (p.now.kind() == BURDEN && p.now.n() > 0) { m.rightArm.xRot = m.leftArm.xRot = -1.15f; m.rightArm.yRot = -.1f; m.leftArm.yRot = .1f; } }
}
