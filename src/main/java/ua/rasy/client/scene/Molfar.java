package ua.rasy.client.scene;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.sounds.*;
import net.minecraft.world.phys.Vec3;
import ua.rasy.client.scene.Props.Prop;

import static ua.rasy.Look.*;
import static ua.rasy.client.scene.Pix.*;

/** Сцени Мольфара: живий громовідвід, дуги між стрижнями, вівтарі чотирьох стихій та їхні випробування. */
final class Molfar {
    private static final String[] COLOR = {"#ff7a2a", "#7ad4ff", "#a8f5dc", "#c98aff"};

    static void cue(Prop p) {
        if (p.now.kind() == FLASH) { Edge.flash(0xb9a0ff, .9); Edge.shake(.6); }
        if (p.now.kind() == WAVE) { Edge.flash(0xc02020, .4); Edge.shake(.4); }
        if (p.now.kind() == FLY) { Edge.flash(0xffffff, .35); Edge.shake(.7); for (Prop o : Props.ALL.values()) if (o.now.kind() == RITE && o.now.at().distanceTo(p.now.at()) < 16) o.leave(Melt.WON, 2); }
    }

    static void tick(Prop p) {
        if (p.now.kind() != ROD || p.life % 20 != 0 || p.a < .03 && p.b < .03) return;
        // гул: що менше заряду, то нижчий тон
        Vec3 at = p.now.at();
        Minecraft.getInstance().level.playLocalSound(at.x, at.y + 1, at.z, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 1.4f, .6f + 1.2f * Math.max(p.a, p.b), false);
    }

    static void draw(Prop p, Pix x, float pt) {
        switch (p.now.kind()) {
            case ROD -> rod(p, x, pt);
            case ALTAR -> altar(p, x, pt);
            case PILLAR -> pillar(p, x, pt, p.at(pt).distanceTo(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()));
            case RITE -> rite(p, x, pt);
            case WAVE -> wave(p, x, pt);
            case FLY -> fly(p, x, pt);
            case HOP -> hop(p, x, pt);
            case GUST -> gust(p, x, pt);
            default -> { }
        }
    }

    // ── громовідвід ────────────────────────────────────────────────────────

    private static void rod(Prop p, Pix x, float pt) {
        double v = p.a(pt), sky = p.b(pt), k = p.shown(pt);
        x.in(0, -52 * (1 - k), 0);
        x.box("verd", 0, 0, 0, 10, 3, 10); x.box("verd", 0, 3, 0, 7, 2, 7); x.box("copper", 0, 4, 0, 3, 38, 3); x.box("copper", 0, 42, 0, 6, 6, 6); x.box(v > .02 ? lit("#e6d4ff") : m("copper"), 0, 48, 0, 2, 5, 2);
        for (int i = 0; i < 3; i++) {                          // кожне кільце — третина часу
            double on = cl(v * 3 - (2 - i)), y = 10 + i * 10 + on * 2 + sky * 9 + (on > 0 && on < .15 ? 0 : x.sn(3, .6 * on, i));
            x.in(0, y, 0).ry(x.t * on * 3 * (i % 2 == 0 ? 1 : -1) + i * .4 + sky * x.t);
            Mat g = on > .05 ? lit("#e6d4ff") : m("gold");
            x.box(g, 0, 0, 5, 11, 1.6, 2); x.box(g, 0, 0, -5, 11, 1.6, 2); x.box(g, 5, 0, 0, 2, 1.6, 9); x.box(g, -5, 0, 0, 2, 1.6, 9);
            x.out();
        }
        x.glow("#a98aff", 0, 45, 0, 60, Math.max(v, sky * .7) * (.85 + x.sn(23, .15)));
        for (int i = 0; i < 16 * v; i++) { double q = x.loop(i, 1.6), a = rnd(i, 1) * 6.283 + x.t * 3; x.spark("#d9ccff", Math.cos(a) * (4 + 6 * q), 8 + rnd(i, 2) * 40, Math.sin(a) * (4 + 6 * q), 1.4 * (1 - q)); }
        // перед небесною блискавкою камінці здіймаються довкола
        for (int i = 0; i < 26 * Math.ceil(sky); i++) {
            double q = cl(sky * 1.3 - rnd(i, 4) * .3), a = rnd(i, 1) * 6.283, d = 12 + rnd(i, 2) * 26;
            x.in(Math.cos(a) * d, q * 46 * rnd(i, 3) + x.sn(3, 1, i) * q, Math.sin(a) * d).ry(x.t + i).rx(i);
            if (q > .02) x.box("cobble", 0, 0, 0, 2 + rnd(i, 5) * 2, 2 + rnd(i, 6) * 2, 2);
            x.out();
        }
        x.out();
    }

