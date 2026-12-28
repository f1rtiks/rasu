package ua.rasy.client.scene;

import ua.rasy.client.scene.Moves.*;

import static ua.rasy.client.scene.Moves.*;

/** Рухи зими й вогню: паливода, завійниця, жаринка, Сніжинка й Жаровар. */
final class FrostMoves {
    static final int FAN = 1;
    /** Прийоми Жаровара. */
    static final int SMASH = 1, SPEW = 2, LEAP = 3, BREATH = 4;

    // ── паливода: несе смолоскип, над згаслим багаттям присідає й дме ──────

    static void stoker(Pose p, State o) {
        double g = o.go, w = o.walk, s = sin(w), br = sin(o.t * 1.5), u = o.s, fan = o.move == FAN ? key(u, 0, 0, .3, 1, 2.9, 1, 3.4, 0) : 0, puff = u * 1.35 % 1;
        double in = key(puff, 0, 0, .45, 1, .6, 1, .72, 0), out = key(puff, .55, 0, .7, 1, .92, .8, 1, 0);
        stride(p, o, 12, 6.4, 3, .4 + 3.6 * fan, .06 + .12 * fan); common(p, o, 1.1); alive(p, o, 12, 1);
        p.r("body", .07 + .12 * g + fan * (.62 - .3 * in + .16 * out), s * .2 * g, s * .07 * g).t("body", 0, 0, fan * (1.5 * out - in)).r("head", -.03 - .08 * g + fan * (-.42 - .2 * in + .18 * out), -s * .16 * g, 0).s("body", 1 + .05 * in * fan, 1, 1 + .09 * in * fan);
        // смолоскип: у ході над головою, біля багаття мішає жар
        double stir = o.t * 5.2;
        p.r("arm_r", -1.15 + s * .12 * g + br * .03, .1, -.12).r("fore_r", -.75, 0, 0).r("brand", .1 + sin(o.t * 2.2) * .04, 0, 0).to("arm_r", fan, -.72 + sin(stir) * .12, .22 + Math.cos(stir) * .22, -.12).to("fore_r", fan, -.5 + sin(stir) * .1, 0, 0).to("brand", fan, .8, 0, 0);
        // ліва махає полою, роздуває
        p.r("arm_l", -s * .65 * g, 0, .12).r("fore_l", -.35 - .25 * g, 0, 0).to("arm_l", fan, -.95 + sin(o.t * 11) * .3, -.1, .32).to("fore_l", fan, -.7 + sin(o.t * 11 - .8) * .45, 0, 0);
        double pump = fan > 0 ? Math.max(in, 0) * fan : .15 + .1 * br;
        p.t("bel1", 0, 0, 1.6 * pump).t("bel2", 0, 0, -1.6 * pump).r("bel1", .14 * pump, 0, 0).r("bel2", -.14 * pump, 0, 0).r("bellows", o.up.x * .1, 0, s * .06 * g);
        p.r("apron", -.05 - Math.abs(s) * .3 * g - .45 * fan, 0, 0).r("sway_ear1", 0, 0, .1 + .3 * out * fan + o.up.x * .4).r("sway_ear-1", 0, 0, -.1 - .3 * out * fan - o.up.x * .4).r("sway_front", -.3 * out * fan, 0, 0);
        if (o.swung < .7) { double q = o.swung / .7, k = bell(cl(q * .9 + .1)), c = key(q, 0, -.4, .2, 1, .5, 1.05, 1, 0); p.to("arm_r", k, -2.4 + 1.5 * cl(c), .1, -.25).to("fore_r", k, -.6 + .4 * cl(c), 0, 0).r("body", .25 * c * k, .5 * c * k, 0); }
        double q = o.habit(0, 3, 4.6, 2.6), k = fan > 0 ? 0 : bell(q);                             // втирає чоло
        if (k > 0) p.to("arm_l", k, -2.3, -.6 + sin(q * 13) * .16, .15).to("fore_l", k, -1.45, 0, 0).r("head", -.15 * k, .12 * k, 0);
        q = o.habit(1, 3, 4.6, 3); k = fan > 0 ? 0 : bell(q);                                      // роздивляється полум'я смолоскипа
        if (k > 0) p.to("arm_r", k, -1.45, -.35, 0).to("fore_r", k, -.7 + sin(q * 9) * .06, 0, 0).r("head", .05 * k, -.35 * k, .12 * k);
        q = o.habit(2, 3, 4.6, 2.4); k = fan > 0 ? 0 : bell(q);                                    // тупцює, гріє ноги
        if (k > 0) p.r("leg_r", -Math.max(0, sin(q * 38)) * .5 * k, 0, 0).r("shin_r", Math.max(0, sin(q * 38)) * .8 * k, 0, 0).r("leg_l", -Math.max(0, -sin(q * 38)) * .5 * k, 0, 0).r("shin_l", Math.max(0, -sin(q * 38)) * .8 * k, 0, 0).t("body", 0, Math.abs(sin(q * 38)) * .4 * k, 0);
        fall(p, o, 5.5);
    }

