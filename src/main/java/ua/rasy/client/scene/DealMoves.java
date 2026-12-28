package ua.rasy.client.scene;

import ua.rasy.client.scene.Moves.*;

import static ua.rasy.client.scene.Moves.*;

/** Рухи Чорта і його товариства: покупці ярмарку, троє при свічках, Куций, Гравець, казани, вартовий корони й Писар пекла. */
final class DealMoves {
    /** Жести покупців і трьох при свічках. */
    static final int NOD = 1, REFUSE = 2, LAUGH = 3;
    /** Прийоми Куцого. */
    static final int FAN = 1, BUTT = 2, VANISH = 3, DAZED = 4;
    /** Вартовий б'ється за кинуте золото. */
    static final int GREED = 1;

    // ── люди ───────────────────────────────────────────────────────────────

    /** Згода, відмова й регіт: однаково зрозумілі в кожного. */
    private static void gesture(Pose p, State o) {
        double u = o.s, k;
        switch (o.move) {
            case NOD -> { k = bell(u / 1.4); p.r("head", Math.max(0, sin(u * 11)) * .4 * k, 0, 0).r("body", .1 * k, 0, 0).to("arm_r", k, -1.25, -.15, 0).to("fore_r", k, -.35 + sin(u * 11) * .15, 0, 0); }
            case REFUSE -> { k = bell(u / 1.5); p.r("head", .1 * k, sin(u * 13) * .5 * k, 0).to("arm_l", k, -1.1, sin(u * 13) * .25, .25).to("fore_l", k, -.8, 0, 0).r("body", -.1 * k, -sin(u * 13) * .08 * k, 0); }
            case LAUGH -> { k = bell(u / 2.2); double h = Math.abs(sin(u * 12)); p.r("head", (-.4 + h * .2) * k, 0, 0).r("body", (-.15 + h * .1) * k, 0, 0).t("body", 0, h * .6 * k, 0).to("arm_l", k, -.55, -.35, .05).to("fore_l", k, -1.2, 0, 0); }
            default -> { }
        }
    }

    static void cook(Pose p, State o) {
        double g = o.go, s = sin(o.walk), br = sin(o.t * 1.7);
        stride(p, o, 10, 5, 2.6, .3, .1); common(p, o, 1.4); alive(p, o, 10, .9);
        p.r("body", -.05 + .1 * g, s * .16 * g, s * .12 * g).r("head", .05, 0, 0).s("belly", 1 + br * .025, 1 + br * .03, 1 + br * .06).t("belly", 0, Math.abs(s) * .6 * g, 0);
        p.r("arm_r", -.75 + s * .2 * g, .05, -.12).r("fore_r", -.65, 0, 0).r("tool", -.1, 0, 0).r("arm_l", -.1 - s * .5 * g, 0, .2).r("fore_l", -.35, 0, 0).r("tail", 0, 0, sin(o.t * 2.3) * .35).r("tail2", 0, 0, sin(o.t * 2.3 - .8) * .4).r("hat", o.up.x * .1, 0, sin(o.t * 1.3) * .03);
        double q = o.habit(0, 3, 4.2, 3), k = bell(q);                                              // гладить порожнє черево
        if (k > 0) p.to("arm_l", k, -.62, -.3 + sin(q * 18) * .12, .1).to("fore_l", k, -1.0 + sin(q * 18 + 1.5) * .15, 0, 0).r("head", .32 * k, 0, 0).s("belly", 1, 1 + .06 * sin(q * 18) * k, 1);
        q = o.habit(1, 3, 4.2, 2.8); k = bell(q);                                                   // мішає черпаком повітря й куштує
        if (k > 0) p.to("arm_r", k, -1.0 + sin(q * 20) * .1, Math.cos(q * 20) * .14, -.08).to("fore_r", k, key(q, .5, -.6, .68, -1.15, .85, -1.15, 1, -.6), 0, 0).r("head", key(q, .5, .1, .7, .3, 1, 0) * k, 0, 0);
        q = o.habit(2, 3, 4.2, 2.6); k = bell(q);                                                   // принюхується
        if (k > 0) p.r("head", -.35 * k + sin(q * 44) * .04 * k, sin(q * 8) * .45 * k, 0).r("sway_ear1", 0, 0, .3 * k).r("sway_ear-1", 0, 0, -.3 * k);
        gesture(p, o); fall(p, o, 5.5);
    }

