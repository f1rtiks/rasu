package ua.rasy.client.scene;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import ua.rasy.client.scene.Props.Prop;
import ua.rasy.upyr.Crypt;

import static ua.rasy.Look.*;
import static ua.rasy.client.scene.Pix.*;

/** Родовий склеп: печать зі сходами, домовини варти, чаші крові й прийоми Предка. */
final class Vault extends Act {
    private static final String BLOOD = "#c40f28", LIGHT = "#ff2b43", DEEP = "#5c0a16";

    @Override void cue(Prop p) {
        switch (p.now.kind()) {
            case ENTERED -> { if (p.mine()) Edge.flash(0x0a0205, 1); }
            case ANCIENT -> { if (p.now.n() == Crypt.MORPH || p.now.n() == Crypt.SCREAM) Edge.shake(.5); }
            default -> { }
        }
    }

    @Override int lasts(int kind) { return switch (kind) { case ANCIENT -> 100; case BLED -> 34; case SPIKED -> 40; case SIPPED -> 16; case CREAK -> 24; case ENTERED -> 20; default -> 0; }; }

    @Override void tick(Prop p) { if (p.now.kind() == SEALED && p.age == 60 && Minecraft.getInstance().player.distanceToSqr(p.now.at()) < 900) Edge.shake(.6); }

    @Override void draw(Prop p, Pix x, float pt) {
        switch (p.now.kind()) {
            case SEALED -> sealed(p, x, pt);
            case NICHE -> {
                double a = ez(p.a(pt)), y = Math.toRadians(-p.now.yaw());
                x.in(0, 0, 0).ry(y).in(0, 0, -5).size(1.9); Upyr.coffin(x, a * a, a < .01 && Math.sin(x.t * .7 + p.now.n() * 2) > .97 ? Math.sin(x.t * 40) * .5 : 0, a < .5 ? .25 : .5); x.out(); x.out();
            }
            case BOWL -> bowl(p, x, pt);
            case BLED -> bled(p, x, pt);
            case SPIKED -> spiked(p, x, pt);
            case CREAK -> { double q = cl(p.s(pt) / 1.1); for (int i = 0; i < 30; i++) { double a = rnd(i, 1) * 6.283, d = 10 + 26 * q * rnd(i, 2); x.spark(i % 3 == 0 ? "#8a7a72" : "#4a3a34", Math.cos(a) * d, 2 + rnd(i, 3) * 34 * (1 - q * .7), Math.sin(a) * d, 4 * (1 - q)); } }
            case SIPPED -> { double q = cl(p.s(pt) / .8); for (int i = 0; i < 18; i++) { double a = i * .7 + q * 4, d = 26 * (1 - q); x.spark(i % 3 == 0 ? LIGHT : BLOOD, Math.cos(a) * d, 26 + rnd(i, 1) * 14, Math.sin(a) * d, 2.6); } }
            case ANCIENT -> move(p, x, pt);
            default -> { }
        }
    }

    // ── вхід ───────────────────────────────────────────────────────────────

    /** Плаский обідок із коробок: r у пікселях. */
    private static void ring(Pix x, Mat2 m, double r, double y, double w, double h, int n, double from, double to) {
        for (int i = 0; i < n; i++) { double a = from + (to - from) * (i + .5) / n; x.in(Math.sin(a) * r, y, Math.cos(a) * r).ry(a); x.box(m.of(i), 0, 0, 0, Math.abs(to - from) * r / n + .6, h, w); x.out(); }
    }
    private interface Mat2 { Mat of(int i); }

