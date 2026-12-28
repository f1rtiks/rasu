package ua.rasy.client.scene;

import net.minecraft.util.Mth;
import ua.rasy.client.scene.Moves.*;

import static ua.rasy.client.scene.Moves.*;

/** Рухи Автомата і його майстерні: песик Гвинтик, ящик-стрибунець, іржаві жуки, турель, Дзиґар і ті, хто йде гасити котел. Машини рухаються ривками, із цоканням. */
final class CogMoves {
    /** Прийоми Дзиґаря, ті самі числа, що на сервері. */
    static final int HAMMER = 1, SWEEP = 2, BIRDS = 3, LEAP = 4, STUCK = 5, DOWN = 6, WAKE = 7, REWIND = 8;

    /** Хід годинника: коротко зривається з місця, тоді стоїть. Повертає пройдений шлях у клацаннях. */
    static double tick(double t) { double k = Math.floor(t), u = t - k; return k + key(u, 0, 0, .22, 1.12, .34, 1); }
    /** Шестерня поперек моделі: крутяться обидві її пластини. */
    static void spin(Pose p, String gear, double a) { p.r(gear + "_0", 0, 0, a).r(gear + "_1", 0, 0, a); }

    // ── Гвинтик ────────────────────────────────────────────────────────────

    /** o.n — що робить (Look.PUP); in[0] — скільки заведено, in[1] копає, in[2] крутить млин, in[3] радіє, in[4] заводить гравця. */
    static void pup(Pose p, State o) {
        double t = o.t, w = o.walk * 1.7, up = o.in[0], g = o.go * up, dig = o.in[1], mill = o.in[2], glad = o.in[3], wind = o.in[4], limp = 1 - up, br = sin(t * 3), hop = Math.abs(sin(t * 7)) * glad;
        double run = Math.max(g, mill), f = mill > .5 ? t * 13 : w;
        for (int i = 0; i < 4; i++) {
            double a = f + (i == 0 || i == 3 ? 0 : Math.PI);
            p.r("leg" + i, Math.cos(a) * .7 * run + (i < 2 ? -.6 : .35) * glad * hop, 0, (i % 2 == 0 ? -1 : 1) * .5 * limp * (i < 2 ? 1 : .6)).t("leg" + i, 0, Math.max(0, -sin(a)) * 1.6 * run, 0).r("paw" + i, -Math.cos(a) * .4 * run, 0, 0);
            if (i < 2) p.r("leg" + i, (-1.0 + sin(t * 22 + i * Math.PI) * .7) * dig, 0, 0).to("leg" + i, wind, -1.9 + sin(t * 9 + i * 2) * .35, 0, 0);
        }
        double rear = wind;
        p.t("root", 0, hop * 4 + Math.abs(sin(w)) * 1.2 * g - 1.6 * limp - .8 * dig, 0).r("body", .16 * dig - .75 * rear - .3 * hop * glad + sin(w * 2) * .06 * g, sin(t * 11) * .07 * dig + sin(t * 14) * .16 * glad, .12 * limp + sin(t * 9) * .06 * mill).t("body", 0, 1.6 * rear, 0);
        p.r("neck", .75 * limp + .35 * dig + .3 * rear + br * .04 * up, 0, 0).r("head", .3 * limp + .15 * dig + o.pitch * .5 * up + sin(t * 7) * .1 * glad, (o.yaw * .8 + glance(o, 1.2, 4) * .5 * o.calm() * (1 - dig)) * up, glance(o, 1.9, 9) * .28 * o.calm() * up + .2 * limp).r("jaw", .08 + (.4 * hop + .25 * Math.max(0, sin(t * 6)) * glad) * up + .12 * limp, 0, 0);
        for (int e = -1; e <= 1; e += 2) p.r("sway_ear" + e, o.drag.x * .6 + .5 * g + .2 * dig, 0, e * (-.9 * limp + br * .06 * up + .35 * hop + Math.max(0, glance(o, .8, 21 + e)) * .4 * o.calm()) + o.side.x * .3).r("tip" + e, .5 * limp + sin(t * 5 + e) * .12 * up - .5 * hop, 0, 0);
        double wag = up * (.25 + .5 * glad + .3 * wind) * (1 - .3 * g);
        for (int i = 0; i < 5; i++) p.r("tail" + i, (i == 0 ? .7 : .22) * limp + sin(t * 6 - i) * .05 * up, 0, sin(t * (9 + 6 * glad) - i * .8) * wag);
        p.r("key", 0, (up > .95 ? tick(t * 3) : up * 7.5) * .9, 0).r("lens", 0, 0, 0).t("lens", 0, 0, Math.max(0, sin(t * 1.3)) * .7 * up);
        double q = o.habit(0, 3, 3.4, 2.4), k = bell(q) * up * (1 - glad) * (1 - dig) * (1 - mill);               // чухає вухо задньою лапою
        if (k > 0) p.r("leg3", -1.9 * k + sin(q * 60) * .3 * k, 0, .5 * k).r("head", .1 * k, 0, .5 * k + sin(q * 60) * .06 * k).r("body", -.25 * k, 0, 0).t("body", 0, -.5 * k, 0);
        q = o.habit(1, 3, 3.4, 2.6); k = bell(q) * up * (1 - glad) * (1 - dig) * (1 - mill);                      // ганяється за хвостом
        if (k > 0) p.r("root", 0, Pix.ez(q) * 12.566, 0).r("head", 0, .8 * k, 0);
        q = o.habit(2, 3, 3.4, 2.4); k = bell(q) * up * (1 - glad) * (1 - dig) * (1 - mill);                      // припадає на передні: гратися!
        if (k > 0) p.r("body", .35 * k, 0, 0).r("leg0", -1.0 * k, 0, 0).r("leg1", -1.0 * k, 0, 0).t("root", 0, -.8 * k, 0).r("neck", -.4 * k, 0, 0).r("sway_ear1", 0, 0, .3 * k * sin(q * 30));
    }