    /** Видимі дуги між зарядженими стрижнями. */
    static void arcs(Pix x, Vec3 cam, float pt) {
        List<Prop> on = Props.ALL.values().stream().filter(p -> p.now.kind() == ROD && p.a > .05).toList();
        for (int i = 0; i < on.size(); i++) for (int j = i + 1; j < on.size(); j++) {
            Vec3 a = on.get(i).now.at().add(0, 2.8, 0), b = on.get(j).now.at().add(0, 2.8, 0);
            if (a.distanceTo(b) > 40 || a.distanceTo(cam) > 96) continue;
            x.ps.pushPose();
            x.ps.translate(a.x - cam.x, a.y - cam.y, a.z - cam.z);
            x.ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
            bolt(x, b.subtract(a).scale(16), Math.min(on.get(i).a(pt), on.get(j).a(pt)));
            x.ps.popPose();
        }
    }

    private static void bolt(Pix x, Vec3 to, double k) {
        int n = Math.max(6, (int) (to.length() / 14)), w = (int) (x.t * 10);
        Vec3 was = Vec3.ZERO;
        for (int i = 1; i <= n; i++) {
            double u = i / (double) n;
            Vec3 now = to.scale(u).add(i == n ? 0 : (rnd(i, w) - .5) * 9, i == n ? 0 : Math.sin(u * 3.14) * 12 + (rnd(i, w + 7) - .5) * 10, i == n ? 0 : (rnd(i, w + 3) - .5) * 9), d = now.subtract(was);
            x.in(was.x, was.y, was.z).ry(Math.atan2(-d.z, d.x)).rz(Math.asin(d.y / d.length()));
            x.box(lit("#cdb8ff"), d.length() / 2, -.8, 0, d.length() + 1, 1.2 + k, 1.2 + k);
            x.out();
            if (i % 3 == 0) x.glow("#a98aff", now.x, now.y, now.z, 34, k * .5);
            was = now;
        }
    }

    // ── вівтарі ────────────────────────────────────────────────────────────

    private static final String[] KIN = {"fire", "ice", "wind", "gem"};
    static final String[] NOTE = {"#ff7a9a", "#ffc85a", "#5af0c8", "#8aa2ff"};
    private static final int FIRE = 0, ICE = 1, WIND = 2, GEM = 3;

