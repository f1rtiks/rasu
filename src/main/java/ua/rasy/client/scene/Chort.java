package ua.rasy.client.scene;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import ua.rasy.Rasy;
import ua.rasy.client.scene.Props.Prop;

import static ua.rasy.Look.*;
import static ua.rasy.client.scene.Pix.*;

/** Сцени Чорта: торг і підробка, троє зі свічками, казани духа в капелюсі, корона й тривога, договір. */
final class Chort extends Act {
    /** Знаки прокляттів: надрізане серце, порожній нагрудник, розбита пляшка, заплющене око, ланцюг. */
    private static final double[][][] SIGN5 = {{{-3, 1, 5, 4}, {3, 1, 5, 4}, {0, -3, 7, 4}, {0, -5, 3, 3}}, {{-4, 2, 4, 3}, {4, 2, 4, 3}, {0, -5, 9, 7}}, {{0, 3, 3, 4}, {-2, -5, 4, 8}, {3, -5, 3, 6}}, {{0, -1, 12, 2}, {-5, -3, 2, 2}, {0, -4, 2, 2}, {5, -3, 2, 2}},
            {{-4, -2, 5, 5}, {4, -2, 5, 5}, {0, 0, 5, 1.6}}};

    @Override int lasts(int k) { return switch (k) { case TRADE -> 26; case HORNS -> 80; case SWAP -> 30; case OPEN -> 40; case ALARM -> 60; case BRAND -> 30; case SIGN -> 60; default -> 0; }; }

    @Override
    void cue(Prop p) {
        Vec3 at = p.now.at();
        switch (p.now.kind()) {
            case HORNS -> { Kit.sound(at, p.now.n() > 0 ? SoundEvents.WITCH_CELEBRATE : SoundEvents.CANDLE_EXTINGUISH, 2, p.now.n() > 0 ? .6 : .8); if (p.now.n() == 0) Edge.glow(0x000000, 1); }
            case OPEN -> Edge.glow(p.now.a() > 0 ? 0xff5ab0 : 0x401020, 1);
            case ALARM -> { Edge.shake(.5); Edge.flash(0xc01020, .6); Kit.sound(at, SoundEvents.RAID_HORN.value(), 3, .7); }
            case BRAND -> Kit.sound(at, SoundEvents.FIRE_EXTINGUISH, 1, .7);
            case SIGN -> { Edge.flash(0xffffff, 1); Edge.shake(.9); Kit.sound(at, SoundEvents.DEEPSLATE_BREAK, 2, .5); Kit.sound(at, SoundEvents.LIGHTNING_BOLT_THUNDER, .8, .5); }
            default -> { }
        }
    }

    @Override
    void tick(Prop p) {
        if (!p.mine()) return;
        if (p.now.kind() == CROWNED) { Edge.glow(0xc01020, p.a * (.7 + .3 * Math.sin(p.age * .3))); if (p.life % 12 == 0 && p.entity().getDeltaMovement().horizontalDistanceSqr() > .001) Kit.sound(p.at(1), SoundEvents.CHAIN_STEP, .5, 1.8); }
        if (p.now.kind() == BRANDS) Edge.glow(0x7a0a3a, .22);
    }

