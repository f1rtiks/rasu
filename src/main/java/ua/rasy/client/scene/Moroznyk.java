package ua.rasy.client.scene;

import com.mojang.blaze3d.shaders.FogShape;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;
import ua.rasy.Rasy;
import ua.rasy.client.scene.Props.Prop;

import static ua.rasy.Look.*;
import static ua.rasy.client.scene.Pix.*;

/** Сцени Морозника: табір паливод, Сніжинка, хурделиця, вогняні джерела з Жароваром, вінець зими й навички. */
final class Moroznyk extends Act {
    /** Сила хурделиці довкола гравця. */
    private static float storm;

    @Override int lasts(int k) { return switch (k) { case FREEZE -> 40; case SHATTER -> 44; case IGNITED -> 30; case SPEWED -> 54; case LANDING -> 26; case CHILLED -> 28; case SHIELDED -> 32; case WHIRL -> 48; case TOOTH -> 24; default -> 0; }; }

    @Override
    void cue(Prop p) {
        if (p.now.kind() == FREEZE) { Kit.sound(p.now.at(), SoundEvents.GLASS_BREAK, 1.2, 1.5); Kit.sound(p.now.at(), SoundEvents.PLAYER_HURT_FREEZE, 1.4, .8); Edge.glow(0x9fdcff, 1); }
        if (p.now.kind() == SHATTER) { Kit.sound(p.now.at(), SoundEvents.TNT_PRIMED, 1.6, 1.2); Edge.glow(0xff5a1a, 1); Edge.shake(.35); }
        if (p.now.kind() == IGNITED) near(p.now.at(), 14, .3);
        if (p.now.kind() == CHILLED && p.now.n() == 0) { near(p.now.at(), 18, .8); Kit.sound(p.now.at(), SoundEvents.GLASS_BREAK, 2, .5); }
        if (p.now.kind() == CHILLED && p.now.n() == 3) Edge.glow(0x9fdcff, .8);
        if (p.now.kind() == WHIRL) { Kit.sound(p.at(1), SoundEvents.ELYTRA_FLYING, .7, 1.4); Kit.sound(p.at(1), SoundEvents.PLAYER_HURT_FREEZE, 1.4, .6); if (p.mine()) Edge.shake(.35); }
        if (p.now.kind() == SHIELDED) { Kit.sound(p.at(1), SoundEvents.GLASS_PLACE, 1.6, .7); if (p.mine()) Edge.glow(0x9fdcff, .8); }
        if (p.now.kind() == TOOTH && p.mine()) { Edge.glow(0xff5a2a, 1); Edge.shake(.4); }
    }

