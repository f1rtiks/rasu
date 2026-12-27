package ua.rasy.client.scene;

import static ua.rasy.Look.*;
import static ua.rasy.client.scene.Pix.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import ua.rasy.client.scene.Pix.Mat;
import ua.rasy.client.scene.Props.Prop;

/** Сцени Громовика: десять іскор довкола кулака, коло перед блискавкою, стовпи із зарядом, жили на руках, мідний велетень, пластини. */
final class Hromovyk extends Act {
    private static final String ARC = "#7af0ff";

    @Override int lasts(int k) { return switch (k) { case ZAP -> 14; case RISEN -> 64; case PLATED -> 24; default -> 0; }; }

    @Override
    void cue(Prop p) {
        Vec3 at = p.now.at(); int n = p.now.n();
        switch (p.now.kind()) {
            case ZAP -> {
                if (n == 0 || n == 2) { Kit.sound(at, SoundEvents.LIGHTNING_BOLT_THUNDER, n == 2 ? 3 : 2, n == 2 ? 1.3 : .9); Kit.sound(at, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.4, 1); if (Rails.near(at, 24)) { Edge.flash(n == 2 ? 0xffe08a : 0xdff6ff, .45); Edge.shake(.4); } }
                else Kit.sound(n == 3 ? p.at(1) : at, SoundEvents.TRIDENT_THUNDER.value(), n == 3 ? .3 : .8, 1.8);
            }
            case RISEN -> { Kit.sound(p.at(1), SoundEvents.WARDEN_EMERGE, 1.6, .7); Kit.sound(p.at(1), SoundEvents.COPPER_BREAK, 2, .4); if (Rails.near(p.at(1), 20)) Edge.shake(.8); }
            case PLATED -> { Kit.sound(p.at(1), SoundEvents.SHIELD_BREAK, 2, 1.4); Kit.sound(p.at(1), SoundEvents.AMETHYST_CLUSTER_BREAK, 2, .8); }
            default -> { }
        }
    }

