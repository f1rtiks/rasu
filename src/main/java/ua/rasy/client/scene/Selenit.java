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

/** Сцени Селеніта: світні уступи, камені з тінями, промінь у дзеркалах і кристали. */
final class Selenit extends Act {
    private static final String PALE = "#dfe8ff", COOL = "#8fb4ff";
    private static final String[] GEMS = {"#ff7a7a", "#ffd23a", "#6aff9a", "#6ab4ff", "#c88aff"};

    @Override int lasts(int k) { return switch (k) { case VANISH -> 26; case MOONBEAM -> 40; case TURNED -> 16; default -> 0; }; }

    @Override
    void cue(Prop p) {
        Vec3 at = p.now.at();
        switch (p.now.kind()) {
            case VANISH -> { if (p.now.n() == 0) { Props.drop(LEDGE, at, .8); Kit.sound(at, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.6, .5); } else { Props.drop(MASK, at, 2); Kit.sound(at, SoundEvents.GLASS_BREAK, 1.6, .6); } }
            case MOONBEAM -> { Kit.sound(at, SoundEvents.BEACON_ACTIVATE, 1.2, 1.6); if (Rails.near(at, 5)) Edge.flash(0xdfe8ff, .7); }
            case TURNED -> { Kit.sound(at, SoundEvents.STONE_PLACE, 1.4, .6); Kit.sound(at, SoundEvents.CHAIN_PLACE, .8, 1.4); }
            default -> { }
        }
    }

