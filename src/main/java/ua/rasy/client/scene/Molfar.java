package ua.rasy.client.scene;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.*;
import net.minecraft.world.phys.Vec3;
import ua.rasy.client.scene.Props.Prop;

import static ua.rasy.Look.*;
import static ua.rasy.client.scene.Pix.*;

/** Сцени Мольфара: живий громовідвід, дуги між стрижнями, вівтарі чотирьох стихій і знаки на небі. */
final class Molfar {
    private static final String[] COLOR = {"#ff7a2a", "#8fdcff", "#e8f4ff", "#c98aff"};
    /** Візерунок знаків на небі. */
    private static final int[][][] SIGN = {{{0, 0}, {0, 1}, {-1, 1}, {1, 1}, {0, 2}, {0, 3}}, {{0, 0}, {0, 2}, {-1, 1}, {1, 1}, {0, 1}, {-1, 3}, {1, 3}, {-1, -1}, {1, -1}}, {{-1, 0}, {0, 1}, {1, 2}, {0, 0}, {1, 1}, {2, 3}}, {{0, 0}, {-1, 1}, {1, 1}, {-1, 2}, {1, 2}, {0, 3}}};

    static void cue(Prop p) {
        if (p.now.kind() == FLASH) { Edge.flash(0xb9a0ff, .9); Edge.shake(.6); }
        if (p.now.kind() == WAVE) { Edge.flash(0xc02020, .5); Edge.shake(.5); }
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
            case SIGNS -> signs(p, x, pt, 0, p.now.n() >> 8, p.now.n());
            case WAVE -> {
                double s = p.s(pt), q = cl(s / 1.1);
                x.glow("#ff3030", 0, 14, 0, 10 + 300 * q, 1 - q);
                for (int i = 0; i < 64; i++) { double a = i / 64.0 * 6.283; x.spark("#ff5040", Math.cos(a) * 110 * q, 3 + rnd(i, 1) * 5, Math.sin(a) * 110 * q, 5 * (1 - q)); }
                signs(p, x, pt, ez(s / 2), 4, p.now.n());
            }
            case FLY -> {
                double s = p.s(pt), q = ez(s / 1.6);
                x.in(0, 24 + 150 * q, 0);
                core(x, p.now.n(), 1.3);
                x.glow(COLOR[p.now.n()], 0, 6, 0, 70, 1);
                for (int i = 0; i < 24; i++) x.spark(COLOR[p.now.n()], (rnd(i, 1) - .5) * 10, -rnd(i, 2) * 60 * q, (rnd(i, 3) - .5) * 10, 2.4 * (1 - rnd(i, 2)));
                x.out();
            }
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

    private static void core(Pix x, int i, double s) {
        x.in(0, 0, 0).size(s);
        switch (i) {
            case 0 -> x.fire(0, 0, 0, .8);
            case 1 -> { x.in(0, 0, 0).ry(.7 + x.t * .5); x.box("ice", 0, 0, 0, 5, 16, 5); x.box("blue", 4, 0, 2, 3, 9, 3); x.box("blue", -3, 0, -3, 3, 7, 3); x.out(); }
            case 2 -> {
                x.in(0, 1, 0).ry(x.t * 2).rz(.3); x.box("wool", 0, 0, 0, 1, 15, 1); x.box(m("#f4f8ff"), 0, 4, 0, 5, 9, .8); x.box(m("#c9d8ea"), 0, 6, 0, 6.5, 4, .7); x.out();
                for (int k = 0; k < 18; k++) { double q = x.loop(k, .8), a = q * 9 + k; x.spark("#e8f4ff", Math.cos(a) * (3 + q * 7), q * 20, Math.sin(a) * (3 + q * 7), 1.4); }
            }
            default -> { x.box("amet", 0, 0, 0, 4, 13, 4); x.box("amet", -4, 0, 1, 3, 8, 3); x.box("amet", 3, 0, -3, 3, 6, 3); x.box(lit("#e2c2ff"), 0, 13, 0, 2, 2, 2); }
        }
        x.out();
    }

    private static void altar(Prop p, Pix x, float pt) {
        int i = p.now.n();
        double open = p.a(pt), k = p.shown(pt);
        x.in(0, -40 * (1 - k), 0);
        x.box("brick", 0, 0, 0, 24, 4, 24); x.box("brick", 0, 4, 0, 18, 5, 18); x.box("cobble", 0, 9, 0, 12, 6, 12);
        x.box(lit(COLOR[i]).fade(.35 + .5 * open), 0, 14.8, 0, 9, .5, 9);
        for (int j = 0; j < 4; j++) {                          // кам'яні пелюстки
            x.in(0, 14, 0).ry(j * 1.5708).in(0, 0, 6).rx(1.1 * open + x.sn(1.3, .02, j));
            x.box("brick", 0, 0, 0, 10, 10, 2.4); x.box("brick", 0, 10, 0, 6, 4, 2.2); x.box(lit(COLOR[i]).fade(.5 + .4 * open), 0, 4, 1.2, 3, 3, .5);
            x.out(); x.out();
        }
        if (open < .6) { x.in(0, 17 + x.sn(2, 1, i), 0); core(x, i, 1); x.out(); }
        x.glow(COLOR[i], 0, 24, 0, 60, .3 + .6 * open);
        for (int j = 0; j < 14; j++) { double q = x.loop(j, .35); x.spark(COLOR[i], (rnd(j, 1) - .5) * 22, 16 + q * 60, (rnd(j, 2) - .5) * 22, 1.8 * (1 - q)); }
        x.out();
    }

    /** Порядок показує небо: знаки спалахують один за одним, а вже запалені світять рівно. fall — сиплються вниз. */
    private static void signs(Prop p, Pix x, float pt, double fall, int have, int order) {
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), d = cam.subtract(p.now.at());
        double k = p.now.kind() == WAVE ? 1 - fall : p.shown(pt), turn = Math.atan2(d.x, d.z), cycle = x.t * 1.1 % 8;
        x.in(0, 170, 0).ry(turn);
        for (int n = 0; n < 4; n++) {
            int i = order >> n * 2 & 3;
            boolean done = n < have, now = (int) cycle == n, on = done || cycle >= n && cycle < 5.5;
            if (!on) continue;
            double s = (now && !done ? 1.5 : 1.1) * k * 2.2;
            x.in((n - 1.5) * 62, -fall * fall * (150 + 40 * rnd(n, 1)) + x.sn(1.2, 3, n), 0).rz(fall * (rnd(n, 2) - .5) * 4);
            for (int[] c : SIGN[i]) x.box(lit(COLOR[i]), c[0] * 6 * s, (c[1] - 1) * 6 * s, 0, 4.6 * s, 4.6 * s, 2);
            x.glow(COLOR[i], 0, 6, 0, 110 * s / 2.2, now ? .9 : .4);
            x.out();
        }
        x.out();
    }

    private Molfar() {}
}
