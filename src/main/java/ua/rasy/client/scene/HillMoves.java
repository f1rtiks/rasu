package ua.rasy.client.scene;

import ua.rasy.client.scene.Moves.*;

import static ua.rasy.client.scene.Moves.*;

/** Рухи мешканців гір: лучник, отаман, криві маски, танцюристи, кам'яний суперник і сестра Чугайстра. */
final class HillMoves {
    /** Прийоми отамана. */
    static final int THROW = 1, WHISTLE = 2;
    /** Прийоми суперника. */
    static final int SLAM = 1, HURL = 2, CHARGE = 3, STUN = 4, HOOK = 5;

    // ── лучник: у бою тримає лук сторч і тягне тятиву до вуха ──────────────

    static void archer(Pose p, State o) {
        double g = o.go, w = o.walk, s = sin(w), br = sin(o.t * 1.6), a = o.angry, pull = a * (.55 + .45 * Math.abs(sin(o.t * 1.3)));
        stride(p, o, 12, 6.8, 3.4, .3 + .8 * a, .06); common(p, o, 1); alive(p, o, 12, 1.1);
        p.r("body", .05 + .12 * g, s * .2 * g - .75 * a, s * .06 * g).r("head", -.04 - .08 * g, -s * .16 * g + .7 * a, 0);
        p.r("arm_r", -.1 * (1 - a) - 1.5 * a + s * .5 * g * (1 - a) + br * .02, .55 * a, -.08).r("fore_r", -.3 * (1 - a), 0, 0);
        p.r("arm_l", -s * .6 * g * (1 - a) - 1.5 * a, -.5 * a, .1 + .35 * pull).r("fore_l", -.3 * (1 - a) - 1.9 * pull, 0, 0).r("quiver", 0, 0, s * .06 * g + o.side.x * .15);
        if (o.swung < .5) { double k = key(o.swung / .5, 0, 0, .1, 1, 1, 0); p.r("arm_l", .4 * k, 0, .6 * k).r("body", -.12 * k, 0, 0); }
        double u = o.habit(0, 3, 4.3, 2.8), k = bell(u);                                         // пробує тятиву
        if (u >= 0) p.to("arm_r", k, -1.1, .4, 0).to("arm_l", k, -1.15, -.5, 0).to("fore_l", k, -.8 - .7 * Math.abs(sin(u * 14)), 0, 0).r("head", .3 * k, 0, .1 * k);
        u = o.habit(1, 3, 4.3, 2.6); k = bell(u);                                                 // крутить вуса
        if (u >= 0) p.to("arm_l", k, -1.75, -.75, 0).to("fore_l", k, -1.55, 0, sin(u * 26) * .2).r("whisk1", 0, 0, .5 * k + sin(u * 26) * .15 * k).r("head", -.1 * k, .15 * k, 0);
        u = o.habit(2, 3, 4.3, 2.6); k = bell(u);                                                 // дивиться з-під долоні
        if (u >= 0) p.to("arm_l", k, -2.3, -.6, .2).to("fore_l", k, -1.2, 0, 0).r("head", 0, sin(u * 6.3) * .7 * k, 0);
        whiskers(p, o);
        fall(p, o, 5);
    }

    private static void whiskers(Pose p, State o) { double k = o.up.x * .5 + sin(o.t * 2.1) * .04; p.r("whisk1", 0, 0, k).r("whisk-1", 0, 0, -k); }

    // ── отаман: ходить широко, бартка сама лягає в руку ────────────────────