    static void mason(Pose p, State o) {
        double g = o.go, w = o.walk * .8, s = sin(w), br = sin(o.t * 1.1), real = o.walk;
        o.walk = w; stride(p, o, 11, 5, 2.4, .4, .1); o.walk = real; common(p, o, 2); alive(p, o, 11, .7);
        p.r("body", .1 + br * .02, s * .14 * g, s * .08 * g).r("head", -.08, 0, 0).r("arm_r", -.5 + s * .2 * g, 0, -.08).r("fore_r", -.7, 0, 0).r("arm_l", -.15 - s * .5 * g, 0, .1).r("fore_l", -.4, 0, 0).r("apron", -.04 - Math.abs(s) * .2 * g, 0, 0);
        double q = o.habit(0, 3, 4.6, 3), k = bell(q);                                              // лупить кайлом уявну брилу
        if (k > 0) { double h = key(q * 3 % 1, 0, 0, .45, 1, .62, -.2, 1, 0); p.to("arm_r", k, -1.2 - 1.3 * h, .1, -.08).to("fore_r", k, -.5 - .3 * h, 0, 0).r("body", (.2 - .3 * h) * k, 0, 0).t("body", 0, -.8 * (1 - h) * k, 0); }
        q = o.habit(1, 3, 4.6, 2.6); k = bell(q);                                                   // хрускає шиєю
        if (k > 0) p.r("head", 0, 0, key(q, .1, 0, .3, .4, .45, .4, .6, -.4, .8, -.4, 1, 0));
        q = o.habit(2, 3, 4.6, 2.8); k = bell(q);                                                   // розглядає кулак
        if (k > 0) p.to("arm_l", k, -1.05, -.2, .05).to("fore_l", k, -1.05, sin(q * 14) * .4, 0).r("head", .22 * k, .3 * k, 0);
        gesture(p, o); fall(p, o, 5.5);
    }

    /** Писар і хитрун: однакова постава, та хитрун чухає ніс, косить оком і махає хвостом. */
    static void scribe(Pose p, State o, boolean sly) {
        double g = o.go, s = sin(o.walk), br = sin(o.t * 1.9), run = sly ? g : 0;
        stride(p, o, 13, 6.5 + 2 * run, 3 + 2 * run, .2 + run, .03); common(p, o, .9); alive(p, o, 13, 1.1);
        p.r("body", .08 + .1 * g + .3 * run, s * .14 * g, 0).r("head", .02 - .25 * run, 0, 0).r("arm_r", s * .6 * g - .15, 0, -.06).r("fore_r", -.3 - .5 * g, 0, 0).r("arm_l", -.7 - .15 * br * .2, -.12, .05).r("fore_l", -.85, 0, 0).r("quill", sin(o.t * 3) * .06 + o.up.x * .2, 0, 0).r("tassel", o.drag.x * .5, 0, sin(o.t * 2.1) * .14 - o.side.x * .5).r("nose", 0, 0, 0);
        if (sly) p.r("tail", -.2 * run, sin(o.t * 4) * .3, sin(o.t * 5.2) * .5).r("tail2", sin(o.t * 5.2 - 1) * .3, 0, sin(o.t * 5.2 - .9) * .6);
        double q = o.habit(0, 3, 3.8, 3), k = bell(q);                                              // пише в книзі
        if (k > 0) p.to("arm_r", k, -1.05 + sin(q * 40) * .03, -.42 + sin(q * 22) * .07, 0).to("fore_r", k, -.75 + sin(q * 46) * .06, 0, 0).r("head", .42 * k, .12 * k, 0);
        q = o.habit(1, 3, 3.8, 2.4); k = bell(q);                                                   // писар поправляє пенсне; хитрун чухає ніс
        if (k > 0) p.to("arm_r", k, -1.75, -.42, 0).to("fore_r", k, -.95 + (sly ? sin(q * 60) * .1 : 0), 0, 0).r("head", .1 * k, sly ? -.12 * k : 0, 0).r("nose", 0, sly ? sin(q * 60) * .25 * k : 0, 0);
        q = o.habit(2, 3, 3.8, 2.4); k = bell(q);                                                   // писар ховає позіх; хитрун зиркає на всі боки
        if (k > 0) { if (sly) p.r("head", 0, key(q, .05, 0, .15, .8, .38, .8, .46, -.8, .72, -.8, .85, 0), 0).t("body", 0, -.8 * k, 0); else p.r("head", -.3 * k, 0, 0).to("arm_r", k, -1.6, -.35, 0).to("fore_r", k, -.9, 0, 0); }
        gesture(p, o); fall(p, o, 5.5);
    }