    /** Ящик-стрибунець: in[0] — летить, in[1] — розкритий, in[2] — боїться. */
    static void jack(Pose p, State o) {
        double t = o.t, fly = o.in[0], open = o.in[1], fear = o.in[2], br = sin(t * 2.4), sq = .55 + .08 * br + .75 * fly - .12 * fear * Math.abs(sin(t * 15)) + .35 * open;
        for (int i = 0; i < 4; i++) p.t("coil_" + i, 0, (sq - 1) * 2 * i, 0);
        p.t("body", 0, (sq - 1) * 8, 0).r("body", sin(t * 11) * .12 * fly, glance(o, .7, 3) * .5 * (1 - fly), sin(t * 1.9) * .06 + sin(t * 33) * .03 * fear).r("lid", -2.3 * open - Math.max(0, sin(t * 21)) * .14 * Math.max(fear, fly) - Math.max(0, sin(t * 1.6) - .8) * .5, 0, 0).r("crank", t * (2 + 9 * open), 0, 0);
        if (open < .03) { p.hide("jack"); return; }
        double wob = sin(t * 13) * Math.exp(-o.s * 1.3), out = key(o.s, 0, .1, .16, 1.35, .32, .85, .5, 1.05, .7, 1);
        for (int i = 0; i < 5; i++) p.t("jack_" + i, 0, (out - 1) * 3 * i, 0);
        p.r("jack", .3 * wob, 0, sin(t * 11) * .35 * Math.exp(-o.s)).t("clown", 0, (out - 1) * 15, 0).r("clown", -.2 * wob, sin(t * 5) * .4, sin(t * 9) * .2).r("horn1", 0, 0, sin(t * 13) * .3).r("horn-1", 0, 0, sin(t * 13 + 2) * .3);
    }

    // ── іржавий жук ────────────────────────────────────────────────────────

