package ua.rasy.client.scene;

import java.util.*;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import ua.rasy.Rasy;
import ua.rasy.client.scene.Props.Prop;

import static ua.rasy.Look.*;
import static ua.rasy.client.scene.Pix.*;

/** Сцени Чорта: юшка в казані, пекельний ярмарок, троє при свічках і Куций, казани Гравця, корона й погоня, договір і Писар пекла, навички. */
final class Chort extends Act {
    /** Знаки прокляттів: надрізане серце, порожній нагрудник, розбита пляшка, заплющене око, ланцюг. */
    private static final double[][][] SIGN5 = {{{-3, 1, 5, 4}, {3, 1, 5, 4}, {0, -3, 7, 4}, {0, -5, 3, 3}}, {{-4, 2, 4, 3}, {4, 2, 4, 3}, {0, -5, 9, 7}}, {{0, 3, 3, 4}, {-2, -5, 4, 8}, {3, -5, 3, 6}}, {{0, -1, 12, 2}, {-5, -3, 2, 2}, {0, -4, 2, 2}, {5, -3, 2, 2}},
            {{-4, -2, 5, 5}, {4, -2, 5, 5}, {0, 0, 5, 1.6}}};

    @Override int lasts(int k) { return switch (k) { case TRADE -> 26; case HORNS -> 80; case SWAP -> 30; case OPEN -> 40; case ALARM -> 60; case BRAND -> 30; case SIGN -> 70; case DROPPED -> 14; case SPLASHED -> 30; case POOFED -> 34; case RAMMED -> 12; case COINED -> 40; case GATED -> 36; case STRUCK -> 40; default -> 0; }; }

    @Override
    void cue(Prop p) {
        Vec3 at = p.now.at();
        switch (p.now.kind()) {
            case HORNS -> { Kit.sound(at, p.now.n() > 0 ? SoundEvents.WITCH_CELEBRATE : SoundEvents.CANDLE_EXTINGUISH, 2, p.now.n() > 0 ? .6 : .8); if (p.now.n() == 0) Edge.glow(0x000000, 1); }
            case OPEN -> Edge.glow(p.now.a() > 0 ? 0xff5ab0 : 0x401020, 1);
            case ALARM -> { for (Prop o : Props.ALL.values()) if (o.now.kind() == CROWN && o.now.at().distanceTo(at) < 1.5) o.leave(Melt.WON, 6); Edge.shake(.5); Edge.flash(0xc01020, .6); Kit.sound(at, SoundEvents.RAID_HORN.value(), 3, .7); }
            case BRAND -> Kit.sound(at, SoundEvents.FIRE_EXTINGUISH, 1, .7);
            case SIGN -> { Props.cut(SLAB, at, 1); Edge.glow(0xff5a2a, 1); Edge.shake(.5); Kit.sound(at, SoundEvents.FIRECHARGE_USE, 2, .5); Kit.sound(at, SoundEvents.LIGHTNING_BOLT_THUNDER, .6, .5); }
            case SPLASHED -> { if (p.now.b() > 0) Kit.sound(at, SoundEvents.BREWING_STAND_BREW, 1.6, 1.2); }
            case POOFED -> Kit.sound(at, SoundEvents.FIREWORK_ROCKET_BLAST, 1.2, p.now.n() == 1 ? .6 : 1.1);
            case COINED -> Kit.sound(at, SoundEvents.CHAIN_PLACE, 1.2, 1.7);
            case GATED -> { Kit.sound(at, SoundEvents.BLAZE_SHOOT, 1.2, p.now.n() == 0 ? .8 : 1.2); Kit.sound(at, SoundEvents.FIRE_AMBIENT, 1.6, .8); if (p.now.n() == 1) Edge.glow(0xff7a2a, 1); }
            case STRUCK -> { Kit.sound(p.at(1), SoundEvents.FIRECHARGE_USE, 1.4, .6); if (p.mine()) { Edge.glow(0xff3a4a, 1); Edge.shake(.4); } }
            default -> { }
        }
    }