    private static ItemStack item(int id) { return new ItemStack(BuiltInRegistries.ITEM.byId(id)); }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double s = p.s(pt), k = p.shown(pt);
        switch (p.now.kind()) {
            case CLOUD -> cloud(p, x, pt);
            case TRADE -> {
                Entity v = p.entity();
                if (v == null) return;
                Vec3 a = p.now.at().add(0, 1.2, 0), b = v.getEyePosition(pt).add(0, -.4, 0), o = p.at(pt);
                if (p.now.a() > 0) { Vec3 c = a; a = b; b = c; }
                double q = ez(s / 1.1);
                Vec3 at = a.lerp(b, q).subtract(o).scale(16);
                x.item(item(p.now.n()), at.x, at.y + Math.sin(q * 3.14) * (p.now.a() > 0 ? 22 : 14), at.z, 11, null);
                x.glow("#ffe07a", at.x, at.y + Math.sin(q * 3.14) * 16, at.z, 26, .6 * (1 - q));
            }
            case SAY -> say(p, x, pt);
            case HORNS -> horns(p, x, pt);
            case POTS -> pots(p, x, pt);
            case OPEN -> {
                double q = cl(s / 1.8);
                Kit.burst(x, p.now.a() > 0 ? "#ff5ab0" : "#3a3038", 44, 50, q, 24, 4);
                if (p.now.a() > 0) x.fire(0, 20 + 30 * q, 0, 1 - q * .8);
            }
            case CROWN -> {
                x.box("red", 0, 0, 0, 14, 3, 14); x.in(0, 3 + x.sn(2, .6) + 1, 0).ry(x.t); crown(x); x.out();
                x.box(lit("#ffe07a").fade(.2 * k), 0, 0, 0, 13, 110, 13); x.box(lit("#fff2c0").fade(.18 * k), 0, 0, 0, 6, 120, 6);
                x.glow("#ffd84a", 0, 8, 0, 70, .7 * k);
                for (int i = 0; i < 16; i++) { double q = x.loop(i, .3); x.spark("#ffe9a0", (rnd(i, 1) - .5) * 14, q * 80, (rnd(i, 2) - .5) * 14, 2 * (1 - q)); }
            }
            case CROWNED -> {                                    // за втікачем сиплються монети
                double a = p.entity() instanceof LivingEntity m ? Kit.body(m, pt) : 0;
                x.ry(a);
                for (int i = 0; i < 22; i++) { double q = x.loop(i, .8); x.in((rnd(i, 1) - .5) * 14, Math.max(0, 1 - q * 2.2) * 26 + .3, -8 - q * 50).ry(i + x.t * 6); x.box(lit("#ffd84a").fade(1 - q), 0, 0, 0, 3, q < .45 ? 3 : .8, .8); x.out(); }
            }
            case GAZER -> {
                Entity e = p.entity();
                if (e == null) return;
                String c = new String[]{"#8a8a8a", "#ffd23a", "#ff2a2a"}[Math.min(2, p.now.n())];
                x.in(0, e.getBbHeight() * 16 + 12 + x.sn(3, 1), 0).ry(Kit.face(p.at(pt)));
                x.box(lit(c), 0, -(p.now.n() == 0 ? .7 : 3), 0, 12, p.now.n() == 0 ? 1.4 : 6, 2); x.box(lit(c), 0, -(p.now.n() == 0 ? .5 : 1.8), 0, 16, p.now.n() == 0 ? 1 : 3.6, 1.8);
                if (p.now.n() > 0) x.box("#111111", p.now.n() == 1 ? x.sn(2, 3) : 0, -2.2, 1.2, 3, 4.4, .6);
                x.glow(c, 0, 0, 0, 34, p.now.n() * .4);
                x.out();
            }
            case ALARM -> {                                      // світло біжить від корони назовні
                double q = s / 3 * 420;
                for (int i = 0; i < 26; i++) { double a = rnd(i, 1) * 6.283, d = 40 + rnd(i, 2) * 340, on = cl(1 - Math.abs(q - d) / 60); double y = Kit.ground(p.now.at(), Math.cos(a) * d, Math.sin(a) * d); if (on > 0 && !Double.isNaN(y)) { x.box(lit("#ffc85a").fade(on), Math.cos(a) * d, y + 14, Math.sin(a) * d, 5, 6, 5); x.glow("#ffb43a", Math.cos(a) * d, y + 17, Math.sin(a) * d, 90, on); } }
                Kit.ring(x, lit("#ff4a3a").fade(1 - s / 3), q, 60, 7, 1);
            }
            case SLAB -> slab(p, x, pt, 0);
            case SIGN -> slab(p, x, pt, ez((s - .1) / .7));
            case BRAND -> {
                var me = p.entity();
                if (me == null) return;
                Vec3 d = p.now.at().subtract(p.at(pt)).scale(16);
                double q = ez(s / 1);
                x.in(d.x * (1 - q), d.y * (1 - q) + 18 * q, d.z * (1 - q)).ry(Kit.face(p.at(pt))).size(1 - q * .55); mark(x, p.now.n(), 1); x.glow("#ff4a8a", 0, 0, 0, 40, .8); x.out();
            }
            default -> { }
        }
    }

    // ── I. торг ────────────────────────────────────────────────────────────

    /** Хмарка з річчю, якої хоче житель. У хитруна блиск біжить у зворотний бік. */
    private static void cloud(Prop p, Pix x, float pt) {
        Entity e = p.entity();
        if (e == null) return;
        boolean sly = p.now.a() > 0;
        x.in(0, e.getBbHeight() * 16 + 16 + x.sn(2, 1.2), 0).ry(Kit.face(p.at(pt))).size(Math.max(.01, p.shown(pt)) * .8);
        x.box("wool", 0, -9, 0, 24, 18, 2); x.box("wool", 0, -11, 0, 18, 22, 2); x.box("wool", -7, -15, 0, 5, 4, 2); x.box("wool", -10, -19, 0, 3, 3, 2);
        x.item(item(p.now.n()), 0, 0, 1.8, 15, null);
        double q = x.t * .6 % 2.4;
        if (q < 1) x.box(lit("#ffffff").fade(.7 * Math.sin(q * 3.14)), (sly ? 1 : -1) * (12 - 24 * q), -9, 2.6, 1.6, 18, .4);
        x.out();
        if (sly && x.t % 7 < 1.4) for (int i = 0; i < 3; i++) x.spark("#b98a6a", 5 + x.sn(16, 1.5), 25 + i, 5, 1.4);      // чухає ніс
    }

    // ── II. хто бреше ──────────────────────────────────────────────────────

    private static void candle(Pix x, double lean, double k) { x.box("wool", 0, 0, 0, 4, 8, 4); x.box("dark", 0, 8, 0, .8, 1.6, .8); x.in(0, 9, 0).rx(lean); x.fire(0, 0, 0, .35 * k); x.out(); }

    private static void say(Prop p, Pix x, float pt) {
        Entity e = p.entity();
        if (e == null) return;
        double k = p.shown(pt), body = e instanceof LivingEntity m ? Kit.body(m, pt) : 0;
        x.in(0, 0, 0).ry(body);                                  // столик зі свічкою
        x.box("dark", 0, 0, 14, 3, 11 * k, 3); x.box("plank", 0, 11 * k, 14, 14, 2, 10); x.in(0, 13 * k, 14); candle(x, p.a(pt) * .8, 1 + p.a(pt) * .7); x.out();
        x.out();
        int w = p.now.n();
        if (w < 0) return;
        var man = Rasy.t("chort.q2.man." + (w & 3));
        Kit.label(x, w >> 3 > 0 ? Rasy.t("chort.q2.wants", item(w >> 3).getHoverName()) : Rasy.t("chort.q2." + ((w & 4) != 0 ? "cloud_lies" : "cloud_honest"), man), 48 + x.sn(2, .8), .75, p.now.a() > .5 ? 0xffffe07a : 0xffffffff);
    }

    /** Викрито: на стіні за спиною виростає рогата тінь. Помилка: лише дим від свічок. */
    private static void horns(Prop p, Pix x, float pt) {
        double s = p.s(pt), k = ez(s / .8) * cl(4 - s);
        if (p.now.n() == 0) { for (int i = 0; i < 20; i++) { double q = x.loop(i, .5); x.spark("#5a5458", x.sn(2, 3, i), 22 + q * 40, 14, 4 * (1 - q) * cl(4 - s)); } return; }
        x.ry(-Math.toRadians(p.now.yaw())).in(0, 0, -14).size(1 + .35 * k);
        Mat sh = m("#0a0508").fade(.86 * k);
        x.box(sh, 0, 0, 0, 26, 34, 1); x.box(sh, 0, 34, 0, 18, 16, 1);
        for (int e = -1; e <= 1; e += 2) { x.in(e * 7, 48, 0).rz(-e * .35); x.box(sh, 0, 0, 0, 4, 16 * k, 1); x.out(); x.box(lit("#ff3a4a").fade(k), e * 4, 41, .8, 4, 2.4, .5); }
        x.box(lit("#ff3a4a").fade(k), 0, 36.5, .8, 9, 1.4, .5);
        x.out();
        x.glow("#ff2a3a", 0, 40, -10, 90, .5 * k);
    }

    // ── III. казани ────────────────────────────────────────────────────────

    private static void pots(Prop p, Pix x, float pt) {
        Prop swap = null, open = null;
        for (Prop c : Props.CUES) { if (c.now.at().distanceToSqr(p.now.at()) > 16) continue; if (c.now.kind() == SWAP) swap = c; if (c.now.kind() == OPEN) open = c; }
        double k = p.shown(pt);
        x.ry(-Math.toRadians(p.now.yaw()));                      // z — від гравця, x — уздовж казанів
        for (int i = 0; i < 3; i++) {
            double px = (1 - i) * 32, pz = 0, run = 0;
            if (swap != null) {
                int a = swap.now.n() & 3, b = swap.now.n() >> 2 & 3;
                double q = swap.s(pt) / Math.max(.1, swap.now.a());
                if (q < 1 && (i == a || i == b)) {
                    boolean sham = (swap.now.n() & 16) != 0;           // вдає обмін: добіг до половини й вернувся
                    double f = sham ? Math.sin(q * 3.14) * .5 : ez(q), to = (1 - (i == a ? b : a)) * 32;
                    px += (to - px) * f; pz = Math.sin((sham ? f : q) * 3.14) * (i == a ? 22 : -22); run = 1;
                }
            }
            x.in(px, -10 * (1 - k) + Math.abs(x.sn(16, 1.8, i)) * run, pz);
            for (int e = 0; e < 4; e++) { x.in((e % 2 * 2 - 1) * 5.5, 4, (e / 2 * 2 - 1) * 5.5).rx(run * Math.sin(x.t * 22 + e * 1.57) * .7); x.box("#2c2c32", 0, -4, 0, 2.4, 4.4, 2.4); x.out(); }
            x.box("#2c2c32", 0, 4, 0, 15, 11, 15); x.box("#1a1a1e", 0, 15, 0, 17, 2.4, 17); x.box("#0c0a0c", 0, 17.2, 0, 13, .4, 13);
            if (p.now.n() == i + 1) { x.fire(0, 17 + 16 * (1 - cl(p.now.a())) + x.sn(4, 1), 0, .7); x.glow("#ff4a9a", 0, 30, 0, 60, .8); }
            x.out();
        }
        boolean clap = open != null && open.now.a() > 0;
        x.in(0, 48 + x.sn(1.6, 3), 34).ry(3.1416).rz(x.sn(1.1, .08));   // дух: капелюх, очі, усмішка й рукавиці
        x.box("#3a2434", 0, 8, 0, 34, 3.4, 34); x.box("#3a2434", 0, 11, 0, 20, 20, 20); x.box("red", 0, 12, 0, 21, 4, 21);
        for (int e = -1; e <= 1; e += 2) x.box(lit("#ffe14a"), 6 * e, 0, 8, 4, open == null ? 5 * (x.t % 4 < .12 ? .2 : 1) : 6, 1);
        double[] teeth = {3, 1, 0, 1, 3};
        for (int i = 0; i < 5; i++) x.box(lit("#ffffff"), (i - 2) * 4.6, -12 + teeth[i], 8, 4.2, clap ? 5 : 3, 1);
        for (int e = -1; e <= 1; e += 2) { double c = clap ? 9 + Math.abs(x.sn(14, 8)) : 36; x.in(e * c, clap ? -4 : -18 + x.sn(4, 3, e), 14); x.box("wool", 0, 0, 0, 11, 11, 9); x.box("wool", -e * 7, 3, 0, 4, 6, 5); x.out(); }
        x.glow("#ff4a9a", 0, 6, 4, 110, .35);
        x.out();
    }

    // ── IV. корона ─────────────────────────────────────────────────────────

    private static void crown(Pix x) {
        x.box("gold", 0, 0, 0, 10, 3, 10);
        for (int i = 0; i < 4; i++) { x.in(0, 0, 0).ry(i * 1.571); x.box("gold", 4, 3, 4, 2, 3, 2); x.box("gold", 0, 3, 4, 2, 2, 2); x.box(lit("#ff3a7a"), 0, .8, 5.1, 2, 1.6, .4); x.out(); }
    }

    @Override
    void worn(Prop p, Body b, float pt) {
        if (p.now.kind() == CROWNED) {
            Pix x = b.head();
            double a = p.a(pt);
            x.in(0, 8.2 - a, a * 1.5).rz(.1 + x.sn(12, .07 * b.amount)).rx(a * .35); crown(x); x.out(); x.out();
        } else if (p.now.kind() == BRANDS) {
            int n = 0;
            for (int i = 0; i < 5; i++) if ((p.now.n() >> i & 1) != 0) {
                Pix x = n == 0 ? b.torso() : b.arm(n == 1);
                if (n == 0) x.in(0, 6, -2.3).ry(3.1416).size(.5); else x.in(n == 1 ? 1 : -1, -5, 2.4).size(.36);
                mark(x, i, .8 + x.sn(3, .2));
                x.out(); x.out();
                n++;
            }
        }
    }

    // ── V. договір ─────────────────────────────────────────────────────────

    private static void mark(Pix x, int i, double k) { for (double[] d : SIGN5[i]) x.box(lit("#ff4a8a").fade(k), d[0], d[1], 0, d[2], d[3], 2); }

    /** Кам'яна плита з п'ятьма гніздами; обране з неї зникає. Підпис розколює її навпіл. */
    private static void slab(Prop p, Pix x, float pt, double crack) {
        double k = p.now.kind() == SLAB ? p.shown(pt) : 1, gone = p.now.kind() == SIGN ? cl((p.s(pt) - 1.8) / 1.1) : 0;
        x.ry(-Math.toRadians(p.now.yaw())).in(0, -80 * (1 - k) - 90 * gone, 0);
        for (int side = -1; side <= 1; side += 2) {
            x.in(side * crack * 6, 0, 0).rz(-side * crack * .14);
            x.box("black", side * 21, 0, 0, 42, 52, 10); x.box("#1a1018", side * 20, 52, 0, 34, 4, 9); x.box("magma", side * 41, 0, 0, 2, 52, 10.4);
            x.out();
        }
        for (int i = 0; i < 5; i++) {
            x.in((2 - i) * 16, 24, 0);                             // перший знак ліворуч від гравця
            x.box("#120a10", 0, -7, -4.6, 14, 15, 1.6);
            boolean taken = (p.now.n() >> i & 1) != 0;
            if (!taken) { x.in(0, 0, -5.8).size(.95); mark(x, i, .8 + x.sn(2, .2, i)); x.out(); x.glow("#ff4a8a", 0, 0, -7, 24, .4 + x.sn(2, .2, i)); }
            x.out();
        }
        for (int i = 0; i < 40; i++) { double q = x.loop(i, .35); x.spark("#5a3a4e", (rnd(i, 1) - .5) * 110, q * 60, (rnd(i, 2) - .5) * 30, 5 * (1 - q)); }
        if (crack > 0) Kit.burst(x, "#ff5a9a", 50, 80, cl(p.s(pt) / 2.4), 34, 4);
        x.out();
    }
}