    static void mite(Pose p, State o) {
        double t = o.t, g = o.go, a = o.angry, w = o.walk * 2.4, br = sin(t * 2.6), jump = o.swung < .5 ? key(o.swung / .5, 0, -.4, .3, 1, 1, 0) : 0, gnaw = (1 - g) * (1 - a), buzz = Math.max(a * Math.max(0, sin(t * 3.1)), o.air);
        p.t("root", 0, .3 * br + Math.max(0, jump) * 3, 3 * jump).r("root", -.12 * a - .35 * jump + .12 * gnaw * Math.max(0, sin(t * 9)), sin(w) * .1 * g, sin(t * 21) * .02).r("head", o.pitch * .5 + .1 * sin(t * 13) * gnaw - .2 * a, o.yaw * .5 + glance(o, .9, 5) * .35 * o.calm(), 0);
        for (int e = -1; e <= 1; e += 2) {
            p.r("jaw" + e, 0, e * (.18 + .3 * Math.max(0, sin(t * (9 + 8 * a) + .4))), 0).r("wing" + e, -.25 * buzz, e * .25 * buzz, e * (.35 * buzz + sin(t * 60) * .14 * buzz + .04 * br)).r("sway_feel" + e, sin(t * 7 + e * 2) * .3, 0, sin(t * 5 + e) * .2);
        }
        for (int i = 0; i < 6; i++) { int e = i < 3 ? -1 : 1, j = i % 3; double f = w + (j + (e > 0 ? 1 : 0)) % 2 * Math.PI, lift = Math.max(0, -sin(f)) * g + Math.max(0, sin(t * 4 + i * 2.1) - .85) * 3 * (1 - g); p.r("leg" + i, 0, Math.cos(f) * .4 * g, 0).r("hip" + i, 0, 0, e * lift * .5).r("foot" + i, 0, 0, e * lift * .2); }
        if (o.dead > 0) { double b = Pix.ez(cl(o.dead * 1.5)); p.r("root", 0, 0, 3.1 * b).t("root", 0, 5 * sin(b * 3.14) + 5 * b, 0); for (int i = 0; i < 6; i++) p.r("hip" + i, 0, 0, (i < 3 ? -1 : 1) * .9 * b); }
    }

    // ── вартова турель ─────────────────────────────────────────────────────

    /** in[0] помітила, in[1] зламана, in[2] відбій від пострілу; поворот голови дає сцена через o.yaw. */
    static void sentry(Pose p, State o) {
        double t = o.t, alert = o.in[0], dead = o.in[1], kick = o.in[2], b = dead > 0 ? key(o.s, 0, 0, .25, -.25, .7, 1.12, .95, .94, 1.2, 1) : 0;
        p.r("head", sin(t * 1.7) * .05 * (1 - alert) * (1 - dead) - .12 * kick + .7 * b, o.yaw, .35 * b + sin(t * 40) * .02 * alert).t("head", 0, -3 * b, -2 * kick).t("root", 0, -4.5 * b, 0);
        p.r("lid", .25 + .1 * sin(t * 2.3) - .55 * alert + .5 * b, 0, 0).t("lens", 0, 0, sin(t * 2.6) * .5 * (1 - alert) + 1.6 * alert - 2 * b).r("horn", 0, sin(t * 3) * .4 * (1 - dead), .2 * sin(t * 34) * alert);
        for (int e = -1; e <= 1; e += 2) p.r("gun" + e, sin(t * 1.9 + e) * .06 * (1 - alert) + 1.1 * b, 0, 0).t("gun" + e, 0, 0, -3 * kick);
        for (int i = 0; i < 3; i++) p.r("leg" + i + "b", -.32 * b, 0, 0);
        p.r("ring", 0, -o.yaw, 0);
        if (dead > .5) p.hide("spring"); else for (int i = 0; i < 5; i++) p.t("spring_" + i, 0, i * .35 * sin(t * 4), 0);
    }

    // ── Дзиґар ─────────────────────────────────────────────────────────────