    @Override
    void tick(Prop p) {
        switch (p.now.kind()) {
            case SPARKS -> { if (p.mine()) { Edge.gauge(p.now.n() / 9.0, p.now.n() >= 9 ? 0xffffff : 0x6ae4ff); if (p.now.n() >= 9) Edge.glow(0xbff4ff, .5); } if (p.now.n() >= 7 && p.life % 14 == 0) Kit.sound(p.at(1), SoundEvents.BEE_LOOP, .2, 2); }
            case AIM -> { if (p.age > (p.now.n() & 255)) return; if (Rails.near(p.now.at(), 4)) { double q = cl(p.age / (double) Math.max(1, p.now.n() & 255)); Edge.glow((p.now.n() & 256) != 0 ? 0xffd23a : 0x6ae4ff, .3 + .5 * q); }
                if (p.life % Math.max(2, 8 - p.age / 8) == 0) Kit.sound(p.now.at(), (p.now.n() & 256) != 0 ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.REDSTONE_TORCH_BURNOUT, .5, 1.2 + p.age * .02); }
            case PYLON -> { if (p.now.n() > 0 && p.life % 36 == 0) Kit.sound(p.now.at(), SoundEvents.BEACON_AMBIENT, .6, .8 + p.now.n() * .16); }
            case CHARGE -> { if (p.mine()) { Edge.gauge(p.now.a(), 0x6ae4ff); Edge.glow(0x6ae4ff, .2 + .25 * p.now.a() * (p.life % 20 < 5 ? 1.6 : 1)); } if (p.life % 20 == 0) Kit.sound(p.at(1), SoundEvents.WARDEN_HEARTBEAT, .5, 1.3); }
            case GIANT -> { p.turn += p.entity() instanceof LivingEntity m && m.swinging ? .3 : -.1; p.turn = cl(p.turn); if (p.life % 70 == 20) Kit.sound(p.at(1), SoundEvents.COPPER_BULB_TURN_ON, 2, .4); }
            default -> { }
        }
    }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double s = p.s(pt), k = Math.max(.01, p.shown(pt)); int n = p.now.n();
        switch (p.now.kind()) {
            case SPARKS -> { if (Kit.eyes(p)) { Kit.before(p, x, pt, -8, 16, 15); x.size(.55); ring(x, n); x.out(); } }
            case MARKED -> {
                boolean go = p.a(pt) > .5; double h = p.entity() == null ? 32 : p.entity().getBbHeight() * 16;
                for (int i = 0; i < 4; i++) { x.in(0, h + 14 + x.sn(3, 2), 0).ry(x.t * 1.6 + i * 1.5708); x.in(0, 0, 0).rz(.785); x.box(lit(go ? "#ffffff" : "#ffe07a"), 5, -5, 0, 3, 8, 2); x.out(); x.out(); }
                Kit.ring(x, lit(go ? "#ffffff" : "#ffe07a").fade(.7), 14 + x.sn(6, 1.5), 16, 3, .8); x.glow(go ? "#ffffff" : "#ffe07a", 0, h * .6, 0, go ? 130 : 80, .6);
                if (go) for (int i = 0; i < 3; i++) if (rnd((int) (x.t * 12) + i, 2) > .5) Kit.bolt(x, ARC, new Vec3((rnd(i, 5) - .5) * 60, h + 60, (rnd(i, 6) - .5) * 60), new Vec3(0, h * .7, 0), 1, (int) (x.t * 12) + i * 7, .8);
            }
            case AIM -> {
                if (p.age > (n & 255) + 1) return;
                boolean gold = (n & 256) != 0; String c = gold ? "#ffd23a" : "#6ae4ff"; double q = cl((p.age + pt) / Math.max(1, n & 255)), r = 40 * (1.9 - .9 * q) * (gold ? .8 : 1);
                Kit.ring(x, lit(c).fade(.3 + .7 * q), r, 32, 6, .6); Kit.ring(x, lit(c).fade(.35), 40 * (gold ? .8 : 1), 28, 3, .5);
                if (gold) { x.in(0, 1, 0).ry(x.t); for (int i = 0; i < 4; i++) { x.in(0, 0, 0).ry(i * 1.5708); x.box(lit(c), 0, 0, 12, 3, .8, 14); x.out(); } x.out(); x.box(lit(c).fade(.18), 0, 0, 0, 12, 700, 12); }
                for (int i = 0; i < 14; i++) { double u = x.loop(i, 1.4), a = rnd(i, 1) * 6.283, d = rnd(i, 2) * r; x.spark(gold ? "#fff0b0" : "#bff4ff", Math.cos(a) * d, u * 50 * q, Math.sin(a) * d, 4.5 * (1 - u)); }
                for (int i = 0; i < 3; i++) if (q > .4 && rnd((int) (x.t * 14) + i, 2) > .55) { double a = rnd((int) (x.t * 14) + i, 4) * 6.283; Kit.bolt(x, c, new Vec3(Math.cos(a) * r, 2, Math.sin(a) * r), new Vec3(0, 4, 0), .8, (int) (x.t * 14) + i, q); }
                x.line(lit(c).fade(.1 + .3 * q), new Vec3(0, 0, 0), new Vec3(40, 900, 26), 1 + q * 3);
            }
            case PYLON -> pylon(p, x, n);
            case ZAP -> {
                double q = cl((p.age + pt) / 12), f = 1 - q * q;
                if (n == 3) { Vec3 to = Kit.rel(p, pt); double h = p.entity() == null ? 20 : p.entity().getBbHeight() * 8; Kit.bolt(x, ARC, new Vec3(0, h, 0), to, 1.6, (p.age >> 1) * 5, f); return; }
                String c = n == 2 ? "#ffd23a" : ARC;
                Kit.bolt(x, c, new Vec3(n == 1 ? 14 : 60, n == 1 ? 180 : 1300, n == 1 ? -10 : 40), Vec3.ZERO, n == 1 ? 2 : 6, (p.age >> 1) * 3 + (int) p.now.at().x, f);
                Kit.ring(x, lit(c).fade(f), (n == 1 ? 26 : 70) * ez(q), 30, 5, .7); Kit.burst(x, "#dffaff", n == 1 ? 10 : 26, n == 1 ? 30 : 70, q, 2, n == 1 ? 3 : 5);
            }
            case CHARGE -> { if (Kit.eyes(p)) { for (int e = -1; e <= 1; e += 2) { Kit.before(p, x, pt, 9 * e, 16, 16); for (int i = 0; i < 3; i++) if ((int) (x.t * 9 + i + e) % 4 != 0) { x.in(rnd((int) (x.t * 9) + i, 1) * 3 - 1.5, i * 3 - 4, 0).rz(i % 2 == 0 ? .6 : -.6); x.box(lit(ARC), 0, 0, 0, .8, 3.6, .8); x.out(); } x.glow(ARC, 0, 0, 0, 24, .7 * p.a(pt)); x.out(); } }
                for (int i = 0; i < 9; i++) { double u = x.loop(i, 1.8), a = rnd(i, 1) * 6.283; x.spark("#aef2ff", Math.cos(a) * 12, u * 10, Math.sin(a) * 12, 3 * (1 - u)); } }
            case HEXES -> hexes(p, x, pt, n);
            case RISEN -> { double q = s / 3.2; for (int i = 0; i < 60; i++) { double u = x.loop(i, 1), a = rnd(i, 1) * 6.283, r = 10 + 44 * rnd(i, 2); x.in(Math.cos(a) * r, 60 * u * (1 - u) * 2.4 * (1 - q), Math.sin(a) * r).ry(i).rx(x.t * 4 + i); x.box(m(i % 3 == 0 ? "cobble" : "dirt").fade(cl(3 - 3 * q)), 0, 0, 0, 5, 5, 5); x.out(); }
                Kit.ring(x, m("dirt"), 46 * ez(q * 2), 20, 9, -2); Kit.smoke(x, "#8a7a60", 14, 0, 0, 0, 100, 40, .6, 2 * (1 - cl(q))); }
            case PLATED -> { double q = cl(s / 1.1), h = p.entity() == null ? 28 : p.entity().getBbHeight() * 8; for (int i = 0; i < 22; i++) { double a = rnd(i, 1) * 6.283, r = 26 + 60 * q * rnd(i, 2); x.in(Math.cos(a) * r, h + 40 * q * rnd(i, 3) - 90 * q * q, Math.sin(a) * r).ry(i).rz(s * 6 + i); x.box(lit(i % 2 == 0 ? "#b08aff" : "#e8dcff").fade(1 - q), 0, 0, 0, 6, 7, 1.4); x.out(); } x.glow("#c8a8ff", 0, h, 0, 220, 1 - q); }
            default -> { }
        }
    }

    /** Іскри довкола кулака: набиті світяться, порожні місця темні; десята біла. */
    private static void ring(Pix x, int n) {
        for (int i = 0; i < 10; i++) {
            double a = i * .6283 + x.t * (1.4 + n * .35), r = 7.4 + x.sn(5, .5, i);
            boolean on = i < n || n >= 9;
            x.in(Math.cos(a) * r, Math.sin(a) * r * .5, Math.sin(a) * r).ry(-a);
            if (!on) x.box(m("#2a4a58"), 0, 0, 0, 1, 1, 1);
            else { x.box(lit(n >= 9 ? "#ffffff" : ARC), 0, -.7, 0, 1.5, 1.5, 1.5); x.in(0, 1, 0).rz(.7); x.box(lit(n >= 9 ? "#ffffff" : "#d8fbff"), 0, 0, 0, .7, 2.6, .7); x.out(); }
            x.out();
        }
        x.glow(n >= 9 ? "#ffffff" : ARC, 0, 0, 0, 16 + n * 1.6, .25 + n * .03);
    }

    /** Мідний стовп: скільки іскрових кілець, такий і номер. Відданий гасне й синіє іржею. */
    private static void pylon(Prop p, Pix x, int n) {
        boolean on = n > 0; int c = Math.abs(n); String b = on ? "copper" : "verd";
        x.in(0, 0, 0).ry(Kit.turn(p));
        x.box("brick", 0, 0, 0, 22, 4, 22); x.box(b, 0, 4, 0, 14, 34, 14); x.box("verd", 0, 14, 0, 15, 3, 15); x.box("verd", 0, 30, 0, 15, 3, 15); x.box("verd", 0, 38, 0, 19, 5, 19); x.box("copper", 0, 43, 0, 5, 8, 5);
        for (int e = -1; e <= 1; e += 2) { x.box("iron", 7.6 * e, 18, 0, 1.6, 10, 4); for (int i = 0; i < 3; i++) { x.box("copper", 0, 18 + i * 3.4, 8 * e, 9, 1.6, 2); } }
        if (on) {
            x.box(lit(ARC), 0, 51, 0, 6, 6, 6);
            for (int j = 0; j < c; j++) { x.in(0, 62 + j * 9 + x.sn(2, 1, j), 0).ry(x.t * (j % 2 == 0 ? 2 : -2)); for (int i = 0; i < 4; i++) { x.in(0, 0, 0).ry(i * 1.5708); x.box(lit("#fff07a"), 0, 0, 9, 20, 2.4, 2.4); x.out(); } x.out(); }
            x.glow("#fff07a", 0, 62 + c * 4, 0, 90, .5); x.glow(ARC, 0, 54, 0, 60, .8);
            if (rnd((int) (x.t * 9), c) > .5) Kit.bolt(x, ARC, new Vec3(0, 54, 0), new Vec3(rnd((int) (x.t * 9), 2) * 30 - 15, 4, rnd((int) (x.t * 9), 3) * 30 - 15), .9, (int) (x.t * 9), .9);
        } else { x.box("#2a4a48", 0, 51, 0, 6, 6, 6); Kit.smoke(x, "#8a9a94", 4, 0, 56, 0, 8, 30, .4, .6); }
        x.out();
    }

    /** Шестикутні пластини довкола Візера; де вибито — діра. Коли всі вибито, видно, скільки він ще голий. */
    private static void hexes(Prop p, Pix x, float pt, int n) {
        double h = p.entity() == null ? 28 : p.entity().getBbHeight() * 8;
        for (int i = 0; i < 6; i++) {
            x.in(0, h - 4 + x.sn(1.6, 2, i), 0).ry(i * 1.0472 + x.t * .7); x.in(0, 0, 34);
            boolean on = i < n;
            if (on) { x.box(lit("#8a5af0").fade(.5), 0, -13, 0, 18, 26, 1); x.box(lit("#8a5af0").fade(.5), 0, -8, 0, 27, 16, 1); }
            for (int j = 0; j < 6; j++) { x.in(0, 0, .6).rz(j * 1.0472); x.box(on ? lit("#d8c8ff") : lit("#5a4a7a").fade(.5), 0, 14, 0, 17, 2, on ? 1.6 : .8); x.out(); }
            if (on) x.box(lit("#ffffff").fade(.5 + x.sn(3, .3, i)), 0, -2, 1, 4, 4, .6);
            x.out(); x.out();
        }
        if (n == 0) { x.glow("#ff5a5a", 0, h, 0, 160, .5 + x.sn(9, .3)); Kit.ring(x, lit("#ff6a5a").fade(.8), 20 + 40 * p.a(pt), 30, 4, 1); }
    }

    @Override
    void worn(Prop p, Body b, float pt) {
        if (p.now.kind() == SPARKS) { Pix x = b.arm(true); x.in(0, -10, 0).size(.9); ring(x, p.now.n()); x.out(); x.out(); }
        if (p.now.kind() == CHARGE) {
            double a = p.a(pt);
            for (int e = 0; e < 2; e++) { Pix x = b.arm(e == 0); for (int i = 0; i < 4; i++) if ((int) (x.t * 8 + i) % 4 != 0) for (int g = -1; g <= 1; g += 2) { x.in(0, -9 + i * 2.8, 2.15 * g).rz(i % 2 == 0 ? .5 : -.5); x.box(lit(ARC).fade(.4 + .6 * a), 0, 0, 0, .8, 3.2, .3); x.out(); } x.out(); }
            Pix x = b.head(); for (int i = 0; i < 9; i++) { x.in(-3 + i % 3 * 3, 8, -3 + i / 3 * 3).rz(x.sn(9, .15, i) + (i % 3 - 1) * .25); x.box("#fff6b0", 0, 0, 0, 1.1, 1 + 5 * a, 1.1); x.out(); } x.out();
            x = b.torso(); x.glow(ARC, 0, 6, 0, 70, .5 * a); x.out();
        }
    }

    // ── велетень ───────────────────────────────────────────────────────────

    @Override boolean replaces(Prop p) { return p.now.kind() == GIANT; }

    @Override
    void entity(Prop p, LivingEntity m, Pix x, float pt) {
        double up = ez((p.life + pt) / 46.0), hp = p.a(pt), f = m.walkAnimation.position(pt) * .5, w = Math.min(1, m.walkAnimation.speed(pt)) * .5, hit = p.turn;
        x.in(0, -56 * (1 - up), 0).ry(Kit.body(m, pt)).rz(up < 1 ? x.sn(20, .03) : 0).size(1.25);
        for (int e = -1; e <= 1; e += 2) { x.in(7 * e, 16, 0).rx(Math.sin(f) * w * e); x.box("copper", 0, -10, 0, 7, 11, 7); x.box("verd", 0, -16, 1, 9, 6, 11); x.box("iron", 0, -11, 0, 7.6, 1.4, 7.6); x.out(); }
        x.in(0, 16, 0).rx(Math.sin(f * 2) * .03 + hit * .25);
        x.box("copper", 0, 0, 0, 18, 7, 11); x.box("verd", 0, 6, 0, 28, 18, 16); x.box("copper", 0, 9, 8.2, 18, 12, 1.4); x.box("copper", 0, 24, 0, 22, 3, 13);
        x.box(lit(hp > .4 ? ARC : "#ff8a5a"), 0, 11, 9, 8 + x.sn(5, .6), 8 + x.sn(5, .6), 1); for (int i = 0; i < 4; i++) { x.in(0, 15, 9.4).rz(i * 1.5708 + x.t * .8); x.box("gold", 0, 5, 0, 7, 1.6, 1.4); x.out(); }
        for (int i = 0; i < 6; i++) if (rnd(i, 9) > hp) { x.in((rnd(i, 1) - .5) * 24, 9 + rnd(i, 2) * 12, 8.4).rz(rnd(i, 3) * 3); x.box(lit("#ffb43a"), 0, 0, 0, 1, 6, .8); x.out(); }
        for (int e = -1; e <= 1; e += 2) {
            x.box("gold", 15 * e, 19, 0, 5, 6, 9);
            x.in(19 * e, 22, 0).rx(up < 1 ? -2.6 * (1 - up) - .3 : -Math.sin(f) * w * e - hit * 2.2).rz(.08 * e); x.box("copper", 0, -12, 0, 8, 14, 9); x.box("verd", 0, -14, 0, 9, 2, 10); x.box("copper", 0, -28, 0, 10, 14, 11); x.box(lit(ARC).fade(.5 + x.sn(7, .4, e)), 5.2 * e, -24, 0, .5, 9, 1.6); for (int i = -1; i <= 1; i++) x.box("verd", i * 3.2, -32, 2, 2.6, 5, 7); x.out();
        }
        x.in(0, 27, 1).ry(-Math.toRadians(net.minecraft.util.Mth.wrapDegrees(net.minecraft.util.Mth.rotLerp(pt, m.yHeadRotO, m.yHeadRot) - net.minecraft.util.Mth.rotLerp(pt, m.yBodyRotO, m.yBodyRot))));
        x.box("copper", 0, 0, 0, 13, 11, 12); x.box("verd", 0, 9, 0, 14, 3, 13); x.box("verd", 0, 2, 6.4, 5, 5, 2); x.box("copper", 0, 12, 0, 3, 9, 3); x.box("gold", 0, 20, 0, 4, 3, 4); for (int e = -1; e <= 1; e += 2) if (up > .9) x.box(lit(m.hurtTime > 0 ? "#ffffff" : ARC), 3.4 * e, 5, 6.3, 3.4, 2.4, .6); x.out();
        x.out(); x.out();
        if (up > .9) x.glow(ARC, 0, 40, 0, 130, .35);
        if (hp < .5) Kit.smoke(x, "#c8d0d0", 8, 0, 50, 0, 40, 40, .7, 1);
    }
}