    /** Троє при свічках; in[0] — чи на нього кинули оком. */
    static void man(Pose p, State o, String who) {
        double g = o.go, s = sin(o.walk), br = sin(o.t * 1.6), eye = o.in[0];
        stride(p, o, 12, 6, 3, .1, who.equals("panas") ? .07 : .03); common(p, o, 1.1); alive(p, o, 12, 1);
        p.r("arm_r", s * .5 * g, 0, -.05).r("arm_l", -s * .5 * g, 0, .05).r("fore_r", -.18, 0, 0).r("fore_l", -.18, 0, 0).r("sway_lock1", sin(o.t * 2) * .05 + o.drag.x * .4, 0, -o.side.x * .5).r("stache1", 0, 0, sin(o.t * 2.6) * .05).r("stache-1", 0, 0, -sin(o.t * 2.6) * .05);
        p.r("body", -.12 * eye, 0, sin(o.t * 23) * .012 * eye).r("head", -.12 * eye, sin(o.t * 5) * .1 * eye, 0).to("arm_r", eye, -.75, -.1, -.1).to("fore_r", eye, -1.0 + sin(o.t * 23) * .05, 0, 0).to("arm_l", eye, -.75, .1, .1).to("fore_l", eye, -1.0 + sin(o.t * 21) * .05, 0, 0);
        double q = o.habit(0, 3, 4, 3), k = bell(q) * (1 - eye);
        if (k > 0) switch (who) {
            case "hnat" -> p.to("arm_r", k, -1.45, -.35, 0).to("fore_r", k, -.9 + sin(q * 16) * .25, 0, 0).r("head", .1 * k, 0, 0).r("sway_front", sin(q * 16) * .15 * k, 0, 0);                 // гладить бороду
            case "panas" -> { p.to("arm_l", k, -1.6, -.05, 0).to("fore_l", k, -.95, 0, 0).r("stache1", 0, 0, Math.max(0, sin(q * 14)) * .5 * k).r("head", -.08 * k, -.2 * k, 0); }                      // підкручує вуса
            default -> p.to("arm_r", k, -1.0, -.1, -.1).to("arm_l", k, -1.0, .1, .1).to("fore_r", k, -.55 + sin(q * 34) * .18, 0, 0).to("fore_l", k, -.55 - sin(q * 34) * .18, 0, 0).r("head", .25 * k, 0, 0);   // обтрушує борошно
        }
        q = o.habit(1, 3, 4, 2.8); k = bell(q) * (1 - eye);                                          // доводить своє, розводить руками
        if (k > 0) p.to("arm_r", k, -.8 + sin(q * 15) * .2, 0, -.3).to("fore_r", k, -.9, 0, 0).to("arm_l", k, -.8 - sin(q * 15) * .2, 0, .3).to("fore_l", k, -.9, 0, 0).r("head", sin(q * 15) * .1 * k, sin(q * 8) * .25 * k, 0);
        q = o.habit(2, 3, 4, 2.6); k = bell(q) * (1 - eye);                                          // показує пальцем на сусіда
        if (k > 0) p.to("arm_l", k, -1.45 + sin(q * 24) * .06, .5, .1).to("fore_l", k, -.1, 0, 0).r("head", 0, -.5 * k, 0).r("body", .08 * k, -.2 * k, 0);
        gesture(p, o); fall(p, o, 5.5);
    }