    private static void sealed(Prop p, Pix x, float pt) {
        double s = p.s(pt), k = p.shown(pt), glow = .55 + .25 * Math.sin(s * 3), open = ez((s - 2.6) / 1.2), y = Math.toRadians(-p.now.yaw());
        x.in(0, 0, 0).ry(y);
        // печать: два кола, шестикутна зірка й сім знаків спалахують один за одним
        ring(x, i -> lit(i % 2 == 0 ? BLOOD : LIGHT).fade(cl(s * 2 - i * .03) * glow), 38, .25, 1.4, .35, 44, 0, 6.283); ring(x, i -> lit(BLOOD).fade(cl(s * 2 - i * .03) * glow), 30, .25, .8, .35, 36, 0, 6.283);
        for (int i = 0; i < 6; i++) { double a = i * 1.0472; x.in(0, .2, 0).ry(a).in(0, 0, 15); x.box(lit(BLOOD).fade(cl(s * 1.6 - i * .15) * glow), 0, 0, 0, 52, .35, 1.1); x.out(); x.out(); }
        for (int i = 0; i < 7; i++) { double a = i * .8976 + s * .12; x.in(Math.sin(a) * 34, .3 + Math.max(0, Math.sin(s * 2 + i)) * 2, Math.cos(a) * 34).ry(a); x.box(lit(LIGHT).fade(cl(s * 1.4 - i * .2)), 0, 0, 0, 1, .5, 4); x.box(lit(LIGHT).fade(cl(s * 1.4 - i * .2)), 0, 0, i % 2 == 0 ? 1.5 : -1.5, 3.4, .5, 1); x.out(); }
        x.glow(LIGHT, 0, 8, 0, 90, .35 * k);
        x.in(0, 0, -4).size(1.75 * k); Upyr.coffin(x, 0, s < 3 ? Math.max(0, Math.sin(s * 14)) * .8 : 0, .5 + .3 * Math.sin(s * 3)); x.out();
        // сходи вниз: кам'яна горловина виростає із землі
        if (open > 0) {
            x.in(0, -14 * (1 - open), 38);
            for (int e = -1; e <= 1; e += 2) { x.box("black", 15 * e, 0, 0, 5, 9, 36); x.box("basalt", 15 * e, 9, 0, 6, 2, 37); x.box("black", 15 * e, 9, -15, 6, 12, 6); x.box("gold", 15 * e, 21, -15, 3, 2, 3); x.fire(15 * e, 23, -15, .32); }
            x.box("black", 0, 0, -16, 25, 9, 4); x.box("basalt", 0, 9, -16, 25, 2, 5);
            for (int i = 0; i < 5; i++) { Mat m = m("basalt"); x.box(m, 0, 0, 15 - i * 6.2, 25, 7.6 - i * 1.7, 6.2); x.box(lit(DEEP).fade(.25 + i * .18), 0, 7.7 - i * 1.7, 15 - i * 6.2, 24.6, .2, 6.1); }
            x.glow(LIGHT, 0, 7, -6, 60, .8 * open);
            for (int i = 0; i < 34; i++) { double q = x.loop(i, .45), a = rnd(i, 1) * 6.283, d = 40 * (1 - q) * (1 - q); x.spark(i % 3 == 0 ? LIGHT : "#3a121e", Math.cos(a) * d * .5, 14 * (1 - q) + 2, -4 + Math.sin(a) * d, 2.6 * open); }
            x.out();
        }
        if (s > 2.6 && s < 3.8) { double q = (s - 2.6) / 1.2; for (int i = 0; i < 50; i++) { double a = rnd(i, 1) * 6.283, d = 24 + 24 * q; x.spark(i % 2 == 0 ? "#6a5c54" : "#3f3631", Math.cos(a) * d, 2 + rnd(i, 2) * 26 * Math.sin(q * 3.1), 38 + Math.sin(a) * d, 4.5 * (1 - q)); } }
        x.out();
    }

    // ── чаші ───────────────────────────────────────────────────────────────