    // ── завійниця: не ступає, а пливе; коси й поли летять слідом ───────────

    static void wraith(Pose p, State o) {
        double t = o.t, g = o.go, a = o.angry, z = t * 1.7, bob = sin(z) * 1.3, c = o.dead;
        common(p, o, .8);
        p.t("root", sin(t * .9) * 1.2 * (1 - g), 2.4 + bob - 9 * c, 0).r("root", .1 + .34 * g + .1 * a, 0, -o.lean.x * 1.5 + sin(t * .9) * .05);
        p.r("hips", .08 * sin(z - .6) + .12 * g, sin(t * .8) * .1, 0).r("body", -.06 - .12 * g + sin(z - 1) * .05, sin(t * .8 + 1) * .12, 0).r("head", -.12 - .18 * g + sin(z - 1.6) * .06, glance(o, 1.9, 7) * .3 * o.calm(), sin(t * 1.1) * .1);
        for (int e = -1; e <= 1; e += 2) {
            String n = e < 0 ? "r" : "l"; double f = sin(t * 2.1 + e * 1.3), calm = 1 - a;
            p.r("arm_" + n, calm * (-.35 + .12 * f + .45 * g) - a * (1.35 + .14 * f), -.12 * e * a, e * (.2 + .06 * f) * (1 - .4 * a)).r("fore_" + n, calm * (-.55 - .12 * f) - a * (.25 + .15 * f), 0, 0).r("hand_" + n, .35 + .2 * f - .7 * a, 0, 0).r("sleeve_" + n, .15 + .5 * a + .12 * f + o.drag.x * .3, 0, 0);
            for (int i = 0; i < 3; i++) p.r("claw_" + n + i, sin(t * 3 + i * .8 + e) * .16 - .35 * a, 0, (i - 1) * .12 * a);
        }
        if (o.swung < .75) {                                                                       // змах кігтями навхрест
            double q = o.swung / .75, k = bell(cl(q * .9 + .1)), c2 = key(q, 0, -.5, .2, 1, .5, 1.1, 1, 0); int e = o.hits % 2 == 0 ? -1 : 1; String n = e < 0 ? "r" : "l";
            p.to("arm_" + n, k, -2.3 + 1.25 * cl(c2), 0, e * (.7 - 1.0 * cl(c2))).to("fore_" + n, k, -.55 + .4 * cl(c2), 0, 0).to("hand_" + n, k, -.4, 0, 0).r("body", .3 * c2 * k, .7 * c2 * k * -e, 0).t("root", 0, 0, 3 * cl(c2) * k).r("head", -.2 * k, .4 * c2 * k * e, 0);
        }
        double d = o.drag.x, s = o.side.x;
        for (int i = 0; i < 3; i++) p.r("hair" + i, .25 + .75 * g + d * .4 + sin(t * 2.3 + i * 1.1) * .13, 0, (i - 1) * .16 - s * .7 + sin(t * 1.7 + i) * .1).r("hair" + i + "b", .2 + .35 * g + sin(t * 2.3 + i * 1.1 - .9) * .22, 0, -s * .4 + sin(t * 1.7 + i - .8) * .14);
        for (int i = 0; i < 5; i++) p.r("spine" + i, sin(t * 6 + i) * .02 + o.jolt.x * .2, 0, 0);
        p.r("tail", .25 + .6 * g + sin(z - 1.2) * .2, 0, sin(t * 1.4) * .18).r("sway_front", .12 + .35 * g + sin(z - .7) * .12, 0, 0).r("sway_back", .16 + .5 * g + sin(z - 1.1) * .14, 0, 0).r("sway_r", .3 * g, 0, -.14 + sin(z - .9) * .1).r("sway_l", .3 * g, 0, .14 - sin(z - .9) * .1);
        double q = o.habit(0, 2, 4.4, 2.6), k = bell(q);                                            // крутиться в сніговому танку
        if (k > 0) { p.r("root", 0, Pix.ez(q) * 12.566, 0); for (int e = -1; e <= 1; e += 2) { String n = e < 0 ? "r" : "l"; p.to("arm_" + n, k, -.3, 0, e * 1.35).to("fore_" + n, k, -.2, 0, 0).r("sway_" + n, 0, 0, e * .6 * k); } p.r("sway_front", -.5 * k, 0, 0).r("sway_back", .5 * k, 0, 0); }
        q = o.habit(1, 2, 4.4, 2.8); k = bell(q);                                                   // розчісує косу кігтями
        if (k > 0) p.to("arm_l", k, -1.7, -.35, .25).to("fore_l", k, -1.1 + sin(q * 14) * .3, 0, 0).r("head", .12 * k, .4 * k, .3 * k);
        if (c > 0) p.r("root", -.9 * c, 0, 0).s("root", 1 - .25 * c, 1 - .5 * c, 1 - .25 * c).to("arm_r", c, -2.7, 0, -.4).to("arm_l", c, -2.7, 0, .4);
    }