    /** in[0] — спить, in[1] — обличчя світиться; o.n — скільки обертів заводу лишилося. Усе цокає: кроки, голова, ключ. */
    static void dzyhar(Pose p, State o) {
        double t = o.t, u = o.s, w = o.walk * .55, g = Math.min(1, o.go * 1.5), s = sin(w), sleep = o.in[0], len = 17, live = 1 - sleep, clock = tick(t * 2);
        double up = 0, down = 0, wide = 0, open = 0, crouch = 0, air = 0, land = 0, loose = 0, wake = 1, rewind = 0, tug = 0;
        switch (o.move) {
            case HAMMER -> { up = key(u, 0, 0, .5, 1, .88, 1.06, 1.02, 0); down = key(u, .9, 0, 1.04, 1, 9, 1); }
            case STUCK -> { down = key(u, 0, 1, 2.6, 1, 2.8, 0); tug = down * Math.max(0, sin(u * 7)); }
            case SWEEP -> wide = key(u, 0, 0, .5, 1, 3.8, 1, 4.2, 0);
            case BIRDS -> open = key(u, 0, 0, .5, 1, 2.9, 1, 3.3, 0);
            case LEAP -> { crouch = key(u, 0, 0, .45, 1, .64, 1.05, .72, 0); air = key(u, .66, 0, .8, 1, 1.5, 1, 1.6, 0); land = key(u, 1.55, 0, 1.65, 1, 2.1, 1, 2.6, 0); }
            case DOWN -> loose = key(u, 0, 0, .7, 1, 9, 1);
            case REWIND -> { rewind = key(u, 0, 1, 1.5, 1, 1.8, 0); loose = key(u, 0, 1, .5, 0); }
            case WAKE -> wake = key(u, 0, 0, .7, .1, 1.4, .55, 1.6, .45, 2.4, 1.05, 2.8, 1);
            default -> { }
        }
        double lie = Math.max(sleep, 1 - wake), quiet = live * (1 - loose), br = sin(t * 1.4) * quiet;
        double low = .9 + 8.5 * lie + 3.4 * down + 5.5 * crouch + 6 * land + 4.5 * loose + 2 * wide - 1.2 * up, stomp = Math.pow(Math.abs(Math.cos(w)), 6) * g, shake = sin(t * 47) * (.012 * tug + .014 * rewind + (o.move == WAKE ? .02 * (1 - cl(u / 2.4)) : 0));
        for (int e = -1; e <= 1; e += 2) {
            String n = e < 0 ? "r" : "l"; double f = w + (e < 0 ? 0 : Math.PI);
            p.t("leg_" + n, 0, -low, 0);
            leg(p, "leg_" + n, "shin_" + n, 8, 9, len - low, Math.cos(f) * 6.5 * g + 1 + 4 * lie - 4 * air * e, Math.max(0, -sin(f)) * 4 * g + (5 + 2 * e) * air);
            p.r("leg_" + n, 0, 0, .06 * e + .14 * e * (down + land + wide + lie * .5));
            double sw = Math.cos(f + Math.PI) * .45 * g;
            p.r("arm_" + n, -.1 - sw - .05 * br, 0, e * (.09 + .02 * br)).r("fore_" + n, -.25, 0, 0);
            p.to("arm_" + n, lie, -.22, 0, e * .1).to("fore_" + n, lie, -.15, 0, 0).to("arm_" + n, loose, .12 + sin(t * 2.2 + e) * .06, 0, e * .1).to("fore_" + n, loose, -.12 + sin(t * 2.2 + e - .7) * .1, 0, 0);
            p.to("arm_" + n, crouch, .7, 0, e * .25).to("fore_" + n, crouch, -.5, 0, 0).to("arm_" + n, air, -2.5, 0, e * .35).to("fore_" + n, air, -.4, 0, 0).to("arm_" + n, land, -.9, 0, e * .15).to("fore_" + n, land, -.1, 0, 0);
            p.to("arm_" + n, open, -.25, 0, e * .55).to("fore_" + n, open, -.7, 0, 0);
            p.to("arm_" + n, rewind, .95, 0, e * .22).to("fore_" + n, rewind, -1.35 + sin(t * 14 + e * 1.5) * .3, 0, 0);                    // сам докручує ключ за спиною
        }
        p.to("arm_r", up, -2.75, 0, -.08).to("fore_r", up, -.45, 0, 0).to("arm_r", down, -1.1 + .12 * tug, 0, .05).to("fore_r", down, -.05, 0, 0).to("arm_l", up, -.5, 0, .35).to("arm_l", down, -.6 - .3 * tug, 0, .25).to("fore_l", down, -.8, 0, 0);
        double turn = o.move == SWEEP && u > .7 ? Math.toRadians(ua.rasy.folk.craft.CogTrials.sweep((u - .7) * 20)) : 0;
        p.to("arm_l", wide, -.35, 0, 1.0).to("fore_l", wide, -.1, 0, .2).to("arm_r", wide, -.3, 0, -.45).to("fore_r", wide, -.9, 0, 0);
        p.t("hips", 0, -low - stomp * .8 + .3 * br, 2.4 * down - 2 * up).r("hips", 0, s * .1 * g, s * .08 * g + shake).r("root", 0, -turn * wide * (u < 3.8 ? 1 : 0), 0);
        p.r("body", .08 + .08 * g + .42 * lie - .34 * up + .62 * down - .14 * tug + .3 * crouch - .2 * air + .45 * land + .5 * loose + .22 * wide - .22 * open + o.jolt.x * .02, -s * .12 * g + shake, shake + sin(t * 2.2) * .05 * loose + o.jolt.x * .02).s("body", 1 + .012 * br, 1 - .03 * stomp, 1 + .012 * br);
        double jerk = (Pix.rnd((int) Math.floor(clock), o.id % 71) - .5) * .5 * o.calm() * quiet;
        p.r("head", -.06 + .45 * lie + .3 * up - .4 * down - .25 * crouch - .3 * land + .55 * loose + .2 * open + o.pitch * .4 * quiet, (o.yaw * .7 + jerk) * quiet * (1 - wide), .3 * loose * sin(t * 2.2 - .6) + .1 * jerk).t("head", 0, .5 * Math.max(0, br) - 1.2 * loose, 0).r("jaw", .05 + .4 * up + .25 * down + .5 * loose + .5 * open * Math.max(0, sin(u * 16)) + .1 * Math.max(0, sin(t * 6.283)) * quiet, 0, 0);
        p.r("roof", 0, 0, sin(t * 2.6) * .02 * g).t("roof", 0, .7 * stomp + .9 * down * cl(1.4 - u) + 1.2 * land, 0).r("vane", 0, sin(t * .7) * 1.4 + wide * t * 6, 0);
        double fast = o.move == REWIND ? -t * 9 : loose > .5 ? 0 : clock;
        p.r("hand1", 0, 0, -fast * .5236).r("hand2", 0, 0, -fast * .0436 - 1).r("key", 0, 0, o.move == REWIND ? -t * 7 : loose > .05 ? t * 16 * cl(1.2 - u) : lie > .5 ? 0 : tick(t * 1.4) * .7854);
        spin(p, "waist", -clock * .3 * quiet + turn); spin(p, "joint_r", clock * .4 * quiet + 2.6 * up); spin(p, "joint_l", -clock * .4 * quiet + turn);
        for (int e = -1; e <= 1; e += 2) p.r("door" + e, 0, e * (2.0 * open + .8 * loose * (.6 + .4 * sin(t * 3 + e))), 0);
        double q = o.habit(0, 2, 5, 2.6), k = o.move > 0 || lie > .1 ? 0 : bell(q);                                                                              // стукає молотом об землю в такт
        if (k > 0) p.to("arm_r", k, -.55 - .4 * Math.max(0, sin(q * 26)), 0, 0).r("head", .1 * k * sin(q * 26), 0, 0);
        q = o.habit(1, 2, 5, 2.6); k = o.move > 0 || lie > .1 ? 0 : bell(q); if (k > 0) p.r("head", -.2 * k, Pix.ez(q) * 6.283, 0);                              // голова обертається навколо осі
        if (o.dead > 0) { double a = Pix.ez(cl(o.dead * 1.6)); p.t("hips", 0, -8 * a, 0).r("body", .6 * a, 0, .3 * a).r("head", .7 * a, .5 * a, .4 * a).t("roof", 3 * a, 5 * sin(a * 3.14), 0).r("roof", 0, 0, .5 * a).r("arm_r", .3 * a, 0, -.2 * a).r("arm_l", .3 * a, 0, .2 * a).r("leg_r", -.7 * a, 0, -.3 * a).r("leg_l", -.5 * a, 0, .3 * a).r("shin_r", 1.2 * a, 0, 0).r("shin_l", .9 * a, 0, 0); }
    }