    private static void bowl(Prop p, Pix x, float pt) {
        double a = ez(p.a(pt)), w = x.sn(2.2, .25, p.now.n());
        x.box("basalt", 0, 0, 0, 6, 2, 6); x.box("gold", 0, 2, 0, 3, 2, 3); x.box("black", 0, 4, 0, 9, 1.5, 9);
        for (int e = -1; e <= 1; e += 2) { x.box("black", 5.5 * e, 5, 0, 2, 4.4, 13); x.box("black", 0, 5, 5.5 * e, 9, 4.4, 2); x.box("gold", 5.7 * e, 9.2, 0, 2.2, 1, 13.4); x.box("gold", 0, 9.2, 5.7 * e, 9.4, 1, 2.2); x.box("bone", 7.4 * e, 6, 0, 1.4, 2.4, 2.4); x.box("bone", 0, 6, 7.4 * e, 2.4, 2.4, 1.4); }
        if (a > .02) { x.box(lit(BLOOD), 0, 5.2, 0, 9.4, 3.2 * a + w * .3, 9.4); x.glow(LIGHT, 0, 12, 0, 44, a * .8); for (int i = 0; i < 10; i++) { double q = x.loop(i, .5); x.spark(LIGHT, (rnd(i, 1) - .5) * 9, 9 + q * 18, (rnd(i, 2) - .5) * 9, 1.6 * a * (1 - q)); } }
        else x.glow(DEEP, 0, 8, 0, 18, .4);
    }

    /** Кров із вартового тече стрічкою до чаші. */
    private static void bled(Prop p, Pix x, float pt) {
        double s = p.s(pt), tx = p.now.a() * 16, ty = p.now.yaw() * 16 - 10, tz = p.now.b() * 16;
        for (int i = 0; i < 54; i++) {
            double q = s * 1.05 - i / 54.0 * .7;
            if (q < 0 || q > 1) continue;
            double e = ez(q), w = Math.sin(q * 3.14);
            x.spark(i % 5 == 0 ? "#ff8a8a" : i % 2 == 0 ? LIGHT : BLOOD, tx * e + Math.sin(q * 9 + i) * 3 * w, ty * e + w * 30 + Math.cos(q * 8 + i) * 2.4 * w, tz * e + Math.cos(q * 9 + i) * 3 * w, 2.2 + 1.6 * rnd(i, 1));
        }
    }

    // ── прийоми ────────────────────────────────────────────────────────────

    private static void spiked(Prop p, Pix x, float pt) {
        double n = p.now.n() / 20.0, s = p.s(pt), q = cl(s / n), up = s < n ? 0 : Math.min(ez((s - n) / .1), 1 - ez((s - n - .5) / .35));
        double r = 20 * (1 - Math.pow(1 - q, 2)) * (s < n + .8 ? 1 : cl(1 - (s - n - .8) * 3));
        if (r > .5) {                                              // калюжа росте, обідок стягується: коли зійдуться, буде удар
            for (int i = 0; i < 3; i++) { x.in(0, .15 + i * .12, 0).ry(i * .52); x.box(lit(i == 2 ? BLOOD : DEEP), 0, 0, 0, r * (1.9 - i * .5), .3, r * (1.5 - i * .3)); x.out(); }
            if (s < n) ring(x, i -> lit(LIGHT), 20 + 16 * (1 - q), .5, 1.2, .5, 24, 0, 6.283);
        }
        // хто стоїть просто в шипах, бачить вістря перед собою, а не суцільне червоне
        net.minecraft.world.phys.Vec3 cam = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        if (Math.hypot(cam.x - p.now.at().x, cam.z - p.now.at().z) < 1.5) up *= .46;
        if (up > 0) for (int i = 0; i < 9; i++) {
            double a = i * 2.4, d = i == 0 ? 0 : 7 + 9 * rnd(i, 1), h = (i == 0 ? 44 : 20 + 14 * rnd(i, 2)) * up;
            x.in(Math.cos(a) * d, 0, Math.sin(a) * d).rx(Math.sin(a) * .3 * (i == 0 ? 0 : 1)).rz(-Math.cos(a) * .3 * (i == 0 ? 0 : 1)).ry(a);
            double w = i == 0 ? 7 : 4.6; x.box(lit("#7d0d1c"), 0, 0, 0, w, h * .45, w); x.box(lit(BLOOD), 0, h * .4, 0, w * .68, h * .35, w * .68); x.box(lit("#ff6a78"), 0, h * .72, 0, w * .36, h * .28, w * .36); x.out();
        }
        if (s > n && s < n + .5) { double e = (s - n) * 2; for (int i = 0; i < 26; i++) { double a = rnd(i, 1) * 6.283, d = 6 + 30 * e * rnd(i, 2); x.spark(i % 3 == 0 ? "#ff8a8a" : BLOOD, Math.cos(a) * d, 40 * e - 44 * e * e + 6 + rnd(i, 3) * 14, Math.sin(a) * d, 3 * (1 - e)); } }
    }