    // ── жаринка: підскакує, наче на гарячому ───────────────────────────────

    static void zharyna(Pose p, State o) {
        double t = o.t, g = o.go, a = o.angry, z = t * (7 + 5 * g) + o.id, hop = Math.abs(sin(z)), up = hop * (1 + 3.6 * g) * (o.dead > 0 ? 0 : 1), sq = (1 - hop) * (.06 + .16 * g);
        common(p, o, .7);
        p.t("root", 0, up, 0).r("body", .1 + .3 * g, sin(z) * .12, sin(z) * .1).s("body", 1 + sq, 1 - sq, 1 + sq).r("head", 0, glance(o, .9, 5) * .5 * o.calm(), 0);
        for (int e = -1; e <= 1; e += 2) { String n = e < 0 ? "r" : "l"; p.r("leg_" + n, sin(z + (e < 0 ? 0 : Math.PI)) * (.25 + .75 * g), 0, 0).r("arm_" + n, -.2 - 1.9 * a + sin(z * 1.3 + e) * .35, 0, e * (.35 + .5 * hop * (1 - a) + .15 * a)); }
        p.s("sway_flame", 1 + .1 * hop, 1 + .25 * hop + .3 * a, 1).r("sway_flame", -.4 * g, 0, 0);
        if (o.swung < .5) { double k = bell(o.swung / .5); p.r("root", .75 * k, 0, 0).t("root", 0, 2 * k, 4 * k); }
        double q = o.habit(0, 2, 3.6, 2), k = bell(q);                                               // крутиться дзиґою
        if (k > 0) p.r("root", 0, Pix.ez(q) * 18.85, 0).r("arm_r", 0, 0, -1.1 * k).r("arm_l", 0, 0, 1.1 * k);
        q = o.habit(1, 2, 3.6, 2.2); k = bell(q);                                                    // чхає іскрами
        if (k > 0) p.r("body", key(q, .1, 0, .5, -.35, .58, .5, .8, 0), 0, 0).s("sway_flame", 1, key(q, .5, 1, .58, 1.8, .85, 1), 1);
        if (o.dead > 0) { double c = Pix.ez(o.dead * 1.4); p.s("root", 1 + .4 * c, 1 - .75 * c, 1 + .4 * c).s("sway_flame", 1 - .8 * c, 1 - .9 * c, 1).r("arm_r", 0, 0, -1 * c).r("arm_l", 0, 0, 1 * c); }
    }

    // ── Сніжинка ───────────────────────────────────────────────────────────

