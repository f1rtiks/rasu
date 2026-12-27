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

/** Сцени Магмара: серцебиття, камені, що тонуть, горно з міхом і діжкою, кам'яна печать із рунами. */
final class Magmar extends Act {
    static final String HOT = "#ff7a1a";
    /** Полум'я, гора, око, краплина, дерево, місяць. */
    private static final String[][] SIGNS = {
            {"...#...", "..##...", "..###..", ".##1##.", ".#111#.", ".#111#.", "..###.."}, {"...1...", "..111..", "..1#1..", ".#####.", ".#####.", "#######", "#######"}, {".......", "..###..", ".#...#.", "#..1..#", ".#...#.", "..###..", "......."},
            {"...#...", "...#...", "..###..", ".##1##.", ".#1###.", ".#####.", "..###.."}, {"..###..", ".#####.", ".#####.", "..###..", "...1...", "..111..", ".1.1.1."}, {"..###..", ".##....", "##.....", "##.....", "##.....", ".##....", "..###.."}};

    @Override int lasts(int k) { return switch (k) { case FOUND -> 34; case SUNK -> 30; case STOKED -> 22; default -> 0; }; }

    @Override
    void cue(Prop p) {
        Vec3 at = p.now.at(); int n = p.now.n();
        switch (p.now.kind()) {
            case FOUND -> { Kit.sound(at, SoundEvents.LAVA_POP, 2, .6); Kit.sound(at, SoundEvents.WARDEN_HEARTBEAT, 2, 1.4); if (Rails.near(at, 5)) { Edge.flash(0xff7a1a, .4); Edge.shake(.3); } }
            case SUNK -> { Props.drop(SLAG, at, 1); Kit.sound(at, SoundEvents.LAVA_EXTINGUISH, .8, .7); if (n == 1 && Rails.near(at, 3)) Edge.flash(0xff5a10, .5); }
            case STOKED -> { switch (n) { case 0 -> Kit.sound(at, SoundEvents.BREEZE_INHALE, 1, .8); case 1 -> Kit.sound(at, SoundEvents.BUCKET_EMPTY, 1, 1.1); case 4 -> Kit.sound(at, SoundEvents.VAULT_OPEN_SHUTTER, 1.4, .7); default -> { Kit.sound(at, SoundEvents.LEVER_CLICK, 1, n == 2 ? 1.4 : .8); Kit.sound(at, SoundEvents.NOTE_BLOCK_BIT.value(), 1, n == 2 ? 1.3 : .6); } } }
            default -> { }
        }
    }

    @Override
    void tick(Prop p) {
        switch (p.now.kind()) {
            case WARMTH -> {                                                          // край теплішає в такт серцю
                if (!p.mine()) return;
                double n = p.now.a(); if (p.now.b() > .5) { Edge.glow(0x4a8ad8, .35); return; } if (n <= 0) return;
                double per = 46 - 38 * n, q = p.life % per / per; Edge.glow(n > .8 ? 0xff3a0a : n > .5 ? 0xff7a1a : 0xc8762a, n * .4 + n * .6 * Math.max(0, 1 - q * 2.4));
            }
            case SMELTER -> { double h = p.now.a(); int n = p.now.n(); boolean good = (n >> 16 & 1) != 0; if (p.life % 16 == 0) Kit.sound(p.now.at(), SoundEvents.BLASTFURNACE_FIRE_CRACKLE, 1.4, .5 + h * .7); if (!good) Edge.glow(h * 100 < (n & 255) ? 0x3a6ad8 : 0xff4a10, .35 + .25 * Math.sin(p.life * .5)); }
            case SEALS -> p.turn += (p.now.n() * 1.0 - p.turn) * .08;
            case SLAG -> { if (p.now.a() < .5 && p.life % 6 == 0) Kit.sound(p.now.at(), SoundEvents.LAVA_POP, .8, .8); }
            default -> { }
        }
    }

