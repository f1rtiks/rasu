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

/** Спільне рас механізмів: конус світла вартового, колія, потяг, діжки, чужий потяг і разові іскри, вибухи, пара. */
final class Rails extends Act {
    private static final Kit.Look2 BANDIT = new Kit.Look2("#8a9a98", "#5a3a2a", "#33333a", "#2a2220", "#1a1a1a");

    @Override int lasts(int k) { return switch (k) { case STOKE -> 24; case CRASH -> 34; case CLICK -> 20; case WIND -> 14; case SPARK -> 9; case BOOM -> 34; case STEAL -> 26; case FEED -> 34; case FORGED -> 16; case QUENCH -> 34; case REPAIR -> 22; default -> 0; }; }

    @Override
    void cue(Prop p) {
        Vec3 at = p.at(1);
        switch (p.now.kind()) {
            case STOKE -> Kit.sound(at, SoundEvents.BLAZE_SHOOT, .7, .7);
            case CRASH -> { Kit.sound(at, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, .8, 1.1); Kit.sound(at, SoundEvents.ANVIL_DESTROY, .5, 1.4); if (near(at, 12)) Edge.shake(.35); }
            case CLICK -> { Kit.sound(at, SoundEvents.IRON_TRAPDOOR_CLOSE, 1, 1.5); Kit.sound(at, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.2); }
            case BOOM -> { if (near(at, 24)) { Edge.shake(p.now.entity() >= 0 ? .2 : .7); if (p.now.entity() < 0) Edge.flash(0xffe0a0, .5); } }
            case STEAL -> Kit.sound(at, SoundEvents.BUNDLE_INSERT, 1.4, .8);
            case FEED -> Kit.sound(at, SoundEvents.GENERIC_EAT, 1, .9);
            case FORGED -> { if (near(at, 10)) Edge.shake(.18); }
            case REPAIR -> { Kit.sound(at, SoundEvents.CHAIN_PLACE, 1, .8); Kit.sound(at, SoundEvents.SMITHING_TABLE_USE, .7, 1.3); }
            default -> { }
        }
    }
    static boolean near(Vec3 at, double d) { var me = Minecraft.getInstance().player; return me != null && me.position().distanceTo(at) < d; }