    // ── Куций: не постоїть на місці ────────────────────────────────────────

    /** Козяча нога згинається назад: коліно вперед, п'ята вгору. */
    static void kutsyi(Pose p, State o) {
        double t = o.t, u = o.s, g = o.go, w = o.walk * 1.15, s = sin(w), br = sin(t * 2.4), dazed = o.move == DAZED ? key(u, 0, 0, .2, 1, 3.6, 1, 4, 0) : 0, aim = 0, toss = 0, crouch = 0, rush = 0, hide = 0, real = o.walk;
        switch (o.move) {
            case FAN -> { aim = key(u, 0, 0, .3, 1, .6, 1, .72, 0); toss = key(u, .58, 0, .7, 1, .95, 1, 1.3, 0); }
            case BUTT -> { crouch = key(u, 0, 0, .3, 1, .72, 1, .8, 0); rush = key(u, .74, 0, .84, 1, 1.35, 1, 1.7, 0); }
            case VANISH -> hide = key(u, 0, 0, .45, 1);
            default -> { }
        }
        o.walk = w; double hop = Math.abs(sin(t * 5)) * .9 * o.angry * (1 - g) * (1 - dazed), low = .5 + 3.6 * crouch + 1.6 * rush + 2.6 * dazed + hop;
        stride(p, o, 11, 6 + 2 * rush, 3.6, low, .06); o.walk = real; common(p, o, .8); alive(p, o, 11, 1.7);
        p.t("root", 0, hop * 2.4, 0).r("body", .14 + .18 * g + .55 * crouch + .8 * rush - .3 * aim + .4 * toss + .25 * dazed + br * .02, s * .16 * g - .35 * aim + .35 * toss, sin(t * 6) * .14 * dazed).r("head", -.1 - .12 * g + .3 * crouch + .15 * rush - .3 * dazed, 0, sin(t * 6 + 1) * .3 * dazed).r("jaw", .06 + .3 * o.angry * Math.max(0, sin(t * 7)) + .35 * toss + .3 * dazed, 0, 0).r("nose", sin(t * 9) * .03, 0, 0);
        for (int e = -1; e <= 1; e += 2) {
            String n = e < 0 ? "r" : "l"; double f = sin(t * 3 + e);
            p.r("arm_" + n, -.45 - s * .55 * g * e - .35 * o.angry + f * .08, 0, e * (.12 + .05 * f)).r("fore_" + n, -.9 + f * .12, 0, 0).r("hand_" + n, .2 * f, 0, 0);
            p.to("arm_" + n, crouch, .5, 0, e * .3).to("fore_" + n, crouch, -.6, 0, 0).to("arm_" + n, rush, .85, 0, e * .2).to("fore_" + n, rush, -.25, 0, 0).to("arm_" + n, dazed, -.15 + f * .15, 0, e * .15).to("fore_" + n, dazed, -.25, 0, 0);
            p.r("sway_ear" + e, 0, 0, e * (.15 * f + .3 * o.angry - .6 * dazed) + o.up.x * .3);
        }
        p.to("arm_r", aim, -2.6, 0, -.3).to("fore_r", aim, -.5, 0, 0).to("arm_r", toss, -.9, -.4, .1).to("fore_r", toss, -.1, 0, 0);
        p.r("tail", -.5 * g + .3 * o.angry, sin(t * 6) * .3, sin(t * 6) * .5 * (1 - dazed)).r("tail2", 0, 0, sin(t * 6 - 1) * .6 * (1 - dazed)).r("sway_goatee", o.drag.x * .4 + sin(t * 3) * .08, 0, 0);
        if (hide > 0) p.r("root", 0, hide * 14, 0).s("root", 1 - .96 * hide, 1 + .5 * hide, 1 - .96 * hide);
        double q = o.habit(0, 3, 3.2, 2.4), k = o.move > 0 ? 0 : bell(q);                           // потирає лапи
        if (k > 0) p.to("arm_r", k, -.85, -.35, 0).to("fore_r", k, -.85 + sin(q * 40) * .15, 0, 0).to("arm_l", k, -.85, .35, 0).to("fore_l", k, -.85 - sin(q * 40) * .15, 0, 0).r("head", .15 * k, sin(q * 9) * .2 * k, 0);
        q = o.habit(1, 3, 3.2, 2); k = o.move > 0 ? 0 : bell(q);                                    // вистукує копитом чечітку
        if (k > 0) p.r("leg_r", -Math.max(0, sin(q * 44)) * .5 * k, 0, 0).r("shin_r", Math.max(0, sin(q * 44)) * .8 * k, 0, 0).r("body", 0, sin(q * 12) * .2 * k, 0);
        gestureLaugh(p, o.habit(2, 3, 3.2, 2.4)); fall(p, o, 5);
    }
    private static void gestureLaugh(Pose p, double q) { double k = bell(q), h = Math.abs(sin(q * 28)); if (k > 0) p.r("head", (-.4 + .2 * h) * k, 0, 0).r("jaw", .45 * h * k, 0, 0).t("body", 0, h * .7 * k, 0).r("body", -.12 * k, 0, 0); }

