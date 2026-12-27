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

/** Сцени Корсара: корабель під кулею, хмарка на щоглі, кільця з полотна, клапті мапи, піратські кораблі, блискавка в щоглу. */
final class Korsar extends Act {
    /** Кольори корабля: борт, палуба, вітрило, куля, смуга. */
    record Hue(String hull, String deck, String sail, String ball, String stripe) {}
    private static final Hue OWN = new Hue("spruce_planks", "plank", "wool", "blue_wool", "gold");
    private static final Hue[] PIRATES = {new Hue("dark", "spruce_planks", "black_wool", "red_wool", "black_wool"), new Hue("dark", "spruce_planks", "black_wool", "gray_wool", "red_wool"), new Hue("mangrove_planks", "dark", "black_wool", "black_wool", "gold")};

    @Override int lasts(int k) { return switch (k) { case SPLINTER -> 34; case CANNON -> 38; case MAST -> 36; case BURST -> 22; case PIECE -> 40; case WRECK -> 80; case HOOKED -> 18; case SLAPPED -> 26; default -> 0; }; }

    @Override
    void cue(Prop p) {
        Vec3 at = p.now.at();
        switch (p.now.kind()) {
            case SPLINTER -> { Kit.sound(at, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 1, .9); Kit.sound(at, SoundEvents.SHIELD_BREAK, .8, .7); if (Rails.near(at, 8)) { Edge.shake(.6); if (p.now.n() == 0) Edge.flash(0xff6a3a, .35); } }
            case MAST -> Kit.sound(p.at(1), SoundEvents.BEACON_POWER_SELECT, 1, 1.9);
            case BURST -> { Kit.sound(at, SoundEvents.GENERIC_EXPLODE.value(), 1.4, 1.3); if (Rails.near(at, 12)) Edge.shake(.2); }
            case WRECK -> { Kit.sound(at, SoundEvents.GENERIC_EXPLODE.value(), 3, .7); Kit.sound(at, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 3, .6); }
            case HOOKED -> Kit.sound(at, SoundEvents.CHAIN_HIT, 1.6, .8);
            case SLAPPED -> { if (p.now.n() == 2) Props.drop(FEATHER, at, 60); if (p.now.n() == 3) Props.drop(PUFF, at, 20); Kit.sound(at, p.now.n() == 1 ? SoundEvents.PHANTOM_FLAP : SoundEvents.WOOL_HIT, 2, p.now.n() == 3 ? .6 : 1.1); }
            case PIECE -> { Props.drop(CHART, p.at(1), 40); Kit.sound(p.at(1), SoundEvents.AMETHYST_BLOCK_CHIME, 1.4, .8 + p.now.n() * .15); }
            default -> { }
        }
    }

    @Override
    void tick(Prop p) {
        switch (p.now.kind()) {
            case SHIP -> {
                Vec3 at = p.at(1), was = p.last == null ? at : p.last;
                p.last = at;
                double v = at.subtract(was).length(), yaw = p.entity() == null ? 0 : p.entity().getYRot(), turn = net.minecraft.util.Mth.wrapDegrees(yaw - p.yaw);
                p.look += Math.max(-.05, Math.min(.05, Math.max(-.4, Math.min(.4, turn * .02)) - p.look));      // крен у бік повороту
                p.turn += .25 + v * 1.6;
                boolean mine = Minecraft.getInstance().player != null && Minecraft.getInstance().player.getVehicle() == p.entity() && p.entity() != null;
                if (mine) { Edge.gauge(p.now.a(), p.now.a() < .4 ? 0xff5a3a : 0x5aa0f0); if ((p.now.n() & 2) != 0) Edge.glow(0x3a4a7a, .35); }
                if (p.life % Math.max(6, 30 - (int) (v * 26)) == 0) Kit.sound(at, SoundEvents.PHANTOM_FLAP, .12 + v * .3, .5 + v * .3);
                if (p.life % 53 == 0) Kit.sound(at, SoundEvents.BARREL_OPEN, .35, .6);
            }
            case PIRATE -> { p.turn += .7; if (p.life % 60 == 10) Kit.sound(p.at(1), SoundEvents.PILLAGER_AMBIENT, 2.4, .7); }
            case CHART -> { if (p.life % 24 == 0) Kit.sound(p.now.at(), SoundEvents.AMETHYST_BLOCK_CHIME, 4, .7 + p.now.n() * .15); }
            case CAPTAIN -> { if (p.life % 90 == 30) Kit.sound(p.at(1), SoundEvents.PILLAGER_CELEBRATE, 1, .7); }
            default -> { }
        }
    }