    /** Вівтар: a поступ випробування. Пелюстки розкриваються, уламки кружляють, серце стихії підіймається й розгоряється. */
    private static void altar(Prop p, Pix x, float pt) {
        int i = p.now.n();
        double open = p.a(pt), wake = cl((open - .9) * 10), busy = p.b(pt), k = p.shown(pt), live = Math.max(busy, wake);
        x.light = LightTexture.pack(Math.max(LightTexture.block(x.light), 9), LightTexture.sky(x.light));
        x.in(0, -46 * (1 - k), 0).size(1.3);
        Moves.Pose q = new Moves.Pose();
        for (int j = 0; j < 4; j++) {
            q.r("petal" + j + "in", .12 + 1.05 * ez(open) + x.sn(1.7, .03 + .04 * live, j * 1.3), 0, 0);
            double a = x.t * (.35 + .9 * live) + j * 1.5708, d = 21 + x.sn(.9, 1.5, j);
            q.t("shard" + j, Math.sin(a) * d - Math.sin(j * 1.5708 + .78) * 21, x.sn(1.3, 2.2, j) + 7 * live, Math.cos(a) * d - Math.cos(j * 1.5708 + .78) * 21).r("shard" + j, x.t * .4 * live, a, x.sn(.7, .2, j));
        }
        double up = x.sn(1.6, 1.2) + 11 * wake + 4 * busy;
        q.t("core", 0, up, 0).r("core", x.sn(1.1, .06), x.t * (i == WIND ? 0 : .5 + 1.4 * live), x.sn(.9, .06));
        if (i == WIND) for (int j = 0; j < 5; j++) { double w = 1 + x.sn(4, .08, j); q.r("swirl" + j, 0, x.t * (5 - j * .6) * (1 + live), 0).t("swirl" + j, x.sn(3, .8, j), 0, x.sn(2.6, .8, j + 1)).s("swirl" + j, w, 1, w); }
        Rig.of("altar_" + KIN[i]).still(x, q);
        double y = 30 + up;
        if (i == FIRE) for (int j = 0; j < 3; j++) Mavka.flame(x, Math.cos(j * 2.1 + x.t) * 1.6, y - 8 + j, Math.sin(j * 2.1 + x.t) * 1.6, .75 + .5 * live - j * .16, j);
        x.glow(COLOR[i], 0, y, 0, 70 + 50 * live, .35 + .4 * live);
        for (int j = 0; j < 14 + 26 * live; j++) { double e = x.loop(j, .3 + .4 * live), a = rnd(j, 1) * 6.283 + e * 4, d = 4 + rnd(j, 2) * 12 * (1 - e * .5); x.spark(j % 4 == 0 ? "#ffffff" : COLOR[i], Math.cos(a) * d, 20 + e * (50 + 60 * live), Math.sin(a) * d, 2 * (1 - e)); }
        for (int j = 0; j < 4; j++) x.glow(COLOR[i], j % 2 == 0 ? -13 : 13, 13, j < 2 ? -13 : 13, 14, .4 + x.sn(3, .12, j));
        x.out();
        if (busy > .02) {                                                // коло випробування на підлозі
            for (int j = 0; j < 40; j++) { double a = j / 40.0 * 6.283 + x.t * .25; if (j / 40.0 < Math.max(open, .02)) x.box(lit(COLOR[i]), Math.cos(a) * 118, .3, Math.sin(a) * 118, 7, 1.2, 7); else if (j % 2 == 0) x.box(lit(COLOR[i]).fade(.35 * busy), Math.cos(a) * 118, .3, Math.sin(a) * 118, 3, .8, 3); }
        }
    }

    /** Промінь у небо: його видно з будь-якої відстані, а чим далі, тим він товщий. */
    private static void pillar(Prop p, Pix x, float pt, double d) {
        int i = p.now.n();
        double on = p.a(pt), woke = p.b(pt), k = p.shown(pt) * (.45 + .55 * Math.max(on, woke * .6)), w = 5 * cl(d / 60 + .3) * (1 + d / 55), h = 4200, y = 52;
        x.in(0, 0, 0).ry(x.t * .4);
        x.box(lit("#ffffff").fade(.55 * k), 0, y, 0, w * .4, h, w * .4);
        x.box(lit(COLOR[i]).fade(.6 * k), 0, y, 0, w, h, w);
        x.box(lit(COLOR[i]).fade(.24 * k), 0, y, 0, w * 2, h, w * 2);
        x.out();
        for (int j = 0; j < 7; j++) {                                      // кільця біжать угору
            double q = x.loop(j, .12), r = w * (1.6 + q * 2);
            for (int e = 0; e < 8; e++) { double a = e * .785 + x.t * (j % 2 == 0 ? 1 : -1); x.box(lit(COLOR[i]).fade(.8 * k * (1 - q)), Math.cos(a) * r, y + q * 900, Math.sin(a) * r, w * .5, w * .35, w * .5); }
        }
    }