    private static void move(Prop p, Pix x, float pt) {
        double s = p.s(pt), t = s * 20;
        Vec3 here = p.at(pt), at = p.now.at().subtract(here).scale(16);
        double floor = (61 - here.y) * 16;
        switch (p.now.n()) {
            case Crypt.SCYTHE -> {                                 // смуга на рівні грудей: хто присів, того не зачепить
                double k = cl(s * 3) * cl((1.7 - s) * 3), blow = cl((s - .84) / .4), yaw = p.entity() instanceof LivingEntity m ? Math.toRadians(-m.yBodyRot) : 0;
                if (s < .95) { ring(x, i -> lit(i % 2 == 0 ? LIGHT : BLOOD).fade(k * (.45 + .3 * Math.sin(s * 22))), 86 - 10 * cl(s), 21, 1.6, .8, 60, 0, 6.283); ring(x, i -> lit(BLOOD).fade(k * .35), 86, .4, 1.4, .4, 60, 0, 6.283); }
                if (s > .84 && s < 1.5) for (int j = 0; j < 4; j++) { int q = j; ring(x, i -> lit(q == 0 ? "#ffb0b0" : q == 1 ? LIGHT : BLOOD).fade(cl((i + 2) / 20.0) * cl((1.5 - s) * 3)), 50 + j * 12, 20 - j, 11, 1.2, 22, yaw - 1.25 + blow * 6.283 - 2.4, yaw - 1.25 + blow * 6.283); }
            }
            case Crypt.WALL -> {
                double go = Math.max(0, t - 16) * .42 * 16, y = Math.toRadians(-p.now.yaw()), k = cl(s * 2) * cl((4.6 - s) * 3);
                boolean z = Math.abs(Math.cos(y)) > .5;
                double gap = p.now.a() * 16 * (z ? Math.signum(Math.cos(y)) : -Math.signum(Math.sin(y))), half = p.now.b() * 16;
                x.in(at.x, floor, at.z).ry(y);
                for (int i = 0; i < 6; i++) x.box(lit("#ffd9a0").fade(k * .5 * cl(1 - i * .14)), gap, .3, go + 14 + i * 14, 40, .3, 5);       // світла стежка показує, де прогалина
                for (int e = -1; e <= 1; e += 2) x.box(lit("#ffd9a0").fade(k * .55), gap + 24 * e, 0, go, 1.4, 44, 1.4);
                int n = (int) (half * 2 / 15);
                for (int i = 0; i < n; i++) { double px = -half + 15 * (i + .5); if (Math.abs(px - gap) < 27) continue; for (int j = 0; j < 3; j++) { int id = i * 3 + j; x.in(px + Math.sin(x.t * 5 + id) * 3, 6 + j * 15 + Math.sin(x.t * 6 + id * 2) * 4, go + (rnd(id, 1) - .5) * 16 - (1 - cl(s / .8)) * 60 * rnd(id, 2)).size(1.25 * k); Upyr.bat(x, id, 0); x.out(); } }
                x.out();
            }
            case Crypt.VANISH, Crypt.STRIKE -> {
                boolean hit = p.now.n() == Crypt.STRIKE;
                double q = cl(s / .9);
                if (!hit && q < 1) for (int i = 0; i < 14; i++) { double a = i * 2.4 + q * 2, d = 8 + 90 * q; x.in(Math.cos(a) * d, 14 + rnd(i, 1) * 30 + 20 * q, Math.sin(a) * d).ry(-a + 1.57).size(1.2 * (1 - q)); Upyr.bat(x, i, 0); x.out(); }
                if (hit && s < 1) { x.glow(LIGHT, 0, 44, 0, 70 * cl(s * 4), 1 - s); for (int i = 0; i < 26; i++) { double z = x.loop(i, .8), a = rnd(i, 1) * 6.283; x.spark("#1a0c12", Math.cos(a) * 26 * (1 - z), rnd(i, 2) * 50, Math.sin(a) * 26 * (1 - z), 4 * (1 - s)); } }
            }
            case Crypt.MORPH -> { double q = cl(s / 1.5), out = cl((s - 1.45) / .6); for (int i = 0; i < 60; i++) { double a = rnd(i, 1) * 6.283 + s * 3, d = s < 1.45 ? 80 * (1 - q) + 12 : 12 + 90 * out; if (out < 1) x.spark(i % 3 == 0 ? LIGHT : i % 3 == 1 ? BLOOD : "#1a0c12", Math.cos(a) * d, 4 + rnd(i, 2) * 60, Math.sin(a) * d, 5 * (1 - out)); } x.glow(LIGHT, 0, 36, 0, 130, q * (1 - out)); }
            case Crypt.DIVE -> {                                   // доріжка, якою він пронесеться
                double k = cl(s * 5) * cl((1.9 - s) * 3), len = Math.hypot(p.now.a(), p.now.b()) * 16, a = Math.atan2(p.now.a(), p.now.b());
                x.in(at.x, floor, at.z).ry(a);
                x.box(lit(DEEP).fade(k * .8), 0, .2, len / 2 - 20, 34, .3, len + 30);
                for (int i = 0; i < len / 14; i++) { double z = len - (i * 14 + s * 90) % len; for (int e = -1; e <= 1; e += 2) { x.in(e * 5.5, .5, z).ry(e * .7); x.box(lit(LIGHT).fade(k), 0, 0, 0, 15, .5, 3); x.out(); } }
                ring(x, i -> lit(LIGHT).fade(k), 26, .6, 2, .5, 26, 0, 6.283);
                x.out();
            }
            case Crypt.SCREAM -> {
                for (int j = 0; j < 3; j++) { double r = (t - 20 - j * 16) * .5 * 16, k = cl((22 * 16 - r) / 60); if (r <= 2 || k <= 0) continue; ring(x, i -> lit(i % 2 == 0 ? LIGHT : "#ff8a8a").fade(k), r, floor, 3, 7 + 2 * Math.sin(t), (int) Math.min(90, 16 + r / 3), 0, 6.283); ring(x, i -> lit(BLOOD).fade(k * .6), r - 7, floor, 5, 3, (int) Math.min(90, 16 + r / 3), 0, 6.283); }
            }
            case Crypt.STUN -> { double k = cl(s * 3) * cl((3 - s) * 2); for (int i = 0; i < 6; i++) { double a = i * 1.047 + s * 4; x.in(Math.cos(a) * 20, 52 + Math.sin(s * 5 + i) * 2, Math.sin(a) * 20).ry(-a).size(.42 * k); Upyr.bat(x, i, 0); x.out(); } if (s < .6) for (int i = 0; i < 40; i++) { double a = rnd(i, 1) * 6.283, d = 20 + 90 * s; x.spark(i % 2 == 0 ? "#6a5c54" : "#3f3631", Math.cos(a) * d, 3 + rnd(i, 2) * 16, Math.sin(a) * d, 5 * (1 - s / .6)); } }
            default -> { }
        }
    }
}