    // ── корабель ───────────────────────────────────────────────────────────

    /** Корабель у нулі, ніс у +z. parts — скільки частин уже на місці, whole — цілість, wind — як надуте вітрило. */
    static void ship(Pix x, Hue h, double parts, double spin, double whole, double wind) {
        // корпус звужується донизу й до носа
        x.box(h.hull, 0, -5, 0, 12, 4, 44); x.box(h.hull, 0, -1, 0, 22, 5, 54); x.box(h.deck, 0, 4, 0, 23, 1.2, 55);
        for (int e = -1; e <= 1; e += 2) { x.box(h.hull, 12.4 * e, 1, -1, 3, 9, 54); x.box(h.stripe, 13.6 * e, 6, -1, 1, 1.8, 54.4); x.box("dark", 12.4 * e, 10, -1, 3.8, 1.6, 55);
            for (int i = 0; i < 3; i++) x.box(m("#1c1410"), 14 * e, 2.4, -16 + i * 16, .6, 3, 4); }
        x.box(h.hull, 0, -1, 31, 17, 10, 9); x.box(h.hull, 0, 1, 38, 9, 9, 6); x.box("dark", 0, 9, 34, 15, 1.6, 12); x.box(h.stripe, 0, 6, 40, 4, 5, 6); x.box("dark", 0, 8, 47, 2, 2, 12);
        x.box(h.hull, 0, -1, -30, 23, 16, 5); x.box("dark", 0, 15, -30, 24, 1.8, 6); for (int e = -1; e <= 1; e += 2) { x.box(lit("#ffd88a"), 6 * e, 6, -32.8, 4, 4, .6); x.box("dark", 6 * e, 5, -33, 5, 1, .6); }
        if (parts > 1) {                                                                   // гвинти й стерно
            for (int e = -1; e <= 1; e += 2) { x.in(16 * e, 3, -24); x.box("copper", 0, -2, 3, 5, 5, 12); x.in(0, 0, -4).rz(spin * e); for (int i = 0; i < 4; i++) { x.in(0, 0, 0).rz(i * 1.5708); x.box("plank", 0, 1, 0, 3, 9, 1); x.out(); } x.box("gold", 0, -1.4, 0, 3, 3, 2); x.out(); x.out(); }
            x.in(0, 5, 17); x.box("dark", 0, 0, 0, 2.6, 7, 2.6); x.in(0, 8.4, -1.4).rz(x.sn(.9, .4)); for (int i = 0; i < 4; i++) { x.in(0, 0, 0).rz(i * .785); x.box("log", 0, -5, 0, 1.1, 10, 1); x.out(); } x.box("gold", 0, -1.2, -.6, 2.4, 2.4, 1); x.out(); x.out();
        }
        if (parts > 2) {                                                                   // щогла з вітрилом: смуги вигинаються від вітру
            x.box("log", 0, 5, -15, 3.4, 54, 3.4); x.box("dark", 0, 48, -14, 40, 2.2, 2.2); x.box("dark", 0, 20, -14, 36, 2, 2);
            for (int i = 0; i < 9; i++) { double q = i / 8.0, b = Math.sin(q * 3.14) * (3 + 7 * wind) + x.sn(4, .6, q * 5); x.box(i == 4 ? h.stripe.equals("gold") ? "light_blue_wool" : h.stripe : h.sail, 0, 21.5 + i * 3, -13 + b, 34, 3.2, 1.2); }
            x.in(0, 58, -15); for (int i = 0; i < 6; i++) x.box(h.stripe.equals("gold") ? "red" : h.stripe, 0, -4 + x.sn(6, .5, i), -2 - i * 2.6, .9, 5 - i * .6, 2.7); x.out();
        }
        if (parts > 3) {                                                                   // куля: сім поясів
            double br = 1 + x.sn(1.3, .008);
            x.in(0, 80, 0).size(br);
            double[] w = {16, 28, 36, 39, 36, 28, 16}, d = {44, 62, 74, 78, 74, 62, 44};
            for (int i = 0; i < 7; i++) x.box(i == 3 ? h.stripe : h.ball, 0, -17 + i * 5, 0, w[i], 5.05, d[i]);
            x.box("dark", 0, -20, 0, 9, 3, 26); for (int e = -1; e <= 1; e += 2) x.box(h.ball, 0, -4, -40 * 1.0, 2, 14, 12);
            x.out();
            for (int e = -1; e <= 1; e += 2) for (int g = -1; g <= 1; g += 2) x.line(m("#8a7250"), new Vec3(12 * e, 11, 22 * g), new Vec3(8 * e, 64, 18 * g), .9);
            x.fire(0, 52, 0, .35);
        }
        for (int i = 0; i < 8; i++) if (rnd(i, 7) > whole * 1.15) { int e = i % 2 * 2 - 1; x.in(14.2 * e, 1 + rnd(i, 2) * 6, -24 + rnd(i, 1) * 48).rx(rnd(i, 3) * 3); x.box("#120c08", 0, -3, 0, .7, 7, 2.2); x.out(); }
        if (whole < .5) Kit.smoke(x, "#3a3230", 9, 9, 8, -20, 8, 40, .5, 1.3);
    }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double s = p.s(pt), k = Math.max(.01, p.shown(pt));
        switch (p.now.kind()) {
            case SHIP -> {
                if (p.entity() == null) return;
                double v = p.b(pt), bank = net.minecraft.util.Mth.lerp(pt, p.plook, p.look);
                x.in(0, -11.2, 0).ry(-Math.toRadians(p.entity().getViewYRot(pt))).rz(bank).rx(x.sn(.8, .02));
                ship(x, OWN, 4, net.minecraft.util.Mth.lerp(pt, p.pturn, p.turn), p.a(pt), v);
                if ((p.now.n() & 1) != 0) { x.in(9 + x.sn(1.4, 2), 60 + x.sn(1.9, 1), -17).size(.7); puff(x, 1); x.out(); }                // хмарка на щоглі, як вимпел
                if (v > .5) for (int i = 0; i < 16; i++) { double q = x.loop(i, 1.5); x.box(lit("#ffffff").fade(.35 * (v - .4) * 2 * Math.sin(q * 3.14)), (rnd(i, 1) - .5) * 90, rnd(i, 2) * 70, 70 - q * 170, .7, .7, 18); }
                x.out();
            }
            case YARD -> {
                double n = Math.round(p.now.a() * 4);
                x.in(0, 6, 0).ry(Kit.turn(p)).size(k);
                x.in(-24, -6, 0); pier(x); x.out();
                if (n > 0) ship(x, OWN, n, x.t * .6, 1, .1); else for (int i = 0; i < 5; i++) { x.in(0, 0, -20 + i * 10); x.box("log", 0, -4, 0, 20, 3, 3); x.out(); }
                for (int i = 0; i < 4; i++) x.box(i < n ? lit("#8fd0ff") : m("#3a4050"), -9 + i * 6, 16, 46, 4, 3, 1);
                x.out();
            }
            case PUFF -> { x.in(0, x.sn(1.1, 4), 0).size(2.2 * k); puff(x, 1); x.out(); x.glow("#bfe4ff", 0, 6, 0, 230, .4 * k); x.box(lit("#dff2ff").fade(.14), 0, -900, 0, 12, 860, 12); }
            case PIER -> { x.in(0, 0, 0).ry(Kit.turn(p)); pier(x); x.out(); if (p.now.a() > .5) { x.box(lit("#ffe07a").fade(.16), 0, 0, 0, 14, 700, 14); Kit.ring(x, lit("#ffe07a").fade(.6), 40 + x.sn(2, 5), 26, 4, 1); } }
            case HOOP -> hoop(p, x, pt, k);
            case CHART -> {
                x.in(0, 14, 0).size(1.5); puff(x, .8); x.out(); x.line(m("#8a7250"), new Vec3(0, 14, 0), new Vec3(x.sn(1.6, 3), -10, 0), .9);
                x.in(x.sn(1.6, 3), -16, 0).ry(x.t * .8).size(1.5 * k); Koval.scrap(x, p.now.n()); x.out(); x.glow("#ffd88a", 0, -14, 0, 110, .45 * k);
                for (int i = 0; i < 12; i++) { double q = x.loop(i, .4); x.spark("#ffe9a0", Math.cos(i * 2.1 + x.t) * 24 * q, -16 - q * 30, Math.sin(i * 2.1 + x.t) * 24 * q, 3 * (1 - q)); }
            }
            case CAPTAIN -> { if (p.entity() instanceof LivingEntity m) captain(p, x, m, pt); }
            case TREASURE -> treasure(x, k);
            case SPLINTER -> { double q = cl(s / 1.6); for (int i = 0; i < 24; i++) { double a = rnd(i, 1) * 6.283, r = q * (24 + rnd(i, 2) * 50), y = 14 + rnd(i, 3) * 60 * q - q * q * 90; x.in(Math.cos(a) * r, y, Math.sin(a) * r).ry(i + s * 6).rx(s * 7 + i); x.box((p.now.n() == 1 ? m("#2a2a30") : m(i % 3 == 0 ? "dark" : "spruce_planks")).fade(1 - q * q), 0, 0, 0, 2, 2, 5 + 8 * rnd(i, 4)); x.out(); } }
            case CANNON -> {
                Vec3 to = Kit.rel(p, pt); double n = Math.max(1, p.now.n()), q = cl((p.age + pt) / n);
                Vec3 from = new Vec3(0, 26, 0), at = from.lerp(to, q).add(0, Math.sin(q * 3.14) * 60, 0);
                if (q < 1) { x.box("#1a1a1e", at.x, at.y - 5, at.z, 10, 10, 10); x.glow("#ff7a2a", at.x, at.y, at.z, 46, .8); for (int i = 1; i < 9; i++) { double u = Math.max(0, q - i * .018); Vec3 b = from.lerp(to, u).add(0, Math.sin(u * 3.14) * 60, 0); x.box(m("#8a8680").fade(.6 - i * .06), b.x, b.y - 3, b.z, 4 + i, 4 + i, 4 + i); }
                    warn(x, to, q, "#ff3a2a"); }
                double f = cl(s / .5); if (f < 1) { Kit.smoke(x, "#c8c4bc", 12, 0, 26, 0, 30, 24, 2, 2 * (1 - f)); x.glow("#ffb43a", 0, 28, 0, 160, 1 - f); }
            }
            case MAST -> {
                Vec3 to = Kit.rel(p, pt); double n = Math.max(1, p.now.n()), q = cl((p.age + pt) / n), f = cl((p.age + pt - n) / 7);
                Vec3 sky = to.add(30, 700, 20);
                if (q < 1) { x.line(lit("#5ab4ff").fade(.35 + .5 * q), new Vec3(0, 48, 0), sky, .8 + q * 1.6); warn(x, to, q, "#5ab4ff"); for (int i = 0; i < 10; i++) { double u = x.loop(i, 1.3); Vec3 b = new Vec3(0, 48, 0).lerp(sky, u * .3); x.spark("#bfe8ff", b.x, b.y, b.z, 4); } }
                else { Kit.bolt(x, "#7ac8ff", sky, to, 5, p.now.n() + (int) p.now.at().x, 1 - f); }
                if (q >= 1 && p.turn == 0) { p.turn = 1; Edge.flash(0xdff0ff, .5); Kit.sound(p.now.at(), SoundEvents.LIGHTNING_BOLT_THUNDER, 2, 1.1); Kit.sound(p.now.at(), SoundEvents.LIGHTNING_BOLT_IMPACT, 2, 1); }
            }
            case BURST -> { double q = cl(s / 1.1); Kit.burst(x, "#ffb43a", 22, 70, q, 0, 5); Kit.smoke(x, "#5a5450", 14, 0, -6, 0, 50, 30, 1, 2.4 * (1 - q)); x.glow("#ff9a2a", 0, 0, 0, 170, 1 - q); }
            case PIECE -> { double q = ez(s / 1.6); Kit.before(p, x, pt, 0, 26 + 10 * (1 - q), 26 - 12 * q); x.ry(3.14 * (1 - q)).size(1 - q * .5); for (int i = 0; i <= p.now.n(); i++) { x.in((i & 1) * 13 - 6.5, 6 - (i >> 1) * 14, 0); Koval.scrap(x, i); x.out(); } x.out(); }
            case WRECK -> { double q = s / 4; x.in(0, 10 - q * q * 700, 0).ry(-Math.toRadians(p.now.yaw()) + q * 3).rz(q * 1.4).size(1.5); ship(x, PIRATES[p.now.n() % 3], q < .15 ? 4 : 3, x.t * 3, 0, 0); x.fire(0, 6, 0, 1.4); x.fire(4, 6, -18, 1.1); x.out(); Kit.smoke(x, "#2a2624", 30, 0, 10 - q * q * 600, 0, 60, 220, .5, 4 * (1 - cl(q))); }
            case HOOKED -> { Vec3 to = Kit.rel(p, pt); double q = cl(s / .25), back = cl((s - .45) / .45); Vec3 a = new Vec3(0, Kit.eyes(p) ? 9 : 20, 0), b = a.lerp(to, q * (1 - back)); int n = (int) Math.min(60, b.subtract(a).length() / 7); for (int i = 0; i < n; i++) { Vec3 c = a.lerp(b, i / (double) n); if (Kit.eyes(p) && i < 2) continue; x.in(c.x, c.y, c.z).ry(i * 1.57); x.box("iron", 0, 0, 0, 1.4, 4, 3); x.out(); }
                for (int i = 0; i < 4; i++) { x.in(b.x, b.y, b.z).ry(i * 1.5708); x.box("iron", 0, -4, 4, 1.6, 7, 1.6); x.box("iron", 0, -4, 2, 1.6, 1.6, 4); x.out(); } }
            case SLAPPED -> { double q = cl(s / 1.2); int n = p.now.n(); String[] c = n == 0 ? new String[]{"blue_wool", "wool", "light_blue_wool"} : n == 2 ? new String[]{"#ffe9a0", "#d9b25a", "#ffffff"} : new String[]{"#ffffff", "#dff2ff", "#bfe4ff"};
                for (int i = 0; i < 26; i++) { double a = rnd(i, 1) * 6.283, r = q * (30 + rnd(i, 2) * 60), y = (rnd(i, 3) - .4) * 80 * q; x.in(Math.cos(a) * r, y, Math.sin(a) * r).ry(i + s * 5).rz(s * 4 + i); x.box(m(c[i % 3]).fade(1 - q), 0, 0, 0, 7, 5, 1); x.out(); } x.glow(n == 2 ? "#ffd86a" : "#bfe4ff", 0, 0, 0, 200 * q, 1 - q); }
            default -> { }
        }
    }

    /** Коло небезпеки обличчям до гравця: стискається, доки летить удар. */
    private static void warn(Pix x, Vec3 to, double q, String c) {
        x.in(to.x, to.y, to.z);
        x.ps.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        double r = 64 * (1.9 - .9 * q);
        for (int i = 0; i < 24; i++) { x.in(0, 0, 0).rz(i * .2618 + q * 2); x.box(lit(c).fade(.35 + .6 * q), 0, r, 0, 9, 4, 1); x.out(); }
        for (int i = 0; i < 4; i++) { x.in(0, 0, 0).rz(i * 1.5708); x.box(lit(c).fade(.8 * q), 0, r - 16, 0, 3, 12, 1); x.out(); }
        x.out();
    }

    static void puff(Pix x, double k) {
        double[][] c = {{0, 0, 0, 22, 12, 18}, {-11, 2, 2, 14, 10, 13}, {11, 1, -2, 15, 11, 14}, {-3, 8, 0, 14, 9, 12}, {6, 7, 3, 11, 8, 10}, {0, -3, 4, 18, 6, 14}};
        for (int i = 0; i < c.length; i++) x.box(lit(i % 2 == 0 ? "#ffffff" : "#e2f1ff").fade(.86 * k), c[i][0] + x.sn(.9, 1, i), c[i][1], c[i][2], c[i][3], c[i][4], c[i][5]);
        for (int e = -1; e <= 1; e += 2) x.box("#33506a", 4 * e, 6, 9.4, 2, 2.6, .8);
        x.box("#33506a", 0, 3.6, 9.4, 4, 1, .8);
    }

    private static void pier(Pix x) {
        for (int i = 0; i < 9; i++) x.box(i % 2 == 0 ? "plank" : "spruce_planks", 0, .2, -36 + i * 9, 74, 2, 8.6);
        for (int e = -1; e <= 1; e += 2) for (int g = -1; g <= 1; g += 2) { x.box("log", 38 * e, 0, 36 * g, 6, 22, 6); x.box(lit("#ffd88a"), 38 * e, 22, 36 * g, 5, 6, 5); x.box("dark", 38 * e, 28, 36 * g, 7, 2, 7); x.glow("#ffc86a", 38 * e, 25, 36 * g, 60, .7); }
    }

    /** Кільце з полотна ляскає на вітрі; пройдене синіє, пропущене обвисає. Другий вид — кільце з вітру й пір'я. */
    private static void hoop(Prop p, Pix x, float pt, double k) {
        int st = p.now.n() & 15; double r = p.now.a() * 160;
        x.in(0, st == 3 ? -r * .2 : 0, 0).ry(-Math.toRadians(p.now.yaw())).size(k, k * (st == 3 ? .74 : 1), k);
        if (p.now.n() >> 4 == 0) {
            Mat c = m(st == 2 ? "blue_wool" : st == 3 ? "gray_wool" : "wool");
            int n = 26;
            for (int j = 0; j < n; j++) { double a = j * 6.2832 / n; x.in(Math.cos(a) * r, Math.sin(a) * r, 0).rz(a + 1.5708).rx(st == 3 ? .8 : x.sn(8, .3, j)); x.box(st == 1 ? c.fade(.75) : c, 0, -5, 0, r * .235, 13, 3); if (j % 2 == 0) x.box("dark", 0, 7, 0, 3, 3, 5); x.out(); }
        } else for (int j = 0; j < 36; j++) {
            double a = j * .1745 + x.t * (st == 0 ? 2.4 : 1), z = Math.sin(j * 1.7 + x.t * 3) * 8;
            x.in(Math.cos(a) * (r + z * .5), Math.sin(a) * (r + z * .5), z).rz(a); x.box(lit(j % 6 == 0 ? "#d8b4ff" : "#eaf6ff").fade(st == 1 ? .3 : st == 2 ? .15 : .75), 0, 0, 0, 4, 16, 4); x.out();
        }
        if (st == 0) { for (int i = 0; i < 8; i++) { double a = i * .785 + x.t * .5; x.spark("#ffe07a", Math.cos(a) * r, Math.sin(a) * r, 0, 9); } x.glow("#ffe07a", 0, 0, 0, r * 2.6, .3); }
        x.out();
    }

    private static void treasure(Pix x, double k) {
        x.in(0, 0, 0).ry(3.14).size(1.4 * k);
        x.box("dark", 0, 0, 0, 14, 7, 10); x.in(0, 7, -5).rx(-1.1); x.box("dark", 0, 0, 5, 14, 3.4, 10); x.box("gold", 0, .4, 10.2, 3, 3, .8); x.out(); for (int e = -1; e <= 1; e += 2) x.box("gold", 5 * e, 0, 0, 1.6, 7.3, 10.4);
        for (int i = 0; i < 14; i++) x.box(lit(i % 4 == 0 ? "#6ae4ff" : i % 4 == 1 ? "#ff7a8a" : "#ffd23a"), (rnd(i, 1) - .5) * 11, 6 + rnd(i, 2) * 2, (rnd(i, 3) - .5) * 7, 2.4, 1.6, 2.4);
        x.box("log", 14, 0, -3, 2.4, 52, 2.4); for (int i = 0; i < 9; i++) x.box("black_wool", 16 + i * 2.6, 36 + x.sn(5, 1, i * .6), -3, 2.7, 14, .8); for (int e = -1; e <= 1; e += 2) x.box("bone", 27 + 3 * e, 42 + x.sn(5, 1, 6), -2.4, 2, 2, 1);
        x.out();
        x.glow("#ffd23a", 0, 10, 0, 110, .4); x.box(lit("#ffd23a").fade(.13), 0, 0, 0, 10, 900, 10);
        for (int i = 0; i < 10; i++) { double q = x.loop(i, .5); x.spark("#ffe9a0", (rnd(i, 1) - .5) * 20, 10 + q * 34, (rnd(i, 2) - .5) * 16, 3 * (1 - q)); }
    }

    private static void captain(Prop p, Pix x, LivingEntity m, float pt) {
        double head = -Math.toRadians(net.minecraft.util.Mth.rotLerp(pt, m.yHeadRotO, m.yHeadRot));
        x.in(0, 0, 0).ry(Kit.body(m, pt)).size(.94); for (int e = -1; e <= 1; e += 2) x.box("red", 4.6 * e, 8, -.6, 2, 15, 9); x.box("red", 0, 7, -4, 9.4, 17, 1.4); for (int i = 0; i < 4; i++) x.box("gold", 0, 9 + i * 4, 4.4, 1.6, 1.6, .6);
        for (int e = -1; e <= 1; e += 2) { x.box("gold", 7.4 * e, 22, 0, 6, 1.6, 7); } x.out();
        x.in(0, 24 * .94, 0).ry(head).size(.94); x.box("black_wool", 0, 9, 0, 9.6, 4, 9.6); x.box("black_wool", 0, 9, 0, 17, 1.6, 12); for (int e = -1; e <= 1; e += 2) { x.in(8 * e, 10, 0).rz(-.5 * e); x.box("black_wool", 0, 0, 0, 3, 5, 11); x.out(); }
        x.box("gold", 0, 10.6, 5.2, 9.8, 1, .6); x.box("bone", 0, 11.6, 5.2, 3, 2.4, .6); x.box("#141010", 2, 4.4, 4.3, 3, 2.4, .6); x.in(-6, 12, -2).rz(.7).rx(-.5); x.box("light_blue_wool", 0, 0, 0, 2, 10, 1); x.out(); x.out();
        if (p.now.a() < .5) x.glow("#ff4a3a", 0, 28, 0, 60, .5 + x.sn(6, .3));
    }

    // ── пірати ─────────────────────────────────────────────────────────────

    @Override boolean replaces(Prop p) { return p.now.kind() == PIRATE; }

    @Override
    void entity(Prop p, LivingEntity m, Pix x, float pt) {
        x.in(0, 12 + x.sn(1.1, 3, p.now.n()), 0).ry(-Math.toRadians(m.getViewYRot(pt))).rz(x.sn(.7, .06)).size(1.45);
        ship(x, PIRATES[p.now.n() % 3], 4, net.minecraft.util.Mth.lerp(pt, p.pturn, p.turn), p.a(pt), .8);
        for (int e = -1; e <= 1; e += 2) for (int i = 0; i < 3; i++) x.box("#26262c", 17 * e, 6.6, -16 + i * 15, 9, 3.6, 3.6);
        for (int e = -1; e <= 1; e += 2) x.box("bone", 5 * e, 34, -3.4, 4, 4, .8); x.box("bone", 0, 28, -3.2, 9, 3, .8);
        if (m.hurtTime > 0) { x.fire(6, 6, 8, .8); x.fire(-6, 6, -8, .7); }
        x.out();
    }
}