    // ── Гравець: рукавиці живуть окремо ────────────────────────────────────

    /** n: 0 чекає, 1 міняє казани, 2 програв раунд, 3 виграв; in[0..1] — куди тягнуться рукавиці (x лівої й правої), in[2] — наскільки. */
    static void hazard(Pose p, State o) {
        double t = o.t, br = sin(t * 1.5), work = o.in[2], glad = o.in[3], sad = o.in[4], bow = o.in[5];
        p.hide(glad > .4 ? "sulk" : "laugh"); if (sad <= .4) p.hide("sulk");
        double h = Math.abs(sin(t * 9)) * glad;
        p.t("body", sin(t * .8) * 1.5, br * 1.4 + h * 1.6 - 3 * sad, -1.5 * sad).r("body", .1 + .06 * br + .16 * work - .28 * glad + .3 * sad + .75 * bow, sin(t * .7) * .12 + (o.in[0] + o.in[1]) * -.006 * work, sin(t * 1.1) * .05 + sin(t * 30) * .02 * sad);
        p.r("head", -.05 + .14 * work - .25 * glad + h * .12 + .25 * sad + .2 * bow, glance(o, 1.4, 6) * .35 * (1 - work) - (o.in[0] + o.in[1]) * .008 * work, sin(t * 1.3) * .1 + .25 * glad * sin(t * 4)).r("hat", -.5 * bow + h * .06, 0, sin(t * 1.3 - .6) * .08).t("hat", 0, h * .8, 0).r("card", 0, 0, sin(t * 1.9) * .12).r("bow", 0, 0, sin(t * 2.7) * .07);
        p.r("sway_front", .1 + sin(t * 1.9) * .1, 0, 0).r("sway_back", .16 + sin(t * 1.9 + 1) * .12, 0, 0).r("sway_r", 0, 0, -.1 + sin(t * 1.7) * .08).r("sway_l", 0, 0, .1 - sin(t * 1.7 + .7) * .08).r("tail", .2 + sin(t * 2) * .18, 0, sin(t * 1.6) * .25).r("tail2", .2 + sin(t * 2 - .9) * .3, 0, sin(t * 1.6 - .9) * .4);
        for (int e = -1; e <= 1; e += 2) {
            String n = e < 0 ? "r" : "l"; double tx = o.in[e < 0 ? 1 : 0] - 17 * e, f = sin(t * 2.1 + e * 1.4), clap = glad * (9.5 + 0 * h);
            p.t("hand_" + n, sin(t * 1.3 + e) * 1.2 * (1 - work) + tx * work - e * (clap - 4 * Math.abs(sin(t * 9)) * glad), f * 2.2 * (1 - work) + (-4 + sin(t * 14 + e) * .7) * work + 5 * glad + 9 * sad, 3 * sin(t * 1.7 + e) * (1 - work) + 8 * work - 7 * sad).r("hand_" + n, -.35 + .2 * f - .55 * work - .8 * glad + 2.4 * sad, e * (.2 * f - 1.1 * glad), e * (.15 - .3 * glad) + .12 * f);
            p.r("thumb_" + n, 0, 0, sin(t * 3 + e) * .12 + e * .25 * work);
            for (int i = 0; i < 3; i++) p.r("finger_" + n + i, -.12 - Math.max(0, sin(t * 4 - i * .8 + e)) * .5 * (1 - work) - .35 * work - .9 * sad, 0, (i - 1) * .12);
        }
    }