    static void otaman(Pose p, State o) {
        double u = o.s;
        bandit(p, o);
        whiskers(p, o);
        p.r("plume1", o.drag.x * .4 + sin(o.t * 3) * .05, 0, o.side.x * .3).r("plume2", o.drag.x * .5 + sin(o.t * 3 + 1) * .06, 0, o.side.x * .4).r("body", -.06, 0, 0);
        if (o.move == THROW && u < 2.1) {
            double wind = key(u, 0, 0, .35, 1, .55, 1.08, .64, 0), go = key(u, .54, 0, .68, 1, 1.0, 1, 1.35, 0), take = key(u, 1.35, 0, 1.6, 1, 1.72, 1, 2.1, 0), k = Math.max(wind, Math.max(go, take));
            p.to("arm_r", k, -2.9 * wind - 1.1 * go - 1.7 * take, .3 * wind, -.35 * wind + .3 * go).to("fore_r", k, -1.0 * wind - .1 * go - .2 * take, 0, 0).to("arm_l", Math.max(wind, go), -1.5 * wind + .7 * go, -.2 * wind, .3).to("fore_l", Math.max(wind, go), -.1, 0, 0);
            p.r("body", -.3 * wind + .45 * go - .08 * take, .7 * wind - .75 * go, 0).t("body", 0, -.6 * wind - 1.6 * go, -1.6 * wind + 2.6 * go).r("head", .2 * wind - .35 * go, -.6 * wind + .65 * go, 0).r("leg_l", -.4 * wind, 0, 0);
            if (u > .6 && u < 1.7) p.hide("axe");
        } else if (o.move == WHISTLE && u < 1.7) {
            double k = key(u, 0, 0, .3, 1, 1.3, 1, 1.7, 0), blow = key(u, .45, 0, .6, 1, 1.1, 1, 1.25, 0);
            p.to("arm_l", k, -1.95, -.7, 0).to("fore_l", k, -1.75, 0, 0).r("body", -.18 * k + .12 * blow, 0, 0).s("body", 1 + .05 * (k - blow), 1, 1 + .08 * (k - blow)).r("head", -.3 * k + sin(u * 42) * .03 * blow, 0, 0).to("arm_r", k, -2.6, 0, -.3).to("fore_r", k, -.2, 0, 0);
        }
    }

    // ── крива маска: смикана, голова клює набік, спис уперед ───────────────

    static void crooked(Pose p, State o) {
        netter(p, o);
        double at = o.t * 1.9; int k = (int) Math.floor(at); double u = at - k, twitch = Pix.rnd(k, o.id % 61) > .55 ? key(u, 0, 0, .08, 1, .3, 1, .45, 0) : 0, way = Pix.rnd(k, 5) > .5 ? 1 : -1;
        p.r("body", .12, 0, .06 * twitch * way).r("head", .15 * twitch, .25 * twitch * way, .5 * twitch * way).r("mask", 0, 0, sin(o.t * 5) * .03 + o.jolt.x * .4 + twitch * .1).r("arm_l", -.2 * twitch, 0, .3 * twitch);
        for (int i = 0; i < 3; i++) p.r("maskf" + i, o.drag.x * .3 + sin(o.t * 4 + i) * .06, 0, o.side.x * .2);
    }

    // ── танцюрист ──────────────────────────────────────────────────────────

    /** in: 0 — наскільки зараз удар (0..1), 1 — рух, 2 — чи перерва, 3 — номер танцю. n — маска. */
    static void dancer(Pose p, State o) {
        for (int i = 0; i < 4; i++) if (i != o.n) p.hide("mask" + i);
        double hit = o.in[0], fear = o.in[2], z = o.t * 5.2 + o.id, wild = .7 + .3 * o.in[3], calm = 1 - fear; int move = (int) Math.round(o.in[1]);
        double down = move == 0 ? hit : 0, up = move == 1 ? hit : 0, side = move == 2 ? hit : 0, bob = Math.abs(sin(z)) * 1.2 * calm * wild;
        p.t("root", side * 5 * (o.id % 2 == 0 ? 1 : -1), up * 9 + bob, 0).r("root", 0, sin(z * .5) * .25 * calm, 0);
        double drop = 4.2 * down + .6 + .8 * fear;
        p.t("body", 0, -drop, 0);
        for (int e = -1; e <= 1; e += 2) {
            String n = e < 0 ? "r" : "l"; double kick = Math.max(0, sin(z + (e < 0 ? 0 : Math.PI))) * calm * (1 - down) * (1 - up);
            p.t("leg_" + n, 0, -drop, 0).r("leg_" + n, 0, 0, e * (.25 * down + .5 * up + .08));
            leg(p, "leg_" + n, "shin_" + n, 4, 4, 8 - drop, 1.5 * kick + 1.5 * down * e, 2.2 * kick);
            p.r("arm_" + n, -.5 * calm - 1.9 * up - 2.2 * fear + sin(z + e) * .35 * calm - .9 * side, 0, e * (.5 + 1.1 * down + .6 * up + .2 * sin(z * 2) * calm)).r("fore_" + n, -.9 + .7 * down + .7 * up - .3 * fear + sin(z * 2 + e) * .25 * calm, 0, 0);
        }
        p.r("body", .12 + .25 * down - .2 * up, sin(z) * .3 * calm + side * .8, sin(z) * .1 * calm).r("head", -.1 - .25 * down - .3 * up + sin(z * 2) * .1 * calm, sin(z) * -.25 * calm + sin(o.t * 9) * .3 * fear, sin(z) * .16 * calm);
        for (int i = 0; i < 5; i++) p.r("mask" + o.n + "f" + i, sin(z * 2 - .6 + i * .3) * .16 * calm + .3 * down - .2 * up, 0, (i - 2) * .12 * hit);
        double q = sin(z * 2 - .5) * .14;
        p.r("sway_front", -.1 - .5 * up - Math.abs(q), 0, q).r("sway_back", .1 + .5 * up + Math.abs(q), 0, q).r("sway_r", 0, 0, -.12 - .4 * up + q).r("sway_l", 0, 0, .12 + .4 * up + q);
    }

