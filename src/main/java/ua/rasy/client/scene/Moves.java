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
        /** Цієї частини не видно. */
        void hide(String n) { of(n)[6] = 0; }
        /** Веде кут частини до цього значення з вагою k. */
        Pose to(String n, double k, double x, double y, double z) { double[] a = of(n); a[0] += (x - a[0]) * k; a[1] += (y - a[1]) * k; a[2] += (z - a[2]) * k; return this; }
    }

    // ── пам'ять руху ───────────────────────────────────────────────────────

    /** Пружина: наздоганяє ціль і трохи проскакує. */
    static final class Spring {
        double x, v; final double k, c;
        Spring(double k, double c) { this.k = k; this.c = c; }
        void step(double to, double dt) { v += ((to - x) * k - v * c) * dt; x += v * dt; }
    }

    /** Що істота пам'ятає між кадрами. */
    static final class State {
        final int id; double t, dt, last = -1, walk, go, angry, air, swung = 9, hurt = 9, yaw, pitch, dead, swell, body, vy; int hits, move, n; double s; boolean was, sore;
        /** Те, що сцена додає до руху: у кожної моделі своє. Нове значення наздоганяє старе. */
        final double[] in = new double[12]; private boolean met;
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

        /** Перші n чисел {@link #in} рушають до цих; rate — як швидко. */
        void feed(double rate, double... to) { for (int i = 0; i < to.length; i++) in[i] += (to[i] - in[i]) * (met ? Math.min(1, dt * rate) : 1); met = true; }
        /** Час речі, що не істота. */
        void clock(double now) { dt = last < 0 ? 0 : Mth.clamp(now - last, 0, .1); last = now; t = now + id * .73; }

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
        switch (name) { case "hunter" -> hunter(p, o); case "bandit" -> bandit(p, o); case "rotwood" -> rotwood(p, o); case "moss_spider" -> spider(p, o); case "keg" -> keg(p, o); case "zlyden" -> zlyden(p, o); case "ancestor" -> ancestor(p, o); case "bloodbeast" -> beast(p, o); case "crypt_guard" -> guard(p, o);
            case "fairy" -> fairy(p, o); case "forester" -> forester(p, o); case "windmaid" -> windmaid(p, o); case "deer" -> deer(p, o); case "oak" -> oak(p, o); case "sprout" -> sprout(p, o); case "cutter" -> cutter(p, o); case "ember" -> ember(p, o); case "chief" -> chief(p, o);
            default -> { stride(p, o, 12, 6, 3, 0, 0); common(p, o, 1); fall(p, o, 5); } }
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

    // ── пуща: Фея, Лісовичок, Повітруля ────────────────────────────────────
    // in[0] настрій; move 1 говорить, 2 хитає головою, 3 бере дар і летить додому

    /** Рух голови «ні» і «так» та жест рук, спільні для трьох. */
    private static void talk(Pose p, State o) {
        double u = o.s;
        if (o.move == 1 && u < 3) { double k = key(u, 0, 0, .3, 1, 2.5, 1, 3, 0), w = sin(u * 9); p.r("head", .06 * sin(u * 11) * k, .12 * sin(u * 3.1) * k, .14 * sin(u * 4) * k).r("body", .12 * k, 0, 0).to("arm_r", k, -1.5 + .35 * w, -.3, -.35).to("fore_r", k, -.7 + .4 * sin(u * 9 + 1), 0, .3 * w).to("arm_l", k, -.8 - .3 * sin(u * 7), .3, .4).to("fore_l", k, -.9, 0, 0); }
        if (o.move == 2 && u < 1.8) { double k = key(u, 0, 0, .15, 1, 1.4, 1, 1.8, 0); p.r("head", .1 * k, sin(u * 13) * .6 * k, 0).r("body", -.08 * k, sin(u * 13 - .7) * .12 * k, 0).to("arm_r", k, .2, 0, -.75).to("fore_r", k, -1.7, 0, .9).to("arm_l", k, .2, 0, .75).to("fore_l", k, -1.7, 0, -.9); }
        if (o.move == 3) {                                     // приймає дар обома руками, притискає до себе, тоді кружляє
            double take = key(u, 0, 0, .4, 1, 1.4, 1, 1.9, 0), hug = key(u, 1.2, 0, 1.7, 1, 2.4, 1, 2.8, 0), joy = key(u, 2.3, 0, 2.8, 1);
            p.to("arm_r", take, -1.45, -.35, 0).to("fore_r", take, -.25, 0, 0).to("arm_l", take, -1.45, .35, 0).to("fore_l", take, -.25, 0, 0).r("head", .25 * take, 0, 0);
            p.to("arm_r", hug, -.85, -.9, 0).to("fore_r", hug, -1.5, 0, 0).to("arm_l", hug, -.85, .9, 0).to("fore_l", hug, -1.5, 0, 0).r("head", .3 * hug, 0, .3 * hug).r("body", 0, sin(u * 8) * .25 * hug, 0);
            p.to("arm_r", joy, -2.7, 0, -.5 + sin(u * 10) * .2).to("arm_l", joy, -2.7, 0, .5 - sin(u * 10) * .2).r("head", -.4 * joy, 0, 0);
        }
    }

    private static void fairy(Pose p, State o) {
        double t = o.t, sad = Math.max(0, -o.in[0]), fast = o.move == 3 ? 34 : 26 - 9 * sad, b = sin(t * 2.3), dart = glance(o, 2.1, 17);
        common(p, o, 1);
        p.t("root", dart * 1.6 + sin(t * 1.3) * 1.2, 4 + b * 1.6 - 2 * sad, sin(t * .9) * .8).r("root", .1 + sin(t * .9 + 1) * .06, 0, -dart * .1 + sin(t * 1.3 + 1.5) * .06);
        for (int e = -1; e <= 1; e += 2) {
            String n = e < 0 ? "r" : "l"; double f = sin(t * fast), g = sin(t * fast - 1);
            p.r("wing0_" + n, 0, -e * (.35 + .55 * f), e * (.06 * b - .3 * sad)).r("wing1_" + n, 0, -e * (.3 + .5 * g), -e * (.05 * b + .2 * sad));
            p.r("leg_" + n, .3 + .16 * sin(t * 2.3 - .8 + e) + (e < 0 ? -.35 : .1), 0, e * .05).r("shin_" + n, .55 + .2 * sin(t * 2.3 - 1.4 + e), 0, 0).r("feeler" + e, .15 * sin(t * 3.1 + e) + .5 * sad + o.jolt.x * .5, 0, e * (.12 * sin(t * 2.7 + e * 2) + .35 * sad)).r("sway_lock" + e, .1 * b, 0, e * .05 * sin(t * 2));
            p.r("arm_" + n, -.25 + .12 * sin(t * 2.3 - .5 + e), 0, e * (.35 + .1 * b)).r("fore_" + n, -.45 - .1 * sin(t * 2.3 - 1 + e), 0, 0);
        }
        for (int i = 0; i < 6; i++) p.r("petal" + i, .1 * sin(t * 2.3 - 1 + i) - .12 * b, 0, .05 * sin(t * 3 + i * 1.7));
        p.r("head", .28 * sad + glance(o, 1.6, 5) * .12, glance(o, 1.9, 9) * .3, glance(o, 2.6, 21) * .16).r("sway_hair", .18 * b, 0, -dart * .15);
        double u = o.move == 0 ? o.habit(0, 3, 4, 2.6) : -1, k = bell(u);                                    // робить сальто
        if (u >= 0 && sad < .5) p.r("root", key(u, .1, 0, .8, -6.283), 0, 0).t("root", 0, sin(cl(u) * Math.PI) * 7, 0);
        u = o.move == 0 ? o.habit(1, 3, 4, 3) : -1; k = bell(u);                                              // струшує пилок з долонь
        if (u >= 0) p.to("arm_r", k, -1.2, -.5, 0).to("fore_r", k, -.8 + sin(u * 40) * .2, 0, 0).to("arm_l", k, -1.2, .5, 0).to("fore_l", k, -.8 - sin(u * 40) * .2, 0, 0).r("head", .3 * k, 0, 0);
        u = o.move == 0 ? o.habit(2, 3, 4, 3) : -1; k = bell(u);                                              // махає рукою: сюди
        if (u >= 0) p.to("arm_r", k, -2.6, 0, -.4 + sin(u * 26) * .35).to("fore_r", k, -.3, 0, sin(u * 26) * .4).r("body", 0, 0, .12 * k);
        if (o.move == 3) { double go = key(o.s, 2.3, 0, 4, 1); p.r("root", 0, go * 12, 0).t("root", 0, go * go * 46, 0); }
        talk(p, o);
    }

    private static void forester(Pose p, State o) {
        double t = o.t, sad = Math.max(0, -o.in[0]), br = sin(t * 1.5), hop = o.move == 3 ? Math.abs(sin(o.s * 7)) * key(o.s, 2.2, 0, 2.6, 1) : 0;
        stride(p, o, 6, 3, 2, .1, .05); common(p, o, 1.4); alive(p, o, 6, .9);
        p.t("body", 0, br * .15 - .5 * sad, 0).r("body", .08 + .1 * sad, 0, 0).s("body", 1 + br * .012, 1, 1 + br * .02).r("head", .14 * sad, 0, 0).r("sway_front", br * .06, 0, sin(t * 1.1) * .05).r("hat", br * .02 + .06 * sad, 0, sin(t * 1.5 - .6) * .03);
        p.r("arm_r", -.75, 0, -.22 + br * .02).r("fore_r", -.55, 0, 0).r("staff", .15, 0, 0).r("arm_l", -.5 + br * .04, 0, .16).r("fore_l", -.75 + br * .05, 0, 0).r("lamp", 1.1 + sin(t * 1.9) * .1, 0, sin(t * 1.4) * .1);
        double sn = o.t * .11 % 1; p.t("snail", -key(sn, .1, 0, .45, 8, .6, 8, .95, 0), 0, 0).r("snail", 0, key(sn, .5, 0, .55, 3.14, .97, 3.14, 1, 6.283), 0);     // равлик повзе капелюхом
        for (int e = -1; e <= 1; e += 2) p.r("ear" + e, 0, 0, e * (Pix.rnd((int) (t * 1.4), e + 40) > .75 ? sin(t * 30) * .2 : 0) - e * .25 * sad).t("brow" + e, 0, o.move == 1 ? .6 * Math.abs(sin(o.s * 5)) : .25 * br - .5 * sad, 0).r("brow" + e, 0, 0, e * .3 * sad);
        double u = o.move == 0 ? o.habit(0, 3, 4.4, 3.4) : -1, k = bell(u);                                   // гладить бороду
        if (u >= 0) p.to("arm_l", k, -1.15, -.55, 0).to("fore_l", k, -1.35 + sin(u * 20) * .35, 0, 0).r("sway_front", -.12 * k - sin(u * 20) * .1 * k, 0, 0).r("head", -.1 * k, .15 * k, .08 * k).r("lamp", .3 * k, 0, 0);
        u = o.move == 0 ? o.habit(1, 3, 4.4, 3) : -1; k = bell(u);                                            // підносить ліхтар і вдивляється
        if (u >= 0) p.to("arm_l", k, -1.9, .1, .2).to("fore_l", k, -.5, 0, 0).r("head", -.1 * k, sin(u * 8) * .5 * k, 0).r("body", .16 * k, sin(u * 8) * .16 * k, 0).r("lamp", .9 * k, 0, 0);
        u = o.move == 0 ? o.habit(2, 3, 4.4, 2.6) : -1; k = bell(u);                                          // гупає костуром
        if (u >= 0) { double h = Math.abs(sin(u * 12.6)); p.t("arm_r", 0, h * 1.6 * k, 0).r("arm_r", -.3 * h * k, 0, 0).r("body", 0, 0, .05 * k * sin(u * 12.6)).r("hat", -.08 * (1 - h) * k, 0, 0); }
        p.t("root", 0, hop * 4, 0).r("leg_r", -.5 * hop, 0, 0).r("shin_r", .9 * hop, 0, 0).r("leg_l", .3 * hop, 0, 0).r("shin_l", .6 * hop, 0, 0);
        talk(p, o);
    }

    private static void windmaid(Pose p, State o) {
        double t = o.t, sad = Math.max(0, -o.in[0]), b = sin(t * 1.4), turn = o.move == 3 ? key(o.s, 2.3, 0, 4, 1) : 0;
        common(p, o, 1);
        p.t("root", sin(t * .7) * 2.2, 4 + b * 2 - 2 * sad + turn * turn * 40, sin(t * .7 * 2) * .9).r("root", .08, turn * 14, sin(t * .7 + 1.6) * .07).r("body", -.05 + b * .03, sin(t * .8) * .12, 0).r("head", .05 + .28 * sad + glance(o, 2.2, 5) * .1, glance(o, 2.4, 9) * .35, -sin(t * .7 + 1.6) * .1);
        for (int i = 0; i < 3; i++) { p.r("hair" + i, .16 + .1 * sin(t * 1.9 - i * .8) + turn * .4, 0, .16 * sin(t * 1.3 - i * .9)).r("tail" + i, .12 + .16 * sin(t * 2.1 - i * .9), .25 * sin(t * 1.1 - i * .7), .14 * sin(t * 1.6 - i * .9)); }
        p.r("skirt", .06 * sin(t * 2.1), 0, .06 * sin(t * 1.4)).t("crown", 0, .5 + .4 * sin(t * 1.8), 0).r("crown", 0, 0, .04 * sin(t));
        for (int e = -1; e <= 1; e += 2) {
            String n = e < 0 ? "r" : "l";
            p.r("arm_" + n, -.35 + .28 * sin(t * 1.4 + e * .9), 0, e * (.5 + .16 * sin(t * 1.4 + .8) - .3 * sad)).r("fore_" + n, -.5 + .22 * sin(t * 1.4 - .7 + e), 0, 0);
            p.r("sash0_" + n, .5 + .35 * sin(t * 2.3 + e), 0, e * (.25 + .2 * sin(t * 1.9 + e))).r("sash1_" + n, .35 + .45 * sin(t * 2.3 - 1 + e), 0, e * .2 * sin(t * 1.9 - 1));
        }
        double u = o.move == 0 ? o.habit(0, 2, 4.6, 3.6) : -1, k = bell(u);                                   // кружляє, руки вгору
        if (u >= 0 && sad < .5) p.r("root", 0, Pix.ez(u) * 12.566, 0).to("arm_r", k, -2.6, 0, -.5).to("arm_l", k, -2.6, 0, .5).t("root", 0, 3 * k, 0).r("head", -.2 * k, 0, 0);
        u = o.move == 0 ? o.habit(1, 2, 4.6, 3.4) : -1; k = bell(u);                                          // ловить вітер долонею, прислухається
        if (u >= 0) p.to("arm_l", k, -1.5, .5, .5).to("fore_l", k, -.3 + sin(u * 14) * .15, 0, 0).to("arm_r", k, -2.2, .7, 0).to("fore_r", k, -1.5, 0, 0).r("head", 0, .4 * k, -.25 * k);
        talk(p, o);
    }

    // ── олень-дух ──────────────────────────────────────────────────────────
    // in[0] лежить, in[1] страх, in[2] їсть квітку, in[3] метелики, in[4] п'є; n скільки цвіту; move 1 — схаменувся

    private static void deer(Pose p, State o) {
        double t = o.t, lie = o.in[0], fear = o.in[1], eat = o.in[2] * (1 - o.go), play = o.in[3], drink = o.in[4] * (1 - o.go), low = Math.max(eat, drink), g = o.go * (1 - lie), run = cl((g - .55) * 2.4) , w = o.walk, br = sin(t * (1.5 + 2 * fear));
        double jolt = o.move == 1 ? key(o.s, 0, 0, .12, 1, .7, .8, 1.3, 0) : 0, leap = play * Math.pow(Math.max(0, sin(t * 3.4)), 2) * (1 - fear);
        double bob = Math.abs(sin(w)) * (1 + run) * g - .6 * run + br * .2 * (1 - g) - 10.5 * lie - 1.6 * low + leap * 4.5, pitch = sin(w * 2 + .6) * .05 * run + .17 * low - .22 * leap - .05 * jolt, HIP = 15;
        p.t("root", sin(t * .8) * .5 * (1 - g) * (1 - lie), 0, 0).t("body", 0, bob, 0).r("body", pitch, sin(w) * .05 * g, -o.lean.x * .8 + sin(w) * .03 * g);
        for (int e = -1; e <= 1; e += 2) for (int b = -1; b <= 1; b += 2) {
            String s = (e < 0 ? "r" : "l") + (b > 0 ? "f" : "b");
            double f = w * .85 + (e * b > 0 ? 0 : Math.PI) * (1 - run) + run * (b > 0 ? .5 * e : Math.PI + .5 * e), z = b > 0 ? 8 : -8, y = bob - z * Math.sin(pitch);
            double fz = Math.cos(f) * (5.4 + 2.6 * run) * g + (1 - g) * (1 - lie) * (b > 0 ? .6 * e + 2.6 * low : -.8 * e) + lie * (b > 0 ? 3.4 : 4.4), fy = Math.max(0, -sin(f)) * (4 + 2 * run) * g + leap * (b > 0 ? 6 : 1.5);
            if (g < .1 && lie < .1 && low < .2) { double beat = t * .5 + e * .3 + b * .17; int k = (int) Math.floor(beat); if (Pix.rnd(k, e * 3 + b + 9) > .7) fy += Math.max(0, sin((beat - k) * 2.6 * Math.PI)) * (beat - k < .385 ? 2.6 : 0) * (1 + fear); }
            double hip = HIP + y, a = 7, c = 8, h = hip - fy, d = Mth.clamp(Math.hypot(fz, h), 1.6, a + c - .02), dir = Math.atan2(fz, h);
            double up = Math.acos(Mth.clamp((a * a + d * d - c * c) / (2 * a * d), -1, 1)), bend = Math.PI - Math.acos(Mth.clamp((a * a + c * c - d * d) / (2 * a * c), -1, 1)), k = b > 0 ? 1 : -1;
            p.t("hip_" + s, 0, y, 0).r("hip_" + s, -(dir + up * k), 0, 0).r("hoof_" + s, bend * k, 0, 0);
        }
        // шия й голова
        double chew = low * sin(t * 9) * .06, dip = low * (1.25 + .1 * sin(t * 1.1)), up = fear * .35 + jolt * .3 + play * .15;
        double look = glance(o, 1.6, 5) * (1 - low) * (1 - lie), curl = lie * .9;
        p.r("neck", .05 * sin(t * 1.5 - .5) * (1 - g) + sin(w * 2) * .07 * g + dip - up + .15 * run + .28 * lie, look * .35 + curl + o.yaw * .4 - play * 0 + eat * sin(t * .9) * .18, -o.side.x * .2);
        p.r("head", -.04 * sin(t * 1.5 - 1) - sin(w * 2 + .5) * .05 * g + chew - dip * .28 + up * .8 + o.pitch * .3 * (1 - low) + lie * .2, look * .4 + o.yaw * .4 + curl * .5 + play * sin(t * 2.6) * .45, look * .08 + play * sin(t * 2.6 + 1) * .2);
        p.r("jaw", low * (.12 + .12 * sin(t * 9)) + jolt * .3, 0, low * .05 * sin(t * 4.5)).r("tail", -.9 * fear - .5 * play + (Pix.rnd((int) (t * 1.6), 7) > .55 ? sin(t * 26) * .35 : 0) - .4 * g, sin(t * 22) * .3 * play, 0);
        for (int e = -1; e <= 1; e += 2) p.r("ear" + e, .5 * fear - .3 * jolt, -e * (Pix.rnd((int) (t * 1.7 + e * .3), e + 11) > .6 ? .5 * sin(t * 19) : 0), -e * (.7 * fear + .5 * lie + .25 * run - .3 * jolt - .25 * low));
        p.s("body", 1 + br * .01, 1 + br * .016, 1).t("body", fear * sin(t * 41) * .22, 0, 0);
        double u = lie < .1 && low < .1 && fear < .1 ? o.habit(0, 3, 4.6, 2.2) : -1, k = bell(u);              // обтрушується всім тілом
        if (u >= 0) p.r("body", 0, 0, sin(u * 46) * .09 * k).r("neck", 0, 0, sin(u * 46 - .8) * .2 * k).r("head", .15 * k, 0, sin(u * 46 - 1.6) * .35 * k);
        u = lie < .1 && low < .1 && fear < .1 ? o.habit(1, 3, 4.6, 3) : -1; k = bell(u);                       // озирається на свій бік
        if (u >= 0) p.r("neck", .15 * k, 1.05 * k, 0).r("head", .1 * k + sin(u * 26) * .08 * k, .9 * k, 0);
        u = lie < .1 && low < .1 && fear < .1 ? o.habit(2, 3, 4.6, 2.4) : -1; k = bell(u);                     // б'є копитом
        if (u >= 0) { double q = Math.max(0, sin(u * 19)); p.r("hip_rf", -.55 * q * k, 0, 0).r("hoof_rf", 1.1 * q * k, 0, 0).r("neck", .22 * k, 0, 0); }
        for (int i = 0; i < 6; i++) for (int e = -1; e <= 1; e += 2) { double q = cl(1 + o.n * 1.2 - i + (e > 0 ? .4 : 0)); if (q <= 0) p.hide("bloom" + i + "_" + e); else p.s("bloom" + i + "_" + e, .75 * q, .75 * q, .75 * q); }
        if (o.dead > 0) { double q = Pix.ez(o.dead * 1.3); p.r("root", 0, 0, 1.45 * q).t("root", -5 * q, 4 * q, 0).r("neck", -.5 * q, 0, 0); for (String s : new String[]{"rf", "lf", "rb", "lb"}) p.r("hoof_" + s, s.endsWith("f") ? .9 * q : -.9 * q, 0, 0); }
    }

    // ── Серце пущі ─────────────────────────────────────────────────────────
    // in[0] міць стовбура, in[1] тривога, in[2] радість, in[3] чи тягнеться рукою, in[4..11] скільки листя на гілках; yaw — куди дивиться; move 1 б'є корінням, s; n стан гілок

    private static void oak(Pose p, State o) {
        double t = o.t, hurt = 1 - o.in[0], bad = o.in[1], joy = o.in[2], rise = o.pitch, br = sin(t * .9), sw = sin(t * .55), u = o.s, hit = o.move > 0 && u < 2 ? 1 : 0;
        // б'є саме коріння з-під землі; дерево лише впирається, тягне його й реве
        double wind = hit * key(u, 0, 0, .3, 1, .6, 1, .95, 0), pull = hit * key(u, .15, 0, .5, 1, 1.4, 1, 1.9, 0), heave = pull * sin(u * 24), burst = hit * key(u, .85, 0, .98, 1, 1.2, .4, 1.9, 0), dance = joy * sin(t * 4.4);
        // виростає: спершу коріння й стовбур, тоді гілки
        double tr = Pix.ez(rise * 1.7), pop;
        if (rise < 1) { p.s("root", .35 + .65 * tr, Math.max(.02, tr) * (1 + .06 * sin(rise * 40) * (1 - rise)), .35 + .65 * tr).r("root", 0, (1 - tr) * 2.2, 0); }
        p.r("trunk", .02 * br + dance * .02, 0, .025 * sw + dance * .06 + hurt * .05).r("waist", .03 * br - .12 * wind + .14 * burst + .02 * heave + .05 * bad, o.yaw, .03 * sin(t * .55 - .6) + .02 * heave + dance * .07 + sin(t * 31) * .012 * bad).s("waist", 1 + .008 * br, 1 + .012 * br, 1 + .01 * br);
        p.r("top", -.03 * br + .06 * wind - .08 * burst, -o.yaw, .03 * sin(t * .55 - 1.2));
        for (int i = 0; i < 7; i++) { double s = sin(t * .8 + i * 2.1); p.r("rootlet" + i, .03 * s + pull * (.3 + .14 * sin(u * 24 + i * 2)), .06 * sin(t * .5 + i) + .12 * pull * sin(u * 19 + i), 0).r("rootlet" + i + "t", .08 * s - .3 * wind, 0, 0); }
        // обличчя
        double blink = t * .21 % 1 < .025 ? 1 : 0, sleepy = (1 - bad) * (1 - joy) * .35 + .25 * hurt * (1 - bad), mouth = .1 + .05 * br + bad * (.35 + .2 * Math.abs(sin(t * 3))) + joy * (.45 + .2 * sin(t * 8)) + wind * .45 + burst * .9;
        p.r("jaw", mouth, 0, 0).r("sway_front", -mouth * .7, 0, .04 * sw);
        for (int e = -1; e <= 1; e += 2) {
            p.t("lid" + e, 0, -3.6 * Math.max(blink, sleepy) + .8 * bad + 1.2 * joy, 0).r("lid" + e, 0, 0, e * (-.3 * Math.max(bad, wind) + .2 * joy + .22 * hurt));
            p.t("eye" + e, glance(o, 2.2, 5) * .5, glance(o, 2.9, 9) * .3, 0).s("eye" + e, 1 + .25 * bad, 1 + .25 * bad - .4 * joy, 1);
        }
        // руки: у спокої звисають, у тривозі тягнуться до вогню, під час удару лише напружуються
        for (int e = -1; e <= 1; e += 2) {
            String n = e < 0 ? "r" : "l"; double help = bad * (1 - hit) * (e < 0 ? 1 : .55);
            p.r("arm_" + n, .08 * sin(t * .9 + e) - 1.5 * help - .3 * help * sin(t * 2.4 + e) + .18 * pull - 2.2 * joy + .03 * heave, 0, e * (.42 + .06 * sin(t * .55 + e) + .25 * help + .16 * pull + .3 * joy) + dance * .2).r("fore_" + n, -.22 - .1 * sin(t * .9 + e - .7) - .6 * help - .25 * pull - .4 * joy, 0, -e * .22 + dance * .15);
            for (int i = 0; i < 4; i++) p.r("twig_" + n + i, (i == 3 ? 1 : -1) * (.1 * sin(t * 1.7 + i) - .35 * pull - .25 * help), 0, .06 * sin(t * 1.3 + i * 2));
        }
        // гілки: гойдаються, від вогню здригаються, згорілі стають вугіллям
        for (int i = 0; i < 8; i++) {
            int s = o.n >> i * 2 & 3; double full = o.in[4 + i], fire = s == 2 ? 1 : s == 1 ? .35 : 0; pop = rise < 1 ? Pix.ez((rise - .45 - i * .045) / .16) * (1 + .25 * sin(cl((rise - .45 - i * .045) / .2) * Math.PI)) : 1;
            double a = .035 * sin(t * .8 + i * 1.3) + .06 * fire * sin(t * 9 + i) - .1 * burst + .08 * wind + .03 * heave + .1 * joy * sin(t * 4.4 + i), k = Math.max(.02, pop);
            p.r("bough" + i, a, 0, .03 * sin(t * .6 + i)).s("bough" + i, k, k, k).r("char" + i, a, 0, 0).r("leaf" + i, .04 * sin(t * 1.1 + i), 0, .05 * sin(t * .9 + i * 2)).s("leaf" + i, .25 + .75 * full, .25 + .75 * full, .25 + .75 * full).r("sway_vine" + i, .16 * sin(t * 1.4 + i) - a * 2, 0, .14 * sin(t * 1.1 + i * 1.7));
            if (s == 3) p.hide("bough" + i); else p.hide("char" + i);
        }
        int left = 0; for (int i = 0; i < 8; i++) if ((o.n >> i * 2 & 3) != 3) left++;
        double cap = Math.max(.02, rise < 1 ? Pix.ez((rise - .8) / .2) : .3 + .7 * left / 8.0); p.s("leafcap", cap, cap * (1 + .02 * br), cap).r("leafcap", 0, 0, .03 * sin(t * .7));
        for (int i = 0; i < 3; i++) if (hurt < .2 + .25 * i) p.hide("notch" + i);
    }

    // ── паросток ───────────────────────────────────────────────────────────
    // in[0] ріст, in[1] страх, in[2] радість; n скільки пелюсток; yaw куди дивиться; jolt — щойно вдарили

    private static void sprout(Pose p, State o) {
        double t = o.t, g = o.in[0], fear = o.in[1], joy = o.in[2], b = sin(t * 1.6), sw = sin(t * 1.1), dance = joy * sin(t * 11);
        double tall = .35 + .65 * g;
        p.s("stem", .8 + .2 * g, tall, .8 + .2 * g).s("stem2", 1, 1, 1).r("stem", .06 * b - .25 * fear + o.jolt.x * .4, 0, .09 * sw + dance * .15 + fear * sin(t * 37) * .04).r("stem2", .07 * sin(t * 1.6 - .6) + .3 * fear, 0, .1 * sin(t * 1.1 - .7) + dance * .2);
        double k = (.72 + .28 * g) / tall; p.s("head", .72 + .28 * g, k, .72 + .28 * g);
        p.r("head", -.05 + .05 * sin(t * 1.6 - 1.2) + .25 * fear + glance(o, 1.4, 5) * .1 * (1 - fear) - .2 * joy, o.yaw + glance(o, 1.8, 9) * .25 * (1 - fear), .1 * sin(t * 1.1 - 1.4) + dance * .2);
        for (int e = -1; e <= 1; e += 2) p.r("palm" + e, 0, e * (.1 * sin(t * 1.3 + e) - 1.0 * fear), e * (.2 * sin(t * 1.6 + e) + .15 + .9 * joy + (joy > .3 ? .5 * sin(t * 16) : 0) + .7 * fear)).s("palm" + e, .5 + .5 * g, 1, .5 + .5 * g);
        for (int i = 0; i < 5; i++) { double open = -.95 + 1.0 * cl(g * 1.5 + .2) * (1 - fear) + .1 * sin(t * 1.6 - 1 + i) + .3 * joy; p.r("petal" + i, open, 0, .04 * sin(t * 2 + i)); if (i >= o.n) p.hide("petal" + i); }
        p.r("sway_leaf", .14 * sin(t * 1.6 - 1.8) + .5 * fear, 0, .14 * sin(t * 1.1 - 2));
    }

    // ── напасники пущі ─────────────────────────────────────────────────────

    /** Лісоруб: сокира на плечі, у стовбур б'є з розвороту двома руками, тоді вириває лезо. */
    private static void cutter(Pose p, State o) {
        double g = o.go, w = o.walk, s = sin(w), br = sin(o.t * 1.5), idle = o.calm();
        stride(p, o, 12, 6.8, 3.4, .5, .09); common(p, o, 1.2); alive(p, o, 12, 1);
        p.t("body", s * .8 * g, br * .1, 0).r("body", .1 + .1 * g + br * .015, s * .24 * g, s * .1 * g).r("head", -.08, -s * .18 * g, -s * .07 * g).r("sway_front", br * .04, 0, 0);
        p.r("arm_r", -.7 + s * .16 * g, 0, -.16).r("fore_r", -1.7 + br * .03, 0, 0).r("axe", .3, 0, 0).r("arm_l", s * -.8 * g + .05, 0, .16).r("fore_l", -.35 - .5 * g, 0, 0);
        if (o.swung < 2) {
            double u = o.swung, k = key(u, 0, 0, .12, 1, 1.5, 1, 2, 0), c = key(u, 0, -.3, .32, -1, .46, .9, .56, 1, .95, 1, 1.15, .35, 2, -.1), pull = key(u, .75, 0, .95, 1, 1.12, 0);
            p.to("arm_r", k, -1.35 - .35 * Math.max(0, -c), -.15 + .5 * c, -.25).to("fore_r", k, -.35 - .5 * Math.max(0, -c), 0, 0).to("arm_l", k, -1.3 - .3 * Math.max(0, -c), -.95 + .4 * c, .1).to("fore_l", k, -.55, 0, 0).r("axe", -.3 * k, 0, 1.45 * k);
            p.r("body", .16 * k, .95 * c * k, -.08 * c * k).r("head", 0, -.8 * c * k, 0).t("body", 0, -1.4 * k, (1.2 * Math.max(0, c) - 1.5 * pull) * k).r("body", -.16 * pull, sin(u * 34) * .06 * pull, 0).r("sway_front", -.35 * Math.max(0, c) * k, 0, .3 * c * k);
        }
        double u = o.habit(0, 3, 4.4, 2.6), k = bell(u);                                         // плює на долоні й розтирає
        if (u >= 0) p.to("arm_l", k, -1.1, -.75, 0).to("fore_l", k, -1.3 + sin(u * 36) * .2, 0, 0).to("arm_r", k, -1.05, .6, 0).to("fore_r", k, -1.3 - sin(u * 36) * .2, 0, 0).r("head", .35 * k, 0, 0);
        u = o.habit(1, 3, 4.4, 2.8); k = bell(u);                                                // витирає чоло
        if (u >= 0) p.to("arm_l", k, -2.35, -.6 + sin(u * 9) * .4, .1).to("fore_l", k, -1.45, 0, 0).r("head", -.12 * k, sin(u * 9) * .15 * k, 0);
        u = o.habit(2, 3, 4.4, 2.6); k = bell(u);                                                // міряє дерево оком і киває
        if (u >= 0) p.r("head", -.45 * k + key(u, .55, 0, .65, .3, .75, 0, .85, .3, .95, 0), .1 * k, .12 * k).r("body", -.08 * k, 0, 0);
        for (int e = -1; e <= 1; e += 2) p.r("ear" + e, 0, 0, e * (Math.max(0, o.up.x) * .5 + .05 * sin(o.t * 2 + e)) + s * .15 * g);
        fall(p, o, 5.5);
    }

    /** Палій: дріботить зігнутий під піччю; move 1 — розкручує горщик і кидає. */
    private static void ember(Pose p, State o) {
        double g = o.go, w = o.walk * 1.15, s = sin(w), br = sin(o.t * 2.3), real = o.walk;
        o.walk = w; stride(p, o, 12, 5.6, 3, 1.2, .05); o.walk = real; common(p, o, 1); alive(p, o, 12, 1.3);
        p.r("body", .3 + .08 * g + br * .02, s * .14 * g, s * .09 * g).r("head", -.28 + br * .03, 0, (Pix.rnd((int) (o.t * 1.5), 7) > .75 ? .2 : 0)).r("sway_sack", 0, 0, -s * .06 * g).s("fume", 1, 1 + .15 * sin(o.t * 5), 1);
        p.r("arm_r", -1.0 + s * .12 * g, .1, -.1).r("fore_r", -.85 + br * .04, 0, 0).r("pot", 1.85 - s * .1 * g, 0, 0).r("arm_l", -.75 - s * .3 * g, -.5, .1).r("fore_l", -1.05, 0, 0);
        if (o.move == 1 && o.s < 2.4) {
            double u = o.s, wind = key(u, 0, 0, .35, 1, .85, 1, 1, 0), go = key(u, .85, 0, 1.02, 1, 1.35, 1, 1.8, 0), grab = key(u, 1.4, 0, 1.75, 1, 2.1, 1, 2.4, 0), spin = sin(u * 17) * wind;
            p.r("arm_r", -1.7 * wind + .2 * go, .4 * spin, -.3 * wind).r("fore_r", .3 * wind + .7 * go, .5 * spin, 0).r("body", -.5 * wind + .5 * go, -.5 * wind + .6 * go, 0).t("body", 0, -1.2 * go, 2 * go - 1.4 * wind).r("head", -.1 * wind - .3 * go, .35 * wind - .4 * go, 0).r("arm_l", -.6 * wind, 0, .5 * wind);
            p.to("arm_r", grab, .9, 0, -.6).to("fore_r", grab, -1.2, 0, .8);                        // дістає з печі новий
            if (u > 1 && u < 1.75) p.hide("pot");
        }
        double u = o.habit(0, 3, 4, 2.6), k = bell(u);                                            // роздмухує вогник у горщику
        if (u >= 0) p.to("arm_r", k, -1.35, .35, 0).to("fore_r", k, -1.15, 0, 0).to("arm_l", k, -1.35, -.5, 0).to("fore_l", k, -1.0, 0, 0).r("head", .3 * k + sin(u * 16) * .06 * k, 0, 0).r("pot", .55 * k, 0, 0);
        u = o.habit(1, 3, 4, 2.4); k = bell(u);                                                   // чухається: пече спину
        if (u >= 0) p.to("arm_l", k, .9, 0, .5).to("fore_l", k, -1.6 + sin(u * 44) * .2, 0, -.6).r("body", -.2 * k, sin(u * 44) * .04 * k, .08 * k).r("sway_sack", sin(u * 44) * .06 * k, 0, 0);
        u = o.habit(2, 3, 4, 2.6); k = bell(u);                                                   // хихоче
        if (u >= 0) { double h = Math.abs(sin(u * 30)); p.r("head", -.25 * k + h * .15 * k, 0, .15 * k).t("body", 0, h * .7 * k, 0).r("arm_l", -.3 * k, 0, 0); }
        fall(p, o, 5);
    }

    /** Жаровик: молот у правиці, лівиця — міхи. move 1 удар об землю, 2 струмінь вогню, 3 ревіння й кидок горщиків. */
    private static void chief(Pose p, State o) {
        double g = o.go, a = o.angry, w = o.walk * .8, s = sin(w), br = sin(o.t * 1.2), real = o.walk, step = Math.pow(Math.max(0, Math.cos(w * 2 + .4)), 3) * g, u = o.s;
        o.walk = w; stride(p, o, 12, 6, 3, .8 + step * .8, .1); o.walk = real; common(p, o, 2.4); alive(p, o, 12, .75);
        p.t("body", s * 1.2 * g, br * .15, 0).r("body", .1 + .12 * g + .08 * a + br * .02, s * .2 * g, s * .13 * g).s("body", 1 + br * .012, 1, 1 + br * .02).r("head", -.1 - .1 * g, -s * .16 * g, -s * .09 * g);
        p.r("arm_r", -.5 - .4 * a + s * .3 * g, 0, -.24).r("fore_r", -1.0 - .2 * a, 0, 0).r("axe", .2, 0, 0).r("arm_l", -.35 - s * .4 * g - .5 * a, 0, .26).r("fore_l", -.75 - .2 * a + br * .05, 0, 0);
        if (o.move == 1 && u < 1.9) {
            double k = key(u, 0, 0, .15, 1, 1.5, 1, 1.9, 0), wind = key(u, 0, 0, .55, 1, .85, 1.08, .98, 0), hit = key(u, .85, 0, 1.0, 1, 1.45, 1, 1.9, 0);
            p.to("arm_r", k, -.6 - 2.5 * wind - .1 * hit, .25, .1).to("fore_r", k, -.3 - .7 * wind, 0, 0).to("arm_l", k, -.6 - 2.4 * wind - .2 * hit, -.35, 0).to("fore_l", k, -.6 - .5 * wind, 0, 0);
            p.r("body", -.42 * wind + .75 * hit, 0, 0).t("body", 0, 1.2 * wind - 3.4 * hit, -1.5 * wind + 3 * hit).r("head", .25 * wind - .55 * hit, 0, 0).r("leg_r", -.5 * hit, 0, 0).r("shin_r", .9 * hit, 0, 0).r("leg_l", -.3 * hit, 0, 0).r("shin_l", .8 * hit, 0, 0).t("root", 0, wind > .9 && u > .75 ? 2 : 0, 0);
            if (u > 1 && u < 1.3) p.t("root", 0, Math.abs(sin((u - 1) * 60)) * (1.3 - u) * 3, 0);
        } else if (o.move == 2 && u < 3.6) {
            double k = key(u, 0, 0, .3, 1, 3.2, 1, 3.6, 0), in = key(u, 0, 0, .8, 1, 1, 0), blow = key(u, .9, 0, 1.05, 1, 3.1, 1, 3.4, 0), sh = sin(u * 50) * .04 * blow;
            p.to("arm_l", k, -1.45 + .35 * in + sh, -.25 + sin(u * 2.6) * .12 * blow, 0).to("fore_l", k, -.1 - .7 * in, 0, 0).to("arm_r", k, -1.0, .75, 0).to("fore_r", k, -1.2 + .4 * in, 0, 0).r("body", -.25 * in + .22 * blow + sh, .35 * k + sin(u * 2.6) * .1 * blow, 0).t("body", 0, -1.2 * k, -2 * in + 1.2 * blow).s("fore_l", 1 + .16 * in, 1 - .1 * in + sh, 1 + .16 * in).r("head", .1 * blow, -.35 * k, 0);
        } else if (o.move == 3 && u < 2.4) {
            double k = key(u, 0, 0, .25, 1, 2, 1, 2.4, 0), roar = key(u, .2, 0, .4, 1, 1.0, 1, 1.2, 0), go = key(u, .9, 0, 1.1, 1, 1.6, 1, 2.2, 0);
            p.to("arm_r", k, -1.6 * roar - 1.8 * go, 0, -1.0 * roar - .2 * go).to("fore_r", k, -.9 * roar - .2, 0, 0).to("arm_l", k, -.8 * roar - 2.1 * go, 0, 1.1 * roar + .2 * go).to("fore_l", k, -.9 * roar - .1, 0, 0).r("body", -.32 * roar + .3 * go, 0, 0).r("head", -.5 * roar + .1 * go + sin(u * 44) * .05 * roar, 0, 0);
        } else if (o.swung < .95) {
            double q = o.swung / .95, c = key(q, 0, -.45, .22, 1, .5, 1.1, 1, 0), k = bell(cl(q * .9 + .1)); boolean r = o.hits % 2 == 0;
            p.to("arm_r", k, r ? -2.7 + 2.3 * cl(c) : -1.3, r ? 0 : 1.1 - 1.9 * c, -.15).to("fore_r", k, -.5 + .3 * cl(c), 0, 0).r("body", .4 * c * k, (r ? .5 : -.9 + 1.7 * c) * k, 0).t("body", 0, -1.4 * cl(c) * k, 2 * cl(c) * k).r("head", -.25 * c * k, -.35 * k, 0);
        }
        double h = o.move == 0 ? o.habit(0, 2, 4.8, 3) : -1, k = bell(h);                          // роздмухує міхи, з труб іде дим
        if (h >= 0) p.to("arm_l", k, -1.0, -.7, 0).to("fore_l", k, -.9 + sin(h * 24) * .25, 0, 0).to("arm_r", k, -1.0, .6, 0).to("fore_r", k, -1.1 - sin(h * 24) * .2, 0, 0).r("body", sin(h * 24) * .05 * k, 0, 0);
        h = o.move == 0 ? o.habit(1, 2, 4.8, 2.8) : -1; k = bell(h);                              // б'є молотом об нагрудник
        if (h >= 0) { double q = Math.abs(sin(h * 19)); p.to("arm_r", k, -1.05 + .4 * q, .8, 0).to("fore_r", k, -1.0 - .45 * q, 0, 0).r("body", (1 - q) * -.06 * k, 0, 0).r("head", -.3 * k, 0, 0); }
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