    /** Обличчя: smile, gape або sad. */
    private static void mouth(Pose p, String keep) { for (String n : new String[]{"smile", "gape", "sad"}) if (!n.equals(keep)) p.hide(n); }

    /** n: 0 вилазить зі снігу, 1 дивиться на пустелю, 2 дякує, 3 сидить на руках; s — секунди сцени; in[0] — скільки холоду лишилося, in[1] — чи тане зараз. */
    static void snizhka(Pose p, State o) {
        double t = o.t, u = o.s, br = sin(t * 2.4), wave = 0, joy = 0, look = 0, ask = 0, spin = 0, fly = 0;
        switch (o.n) {
            case 0 -> { look = key(u, 1.9, 0, 2.2, 1, 3.4, 1, 3.7, 0); wave = key(u, 3.8, 0, 4.1, 1, 5.3, 1, 5.6, 0); ask = key(u, 5.7, 0, 6.1, 1, 7.9, 1, 8.2, 0); mouth(p, u < 3.4 ? "gape" : "smile"); }
            case 1 -> { look = key(u, .4, 0, .8, 1, 2.9, 1, 3.2, 0); joy = key(u, 3.1, 0, 3.4, 1, 5.0, 1, 5.3, 0); spin = key(u, 5.2, 0, 5.6, 1, 8.4, 1, 8.8, 0); wave = key(u, 8.8, 0, 9.1, 1, 10.2, 1, 10.5, 0); fly = key(u, 10.3, 0, 10.9, 1); mouth(p, u < 3.1 ? "gape" : "smile"); }
            case 2 -> { fly = key(u, 0, 1, 1.4, 1, 1.9, 0, 9.9, 0, 10.4, 1); joy = key(u, 1.9, 0, 2.2, 1, 3.4, 1, 3.7, 0); spin = key(u, 3.7, 0, 4.1, 1, 7.4, 1, 7.8, 0); wave = key(u, 8.1, 0, 8.4, 1, 9.7, 1, 10, 0); mouth(p, "smile"); }
            default -> {
                double cold = o.in[0], hot = o.in[1], sad = cl((.55 - cold) * 4) * hot, yawn = o.habit(1, 3, 5.5, 2.4);
                mouth(p, sad > .5 ? "sad" : yawn > .3 && yawn < .75 || hot > .5 && cold < .8 ? "gape" : "smile");
                p.r("leg_r", -1.35 + sin(t * 3) * .22 * (1 - sad), 0, 0).r("leg_l", -1.35 - sin(t * 3) * .22 * (1 - sad), 0, 0).r("arm_r", -.6 - .5 * hot, 0, -.05).r("arm_l", -.6 - .5 * hot, 0, .05);
                p.r("body", .05 * br, sin(t * .8) * .12, sin(t * 1.5) * .06 * (1 - sad)).r("head", .32 * sad + br * .03, glance(o, 1.6, 4) * .55 * (1 - .6 * sad), glance(o, 2.1, 9) * .15).s("head", 1 + .03 * sad, 1 - .1 * sad, 1);
                for (int i = 0; i < 5; i++) p.s("shard" + i, 1, Math.max(.25, cl(cold * 1.5 - .1 * i + .1)), 1);
                double q = o.habit(0, 3, 5.5, 2.6), k = bell(q);                                      // показує вперед
                if (k > 0 && sad < .3) p.to("arm_r", k, -1.4, .1, -.1).r("head", -.1 * k, sin(q * 7) * .25 * k, 0);
                q = o.habit(2, 3, 5.5, 2.2); k = bell(q);                                             // озирається на того, хто несе
                if (k > 0) p.r("head", -.35 * k, .9 * k, 0);
                p.r("sway_back", .5, 0, 0);
                return;
            }
        }
        double hop = Math.abs(sin(u * 7.5)) * 5 * joy, sp = u * 5, sway = sin(sp);
        p.t("root", 0, hop + Math.abs(sway) * 1.6 * spin, 0).r("root", 0, 12.566 * (o.n == 0 ? 0 : o.n == 1 ? key(u, 5.5, 0, 8.5, 1) : key(u, 4, 0, 7.5, 1)) + sin(u * 7.5) * .25 * joy, sway * .12 * spin);
        for (int e = -1; e <= 1; e += 2) {
            String n = e < 0 ? "r" : "l";
            p.r("arm_" + n, -.1 + br * .06 - .3 * spin - .25 * joy, 0, e * (.1 + .05 * br + 1.0 * spin + (1.75 + .25 * sin(u * 15)) * joy)).to("arm_" + n, ask, -1.4 + sin(t * 7) * .16, 0, .12 * e).to("arm_" + n, fly, -.4, 0, e * 1.7);
            p.r("leg_" + n, sin(u * 7.5 + (e < 0 ? 0 : Math.PI)) * (.3 * joy + .5 * spin) + .3 * fly, 0, 0);
        }
        p.to("arm_r", wave, -.3, 0, -2.15 + sin(u * 13) * .35).r("body", .04 * br - .1 * joy - .12 * ask + .1 * fly, 0, .08 * wave);
        p.r("head", -.12 * look - .25 * ask - .12 * joy + br * .03, look * key(u % 2.6, .3, 0, .6, -.75, 1.2, -.75, 1.6, .75, 2.2, .75, 2.5, 0), .16 * wave + sway * .14 * spin);
        for (int i = 0; i < 5; i++) p.r("shard" + i, sin(t * 5 + i) * .03 + .12 * hop * .1, 0, 0);
        p.r("sway_back", .1 + .5 * spin + .35 * joy + .5 * fly, 0, sway * .1);
    }