    @Override
    void tick(Prop p) {
        switch (p.now.kind()) {
            case CONE -> { if (p.now.b() > .02) Edge.gauge(p.now.b(), p.now.b() > .6f ? 0xff4a2a : 0xffb43a); if (p.now.a() > 0) Edge.glow(0xffb43a, .5); }
            case TRAIN -> {
                double v = p.now.a() * .55;
                p.turn += v * 16 / 3.5;                                  // колеса
                double want = p.now.b();
                if (p.entity() != null && Minecraft.getInstance().player != null && Minecraft.getInstance().player.getVehicle() == p.entity()) want = -Math.signum(Minecraft.getInstance().player.xxa);
                p.look += Math.max(-.09, Math.min(.09, want - p.look));
                int every = (int) Math.max(3, 16 - 13 * p.now.a());
                Vec3 at = p.at(1);
                if (v > .01 && p.life % every == 0) { Kit.sound(at, SoundEvents.MINECART_RIDING, .0, 1); Kit.sound(at, SoundEvents.FIRE_EXTINGUISH, .16 + p.now.a() * .1, 1.6); }
                if (v > .02 && p.life % Math.max(4, 22 - (int) (16 * p.now.a())) == 0) Kit.sound(at, SoundEvents.NETHERITE_BLOCK_STEP, .7, .7 + p.now.a() * .2);
                double a = -Math.toRadians(p.now.yaw());
                if (p.life % 3 == 0) p.steps.addLast(new double[]{at.x + Math.sin(a) * 2.1, at.y + .85, at.z + Math.cos(a) * 2.1, p.life});
                while (!p.steps.isEmpty() && p.life - p.steps.peekFirst()[3] > 46) p.steps.removeFirst();
            }
            case BANDITS -> {
                double a = -Math.toRadians(p.now.yaw()), d = p.now.a() * (p.life - p.look) / 20;
                if (p.last == null || p.steps.isEmpty() || p.steps.peekFirst()[0] != p.now.at().x) { p.steps.clear(); p.steps.add(new double[]{p.now.at().x}); p.look = p.life; d = 0; }
                Vec3 to = p.now.at().add(Math.sin(a) * d, 0, Math.cos(a) * d);
                p.last = p.last == null ? to : p.last.lerp(to, .35);
                p.turn += p.now.a() / 20 * 16 / 3.5;
                if (p.life % 9 == 0) Kit.sound(p.last, SoundEvents.NETHERITE_BLOCK_STEP, 2.4, .6);
                if (p.life % 140 == 60) Kit.sound(p.last, SoundEvents.GOAT_SCREAMING_AMBIENT, 2.5, .6);
            }
            default -> { }
        }
    }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double s = p.s(pt), k = p.shown(pt);
        switch (p.now.kind()) {
            case CONE -> cone(p, x, pt);
            case RAIL -> rail(p, x, k);
            case BARREL -> barrel(p, x, k);
            case TRAIN -> train(p, x, pt);
            case BANDITS -> bandits(p, x, pt);
            case STOKE -> { x.fire(0, 14, 0, 1.6 * (1 - cl(s / 1.2))); Kit.burst(x, "#ffb43a", 24, 34, cl(s / 1.2), 16, 3); }
            case CRASH -> {
                double q = cl(s / 1.6);
                for (int i = 0; i < 16; i++) { double a = rnd(i, 1) * 6.283, r = q * (16 + rnd(i, 2) * 40), y = 10 + rnd(i, 3) * 40 * q * 2 - q * q * 70; x.in(Math.cos(a) * r, Math.max(1, y), Math.sin(a) * r).ry(i + s * 7).rx(s * 6 + i); x.box(m(new String[]{"plank", "copper", "iron", "dark"}[i % 4]).fade(1 - q * q), 0, 0, 0, 2 + rnd(i, 4) * 5, 2 + rnd(i, 5) * 3, 2); x.out(); }
                Kit.smoke(x, "#4a4648", 10, 0, 6, 0, 24, 30, .8, 1.6 * (1 - q));
            }
            case CLICK -> { double q = cl(s), y = p.now.entity() >= 0 ? 22 : 12; Kit.burst(x, p.now.n() == 4 ? "#ffd84a" : "#8fe0ff", 18, 26, q, y, 2.6); x.glow(p.now.n() == 4 ? "#ffd84a" : "#8fe0ff", 0, y, 0, 60 * q + 10, 1 - q); }
            case WIND -> { for (int i = 0; i < 8; i++) { double q = cl(s / .7), a = i * .785 + s * 4; x.spark("#e8dcc0", Math.cos(a) * (10 + 14 * q), 9 + q * 6, Math.sin(a) * (10 + 14 * q), 3 * (1 - q)); } }
            case SPARK -> { double q = cl(s / .4), a = -Math.toRadians(p.now.yaw()) + 1.5708; double d = 32 * q; x.box(lit("#fff2a0"), Math.sin(a) * d, 10 + Math.sin(q * 3.14) * 8, Math.cos(a) * d, 4, 4, 4); x.glow("#ffc23a", Math.sin(a) * d, 12, Math.cos(a) * d, 46, 1); }
            case BOOM -> boom(p, x, s);
            case STEAL -> steal(p, x, s);
            case FEED -> { double q = cl(s / 1.6); for (int i = 0; i < 6; i++) { double a = i * 1.05 + 1, y = 20 + 34 * q + rnd(i, 1) * 10; x.in(Math.cos(a) * 14 * (.4 + q), y, Math.sin(a) * 14 * (.4 + q)).ry(Kit.face(p.at(pt))); Mat h = lit("#ff5a6a").fade(1 - q); x.box(h, -1.4, 0, 0, 2.6, 3, 1.4); x.box(h, 1.4, 0, 0, 2.6, 3, 1.4); x.box(h, 0, -2, 0, 3, 3, 1.4); x.out(); } }
            case FORGED -> { double q = cl(s / .8), y = p.now.entity() >= 0 ? 20 : 17; Kit.burst(x, "#ffd23a", 30, 46, q, y, 3); x.glow("#ff9a2a", 0, y, 0, 70, 1 - q); }
            case QUENCH -> { double q = cl(s / 1.7); boolean bad = p.now.a() > 0; for (int i = 0; i < 22; i++) { double u = cl(q * 1.4 - rnd(i, 3) * .4), a = rnd(i, 1) * 6.283; x.in(Math.cos(a) * 16 * u, 14 + u * 46, Math.sin(a) * 16 * u).ry(i); x.box(m(bad ? "#2a2626" : "#f0f6fa").fade((1 - u) * .8), 0, 0, 0, 4 + 7 * u, 4 + 7 * u, 4 + 7 * u); x.out(); } }
            case REPAIR -> { double q = cl(s / 1.1); Kit.burst(x, "#ffe07a", 26, 30, q, 4, 2.6); x.in(0, 3, 0); Kit.ring(x, lit("#ffe07a").fade(1 - q), 26 * q, 20, 3, 0); x.out(); }
            default -> { }
        }
    }

    private static void boom(Prop p, Pix x, double s) {
        double q = cl(s / 1.6), big = p.now.entity() >= 0 ? .6 : 1, y = p.now.entity() >= 0 ? p.now.kind() == BOOM && p.entity() != null ? p.entity().getBbHeight() * 8 : 16 : 12;
        x.box(lit("#fff2c0").fade(1 - q * 3), 0, y - 12 * big, 0, 60 * big * q * 2 + 6, 60 * big * q * 2 + 6, 60 * big * q * 2 + 6);
        for (int i = 0; i < 26 * big; i++) { double a = rnd(i, 1) * 6.283, e = rnd(i, 2), r = (20 + 60 * rnd(i, 3)) * big * ez(q * 1.4); x.in(Math.cos(a) * r, y + (e - .3) * r, Math.sin(a) * r).ry(i); double z = (5 + 9 * rnd(i, 4)) * big; x.box((q < .25 ? lit("#ff9a2a") : m(i % 2 == 0 ? "#3a3634" : "#6a625c")).fade(1 - q), 0, 0, 0, z, z, z); x.out(); }
        Kit.burst(x, "#ffd84a", 30, 90 * big, q, y, 4);
        if (p.now.entity() >= 0) for (int i = 0; i < 9; i++) { double a = rnd(i, 5) * 6.283, r = 16 + 40 * q; x.in(Math.cos(a) * r, y + 20 * rnd(i, 6) + 30 * q - 90 * q * q, Math.sin(a) * r).rx(s * 9 + i).ry(i); x.box(m("#5a5a66").fade(1 - q * q), 0, 0, 0, 7, 9, 2); x.out(); }   // збиті лусочки
        else Kit.ring(x, lit("#ffd0a0").fade(1 - q), 100 * q, 40, 5, 1);
        x.glow("#ff9a2a", 0, y, 0, 200 * big, 1 - q);
    }

    /** Річ летить до гравця й зникає в торбі. */
    private static void steal(Prop p, Pix x, double s) {
        double q = ez(s / 1.1), a = s * 5;
        x.in(Math.cos(a) * 20 * (1 - q), 20 + 16 * Math.sin(q * 3.14), Math.sin(a) * 20 * (1 - q)).ry(s * 6).size(1 - q * .6);
        if (p.now.n() >= 8) Koval.scrap(x, p.now.n() - 8); else Hremlin.loot(x, p.now.n());
        x.out();
        for (int i = 0; i < 14; i++) { double u = cl(q - rnd(i, 3) * .3), b = a - i * .16; x.spark("#ffe07a", Math.cos(b) * 20 * (1 - u), 20 + 16 * Math.sin(u * 3.14), Math.sin(b) * 20 * (1 - u), 2.4 * (1 - i / 14.0)); }
    }

    // ── вартовий ───────────────────────────────────────────────────────────

    /** Клин світла лежить на землі й гнеться по ній; коли вартовий щось бачить, світло яснішає, а над ним росте знак оклику. */
    private static void cone(Prop p, Pix x, float pt) {
        double a = -Math.toRadians(p.yaw(pt)), on = p.a(pt), al = p.b(pt), k = p.shown(pt);
        Vec3 at = p.at(pt);
        Mat c = lit(on > .5 ? "#ff8a3a" : "#ffe07a");
        for (int i = 1; i <= 10; i++) for (int j = -2; j <= 2; j++) {
            double r = i * 15.5, b = a + j * .195, gx = Math.sin(b) * r, gz = Math.cos(b) * r, y = Kit.ground(at, gx, gz);
            if (Double.isNaN(y)) continue;
            x.in(gx, y + .3 + i * .01, gz).ry(b); x.box(c.fade((.16 + .3 * on + x.sn(3, .03, i)) * k * (1 - i / 14.0)), 0, 0, 0, r * .19, .3, 15); x.out();
        }
        x.in(0, 0, 0).ry(a);
        x.box("dark", 5, 14, 9, 1.4, 5, 1.4); x.box(m("#3a3428"), 5, 8, 9, 6, 7, 6); x.box(lit(on > .5 ? "#ff9a4a" : "#ffe9a0"), 5, 9, 9, 4.4, 5, 6.6);
        x.glow("#ffd86a", 5, 11, 12, 60, .8 * k);
        x.out();
        if (al > .04) { x.in(0, 44 + x.sn(4, 1), 0).ry(Kit.face(at)); x.box(m("#2a1a10"), 0, 0, -.4, 5.4, 16, 1); x.box(lit(al > .6 ? "#ff3a2a" : "#ffb43a"), 0, 5.6, .2, 3, 9.4 * al, 1.4); x.box(lit(al > .6 ? "#ff3a2a" : "#ffb43a"), 0, 1.4, .2, 3, 2.6, 1.4); x.out(); }
    }

    // ── колія ──────────────────────────────────────────────────────────────

    /** Чотири блоки колії: шпали з'являються одна за одною, ніби колію хтось кладе перед потягом. */
    private static void rail(Prop p, Pix x, double k) {
        double len = p.now.b() * 16, up = p.now.a() * 16, a = -Math.toRadians(p.now.yaw()), n = Math.hypot(len, up);
        boolean empty = Minecraft.getInstance().level.dimension().location().getNamespace().equals(Rasy.ID);
        x.in(0, 0, 0).ry(a);
        if (!empty && !x.far) for (int i = 0; i < 2; i++) {               // опори, де земля нижче
            double d = len * (.25 + .5 * i), y = up * (.25 + .5 * i), g = Kit.ground(p.now.at().add(0, y / 16, 0), Math.sin(a) * d, Math.cos(a) * d);
            if (!Double.isNaN(g) && g < -3) for (int e = -1; e <= 1; e += 2) x.box("dark", 9 * e, y + g, d, 3, -g, 3);
        }
        x.in(0, 0, 0).rx(-Math.atan2(up, len));
        if (empty) { x.box("black", 0, -5, n / 2, 18, 4, n + .4); for (int i = 0; i < 2; i++) { x.box(lit("#ff7a2a").fade(.8), 0, -5.4, n * (.25 + .5 * i), 5, .6, 5); x.glow("#ff7a2a", 0, -8, n * (.25 + .5 * i), 40, .4); } }
        for (int i = 0; i < 5; i++) { double q = ez(k * 2.4 - i * .3); if (q > .02) x.box(empty ? "nether_bricks" : "plank", 0, -1.6 + (1 - q) * 9, n * (i + .5) / 5, 28 * q, 2.2, 5); }
        double q = ez(k * 1.6 - .6);
        for (int e = -1; e <= 1; e += 2) { x.box("iron", 9 * e, .6, n / 2 * q, 1.8, 2, (n + .5) * q); x.box("#4a4a50", 9 * e, 0, n / 2 * q, 3.2, 1, (n + .5) * q); }
        x.out(); x.out();
    }

    /** Гора діжок з одного боку й зелені стрілки з другого: туди хилитися. n — безпечний бік: 1 праворуч. */
    private static void barrel(Prop p, Pix x, double k) {
        int side = p.now.n();
        x.in(0, 0, 0).ry(-Math.toRadians(p.now.yaw())).size(Math.max(.01, k));
        for (int i = 0; i < 4; i++) {
            x.in(side * (i == 3 ? 17 : 10 + (i % 2) * 15), i == 3 ? 15 : 0, i == 2 ? 11 : 0).ry(i * .7).rx(x.sn(9, .03, i));
            x.box("barrel_side", 0, 0, 0, 13, 15, 13); x.box(m("#3a3a40"), 0, 3, 0, 13.6, 1.6, 13.6); x.box(m("#3a3a40"), 0, 10.5, 0, 13.6, 1.6, 13.6); x.box("barrel_top", 0, 15, 0, 11, .4, 11);
            x.out();
        }
        x.box(lit("#ff5a2a"), side * 17, 33 + x.sn(8, 1), 0, 2, 4, 2); x.glow("#ff5a2a", side * 17, 36, 0, 40, .7);
        for (int i = 0; i < 3; i++) { double on = .35 + .65 * Math.max(0, Math.sin(x.t * 7 - i * 1.1)); for (int e = -1; e <= 1; e += 2) { x.in(-side * (15 + i * 7), 20 + 3 * e, 0).rz(side * e * .75); x.box(lit("#5aff7a").fade(on), 0, -1.2, 0, 7.4, 2.6, 2); x.out(); } }
        x.glow("#5aff7a", -side * 22, 20, 0, 44, .35);
        x.out();
    }

    // ── потяг ──────────────────────────────────────────────────────────────

    private static void wheel(Pix x, double px, double pz, double r, double turn) { x.in(px, r, pz).ry(1.5708).rz(turn); Kit.gear(x, m("#2c2c32"), r * .92, 8, 2, 0); x.box(m("#b0322a"), 0, -.8, 0, r * 1.7, 1.6, 2.6); x.box(m("#b0322a"), 0, -r * .85, 0, 1.6, r * 1.7, 2.6); x.out(); }

    /** Паровоз навколо гравця: будка, котел із топкою, труба, лихтар. Нуль — місце сидіння, рейки на 11 пікселів нижче. */
    static void engine(Pix x, double turn, double hot, String body, String trim) {
        x.box("dark", 0, 3, 5, 22, 3, 62);
        for (int e = -1; e <= 1; e += 2) { wheel(x, 9 * e, -12, 5.5, turn); wheel(x, 9 * e, 6, 5.5, turn); wheel(x, 9 * e, 24, 5.5, turn); x.in(10.8 * e, 5.5 + Math.sin(turn) * 2.6, -3 + Math.cos(turn) * 2.6); x.box("iron", 0, -1, 0, 1.2, 2, 22); x.out(); }
        x.box(m(body), 0, 6, 25, 15, 12, 27); x.box(m(body), 0, 8, 25, 18, 8, 26.8);                                      // котел
        for (int i = 0; i < 3; i++) x.box(m(trim), 0, 5.8, 14 + i * 11, 18.8, 12.6, 1.6);
        x.box("#2c2c32", 0, 18, 34, 5, 5, 5); x.box(m(trim), 0, 22, 34, 7, 2, 7); x.box("gold", 0, 18, 21, 4, 2, 4);
        x.box("#2c2c32", 0, 6.6, 39.5, 12, 11, 2); x.box("gold", 0, 9.6, 41, 6, 6, 3); x.box(lit("#fff0b0"), 0, 10.6, 42.8, 4, 4, .6); x.glow("#ffe9a0", 0, 12.6, 45, 34, .5);
        for (int i = 0; i < 4; i++) x.box("#3a3a40", 0, 2 + i, 44 - i * 1.6, 22 - i * 3, 2, 3);                               // скотоскид
        for (int e = -1; e <= 1; e += 2) { x.box(m(trim), 11 * e, 6, -9, 2, 12, 25); x.box("gold", 11 * e, 18, -9, 2.6, 1.6, 25.6); x.box("dark", 10.4 * e, 18, -20, 2, 24, 2); x.box("dark", 10.4 * e, 18, 2, 2, 24, 2); }
        x.box(m(trim), 0, 6, -21, 22, 12, 2); x.box(m(body), 0, 42, -9, 27, 2.6, 31); x.box("gold", 0, 41.4, -9, 28, 1, 32);
        x.box("#1a1412", 0, 7, 11.2, 9, 8, .8); double f = .55 + hot * .8; x.box(lit("#ff7a1a"), 0, 7.4, 10.9, 7, 6.6 * (.85 + x.sn(9, .1)) , .8); x.box(lit("#ffd84a"), 0, 7.4, 10.6, 3.4, 4.6 * (.85 + x.sn(12, .15)), .8); x.glow("#ff8a2a", 0, 11, 8, 34 * f, f);
        x.in(-7, 14, 10.4).rz(x.sn(9, .1) - .8 - hot); x.box("gold", 0, 0, 0, 1, 4.4, .8); x.out();
    }

    private static void car(Pix x, double turn, int i) {
        x.box("dark", 0, 3, 0, 22, 3, 34);
        for (int e = -1; e <= 1; e += 2) { wheel(x, 9 * e, -10, 4.5, turn); wheel(x, 9 * e, 10, 4.5, turn); x.box(i == 1 ? "spruce_planks" : "plank", 11 * e, 6, 0, 2, 10, 34); x.box(i == 1 ? "spruce_planks" : "plank", 0, 6, 16 * e, 22, 10, 2); }
        x.box("iron", 0, 4, 19, 3, 2, 8);
        if (i == 0) for (int j = 0; j < 14; j++) x.box("coal_block", (rnd(j, 1) - .5) * 16, 6 + rnd(j, 2) * 6, (rnd(j, 3) - .5) * 28, 7, 7, 7);
        else for (int j = 0; j < 3; j++) { x.in((j - 1) * 5, 6, -9 + j * 9).ry(j * .3 - .3); x.box("barrel_side", 0, 0, 0, 9, 10, 8); x.box("gold", 0, 6, 0, 9.4, 1, 8.4); x.out(); }
    }

    private static void train(Prop p, Pix x, float pt) {
        Entity seat = p.entity();
        if (seat == null) return;
        double lean = net.minecraft.util.Mth.lerp(pt, p.plook, p.look), turn = net.minecraft.util.Mth.lerp(pt, p.pturn, p.turn), v = p.a(pt), a = -Math.toRadians(seat.getViewYRot(pt));
        boolean hot = (p.now.n() & 16) != 0;
        Vec3 at = p.at(pt);
        boolean eyes = Minecraft.getInstance().options.getCameraType().isFirstPerson() && Minecraft.getInstance().player.getVehicle() == seat;      // дим не затуляє машиністові колію
        for (double[] c : p.steps) { double q = (p.life + pt - c[3]) / 46; x.in((c[0] - at.x) * 16, (c[1] - at.y) * 16 + q * 46, (c[2] - at.z) * 16).ry(c[3]); double z = 4 + 11 * q; if (q < .1 && !x.far) z *= q * 10; x.box(m(hot ? "#3c3634" : "#e4e6ea").fade((1 - q) * (eyes ? .16 : .55)), 0, 0, 0, z, z, z); x.out(); }
        x.in(0, -10.6 + (v > .05 ? x.sn(31, .25) : 0), 0).ry(a);
        x.in(0, 0, 0).rz(lean * .16);
        engine(x, turn, hot ? 1 : 0, "#2f5a4a", "#a8502a");
        x.out();
        for (int i = 0; i < (p.now.n() & 15); i++) { x.in(0, 0, -41 - i * 40).rz(lean * (.12 - .03 * i)); car(x, turn, i); x.out(); }
        if (Math.abs(lean) > .6 && v > .3) for (int i = 0; i < 12; i++) { double q = x.loop(i, 2.6); x.spark("#ffd23a", lean > 0 ? -10 : 10, 1 + q * 7, 8 - q * 46, 2.6 * (1 - q)); }
        x.out();
    }

    private static void bandits(Prop p, Pix x, float pt) {
        if (p.last == null) return;
        double a = -Math.toRadians(p.yaw(pt)), f = p.now.a() / 20 * pt * 16;
        Vec3 d = p.last.subtract(p.now.at()).scale(16);
        x.in(d.x + Math.sin(a) * f, d.y, d.z + Math.cos(a) * f).ry(a);
        engine(x, p.turn, 1, "#3a2a2a", "#7a1a1a");
        Kit.smoke(x, "#2a2424", 12, 0, 25, 34, 10, 70, .8, 2.4);
        for (int i = 0; i < 2; i++) { x.in(0, 0, -41 - 40 * i); car(x, p.turn, 1 + i); x.in(i == 0 ? -4 : 5, 6, -4).ry(3.14 + x.sn(1.4, .3, i)); Kit.man(x, BANDIT, 0, 0, i == 0 ? -1.5 : -2.6 + x.sn(6, .4), 0, 0); x.out(); x.out(); }
        x.box("dark", 0, 44, -9, 2, 26, 2); x.in(1, 58, -9).rz(x.sn(7, .06)); x.box("black_wool", -9, 0, 0, 18, 12, 1); x.box(lit("#f0e6d8"), -9, 5, .2, 6, 5, 1); x.box(lit("#f0e6d8"), -9, 2.6, .2, 3.6, 2, 1); x.out();
        x.out();
    }
}