    @Override
    void tick(Prop p) {
        switch (p.now.kind()) {
            case MIRROR -> { double want = p.now.n() == 1 ? 1 : -1; if (p.life < 2) p.turn = p.pturn = want; else p.turn += Math.max(-.2, Math.min(.2, want - p.turn)); }
            case GEM -> { if (p.a > .5 && p.life % 50 == p.now.n() * 9) Kit.sound(p.now.at(), SoundEvents.AMETHYST_BLOCK_CHIME, 1, .7 + p.now.n() * .15); }
            case LEDGE -> { if (p.now.n() == 0 && p.life % 24 == 0) Kit.sound(p.now.at(), SoundEvents.AMETHYST_BLOCK_CHIME, .5, 1.6); }
            default -> { }
        }
    }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double s = p.s(pt), k = Math.max(.01, p.shown(pt)); int n = p.now.n();
        switch (p.now.kind()) {
            case LEDGE -> {
                x.in(0, x.sn(1.2, .4, p.now.at().x), 0).size(k, 1, k); slab(x, 1, n == 3 ? .5 : 1); x.out(); x.glow(COOL, 0, -4, 0, 120, n == 3 ? .25 : .5);
                if (n == 0) for (int i = 0; i < 26; i++) { double q = x.loop(i, .35), a = rnd(i, 1) * 6.283 + q * 2, r = 6 + rnd(i, 2) * 20; x.box(lit(i % 3 == 0 ? "#ffffff" : PALE).fade(Math.sin(q * 3.14)), Math.cos(a) * r, 2 + q * 44, Math.sin(a) * r, 2.2, 2.2, 2.2); }
            }
            case VANISH -> { double q = cl(s / 1.3); if (n == 0) for (int i = 0; i < 27; i++) { double a = rnd(i, 1); x.in(-16 + i % 3 * 16 + (a - .5) * 20 * q, -10 - 160 * q * q * (.6 + a), -16 + i / 3 % 3 * 16).rx(q * 5 * a).rz(q * 4); x.box(m("moon").fade(1 - q), 0, 0, 0, 10, 5, 10); x.out(); } else { Kit.burst(x, "#c86aff", 40, 60, q, 26, 5); x.glow("#c86aff", 0, 26, 0, 200 * (1 - q), 1 - q); } }
            case MOONBEAM -> { double q = cl(s / 2), f = Math.sin(q * 3.14); for (int i = 0; i < 3; i++) x.box(lit(i == 0 ? "#ffffff" : PALE).fade(f * (.5 - i * .14)), 0, 0, 0, 10 + i * 14, 1500, 10 + i * 14); for (int i = 0; i < 24; i++) { double u = x.loop(i, 1.2), a = i * 2.4; x.spark(PALE, Math.cos(a) * 20, u * 160, Math.sin(a) * 20, 3); } for (int j = 0; j < 2; j++) { double u = cl(q * 1.4 - j * .3); Kit.ring(x, lit(PALE).fade(1 - u), 60 * u, 30, 4, 2); } }
            case STONE -> {
                double a = Math.toRadians(p.now.yaw());
                x.in(0, 0, 0).ry(a); for (int i = 0; i < 6; i++) x.box(m("#05070f").fade(.72 - i * .08), 0, .3 + i * .02, 8 + i * 13, 17 + i * 1.6, .3, 13.2); x.out();                   // тінь лежить на землі
                for (int e = 0; e < 4; e++) { x.in(0, 0, 0).ry(e * 1.5708); x.box("deepslate_tiles", 0, 60, 6, 20, 5, 8); x.box("deepslate_tiles", 0, -1, 6, 20, 4, 8); for (int j = 0; j < 4; j++) x.box(lit(COOL).fade(.35 + .35 * Math.sin(x.t * 1.4 + j + n)), (rnd(n * 4 + j, e) - .5) * 8, 14 + j * 11, 8.3, 2 + rnd(n + j, 3) * 6, 2, .6); x.out(); }
            }
            case BEAMER -> { x.box("deepslate_tiles", 0, 0, 0, 18, 6, 18); x.box("brick", 0, 6, 0, 10, 8, 10); x.in(0, 22, 0).ry(x.t).rx(.78); x.box(lit("#ffffff"), 0, -5, 0, 10, 10, 10); x.out(); x.glow(PALE, 0, 22, 0, 110, .6 + x.sn(3, .1)); x.box(lit(PALE).fade(.2), 0, 22, 0, 12, 900, 12); }
            case RAY -> {
                double w = 6 * p.now.b(), len = p.now.a() * 1600; x.in(0, 22, 0).ry(-Math.toRadians(p.now.yaw())); x.box(lit("#ffffff").fade(.9), 0, -w * .3, len / 2, w * .6, w * .6, len); x.box(lit(COOL).fade(.32), 0, -w * .8, len / 2, w * 1.6, w * 1.6, len);
                for (int i = 0; i < len / 14; i++) { double q = x.loop(i, .1); x.spark("#ffffff", (rnd(i, 1) - .5) * 14, (rnd(i, 2) - .5) * 14, q * len, 1.6); } x.out();
            }
            case MIRROR -> {
                x.box("deepslate_tiles", 0, 0, 0, 15, 5, 15); x.box("brick", 0, 5, 0, 7, 4, 7);
                x.in(0, 9, 0).ry(.7854 * (p.pturn + (p.turn - p.pturn) * pt)); x.box("brick", 0, 0, 0, 24, 3, 4); x.box("brick", 0, 24, 0, 24, 3, 4); for (int e = -1; e <= 1; e += 2) { x.box("brick", 10.6 * e, 0, 0, 3, 27, 4); x.box("gold", 10.6 * e, 11, 0, 3.6, 4, 4.6); } x.box(lit("#c8d8ff"), 0, 3, 0, 18, 21, 1.4);
                for (int e = -1; e <= 1; e += 2) { double q = x.t * .25 + rnd((int) p.now.at().x, 1); q = (q - Math.floor(q)) * 1.8; if (q < 1) { x.in(-7 + 14 * q, 5, e * .9).rz(-.35); x.box(lit("#ffffff").fade(.8), 0, 0, 0, 1.6, 14, .3); x.out(); } x.box(lit("#8fa8e0"), -4, 12, e * .85, 3, 6, .3); }
                x.out(); if (Kit.cue(TURNED, p.now.at(), .6) != null) x.glow(PALE, 0, 22, 0, 90, .8);
            }
            case GEM -> {
                double on = p.a(pt); String c = GEMS[Math.floorMod(n, 5)]; x.box("deepslate_tiles", 0, 0, 0, 14, 5, 14); x.box("brick", 0, 5, 0, 9, 2, 9);
                for (int i = 0; i < 5; i++) { double a = i * 1.2566 + .3, r = i == 0 ? 0 : 3.6, h = i == 0 ? 26 : 12 + rnd(i, n) * 7; x.in(Math.cos(a) * r, 6, Math.sin(a) * r).rz(-Math.cos(a) * .22 * Math.min(1, r)).rx(Math.sin(a) * .22 * Math.min(1, r)).ry(.785); x.box(on > .5 ? lit(c) : m("#76819f"), 0, 0, 0, i == 0 ? 6 : 4, h, i == 0 ? 6 : 4); if (on > .5) x.box(lit("#ffffff").fade(.6), 0, h, 0, 2, 2, 2); x.out(); }
                x.glow(c, 0, 20, 0, 110 * on * (1 + x.sn(3, .1)), on * .6); if (on > .3) { for (int i = 0; i < 5; i++) { x.in(0, 22, 0).ry(x.t * .5 + i * 1.2566).rx(-.25); x.box(lit(GEMS[i]).fade(.5 * on), 0, 0, 16, 1.6, 1.6, 26 * on); x.out(); } }
            }
            default -> { }
        }
    }

    /** Плита 3×3 із місячного каменю зі світним краєм і півмісяцем. */
    private static void slab(Pix x, double k, double b) {
        for (int i = 0; i < 9; i++) x.box(i % 2 == 0 ? "moon" : "calcite", -16 + i % 3 * 16, -7, -16 + i / 3 * 16, 15.8, 7, 15.8);
        x.box("moon", 0, -12, 0, 32, 5, 32); x.box("moon", 0, -17, 0, 16, 5, 16);
        for (int e = -1; e <= 1; e += 2) { x.box(lit(PALE).fade(.3 + .6 * b), 24.2 * e, -4, 0, .8, 2, 48); x.box(lit(PALE).fade(.3 + .6 * b), 0, -4, 24.2 * e, 48, 2, .8); }
        for (int i = 0; i < 7; i++) { double a = 1.0 + i * .72; x.box(lit(PALE).fade(.8 * b), Math.cos(a) * 9, .1, Math.sin(a) * 9, 4.4 - Math.abs(i - 3) * .8, .5, 4.4 - Math.abs(i - 3) * .8); }
    }
}