    @Override
    void tick(Prop p) {
        switch (p.now.kind()) {
            case HEART -> {
                if (!p.mine()) break;
                Edge.glow(p.now.b() > 0 ? 0xffb060 : 0x9fdcff, p.now.b() > 0 ? .25 + .6 * (1 - p.a) : .3);
                int every = (int) (6 + 34 * p.a);                    // що ближче кінець, то частіше капає
                if (p.now.b() > 0 && p.life % every == 0) Kit.sound(p.at(1), SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 1, 1 + (1 - p.a) * .5);
                Vec3 at = p.at(1);
                if (p.now.b() > 0 && (p.last == null || p.last.distanceToSqr(at) > 2.4)) { p.last = at; p.steps.addLast(new double[]{at.x, at.y, at.z, p.life}); }
                while (!p.steps.isEmpty() && p.life - p.steps.peekFirst()[3] > 200) p.steps.removeFirst();
            }
            case SNOW -> { if (p.mine()) { storm += (p.now.a() - storm) * .06f; Edge.glow(0xf4fbff, storm); if (p.life % 38 == 0 && storm > .2) Kit.sound(p.at(1), SoundEvents.ELYTRA_FLYING, storm * .5, .7); } }
            case GLARE -> {
                Vec3 at = p.at(1);
                if (storm > .4 && (p.last == null || p.last.distanceToSqr(at) > 4)) { p.last = at; p.steps.addLast(new double[]{at.x, at.y, at.z, p.life}); Kit.sound(at, SoundEvents.RAVAGER_STEP, 2.2, .6); }
                while (!p.steps.isEmpty() && p.life - p.steps.peekFirst()[3] > 40) p.steps.removeFirst();
            }
            case GEYSER -> { if (p.now.n() == 9) { if (p.life % 50 == 10) Kit.sound(p.now.at(), SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 1.4, .8); } else if (p.a < .5 && p.life % 60 == p.now.n() * 11 % 60) Kit.sound(p.now.at(), SoundEvents.FIRE_AMBIENT, 1.6, 1.5 - .22 * p.now.n()); }
            case FROST -> { if (p.a < .5 && p.life % 40 == 3) Kit.sound(p.now.at(), SoundEvents.CAMPFIRE_CRACKLE, 1, 1); }
            case SNIZHKA -> {
                int t = p.age; Vec3 at = p.now.at();
                if (p.now.n() == 0) { if (t < 24 && t % 6 == 1) Kit.sound(at, SoundEvents.SNOW_STEP, 1.4, 1.2); if (t == 24) Kit.sound(at, SoundEvents.SNOW_BREAK, 2, 1.3); if (t == 78 || t == 118) Kit.sound(at, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 1.4, 1.5); if (t == 140) Kit.sound(at, SoundEvents.AMETHYST_BLOCK_CHIME, 2, 1.6); }
                else { int from = p.now.n() == 1 ? 104 : 74; if (t > from && t < from + 72 && t % 9 == 0) Kit.sound(at, SoundEvents.NOTE_BLOCK_CHIME.value(), 1.4, new float[]{1, 1.26f, 1.5f, 1.68f, 1.5f, 1.26f, 1.12f, 1.33f}[(t - from) / 9 % 8]); if (t == from) Kit.sound(at, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 1.4, 1.4); if (p.now.n() == 2) Edge.glow(0xdff2ff, .4); }
            }
            default -> { }
        }
    }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double s = p.s(pt);
        switch (p.now.kind()) {
            case FROST -> frost(p, x, pt);
            case HEART -> puddles(p, x, pt);
            case SNOW -> { if (p.mine()) snow(p, x); }
            case GLARE -> glare(p, x, pt);
            case GEYSER -> geyser(p, x, pt);
            case CHUM -> chum(p, x, pt);
            case SNIZHKA -> snizhka(p, x, pt);
            case SPEWED -> spewed(p, x, s);
            case LANDING -> landing(p, x, s);
            case CHILLED -> chilled(p, x, s);
            case SHIELDED -> shielded(p, x, s);
            case WHIRL -> whirl(p, x, s);
            case TOOTH -> tooth(p, x, s);
            case IGNITED -> { double q = cl(s / 1.2); Kit.burst(x, "#ffb03a", 44, 56, q, 12, 5); for (int i = 0; i < 6; i++) Mavka.flame(x, Math.cos(i * 1.047) * 12, 3 + 20 * q, Math.sin(i * 1.047) * 12, 1.6 * (1 - q), i); x.glow("#ff9a3a", 0, 16, 0, 170, 1 - q); }
            case FREEZE -> { double q = cl(s / 1.6); Kit.burst(x, "#e8f8ff", 40, 56, q, 14, 4); x.glow("#9fdcff", 0, 14, 0, 160 * q, 1 - q); }
            case SHATTER -> {
                double q = cl((s - .5) / 1.6);
                if (s < .5) { x.glow("#ffe07a", 0, 10, 0, 120, 1 - Math.abs(s * 4 - 1)); return; }
                for (int i = 0; i < 26; i++) {
                    double a = rnd(i, 1) * 6.283, r = q * (30 + rnd(i, 2) * 50), y = 10 + rnd(i, 3) * 50 + q * 40 - q * q * 90;
                    if (y > 0) { x.in(Math.cos(a) * r, y, Math.sin(a) * r).ry(i + s * 6).rx(s * 5 + i); x.box(m("ice").fade(.9 - q * .6), 0, 0, 0, 4 + rnd(i, 4) * 5, 4 + rnd(i, 5) * 6, 3); x.out(); }
                }
                x.glow("#ff7a1a", 0, 24, 0, 150, 1 - q);
            }
            default -> { }
        }
    }

    // ── I. табір паливод ───────────────────────────────────────────────────

    /** Живе багаття дихає жаром: коло показує, де вже пече. Замерзле стає крижаним полум'ям, довкола стелиться іній і цвітуть крижані квіти. */
    private static void frost(Prop p, Pix x, float pt) {
        double k = p.a(pt), here = p.shown(pt), hot = here * (1 - k), reach = 74 * k;
        x.in(0, 0, 0).size(Math.max(.01, here) * 1.25); Rig.of("hearth").still(x, new Moves.Pose()); x.out();
        if (hot > .02) {
            x.fire(0, 4, 0, 1.9 * hot); Mavka.flame(x, 5, 4, 3, 1.1 * hot, 3); Mavka.flame(x, -5, 4, -2, 1.2 * hot, 5);
            for (int i = 0; i < 34; i++) {                             // межа спеки: плитки жевріють і здіймаються, наче повітря над вогнем
                double a = i / 34.0 * 6.283, gx = Math.cos(a) * HEAT, gz = Math.sin(a) * HEAT, y = Kit.ground(p.now.at(), gx, gz), u = .5 + .5 * x.sn(3, 1, i * 1.7);
                if (Double.isNaN(y)) continue;
                x.in(gx, y + .1, gz).ry(-a); x.box(lit(i % 2 == 0 ? "#ff8a3a" : "#ffc25a").fade(.75 * hot * (.45 + .55 * u)), 0, 0, 0, 3, .4 + 1.6 * u, 12); x.out();
                if (i % 3 == 0) { double q = x.loop(i, .5); x.spark("#ffb04a", gx * (1 - q * .1), y + q * 22, gz * (1 - q * .1), 2 * (1 - q) * hot); }
            }
            for (int i = 0; i < 16; i++) { double q = x.loop(i, .45); x.spark(i % 3 == 0 ? "#ffe07a" : "#ff9a3a", (rnd(i, 1) - .5) * 20 + x.sn(2, 4, i) * q, 14 + q * 76, (rnd(i, 2) - .5) * 20, 2.6 * (1 - q) * hot); }
        }
        if (k < .02) return;
        carpet(p, x, reach);
        double g = ez(k);
        x.in(0, 3, 0).size(1.35 * Math.max(.01, g), 1.35 * Math.max(.01, ez(k * 1.2)), 1.35 * Math.max(.01, g)); Rig.of("iceflame").still(x, new Moves.Pose()); x.out();
        x.box(lit("#ff8a3a").fade(.8 * k), 0, 12, 0, 2.4, 4 + x.sn(5, 1), 2.4);             // усередині ще жевріє іскра
        x.glow("#9fdcff", 0, 20, 0, 90, k * .45);
        for (int i = 0; i < 6; i++) { double a = i * 1.047 + .4, r = 26 + 20 * rnd(i, 7); bloom(p, x, i, a, r, ez((k - .35 - i * .08) / .3)); }
        for (int i = 0; i < 14; i++) { double q = x.loop(i, .2); x.spark("#ffffff", (rnd(i, 1) - .5) * 90, 56 - q * 56, (rnd(i, 2) - .5) * 90, 2 * k); }
    }
    private static final double HEAT = 88;

    /** Іній на землі, колом до reach пікселів; край рваний. */
    private static void carpet(Prop p, Pix x, double reach) {
        int n = (int) Math.ceil(reach / 16);
        for (int i = -n; i <= n; i++) for (int j = -n; j <= n; j++) {
            double gx = i * 16, gz = j * 16, d = Math.hypot(gx, gz) + 14 * rnd(i * 31 + j, 5);
            if (d > reach) continue;
            double y = Kit.ground(p.now.at(), gx, gz);
            if (!Double.isNaN(y)) x.box(m("snow").fade(.88 * cl((reach - d) / 20)), gx, y + .12, gz, 16, .3 + .5 * cl((reach - d) / 40), 16);
        }
    }

    /** Крижана квітка розкривається; g — наскільки. */
    private static void bloom(Prop p, Pix x, int i, double a, double r, double g) {
        if (g <= .01) return;
        double gx = Math.cos(a) * r, gz = Math.sin(a) * r, y = Kit.ground(p.now.at(), gx, gz);
        if (Double.isNaN(y)) return;
        Moves.Pose f = new Moves.Pose();
        for (int j = 0; j < 6; j++) f.r("petal" + j, 1.15 * ez(g * 1.4 - .4) + x.sn(1.4, .07, i + j) - .1, 0, 0);
        f.r("root", x.sn(1.1, .05, i), 0, x.sn(.9, .05, i));
        x.in(gx, y, gz).ry(i * 1.9).size(g * (.85 + .5 * rnd(i, 6))); Rig.of("frostbloom").still(x, f); x.out();
        x.glow("#8fdcff", gx, y + 12 * g, gz, 26 * g, .4);
    }

    private static void chum(Prop p, Pix x, float pt) {
        x.in(0, 0, 0).ry(-Math.toRadians(p.now.yaw())).size(1.25 * Math.max(.01, p.shown(pt)));
        Rig.of("chum").still(x, new Moves.Pose().r("charm", x.sn(1.6, .12), 0, x.sn(1.3, .1)));
        x.glow("#ff9a4a", 0, 12, 4, 44, .35 + x.sn(6, .06));
        Kit.smoke(x, "#c8c8d0", 5, 0, 44, 0, 8, 40, .3, .35);
        x.out();
    }

    /** Те, що довкола намальованого ворога: подих паливоди, сніг завійниці, іскри жаринки. Нуль — ноги, дивиться в +z. */
    static void around(String name, LivingEntity m, Pix x, int move, double s) {
        switch (name) {
            case "stoker" -> {
                x.glow("#ff9a3a", 5, 26, 8, 40, .45);
                if (move != FrostMoves.FAN || s > 3.1) return;
                double puff = s * 1.35 % 1, k = Moves.key(puff, .55, 0, .66, 1, .92, 1, 1, 0);
                for (int i = 0; i < 12; i++) { double q = x.loop(i, 1.9); x.spark(i % 3 == 0 ? "#ffd08a" : "#e8eef4", (rnd(i, 1) - .5) * 8 * q, 17 - q * 11, 8 + q * 26, 2.8 * k * (1 - q * .5)); }
                for (int i = 0; i < 10; i++) { double q = x.loop(i, .9); x.spark("#ff8a2a", (rnd(i, 1) - .5) * 16, 4 + q * 26 * cl(s / 3), 32 + (rnd(i, 2) - .5) * 14, 3 * (1 - q) * cl(s / 2)); }
            }
            case "wraith" -> {
                x.glow("#8fdcff", 0, 24, 0, 70, .28);
                for (int i = 0; i < 26; i++) { double q = x.loop(i, .55), a = q * 9 + i * 2.4, r = 9 + 13 * q; x.spark(i % 4 == 0 ? "#9fe4ff" : "#ffffff", Math.cos(a) * r, 2 + q * 40, Math.sin(a) * r, 2.6 * Math.sin(q * 3.14)); }
            }
            case "zharyna" -> {
                x.glow("#ff8a2a", 0, 12, 0, 46, .5 + x.sn(8, .08, m.getId()));
                for (int i = 0; i < 9; i++) { double q = x.loop(i, .9); x.spark(i % 2 == 0 ? "#ffd45a" : "#ff7a22", (rnd(i, 1) - .5) * 12, 12 + q * 22, (rnd(i, 2) - .5) * 12 - q * 8, 2.4 * (1 - q)); }
            }
            default -> { }
        }
    }

    // ── II. Сніжинка ───────────────────────────────────────────────────────

    private static final Map<Prop, Moves.State> STATES = new WeakHashMap<>();

    /** Три зустрічі: у снігах, у пустелі й на вершині зими. */
    private static void snizhka(Prop p, Pix x, float pt) {
        Moves.State o = STATES.computeIfAbsent(p, k -> new Moves.State(3));
        double s = p.s(pt); int n = p.now.n();
        if (x.melt == null) { o.clock(x.t); o.s = s; o.n = n; }
        x.light = LightTexture.pack(Math.max(12, LightTexture.block(x.light)), LightTexture.sky(x.light));
        x.ry(-Math.toRadians(p.now.yaw()));
        double y = 0, z = 0, k = 1.05, turn = 0;
        if (n == 0) {                                                    // замет трусить, вона вистрибує, а тоді — на руки
            double up = ez((s - 1.15) / .3), jump = ez((s - 6.9) / .9), peek = Moves.key(s, .35, 0, .6, 1, .95, 1, 1.1, .2), melt = 1 - .85 * ez((s - 1.3) / .8);
            double shake = s < 1.3 ? Math.sin(x.t * 44) * .7 * cl(s * 2) : 0;
            x.in(shake, 0, 0).size(1.15 * ez(s * 3), 1.15 * ez(s * 3) * melt, 1.15 * ez(s * 3)); Rig.of("drift").still(x, new Moves.Pose()); x.out();
            y = -26 + 9 * peek + 26 * up - 9 * peek * up + (s > 1.15 && s < 1.8 ? Math.sin((s - 1.15) / .65 * 3.14) * 16 : 0) + 22 * jump + Math.sin(jump * 3.14) * 12; z = 48 * jump; k *= 1 - .45 * jump; turn = 6.283 * ez((s - 1.15) / .65);
            if (s > 1.1 && s < 2.2) Kit.burst(x, "#ffffff", 40, 46, cl((s - 1.1) / 1.1), 10, 4);
            if (jump >= 1) k = 0;
        } else {
            double rise = n == 1 ? ez((s - 10.4) / 1.4) : 1 - ez(s / 1.7) + ez((s - 9.9) / 1), here = n == 1 ? ez(s * 2) : 1;
            y = rise * 90; k *= here * (1 - .9 * ez(rise * 1.15 - .15)); turn = rise * 7;
            double winter = n == 1 ? ez((s - 5.2) / 3) * 60 : ez((s - 1.6) / 3) * 150;
            carpet(p, x, winter);
            int many = n == 1 ? 8 : 22;
            for (int i = 0; i < many; i++) { double a = i * 2.4 + .3, r = n == 1 ? 24 + 30 * rnd(i, 7) : 26 + 112 * rnd(i, 7); bloom(p, x, i, a, r, ez((s - (n == 1 ? 5.4 : 2) - r / 50) / .7)); }
            if (rise > .02) for (int i = 0; i < 60; i++) { double q = x.loop(i, .8), a = q * 8 + i, r = 8 + 20 * q; x.spark(i % 4 == 0 ? "#9fe4ff" : "#ffffff", Math.cos(a) * r, y - 10 + (rnd(i, 2) - .3) * 50, Math.sin(a) * r, 4 * Math.sin(q * 3.14) * Math.min(1, rise * 4)); }
            if (n == 1 && s > 11) { double c = ez((s - 11) / .8); for (int i = 0; i < 5; i++) x.box(m("snow").fade(.92 * c), (i - 2) * 11, 92 + 5 * rnd(i, 1), (rnd(i, 2) - .5) * 12, 17, 9 + 6 * rnd(i, 3), 17); }
            double fall = n == 1 ? cl((s - 10) / 1) : cl(s / 1.5);
            for (int i = 0; i < 90 * fall; i++) { double q = x.loop(i, .22), w = n == 1 ? 130 : 300; x.spark("#ffffff", (rnd(i, 1) - .5) * w + x.sn(1.2, 5, i), (n == 1 ? 90 : 130) * (1 - q), (rnd(i, 2) - .5) * w, 2.6); }
        }
        if (k > .02) {
            x.in(0, y + Math.max(0, Kit.ground(p.now.at(), 0, 0)), z).ry(turn).size(k); Rig.of("snizhka").still(x, Moves.of("snizhka", o)); x.out();
            x.glow("#9fe4ff", 0, y + 16 * k, z, 70 * k, .3);
            for (int i = 0; i < 12; i++) { double q = x.loop(i, .4), a = rnd(i, 1) * 6.283 + x.t; x.spark("#e8f8ff", Math.cos(a) * 16, y + q * 34, z + Math.sin(a) * 16, 2 * Math.sin(q * 3.14)); }
        }
    }

    /** Сніжинка на руках: b — чи тане; дивиться вперед, на дорогу. */
    private static void carried(Prop p, Pix x, double size, double at, double turn) {
        Moves.State o = STATES.computeIfAbsent(p, k -> new Moves.State(5));
        double q = p.a(1), hot = p.b(1);
        x.light = LightTexture.pack(Math.max(12, LightTexture.block(x.light)), LightTexture.sky(x.light));
        o.clock(x.t); o.n = 3; o.feed(5, q, hot);
        x.in(0, 0, 0).ry(turn).size(size, size * (.82 + .18 * q), size);
        Rig.of("snizhka").still(x, Moves.of("snizhka", o));
        if (hot > .3) for (int i = 0; i < 5 + 12 * (1 - q); i++) { double u = x.loop(i, 1.4); x.spark("#8fd4ff", (rnd(i, 1) - .5) * 15, 12 * rnd(i, 3) - u * 22, (rnd(i, 2) - .3) * 12, 2.6); }
        else for (int i = 0; i < 8; i++) { double u = x.loop(i, .5), a = rnd(i, 1) * 6.283 + x.t; x.spark("#ffffff", Math.cos(a) * 14, u * 32, Math.sin(a) * 14, 2 * Math.sin(u * 3.14)); }
        x.out();
        x.glow("#9fe4ff", 0, 14 * size, -6, 54 * size, .2 + .15 * q);
    }

    @Override
    void worn(Prop p, Body b, float pt) {
        if (p.now.kind() == HEART) {
            Pix x = b.torso();
            x.in(0, .2, 6.6); carried(p, x, .5 * Math.max(.02, p.shown(pt)), 0, 0); x.out(); x.out();
        } else if (p.now.kind() == ICECROWN) {
            Pix x = b.head();
            Moves.Pose q = new Moves.Pose();
            for (int i = p.now.n(); i < 3; i++) q.hide("tooth" + new int[]{1, 2, 0}[i - p.now.n()]);
            x.in(0, 6.2, 0).size(1.04 * Math.max(.01, p.shown(pt))); Rig.of("icecrown").still(x, q); x.out();
            x.glow("#9fdcff", 0, 11, 0, 34, .28 + x.sn(2, .05));
            for (int i = 0; i < 8; i++) { double u = x.loop(i, .5), a = rnd(i, 1) * 6.283; x.spark("#e8f8ff", Math.cos(a) * 7, 8 + u * 12, Math.sin(a) * 7, 1.4 * Math.sin(u * 3.14)); }
            x.out();
        }
    }

    @Override
    void pose(Prop p, PlayerModel<?> m, float pt) {
        if (p.now.kind() != HEART) return;
        float k = (float) p.shown(pt), rock = (float) Math.sin(Props.time(pt) * 1.4) * .05f;
        m.leftArm.xRot += (-.95f + rock - m.leftArm.xRot) * k; m.rightArm.xRot += (-.95f - rock - m.rightArm.xRot) * k;
        m.leftArm.yRot += (.3f - m.leftArm.yRot) * k; m.rightArm.yRot += (-.3f - m.rightArm.yRot) * k;
    }

    /** Від першої особи Сніжинка визирає знизу екрана; на землі лишаються калюжки. */
    private static void puddles(Prop p, Pix x, float pt) {
        Vec3 at = p.at(pt);
        for (double[] s : p.steps) {
            double old = (p.life + pt - s[3]) / 200;
            x.box(m("#6ab0ea").fade(.6 * (1 - old)), (s[0] - at.x) * 16, (s[1] - at.y) * 16 + .2, (s[2] - at.z) * 16, 9 * (1 - old * .5), .3, 8 * (1 - old * .5));
        }
        Minecraft mc = Minecraft.getInstance();
        if (!p.mine() || x.melt != null || !mc.options.getCameraType().isFirstPerson() || mc.getCameraEntity() != mc.player) return;
        var cam = mc.gameRenderer.getMainCamera();
        Vec3 eye = cam.getPosition();
        x.in((eye.x - at.x) * 16, (eye.y - at.y) * 16, (eye.z - at.z) * 16);
        x.ps.mulPose(cam.rotation());
        x.in(6, -17 + 5 * p.shown(pt) + x.sn(2.2, .15), -13).ry(Math.PI - 1.2); carried(p, x, .34, 0, 0); x.out(); x.out();
    }

    // ── III. хурделиця ─────────────────────────────────────────────────────

    private static void snow(Prop p, Pix x) {
        double a = Math.toRadians(p.now.yaw()), dx = -Math.sin(a), dz = Math.cos(a), k = storm;
        double wall = (1 - cl(k * 1.4)) * 900;                      // стіну видно заздалегідь
        if (k > .02 && k < .8) for (int i = -6; i <= 6; i++) for (int j = 0; j < 3; j++) x.box(m("#e8f2fa").fade(.45), -dx * (200 + wall) - dz * i * 90, j * 90 - 20, -dz * (200 + wall) + dx * i * 90, 100, 100, 100);
        for (int i = 0; i < 220 * k; i++) {
            double q = x.loop(i, 1.1), along = (q - .5) * 300, across = (rnd(i, 1) - .5) * 260;
            x.spark("#ffffff", dx * along - dz * across, ((rnd(i, 2) - x.t * .3) % 1 + 1) % 1 * 110, dz * along + dx * across, 3);
        }
    }

    /** Очі боса й свіжі сліди видно крізь сніг. */
    private static void glare(Prop p, Pix x, float pt) {
        if (storm < .05 || !(p.entity() instanceof LivingEntity m)) return;
        Vec3 at = p.at(pt);
        for (double[] s : p.steps) { double old = (p.life + pt - s[3]) / 40; x.box(lit("#8fe4ff").fade(1 - old), (s[0] - at.x) * 16, (s[1] - at.y) * 16 + .3, (s[2] - at.z) * 16, 14, .6, 16); }
        x.ry(Kit.body(m, pt));
        double y = m.getEyeHeight() * 16, w = m.getBbWidth() * 16;
        for (int e = -1; e <= 1; e += 2) { x.box(lit("#5ad8ff"), e * w * .14, y, w * .5 + 3, w * .11, w * .07, 1); x.glow("#5ad8ff", e * w * .14, y + 1, w * .5 + 5, w * .8, storm); }
    }

    // ── IV. джерела й Жаровар ──────────────────────────────────────────────

    /** Висота вогняного стовпа — черговість. Жила в землі веде до наступного джерела. */
    /** Гаряче джерело: кам'яна чаша, бірюзова вода з бульбашками, раз на кілька секунд б'є струмінь, а пара стоїть високим стовпом. */
    private static void spring(Prop p, Pix x, float pt) {
        double k = p.shown(pt), beat = x.t * .22 % 1, up = beat < .3 ? Math.sin(beat / .3 * Math.PI) : 0;
        x.in(0, -10 * (1 - k), 0);
        for (int i = 0; i < 16; i++) {
            double a = i * .3927 + rnd(i, 1) * .12, r = 25 + rnd(i, 2) * 4, w = 9 + rnd(i, 3) * 4, h = 4 + rnd(i, 4) * 6;
            x.in(Math.sin(a) * r, -1, Math.cos(a) * r).ry(a + rnd(i, 5) * .5); x.box(i % 3 == 0 ? "#8a8078" : i % 3 == 1 ? "#a89a88" : "#6f6a68", 0, 0, 0, w, h, 8);
            if (i % 2 == 0) x.box("#e8e0d0", 0, h, 0, w - 3, 1, 5); x.out();
        }
        x.box("#e6c98a", 0, .1, 0, 44, 1, 44); x.in(0, 0, 0).ry(.785); x.box("#d8a860", 0, .1, 0, 44, .9, 44); x.out();
        x.box(lit("#3fc8c0").fade(.85), 0, 1, 0, 40, 1.4 + x.sn(1.6, .3), 40); x.box(lit("#8ff0e4").fade(.8), 0, 1.6, 0, 24, 1.3 + x.sn(2.1, .3), 24);
        for (int i = 0; i < 12; i++) { double q = x.loop(i, .9), a = rnd(i, 6) * 6.283, r = rnd(i, 7) * 17; x.box(lit("#d8fffa").fade(1 - q), Math.cos(a) * r, 2 + q * 2, Math.sin(a) * r, 1 + 2 * q, 1 + q, 1 + 2 * q); }
        if (up > .01) { x.box(lit("#a8f4ec").fade(.85), 0, 2, 0, 7, 52 * up, 7); x.box(lit("#ffffff").fade(.8), 0, 2, 0, 4, 60 * up, 4);
            for (int i = 0; i < 18; i++) { double q = x.loop(i, 1.6), a = rnd(i, 8) * 6.283; x.spark("#d8fffa", Math.cos(a) * 22 * q, 2 + 56 * up * (1 + q - 1.9 * q * q), Math.sin(a) * 22 * q, 2.6 * (1 - q * .6)); } }
        x.out();
        Kit.smoke(x, "#ffffff", 16, 0, 8, 0, 18, 120, .4, 2.2); Kit.smoke(x, "#dff4f4", 10, 0, 60, 0, 12, 130, .3, 2.8);
        x.glow("#7ff0e4", 0, 6, 0, 110, .3 * k);
    }

    private static void geyser(Prop p, Pix x, float pt) {
        if (p.now.n() == 9) { spring(p, x, pt); return; }
        double ice = p.a(pt), k = p.shown(pt), hot = k * (1 - ice);
        int n = p.now.n() + 1;
        x.in(0, 0, 0).size(1.15 * Math.max(.01, k));
        Moves.Pose v = new Moves.Pose();
        for (int i = 0; i < 8; i++) v.t("st" + i, 0, Math.max(0, x.sn(4, 1, i * 1.9)) * .9 * hot, 0);
        Rig.of("vent").still(x, v);
        x.out();
        for (int i = 0; i < n && hot > .02; i++) Mavka.flame(x, x.sn(5, 1.3, i) * i * .5, 2 + i * 14 * k, x.sn(4.3, 1.1, i) * i * .5, hot * (1.9 - .22 * i), i + n);
        if (ice > .02) {                                                 // лід наздоганяє полум'я знизу вгору
            carpet(p, x, 40 * ice);
            for (int i = 0; i < n; i++) { double g = ez(ice * n - i); if (g > .01) { x.in(0, 2 + i * 15, 0).ry(i * 1.1).size((1.25 - .13 * i) * g, .82 * g, (1.25 - .13 * i) * g); Rig.of("iceflame").still(x, new Moves.Pose()); x.out(); } }
        }
        x.glow(ice > .5 ? "#7fd0ff" : "#ff7a1a", 0, 12 + n * 7, 0, 60 + n * 22, ice > .5 ? .3 : .6 * k);
        for (int i = 0; i < 8 + n * 6; i++) { double q = x.loop(i, .6); x.spark(ice > .5 ? "#e8f8ff" : i % 3 == 0 ? "#ffe07a" : "#ff9a3a", (rnd(i, 1) - .5) * 22, q * (n * 16 + 24), (rnd(i, 2) - .5) * 22, 2.8 * (1 - q) * k); }
        double far = p.now.b() * 16;
        if (far <= 0) return;
        double a = Math.toRadians(p.now.yaw()), dx = -Math.sin(a), dz = Math.cos(a);
        for (int i = 2; i * 9 < far - 14; i++) {
            double d = i * 9, gx = dx * d + (i % 2 * 4 - 2) * dz, gz = dz * d - (i % 2 * 4 - 2) * dx, y = Kit.ground(p.now.at(), gx, gz);
            if (Double.isNaN(y)) continue;
            boolean run = (x.t * 60 - d) % 160 > 0 && (x.t * 60 - d) % 160 < 18;
            x.in(gx, y + .1, gz).ry(-a + (rnd(i, 4) - .5) * .8); x.box(run && ice < .5 ? lit("#ffe07a") : ice > .5 ? m("ice") : lit("magma"), 0, 0, 0, 5 + 3 * rnd(i, 5), .7, 10); x.out();
        }
    }

    @Override boolean replaces(Prop p) { return p.now.kind() == ZHAROVAR; }

    @Override
    void entity(Prop p, LivingEntity m, Pix x, float pt) {
        Prop a = Props.act(m);
        int move = a == null ? 0 : a.now.n();
        double u = a == null ? 0 : a.s(pt), k = Math.max(.05, p.shown(pt)), ice = p.a(pt), size = 1.05;
        Moves.State o = Rig.state(m);
        o.n = p.now.n();
        if (x.melt == null) o.feed(9, p.now.a(), 0);
        x.hurt = m.hurtTime > 0 && m.isAlive();
        x.light = LightTexture.pack(Math.max(12, LightTexture.block(x.light)), LightTexture.sky(x.light));
        x.ry(Kit.body(m, pt));
        double rise = 1 - ez((p.life + pt) / 24);
        x.in(0, -44 * rise, 0).size(size * k); Rig.of("zharovar").draw(m, x, pt, ice > .5 ? 0 : move, u); x.out();
        x.hurt = false;
        if (x.melt != null) return;
        double fire = 1 - ice;
        x.glow(ice > .5 ? "#7fd0ff" : "#ff8a2a", 0, 32, 12, 90, ice > .5 ? .5 : .5 + x.sn(6, .06));
        for (int i = 0; i < 3 && fire > .3; i++) {                       // димарі курять, а з грат сиплються іскри
            double px = (i - 1) * -7, top = new double[]{52, 56, 50}[i];
            Kit.smoke(x, "#3a3438", 4, px, top, -14, 7, 40, .5, .5);
            for (int j = 0; j < 4; j++) { double q = x.loop(i * 7 + j, .9); x.spark("#ff9a3a", px + (rnd(j, i) - .5) * 5, top + q * 26, -14 - q * 6, 2.6 * (1 - q)); }
        }
        for (int i = 0; i < 12 * fire; i++) { double q = x.loop(i, .9); x.spark(i % 3 == 0 ? "#ffe07a" : "#ff8a2a", (rnd(i, 1) - .5) * 12, 30 - q * 28, 13 + q * 8, 2.4 * (1 - q)); }
        if (ice > .3) for (int i = 0; i < 20; i++) { double q = x.loop(i, .3); x.spark("#e8f8ff", (rnd(i, 1) - .5) * 40, q * 54, (rnd(i, 2) - .5) * 34, 2.2 * Math.sin(q * 3.14)); }
        if (ice > .5) return;
        if (move == FrostMoves.SMASH && u < .9) for (int e = -1; e <= 1; e += 2) x.glow("#ffb04a", 14 * e, 62, 6, 40 * cl(u / .5), .8);
        if (move == FrostMoves.BREATH && u < 3.2) {
            double suck = cl(u / .5) * (u < .9 ? 1 : 0), blow = cl((u - .9) / .2) * cl((3 - u) / .2);
            for (int i = 0; i < 24 * suck; i++) { double q = 1 - x.loop(i, 1.7), a2 = rnd(i, 1) * 6.283; x.spark("#ffc25a", Math.cos(a2) * 34 * q, 44 + Math.sin(a2) * 26 * q, 20 + 34 * q, 3 * (1 - q)); }
            if (blow > .02) {                                            // полум'я летить уперед і стелиться по землі
                for (int i = 0; i < 20; i++) { double q = x.loop(i, 1.5), w = q * 30; Mavka.flame(x, (rnd(i, 1) - .5) * w, 38 - 34 * ez(q * 1.3) + (rnd(i, 2) - .5) * w * .4, 18 + q * 118, blow * (.35 + 1.5 * q) * (1 - q * .35), i); }
                for (int i = 0; i < 34; i++) { double q = x.loop(i + 40, 1.8), w = 8 + q * 44; x.spark(i % 3 == 0 ? "#fff0a0" : "#ff8a2a", (rnd(i, 1) - .5) * w, 40 - 30 * q + (rnd(i, 2) - .5) * w * .5, 18 + q * 130, 4.5 * (1 - q) * blow); }
                x.glow("#ff9a3a", 0, 40, 26, 80, .8 * blow);
            }
        }
        if (move == FrostMoves.LEAP && u > .7 && u < 1.7) for (int i = 0; i < 26; i++) { double q = x.loop(i, 2); x.spark(i % 2 == 0 ? "#ff8a2a" : "#ffd45a", (rnd(i, 1) - .5) * 20, 2 - q * 24, (rnd(i, 2) - .5) * 16, 5 * (1 - q)); }
    }

    /** Жар летить дугою, під ногами видно коло, куди впаде; де впав, ще трохи горить. */
    private static void spewed(Prop p, Pix x, double s) {
        double fly = (p.now.n() & 255) / 20.0, small = p.now.n() > 255 ? .55 : 1, q = s / fly, X = p.now.a() * 16, Z = p.now.b() * 16, Y = floor(p, X, p.now.yaw() * 16, Z);
        if (q < 1) {
            double bx = X * q, by = Y * q + Math.sin(q * 3.14) * 46, bz = Z * q;
            x.in(X, Y + .6, Z).size(small > .9 ? 1 : .82); Kit.ring(x, lit("#ff5a2a").fade(.5 + .4 * q), 35, 26, 4, .1); Kit.ring(x, lit("#ffd45a").fade(.8), 35 * (1 - q), 16, 4, .3); x.glow("#ff6a2a", 0, 3, 0, 90, .35 * q); x.out();
            x.in(bx, by, bz).ry(s * 7).rx(s * 9).size(small); x.box(lit("magma"), 0, -5, 0, 10, 10, 10); x.box(lit("#ffb03a"), 0, -3, 0, 12, 6, 6); x.box(lit("#ff7a22"), 0, -6, 0, 6, 12, 6); x.out();
            for (int i = 0; i < 5; i++) { double b = Math.max(0, q - .03 * (i + 1)); Mavka.flame(x, X * b, Y * b + Math.sin(b * 3.14) * 46 - 5, Z * b, (.9 - .14 * i) * small, i); }
            x.glow("#ff8a2a", bx, by, bz, 70, .8);
            return;
        }
        if (p.life == 0) { p.life = 1; near(p.now.at().add(p.now.a(), p.now.yaw(), p.now.b()), 10, .4); }
        double u = s - fly, left = 1 - ez((u - .7) / .8);
        x.in(X, Y, Z).size(small);
        Kit.burst(x, "#ffb03a", 34, 46, cl(u / .8), 6, 5);
        x.box(lit("magma").fade(left), 0, .1, 0, 44 * left, .8, 30 * left); x.box(lit("magma").fade(left), 0, .1, 0, 30 * left, .9, 44 * left);
        for (int i = 0; i < 8; i++) { double a = i * .785 + .3, r = 8 + 16 * rnd(i, 1); Mavka.flame(x, Math.cos(a) * r, 0, Math.sin(a) * r, (1 + .7 * rnd(i, 2)) * left * ez(u * 7), i); }
        x.glow("#ff7a2a", 0, 10, 0, 130, .8 * left);
        x.out();
    }

    private static void landing(Prop p, Pix x, double s) {
        double n = p.now.n() / 20.0, q = cl(s / n);
        if (s > n + .1) return;
        x.in(0, floor(p, 0, 0, 0), 0);
        for (int i = 0; i < 9; i++) { double r = 50 * q * (1 - i / 9.0), y = .15 + i * .05; x.in(0, y, 0).ry(i * .35); x.box(m("#120808").fade(.16), 0, 0, 0, r * 1.7, .1, r * 1.7); x.out(); }
        Kit.ring(x, lit("#ff4a2a").fade(.9), 54, 38, 5, .3); Kit.ring(x, lit("#ffd45a").fade(.9 * q), 54 * (1 - q) + 4, 24, 5, .5);
        x.out();
    }

    /** Верх землі разом зі снігом під точкою; y — де вона, на думку сервера. */
    private static double floor(Prop p, double dx, double y, double dz) {
        double g = Kit.ground(p.now.at().add(0, y / 16, 0), dx, dz), top = Double.isNaN(g) ? 0 : g;
        for (int i = 0; i < 8; i++) { double q = Kit.ground(p.now.at().add(0, y / 16, 0), dx + Math.cos(i * .785) * 40, dz + Math.sin(i * .785) * 40); if (q > top && q - (Double.isNaN(g) ? 0 : g) < 4) top = q; }      // поряд може лежати сніг
        return y + top;
    }

    private static void chilled(Prop p, Pix x, double s) {
        double q = cl(s / 1.3); int n = p.now.n();
        if (n == 0) {
            for (int i = 0; i < 26; i++) { double a = rnd(i, 1) * 6.283, r = 14 + q * (30 + rnd(i, 2) * 70), y = 14 + rnd(i, 3) * 40 + q * 34 - q * q * 80; if (y > 0) { x.in(Math.cos(a) * r, y, Math.sin(a) * r).ry(i + s * 6).rx(s * 5 + i); x.box(m("ice").fade(.95 - q * .5), 0, 0, 0, 5 + rnd(i, 4) * 6, 5 + rnd(i, 5) * 7, 3); x.out(); } }
            x.glow("#ff8a2a", 0, 30, 0, 190, 1 - q);
            return;
        }
        Kit.burst(x, n == 3 ? "#ffffff" : "#bfefff", 30 + 14 * n, 40 + 12 * n, q, 32, 4.5);
        x.glow("#9fdcff", 0, 32, 0, 120 + 30 * n, 1 - q);
        if (n == 3) { Kit.ring(x, lit("#bfefff").fade(1 - q), 20 + 90 * ez(q), 36, 6, 1); carpet(p, x, 70 * ez(q * 3) * (1 - ez(q * 3 - 2))); }
    }

    // ── навички ────────────────────────────────────────────────────────────

    /** Хуртовина: снігові рукави крутяться довкола гравця до самої межі, по краю стають крижані зубці. */
    private static void whirl(Prop p, Pix x, double s) {
        double far = p.now.a() * 16, q = cl(s / .5), end = 1 - ez((s - 1.6) / .8), r1 = far * ez(q);
        carpet(p, x, far * .92 * ez(q) * end);
        for (int i = 0; i < 190; i++) {
            double u = x.loop(i, .7), a = u * 5 + i % 4 * 1.571 + x.t * 3.4, r = r1 * (.12 + .88 * u); 
            x.spark(i % 5 == 0 ? "#9fe4ff" : "#ffffff", Math.cos(a) * r, 3 + (rnd(i, 1) * 34 + 14) * (.4 + .6 * u), Math.sin(a) * r, 5.6 * end * (.4 + .6 * u));
        }
        for (int i = 0; i < 54; i++) {                                 // снігові рукави
            double u = i % 18 / 18.0, a = i / 18 * 2.094 + u * 2.6 - x.t * 5, r = r1 * (.16 + .8 * u), h = 5 + 9 * u + x.sn(6, 2, i);
            x.in(Math.cos(a) * r, h + 9 * u, Math.sin(a) * r).ry(-a).rz(.35); x.box(m("snow").fade(.8 * end * (1 - .5 * u)), 0, 0, 0, 4 + 5 * u, 4 + 12 * u, 13 + 8 * u); x.out();
        }
        int n = (int) (far / 9);
        for (int i = 0; i < n; i++) {
            double a = i * 6.283 / n, gx = Math.cos(a) * far, gz = Math.sin(a) * far, y = Kit.ground(p.at(1), gx, gz), g = ez((s - .35 - .02 * (i % 5)) / .2) * end;
            if (Double.isNaN(y) || g < .02) continue;
            x.in(gx, y, gz).ry(-a).rz(.35).size(.5 * g * (.8 + .5 * rnd(i, 3))); Rig.of("iceflame").still(x, new Moves.Pose()); x.out();
        }
        Kit.ring(x, lit("#e8f8ff").fade(1 - q), r1, 50, 6, 2);
        x.glow("#bfe8ff", 0, 20, 0, far * 1.4, .4 * end);
    }

    /** Панцир: крижані щити злітаються й на мить замикаються довкола тіла. */
    private static void shielded(Prop p, Pix x, double s) {
        double in = ez(s / .45), out = ez((s - .9) / .6), r = 46 - 32 * in + 8 * out;
        for (int i = 0; i < 8; i++) {
            double a = i * .785 + 2.6 * (1 - in) + s * .5, y = 3 + i % 2 * 12;
            x.in(Math.cos(a) * r, y, Math.sin(a) * r).ry(-a + 1.571);
            x.box(m("ice").fade(.75 * (1 - out)), 0, 0, 0, 9, 14, 2); x.box(lit("#e8f8ff").fade(.9 * (1 - out)), 0, 13, 0, 9, 1.4, 2.4); x.box(lit("#7fd0ff").fade(.8 * (1 - out)), 0, 4, 1, 3, 5, .6);
            x.out();
        }
        if (s > .4) { double q = cl((s - .4) / .7); Kit.ring(x, lit("#bfefff").fade(1 - q), 16 + 40 * q, 28, 5, 1); Kit.burst(x, "#ffffff", 24, 34, q, 18, 3); }
        x.glow("#9fdcff", 0, 18, 0, 90, .7 * in * (1 - out));
    }

    private static void tooth(Prop p, Pix x, double s) {
        double q = cl(s / 1.1);
        for (int i = 0; i < 12; i++) { double a = rnd(i, 1) * 6.283, r = 4 + 26 * q, y = 34 + 20 * q - 70 * q * q; if (y > 0) { x.in(Math.cos(a) * r, y, Math.sin(a) * r).ry(i).rx(s * 9 + i); x.box(m("ice").fade(1 - q * .6), 0, 0, 0, 2 + 2 * rnd(i, 2), 3 + 2 * rnd(i, 3), 1.5); x.out(); } }
        x.glow("#ff5a2a", 0, 34, 0, 60, 1 - q);
    }

    private static void near(Vec3 at, double range, double k) { var me = Minecraft.getInstance().player; if (me != null) Edge.shake(k * cl(1.3 - me.position().distanceTo(at) / range)); }

    /** Густий туман без шейдерів: у хурделиці видно на кілька блоків. */
    @EventBusSubscriber(modid = Rasy.ID, value = Dist.CLIENT)
    static final class Fog {
        private static boolean on() {
            var me = Minecraft.getInstance().player;
            if (me == null || Props.on(SNOW, me) == null) { storm *= .97f; }
            return storm > .03;
        }

        @SubscribeEvent
        static void thick(ViewportEvent.RenderFog e) {
            if (!on()) return;
            e.setNearPlaneDistance(net.minecraft.util.Mth.lerp(storm, Math.min(40, e.getNearPlaneDistance()), 1));
            e.setFarPlaneDistance(net.minecraft.util.Mth.lerp((float) Math.sqrt(storm), Math.min(110, e.getFarPlaneDistance()), 9));
            e.setFogShape(FogShape.SPHERE);
            e.setCanceled(true);
        }

        @SubscribeEvent
        static void pale(ViewportEvent.ComputeFogColor e) {
            if (storm < .03) return;
            e.setRed(e.getRed() + (.8f - e.getRed()) * storm); e.setGreen(e.getGreen() + (.87f - e.getGreen()) * storm); e.setBlue(e.getBlue() + (.92f - e.getBlue()) * storm);
        }
    }
}