    @Override
    void tick(Prop p) {
        switch (p.now.kind()) {
            case KETTLE -> { if (p.a > .5 && p.life % 26 == 3) Kit.sound(p.now.at(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1, .7); if (p.a > .5 && p.life % 50 == 7) Kit.sound(p.now.at(), SoundEvents.CAMPFIRE_CRACKLE, 1, 1); }
            case SAY -> { if (p.entity() instanceof LivingEntity m) { double[] in = Rig.state(m).in; in[0] += (p.now.a() - in[0]) * .2; } }     // на кого кинули оком, той мнеться
            case CLERK -> { if (p.now.n() == 1 && p.age == 86) Kit.sound(p.now.at(), SoundEvents.FIRECHARGE_USE, 1.6, .7); else if (p.now.n() == 0 && p.now.a() > 0 && p.life % 9 == 0) Kit.sound(p.now.at(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, .5, 1.5); }
            default -> { }
        }
        if (!p.mine()) return;
        if (p.now.kind() == DEALT) Edge.glow(0xc0203a, .2 + .08 * Math.sin(p.age * .2));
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
            case KETTLE -> kettle(p, x, pt);
            case STALL -> stall(p, x, pt);
            case CLERK -> clerk(p, x, pt);
            case DROPPED -> {
                double q = cl(s / .6);
                x.in(p.now.a() * 16 * q, p.now.yaw() * 16 * q + Math.sin(q * 3.14) * 16, p.now.b() * 16 * q).rx(s * 9); x.item(item(p.now.n()), 0, 0, 0, 10, null); x.out();
            }
            case SPLASHED -> splash(p, x, s);
            case POOFED -> poof(p, x, s);
            case RAMMED -> ram(p, x, s);
            case COINED -> coins(p, x, s);
            case GATED -> gate(p, x, s);
            case STRUCK -> {
                double q = cl(s / 1.6);
                Kit.ring(x, lit("#ff4a3a").fade(1 - q), 8 + 60 * ez(q), 30, 5, 1); Kit.ring(x, lit("#ffc85a").fade(1 - q), 40 * ez(q), 20, 3, 1);
                for (int i = 0; i < 18; i++) { double a = i * .349 + s * 3, r = 16 - 6 * q; Mavka.flame(x, Math.cos(a) * r, 40 * cl(q * 1.6 - rnd(i, 1) * .5), Math.sin(a) * r, 1.3 * (1 - q), i); }
            }
            case CROWN -> {
                x.in(0, 0, 0).size(Math.max(.01, k)); Rig.of("crown_stand").still(x, new Moves.Pose()); x.out();
                x.in(0, 18 + x.sn(2, .8), 0).ry(x.t).rz(x.sn(1.3, .06)).size(Math.max(.01, k)); Rig.of("hellcrown").still(x, new Moves.Pose()); x.out();
                x.box(lit("#ffe07a").fade(.16 * k), 0, 0, 0, 12, 100, 12); x.box(lit("#fff2c0").fade(.14 * k), 0, 0, 0, 5, 110, 5);
                x.glow("#ffd84a", 0, 24, 0, 60, .6 * k);
                for (int i = 0; i < 16; i++) { double q = x.loop(i, .3); x.spark("#ffe9a0", (rnd(i, 1) - .5) * 16, 14 + q * 70, (rnd(i, 2) - .5) * 16, 2 * (1 - q)); }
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
            case SIGN -> slab(p, x, pt, cl(s / 2.2));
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
        double up = e instanceof net.minecraft.world.entity.Mob m && m.isNoAi() ? 34 : 16;                         // над дашком ятки
        x.in(0, e.getBbHeight() * 16 + up + x.sn(2, 1.2), 0).ry(Kit.face(p.at(pt))).size(Math.max(.01, p.shown(pt)) * .8);
        x.box("wool", 0, -9, 0, 24, 18, 2); x.box("wool", 0, -11, 0, 18, 22, 2); x.box("wool", -7, -15, 0, 5, 4, 2); x.box("wool", -10, -19, 0, 3, 3, 2);
        x.item(item(p.now.n()), 0, 0, 1.8, 15, null);
        double q = x.t * .6 % 2.4;
        if (q < 1) x.box(lit("#ffffff").fade(.7 * Math.sin(q * 3.14)), (sly ? 1 : -1) * (12 - 24 * q), -9, 2.6, 1.6, 18, .4);
        x.out();
        if (sly && x.t % 7 < 1.4) for (int i = 0; i < 3; i++) x.spark("#b98a6a", 5 + x.sn(16, 1.5), 25 + i, 5, 1.4);      // чухає ніс
    }

    // ── II. хто бреше ──────────────────────────────────────────────────────

    private static void say(Prop p, Pix x, float pt) {
        Entity e = p.entity();
        if (e == null) return;
        double k = p.shown(pt), body = e instanceof LivingEntity m ? Kit.body(m, pt) : 0;
        x.in(0, 0, 0).ry(body);                                  // столик зі свічкою
        double lean = p.a(pt) * .35;
        x.in(0, 0, 17).size(.8 * Math.max(.01, k)); Rig.of("talktable").still(x, new Moves.Pose().r("candle", -lean, 0, 0));
        x.in(0, 13, 0).rx(-lean); x.fire(0, 8, 0, (.34 + .3 * p.a(pt)) * k); x.glow("#ffb85a", 0, 11, 0, 46, .5 * k); x.out(); x.out();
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
        for (int e = -1; e <= 1; e += 2) { x.box(sh, 5 * e, 0, 0, 7, 14, 1); x.in(11 * e, 31, 0).rz(.35 * e + x.sn(3, .06)); x.box(sh, 0, -20, 0, 6, 21, 1); for (int i = -1; i <= 1; i++) { x.in(2 * i, -20, 0).rz(.25 * i); x.box(sh, 0, -7, 0, 1.6, 7, 1); x.out(); } x.out(); }
        x.box(sh, 0, 13, 0, 17, 8, 1); x.box(sh, 0, 20, 0, 21, 12, 1); x.box(sh, 0, 32, 0, 8, 3, 1); x.box(sh, 0, 34, 0, 16, 14, 1);
        for (int e = -1; e <= 1; e += 2) { x.in(e * 7, 48, 0).rz(-e * .35); x.box(sh, 0, 0, 0, 4, 16 * k, 1); x.out(); x.box(lit("#ff3a4a").fade(k), e * 4, 41, .8, 4, 2.4, .5); }
        x.box(lit("#ff3a4a").fade(k), 0, 36.5, .8, 9, 1.4, .5);
        x.out();
        x.glow("#ff2a3a", 0, 40, -10, 90, .5 * k);
    }

    // ── III. казани ────────────────────────────────────────────────────────

    private static final Map<Prop, Moves.State> HAZARD = new WeakHashMap<>();

    /** Казани на лапках тупцяють самі, а Гравець веде їх рукавицями. Обмін: удвох навхрест, утрьох по колу або вдаваний. */
    private static void pots(Prop p, Pix x, float pt) {
        Prop swap = null, open = null;
        for (Prop c : Props.CUES) { if (c.now.at().distanceToSqr(p.now.at()) > 16) continue; if (c.now.kind() == SWAP && c.s(pt) < c.now.a()) swap = c; if (c.now.kind() == OPEN) open = c; }
        double k = p.shown(pt), left = 0, right = 0;
        boolean glad = open != null && open.now.a() == 0, sad = open != null && open.now.a() > 0;
        x.light = LightTexture.pack(Math.max(11, LightTexture.block(x.light)), LightTexture.sky(x.light));
        x.ry(-Math.toRadians(p.now.yaw()));                      // z — від гравця, x — уздовж казанів
        for (int i = 0; i < 3; i++) {
            double px = (1 - i) * 32, pz = 0, run = 0;
            if (swap != null) {
                int a = swap.now.n() & 3, b = swap.now.n() >> 2 & 3; boolean sham = (swap.now.n() & 16) != 0, round = (swap.now.n() & 32) != 0;
                double q = cl(swap.s(pt) / Math.max(.1, swap.now.a()));
                if (round) {
                    double to = (1 - (i + 1) % 3) * 32, f = ez(q);
                    px += (to - px) * f; pz = Math.sin(q * 3.14) * (i == 2 ? -26 : 8); run = 1;
                } else if (i == a || i == b) {                       // вдає обмін: добіг до половини й вернувся
                    double f = sham ? Math.sin(q * 3.14) * .5 : ez(q), to = (1 - (i == a ? b : a)) * 32;
                    px += (to - px) * f; pz = Math.sin((sham ? f : q) * 3.14) * (i == a ? 18 : -22); run = 1;
                }
                if (i == a) left = px; else if (i == b) right = px;
            }
            boolean lit = p.now.n() == i + 1, up = lit && p.now.a() < .95 || open != null && open.now.n() == i;
            Moves.State o = HAZARD.computeIfAbsent(p, z -> new Moves.State(7));
            double lid = cl(up ? open != null ? open.s(pt) * 5 : 1.2 - Math.max(0, p.a(pt) - .75) * 5 : 0);
            Moves.State one = o.kids(3)[i];
            one.clock(x.t); one.in[0] = run; one.in[1] = lid; one.in[2] = p.now.b() > 0 && open == null ? 1 : 0;
            x.in(px, 0, pz).ry(Math.PI).size(Math.max(.01, k)); Rig.of("potling").still(x, Moves.of("potling", one)); x.out();
            if (lit || open != null && open.now.n() == i && sad) { double hop = lit ? 6 * lid + x.sn(5, 1) : 20 * ez(open.s(pt) / .6); x.fire(px, 15 * k + hop, pz, .7 * Math.max(.2, lid) * k); x.glow("#ff5ab0", px, 24 * k + hop, pz, 60 * k, .8 * lid * k); }
            if (run > 0) for (int e = 0; e < 5; e++) { double q = x.loop(e + i * 9, 2.4); x.spark("#8a7a80", px + (rnd(e, i) - .5) * 14, q * 6, pz + (rnd(e, i + 3) - .5) * 14, 3 * (1 - q)); }
        }
        Moves.State o = HAZARD.computeIfAbsent(p, z -> new Moves.State(7));
        if (x.melt == null) {
            o.clock(x.t);
            if (swap != null && (swap.now.n() & 32) != 0) { left = 26 * Math.sin(x.t * 12); right = -left; }
            o.feed(swap != null ? 16 : 6, Math.max(-left, -right), Math.min(-left, -right), swap != null ? 1 : 0, glad ? 1 : 0, sad && open.s(pt) < 1.5 ? 1 : 0, p.fresh && p.life < 30 ? 1 : 0);
        }
        x.in(0, 0, 27).ry(Math.PI).size(1.15 * Math.max(.01, k)); Rig.of("hazard").still(x, Moves.of("hazard", o));
        x.glow("#ff4a9a", 0, 34, 0, 110, .3);
        for (int i = 0; i < 14; i++) { double q = x.loop(i, .4), a = i * 2.4 + q * 3; x.spark(i % 3 == 0 ? "#ff9ad0" : "#8a4a7a", Math.cos(a) * (6 + 8 * q), 14 - q * 12, Math.sin(a) * (6 + 8 * q), 3 * (1 - q)); }
        x.out();
    }

    // ── IV. корона ─────────────────────────────────────────────────────────

    @Override
    void worn(Prop p, Body b, float pt) {
        if (p.now.kind() == CROWNED) {
            Pix x = b.head();
            double a = p.a(pt);
            x.in(0, 7.4 - a * .6, a * 1.5).rz(.08 + x.sn(12, .07 * b.amount)).rx(a * .3); Rig.of("hellcrown").still(x, new Moves.Pose()); x.out(); x.out();
        } else if (p.now.kind() == DEALT) {                          // угода в силі: роги й хвіст ростуть, а з кінцем ховаються
            double k = Math.max(.01, p.shown(pt)), go = Math.min(1, b.amount);
            Pix x = b.head();
            x.in(0, 0, 0).size(1, .5 + .5 * k, 1); if (k > .1) Rig.of("dealhorns").still(x, new Moves.Pose().s("horn-1", k, k, k).s("horn1", k, k, k)); x.out();
            for (int e = -1; e <= 1; e += 2) x.glow("#ff5a2a", 5.5 * e, 14, 1, 12, .5 * k);
            x.out();
            x = b.torso();
            Moves.Pose w = new Moves.Pose().r("tail0", .75 - .4 * go, x.sn(2.6, .3), 0);
            for (int i = 1; i < 5; i++) w.r("tail" + i, (i < 3 ? .12 : -.38) + .1 * go, Math.sin(x.t * 2.6 - i * .7) * (.22 + .12 * go), 0);
            x.in(0, 1, -1.8).size(k); Rig.of("dealtail").still(x, w); x.out();
            x.out();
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

    /** Договір: пергамент між двома стовпами, на ньому п'ять печаток. Обрана відривається. Коли трьох досить, сувій згорає знизу вгору. */
    private static void slab(Prop p, Pix x, float pt, double burn) {
        boolean sign = p.now.kind() == SIGN;
        double k = sign ? 1 : p.shown(pt), sink = sign ? ez((p.s(pt) - 2.2) / 1.2) : 0, sway = x.sn(1.4, .05);
        x.light = LightTexture.pack(Math.max(11, LightTexture.block(x.light)), LightTexture.sky(x.light));
        x.ry(Math.PI - Math.toRadians(p.now.yaw())).in(0, -66 * sink, 0).size(1, Math.max(.01, k), 1);
        Moves.Pose w = new Moves.Pose().r("sheet", sway, 0, 0).s("sheet", 1, Math.max(.02, (sign ? 1 : ez(p.life / 24.0)) * (1 - burn)), 1);
        for (int i = 0; i < 5; i++) if ((p.now.n() >> i & 1) != 0 || burn > .5) w.hide("seal" + (4 - i));          // перша печатка ліворуч від гравця
        Rig.of("deed").still(x, w);
        x.in(0, 47, 1).rx(sway);
        if (burn <= 0) for (int i = 0; i < 5; i++) if ((p.now.n() >> i & 1) == 0) { x.in((i - 2) * 15.4, -19, 3.2).size(.7); mark(x, i, (.8 + x.sn(2, .2, i)) * k); x.out(); x.glow("#ff4a8a", (i - 2) * 15.4, -19, 3, 22, (.35 + x.sn(2, .15, i)) * k); }
        if (burn > 0 && burn < 1) for (int i = 0; i < 13; i++) Mavka.flame(x, (i - 6) * 6.2, -40 * (1 - burn) - 2, 1, (1 + .5 * rnd(i, 2)) * cl((1 - burn) * 6), i);
        x.out();
        for (int i = 0; i < 26; i++) { double q = x.loop(i, .35 + burn); x.spark(burn > 0 ? i % 3 == 0 ? "#ffe07a" : "#ff7a2a" : "#7a4a5e", (rnd(i, 1) - .5) * 96, q * 66, (rnd(i, 2) - .5) * 14, (burn > 0 ? 3 : 2.4) * (1 - q)); }
        for (int e = -1; e <= 1; e += 2) x.glow("#ff4a7a", 44 * e, 28, 5, 60, .3 * k);
        x.out();
    }

    private static final Map<Prop, Moves.State> CLERKS = new WeakHashMap<>();

    /** Писар пекла: біля договору пише, а наприкінці приходить по підпис, та папір спалахує в нього перед носом. */
    private static void clerk(Prop p, Pix x, float pt) {
        Moves.State o = CLERKS.computeIfAbsent(p, z -> new Moves.State(11));
        boolean end = p.now.n() == 1;
        double s = p.s(pt), rise = end ? ez(s / 1.2) : p.shown(pt), burn = end ? cl((s - 4.4) / 1.8) : 0;
        if (x.melt == null) { o.clock(x.t); o.s = s; o.feed(6, end ? s > 1.4 && s < 4.2 ? 1 : 0 : p.now.a(), end && s > 4.8 && s < 7.8 ? 1 : 0, end && s > 8.2 && s < 10.2 ? 1 : 0); }
        x.light = LightTexture.pack(Math.max(12, LightTexture.block(x.light)), LightTexture.sky(x.light));
        x.ry(-Math.toRadians(p.now.yaw()));
        x.in(0, -46 * (1 - rise), 0); Rig.of("hellclerk").still(x, Moves.of("hellclerk", o)); x.out();
        if (rise < 1) { Kit.ring(x, lit("#ff5a2a").fade(1 - rise), 10 + 14 * rise, 20, 4, 1); for (int i = 0; i < 12; i++) Mavka.flame(x, Math.cos(i * .524) * 14, 0, Math.sin(i * .524) * 14, 1.4 * Math.sin(rise * 3.14), i); }
        x.glow("#ff5a3a", 0, 34, 0, 90, .25 * rise);
        for (int i = 0; i < 12; i++) { double q = x.loop(i, .4), a = i * 2.4; x.spark(i % 3 == 0 ? "#ffb05a" : "#6a2a3a", Math.cos(a) * 12, q * 40, Math.sin(a) * 12, 2.4 * (1 - q) * rise); }
        if (!end || burn >= 1 || s < 1) return;
        double h = 20 * (1 - burn) * cl((s - 1) * 2);
        x.in(5, 40 + x.sn(1.6, 1), 24).rx(.12).size(.85);                   // договір висить перед ним
        x.box("#d8b88a", 0, -h, 0, 16, h, .8); x.box("#6a4a2a", 0, -.6, 0, 19, 2, 2);
        for (int i = 0; i < 4 && h > 5 + i * 3; i++) x.box("#8a5a3a", i % 2 - .5, -4 - i * 2.6, .5, 11, .8, .4);
        if (h > 17) x.box("#a8243a", 4, -18, .7, 4, 4, .6);
        if (burn > 0) { for (int i = 0; i < 6; i++) Mavka.flame(x, (i - 2.5) * 3, -h - 1, 0, .55, i); x.glow("#ff9a3a", 0, -h, 0, 40, .6); }
        x.out();
    }

    // ── I. юшка й ярмарок ──────────────────────────────────────────────────

    private static void kettle(Prop p, Pix x, float pt) {
        double k = Math.max(.01, p.shown(pt)), hot = p.a(pt), full = p.b(pt);
        x.in(0, 0, 0).size(1.1 * k);
        double stir = full > .5 ? x.t * 1.6 : 0;
        Rig.of("hellkettle").still(x, new Moves.Pose().r("body", x.sn(1.3, .025 + .03 * hot), 0, x.sn(1.1, .03 + .03 * hot)).r("ladle", Math.sin(stir) * .3 - .05, 0, Math.cos(stir) * .3 - .3));
        if (hot > .02) { x.fire(0, 3, 0, 1.2 * hot); Mavka.flame(x, 4, 3, 3, .9 * hot, 1); Mavka.flame(x, -4, 3, -2, .8 * hot, 2); x.glow("#ff8a3a", 0, 8, 0, 90, .6 * hot); }
        if (full > .02) {                                            // юшка підіймається, булькає і парує
            double y = 15 + 5 * full;
            x.box(lit(full > .5 ? "#d8803a" : "#a86a3a").fade(.95), 0, y, 0, 13, .8, 13);
            for (int i = 0; i < 6; i++) { double q = x.loop(i, 1.1 * hot + .2), z = 2.4 * Math.sin(q * 3.14); x.box(lit("#f0b060"), (rnd(i, 1) - .5) * 10, y + .6, (rnd(i, 2) - .5) * 10, z, z * .6, z); }
            Kit.smoke(x, "#e8dcd0", 6, 0, y + 6, 0, 8, 34, .4, .4 * hot);
        }
        if (hot < .02) Kit.smoke(x, "#6a6468", 3, 0, 4, 0, 6, 26, .25, .3);
        x.out();
        if (p.now.n() <= 0) return;                                  // чого просить казан
        x.in(0, 54 + x.sn(2, 1.2), 0).ry(Kit.face(p.at(pt))).size(k);
        x.box("#2c2630", 0, -10, 0, 22, 20, 1.6); x.box("#eab93a", 0, -11, 0, 20, 1, 1.8); x.box("#eab93a", 0, 10, 0, 20, 1, 1.8); for (int e = -1; e <= 1; e += 2) x.box("#eab93a", 11 * e, -9, 0, 1, 18, 1.8);
        x.item(item(p.now.n()), 0, 0, 1.8, 14, null); x.out();
        x.glow("#ffc85a", 0, 54, 0, 40, .35 * k);
    }

    private static void stall(Prop p, Pix x, float pt) {
        double k = Math.max(.01, p.shown(pt)); int n = p.now.n();
        x.in(0, 0, 0).ry(-Math.toRadians(p.now.yaw())).size(k, k, k);
        Rig.of("hellstall").still(x, new Moves.Pose().r("sway_front", x.sn(1.2, .02, n), 0, 0).r("fringe", x.sn(1.9, .14, n), 0, 0).r("charm", x.sn(1.7, .15, n), 0, x.sn(1.4, .2, n)));
        x.glow("#ffb04a", 11, 36, 14, 50, .5 * k);
        String[][] ware = {{"#c86a2a", "#e8dcc4", "#8a3a2a"}, {"#8a8a92", "#6a6a74", "#b0a898"}, {"#6a2a3a", "#2a4a6a", "#4a6a3a"}, {"#eab93a", "#7a4aa8", "#3aa86a"}};
        for (int i = 0; i < 3; i++) { double w = n == 1 ? 5 : 4; x.in(-9 + i * 6.4, 14, 12 + i % 2 * 2).ry(i * .5 + n); x.box(ware[n % 4][i], 0, 0, 0, w, n == 2 ? 2 : 3 + i % 2, w); if (n == 0) x.box("#3a2a1e", 0, 3 + i % 2, 0, 5, 1, 5); if (n == 2) x.box(ware[2][(i + 1) % 3], .4, 2, 0, w, 1.6, w); x.out(); }     // крам на прилавку
        x.out();
    }

    private static void splash(Prop p, Pix x, double s) {
        double q = cl(s / 1.1); boolean ok = p.now.a() > 0;
        String c = ok ? "#f0a050" : "#4a4248";
        for (int i = 0; i < 20; i++) { double a = rnd(i, 1) * 6.283, r = 5 + q * (8 + rnd(i, 2) * 12), y = 22 + (14 + rnd(i, 3) * 14) * q * 2 - 52 * q * q; if (y > 0) x.box(lit(c).fade(1 - q * .4), Math.cos(a) * r, y, Math.sin(a) * r, 2.2, 2.2, 2.2); }
        if (!ok) Kit.smoke(x, "#3a3438", 8, 0, 22, 0, 14, 40, .9, .7 * (1 - q));
        if (p.now.b() > 0) { Kit.ring(x, lit("#ffe07a").fade(1 - q), 50 * ez(q), 30, 4, 22); x.glow("#ffd06a", 0, 28, 0, 150, 1 - q); }
    }

    private static void coins(Prop p, Pix x, double s) {
        int n = p.now.n() > 0 ? 22 : 5;
        for (int i = 0; i < n; i++) {
            double u = Math.min(s, 1.1), a = rnd(i, 1) * 6.283, r = u * (8 + rnd(i, 2) * 22), y = Math.max(.4, (n > 9 ? 30 : 14) + u * 40 * rnd(i, 3) - u * u * 90);
            x.in(Math.cos(a) * r, y, Math.sin(a) * r).ry(i + (y > .5 ? s * 9 : 0)).rx(y > .5 ? s * 11 + i : 0); x.box(lit("#ffd84a").fade(cl((2 - s) * 2)), 0, 0, 0, 2.6, .8, 2.6); x.out();
        }
    }

    // ── II. Куций ──────────────────────────────────────────────────────────

    private static final String[] MEN = {"man_hnat", "man_panas", "man_kyrylo"};
    @Override boolean replaces(Prop p) { return p.now.kind() == KUTSYI; }

    /** Сам або в чужій подобі. Двійники однакові до волоска, та лише за справжнім стелиться рогата тінь. */
    @Override
    void entity(Prop p, LivingEntity m, Pix x, float pt) {
        Prop a = Props.act(m);
        int move = a == null ? 0 : a.now.n(), who = p.now.n() & 7;
        double u = a == null ? 0 : a.s(pt), k = Math.max(.05, p.shown(pt));
        x.light = LightTexture.pack(Math.max(10, LightTexture.block(x.light)), LightTexture.sky(x.light));
        x.hurt = m.hurtTime > 0 && m.isAlive();
        x.in(0, 0, 0).ry(Kit.body(m, pt));
        if (who > 0) {
            Rig.of(MEN[(who - 1) % 3]).draw(m, x, pt, 0, 0);
            x.hurt = false;
            if (x.melt == null && (p.now.n() & 8) != 0) shadow(p, x);
            x.out();
            if (x.melt == null) if (!x.far) Kit.label(x, Rasy.t("chort.q2.man." + (who - 1) % 3), 42, 1, 0xffffff);
            return;
        }
        x.in(0, 0, 0).size(1.2 * k); Rig.of("kutsyi").draw(m, x, pt, move, u); x.out();
        x.hurt = false;
        if (x.melt != null) { x.out(); return; }
        double daze = move == DealMoves.DAZED ? cl(u * 4) * cl(4 - u) : 0;
        x.glow("#ff5a2a", 0, 18, 0, 60, .3 * (1 - daze));
        for (int i = 0; i < 8; i++) { double q = x.loop(i, .8); x.spark(i % 3 == 0 ? "#ffd07a" : "#ff6a2a", (rnd(i, 1) - .5) * 12, 2 + q * 30, (rnd(i, 2) - .5) * 12, 2 * (1 - q) * (1 - daze)); }
        for (int i = 0; i < 5 && daze > 0; i++) { double r = x.t * 4 + i * 1.257; x.in(Math.cos(r) * 9, 40 + x.sn(3, 1, i), Math.sin(r) * 9).ry(-r).rz(.78); x.box(lit("#ffe04a").fade(daze), 0, -1.2, 0, 2.4, 2.4, 1); x.out(); }
        if (move == DealMoves.FAN && u < .7) { x.fire(-7, 36, 2, .5 * cl(u * 4)); x.glow("#ff9a3a", -7, 38, 2, 50, .8 * cl(u * 4)); }
        if (move == DealMoves.BUTT && u > .7 && u < 1.4) for (int i = 0; i < 14; i++) { double q = x.loop(i, 2.2); x.spark(i % 2 == 0 ? "#a89880" : "#ff8a3a", (rnd(i, 1) - .5) * 14, 1 + q * 10, -6 - q * 26, 4 * (1 - q)); }
        x.out();
    }

    /** Тінь стелиться від гравця: довга, з рогами й хвостом. */
    private static void shadow(Prop p, Pix x) {
        Mat c = m("#0a0508").fade(.7);
        double s = x.sn(1.1, .05);
        x.in(0, .35, -3).ry(s);
        x.box(c, -2.4, 0, -6, 3, .2, 13); x.box(c, 2.4, 0, -6, 3, .2, 13); x.box(c, 0, 0, -20, 9, .2, 16); x.box(c, 0, 0, -32, 8, .2, 8);
        for (int e = -1; e <= 1; e += 2) { x.in(3.4 * e, 0, -35).ry(.45 * e); x.box(c, 0, 0, -3, 2.4, .2, 7); x.out(); x.in(5.6 * e, 0, -41).ry(-.3 * e); x.box(c, 0, 0, -2, 1.6, .2, 5); x.out(); }
        x.in(5, 0, -12).ry(-.9 + x.sn(3, .3)); x.box(c, 0, 0, -5, 1.4, .2, 11); x.box(c, 0, 0, -11, 4, .2, 3); x.out();
        x.out();
    }

    private static void poof(Prop p, Pix x, double s) {
        double q = cl(s / 1.6); int n = p.now.n();
        for (int i = 0; i < 26; i++) { double a = rnd(i, 1) * 6.283, r = ez(q) * (8 + rnd(i, 2) * 18), z = (9 - 7 * q) * (.5 + rnd(i, 4) * .6); x.in(Math.cos(a) * r, 2 + rnd(i, 3) * 30 + q * 16, Math.sin(a) * r).ry(i + q * 2).rx(i); x.box(m(n == 2 ? "#5a2a20" : i % 3 == 0 ? "#5a4a58" : "#3a3240").fade(.9 * (1 - q)), 0, -z / 2, 0, z, z, z); x.out(); }
        if (n > 0) { Kit.burst(x, "#ff8a3a", 30, 44, q, 18, 4); Kit.ring(x, lit("#ff6a2a").fade(1 - q), 44 * ez(q), 26, 4, 1); x.glow("#ff7a2a", 0, 18, 0, 140, 1 - q); }
    }

    /** Попередження про удар рогами: стрілки біжать уздовж смуги. */
    private static void ram(Prop p, Pix x, double s) {
        double len = p.now.a() * 16, k = cl(s * 6) * cl((.6 - s) * 8);
        x.in(0, 0, 0).ry(-Math.toRadians(p.now.yaw()));
        double a = Math.toRadians(p.now.yaw());
        for (int i = 0; i * 14 < len; i++) {
            double z = 12 + i * 14, y = Kit.ground(p.now.at(), -Math.sin(a) * z, Math.cos(a) * z), on = cl(s * 40 - i * 1.4) * k;
            if (Double.isNaN(y) || on <= 0) continue;
            for (int e = -1; e <= 1; e += 2) { x.in(4 * e, y + .3, z).ry(.7 * -e); x.box(lit("#ff4a2a").fade(.85 * on), 0, 0, 0, 12, .5, 3.4); x.out(); }
        }
        x.out();
    }

    // ── навички ────────────────────────────────────────────────────────────

    /** Крізь вогонь: арка з полум'я спалахує, стискається в щілину й гасне. */
    private static void gate(Prop p, Pix x, double s) {
        double open = ez(s / .25) * (1 - ez((s - .9) / .6));
        x.in(0, 0, 0).ry(-Math.toRadians(p.now.yaw()));
        for (int i = 0; i < 22; i++) {
            double u = i / 21.0, w = 14 * open, h = 40, a = u * 3.1416;
            double px = -Math.cos(a) * w, py = Math.sin(a) < .55 ? Math.sin(a) / .55 * h * .7 : h * .7 + (Math.sin(a) - .55) / .45 * h * .3;
            Mavka.flame(x, px, py, 0, 1.2 * open + .1, i);
            if (i % 3 == 0) x.box(m("#2a1a20").fade(open), px * 1.1, py - 1, 0, 4, 4, 4);
        }
        x.box(lit("#ff5a1a").fade(.4 * open), 0, 0, 0, 24 * open, 34, .6); x.box(lit("#ffc85a").fade(.35 * open), 0, 0, .3, 13 * open, 30, .6);
        for (int i = 0; i < 24; i++) { double q = x.loop(i, 1.2), a = i * 2.4 + q * 4, r = p.now.n() == 0 ? 26 * (1 - q) : 26 * q; x.spark(i % 3 == 0 ? "#ffe07a" : "#ff7a2a", Math.cos(a) * r, 18 + Math.sin(a) * r, (rnd(i, 1) - .5) * 14, 3.4 * (1 - q) * open); }
        x.glow("#ff8a3a", 0, 20, 0, 150, .8 * open);
        x.out();
    }
}
