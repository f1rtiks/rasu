package ua.rasy.client.scene;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import ua.rasy.client.scene.Kit.Look2;
import ua.rasy.client.scene.Props.Prop;

import static ua.rasy.Look.*;
import static ua.rasy.client.scene.Pix.*;

/** Сцени Чугайстра: слід сестри, дзвін на плечах, танець у колі, пояси гори. */
final class Chuhaister extends Act {
    private static final Look2 DANCER = new Look2("#8a5a34", "#c98a3a", "#6a4020", "#8a5a34", "#fff2c0");
    private static final String[] MASK = {"red", "gold", "verd", "wool"};
    /** Маятник дзвона: кут, швидкість і напрям гравця такт тому. */
    private static double swing, was, speed, facing;

    @Override int lasts(int k) { return switch (k) { case STOMPED -> 30; case DONG -> 30; case BEAT -> 12; case ROCK -> 46; default -> 0; }; }

    @Override
    void cue(Prop p) {
        switch (p.now.kind()) {
            case STOMPED -> { Edge.shake(.5); Kit.sound(p.now.at(), SoundEvents.WARDEN_HEARTBEAT, 2, .5); }
            case DONG -> { speed += .5; Kit.sound(p.now.at(), SoundEvents.BELL_BLOCK, .6 + p.now.a() * 1.4, .8); if (p.now.a() > .6) Edge.glow(0xffe07a, .6); }
            case BEAT -> { if (p.now.n() > 0) Edge.shake(.18); else Edge.glow(0xb02020, .7); }
            case ROCK -> Kit.sound(p.now.at(), SoundEvents.GRAVEL_FALL, 1.4, .6);
            default -> { }
        }
    }