    // ── речі випробувань ───────────────────────────────────────────────────

    private static void rite(Prop p, Pix x, float pt) {
        int i = p.now.n() & 3, n = p.now.n() >> 2;
        double k = p.shown(pt), a = p.a(pt);
        x.light = LightTexture.pack(Math.max(LightTexture.block(x.light), 8), LightTexture.sky(x.light));
        Moves.Pose q = new Moves.Pose();
        switch (i) {
            case FIRE -> {
                if (a < .5) q.hide("hot");
                x.in(0, -22 * (1 - k), 0).size(1.15); Rig.of("brazier").still(x, q); x.out();
                for (int j = 0; j < 4; j++) Mavka.flame(x, (j == 0 ? 0 : Math.cos(j * 2.1) * 4), 18, (j == 0 ? 0 : Math.sin(j * 2.1) * 4), (j == 0 ? 1.7 : 1) * a * (1 + x.sn(8, .08, j)), j + n * 3);
                if (a < .5) for (int j = 0; j < 6; j++) { double e = x.loop(j + n * 7, .4); x.spark("#5a5058", (rnd(j, 1) - .5) * 9 + x.sn(2, 1, j), 19 + e * 20, (rnd(j, 2) - .5) * 9, 2.4 * (1 - e)); }
                x.glow("#ff8a2a", 0, 26, 0, 130, .5 * a);
            }
            case ICE -> {
                Prop hit = turned(p.now.at());
                double e = hit == null ? 0 : cl(1 - hit.s(pt) / .35), y = p.yaw(pt);
                if (a < .5) q.hide("shine");
                q.r("glass", x.sn(1.2, .03, n), 0, e * .1).t("glass", 0, x.sn(1.5, .35, n), 0).s("shine", 1, 1, 1);
                q.r("head", 0, Math.toRadians(y), 0);
                x.in(0, -24 * (1 - k), 0).size(1.15); Rig.of("prism").still(x, q); x.out();
                x.glow("#9be8ff", 0, 18, 0, 50, .25 + .5 * a);
                if (a > .5) beam(x, 0, 18, 0, Math.sin(Math.toRadians(y)) * p.now.b() * 16, 18, Math.cos(Math.toRadians(y)) * p.now.b() * 16, "#9be8ff", 2.6, p.now.b() >= 9 ? 1 : 0);
                if (n == 0) { Prop al = home(p.now.at()); if (al != null) { Vec3 f = al.now.at().subtract(p.now.at()).scale(16); beam(x, f.x, 46, f.z, 0, 18, 0, "#9be8ff", 2.6, 0); } }
            }
            case WIND -> {
                if (n == 15) {
                    double y = 8 + x.sn(2, 2);
                    q.r("q0", .25 + x.sn(1.4, .1), 0, x.sn(1.8, .16)).r("web1", 0, x.sn(5, .12), 0).r("web-1", 0, -x.sn(5, .12), 0);
                    x.in(0, y, 0).ry(x.t * 1.2).size(1.3 * k); Rig.of("plume").still(x, q); x.out();
                    x.glow("#bff2e0", 0, y + 4, 0, 90, .55);
                    for (int j = 0; j < 18; j++) { double e = x.loop(j, .6), b = e * 8 + j; x.spark("#e8fff8", Math.cos(b) * (3 + e * 14), y - 6 + e * 26, Math.sin(b) * (3 + e * 14), 1.8 * (1 - e)); }
                    return;
                }
                double tilt = x.sn(.9, .02, n);
                Prop g = gust(p.now.at());
                if (g != null) tilt += Math.sin(cl(g.s(pt) / 2.2) * 3.14) * x.sn(19, .035, n);
                for (int j = 0; j < 3; j++) q.r("blade" + j, 0, 0, x.sn(2.4, .14, j + n));
                x.in(0, -40 * (1 - ez(k * 1.4 - n * .04)), 0).rx(tilt).rz(tilt * .7); Rig.of("skystone" + n % 3).still(x, q); x.out();
                for (int j = 0; j < 8; j++) { double e = x.loop(j + n * 9, .5), b = e * 6 + j; x.spark("#e8f4f0", Math.cos(b) * 9 * (1 - e), -20 - e * 26, Math.sin(b) * 9 * (1 - e), 2 * (1 - e)); }
            }
            default -> {
                Prop hit = noted(p.now.at());
                double e = hit == null ? 0 : cl(1 - hit.s(pt) / .55), s = 1 + .16 * Math.sin(e * 3.14) * (e > 0 ? 1 : 0);
                for (int j = 0; j < 5; j++) q.r("g" + j, x.sn(38, .05 * e, j), 0, x.sn(34, .05 * e, j + 2));
                q.s("gems", s, 1 + .22 * e, s);
                if (e > .05) x.light = LightTexture.FULL_BRIGHT;
                x.in(0, -26 * (1 - k), 0).size(1.2); Rig.of("chime" + n).still(x, q); x.out();
                x.glow(NOTE[n], 0, 18, 0, 46 + 90 * e, .25 + .75 * e);
                for (int j = 0; j < 6; j++) { double o = x.loop(j + n * 5, .4); x.spark(NOTE[n], (rnd(j, 1) - .5) * 12, 10 + o * 26, (rnd(j, 2) - .5) * 12, 1.6 * (1 - o)); }
            }
        }
    }

