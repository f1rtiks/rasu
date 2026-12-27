package ua.rasy.client.scene;

import static ua.rasy.Look.*;
import static ua.rasy.client.scene.Pix.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import ua.rasy.Rasy;
import ua.rasy.client.scene.Props.Prop;

/** Сцени Мідного автомата: ключ на спині, млин, креслення, прес, вали, котел. */
final class Avtomat extends Act {
    @Override int lasts(int k) { return k == REBUILT ? 60 : 0; }
    @Override void cue(Prop p) { if (p.now.kind() == REBUILT) { Kit.sound(p.at(1), SoundEvents.ITEM_BREAK, 1.6, .6); Kit.sound(p.at(1), SoundEvents.COPPER_BULB_TURN_ON, 1.6, .8); if (p.mine()) { Edge.flash(0xffb45a, .6); Edge.shake(.5); } } }

    @Override
    void tick(Prop p) {
        switch (p.now.kind()) {
            case WOUND -> {
                double w = p.now.a();
                p.look += p.now.b() > 0 ? 1.1 : -.02 - .07 * w;
                int every = w < .25 ? 26 - (int) (30 * w) : 12;           // цокання сповільнюється разом із тобою
                if (p.life % every == 0) Kit.sound(p.at(1), SoundEvents.NOTE_BLOCK_HAT.value(), w < .25 ? .8 : .35, w < .25 ? .6 : 1.4);
                if (p.now.b() > 0 && p.life % 4 == 0) Kit.sound(p.at(1), SoundEvents.STONE_BUTTON_CLICK_ON, .8, 1.6);
                if (p.mine()) { Edge.gauge(w, w < .25 ? 0xff5a2a : 0xffb45a); if (w < .25) Edge.glow(0x2a1c10, .8 - w * 2); }
            }
            case MILL -> p.look += (p.now.a() * 12 * 6.2832 - p.look) * .15;
            case BOILER -> { if (p.life % 34 == 0) Kit.sound(p.now.at(), SoundEvents.FURNACE_FIRE_CRACKLE, 1.4, .8); if (p.now.a() < .25 && p.life % 26 == 0) Kit.sound(p.now.at(), SoundEvents.FIRE_EXTINGUISH, .8, 1.7); if (Rails.near(p.now.at(), 24)) Edge.gauge(p.now.a(), p.now.a() < .25 ? 0xff4a2a : 0xffa03a); }
            default -> { }
        }
    }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double s = p.s(pt), k = Math.max(.01, p.shown(pt));
        switch (p.now.kind()) {
            case CRATE -> crate(p, x, k);
            case MILL -> mill(p, x, pt, k);
            case PART -> { x.in(0, 9 + x.sn(2, 1.5), 0).ry(x.t).size(1.5 * k); part(x, p.now.n(), null); x.out(); x.glow("#8fe0ff", 0, 12, 0, 60, .7 * k); x.box(lit("#8fe0ff").fade(.16 * k), 0, 0, 0, 9, 90, 9); Kit.ring(x, lit("#8fe0ff").fade(.5 * k), 13, 14, 3, .3); }
            case PRINT -> { Kit.before(p, x, pt, 21, 25 + x.sn(1.4, .6), 34).ry(3.6).rx(-.1).size(.4 * k); print(x, p.now.n(), p.life + pt); x.out(); }
            case PRESS -> press(p, x, pt, k);
            case GEAR -> socket(p, x, k);
            case SHAFT -> shaft(p, x, pt, k);
            case BOILER -> boiler(p, x, pt, k);
            case REBUILT -> {
                double q = s < 1 ? ez(s / .5) : 1 - ez((s - 1.2) / 1.4);
                for (int i = 0; i < 26; i++) { double a = rnd(i, 1) * 6.283, r = q * (14 + 34 * rnd(i, 2)); x.in(Math.cos(a) * r, 2 + 28 * rnd(i, 3) * (1 - q * .9), Math.sin(a) * r).ry(i + q * 6).rx(q * 5 + i); if (i % 5 == 0) Kit.gear(x, m("copper"), 3.4, 6, 1.6, 0); else x.box(i % 3 == 0 ? "verd" : "copper", 0, 0, 0, 3 + rnd(i, 4) * 4, 3 + rnd(i, 5) * 3, 2.4); x.out(); }
                x.glow("#ffb45a", 0, 18, 0, 120, s < 1 ? .3 : 1 - cl((s - 1.2) / 1.6));
            }
            default -> { }
        }
    }

    @Override
    void worn(Prop p, Body b, float pt) {
        if (p.now.kind() != WOUND) return;
        double w = p.a(pt), a = net.minecraft.util.Mth.lerp(pt, p.plook, p.look), k = Math.max(.01, p.shown(pt));
        Pix x = b.torso();
        x.in(0, 6.5, -2).size(k);
        x.box("copper", 0, -3, -.6, 5.6, 5.6, 1.4); x.in(0, 0, 0).rz(a); x.box("gold", 0, -1.1, -3.6, 2.2, 2.2, 6);
        for (int e = -1; e <= 1; e += 2) { x.box("gold", 4.6 * e, 1.6, -7, 6.4, 2, 1.8); x.box("gold", 4.6 * e, -3.6, -7, 6.4, 2, 1.8); x.box("gold", 6.9 * e, -2.6, -7, 1.9, 5.2, 1.8); x.box("gold", 2.2 * e, -2.6, -7, 1.9, 5.2, 1.8); }
        x.out(); x.glow("#ffb45a", 0, 0, -7, 26, .3 * w); x.out(); x.out();
        x = b.torso(); for (int e = -1; e <= 1; e += 2) { x.box("verd", 5.4 * e, 11.4, 0, 6, 1.6, 5.2); if (w < .3) Kit.smoke(x, "#f0f0f0", 5, 6 * e, 12, 0, 3, 14, 1, .7); } x.out();
        x = b.head(); for (int e = -1; e <= 1; e += 2) x.box(lit(w > .5 ? "#ffd23a" : w > .2 ? "#a06a1a" : "#4a2a14"), 2 * e, 3.2, 4.1, 2, 1.6, .5); x.out();
    }

    /** Мало заводу: рухи смикані, голова хилиться. */
    @Override
    void pose(Prop p, PlayerModel<?> m, float pt) {
        if (p.now.kind() != WOUND) return;
        float low = (float) cl((.3 - p.a(pt)) / .3);
        if (low <= 0) return;
        m.head.xRot += low * .55f; m.body.xRot += low * .08f;
        float jerk = (float) Math.signum(Math.sin(p.s(pt) * 9)) * low * .12f;
        m.rightArm.xRot += jerk; m.leftArm.xRot -= jerk; m.head.yRot += jerk * .6f;
        if (p.now.b() > 0) { m.rightArm.xRot = -.3f; m.leftArm.xRot = -.3f; }
    }

    // ── I ──────────────────────────────────────────────────────────────────

    private static void crate(Prop p, Pix x, double k) {
        x.in(0, 0, 0).ry(Kit.turn(p)).size(k);
        x.box("dark", 0, 0, 0, 15, 2, 15);
        for (int e = -1; e <= 1; e += 2) { x.box("plank", 6.6 * e, 2, 0, 1.8, 9, 14); x.box("plank", 0, 2, 6.6 * e, 14, 9, 1.8); x.box("copper", 7 * e, 2, 7 * e, 2, 9.6, 2); x.box("copper", -7 * e, 2, 7 * e, 2, 9.6, 2); }
        x.box(m("#1a1614"), 0, 3, 0, 12, 5, 12);
        x.in(0, 11, -7).rx(-.35 - Math.abs(x.sn(2.2, .25))); x.box("plank", 0, 0, 7, 15, 1.8, 15); x.box("copper", 0, .2, 7, 3, 2, 15.4); x.out();
        x.in(0, 9 + x.sn(2.2, 1), 1).ry(x.t * .7); Kit.gear(x, m("gold"), 5, 8, 2, x.t); x.out();
        x.out();
        x.glow("#ffc85a", 0, 12, 0, 46, .6 * k);
    }

    private static void mill(Prop p, Pix x, float pt, double k) {
        double a = net.minecraft.util.Mth.lerp(pt, p.plook, p.look), q = p.a(pt);
        x.in(0, 0, 0).size(k);
        x.box("polished_andesite", 0, 0, 0, 16, 6, 16); x.box("smooth_stone", 0, 6, 0, 14, 3, 14);
        x.in(0, 9, 0).ry(a); x.box("smooth_stone", 0, 0, 0, 13, 4.4, 13); x.in(0, 0, 0).ry(.785); x.box("polished_andesite", 0, .1, 0, 13, 4.2, 13); x.out();
        x.box("dark", 9, 2, 0, 9, 2, 2.4); x.box("plank", 12.6, 2, 0, 2, 9, 2); x.out();
        x.box("copper", 0, 13.4, 0, 6, 2, 6); x.box("raw_copper_block", 0, 15, 0, 4.4 * (1 - q) + .1, 3 * (1 - q) + .1, 4.4 * (1 - q) + .1);
        x.box("copper", 0, 3, 8.6, 5, 1.6, 3); for (int i = 0; i < (int) (q * 6 + .2); i++) x.box(m("#e07a4a"), (i % 3 - 1) * 4.4, .2 + i / 3 * 2.4, 12, 4, 2.2, 7);
        x.out();
        if (Math.abs(p.look - p.plook) > .02) for (int i = 0; i < 12; i++) { double u = x.loop(i, 2); x.spark("#e8dcc0", Math.cos(i) * (7 + 7 * u), 9 - 6 * u, Math.sin(i) * (7 + 7 * u), 2); }
        x.in(0, 21, 0).ry(Kit.face(p.now.at())); for (int i = 0; i < 12; i++) x.box(q * 12 > i + .4 ? lit("#ffb45a") : m("#4a3a2a"), (i - 5.5) * 2.4, 0, 0, 1.7, 2.6, 1); x.out();
    }

    // ── II ─────────────────────────────────────────────────────────────────

    /** Деталі самоскладання: серце-шестерня, скляна колба, пружина. flat — лише обрис. */
    private static void part(Pix x, int n, Mat flat) {
        Mat c = flat != null ? flat : m("copper"), g = flat != null ? flat : m("gold"), v = flat != null ? flat : lit("#8fe0ff");
        if (n == 0) { x.in(0, 0, 0); Kit.gear(x, c, 5, 8, 2.4, 0); x.box(v, 0, -1.4, 0, 2.8, 2.8, 4.6); x.out(); }
        else if (n == 1) { x.box(g, 0, -5.4, 0, 5, 1.8, 5); x.box(flat != null ? flat : v.fade(.75), 0, -3.6, 0, 3.8, 7.4, 3.8); x.box(g, 0, 3.8, 0, 5, 1.8, 5); x.box(c, 0, 5.6, 0, 1.6, 1.6, 1.6); }
        else for (int i = 0; i < 6; i++) { x.in(0, -5 + i * 2, 0).ry(i * .5).rz(.16); x.box(i % 2 == 0 ? c : g, 0, 0, 0, 6.4, 1.2, 6.4); x.out(); }
    }

    /** Синій аркуш з обрисами; знайдена деталь стоїть на своєму місці справжня. */
    private static void print(Pix x, int found, float age) {
        x.box(m("#1c4a8a"), 0, -13, 0, 44, 28, .8); x.box("bone", 0, -15, 0, 46, 2, 2); x.box("bone", 0, 15, 0, 46, 2, 2);
        for (int i = 0; i < 9; i++) x.box(m("#2f62aa"), (i - 4) * 5, -13, .5, .3, 28, .2);
        for (int i = 0; i < 5; i++) x.box(m("#2f62aa"), 0, -11 + i * 5.6, .5, 44, .3, .2);
        for (int i = 0; i < 3; i++) {
            x.in((i - 1) * 14, 1, 1.4).ry(i < found ? Math.sin(age * .05 + i) * .5 : 0).size(i < found ? 1.15 : 1);
            if (i < found) part(x, i, null); else { x.size(1, 1, .1); part(x, i, lit("#a8d0ff").fade(.35 + .15 * Math.sin(age * .1 + i))); }
            x.out();
            if (i < found) x.box(lit("#7aff9a"), (i - 1) * 14, -10, .8, 6, 1, .4);
        }
        x.glow("#5a9aff", 0, 0, -4, 60, .35);
    }

    /** Прес із кружалом: стрілка бігає, під молотом із кожним влучанням росте тулуб автомата. */
    private static void press(Prop p, Pix x, float pt, double k) {
        double q = p.a(pt), at = (p.age + pt) % p.now.n() / p.now.n(), hit = cl(1 - (p.age + pt) / 7);
        x.in(0, 0, 0).ry(Kit.turn(p)).size(k);
        x.box("polished_andesite", 0, 0, 0, 26, 4, 18); for (int e = -1; e <= 1; e += 2) { x.box("copper", 11 * e, 4, -2, 3, 44, 4); x.box("verd", 11 * e, 46, -2, 5, 4, 6); }
        x.box("copper", 0, 44, -2, 26, 5, 6);
        double y = 30 - 9 * hit; x.box("iron", 0, y + 5, -2, 4, 44 - y - 5, 4); x.box("iron_block", 0, y, -2, 16, 6, 12);
        x.box("copper", 0, 4, -2, 8, 11 * cl(q * 3 + .1), 5); if (q > .3) for (int e = -1; e <= 1; e += 2) x.box("verd", 6 * e, 7, -2, 3.4, 8 * cl(q * 3 - 1), 4); if (q > .6) { x.box("copper", 0, 15, -2, 7, 6 * cl(q * 3 - 2 + .3), 6); for (int e = -1; e <= 1; e += 2) x.box(q > .95 ? lit("#ffd23a") : m("#2a1c10"), 1.8 * e, 17, 1.2, 1.5, 1.4, .6); }
        x.in(0, 36, 8); Kit.dial(x, 11, p.now.b(), p.now.yaw() / 100, at, "#ffffff"); boolean ok = at >= p.now.b() && at <= p.now.yaw() / 100; if (ok) x.glow("#4aff6a", 0, 0, 3, 50, .7); x.out();
        x.out();
        if (hit > 0) Kit.burst(x, "#ffd84a", 22, 34, 1 - hit, 18, 2.6);
    }

    // ── III ────────────────────────────────────────────────────────────────

    /** Гніздо на валу. Мала шестерня подвоює, рівна нічого не міняє, велика ділить навпіл. */
    private static void socket(Prop p, Pix x, double k) {
        int g = p.now.n(); boolean ok = p.now.a() > 0;
        x.in(0, 0, 0).size(k);
        x.in(0, 0, 0).ry(Kit.flip(p));
        x.box("polished_andesite", 0, 0, 0, 12, 3, 12); x.box("dark", 0, 3, -5, 4, 13, 3); x.in(0, 14, 0); x.box("iron", 0, -1.4, -1, 2.8, 2.8, 9);
        if (g == 0) { x.box(lit("#ffd86a").fade(.4 + x.sn(3, .25)), 0, -4, 3, 8, 8, .6); x.box("dark", 0, -3.2, 3.2, 6.4, 6.4, .6); }
        else { double r = g == 1 ? 11.5 : g == 2 ? 8 : 5.4, sp = g == 1 ? .8 : g == 2 ? 1.6 : 3.2; x.in(0, 0, 3); Kit.gear(x, m(g == 1 ? "copper" : g == 2 ? "verd" : "gold"), r, g == 1 ? 12 : g == 2 ? 9 : 6, 3, x.t * sp * (ok ? 1.4 : .5)); x.out(); }
        x.out();
        if (ok) x.glow("#7aff9a", 0, 14, 4, 40, .5);
        x.out(); x.out();
    }

    /** Циферблат над кінцем валу: зелена зона там, де треба, стрілка там, де є. */
    private static void shaft(Prop p, Pix x, float pt, double k) {
        int now = p.now.n() >> 16, from = p.now.n() >> 8 & 255, want = p.now.n() & 255; boolean ok = p.now.a() > 0;
        x.in(0, 0, 0).size(k);
        x.box("dark", 0, -16, -3, 3, 22, 3);
        x.box("iron", -26, -3.4, 0, 52, 2.4, 2.4);
        x.in(0, 6, 0).ry(Kit.flip(p));
        double to = now == 0 ? 0 : now / 14.0;
        p.look += (to - p.look) * .06;
        Kit.dial(x, 10, want / 14.0 - .035, want / 14.0 + .035, p.look + (now == 0 ? 0 : x.sn(23, ok ? .002 : .008)), ok ? "#4aff6a" : "#ff5a3a");
        x.out();
        Kit.label(x, net.minecraft.network.chat.Component.literal((now == 0 ? "?" : "" + (1 << now)) + " / " + (1 << want)), 27, .9, ok ? 0x7aff9a : 0xffe0a0);
        if (ok) x.glow("#4aff6a", 0, 6, 3, 60, .6);
        x.out();
    }

    // ── IV ─────────────────────────────────────────────────────────────────

    private static void boiler(Prop p, Pix x, float pt, double k) {
        double h = p.a(pt), hp = p.b(pt), j = h > .75 ? x.sn(40, .3) : 0;
        x.in(j, 0, 0).ry(Kit.turn(p)).size(k);
        x.box("brick", 0, 0, 0, 26, 9, 26); x.box("#1a1210", 0, 1, 13.1, 12, 7, .6); x.fire(0, 1, 11, .3 + .7 * h);
        for (int e = 0; e < 2; e++) { x.in(0, 9, 0).ry(e * .785); x.box("copper", 0, 0, 0, 22, 26, 22); x.box("verd", 0, 5, 0, 23, 2, 23); x.box("verd", 0, 19, 0, 23, 2, 23); x.out(); }
        x.box("copper", 0, 35, 0, 15, 5, 15); x.box("gold", 0, 40, 0, 6, 4, 6); x.box("iron", 8, 36, 0, 2, 12, 2);
        if (h > .55) x.box(lit("#ff4a1a").fade((h - .5) * .7), 0, 9.2, 0, 23.2, 9, 23.2);
        x.in(0, 24, 12.4); Kit.dial(x, 6, .3, .9, .06 + h * .88, h < .25 ? "#ff3a2a" : "#ffffff"); x.out();
        Kit.cracks(x, 18, 18, 12, hp); x.in(0, 0, 0).ry(1.57); Kit.cracks(x, 18, 18, 12, hp); x.out();
        if (h > .1) Kit.smoke(x, "#f4f6f8", (int) (4 + 14 * h), 8, 48, 0, 5, 40, .9, 1.1);
        x.in(0, 52, 0); for (int i = 0; i < 10; i++) x.box(hp * 10 > i ? lit("#7aff9a") : m("#3a2a24"), (i - 4.5) * 2.6, 0, 0, 2, 2.4, 1); x.out();
        x.out();
        x.glow("#ff8a2a", 0, 8, 10, 70 * h + 20, .4 + h * .5);
    }
}
