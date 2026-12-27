package ua.rasy.client.scene;

import java.util.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Creeper;

/**
 * Рухи намальованих істот. Кожна має свою вдачу: ходу, удар і звички, коли стоїть. Ступні стають на землю самі:
 * коліна й лікті рахуються від точки, де має бути нога, тож тіло вільно присідає й хитається.
 */
final class Moves {
    // ── поза ───────────────────────────────────────────────────────────────

    /** Нахил, зсув і розтяг частин; усе додається. */
    static final class Pose {
        private final Map<String, double[]> all = new HashMap<>();
        double[] of(String n) { return all.computeIfAbsent(n, k -> new double[]{0, 0, 0, 0, 0, 0, 1, 1, 1}); }
        double[] get(String n) { return all.get(n); }
        Pose r(String n, double x, double y, double z) { double[] a = of(n); a[0] += x; a[1] += y; a[2] += z; return this; }
        Pose t(String n, double x, double y, double z) { double[] a = of(n); a[3] += x; a[4] += y; a[5] += z; return this; }
        Pose s(String n, double x, double y, double z) { double[] a = of(n); a[6] *= x; a[7] *= y; a[8] *= z; return this; }
        /** Веде кут частини до цього значення з вагою k. */
        Pose to(String n, double k, double x, double y, double z) { double[] a = of(n); a[0] += (x - a[0]) * k; a[1] += (y - a[1]) * k; a[2] += (z - a[2]) * k; return this; }
    }

    // ── пам'ять руху ───────────────────────────────────────────────────────

    /** Пружина: наздоганяє ціль і трохи проскакує. */
    private static final class Spring {
        double x, v; final double k, c;
        Spring(double k, double c) { this.k = k; this.c = c; }
        void step(double to, double dt) { v += ((to - x) * k - v * c) * dt; x += v * dt; }
    }

    /** Що істота пам'ятає між кадрами. */
    static final class State {
        final int id; double t, dt, last = -1, walk, go, angry, air, swung = 9, hurt = 9, yaw, pitch, dead, swell, body, vy; int hits, move; double s; boolean was, sore;
        final Spring drag = new Spring(90, 9), side = new Spring(80, 7), up = new Spring(150, 8), lean = new Spring(60, 11), jolt = new Spring(130, 9);
        State(int id) { this.id = id; }