    private static void sign(Pix x, int i, double s, double z, String c, String c2) { Kit.glyph(x, SIGNS[Math.floorMod(i, 6)], s, z, q -> q == 0 ? lit(c) : lit(c2)); }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double s = p.s(pt), k = Math.max(.01, p.shown(pt)); int n = p.now.n();
        switch (p.now.kind()) {
            case WARMTH -> { if (p.mine() && p.a(pt) > .55) for (int i = 0; i < 10; i++) { double q = x.loop(i, .5), a = rnd(i, 1) * 6.283; x.spark(HOT, Math.cos(a) * 26, q * 40, Math.sin(a) * 26, 2 * (1 - q)); } }
            case FOUND -> {
                double q = cl(s / 1.6); boolean big = n == 9; Kit.burst(x, HOT, big ? 60 : 30, big ? 120 : 60, q, 10, big ? 8 : 5); Kit.burst(x, "#ffd84a", 20, big ? 80 : 40, q, 12, 4); Kit.ring(x, lit(HOT).fade(1 - q), (big ? 110 : 40) * ez(q), 40, big ? 8 : 4, 1); x.glow(HOT, 0, 12, 0, (big ? 420 : 200) * (1 - q), 1 - q);
                if (!big) { x.in(0, 8 + 22 * ez(q * 1.5), 0).ry(s * 5).rz(.6); x.box(lit("#ffb03a").fade(1 - cl(q * 3 - 2)), 0, -3, 0, 6, 9, 6); x.box(m("magma").fade(1 - cl(q * 3 - 2)), 2, -4, 1, 6, 6, 6); x.out(); }
            }
            case SLAG -> {                                                            // краї розжарюються, тоді весь камінь; довкола кільця на лаві
                double h = 1 - p.a(pt); Mat edge = Kit.hot(.3 + h * .6), glow = lit("#b81a0a").fade(cl(h * 1.3 - .3) * .75);
                for (int e = -1; e <= 1; e += 2) { x.box(edge.fade(h * 2), 15.4 * e, -.4, 0, 1.8, 1, 32); x.box(edge.fade(h * 2), 0, -.4, 15.4 * e, 32, 1, 1.8); }
                x.box(glow, 0, .05, 0, 31, .25, 31); for (int i = 0; i < 9; i++) if (rnd(i, 1) < h * 1.4) { x.in((rnd(i, 2) - .5) * 24, .3, (rnd(i, 3) - .5) * 24).ry(rnd(i, 4) * 3); x.box(edge, 0, 0, 0, 1.4, .4, 5 + rnd(i, 5) * 10); x.out(); }
                for (int j = 0; j < 2; j++) { double u = x.t * .8 + j * .5; u -= Math.floor(u); Kit.ring(x, lit("#ffe07a").fade((1 - u) * (.4 + h * .6)), 24 + 22 * u, 24, 3.4, -1.6); }
                for (int i = 0; i < 8; i++) { double u = x.loop(i, .9), a = i * .785; x.box(lit(HOT).fade(1 - u), Math.cos(a) * 20, -2 + 9 * u * h, Math.sin(a) * 20, 3, 3, 3); } x.glow(HOT, 0, 2, 0, 90, h * .55);
            }
            case SUNK -> {
                double q = cl(s / 1.4);
                if (n == 0) { x.in(0, -1 - 26 * q * q, 0).rz(.35 * q).rx(.22 * q); x.box("magma", 0, -14, 0, 31, 14, 31); for (int e = -1; e <= 1; e += 2) x.box(lit("#ffb03a"), 15.6 * e, -8, 0, 1, 5, 28); x.out(); Kit.smoke(x, "#8a7a74", 12, 0, 0, 0, 34, 60, .9, 1 - q * .5); }
                else { Kit.burst(x, HOT, 30, 50, q, 6, 6); Kit.smoke(x, "#c8b8b0", 14, 0, 0, 0, 26, 50, .9, 1); }
                Kit.ring(x, lit("#ffe07a").fade(1 - q), 20 + 34 * q, 30, 4, -1.6);
            }
            case SMELTER -> smelter(p, x, pt, n);
            case PUMP -> {
                Prop c = Kit.cue(STOKED, p.now.at(), .8); double d = c == null ? 0 : Math.sin(cl(c.s(pt) / .9) * 3.14);
                if (n == 0) {                                                         // міх стискається, з носика летить повітря в піч
                    x.in(0, 0, 0).ry(-Math.PI / 2); x.box("dark", 0, 0, 0, 14, 5, 20); x.box("#6a3a1e", 0, 5, -1, 11, 9 * (1 - d * .7) + 1, 16); for (int i = 0; i < 3; i++) x.box("#3a1e0e", 0, 6 + i * 3 * (1 - d * .7), -1, 12, .8, 17); x.in(0, 15 - 7 * d, -9).rx(.12 + .2 * d); x.box("plank", 0, 0, 9, 13, 2, 20); x.box("gold", 0, 2, 1, 4, 2, 4); x.out(); x.box("copper", 0, 6, 12, 5, 5, 6); x.box("iron", 0, 7, 16, 3, 3, 5); for (int i = 0; i < 8; i++) if (d > .1) { double q = x.loop(i, 2.5); x.box(lit("#fff0d0").fade((1 - q) * d), (rnd(i, 1) - .5) * 5, 8, 18 + q * 22, 2, 2, 5); } x.out();
                } else {
                    x.in(0, 0, 0).ry(Math.PI); x.box("barrel_side", 0, 0, 0, 15, 14, 15); for (int e = 0; e < 2; e++) x.box("iron", 0, 2 + e * 8, 0, 15.6, 1.4, 15.6); x.box(lit("#4a9ae8").fade(.85), 0, 13 + x.sn(2, .3), 0, 13, 1.2, 13); x.in(0, 22, 0).rz(-1.6 * d); x.box("dark", 6, 0, 0, 14, 1.6, 1.6); x.box("copper", -2, -3, 0, 6, 5, 6); x.out(); for (int i = 0; i < 14; i++) if (d > .1) { double q = x.loop(i, 1.6); x.box(lit("#8ad0ff").fade((1 - q) * d), -6 - q * 34, 20 + 12 * Math.sin(q * 3.14) - 6 * q, (rnd(i, 1) - .5) * 9, 2.6, 2.6, 2.6); } x.out();
                }
                x.glow(n == 0 ? HOT : "#4a9ae8", 0, 14, 0, 60, .3 + .5 * d);
            }
            case SEALS -> {                                                           // три кільця провертаються одне за одним; відчинене світиться
                double open = p.pturn + (p.turn - p.pturn) * pt; x.box("black", 0, 0, 0, 70, 4, 22); for (int e = -1; e <= 1; e += 2) { x.box("black", 38 * e, 0, 0, 10, 78, 14); x.box("gold", 38 * e, 78, 0, 13, 4, 17); } x.box("black", 0, 74, 0, 80, 8, 12);
                x.in(0, 40, 0); for (int i = 0; i < 3; i++) { double r = 31 - i * 9.5, q = cl(open - i); x.in(0, 0, 0).rz((1 - ez(q)) * (1.2 + i * .9) * (i % 2 == 0 ? 1 : -1) + (q < .02 ? x.sn(.7, .05, i) : 0)); for (int j = 0; j < 16; j++) { x.in(0, 0, 0).rz(j * .3927); x.box(i % 2 == 0 ? "deepslate_tiles" : "black", 0, r - 8, 0, r * .42, 8.6, 9 + i * 2); if (j % 4 == 0) for (int e = -1; e <= 1; e += 2) x.box(q > .5 ? lit("#ffb03a") : m("#4a2a20"), 0, r - 6, (5 + i) * e, 3, 4.4, .8); x.out(); } x.out(); }
                x.in(0, 0, 0).rz(x.t * .3); x.box(open > 2.5 ? lit("#ffe07a") : m("magma"), 0, -4, 0, 8, 8, 16); x.out(); x.out(); x.glow(HOT, 0, 40, 0, 90 + 60 * open, .3 + .22 * open);
            }
            case RUNE -> {
                double y = 12 + x.sn(1.4, 1.2, n); Prop c = Kit.cue(STOKED, p.now.at(), .8);
                x.box("black", 0, 0, 0, 14, 4, 14); x.in(0, y, 0).ry(Kit.face(p.now.at())).size(1.15 * k); x.box("deepslate_tiles", 0, -7, -1, 19, 21, 4); x.in(0, 3.5, 1.5); sign(x, n, 2.1, 0, HOT, "#ffe07a"); x.out(); x.out(); x.glow(HOT, 0, y + 4, 0, 80 + (c == null ? 0 : 120), .35 + (c == null ? 0 : .6)); for (int i = 0; i < 5; i++) { double q = x.loop(i, .5); x.spark(HOT, (rnd(i, 1) - .5) * 18, q * 34, (rnd(i, 2) - .5) * 18, 2 * (1 - q)); }
            }
            default -> { }
        }
    }

    /** Колір полум'я каже все: синє холодне, помаранчеве добре, біле забагато. */
    private static void smelter(Prop p, Pix x, float pt, int n) {
        double h = p.a(pt), lo = (n & 255) / 100.0, hi = (n >> 8 & 255) / 100.0, off = h < lo ? (h - lo) / lo : h > hi ? (h - hi) / (1 - hi) : 0; boolean good = (n >> 16 & 1) != 0;
        String c = off < -.02 ? "#4a7ae8" : off > .02 ? "#fff4e0" : "#ff8a1a", c2 = off < -.02 ? "#9ac0ff" : off > .02 ? "#ffffff" : "#ffd84a";
        x.in(0, 0, 0).ry(Math.PI);
        x.box("black", 0, 0, 0, 44, 8, 40); x.box("bricks", 0, 8, -4, 38, 24, 28); x.box("black", 0, 32, -4, 42, 5, 32); x.box("bricks", 0, 37, -6, 24, 18, 20); x.box("black", 0, 55, -6, 28, 4, 24); for (int e = -1; e <= 1; e += 2) { x.box("polished_blackstone", 19 * e, 8, 9, 5, 25, 5); x.box("gold", 19 * e, 33, 9, 6.4, 3, 6.4); }
        x.box("#0c0606", 0, 9, 10.2, 24, 18, .8); for (int e = -1; e <= 1; e += 2) x.box("iron", 12.6 * e, 8, 11, 1.6, 20, 1.6); x.box("iron", 0, 27, 11, 27, 1.8, 1.8);
        for (int i = 0; i < 11; i++) { double w = -10 + i * 2, q = .35 + h * .9 + x.sn(9, .22, i * 1.7); x.box(lit(i % 2 == 0 ? c : c2), w, 9, 11 + i % 3 * .7, 2.4, Math.max(2, 13 * q), 1.4); }
        for (int i = 0; i < 6; i++) x.box(Kit.hot(.3 + h * .6), -10 + i * 4, 8.4, 12.4 + i % 2, 4, 2.6, 4);
        x.in(0, 46, 5); Kit.dial(x, 8, lo, hi, h, good ? "#ffffff" : "#ff5a3a"); x.out();
        for (int i = 0; i < 12; i++) x.box(i < p.b(pt) * 12.01 ? lit("#ffb03a") : m("#3a2420"), -16.5 + i * 3, 33.2, 12.2, 2.4, 2.4, .8);
        Kit.smoke(x, off > .02 ? "#4a4040" : "#8a807a", 12, 0, 59, -6, 14, 70, .3, 1 + h * .5); for (int i = 0; i < 18; i++) { double q = x.loop(i, .7); x.spark(c2, (rnd(i, 1) - .5) * 26, 12 + q * 50, 14 + q * 14 * rnd(i, 2), 2.6 * (1 - q) * (.4 + h)); }
        x.glow(c, 0, 18, 20, 110 + 190 * h, .35 + .55 * h); x.out();
    }
}