    @Override
    void tick(Prop p) {
        var me = Minecraft.getInstance().player;
        if (p.now.kind() == BELL && p.entity() instanceof net.minecraft.world.entity.LivingEntity e && p.mine()) {
            was = swing;
            double turn = Mth.wrapDegrees(e.yBodyRot - facing);
            facing = e.yBodyRot;
            speed += -swing * .12 + turn * .004 + (e.onGround() ? 0 : .02);
            speed *= .96;
            swing = Mth.clamp(swing + speed, -.9, .9);
        }
        if (p.now.kind() != BELT || !p.mine() || me == null) return;
        switch (p.now.n()) {
            case 2 -> Edge.glow(0xdff2ff, .25 + .6 * p.a);
            case 3 -> { Edge.glow(0xffffff, p.a > .1 ? .55 + Math.sin(p.age * .15) * .35 : .15); if (p.a > .1) { Edge.hush(3); if (p.age % 26 == 0) Kit.sound(me.position(), SoundEvents.WARDEN_HEARTBEAT, 5, 1); } }
            default -> { }
        }
    }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double s = p.s(pt);
        switch (p.now.kind()) {
            case TRACK -> track(p, x, pt);
            case DANCE -> dance(p, x, pt);
            case BELT -> { if (p.mine()) belt(p, x, pt); }
            case DONG -> { double r = 160 * p.now.a() * ez(s / 1.4) + 10; Kit.ring(x, lit("#ffe07a").fade(1 - cl(s / 1.5)), r, 44, 5, 1); }
            case STOMPED -> { double q = cl(s / 1.3); Kit.ring(x, m("moss").fade(1), 20 + 60 * q, 30, 6 * (1 - q), Math.sin(q * 3.14) * 14); x.glow("#d8ff7a", 0, 6, 0, 160 * q, 1 - q); }
            case BEAT -> { double q = cl(s / .55); if (p.now.n() > 0) { Kit.ring(x, lit("#ffe07a").fade(1 - q), 12 + 24 * q, 20, 5, .5); x.glow("#ffb43a", 0, 4, 0, 90, 1 - q); } else Kit.burst(x, "#6a4a3a", 14, 26, q, 4, 3); }
            case ROCK -> rock(x, s);
            default -> { }
        }
    }

    // ── I. слід сестри ─────────────────────────────────────────────────────

    /** Стопа три на п'ять блоків з пальцями; від тупоту по ній біжать світні тріщини, росте квітка, а земля хвилею показує, куди далі. */
    private static void track(Prop p, Pix x, float pt) {
        double k = p.shown(pt), on = p.a(pt), y = Kit.ground(p.now.at(), 0, 0);
        x.in(0, (Double.isNaN(y) ? 0 : y) + .3, 0).ry(-Math.toRadians(p.yaw(pt)));
        double[][] foot = {{0, -34, 20, 16}, {0, -18, 26, 18}, {1, 0, 30, 20}, {2, 18, 34, 18}, {-13, 33, 11, 12}, {-1, 37, 9, 12}, {9, 36, 8, 11}, {17, 32, 7, 10}};
        for (double[] f : foot) { x.box("moss", f[0], 0, f[1], f[2] * k, .8, f[3] * k); x.box(m("#2f3d1c"), f[0], .75, f[1], (f[2] - 5) * k, .25, (f[3] - 5) * k); }
        for (int i = 0; i < 12; i++) {
            double q = cl(on * 2 - i * .08);
            if (q > 0) { x.in((rnd(i, 1) - .5) * 22, 1, (rnd(i, 2) - .5) * 60).ry(rnd(i, 3) * 3); x.box(lit("#d8ff7a").fade(.7 + x.sn(3, .3, i)), 0, 0, 0, 12 * q, .5, 1.6); x.out(); }
        }
        if (on > .3) {                                              // квітка сестри
            double g = ez((on - .3) / .7);
            x.in(0, 0, 0).size(Math.max(.01, g)); x.box("#5a8a30", 0, 0, 0, 2, 16, 2);
            for (int i = 0; i < 6; i++) { x.in(0, 15, 0).ry(i * 1.047 + x.t * .2).rx(.35 + x.sn(1.5, .1, i)); x.box(lit("#ff9ad0"), 0, 0, 5, 4, 1.4, 7); x.out(); }
            x.box(lit("#ffe07a"), 0, 15, 0, 4, 3, 4); x.out();
            x.glow("#ff9ad0", 0, 20, 0, 60, .6 * g);
        } else x.glow("#a8d860", 0, 4, 0, 90, .25 + x.sn(1.6, .15));
        for (int i = 0; i < 14; i++) { double q = x.loop(i, .25); x.spark("#d8ff9a", (rnd(i, 1) - .5) * 40, q * 40, (rnd(i, 2) - .5) * 80, 2 * (1 - q)); }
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

    // ── II. дзвін ──────────────────────────────────────────────────────────

    @Override
    void worn(Prop p, Body b, float pt) {
        if (p.now.kind() == BELL) {
            double k = p.shown(pt), a = p.mine() ? Mth.lerp(pt, was, swing) : Math.sin(b.swing * .66) * .12;
            Pix x = b.torso();
            x.in(0, 11, -4).size(Math.max(.01, k)); x.box("log", 0, 0, 0, 34, 3, 3);
            x.in(0, 0, -7).rz(a);
            x.box("iron", 0, -2, 0, 2, 3, 2); x.box("gold", 0, -5, 0, 7, 3, 7); x.box("gold", 0, -14, 0, 12, 9, 12); x.box("gold", 0, -17, 0, 15, 3, 15); x.box("dark", 0, -9, 0, 12.4, 1.4, 12.4);
            x.in(0, -5, 0).rz(a * 1.4); x.box("dark", 0, -14, 0, 2.4, 9, 2.4); x.box("iron", 0, -16, 0, 4, 3, 4); x.out();
            x.out(); x.out(); x.out();
        } else if (p.now.kind() == BELT) {                          // камінь сестри: чим вище, тим ширше розплющені очі
            int zone = p.now.n();
            Pix x = b.torso();
            x.in(0, -2, -8).size(Math.max(.01, p.shown(pt)));
            x.box("cobble", 0, 0, 0, 15, 15, 10); x.box("moss", 0, 14.6, 0, 12, 1, 8);
            double open = new double[]{.2, .45, .7, 1}[Math.min(3, zone)] * (Math.sin(x.t * 1.3) > .97 ? .1 : 1);
            for (int e = -1; e <= 1; e += 2) x.box(lit("#d8ff7a"), 3.4 * e, 8, -5.2, 3, 2.6 * open, .6);
            x.box("#3a3a3c", 0, 4, -5.2, 6, 1.2 + open, .6);
            x.glow("#d8ff7a", 0, 9, -8, 26, .3 * open);
            for (int e = -1; e <= 1; e += 2) x.box("#6a4a2a", 3 * e, 2, 9.8, 1.4, 11, .5);
            x.out(); x.out();
        }
    }

    @Override
    void pose(Prop p, PlayerModel<?> m, float pt) {
        if (p.now.kind() == BELL) {
            float k = (float) p.shown(pt);
            m.leftArm.xRot += (-2.4f - m.leftArm.xRot) * k; m.rightArm.xRot += (-2.4f - m.rightArm.xRot) * k; m.leftArm.zRot -= .45f * k; m.rightArm.zRot += .45f * k;
        } else if (p.now.kind() == BELT) {
            m.leftArm.xRot -= .7f; m.rightArm.xRot -= .7f;
            if (p.now.n() == 2 && p.a > .3) m.leftArm.xRot = -1.8f;   // затуляється від вітру
        }
    }

    // ── III. танець ────────────────────────────────────────────────────────

    /** Кільця стискаються до середини кола; удар барабана тоді, коли кільце торкнулося ніг. */
    private static void dance(Prop p, Pix x, float pt) {
        int no = p.now.n() & 15, period = p.now.n() >> 4;
        double k = p.shown(pt), beat = (p.age + pt) / period + .5, u = beat - Math.floor(beat), hop = Math.max(0, Math.sin((u + .15) * 6.283));
        for (int n = 0; n < 2; n++) {
            double v = (u + n) / 2, r = 14 + (1 - v) * 74;
            Kit.ring(x, lit(v > .93 ? "#ffffff" : "#ffb43a").fade(k * (.3 + .7 * v)), r, 30, 4, .6);
        }
        double part = p.a(pt) * 16;
        for (int i = 0; i < 16; i++) { double a = i / 16.0 * 6.283; x.in(Math.cos(a) * 30, .2, Math.sin(a) * 30).ry(-a); x.box(i < part ? lit(i % 2 == 0 ? "#ff8a2a" : "#ffe07a") : m("#8a7a4a"), 0, 0, 0, 6, .8 * k, 10); x.out(); }
        for (int i = 0; i < 6; i++) {                               // плем'я танцює трохи раніше й підказує
            double a = i / 6.0 * 6.283 + .3, r = 84;
            x.in(Math.cos(a) * r, hop * (6 + no * 2), Math.sin(a) * r).ry(Math.atan2(-Math.cos(a), -Math.sin(a))).size(Math.max(.01, k));
            Kit.man(x, DANCER, x.t * 9 + i, hop * .5, -2.3 + x.sn(8, .4, i), .2, 0);
            x.in(0, 24, 5); x.box(MASK[i % 4], 0, -2, 0, 12, 15, 2); for (int e = -1; e <= 1; e += 2) { x.box("#1a1008", 3 * e, 4, 1.1, 2.4, 3, .5); x.box(MASK[(i + 1) % 4], 4 * e, 13, 0, 2, 6 + hop * 2, 1.4); } x.box("#1a1008", 0, 0, 1.1, 5, 1.6, .5); x.out();
            x.out();
        }
        x.in(0, 0, -120); Kit.camp(x, 0, 0, (1.2 + no * .5) * k * (1 + .15 * hop)); x.out();
        for (int i = 0; i < 24; i++) { double q = x.loop(i, .5); x.spark("#ffb43a", (rnd(i, 1) - .5) * 30, 10 + q * 90, -120 + (rnd(i, 2) - .5) * 30, 2.6 * (1 - q)); }
    }

    // ── V. гора ────────────────────────────────────────────────────────────

    private static void belt(Prop p, Pix x, float pt) {
        double a = p.a(pt), yaw = Math.toRadians(p.now.yaw()), dx = -Math.sin(yaw), dz = Math.cos(yaw);
        if (p.now.n() == 0) for (int i = 0; i < 30; i++) { double q = x.loop(i, .12); x.spark(i % 3 == 0 ? "#d8e86a" : "#5d8a34", (rnd(i, 1) - .5) * 200, 90 - q * 90, (rnd(i, 2) - .5) * 200 + x.sn(1, 10, i), 2.4); }
        if (p.now.n() == 2) for (int i = 0; i < 40 + 130 * a; i++) {     // вітер видно смугами снігу
            double q = x.loop(i, .5 + a), along = (q - .5) * 260, across = (rnd(i, 1) - .5) * 200, y = rnd(i, 2) * 80 + Math.sin(q * 9 + i) * 4;
            Vec3 at = new Vec3(dx * along - dz * across, y, dz * along + dx * across);
            if (i % 5 == 0 && a > .2) x.line(lit("#f4faff").fade(.5 * a), at, at.add(dx * 26, 0, dz * 26), .8); else x.spark("#f4faff", at.x, at.y, at.z, 2.6);
        }
        if (p.now.n() == 3) for (int i = 0; i < 40; i++) { double q = x.loop(i, .06); x.spark("#e8f6ff", (rnd(i, 1) - .5) * 200, 110 - q * 110, (rnd(i, 2) - .5) * 200, 1.8); }
    }

    /** Пил, тінь на землі, а тоді брила. */
    private static void rock(Pix x, double s) {
        double fall = cl(s / 1.25), y = 224 * (1 - fall * fall), roll = Math.max(0, s - 1.25);
        x.box(m("#000000").fade(.5 * fall * cl(3 - s * 1.6)), 0, .4, 0, 30 * fall, .4, 30 * fall);
        for (int i = 0; i < 20; i++) { double q = x.loop(i, 1.4); x.spark("#b8ada0", (rnd(i, 1) - .5) * 24, 200 * (1 - q), (rnd(i, 2) - .5) * 24, 3 * cl(1.4 - s)); }
        x.in(roll * 60, y + 11 + Math.abs(Math.sin(roll * 9)) * 6, 0).rz(-roll * 6 - s * 2).size(cl(5 - s * 2.3));
        x.box("cobble", 0, -11, 0, 22, 22, 22); x.box("stone", 0, -8, 0, 16, 16, 25); x.box("stone", 0, -8, 0, 25, 16, 16);
        x.out();
        if (s > 1.25) Kit.burst(x, "#9a9288", 40, 60, cl((s - 1.25) / .9), 4, 5);
    }
}