    /** Казан: in[0] — біжить, in[1] — кришка відкинута, in[2] — тремтить. */
    static void pot(Pose p, State o) {
        double t = o.t, run = o.in[0], open = o.in[1], fear = o.in[2], w = t * 24 + o.id * 1.7, hop = Math.abs(sin(w * .5)) * 1.8 * run, br = sin(t * 2.2 + o.id);
        p.t("body", 0, hop + br * .25, 0).r("body", -.1 * run, 0, sin(w * .5) * .1 * run + sin(t * 38 + o.id) * .03 * fear + sin(t * 1.3 + o.id) * .03).r("lid", -1.75 * open - Math.max(0, sin(w * .5 + 1)) * .12 * run - Math.max(0, sin(t * 30 + o.id)) * .06 * fear - Math.max(0, sin(t * 1.7 + o.id * 2) - .8) * .5, 0, 0);
        for (int i = 0; i < 4; i++) { double f = w + (i == 0 || i == 3 ? 0 : Math.PI); p.r("foot" + i, sin(f) * .7 * run, 0, 0).t("foot" + i, 0, Math.max(0, Math.cos(f)) * 1.4 * run, 0); }
        for (int e = -1; e <= 1; e += 2) p.r("sway_ear" + e, 0, 0, e * (.08 + .3 * hop / 1.8 + .12 * fear * Math.abs(sin(t * 38))));
    }

    // ── вартовий корони ────────────────────────────────────────────────────

    static void guard(Pose p, State o) {
        double g = o.go, a = o.angry, w = o.walk, s = sin(w), br = sin(o.t * 1.3), greed = o.move == GREED ? key(o.s, 0, 0, .3, 1, 3.6, 1, 4, 0) : 0;
        stride(p, o, 12, 7, 3, .5 + .6 * a + 3 * greed, .1); common(p, o, 1.7); alive(p, o, 12, .9);
        p.r("body", .08 + .22 * g + br * .015 + .7 * greed, s * .2 * g, s * .1 * g).r("head", -.06 - .18 * g - .1 * greed, sin(o.t * 9) * .25 * greed, 0).r("crest", o.up.x * .1, 0, sin(o.t * 2) * .02).r("sway_ear1", 0, 0, sin(o.t * 2.4) * .1 + o.up.x * .4).r("sway_ear-1", 0, 0, -sin(o.t * 2.4) * .1 - o.up.x * .4);
        p.r("arm_r", -.55 - .75 * a + s * .22 * g, 0, -.1).r("fore_r", -.6 - .1 * a, 0, 0).r("arm_l", -.15 - s * .6 * g - .5 * a, 0, .12).r("fore_l", -.45 - .3 * a, 0, 0).r("plate_r", 0, 0, -Math.abs(s) * .1 * g).r("plate_l", 0, 0, Math.abs(s) * .1 * g);
        for (int e = -1; e <= 1; e += 2) p.to("arm_" + (e < 0 ? "r" : "l"), greed, -1.15 + sin(o.t * 13 + e * 1.5) * .3, 0, .12 * e).to("fore_" + (e < 0 ? "r" : "l"), greed, -.35 - Math.max(0, sin(o.t * 13 + e * 1.5)) * .5, 0, 0);      // згрібає монети
        if (o.swung < .85) { double u = o.swung / .85, c = key(u, 0, -.4, .2, 1, .5, 1.08, 1, 0), k = bell(cl(u * .9 + .1)) * (1 - greed); if (o.hits % 2 == 0) p.to("arm_r", k, -2.5 + 1.9 * cl(c), 0, -.1).to("fore_r", k, -.5 + .35 * cl(c), 0, 0).r("body", .4 * c * k, .3 * c * k, 0).t("body", 0, -.8 * cl(c) * k, 0); else p.to("arm_r", k, -1.2, .7 - 1.3 * c, 0).to("fore_r", k, -.2, 0, 0).r("body", .1 * k, .75 * c * k, 0); p.r("head", 0, -.35 * c * k, 0); }
        double q = o.habit(0, 3, 4.4, 2.6), k = bell(q);                                             // стукає ратищем
        if (k > 0) p.to("arm_r", k, -.75 - key(q * 2 % 1, 0, 0, .4, .4, .5, 0, 1, 0), 0, -.1).r("body", 0, 0, 0);
        q = o.habit(1, 3, 4.4, 2.8); k = bell(q); if (k > 0) p.r("head", -.2 * k + sin(q * 48) * .04 * k, sin(q * 8) * .5 * k, 0);       // нюхає золото
        q = o.habit(2, 3, 4.4, 2.6); k = bell(q); if (k > 0) p.to("arm_l", k, -1.75, -.1, .25).to("fore_l", k, -.95 + sin(q * 30) * .08, 0, 0).r("head", 0, 0, -.15 * k).r("crest", 0, 0, .1 * k);      // поправляє шолом
        fall(p, o, 5.5);
    }