    // ── Жаровар: важке горно, що сопе димарями ─────────────────────────────

    /** n — скільки криги наросло; in[0] — чи замерз. */
    static void zharovar(Pose p, State o) {
        double t = o.t, u = o.s, w = o.walk * .62, g = Math.min(1, o.go * 1.4), s = sin(w), br = sin(t * 1.5), ice = o.in[0], len = 17, live = 1 - ice; int move = ice > .5 ? 0 : o.move;
        for (int i = o.n; i < 3; i++) p.hide("ice" + i);
        double up = 0, down = 0, cough = 0, crouch = 0, air = 0, land = 0, suck = 0, blow = 0;
        switch (move) {
            case SMASH -> { up = key(u, 0, 0, .45, 1, .78, 1.05, .88, 0); down = key(u, .8, 0, .9, 1, 1.4, 1, 2, 0); }
            case SPEW -> { suck = key(u, 0, 0, .4, 1, .62, 1, .7, 0); double q = (u - .7) % .5; cough = u > .66 && u < 2.7 ? key(q < 0 ? 0 : q, 0, .2, .07, 1, .28, .2, .5, 0) * (u > 2.3 ? .3 : 1) : 0; blow = key(u, .6, 0, .75, .5, 2.2, .5, 2.7, 0); }
            case LEAP -> { crouch = key(u, 0, 0, .45, 1, .64, 1.05, .72, 0); air = key(u, .66, 0, .8, 1, 1.5, 1, 1.6, 0); land = key(u, 1.55, 0, 1.65, 1, 2.1, 1, 2.7, 0); }
            case BREATH -> { suck = key(u, 0, 0, .5, 1, .82, 1.05, .92, 0); blow = key(u, .86, 0, .98, 1, 2.85, 1, 3.3, 0); }
            default -> { }
        }
        double low = 1.2 + 3.4 * down + 6 * crouch + 6.5 * land + 2.4 * blow - 1.5 * up + .8 * suck, stomp = Math.pow(Math.abs(Math.cos(w)), 6) * g;
        for (int e = -1; e <= 1; e += 2) {
            String n = e < 0 ? "r" : "l"; double f = w + (e < 0 ? 0 : Math.PI);
            p.t("leg_" + n, 0, -low, 0);
            leg(p, "leg_" + n, "shin_" + n, 8, 9, len - low, Math.cos(f) * 6 * g + 1 - 4 * air * e, Math.max(0, -sin(f)) * 3.4 * g + (5 + 2 * e) * air);
            p.r("leg_" + n, 0, 0, .07 * e + .12 * e * (down + land));
            double q = Math.cos(f + Math.PI);
            p.r("arm_" + n, -.12 - .5 * q * g - .08 * br * live, 0, e * (.1 + .03 * br * live)).r("fore_" + n, -.4 - .3 * Math.max(0, q) * g, 0, 0).r("hand_" + n, sin(t * 1.9 + e) * .08 * live, 0, 0);
            p.to("arm_" + n, up, -2.85, 0, e * .06).to("fore_" + n, up, -.45, 0, -e * .1).to("arm_" + n, down, -1.0, 0, -e * .04).to("fore_" + n, down, -.05, 0, 0);
            p.to("arm_" + n, Math.min(1, suck), .45, 0, e * .32).to("fore_" + n, Math.min(1, suck), -1.1, 0, 0).to("arm_" + n, blow, .3, 0, e * .4).to("fore_" + n, blow, -.75, 0, 0);
            p.to("arm_" + n, crouch, .75, 0, e * .25).to("fore_" + n, crouch, -.5, 0, 0).to("arm_" + n, air, -2.5, 0, e * .35).to("fore_" + n, air, -.5, 0, 0).to("arm_" + n, land, -.95, 0, e * .1).to("fore_" + n, land, -.1, 0, 0);
            p.to("arm_" + n, ice, -1.05, -.25 * e, e * .16).to("fore_" + n, ice, -1.0, 0, 0);
        }
        p.t("hips", 0, -low - stomp * .7 + br * .25 * live, 2 * down - 1.5 * suck + 2 * blow).r("hips", 0, s * .1 * g * live, s * .07 * g * live);
        double shiver = ice > .5 ? sin(t * 46) * .012 * cl((o.in[1] - .55) * 3) : 0;
        p.r("body", .16 + .08 * g + br * .035 * live - .4 * up + .55 * down - .42 * suck + .38 * blow + .3 * cough + .35 * crouch - .2 * air + .5 * land, -s * .16 * g * live + shiver, shiver + o.jolt.x * .03).s("body", 1 + .05 * suck + br * .008 * live, 1, 1 + .1 * suck + br * .015 * live);
        p.r("head", -.16 - .05 * g + .25 * up - .4 * down + .2 * suck - .42 * blow - .25 * cough - .3 * crouch - .35 * land + o.pitch * .5 * live + o.jolt.x * .15, (o.yaw * .7 + glance(o, 2, 8) * .25 * o.calm()) * live * (1 - blow), glance(o, 2.4, 19) * .08 * o.calm() * live);
        p.r("jaw", .06 + .06 * Math.max(0, br) * live + .4 * up + .3 * down + .25 * suck + .75 * Math.max(blow > .4 && move == BREATH ? 1 : 0, cough) + .3 * land, 0, 0);
        for (int i = 0; i < 3; i++) { double c = Math.max(0, sin(t * 3 + i * 2)) * .06 * live + .16 * cough; p.s("pipe" + i, 1 + c, 1 - c * .8 + .06 * suck, 1 + c).r("pipe" + i, .06 * stomp - .12 * blow, 0, 0); }
        double r = 1 + .08 * sin(t * 9) * live + .25 * suck; p.s("grate", 1, 1, r);
        double q = o.habit(0, 2, 4.8, 3), k = o.move > 0 ? 0 : bell(q) * live;                       // гріє руки об власне горно
        if (k > 0) p.to("arm_r", k, -.95, .5, 0).to("fore_r", k, -1.2 + sin(q * 20) * .08, 0, 0).to("arm_l", k, -.95, -.5, 0).to("fore_l", k, -1.2 - sin(q * 20) * .08, 0, 0).r("head", .2 * k, 0, 0);
        q = o.habit(1, 2, 4.8, 2.6); k = o.move > 0 ? 0 : bell(q) * live;                            // пирхає димом
        if (k > 0) p.r("body", key(q, .1, 0, .4, -.25, .52, .2, .8, 0), 0, 0).r("jaw", key(q, .4, 0, .52, .6, .8, 0), 0, 0).r("head", key(q, .1, 0, .4, -.2, .52, .15, .8, 0), 0, 0);
        if (o.dead > 0) { double z = Pix.ez(o.dead * 1.3); p.t("root", 0, -6 * z, 0).r("body", .75 * z, 0, .12 * z).r("head", .45 * z, 0, .2 * z).r("arm_r", .4 * z, 0, 0).r("arm_l", .4 * z, 0, 0); }
    }

    private FrostMoves() {}
}