    // ── кам'яний суперник: спирається на кулаки, як горила ─────────────────

    /** n — скільки щитів ціле. */
    static void rival(Pose p, State o) {
        double t = o.t, u = o.s, w = o.walk * .7, g = Math.min(1, o.go * 1.4), s = sin(w), br = sin(t * 1.2), calm = o.calm() * (o.move == 0 ? 1 : 0), len = 18;
        for (int i = o.n; i < 3; i++) p.hide("plate" + i);
        double up = 0, down = 0, tear = 0, toss = 0, pre = 0, run = 0, stun = 0, wind = 0, hook = 0;
        switch (o.move) {
            case SLAM -> {
                up = key(u, 0, 0, .5, 1, .82, 1.06, .9, 0); down = key(u, .84, 0, .92, 1, o.n == 0 ? 1.0 : 1.35, 1, o.n == 0 ? 1.3 : 1.9, 0);
                if (o.n == 0) { up += key(u, 1.05, 0, 1.4, 1, 1.62, 1.06, 1.7, 0); down += key(u, 1.64, 0, 1.72, 1, 2.1, 1, 2.6, 0); }   // без щитів б'є двічі
            }
            case HURL -> { tear = key(u, 0, 0, .4, 1, .55, 1, .7, 0); toss = key(u, .5, 0, .85, 1, .98, 1, 1.0, 0); hook = key(u, .97, 0, 1.08, 1, 1.4, 1, 1.9, 0); }
            case CHARGE -> { pre = key(u, 0, 0, .35, 1, .9, 1, 1.0, 0); run = key(u, .92, 0, 1.05, 1, 2.2, 1, 2.45, 0); }
            case STUN -> stun = key(u, 0, 0, .12, 1, 3.4, 1, 4.1, 0);
            case HOOK -> { wind = key(u, 0, 0, .35, 1, .48, 1.05, .56, 0); hook = key(u, .5, 0, .6, 1, .85, 1, 1.25, 0); }
            default -> { }
        }
        if (run > .3) { w = t * 15; s = sin(w); g = Math.max(g, run); }
        double low = 1.2 + 3 * down + 4 * tear + 2.6 * pre + 6.5 * stun + 1.2 * hook, stomp = Math.pow(Math.abs(Math.cos(w)), 6) * g;
        for (int e = -1; e <= 1; e += 2) {
            String n = e < 0 ? "r" : "l"; double f = w + (e < 0 ? 0 : Math.PI);
            p.t("leg_" + n, 0, -low, 0);
            leg(p, "leg_" + n, "shin_" + n, 9, 9, len - low, Math.cos(f) * 6 * g + 1, Math.max(0, -sin(f)) * 3.4 * g);
            p.r("leg_" + n, 0, 0, .1 * e + .16 * e * (down + stun));
            // руки: у ході кулаки б'ють об землю
            double q = Math.cos(f + Math.PI), arm = -.38 - .55 * q * g * (1 - run) - .12 * br, fore = -.25 - .4 * Math.max(0, q) * g;
            p.r("arm_" + n, arm, 0, e * (.18 + .03 * br)).r("fore_" + n, fore, 0, 0);
            p.to("arm_" + n, up, -2.95, 0, e * .1).to("fore_" + n, up, -.5, 0, -e * .2).to("arm_" + n, down, -1.05, 0, -e * .12).to("fore_" + n, down, -.05, 0, 0);
            p.to("arm_" + n, tear, -.95, 0, e * .25).to("fore_" + n, tear, -.2, 0, 0).to("arm_" + n, toss, -2.8, 0, e * .15).to("fore_" + n, toss, -.35, 0, -e * .25);
            p.to("arm_" + n, pre, .7, 0, e * .45).to("fore_" + n, pre, -1.1, 0, 0).to("arm_" + n, run, -.7, 0, e * .5).to("fore_" + n, run, -1.5, 0, -e * .5);
            p.to("arm_" + n, stun, -.5 + sin(t * 2.4 + e) * .1, 0, e * .5).to("fore_" + n, stun, -.35, 0, 0);
        }
        if (o.move == HURL) p.to("arm_r", hook, -.9, 0, .1).to("arm_l", hook, -.9, 0, -.1).to("fore_r", hook, -.1, 0, 0).to("fore_l", hook, -.1, 0, 0);
        else { p.to("arm_r", wind, -.9, 1.1, -.9).to("fore_r", wind, -1.1, 0, 0).to("arm_r", hook, -1.35, -.95, 0).to("fore_r", hook, -.15, 0, 0); }
        p.t("hips", 0, -low - stomp * .6 + br * .2, -3 * pre + 3 * run).r("hips", 0, s * .1 * g, s * .06 * g);
        p.r("body", .3 + .1 * g + br * .03 - .55 * up + .5 * down + .55 * tear - .45 * toss + .3 * pre + .5 * run + .45 * stun + .3 * hook, -s * .14 * g + .75 * wind - .8 * hook * (o.move == HOOK ? 1 : 0) + sin(t * 2.2) * .12 * stun, o.jolt.x * .05 + sin(t * 2.2 + 1) * .1 * stun).s("body", 1 + br * .01, 1, 1 + br * .02);
        p.r("head", -.3 - .1 * g + .3 * up - .45 * down - .4 * tear + .25 * toss - .35 * pre - .15 * run + .15 * stun + o.pitch * .6 + o.jolt.x * .2, o.yaw * .7 * (1 - stun) + glance(o, 2.1, 9) * .3 * calm + sin(t * 2.6) * .45 * stun, sin(t * 2.6 + 1) * .25 * stun + glance(o, 2.6, 21) * .1 * calm);
        p.r("jaw", .05 + .05 * Math.max(0, br) + .5 * up + .35 * down + .55 * pre + .4 * run + .3 * hook + .25 * stun + o.jolt.x * .1, 0, 0);
        for (int i = 0; i < 5; i++) p.r("spike" + i, .05 * sin(t * 1.4 + i) - .2 * run - .25 * down, 0, 0);
        for (int i = 0; i < 3; i++) p.r("plate" + i, sin(t * 9 + i * 2) * .03 * (g + run), 0, 0);
        double q = o.habit(0, 3, 5, 3), k = o.move > 0 ? 0 : bell(q);                              // б'є себе в груди
        if (k > 0) { double b = sin(q * 34); p.to("arm_r", k, -.9 + .3 * b, .75, 0).to("fore_r", k, -1.7, 0, 0).to("arm_l", k, -.9 - .3 * b, -.75, 0).to("fore_l", k, -1.7, 0, 0).r("body", -.4 * k, 0, 0).r("head", -.1 * k, 0, 0).r("jaw", .5 * k, 0, 0); }
        q = o.habit(1, 3, 5, 3); k = o.move > 0 ? 0 : bell(q);                                      // розтирає камінчик у пальцях
        if (k > 0) p.to("arm_l", k, -1.2, -.3, 0).to("fore_l", k, -.9 + sin(q * 20) * .08, 0, 0).r("head", .3 * k, .35 * k, 0);
        q = o.habit(2, 3, 5, 2.8); k = o.move > 0 ? 0 : bell(q);                                    // хрустить шиєю
        if (k > 0) p.r("head", 0, 0, key(q, .1, 0, .35, .5, .5, .5, .7, -.5, .9, 0)).r("body", 0, 0, -key(q, .1, 0, .35, .1, .5, .1, .7, -.1, .9, 0));
        if (o.dead > 0) { double z = Pix.ez(o.dead * 1.3); p.t("root", 0, -4 * z, 0).r("body", .7 * z, 0, .15 * z).r("head", .5 * z, 0, .2 * z).r("arm_r", .4 * z, 0, 0).r("arm_l", .4 * z, 0, 0); }
    }