        void see(LivingEntity m, float pt, double now) {
            dt = last < 0 ? 0 : Mth.clamp(now - last, 0, .1); last = now; t = now + id * .73;
            double b = Mth.rotLerp(pt, m.yBodyRotO, m.yBodyRot), turn = dt > 0 ? Mth.clamp(Mth.wrapDegrees(b - body) / dt, -400, 400) : 0;
            body = b;
            walk = m.walkAnimation.position(pt) * .6662;
            double want = Math.min(1, m.walkAnimation.speed(pt));
            go += (want - go) * Math.min(1, dt * 14);
            angry += ((m instanceof Mob q && q.isAggressive() ? 1 : 0) - angry) * Math.min(1, dt * 7);
            air += ((m.onGround() || m.isPassenger() || m.isNoGravity() ? 0 : 1) - air) * Math.min(1, dt * 12);
            vy = m.getDeltaMovement().y;
            boolean swing = m.swinging && m.swingTime < 3;
            if (swing && !was && swung > .3) { swung = 0; hits++; }
            was = swing; swung += dt;
            boolean s = m.hurtTime > 6; if (s && !sore) { hurt = 0; jolt.v += 9; } sore = s; hurt += dt;
            yaw = Math.toRadians(-Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(pt, m.yHeadRotO, m.yHeadRot) - b), -65, 65)); pitch = Math.toRadians(m.getViewXRot(pt));
            dead = m.deathTime > 0 ? Math.min(1, (m.deathTime + pt) / 18) : 0;
            swell = m instanceof Creeper c ? c.getSwelling(pt) : 0;
            for (int i = 0; i < 3; i++) { double d = dt / 3; drag.step(go, d); side.step(turn * .0035, d); up.step(Mth.clamp(-vy * 2 + Math.sin(walk * 2) * .16 * go, -1, 1), d); lean.step(turn * .0016 * (.3 + go), d); jolt.step(0, d); }
        }

        /** Поступ звички i з n, коли істота спокійно стоїть, інакше -1. Звичка триває d секунд, раз на every. */
        double habit(int i, int n, double every, double d) {
            double at = t / every; int k = (int) Math.floor(at);
            if (go > .25 || angry > .4 || dead > 0 || Pix.rnd(k, id % 97) > .93 || (int) (Pix.rnd(k, id % 89 + 7) * n) != i) return -1;
            double u = (at - k) * every / (d * .8); return u < 1 ? u : -1;
        }
        double calm() { return (1 - go) * (1 - angry) * (dead > 0 ? 0 : 1); }
        /** Кліпає раз на кілька секунд, часом двічі поспіль; з болю мружиться. */
        boolean blink() { double q = t * .29 % 1; return dead > .3 || hurt < .3 || q < .035 || Pix.rnd((int) (t * .29), 5) > .6 && q > .07 && q < .1; }
    }

    // ── помічники ──────────────────────────────────────────────────────────

    private static double sin(double a) { return Math.sin(a); }
    private static double cl(double v) { return Mth.clamp(v, 0, 1); }
    /** Значення між ключами: час, значення, час, значення… із м'яким ходом. */
    static double key(double u, double... k) {
        if (u <= k[0]) return k[1];
        for (int i = 2; i < k.length; i += 2) if (u <= k[i]) { double q = (u - k[i - 2]) / (k[i] - k[i - 2]); q = q * q * (3 - 2 * q); return k[i - 1] + (k[i + 1] - k[i - 1]) * q; }
        return k[k.length - 1];
    }
    /** Плавно входить і виходить. */
    private static double bell(double u) { return u < 0 ? 0 : key(u, 0, 0, .18, 1, .8, 1, 1, 0); }

    /** Нога з коліном: таз на висоті hip, ступня на fz уперед і fy над землею; a і b — довжини. */
    private static void leg(Pose p, String thigh, String shin, double a, double b, double hip, double fz, double fy) {
        double h = hip - fy, d = Math.min(a + b - .02, Math.hypot(fz, h)), dir = Math.atan2(fz, h);
        double up = Math.acos(Mth.clamp((a * a + d * d - b * b) / (2 * a * d), -1, 1)), bend = Math.PI - Math.acos(Mth.clamp((a * a + b * b - d * d) / (2 * a * b), -1, 1));
        p.r(thigh, -(dir + up), 0, 0).r(shin, bend, 0, 0);
    }

    /** Крок двох ніг. stride — розмах, lift — як високо, drop — присід, wide — розставлені. Повертає, наскільки таз піднявся. */
    private static double stride(Pose p, State o, double len, double stride, double lift, double drop, double wide) {
        double bob = Math.abs(sin(o.walk + .3)) * .1 * len * .5 * o.go * (lift / 3) - drop, half = len / 2;
        for (int e = -1; e <= 1; e += 2) {
            String s = e < 0 ? "r" : "l"; double f = o.walk + (e < 0 ? 0 : Math.PI);
            p.t("leg_" + s, 0, bob, 0).r("leg_" + s, 0, 0, wide * e);
            double fz = Math.cos(f) * stride * o.go + (e < 0 ? .7 : -.7) * (1 - o.go), fy = Math.max(0, -sin(f)) * lift * o.go;
            if (o.air > .05) { fz += (e < 0 ? 3 : -2) * o.air; fy += (e < 0 ? 3.5 : 1.5) * o.air; }
            leg(p, "leg_" + s, "shin_" + s, half, half, len + bob, fz, fy);
        }
        p.t("body", 0, bob, 0);
        return bob;
    }

    /** Те, що є в кожного: голова тримає погляд, тіло дихає, хилиться в поворот і здригається від удару. */
    private static void common(Pose p, State o, double heavy) {
        p.r("body", o.jolt.x * -.5 / heavy, 0, -o.lean.x * 1.2).r("head", o.pitch * .85 + o.jolt.x * .7, o.yaw * .8, o.lean.x * .7 + o.yaw * .08).r("body", 0, o.yaw * .16 * (1 - o.go * .5), 0);
        p.r("body", o.air * Mth.clamp(o.vy * .5, -.3, .3), 0, 0);
    }

    /** Швидкий погляд кудись: очі перескакують, тоді на мить завмирають. */
    private static double glance(State o, double every, int salt) {
        double at = o.t / every; int k = (int) Math.floor(at); double u = Pix.ez(cl((at - k) * every / .22));
        double a = look(k - 1, o.id, salt), b = look(k, o.id, salt); return a + (b - a) * u;
    }
    private static double look(int k, int id, int salt) { double v = Pix.rnd(k, id % 83 + salt) * 2 - 1; return Math.abs(v) < .25 ? 0 : v; }

    /** Живе й на місці: переносить вагу з ноги на ногу, дихає всім тілом, кидає погляди, переступає. len — довжина ноги, k — жвавість. */
    private static void alive(Pose p, State o, double len, double k) {
        double c = 1 - o.go, rest = o.calm(), tempo = o.t * (1.15 + .9 * o.angry) * k; if (c < .02 || o.dead > 0) return;
        double side = Math.tanh(2.4 * sin(tempo)), x = side * len * .1 * c, dip = (1 - Math.abs(side)) * len * .03 * c, br = sin(o.t * 2.1 * k + 1);
        // таз їде вбік, ступні лишаються на місці
        for (int e = -1; e <= 1; e += 2) { String l = e < 0 ? "r" : "l"; p.t("leg_" + l, x, 0, 0).r("leg_" + l, 0, 0, -Math.asin(Mth.clamp(x / len, -.4, .4))); }
        p.t("body", x, -dip + br * len * .018 * c, 0).r("body", br * .03 * c, side * .1 * c + glance(o, 1.7, 3) * .12 * rest, -side * .075 * c).s("body", 1 + br * .012 * c, 1, 1 + br * .03 * c);
        p.r("head", glance(o, 1.3, 11) * .16 * rest - br * .025 * c, glance(o, 1.7, 3) * .5 * rest - side * .08 * c, side * .1 * c + glance(o, 2.3, 23) * .13 * rest);
        // руки гойдаються слідом за тілом
        double lag = Math.tanh(2.4 * sin(tempo - .5)), sw = sin(tempo * 2 - .4);
        p.r("arm_r", sw * .09 * c, 0, lag * .06 * c - Math.max(0, br) * .05 * c).r("arm_l", -sw * .13 * c, 0, lag * .06 * c + Math.max(0, br) * .05 * c).r("fore_r", -br * .06 * c, 0, 0).r("fore_l", -.05 * c - sw * .1 * c, 0, 0);
        // підніме ступню й поставить назад
        double at = tempo / Math.PI, u = (at - Math.floor(at)) * 1.0; int n = (int) Math.floor(at); double up = Pix.rnd(n, o.id % 71) > .45 ? key(u, .3, 0, .4, 1, .5, 0) * c : 0; String l = side > 0 ? "r" : "l";
        p.r("leg_" + l, -.55 * up, 0, 0).r("shin_" + l, .8 * up, 0, 0);
    }

    /** Тканина, вуха, торби: летять назад у бігу, хиляться в поворот, підскакують. */
    private static void cloth(Pose p, State o) {
        double wind = o.t * 1.5, d = o.drag.x * .5 + o.jolt.x * .6, s = Mth.clamp(o.side.x, -.7, .7), u = o.up.x;
        p.r("sway_back", d + .06 + sin(wind) * .04 + u * .3, 0, -s * .6 + sin(o.walk) * .08 * o.go).r("sway_backk", d * 1.1 + sin(wind + 1) * .05 + u * .3, 0, -s * .5);
        p.r("sway_r", d * .8 - sin(o.walk) * .22 * o.go, 0, -s * .5 + sin(wind + 2) * .03 - o.go * .08).r("sway_l", d * .8 + sin(o.walk) * .22 * o.go, 0, -s * .5 + sin(wind + 3) * .03 + o.go * .08);
        p.r("sway_poncho", d * .55 + sin(wind + .6) * .04 - sin(o.walk) * .1 * o.go, 0, Math.max(-.12, -s * .6 + o.go * .12 + u * .3));
        p.r("sway_mask", -d * .1 + Math.min(0, -u * .3) + sin(wind * 1.4) * .04 - Math.abs(s) * .2, 0, s * .3).r("sway_knot", d * 1.3 + u * .6 + sin(wind * 1.3) * .08, s * .6, -s * .8);
        p.r("sway_front", -d * .3 - Math.abs(sin(o.walk)) * .35 * o.go - Math.abs(u) * .2, 0, -s * .3).r("sway_vine", -d * .5 + sin(wind) * .06 - Math.abs(u) * .25, 0, -s * .5 + sin(wind * .8) * .05);
        p.r("sway_sack", d * .3 + u * .35, s * .35, -s * .5 - sin(o.walk) * .09 * o.go).t("sway_sack", 0, u * .9, 0).r("sway_moss", d * .5 + sin(wind) * .06 + u * .3, 0, -s * .5).r("sway_leaf", d * .4 + sin(wind * 1.7) * .1, 0, sin(wind) * .08 - s * .4);
        p.r("sway_flame", -d * .9 + sin(o.t * 9) * .07, 0, s * .8 + sin(o.t * 7) * .09).s("sway_flame", 1, 1 + sin(o.t * 13) * .12 + sin(o.t * 21) * .06, 1).r("sway_fuse", -d * .5 + sin(o.t * 9) * .05, 0, s * .6 + sin(o.t * 6) * .05);
        p.r("lamp", d * -.7 + sin(o.walk * 2) * .25 * o.go + sin(o.t * 1.7) * .06, 0, s * .9 + sin(o.t * 1.2) * .05).r("feather", d * .4 + u * .3 + sin(wind * 2) * .04, 0, s * .4).r("hat", u * -.05 - d * .04, 0, s * -.12);
    }

    /** Падіння: коліна підгинаються, тоді тіло валиться вперед чи назад. */
    private static void fall(Pose p, State o, double knees) {
        if (o.dead <= 0) return;
        double a = Pix.ez(o.dead * 2.2), b = cl((o.dead - .32) / .5), way = o.id % 2 == 0 ? 1 : -1; b *= b;
        p.t("root", 0, -knees * a, 0).r("leg_r", -.5 * a, 0, 0).r("leg_l", -.2 * a, 0, 0).r("shin_r", 1.5 * a * (1 - b * .5), 0, 0).r("shin_l", 1.1 * a * (1 - b * .5), 0, 0);
        p.r("root", 1.45 * b * way, .25 * b, .1 * b).t("root", 0, knees * b * .9 + 2 * b, 0).r("head", .5 * a - .5 * b * way, 0, .3 * a).r("arm_r", .3 * a - 1.2 * b, 0, -.5 * b).r("arm_l", .2 * a - .9 * b, 0, .6 * b).r("fore_r", -.4 * a, 0, 0).r("fore_l", -.6 * a, 0, 0);
    }

    static Pose of(String name, State o) {
        Pose p = new Pose();
        switch (name) { case "hunter" -> hunter(p, o); case "bandit" -> bandit(p, o); case "rotwood" -> rotwood(p, o); case "moss_spider" -> spider(p, o); case "keg" -> keg(p, o); case "zlyden" -> zlyden(p, o); case "ancestor" -> ancestor(p, o); case "bloodbeast" -> beast(p, o); case "crypt_guard" -> guard(p, o); default -> { stride(p, o, 12, 6, 3, 0, 0); common(p, o, 1); fall(p, o, 5); } }
        cloth(p, o);
        return p;
    }

    // ── мисливець: крадеться, арбалет напоготові ───────────────────────────

    private static void hunter(Pose p, State o) {
        double g = o.go, a = o.angry, w = o.walk, br = sin(o.t * 1.5), ready = Math.max(a, g * .55);
        stride(p, o, 12, 6.6, 3.2, .5 + g * 1.1 + a * 1.2, .05);
        common(p, o, 1); alive(p, o, 12, 1);
        p.r("body", .06 + g * .24 + a * .14 + br * .014, sin(w) * .17 * g - a * .3, sin(w) * .05 * g).t("body", sin(o.t * .6) * .3 * (1 - g), br * .08, 0).r("head", -.05 - g * .2 - a * .1, -sin(w) * .14 * g + a * .3, 0);
        // арбалет: у спокої внизу, у русі впоперек тіла, у бою — біля щоки, ліва рука тримає ложе
        p.r("arm_r", .05 - .75 * ready * (1 - a) - 1.42 * a + br * .02 - sin(w) * .12 * g, .28 * a - .1 * ready, -.06 - .05 * br).r("fore_r", -.22 - .85 * ready * (1 - a) - .12 * a, 0, .35 * ready * (1 - a));
        p.r("arm_l", .06 - .8 * ready - .52 * a + sin(w) * .3 * g * (1 - ready), -.75 * ready, .06 + .05 * br).r("fore_l", -.28 - .75 * ready + .25 * a, 0, 0);
        double aim = a * (1 - bell(cl(o.swung / .7)));
        p.r("body", 0, sin(o.t * 1.1) * .05 * aim, 0).r("arm_r", sin(o.t * 2.3) * .03 * aim, 0, 0);
        // постріл або удар прикладом
        if (o.swung < .75) {
            double u = o.swung / .75;
            if (o.hits % 2 == 0) { double k = key(u, 0, 0, .08, 1, .3, .35, 1, 0); p.r("arm_r", -.55 * k, 0, 0).r("body", -.28 * k, -.2 * k, 0).r("head", .15 * k, 0, 0).r("arm_l", -.3 * k, 0, .2 * k).t("body", 0, 0, -1.4 * k); }
            else { double k = key(u, 0, -.5, .14, 1, .45, .7, 1, 0); p.r("body", .3 * k, .75 * k, 0).r("arm_r", -.3 * k, .7 * k, 0).r("fore_r", .5 * k, 0, 0).t("body", 0, 0, 2 * k).r("head", -.2 * k, -.5 * k, 0); }
        }
        // звички
        double u = o.habit(0, 4, 4.4, 3.4), k = bell(u);                                        // прикладає долоню до крис і вдивляється вдалину
        if (u >= 0) p.to("arm_l", k, -2.25, -.55, .25).to("fore_l", k, -1.15, 0, 0).r("head", -.1 * k, key(u, .2, 0, .42, .55, .58, .55, .8, -.5, 1, 0), 0).r("body", -.05 * k, key(u, .2, 0, .45, .25, .8, -.2, 1, 0), 0);
        u = o.habit(1, 4, 4.4, 3); k = bell(u);                                                  // перевіряє тятиву
        if (u >= 0) p.to("arm_r", k, -.85, -.3, 0).to("fore_r", k, -1.0, 0, .3).to("arm_l", k, -1.05 + sin(u * 26) * .1, -.65, 0).to("fore_l", k, -1.0 + sin(u * 26) * .22, 0, 0).r("head", .5 * k, .12 * k, 0);
        u = o.habit(2, 4, 4.4, 2.6); k = bell(u);                                                // тягне носом повітря, різко озирається
        if (u >= 0) p.r("head", key(u, 0, 0, .2, -.3, .5, -.25, .56, 0, 1, 0) + sin(u * 40) * .025 * k, key(u, .5, 0, .58, .85, .85, .8, 1, 0), 0).r("body", 0, key(u, .5, 0, .62, .3, .85, .3, 1, 0), 0);
        u = o.habit(3, 4, 4.4, 2.8); k = bell(u);                                                // переступає й розминає плече
        if (u >= 0) p.r("arm_l", sin(u * 6.283) * .8 * k, 0, .5 * k + sin(u * 12.6) * .3 * k).r("fore_l", -.6 * k, 0, 0).r("body", 0, sin(u * 6.283) * .12 * k, .07 * k).r("head", 0, 0, sin(u * 12.6) * .22 * k);
        p.r("wolf", sin(o.walk * 2) * .07 * g + o.up.x * .12, 0, 0);
        fall(p, o, 5.5);
    }

    // ── бандит: іде розвальцем, сокира на плечі ────────────────────────────

    private static void bandit(Pose p, State o) {
        double g = o.go, a = o.angry, w = o.walk, br = sin(o.t * 1.4), s = sin(w), idle = o.calm();
        stride(p, o, 12, 7, 3.6, .4 + a * 1.4, .07);
        common(p, o, 1); alive(p, o, 12, 1.15);
        p.t("body", s * .9 * g + sin(o.t * .7) * .5 * idle, br * .08, 0).r("body", -.05 * (1 - g) + .1 * g + .2 * a + br * .012, s * .3 * g - .35 * a, s * .12 * g + sin(o.t * .7) * .035 * idle).r("head", -.02 - .14 * a, -s * .24 * g + .3 * a, -s * .1 * g);
        // права рука: сокира лежить на плечі, у бою відведена назад
        p.r("arm_r", -.55 * (1 - a) - 2.1 * a + s * .14 * g + br * .02, -.1, -.14 - .35 * a).r("fore_r", -1.75 * (1 - a) - .75 * a + br * .03, 0, 0).r("axe", .25 * (1 - a), 0, 0);
        // ліва: великий палець за пасок, у ході махає широко
        p.r("arm_l", (.28 * (1 - g) - .1) * (1 - a) + s * -.85 * g - .75 * a, -.15 * (1 - g), .24 + .12 * g + .2 * a).r("fore_l", -.75 * (1 - g) * (1 - a) - .55 * g - .9 * a, 0, -.5 * (1 - g) * (1 - a));
        p.r("arm_r", sin(o.t * 3.1) * .07 * a, 0, 0).t("body", sin(o.t * 3.1) * .4 * a, 0, 0);
        if (o.swung < .85) {
            double u = o.swung / .85, k = bell(cl(u * .9 + .1));
            if (o.hits % 3 != 0) { double c = key(u, 0, -.4, .16, 1, .4, 1.12, 1, 0); p.to("arm_r", k, -2.5 + 2.6 * cl(c), .1, -.4 + .9 * cl(c)).to("fore_r", k, -.9 + .75 * cl(c), 0, 0).r("body", .42 * c * k, .85 * c * k, -.1 * c * k).t("body", 0, -1.2 * k * cl(c), 2.4 * k * cl(c)).r("head", -.3 * c * k, -.7 * c * k, 0).r("arm_l", .7 * c * k, 0, .4 * k); }
            else { double c = key(u, 0, -.3, .18, 1, .45, 1.1, 1, 0); p.to("arm_r", k, -1.45, 1.1 - 2.1 * c, 0).to("fore_r", k, -.15, 0, 0).r("body", .1 * k, (-.7 + 1.5 * c) * k, 0).r("axe", 0, 0, 1.3 * k).r("head", 0, (.6 - 1.2 * c) * k, 0).t("body", 0, -.8 * k, 1.6 * k); }
        }
        double u = o.habit(0, 4, 4.2, 2.6), k = bell(u);                                         // підкидає сокиру й ловить
        if (u >= 0) { double f = cl((u - .3) / .34); p.to("arm_r", k, -.75 + key(u, .2, 0, .3, -.35, .42, .1, .64, 0, .7, .22, .8, 0), 0, -.12).to("fore_r", k, -.85, 0, 0).t("axe", 0, sin(f * Math.PI) * 9, sin(f * Math.PI) * 2).r("axe", f * 12.566, 0, 0).r("head", -.35 * sin(f * Math.PI), -.15 * k, 0); }
        u = o.habit(1, 4, 4.2, 2.4); k = bell(u);                                                // торкається крис: вітається
        if (u >= 0) p.to("arm_l", k, -2.3, -.7, .2).to("fore_l", k, -1.35, 0, 0).r("head", key(u, .25, 0, .45, .38, .62, .38, .8, 0), 0, .1 * k).r("hat", key(u, .25, 0, .45, .22, .62, .22, .8, 0), 0, 0).r("body", .08 * k, 0, 0);
        u = o.habit(2, 4, 4.2, 3); k = bell(u);                                                  // чухає потилицю
        if (u >= 0) p.to("arm_l", k, -2.7, -.2, .75).to("fore_l", k, -1.9 + sin(u * 44) * .14, 0, 0).r("head", .2 * k, sin(u * 44) * .03 * k - .1 * k, -.2 * k).r("body", 0, 0, .06 * k);
        u = o.habit(3, 4, 4.2, 3); k = bell(u);                                                  // регоче, аж плечі трясуться
        if (u >= 0) p.r("head", -.42 * k + Math.abs(sin(u * 26)) * .12 * k, 0, 0).r("body", -.12 * k + Math.abs(sin(u * 26)) * .06 * k, 0, 0).t("body", 0, Math.abs(sin(u * 26)) * .4 * k, 0).r("arm_l", -.2 * k, -.3 * k, 0).r("sway_mask", -Math.abs(sin(u * 26)) * .3 * k, 0, 0);
        fall(p, o, 5.5);
    }

    // ── гнилодерев: важкий, спирається на довгу руку ───────────────────────

    private static void rotwood(Pose p, State o) {
        double g = o.go, a = o.angry, w = o.walk * .8, s = sin(w), br = sin(o.t * .9), stomp = Math.pow(Math.max(0, Math.cos(w * 2 + .5)), 3) * g; State q = o;
        double real = o.walk; q.walk = w; stride(p, q, 10, 5, 3.4, .3 + stomp * .8, .06); q.walk = real;
        common(p, o, 2); alive(p, o, 10, .8);
        p.r("body", .1 + .16 * g + .1 * a + br * .025, s * .2 * g, s * .15 * g).t("body", s * 1.1 * g, -stomp * .5 + br * .15, 0).r("head", -.12 - .14 * g - stomp * -.12 + sin(o.t * .9 - .6) * .03, -s * .16 * g, -s * .1 * g).s("body", 1 + br * .008, 1, 1 + br * .02);
        p.r("arm_r", (sin(w + 2.6) * .75 - .15) * g - .1 - .5 * a + br * .03, 0, -.05 - .06 * a).r("fore_r", (-.35 - Math.max(0, Math.cos(w + 2.6)) * .6) * g - .1 - .35 * a, 0, 0).r("hand_r", .2 * g * sin(w + 1.8) + sin(o.t * .9) * .05, 0, 0);
        p.r("arm_l", -s * .6 * g - .25 - .8 * a + br * .04, 0, .12 + .1 * a).r("fore_l", -.5 - .35 * Math.max(0, s) * g - .4 * a + sin(o.t * 1.3) * .08, 0, 0).r("jaw", .1 + .16 * a + Math.max(0, br) * .05, 0, 0);
        if (o.swung < 1.1) {
            double u = o.swung / 1.1;
            if (o.hits % 2 == 1) { double c = key(u, 0, -.45, .15, 1, .5, 1.05, 1, 0), k = bell(cl(u * .9 + .1)); p.to("arm_r", k, -2.9 + 2.2 * cl(c), .1, .05).to("fore_r", k, -.35 + .2 * c, 0, 0).to("arm_l", k, -2.2 + 1.5 * cl(c), 0, .3).r("body", .62 * c * k, 0, 0).t("body", 0, -1.6 * cl(c) * k, 1.5 * cl(c) * k).r("head", -.45 * c * k, 0, 0).r("jaw", .5 * k, 0, 0).t("root", 0, u > .13 && u < .35 ? sin((u - .13) * 60) * .5 * (1 - (u - .13) / .22) : 0, 0); }
            else { double c = key(u, 0, -.4, .2, 1, .5, 1.1, 1, 0), k = bell(cl(u * .9 + .1)); p.to("arm_r", k, -1.15, -.9 + 1.7 * c, -.35).to("fore_r", k, -.25, 0, 0).r("body", .15 * k, .9 * c * k, .12 * c * k).r("head", 0, -.7 * c * k, 0).r("jaw", .35 * k, 0, 0); }
        }
        double u = o.habit(0, 4, 4.8, 3), k = bell(u);                                           // трусить рогами, як олень
        if (u >= 0) p.r("head", .28 * k, sin(u * 34) * .3 * k, sin(u * 34 + 1) * .2 * k).r("antler1", 0, 0, sin(u * 34 - 1) * .08 * k).r("antler-1", 0, 0, sin(u * 34 - 1) * .08 * k).r("body", .1 * k, sin(u * 34 - .8) * .05 * k, 0);
        u = o.habit(1, 4, 4.8, 3.4); k = bell(u);                                                // гупає себе в груди й реве
        if (u >= 0) { double b = Math.abs(sin(u * 22)); p.to("arm_r", k, -1.0 + b * .35, .75, 0).to("fore_r", k, -1.2 - b * .3, 0, 0).r("head", -.42 * k, 0, 0).r("jaw", .55 * k, 0, 0).r("body", -.18 * k + (1 - b) * .04 * k, 0, 0); }
        u = o.habit(2, 4, 4.8, 3.6); k = bell(u);                                                // розглядає малу руку, ворушить пальцями
        if (u >= 0) p.to("arm_l", k, -1.45, -.45, .1).to("fore_l", k, -.85, sin(u * 12) * .5 * k, sin(u * 12) * .3 * k).r("head", .3 * k, .38 * k, sin(u * 6) * .12 * k);
        u = o.habit(3, 4, 4.8, 3.2); k = bell(u);                                                // скрипить і тягнеться вгору
        if (u >= 0) p.to("arm_r", k, -2.6, 0, -.35).to("fore_r", k, -.2, 0, 0).to("arm_l", k, -2.8, 0, .4).to("fore_l", k, -.2, 0, 0).r("body", -.22 * k, 0, sin(u * 12) * .22 * k).r("head", -.3 * k, sin(u * 12 - .6) * .3 * k, 0).r("jaw", .3 * k, 0, 0).t("body", 0, .6 * k, 0);
        p.r("antler1", 0, 0, o.side.x * .1 + sin(o.t * 1.1) * .015).r("antler-1", 0, 0, o.side.x * .1 + sin(o.t * 1.1 + .4) * -.015);
        fall(p, o, 4);
    }

    // ── моховий павук: низько стелиться, ноги перебирають хвилею ───────────

    private static final double[] FAN = {.95, .34, -.3, -.9}, REACH = {13.4, 12.4, 12.4, 14};

    private static void spider(Pose p, State o) {
        double g = o.go, a = o.angry, w = o.walk * 1.7, br = sin(o.t * 1.7), pounce = o.swung < .6 ? key(o.swung / .6, 0, -.5, .2, 1, .5, .6, 1, 0) : 0;
        double low = -1.4 * a + br * .7 + sin(w * 2) * .5 * g - .5 * g + (pounce < 0 ? pounce * 3 : 0), fwd = pounce * 4.5, tilt = -.08 * a - pounce * .22 + sin(w * 2 + 1) * .03 * g;
        double rub = o.habit(0, 4, 4, 3.2), rise = o.habit(1, 4, 4, 3), tap = o.habit(2, 4, 4, 2.6), spin = o.habit(3, 4, 4, 2.4), kr = bell(rub), ks = bell(rise), kt = bell(tap), kp = bell(spin);
        low += ks * 2.6 - kt * 1.2;
        p.t("root", sin(w) * .4 * g + sin(o.t * 1.1) * 1.1 * (1 - g), low, fwd + sin(o.t * .8) * .7 * (1 - g)).r("root", tilt - ks * .1, sin(w) * .06 * g + kp * sin(spin * 12.566) * .3, sin(w) * .05 * g - o.lean.x);
        p.r("head", o.pitch * .6 - tilt + o.jolt.x * .4 - .12 * a - .3 * pounce + kr * .2, o.yaw * .6 + glance(o, 1.1, 5) * .4 * o.calm() - kp * sin(spin * 12.566) * .2, sin(o.t * .8) * .04 + kt * sin(tap * 30) * .06);
        p.r("abdomen", .06 + br * .04 + ks * .5 + .2 * a + pounce * .2 - o.jolt.x * .3, -sin(w) * .12 * g + o.side.x * .3 + ks * sin(rise * 20) * .12, 0).s("abdomen", 1 + br * .03, 1 + br * .05, 1);
        for (int e = -1; e <= 1; e += 2) {
            p.r("fang" + e, sin(o.t * 6 + e) * .06 - .45 * a - .5 * Math.max(0, pounce) + kr * sin(rub * 40 + e) * .3, 0, e * (sin(o.t * 6) * .06 + .25 * a * Math.max(0, sin(o.t * 9))));
            for (int i = 0; i < 4; i++) {
                double f = w + i * 1.75 + (e > 0 ? Math.PI : 0), swing = Math.max(0, -sin(f)) * g, fan = FAN[i] + Math.cos(f) * .3 * g, x = REACH[i] - 3 + (i == 0 || i == 3 ? 0 : .6), y = -9 - low + swing * 4 + (i == 0 ? tilt * 6 : i == 3 ? -tilt * 6 : 0);
                double hold = 0, beat = o.t * 1.6 + i * .37 + e; int turn = (int) Math.floor(beat);                                      // на місці перебирає то однією, то іншою лапою
                if (Pix.rnd(turn, i * 7 + e + 3) > .6) { double h = Math.max(0, sin((beat - turn) * 2.2 * Math.PI)) * (beat - turn < .46 ? 1 : 0) * (1 - g) * (o.dead > 0 ? 0 : 1); y += 3.6 * h; fan += .16 * h; }
                if (i == 0) {
                    if (kr > 0) { fan += .55 * kr; x -= 3.6 * kr; y += (6.5 + sin(rub * 38 + e * 1.6) * 1.6) * kr; }                    // тре передні лапки
                    double raise = Math.max(a * (.55 + .45 * sin(o.t * 5 + e)), Math.max(0, pounce) * 1.3); fan += .3 * raise; y += 15 * raise; x -= 3 * raise;       // погрожує
                    hold = kt * (tap * 9 % 1 < .5 == e > 0 ? 1 : 0); y += 3.4 * hold;                                                     // вистукує по землі
                }
                double L1 = 8, L2 = 9.6, d = Mth.clamp(Math.hypot(x, y), 3, L1 + L2 - .1), dir = Math.atan2(y, x);
                double up = dir + Math.acos(Mth.clamp((L1 * L1 + d * d - L2 * L2) / (2 * L1 * d), -1, 1)), bend = -(Math.PI - Math.acos(Mth.clamp((L1 * L1 + L2 * L2 - d * d) / (2 * L1 * L2), -1, 1)));
                double curl = Pix.ez(o.dead * 1.6);
                up += (1.0 - up) * curl; bend += (-2.5 - bend) * curl;                                                                     // мертвий підгортає ноги
                String s = (e > 0 ? "l" : "r") + i;
                p.r("spider_" + s, 0, -fan * e, up * e).r("tip_" + s, 0, 0, bend * e);
            }
        }
        if (o.dead > 0) { double b = Pix.ez(cl((o.dead - .15) / .5)); p.r("root", 0, 0, 3.05 * b).t("root", 0, sin(b * Math.PI) * 7 - 3 * b, 0); }
    }

    // ── порохова діжка: перевалюється й підстрибує ─────────────────────────

    private static void keg(Pose p, State o) {
        double g = o.go, w = o.walk * 1.15, s = sin(w), hop = Math.abs(sin(w)) * g, land = Math.pow(1 - Math.abs(sin(w)), 4) * g, br = sin(o.t * 2.2), z = o.swell, q = o.jolt.x;
        double jump = o.habit(0, 4, 3.6, 1.5), sneeze = o.habit(1, 4, 3.6, 2.4), look = o.habit(2, 4, 3.6, 3), shake = o.habit(3, 4, 3.6, 1.6), ks = bell(shake);
        double leap = jump < 0 ? 0 : key(jump, 0, 0, .18, -.35, .3, .4, .5, 1, .7, 0, .78, -.3, .9, .08, 1, 0), hopY = Math.max(0, leap) * 7 + hop * 2.6 + o.air * 1.5;
        double sq = 1 + br * .03 * (1 - g) - land * .1 + Math.min(0, leap) * .55 + Math.max(0, leap) * .07 - q * .25 + (sneeze < 0 ? 0 : key(sneeze, 0, 0, .3, .1, .48, .16, .54, -.24, .68, .06, 1, 0)) - z * .1 * sin(o.t * 50);
        p.s("body", (1 + z * .22) / Math.sqrt(sq), sq * (1 + z * .12), (1 + z * .22) / Math.sqrt(sq)).t("root", 0, hopY, 0);
        p.r("body", o.pitch * .3 + .08 * g - q * .6 + (sneeze < 0 ? 0 : key(sneeze, 0, 0, .48, -.24, .55, .3, .75, 0)), o.yaw * .5 + glance(o, 1.5, 9) * .35 * o.calm() + s * .1 * g + (look < 0 ? 0 : key(look, 0, 0, .15, .6, .4, .6, .55, -.6, .8, -.6, 1, 0)), s * .2 * g + Math.tanh(2.4 * sin(o.t * 2)) * .07 * (1 - g) - o.lean.x * 1.4 + sin(o.t * 46) * (.05 * z + .06 * ks));
        String[] n = {"rf", "lf", "rb", "lb"};
        for (int i = 0; i < 4; i++) { double f = w + (i == 0 || i == 3 ? 0 : Math.PI); p.r("leg_" + n[i], -Math.cos(f) * .75 * g - Math.max(0, leap) * .5 * (i < 2 ? -1 : 1) - o.air * .4, 0, 0).t("leg_" + n[i], 0, Math.max(0, sin(f)) * 1.6 * g + Math.min(0, leap) * -.4 - hopY * .12, 0); }
        double pop = Math.max(0, Math.max(land * .5, Math.max(z * (.5 + .5 * sin(o.t * 40)), sneeze < 0 ? 0 : key(sneeze, .5, 0, .55, 1, .7, .1, .8, .3, .95, 0)))) + Math.max(0, o.up.x) * .4 + ks * Math.abs(sin(o.t * 30)) * .3 + (jump < 0 ? 0 : key(jump, .5, 0, .7, .7, .85, 0));
        p.r("lid", -pop * .7, 0, 0).t("hoop11", 0, -land * .7 + o.up.x * .5 + Math.max(0, leap) * .8, 0).t("hoop1", 0, land * .4 - o.up.x * .3, 0).r("hoop11", sin(w + 1) * .04 * g, 0, sin(o.t * 46) * .05 * ks).r("hoop1", 0, 0, sin(w) * .04 * g);
        for (int e = -1; e <= 1; e += 2) p.r("sway_ear" + e, o.drag.x * .3, 0, e * (.1 + Math.max(0, hopY * .1) + o.up.x * .5 + land * .4 + br * .1 + Math.max(0, glance(o, .9, 31 + e)) * .5 * o.calm() + Math.abs(sin(o.t * 30)) * .4 * ks) + o.side.x * .3);
        if (o.swung < .5) { double k = key(o.swung / .5, 0, -.3, .25, 1, 1, 0); p.r("body", .45 * k, 0, 0).t("root", 0, 1.5 * Math.max(0, k), 4 * k); }
        if (o.dead > 0) { double b = Pix.ez(cl(o.dead * 1.4)); p.r("root", 0, 0, 1.5 * b * (o.id % 2 == 0 ? 1 : -1)).t("root", (o.id % 2 == 0 ? -1 : 1) * 3 * b, 6.5 * b, 0).r("lid", -1.7 * b, 0, 0); for (String l : n) p.r("leg_" + l, sin(o.t * 24 + l.hashCode()) * .6 * (1 - o.dead), 0, 0); }
    }

    // ── злидень: дріботить навшпиньки, усього боїться ──────────────────────

    private static void zlyden(Pose p, State o) {
        double g = o.go, a = o.angry, w = o.walk * 1.5, s = sin(w), br = sin(o.t * 2.6), real = o.walk;
        o.walk = w; stride(p, o, 6.5, 4.4, 2.8, .5 + .5 * a, .08); o.walk = real;
        common(p, o, .8); alive(p, o, 6.5, 2);
        p.t("body", 0, Math.abs(Math.cos(w)) * .8 * g + br * .06, 0).r("body", .08 + .22 * g + .1 * a + br * .02, s * .14 * g, s * .06 * g).r("head", -.1 - .24 * g - .08 * a + sin(w * 2) * .05 * g, 0, sin(o.t * 1.1) * .06 * (1 - g)).r("nose", sin(o.t * 8) * .05 + o.up.x * .3, 0, o.side.x * .4).r("jaw", .05 + .28 * a * (.6 + .4 * sin(o.t * 11)), 0, 0);
        // лапки підібгані до грудей, пальці перебирають
        double fidget = sin(o.t * 7) * .1 * (1 - g);
        p.r("arm_r", -.65 - .5 * a + s * .35 * g + fidget, .3, -.12 - .15 * a).r("fore_r", -1.35 + .3 * a - fidget * 1.6, 0, .3).r("arm_l", -.65 - .5 * a - s * .35 * g - fidget, -.3, .12 + .15 * a).r("fore_l", -1.35 + .3 * a + fidget * 1.6, 0, -.3);
        for (int e = -1; e <= 1; e += 2) { double tw = Pix.rnd((int) (o.t * 1.3), 3 + e) > .75 ? Math.max(0, sin(o.t * 1.3 % 1 * Math.PI * 4)) * .4 : 0; p.r("sway_ear" + e, 0, e * (.15 * g + o.drag.x * .55 + .35 * a + o.jolt.x * .6), e * (-.12 * a + tw + o.up.x * .7 + sin(o.t * 1.7) * .05) - o.side.x * .5); }
        if (o.swung < .6) {
            double u = o.swung / .6, c = key(u, 0, -.5, .2, 1, .45, .8, 1, 0), k = bell(cl(u * .9 + .1)); boolean r = o.hits % 2 == 0; String m = r ? "r" : "l"; int e = r ? 1 : -1;
            p.to("arm_" + m, k, -2.3 + 1.5 * c, e * .5 * c, -e * .3).to("fore_" + m, k, -.7 + .6 * c, 0, 0).r("body", .4 * c * k, e * .6 * c * k, 0).t("root", 0, sin(cl(u * 1.6) * Math.PI) * 4, 3 * Math.max(0, c) * k).r("head", -.4 * c * k, -e * .4 * c * k, 0).r("jaw", .5 * k, 0, 0);
        }
        double u = o.habit(0, 5, 3.8, 2.8), k = bell(u);                                         // полохливо озирається на всі боки
        if (u >= 0) { double y = key(u, 0, 0, .1, .9, .32, .9, .42, -.95, .66, -.95, .76, .3, 1, 0); p.r("head", -.15 * k, y, 0).r("body", -.08 * k, y * .3, 0).t("body", 0, -.5 * k, 0); }
        u = o.habit(1, 5, 3.8, 3); k = bell(u);                                                  // нишпорить у торбі за спиною
        if (u >= 0) p.to("arm_r", k, -2.7 + sin(u * 30) * .14, .1, -.45).to("fore_r", k, -1.7 + sin(u * 30) * .25, 0, 0).r("head", -.1 * k, -.5 * k, -.25 * k).r("body", -.12 * k, -.15 * k, 0).r("sway_sack", sin(u * 30) * .1 * k, sin(u * 30) * .08 * k, 0).r("spoon", sin(u * 30) * .3 * k, 0, 0);
        u = o.habit(2, 5, 3.8, 2.2); k = bell(u);                                                // чухає вухо задньою лапою, як пес
        if (u >= 0) { p.to("leg_l", k, -2.0 + sin(u * 50) * .14, 0, .7).to("shin_l", k, 1.1 + sin(u * 50) * .3, 0, 0).r("body", .06 * k, 0, -.3 * k).r("head", .1 * k, 0, -.42 * k + sin(u * 50) * .04 * k).r("sway_ear1", 0, 0, sin(u * 50) * .2 * k).t("body", 0, -.6 * k, 0); }
        u = o.habit(3, 5, 3.8, 2.4); k = bell(u);                                                // хихоче в кулачки
        if (u >= 0) { double h = Math.abs(sin(u * 30)); p.to("arm_r", k, -1.45, .55, 0).to("fore_r", k, -1.45, 0, .2).to("arm_l", k, -1.45, -.55, 0).to("fore_l", k, -1.45, 0, -.2).r("head", .15 * k - h * .1 * k, 0, 0).t("body", 0, h * .5 * k, 0).r("sway_sack", h * .06 * k, 0, 0).r("jaw", h * .3 * k, 0, 0); }
        u = o.habit(4, 5, 3.8, 2.6); k = bell(u);                                                // винюхує, витягнувши носа
        if (u >= 0) p.r("head", -.3 * k + sin(u * 46) * .04 * k, sin(u * 9) * .4 * k, 0).r("nose", sin(u * 46) * .16 * k - .2 * k, 0, 0).r("body", .14 * k, sin(u * 9) * .15 * k, 0);
        fall(p, o, 2.6);
    }

    // ── Предок: статечний, плащ-крила огортають його, доки не нападе ────────

    /** Крила-плащ: open 0 висить за спиною, 1 розкритий; wrap 1 — загорнувся; lift — угору, flap — помах другої ланки. */
    private static void wings(Pose p, double open, double wrap, double lift, double flap, State o) {
        for (int e = -1; e <= 1; e += 2) {
            String n = e > 0 ? "l" : "r";
            double a = 1.12 + (.12 - 1.12) * open, b = 1.5 + (.1 - 1.5) * open;
            a += (-.75 - a) * wrap; b += (-1.3 - b) * wrap;
            p.r("wing_" + n, .1 * (1 - open) + o.drag.x * .3, e * a, e * (lift - .1 * (1 - open)) - o.side.x * .12).r("wing2_" + n, 0, e * b, e * flap);
        }
    }

    private static void claws(Pose p, State o, double curl) {
        for (String c : new String[]{"clawm_r", "clawm_l"}) for (int i = 0; i < 4; i++) { double w = sin(o.t * 2.3 + i * .7 + (c.endsWith("r") ? 0 : 2)) * .16; p.r(c + i, -curl * .5 + w, 0, 0).r(c + i + "t", curl * .9 - w, 0, 0); }
    }

    static void ancestor(Pose p, State o) {
        double g = o.go, w = o.walk * .7, br = sin(o.t * 1.2), real = o.walk, u = o.s, open = 0, wrap = 0, lift = sin(o.t * 1.2) * .04, flap = sin(o.t * 1.2 - .7) * .05, curl = .35;
        o.walk = w; stride(p, o, 14, 6.5, 2.6, .3, .03); o.walk = real;
        common(p, o, 2.5); alive(p, o, 14, .7);
        p.r("body", .05 + .18 * g + br * .015, sin(w) * .1 * g, 0).r("head", -.05 - .14 * g, 0, 0).r("jaw", .04 + Math.max(0, br) * .03, 0, 0);
        p.r("arm_r", -.35 - .35 * g + sin(w + 1) * .2 * g, .2, -.12).r("fore_r", -.85, 0, .3).r("arm_l", -.3 - .5 * g - sin(w + 1) * .2 * g, -.2, .12).r("fore_l", -.75, 0, -.3);
        p.r("collar", o.drag.x * .15, 0, 0).r("sway_hair", o.drag.x * .5 + sin(o.t * 1.6) * .04, 0, -o.side.x * .5).r("sway_lock1", 0, 0, sin(o.t * 1.6 + 1) * .04 - o.side.x * .3).r("sway_lock-1", 0, 0, sin(o.t * 1.6 + 2) * .04 - o.side.x * .3);
        open = .12 + .18 * g + Math.max(0, o.drag.x) * .1;
        if (o.move == 0) {
            double h = o.habit(0, 3, 5, 3.6), k = bell(h);                                       // загортається в плащ і позирає з-під нього
            if (h >= 0) { wrap = k; open *= 1 - k; p.r("head", .18 * k, sin(h * 7) * .3 * k, 0).r("body", .08 * k, 0, 0); }
            h = o.habit(1, 3, 5, 3); k = bell(h);                                                // розглядає пазурі
            if (h >= 0) { p.to("arm_r", k, -1.35, .5, 0).to("fore_r", k, -1.1, sin(h * 9) * .6 * k, 0).r("head", .25 * k, -.3 * k, .1 * k); curl += .9 * Math.max(0, sin(h * 24)) * k; }
            h = o.habit(2, 3, 5, 3.2); k = bell(h);                                              // розправляє крила
            if (h >= 0) { open += (1 - open) * k; lift += .4 * k + sin(h * 14) * .1 * k; p.r("body", -.14 * k, 0, 0).r("head", -.3 * k, 0, 0).r("jaw", .4 * k, 0, 0).to("arm_r", k, -.3, .2, -.9).to("arm_l", k, -.3, -.2, .9); }
            if (o.swung < .75) {                                                                 // пазурі навхрест
                double q = o.swung / .75, c = key(q, 0, -.4, .2, 1, .5, 1.05, 1, 0), z = bell(cl(q * .9 + .1)); boolean r = o.hits % 2 == 0; int e = r ? 1 : -1; String m = r ? "r" : "l";
                p.to("arm_" + m, z, -2.6 + 1.9 * cl(c), e * (.2 + .6 * c), -e * (.6 - .7 * cl(c))).to("fore_" + m, z, -.8 + .65 * cl(c), 0, 0).r("body", .4 * c * z, e * .8 * c * z, 0).t("body", 0, 0, 2.5 * cl(c) * z).r("head", -.3 * c * z, -e * .5 * c * z, 0).r("jaw", .5 * z, 0, 0); open += .5 * z; curl = .1;
            }
        }
        switch (o.move) {
            case 1 -> {                                                                          // коса: замах крилом, тоді повний оберт
                double wind = key(u, 0, 0, .6, 1, .85, 1, 1.0, 0, 9, 0), spin = key(u, .84, 0, 1.25, 1, 1.7, 1), z = key(u, 0, 0, .3, 1, 1.35, 1, 1.7, 0);
                open = z; lift += -.25 * z; flap += -.1 * z;
                p.r("body", .22 * z, -1.25 * wind + spin * 6.283, .12 * wind).t("body", 0, -2.4 * z, 0).r("leg_r", -.35 * z, 0, -.16 * z).r("shin_r", .5 * z, 0, 0).r("leg_l", .3 * z, 0, .16 * z).r("shin_l", .35 * z, 0, 0).r("head", -.2 * z, .9 * wind, 0).r("jaw", .4 * z, 0, 0);
                p.to("arm_r", z, -.9, 0, -1.2).to("arm_l", z, -.9, 0, 1.2).to("fore_r", z, -.3, 0, 0).to("fore_l", z, -.3, 0, 0); curl = .1;
            }
            case 2 -> {                                                                          // шипи: встромляє пазурі в підлогу
                double z = key(u, 0, 0, .3, -.4, .6, 1, 2.6, 1, 2.9, 0), y = cl(z), q = sin(o.t * 38) * .02 * y; open = .55 * y; lift += .5 * y + q; 
                p.t("root", 0, -6 * y, 0).r("leg_r", -1.35 * y, 0, 0).r("shin_r", 1.5 * y, 0, 0).r("leg_l", .35 * y, 0, 0).r("shin_l", 1.2 * y, 0, 0).r("body", .75 * y - .3 * cl(-z), 0, q).r("head", -.75 * y, 0, 0).r("jaw", .35 * y, 0, 0);
                for (int e = -1; e <= 1; e += 2) p.to("arm_" + (e > 0 ? "l" : "r"), Math.abs(z) > .01 ? 1 * cl(Math.abs(z) * 1.4) : 0, z < 0 ? -2.7 : -1.25 + q * 3, -e * .15, e * .25).to("fore_" + (e > 0 ? "l" : "r"), cl(Math.abs(z) * 1.4), z < 0 ? -.4 : -.15, 0, 0);
                curl = .1;
            }
            case 3 -> {                                                                          // кличе зграю: руки й крила навстіж
                double z = key(u, 0, 0, .5, -.35, .8, 1, 2.2, 1, 2.8, 0), y = cl(z); open = y; wrap = cl(-z * 2.4); lift += .3 * y + sin(o.t * 11) * .22 * y; flap += sin(o.t * 11 - .8) * .2 * y;
                p.t("root", 0, 3 * y + sin(o.t * 5) * .6 * y, 0).r("body", -.22 * y + .3 * cl(-z), 0, 0).r("head", -.35 * y, 0, 0).r("jaw", .7 * y, 0, 0).to("arm_r", y, -.7, .3, -1.25).to("arm_l", y, -.7, -.3, 1.25).to("fore_r", y, -.4, 0, 0).to("fore_l", y, -.4, 0, 0).r("leg_r", .2 * y, 0, 0).r("leg_l", .35 * y, 0, 0); curl = 0;
            }
            case 5 -> {                                                                          // виринає з темряви: лапа згори
                double z = key(u, 0, 0, .35, -.5, .75, -.5, .85, 1, 1.1, 1, 1.5, 0), y = cl(z), k = cl(Math.abs(z) * 2); open = .8 * k; lift += .6 * cl(-z * 2) - .2 * y;
                p.r("body", .55 * y - .25 * cl(-z), 0, 0).t("body", 0, 0, 2.5 * y).to("arm_r", k, z < 0 ? -2.8 : -.7, .1, -.2).to("arm_l", k, z < 0 ? -2.8 : -.7, -.1, .2).to("fore_r", k, z < 0 ? -.5 : -.1, 0, 0).to("fore_l", k, z < 0 ? -.5 : -.1, 0, 0).r("jaw", .7 * k, 0, 0).r("head", -.2 * k, 0, 0); curl = .1;
            }
            case 6 -> {                                                                          // ламається й росте
                double z = Pix.ez(u / 1.3), q = sin(o.t * 46) * .08 * z; open = z; lift += .5 * z + q; wrap = 0;
                p.r("body", .5 * sin(u * 5) * z, q * 2, q).r("head", -.6 * z, q * 3, q).r("jaw", .8 * z, 0, 0).to("arm_r", z, -1.2 + q * 2, 0, -1).to("arm_l", z, -1.2 - q * 2, 0, 1).s("root", 1 + .35 * z, 1 + .2 * z, 1 + .35 * z).t("root", 0, 8 * z, 0);
            }
            case 20 -> {                                                                         // спочив: стає на коліно й кладе корону
                double k = Pix.ez(u / 1.1), take = Pix.ez((u - 1.4) / .7), put = Pix.ez((u - 2.3) / .9), rest = Pix.ez((u - 3.2) / .8); open = .1; wrap = 0;
                p.t("root", 0, -6.4 * k, 0).r("leg_r", -1.45 * k, 0, 0).r("shin_r", 1.5 * k, 0, 0).r("leg_l", .3 * k, 0, 0).r("shin_l", 1.25 * k, 0, 0).r("body", .25 * k + .4 * put, 0, 0).r("head", .15 * k + .3 * put + .15 * rest, 0, 0);
                double a = take * (1 - rest); p.to("arm_r", a, -2.7 + 1.6 * put, .55 - .5 * put, 0).to("arm_l", a, -2.7 + 1.6 * put, -.55 + .5 * put, 0).to("fore_r", a, -.9 + .75 * put, 0, 0).to("fore_l", a, -.9 + .75 * put, 0, 0);
                p.t("crown", 0, 2.5 * take - 24 * put, 13 * put + 2 * sin(put * Math.PI)).r("crown", .1 * take - .8 * put, 0, .1 * sin(put * 6)); curl = .5 - .4 * take;
            }
            case 21 -> {                                                                         // виходить із домовини: спершу руки навхрест
                double k = 1 - Pix.ez(u / 1.6); p.to("arm_r", k, -.95, .8, 0).to("fore_r", k, -1.5, 0, 0).to("arm_l", k, -.95, -.8, 0).to("fore_l", k, -1.5, 0, 0).r("head", .35 * k, 0, 0); wrap = 0; open = .1 * (1 - k) + bell(cl((u - 1.7) / 1.6)) * .9; lift += bell(cl((u - 1.7) / 1.6)) * .35; p.r("head", -.3 * bell(cl((u - 1.7) / 1.6)), 0, 0).r("jaw", .5 * bell(cl((u - 1.7) / 1.6)), 0, 0);
            }
            default -> { }
        }
        wings(p, cl(open), cl(wrap), lift, flap, o); claws(p, o, curl);
        p.r("sway_front", 0, 0, 0).s("body", 1, 1 + br * .006, 1 + br * .012);
    }

    // ── друга подоба: велетенський кажан ───────────────────────────────────

    static void beast(Pose p, State o) {
        double f = o.t * 6.2, fl = sin(f), u = o.s, k = 1, sweep = 0, flat = 0, rise = -fl * 2.2;
        double lean = .1, head = 0, jaw = .12 + Math.max(0, sin(o.t * 1.7)) * .12;
        if (o.move == 7) {                                                                       // піке: складає крила й летить стрімголов
            double pre = key(u, 0, 0, .5, 1, 1.1, 1, 1.25, 0), go = key(u, 1.1, 0, 1.3, 1, 2.1, 1, 2.4, 0); k = 1 - .85 * go; sweep = .95 * go - .25 * pre; lean += -.55 * pre + 1.0 * go; head = .5 * pre - .75 * go; jaw = .3 * pre + .9 * go;
            p.r("root", 0, 0, sin(o.t * 30) * .03 * pre);
        } else if (o.move == 8) { double z = key(u, 0, 0, .5, -.6, .9, 1, 4.2, 1, 4.7, 0); k = 1 - .3 * cl(z); lean += -.5 * z; head = -.4 * cl(z); jaw = .2 + .9 * cl(z) + sin(o.t * 40) * .05 * cl(z); p.t("head", sin(o.t * 50) * .3 * cl(z), 0, 0); }
        else if (o.move == 9) { flat = key(u, 0, 0, .3, 1, 2.4, 1, 3, 0); k = 1 - flat; lean += .9 * flat; head = -.5 * flat + sin(o.t * 2.4) * .12 * flat; jaw = .45 * flat; rise *= 1 - flat; }
        else if (o.move == 2) { double z = bell(cl(u / 2.9)); lean += .4 * z; jaw += .5 * z; p.r("root", 0, sin(u * 9) * .2 * z, 0); }
        common(p, o, 4);
        p.t("root", 0, rise * k - 5 * flat, 0).r("body", lean + fl * .05 * k, 0, -o.lean.x * 2 + sin(o.t * 2.2) * .08 * flat).r("head", head - fl * .05 * k + (o.move == 0 ? glance(o, 1.2, 4) * .1 : 0), (o.move == 0 ? glance(o, 1.6, 8) * .3 : 0) + sin(o.t * 2.4) * .35 * flat, sin(o.t * 1.9) * .2 * flat).r("jaw", jaw, 0, 0);
        for (int e = -1; e <= 1; e += 2) {
            String n = e > 0 ? "l" : "r"; double w1 = .15 + fl * .62, w2 = sin(f - 1) * .6 - .1;
            p.r("wing_" + n, 0, e * (sweep + .25 * flat + cl(-fl) * .2 * k), e * (w1 * k + .35 * (1 - k) * (1 - flat) - .32 * flat + sin(o.t * 3 + e) * .05 * flat)).r("wing2_" + n, 0, e * (sweep * 1.1 + .15 * flat), e * (w2 * k - .1 * flat));
            p.r("ear" + e, -.2 * o.jolt.x + (Pix.rnd((int) (o.t * 2), 3 + e) > .7 ? sin(o.t * 2 % 1 * 12.6) * .2 : 0), 0, -e * (.25 * jaw)).r("leg_" + n, .3 + sin(f + .8) * .12 * k - .7 * sweep, 0, e * .15 * flat).r("shin_" + n, .3 + sin(f + .4) * .15 * k, 0, 0);
            for (int i = 0; i < 3; i++) p.r("toe_" + n + i, sin(o.t * 3 + i + e) * .15 - .7 * cl(sweep), 0, 0);
        }
    }

    // ── вартовий склепу: волочить ногу, лампадка гойдається ────────────────

    private static void guard(Pose p, State o) {
        double g = o.go, a = o.angry, w = o.walk, s = sin(w), limp = Math.pow(Math.max(0, sin(w)), 2) * g;
        stride(p, o, 12, 5.4, 2.4, .4 + limp * 1.1, .04); common(p, o, 1); alive(p, o, 12, .8);
        p.r("body", .2 + .1 * g, s * .16 * g, s * .16 * g).r("head", -.1 + sin(o.t * 1.3) * .04, 0, .14 + s * .12 * g + (Pix.rnd((int) (o.t * 1.1), o.id % 31) > .8 ? sin(o.t * 26) * .12 : 0)).t("blink", 0, 0, 0);
        p.r("arm_r", -.25 - 1.0 * a + s * .3 * g, 0, -.12).r("fore_r", -.45 - .4 * a, 0, 0).r("arm_l", -1.0 - s * .12 * g, -.15, .16).r("fore_l", -.45, 0, 0).r("lamp", 1.2 + sin(w - .6) * .3 * g, 0, 0).r("sway_hoodtip", o.drag.x * .5 + sin(o.t * 2) * .05, 0, -o.side.x);
        if (o.swung < .8) { double q = o.swung / .8, c = key(q, 0, -.4, .2, 1, .48, 1.1, 1, 0), k = bell(cl(q * .9 + .1)); p.to("arm_r", k, -2.7 + 2.5 * cl(c), .1, -.2 + .5 * cl(c)).to("fore_r", k, -.8 + .7 * cl(c), 0, 0).r("body", .4 * c * k, .6 * c * k, 0).t("body", 0, -1 * cl(c) * k, 2 * cl(c) * k).r("head", -.3 * c * k, -.4 * c * k, 0); }
        double u = o.habit(0, 2, 4, 2.6), k = bell(u);                                           // підносить лампадку, щоб роздивитися
        if (u >= 0) p.to("arm_l", k, -1.75, -.2 + sin(u * 7) * .5, 0).to("fore_l", k, -.5, 0, 0).r("head", 0, sin(u * 7) * .5 * k, 0).r("body", .06 * k, 0, 0);
        u = o.habit(1, 2, 4, 2.2); k = bell(u);                                                  // щелепа клацає, череп хилиться
        if (u >= 0) p.r("head", Math.abs(sin(u * 30)) * .1 * k, 0, .4 * k).r("arm_r", sin(u * 30) * .06 * k, 0, 0);
        fall(p, o, 5);
    }

    /** Малий кажан: f — фаза помаху, tuck 1 — згорнув крила. */
    static Pose bat(double f, double tuck, double lean) {
        Pose p = new Pose();
        double s = sin(f);
        for (int e = -1; e <= 1; e += 2) { String n = e > 0 ? "l" : "r"; p.r("wing_" + n, 0, e * (1.1 * tuck + Math.max(0, -s) * .3), e * (.15 + s * .85) * (1 - tuck)).r("wing2_" + n, 0, e * 1.6 * tuck, e * (sin(f - 1.1) * .75) * (1 - tuck)).r("ear" + e, 0, 0, -e * .08 * s).r("foot" + e, .5 + .2 * s, 0, 0); }
        return p.t("root", 0, -s * 1.6 * (1 - tuck), 0).r("root", lean, 0, 0).r("head", -lean * .7, 0, 0);
    }

    private Moves() {}
}