    /** Промінь між точками; open — кінець нікуди не влучив і розсипається. */
    private static void beam(Pix x, double X, double Y, double Z, double tx, double ty, double tz, String c, double w, double open) {
        Vec3 d = new Vec3(tx - X, ty - Y, tz - Z);
        double len = d.length();
        x.in(X, Y, Z).ry(Math.atan2(d.x, d.z)).rx(-Math.asin(d.y / len));
        w *= 1 + x.sn(11, .1);
        x.box(lit("#ffffff"), 0, -w * .25, len / 2, w * .5, w * .5, len);
        x.box(lit(c).fade(.5), 0, -w / 2, len / 2, w, w, len);
        for (int i = 0; i < 10; i++) { double q = x.loop(i, .9); x.spark("#e8fbff", x.sn(9, 2, i), x.sn(8, 2, i + 2), q * len, 2); }
        if (open > 0) for (int i = 0; i < 12; i++) { double q = x.loop(i, 1.4); x.spark(c, (rnd(i, 1) - .5) * 26 * q, (rnd(i, 2) - .5) * 26 * q, len + q * 8, 3 * (1 - q)); }
        x.glow(c, 0, 0, len, 40, .5);
        x.out();
    }

    private static Prop cue(int kind, Vec3 at, double d) { Prop last = null; for (Prop p : Props.CUES) if (p.now.kind() == kind && p.now.at().distanceTo(at) < d) last = p; return last; }
    private static Prop noted(Vec3 at) { return cue(NOTED, at, 1); }
    private static Prop turned(Vec3 at) { return cue(TURNS, at, 1); }
    private static Prop gust(Vec3 at) { return cue(GUST, at, 24); }
    private static Prop home(Vec3 at) { for (Prop p : Props.ALL.values()) if (p.now.kind() == ALTAR && p.now.at().distanceTo(at) < 12) return p; return null; }