    // ── сестра ─────────────────────────────────────────────────────────────

    /** s — секунди сцени; n 0 — вітається після слідів, 1 — прокидається на вершині. */
    static void sister(Pose p, State o) {
        double t = o.t, u = o.s, br = sin(t * 1.3), len = 22, up = 0, foot = 0, wave = 0, dance = 0, bow = 0, sleep = o.n == 0 ? key(u, 1.2, 1, 2, 0) : key(u, 1.6, 1, 2.8, 0), wide = 0, beat = u * 5.6;
        if (o.n == 0) { foot = key(u, 2.7, 0, 3.2, 1, 3.45, 1, 3.6, 0); wave = key(u, 4.1, 0, 4.5, 1, 5.5, 1, 5.9, 0); }
        else { wide = key(u, 2.6, 0, 3.4, 1, 4, 1, 4.5, 0); dance = key(u, 4.2, 0, 4.8, 1, 8, 1, 8.5, 0); bow = key(u, 8.4, 0, 8.9, 1, 9.6, 1, 10, .7); }
        double hop = Math.abs(sin(beat)) * 2.6 * dance, low = .4 + 1.6 * dance * (1 - Math.abs(sin(beat))) + 2 * foot + 3 * bow, side = sin(beat) * 1.5 * dance;
        p.t("root", 0, hop, 0).r("root", 0, dance * key(u, 4.4, 0, 8.2, 12.566), 0);
        for (int e = -1; e <= 1; e += 2) {
            String n = e < 0 ? "r" : "l"; double kick = Math.max(0, sin(beat + (e < 0 ? 0 : Math.PI))) * dance;
            p.t("leg_" + n, side, -low, 0);
            leg(p, "leg_" + n, "shin_" + n, 11, 11, len - low, (e < 0 ? 7 * foot : 0) + 7 * kick, (e < 0 ? 9 * foot : 0) + 5 * kick);
            p.r("leg_" + n, 0, 0, .06 * e);
            p.r("arm_" + n, .04 * br - .1 * sleep, 0, e * (.12 + .02 * br)).r("fore_" + n, -.2 - .5 * sleep, 0, 0).to("arm_" + n, wide, -.4, 0, e * 2.4).to("fore_" + n, wide, -.15, 0, 0).to("arm_" + n, dance, -.3 + sin(beat + e) * .3, 0, e * (1.7 + .5 * sin(beat))).to("fore_" + n, dance, -.6 - .3 * sin(beat * 2 + e), 0, e * .4);
        }
        p.to("arm_r", wave, -.2, 0, -2.5 + sin(u * 11) * .3).to("fore_r", wave, -.3, 0, sin(u * 11 - .7) * .4).to("arm_l", bow, -.5, -.9, 0).to("fore_l", bow, -1.3, 0, 0);
        p.t("hips", side, -low, 0).r("hips", 0, sin(beat) * .15 * dance, sin(beat) * .08 * dance).r("body", br * .02 + .35 * sleep - .15 * wide + .55 * bow - .1 * foot, -sin(beat) * .2 * dance, .08 * wave - sin(beat) * .1 * dance).s("body", 1, 1, 1 + br * .015 + .05 * wide);
        p.r("head", .5 * sleep - .3 * wide + .2 * bow + (o.n == 0 ? .18 * (1 - sleep) : 0) + br * .02, sin(t * .7) * .12 * (1 - dance), .12 * wave + sin(beat) * .14 * dance);
        double q = sin(beat - .6) * dance, z = sin(t * 1.2) * .04;
        p.r("sway_front", -.05 - .3 * foot - .25 * dance * Math.abs(sin(beat)), 0, z + .1 * q).r("sway_back", .05 + .25 * dance, 0, z + .1 * q).r("sway_r", 0, 0, -.05 - .4 * dance).r("sway_l", 0, 0, .05 + .4 * dance);
        p.r("sway_vine", z * 2 + .2 * dance, 0, -.7 * dance + .3 * q).r("sway_moss", z * 2 + .2 * dance, 0, .7 * dance + .3 * q).r("braid_r", z * 3, 0, -.3 * dance + .3 * q).r("braid_l", z * 3, 0, .3 * dance + .3 * q);
    }

    private HillMoves() {}
}
