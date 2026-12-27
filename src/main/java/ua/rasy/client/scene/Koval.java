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

/** Сцени Коваля: жук із зорею, горн-ковадло-корито, завал, жива кузня, загартована броня. */
final class Koval extends Act {
    @Override
    void tick(Prop p) {
        switch (p.now.kind()) {
            case BUG -> { if (p.life % 7 == 0 && p.entity() != null) Kit.sound(p.at(1), SoundEvents.SILVERFISH_STEP, .8, 1.4); if (p.life % 50 == 10) Kit.sound(p.at(1), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2, 1.4); }
            case HEARTH -> { if (p.life % 30 == 0) Kit.sound(p.now.at(), SoundEvents.FURNACE_FIRE_CRACKLE, 1, .8); if (p.now.n() > 0) { double h = p.age / (double) p.now.n(); if (h > .55 && h < .725) { if (p.age % 6 == 0) Kit.sound(p.now.at(), SoundEvents.NOTE_BLOCK_BELL.value(), .7, 1.2); } } }
            case FORGE -> { if (p.life % 44 == 0) Kit.sound(p.now.at(), SoundEvents.RAVAGER_AMBIENT, .7, .5); if (Rails.near(p.now.at(), 24)) Edge.gauge(p.now.a(), p.now.a() < .25 ? 0xff4a2a : 0xffa03a); }
            case RUBBLE -> { Edge.gauge(p.now.a(), p.now.a() < .25 ? 0xff5a4a : 0x9ad0e0); if (p.life % 60 == 5) Kit.sound(p.now.at(), SoundEvents.VILLAGER_AMBIENT, 1.2, .7); }
            default -> { }
        }
    }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double k = Math.max(.01, p.shown(pt));
        switch (p.now.kind()) {
            case HEARTH -> hearth(p, x, pt, k);
            case ANVIL -> anvil(p, x, pt, k);
            case TROUGH -> trough(p, x, k);
            case RUBBLE -> {
                double air = p.a(pt);
                for (int i = 0; i < 26; i++) { double q = x.loop(i, .22), a = rnd(i, 1) * 6.283, r = 40 + rnd(i, 2) * 90; x.in(Math.cos(a) * r, 20 + q * 80, Math.sin(a) * r).ry(i); x.box(m("#8a8078").fade((1 - q) * .4), 0, 0, 0, 5 + 7 * q, 5 + 7 * q, 5 + 7 * q); x.out(); }
                x.in(6, 40, 6); x.box("chain", 0, -4, 0, 1.4, 12, 1.4); x.box(lit(air < .25 ? "#ff6a3a" : "#ffd88a"), 0, -10, 0, 5, 6, 5); x.box(m("#3a3a40"), 0, -11, 0, 6, 1.4, 6); x.box(m("#3a3a40"), 0, -4.4, 0, 6, 1.4, 6); x.glow("#ffc86a", 0, -7, 0, 110, .4 + .6 * air); x.out();
                x.box(lit("#ffc86a").fade(.12), 0, 112, 0, 10, 70, 10);                      // світло пробивається згори кургану
            }
            case SCRAP -> { x.in(0, 12 + x.sn(1.8, 1.6), 0).ry(x.t * .9).size(1.2 * k); scrap(x, p.now.n()); x.out(); x.box(lit("#ff9a3a").fade(.18 * k), 0, 0, 0, 7, 110, 7); x.glow("#ff9a3a", 0, 12, 0, 60, .8 * k); for (int i = 0; i < 10; i++) { double q = x.loop(i, .5); x.spark("#ffc85a", (rnd(i, 1) - .5) * 14, 2 + q * 34, (rnd(i, 2) - .5) * 14, 2.4 * (1 - q)); } }
            case FORGE -> forge(p, x, pt, k);
            default -> { }
        }
    }

    /** Клапоть мапи з обгорілим краєм; на кожному свій шматок дороги. */
    static void scrap(Pix x, int n) {
        x.box(m("#d8b878"), 0, -7, 0, 13, 14, .8); x.box(m("#d8b878"), 3, -9, 0, 7, 3, .7); x.box(m("#5a3a1c"), 0, -7.4, 0, 13.4, 1, .9); x.box(m("#5a3a1c"), -6.6, -7, 0, 1, 14, .9);
        for (int i = 0; i < 4; i++) { x.box(m("#8a2a1a"), -4 + i * 2.6, -4 + (i * (n + 2)) % 5 * 2, .5, 1.6, 1.4, .4); x.box(m("#8a2a1a"), -4 + i * 2.6, -4 + (i * (n + 2)) % 5 * 2, -.5, 1.6, 1.4, .4); }
        if (n == 3) for (int e = -1; e <= 1; e += 2) { x.in(3, 3, .6).rz(.785 * e); x.box(lit("#ff4a2a"), 0, -2.6, 0, 1.2, 5.2, .4); x.out(); }
        x.box(lit("#ff8a3a"), 6.6, -7, 0, .6, 14, .9);                                    // розпечена нитка, якою шиють
    }

    // ── I ──────────────────────────────────────────────────────────────────

    @Override boolean replaces(Prop p) { return p.now.kind() == BUG; }

    @Override
    void entity(Prop p, LivingEntity m, Pix x, float pt) {
        double run = Math.min(1, m.walkAnimation.speed(pt) * 1.4), dig = p.b(pt), hurt = m.hurtTime > 0 ? 1 : 0, left = 1 - p.a(pt);
        x.in(0, -13 * dig, 0).ry(Kit.body(m, pt)).rx(-.35 * dig).size(1.15 * Math.max(.01, p.shown(pt)));
        for (int i = 0; i < 6; i++) { int e = i < 3 ? -1 : 1; x.in(6 * e, 5, -6 + i % 3 * 6).rz(-.75 * e).ry(Math.sin(x.t * 20 + i * 2.1) * .5 * (run + dig)); x.box(m("#2a2a34"), 4 * e, -.8, 0, 9, 1.6, 1.6); x.out(); }
        Mat c = hurt > 0 ? lit("#ff6a5a") : m("deepslate");
        x.box(c, 0, 3, -2, 14, 8, 18); x.box(c, 0, 10, -2, 10, 3, 14); x.box(m("#3a3a46"), 0, 3.4, 9, 9, 6, 6);
        for (int e = -1; e <= 1; e += 2) { x.box(lit("#7af0ff"), 2.8 * e, 7, 12, 2, 2, .6); x.in(2.4 * e, 9, 11).rx(.5).rz(-.4 * e + x.sn(7, .15, e)); x.box(m("#2a2a34"), 0, 0, 0, .8, 7, .8); x.out(); }
        x.in(0, 17 + x.sn(3, .7), -2).ry(x.t * 1.4).size(.5 + .5 * left); for (int i = 0; i < 4; i++) { x.in(0, 0, 0).rz(i * .785); x.box(lit(i % 2 == 0 ? "#ffe07a" : "#fff6c8"), 0, -5.5, 0, 2.8, 11, 2.8); x.out(); } x.out();
        x.out();
        x.glow("#ffe07a", 0, 18 - 13 * dig, 0, 80 * (.4 + .6 * left), .9);
        for (int i = 0; i < 10; i++) { double q = x.loop(i, .8); x.spark("#fff0a0", (rnd(i, 1) - .5) * 24, 16 + q * 14 - 13 * dig, (rnd(i, 2) - .5) * 24, 2.4 * (1 - q)); }
        if (dig > .1) for (int i = 0; i < 12; i++) { double q = x.loop(i, 1.6), a = i * .52; x.box(m("stone").fade(1 - q), Math.cos(a) * 14 * (.5 + q), 12 * q - 14 * q * q + 1, Math.sin(a) * 14 * (.5 + q), 3, 3, 3); }
    }

    // ── II ─────────────────────────────────────────────────────────────────

    private static void blade(Pix x, double heat, double shape) {
        Mat c = Kit.hot(heat);
        x.box(c, 0, 0, 2, 3.2 - shape, 1.6, 12 + 5 * shape); if (shape > .5) x.box(c, 0, 0, 11, 1.4, 1.4, 3); x.box("dark", 0, -.2, -7, 1.8, 2, 7);
        x.glow("#ff8a2a", 0, 1, 3, 34, cl(heat * 1.2 - .2));
    }

    private static void hearth(Prop p, Pix x, float pt, double k) {
        double h = p.now.n() > 0 ? (p.age + pt) / p.now.n() : -1, done = p.now.a();
        x.in(0, 0, 0).ry(Kit.turn(p)).size(k);
        x.box("brick", 0, 0, 0, 22, 13, 20); x.box("brick", 0, 13, -7, 20, 26, 7); for (int e = -1; e <= 1; e += 2) x.box("brick", 9 * e, 13, 0, 3, 12, 14); x.box("brick", 0, 25, 0, 22, 3, 18);
        x.box(m("#1a0f0a"), 0, 12.6, 1, 15, 1, 14); for (int i = 0; i < 12; i++) x.box(lit(i % 3 == 0 ? "#ff5a1a" : i % 3 == 1 ? "#a82a10" : "#ffa03a"), (rnd(i, 1) - .5) * 13, 13, (rnd(i, 2) - .5) * 12, 3, 1.6 + x.sn(3, .4, i), 3);
        x.fire(-4, 13, -2, .55); x.fire(5, 13, -3, .45); x.glow("#ff7a1a", 0, 17, 2, 70, .8);
        if (h >= 0) { x.in(1, 15.4, 4); blade(x, h, 0); x.out(); boolean ok = h > .55 && h < .725; Mat c = ok ? lit("#4aff6a") : h > .725 ? lit("#ff3a2a") : m("#4a3a2a");   // термометр на стовпчику
            x.box("dark", 12.6, 13, 9, 3, 18, 3); x.box(m("#2a1c14"), 12.6, 14, 10.6, 1.8, 16, .4); x.box(Kit.hot(h), 12.6, 14, 10.9, 1.6, 16 * cl(h), .4); x.box(lit("#4aff6a").fade(.6), 12.6, 14 + 16 * .55, 11.1, 2.6, 16 * .175, .3); x.box(c, 12.6, 31, 9, 4, 3, 4); if (ok) x.glow("#4aff6a", 12.6, 33, 10, 40, 1); }
        for (int i = 0; i < 5; i++) { x.in(-8 + i * 4, 29, 6).rx(1.57); if (i < done * 5 + .1 - 1e-6 && done * 5 >= i + .9) { x.size(.6); x.box("iron", 0, 0, 2, 2.4, 1.4, 14); x.box("dark", 0, -.2, -7, 1.8, 2, 6); } else x.box(m("#3a2a20"), 0, 0, 0, 1, 1, 2); x.out(); }
        Kit.smoke(x, "#6a625c", 7, 0, 40, -7, 7, 34, .5, 1.1);
        x.out();
    }

    private static void anvil(Prop p, Pix x, float pt, double k) {
        int hits = p.now.n() - 1; double heat = p.a(pt), s = p.age + pt;
        x.in(0, 0, 0).ry(Kit.turn(p)).size(k);
        x.box("log", 0, 0, 0, 14, 5, 14); x.box("#46464c", 0, 5, 0, 12, 3, 9); x.box("#46464c", 0, 8, 0, 7, 4, 6); x.box("anvil", 0, 12, 0, 22, 5, 9); x.box("#46464c", 13, 13, 0, 5, 3, 5);
        if (hits >= 0) { x.in(0, 17.4, 0).ry(1.57); blade(x, .3 + .36 * heat, hits / 3.0); x.out(); double q = cl(s / 7), a = hits > 0 && q < 1 ? -1.5 * Math.sin(q * 1.57) : -1.5 + x.sn(3, .08);   // молот відскакує й чекає
            x.in(0, 18, -14).rx(a + .1); x.box("dark", 0, 0, 7, 1.8, 1.8, 16); x.box("iron", 0, -2.6, 14, 6, 7, 6); x.out();
            for (int i = 0; i < 3; i++) x.box(i < hits ? lit("#ffd84a") : m("#4a3a2a"), -5 + i * 5, 5.4, 6, 3, 2, 1);
            if (s >= 10) x.glow("#ffd84a", 0, 19, 0, 40, .5 + x.sn(6, .3)); }
        x.out();
    }

    private static void trough(Prop p, Pix x, double k) {
        boolean on = p.now.n() > 0;
        x.in(0, 0, 0).ry(Kit.turn(p)).size(k);
        x.box("spruce_planks", 0, 0, 0, 20, 3, 14); for (int e = -1; e <= 1; e += 2) { x.box("spruce_planks", 9 * e, 3, 0, 2.4, 9, 14); x.box("spruce_planks", 0, 3, 6 * e, 20, 9, 2.4); x.box("iron", 9.6 * e, 5, 0, 2, 1.6, 14.6); }
        x.box(lit("#3f7fd8").fade(.8), 0, 9 + x.sn(1.4, .2), 0, 16, .8, 10);
        if (on) { x.in(0, 20 + x.sn(4, 1), 0).ry(1.57).rx(.9); blade(x, .4, 1); x.out(); x.glow("#5ad0ff", 0, 12, 0, 50, .6 + x.sn(5, .3)); for (int i = 0; i < 3; i++) { double q = (x.t * 1.2 + i / 3.0) % 1; x.in(0, 15 - 5 * q, 0); x.box(lit("#8fe0ff").fade(1 - q), 0, 0, 0, 5 - 3 * q, 1, 5 - 3 * q); x.out(); } }
        x.out();
    }

    // ── IV ─────────────────────────────────────────────────────────────────

    /** Загублений горн дихає, як жива істота: боки ходять, паща жевріє в такт. */
    private static void forge(Prop p, Pix x, float pt, double k) {
        double h = p.a(pt), hp = p.b(pt), br = x.sn(2.2, .035 + .03 * h);
        x.in(0, 0, 0).ry(Kit.turn(p)).size(k);
        x.box("black", 0, 0, 0, 36, 5, 28); x.in(0, 5, 0).size(1 + br, 1 - br * .5, 1 + br);
        x.box("polished_blackstone_bricks", 0, 0, 0, 32, 24, 24); x.box("gilded_blackstone", 0, 24, 0, 26, 7, 19); x.box("black", 0, 31, -3, 15, 18, 12); x.box("gilded_blackstone", 0, 47, -3, 18, 3, 15);
        for (int e = -1; e <= 1; e += 2) { x.in(17 * e, 16, 2).rz(-.5 * e); x.box("gilded_blackstone", 4 * e, 0, 0, 10, 6, 7); x.box("bone", 10 * e, 2, 0, 5, 3.4, 3.4); x.out(); x.in(8 * e, 27, 9.6); x.box(lit(h > .25 ? "#ffd23a" : "#7a3a1a"), 0, 0, 0, 5, 2.6 + br * 14, .8); x.out(); }
        x.box(m("#120806"), 0, 3, 12.2, 20, 14, .8); for (int i = 0; i < 5; i++) { x.box("gilded_blackstone", -8 + i * 4, 14.6, 12.8, 2.4, 3.4, 1.2); x.box("gilded_blackstone", -8 + i * 4, 2, 12.8, 2.4, 3, 1.2); }
        if (h > .02) { x.fire(-5, 4, 10, .3 + .7 * h); x.fire(5, 4, 10, .3 + .6 * h); }
        Kit.cracks(x, 28, 20, 12.4, hp);
        x.out();
        Kit.smoke(x, h > .25 ? "#4a3a36" : "#2a2422", (int) (6 + 10 * h), 0, 55, -3, 8, 50, .5, 1.6); for (int i = 0; i < 12 * h; i++) { double q = x.loop(i, .7); x.spark("#ff9a3a", (rnd(i, 1) - .5) * 14, 54 + q * 40, -3 + (rnd(i, 2) - .5) * 12, 2.6 * (1 - q)); }
        for (int i = 0; i < 10; i++) x.box(hp * 10 > i ? lit("#7aff9a") : m("#3a2a24"), (i - 4.5) * 3.2, 1.6, 14.2, 2.6, 2, .6);
        x.out();
        x.glow("#ff6a1a", 0, 14, 0, 110 * h + 30, .5 + br * 4);
    }

    // ── V ──────────────────────────────────────────────────────────────────

    /** Частини броні, які вже загартував удар боса: жар у швах. */
    @Override
    void worn(Prop p, Body b, float pt) {
        if (p.now.kind() != TEMPER || p.now.n() == 0) return;
        int n = p.now.n(); double g = .75 + b.x.sn(3, .25);
        Pix x = b.torso();
        x.box(lit("#ff7a2a").fade(g), 0, 3, 2.9, 1.2, 8, .5); x.box(lit("#ff7a2a").fade(g), 0, 7, 2.9, 7, 1.2, .5); x.box("netherite_block", 0, 5, 3, 3, 3, .8); x.glow("#ff7a2a", 0, 6.5, 4, 26, .5);
        if (n > 1) for (int e = -1; e <= 1; e += 2) { x.box("netherite_block", 6 * e, 10.6, 0, 5.4, 2.6, 5.6); x.box(lit("#ff7a2a").fade(g), 6 * e, 11.4, 0, 5.8, .7, 5.9); }
        if (n > 2) { x.box("netherite_block", 0, -.6, 0, 8.8, 2.4, 5); x.box(lit("#ff7a2a").fade(g), 0, .3, 0, 9, .6, 5.3); }
        x.out();
        if (n > 3) { x = b.head(); x.box("netherite_block", 0, 6.8, 0, 9.4, 2, 9.4); x.box(lit("#ff7a2a").fade(g), 0, 7.4, 0, 9.7, .7, 9.7); for (int e = -1; e <= 1; e += 2) x.box("netherite_block", 5 * e, 8, 0, 1.6, 4, 3); x.glow("#ff9a3a", 0, 9, 0, 40, .4); x.out(); }
    }
}