    /** Вогонь летить дугою. */
    private static void hop(Prop p, Pix x, float pt) {
        double q = (p.age + pt) / Math.max(1, p.now.n());
        if (q > 1.5) return;
        for (int i = 0; i < 9; i++) {
            double b = q - i * .055;
            if (b < 0 || b > 1) continue;
            double X = p.now.a() * 16 * b, Y = p.now.yaw() * 16 * b + Math.sin(b * 3.14) * 34, Z = p.now.b() * 16 * b;
            if (i < 3) Mavka.flame(x, X, Y, Z, 1.5 - i * .4, i); else x.spark(i % 2 == 0 ? "#ffb03a" : "#ff6a1a", X, Y + 6, Z, 6 - i * .5);
        }
    }

    /** Порив: спершу смуги шикуються, показуючи напрямок, тоді зриваються. */
    private static void gust(Prop p, Pix x, float pt) {
        double s = p.age + pt, warn = p.now.n(), q = cl(s / warn), go = cl((s - warn) / 14);
        if (go >= 1) return;
        x.in(0, 0, 0).ry(Math.atan2(p.now.a(), p.now.b()));
        for (int i = 0; i < 46; i++) {
            double X = (rnd(i, 1) - .5) * 210, Y = 8 + rnd(i, 2) * 200, Z = (rnd(i, 3) - .5) * 180 - 50 * q * rnd(i, 4) + go * go * 330, len = 10 + 26 * q + 60 * go;
            x.box(lit("#e8fff8").fade(.75 * q * (1 - go)), X, Y, Z, 1.6, 1.6, len);
            if (i % 4 == 0) for (int e = -1; e <= 1; e += 2) { x.in(X, Y, Z + len / 2).ry(e * .6); x.box(lit("#e8fff8").fade(.75 * q * (1 - go)), 0, 0, -5, 1.6, 1.6, 11); x.out(); }      // стрілки
        }
        x.out();
    }

    private static void wave(Prop p, Pix x, float pt) {
        double s = p.s(pt), q = ez(s / 1.1);
        x.glow("#ff3030", 0, 30, 0, 60 + 240 * q, 1 - q);
        for (int i = 0; i < 64; i++) { double a = i / 64.0 * 6.283; x.box(lit("#ff5040").fade(1 - q), Math.cos(a) * 140 * q, 2 + rnd(i, 1) * 5, Math.sin(a) * 140 * q, 6 * (1 - q) + 1, 6 * (1 - q) + 1, 6 * (1 - q) + 1); }
    }

    /** Вівтар прокинувся: стихія б'є стовпом у небо, а від підніжжя йде кільце. */
    private static void fly(Prop p, Pix x, float pt) {
        int n = p.now.n();
        double s = p.s(pt), q = ez(s / 1.6), ring = cl(s / 1.3);
        x.in(0, 0, 0).ry(s * 3); double w = 34 * (1 - q); x.box(lit(COLOR[n]).fade(.55 * (1 - q)), 0, 20, 0, w, 900 * ez(s * 2), w); x.box(lit("#ffffff").fade(.7 * (1 - q)), 0, 20, 0, w * .4, 900 * ez(s * 2), w * .4); x.out();
        for (int i = 0; i < 48; i++) { double a = i / 48.0 * 6.283, r = 20 + 170 * ez(ring); x.box(lit(i % 3 == 0 ? "#ffffff" : COLOR[n]).fade(1 - ring), Math.cos(a) * r, 1 + 10 * Math.sin(ring * 3.14), Math.sin(a) * r, 7, 7, 7); }
        for (int i = 0; i < 40; i++) { double e = cl(s * (.6 + rnd(i, 1) * .6) / 1.6), a = rnd(i, 2) * 6.283 + e * 7, r = 10 + 40 * rnd(i, 3); x.spark(i % 3 == 0 ? "#ffffff" : COLOR[n], Math.cos(a) * r, 20 + e * 190, Math.sin(a) * r, 5 * (1 - e)); }
        x.glow(COLOR[n], 0, 40, 0, 260, 1 - q);
    }

    private Molfar() {}
}