    // ── Писар пекла ────────────────────────────────────────────────────────

    /** n: 0 вичитує договір, 1 прийшов по підпис; in[0] — пише, in[1] — лютує, in[2] — вклоняється. */
    static void clerk(Pose p, State o) {
        double t = o.t, u = o.s, br = sin(t * 1.2), write = o.in[0], rage = o.in[1], bow = o.in[2];
        p.t("hips", sin(t * .7) * 1.2, br * 1.3, 0).r("hips", .06 * bow, sin(t * .6) * .08, 0).r("body", .24 + br * .03 - .25 * rage + .5 * bow, sin(t * .6) * .06 - .1 * write, sin(t * 40) * .015 * rage).r("head", -.16 + .1 * write + .2 * bow - .1 * rage, glance(o, 2, 5) * .35 * (1 - write) + .3 * write, sin(t * .9) * .08).r("jaw", .04 + Math.max(0, sin(t * 6.5)) * .18 * (1 - bow) + .3 * rage, 0, 0).r("sway_beard", sin(t * 1.6) * .08, 0, sin(t * 1.3) * .06).r("sway_ruff", .05 + sin(t * 1.6) * .05, 0, 0);
        p.r("sway_front", .1 + sin(t * 1.8) * .08, 0, 0).r("sway_back", .14 + sin(t * 1.8 + 1) * .1, 0, 0).r("sway_r", 0, 0, -.08 + sin(t * 1.5) * .06).r("sway_l", 0, 0, .08 - sin(t * 1.5) * .06);
        p.r("arm_r", -.55 + br * .05, .05, -.12).r("fore_r", -.55, 0, 0).to("arm_r", write, -1.05 + sin(t * 9) * .06, -.4 + sin(t * 5) * .1, 0).to("fore_r", write, -.65 + sin(t * 13) * .07, 0, 0).to("arm_r", rage, -2.5 + sin(t * 15) * .12, 0, -.25).to("fore_r", rage, -.35, 0, 0).to("arm_r", bow, -.6, 0, -.35).to("fore_r", bow, -.5, 0, 0);
        p.r("arm_l", -.72 + br * .04, -.05, .1).r("fore_l", -.75, 0, 0).r("sleeve_r", .2 + sin(t * 2) * .06, 0, 0).r("sleeve_l", .2 + sin(t * 2 + 1) * .06, 0, 0);
    }

    private DealMoves() {}
}