    // ── ті, хто гасить котел ───────────────────────────────────────────────

    /** Іржавець човгає, коліна заїдають, раз у раз його смикає. */
    static void rustman(Pose p, State o) {
        double g = o.go, a = o.angry, w = o.walk * .9, s = sin(w), br = sin(o.t * 1.2), real = o.walk, jam = Pix.rnd((int) (o.t * 1.7), o.id % 61) > .7 ? sin(o.t * 39) * .09 : 0;
        o.walk = w; stride(p, o, 12, 5.5, 2, .8, .1); o.walk = real; common(p, o, 1.8); alive(p, o, 12, .7);
        p.r("body", .22 + .1 * g + br * .02, s * .2 * g + jam, s * .12 * g).r("head", -.12, jam * 1.4, .12 + jam);
        p.r("arm_r", -.35 - .95 * a + s * .3 * g, 0, -.08).r("fore_r", -.45 - .3 * a + jam, 0, 0).r("arm_l", -.1 - s * .4 * g - .7 * a, 0, .1).r("fore_l", -.3 - .4 * a, 0, 0).r("hook", sin(o.t * 2) * .15, 0, 0);
        if (o.swung < .8) { double u = o.swung / .8, c = key(u, 0, -.5, .25, 1, .5, 1.05, 1, 0), k = bell(cl(u * .9 + .1)); p.to("arm_r", k, -2.4 + 1.9 * cl(c), .1, -.05).to("fore_r", k, -.7 + .5 * cl(c), 0, 0).r("body", .4 * c * k, -.35 * c * k, 0); }
        double q = o.habit(0, 2, 4.2, 2.6), k = bell(q);                                              // лупить себе по шолому: щось заклинило
        if (k > 0) p.to("arm_l", k, -1.95 - .25 * Math.max(0, sin(q * 32)), -.1, .3).to("fore_l", k, -1.0, 0, 0).r("head", 0, 0, -.1 * k * Math.max(0, sin(q * 32)));
        q = o.habit(1, 2, 4.2, 2.8); k = bell(q); if (k > 0) p.to("arm_r", k, -1.2, -.2, 0).to("fore_r", k, -1.1, sin(q * 14) * .5, 0).r("head", .25 * k, .2 * k, 0);       // роздивляється гак
        fall(p, o, 5.5);
    }

    /** Клепальник цілиться з ліктя, гвинт за раз; після пострілу його відкидає. */
    static void riveter(Pose p, State o) {
        double g = o.go, a = o.angry, s = sin(o.walk), br = sin(o.t * 2), kick = o.swung < .5 ? key(o.swung / .5, 0, 1, 1, 0) : 0;
        stride(p, o, 13, 6.5, 3, .3, .05); common(p, o, 1); alive(p, o, 13, 1.2);
        p.r("body", .06 + .1 * g - .14 * kick, s * .1 * g - .22 * a, 0).r("head", .04 * a, .18 * a, glance(o, 1.4, 7) * .15 * o.calm()).r("jaw", .1 + .18 * Math.max(0, sin(o.t * 8)), 0, 0);
        p.r("arm_r", -.45 + s * .3 * g, 0, -.05).r("fore_r", -.75, 0, 0).r("arm_l", -.35 - s * .3 * g, .1, .05).r("fore_l", -.8, 0, 0);
        p.to("arm_r", a, -1.3 + o.pitch + .25 * kick, .12, -.04).to("fore_r", a, -.22 - .5 * kick, 0, 0).to("arm_l", a, -1.2 + o.pitch, .5, 0).to("fore_l", a, -.55, 0, 0);
        double q = o.habit(0, 2, 3.8, 2.8), k = bell(q);                                              // підкручує балон за спиною
        if (k > 0) p.to("arm_l", k, .55, 0, .3).to("fore_l", k, -1.3 + sin(q * 34) * .2, 0, 0).r("head", 0, .7 * k, 0);
        q = o.habit(1, 2, 3.8, 2.4); k = bell(q); if (k > 0) p.to("arm_r", k, -1.5, -.15, 0).to("fore_r", k, -.85, sin(q * 20) * .3, 0).r("head", -.1 * k, 0, .15 * k);     // заглядає в дуло
        fall(p, o, 6);
    }

    /** Казанок дрібоче, кришка підскакує; перед вибухом роздувається. */
    static void pop(Pose p, State o) {
        double t = o.t, g = o.go, z = o.swell, w = o.walk * 1.5, br = sin(t * 2.4), rattle = Math.max(z, .25 * Math.max(0, sin(t * 1.3)));
        p.t("root", 0, Math.abs(sin(w)) * 1.6 * g, 0).r("body", .08 * g + o.pitch * .2, sin(w) * .1 * g + glance(o, 1.3, 5) * .35 * o.calm(), sin(w) * .16 * g + Math.tanh(2 * sin(t * 2)) * .06 * (1 - g) + sin(t * 50) * .05 * z).s("body", 1 + .24 * z + .012 * br, 1 + .1 * z - .012 * br, 1 + .24 * z + .012 * br);
        p.r("lid", -Math.abs(sin(t * (14 + 24 * z))) * (.1 + .5 * z) * rattle * 2, 0, 0).t("lid", 0, 2.2 * z * Math.abs(sin(t * 31)), 0).r("spout", 0, 0, -.2 * z + sin(t * 3) * .05).r("handle", 0, 0, sin(w * 2) * .1 * g);
        for (int i = 0; i < 4; i++) { double f = w + (i == 0 || i == 3 ? 0 : Math.PI); p.r("foot" + i, Math.cos(f) * .7 * g, 0, 0).t("foot" + i, 0, Math.max(0, -sin(f)) * 1.8 * g + Math.max(0, sin(t * 5 + i * 1.6) - .8) * 3 * (1 - g), 0); }
        if (o.dead > 0) { double b = Pix.ez(cl(o.dead * 1.4)); p.r("root", 0, 0, 1.5 * b).t("root", -4 * b, 6 * b, 0).r("lid", -2 * b, 0, 0); }
    }

    private CogMoves() {}
}
