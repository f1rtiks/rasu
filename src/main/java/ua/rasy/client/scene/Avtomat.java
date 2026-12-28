package ua.rasy.client.scene;

import static ua.rasy.Look.*;
import static ua.rasy.client.scene.Pix.*;

import java.util.*;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import ua.rasy.client.scene.Props.Prop;
import ua.rasy.folk.craft.CogTrials;

/** Сцени Мідного автомата: ключ на спині, Гвинтик, ящики, млин, дзвони, турель, креслення й прес, вали, Дзиґар, котел із трубами. */
final class Avtomat extends Act {
    private static final String[] PART3 = {"part_heart", "part_bulb", "part_spring", "cog_small", "ingot"};
    private static final String[] TONE = {"#ff6a5a", "#ffcf5a", "#6ac8ff"};
    /** Рух речей, що не істоти. */
    private static final Map<Prop, Moves.State> STATES = new WeakHashMap<>();
    private static Moves.State state(Prop p) { return STATES.computeIfAbsent(p, z -> new Moves.State((int) (Math.abs(p.now.at().x * 7 + p.now.at().z * 13) % 50))); }
    private static final Moves.Pose REST = new Moves.Pose();

    @Override int lasts(int k) { return switch (k) { case REBUILT -> 60; case HOPPED -> 16; case SPRUNG -> 60; case RUNG -> 24; case TOOK -> 30; case ZAPPED -> 14; case KEYED -> 30; case SWEPT -> 66; case BIRD -> 50; case VENTED -> 40; case PATCHED -> 16; case DUG -> 24; default -> 0; }; }

    @Override
    void cue(Prop p) {
        Vec3 at = p.now.at();
        switch (p.now.kind()) {
            case REBUILT -> { Kit.sound(p.at(1), SoundEvents.ITEM_BREAK, 1.6, .6); Kit.sound(p.at(1), SoundEvents.COPPER_BULB_TURN_ON, 1.6, .8); if (p.mine()) { Edge.flash(0xffb45a, .6); Edge.shake(.5); } }
            case HOPPED -> { Props.cut(JACK, at, 1); Kit.sound(at, SoundEvents.SLIME_BLOCK_FALL, 1.4, 1.5); }
            case SPRUNG -> { Props.cut(p.now.n() > 0 ? JACK : CRATE, at, 1); Kit.sound(at, SoundEvents.CHEST_OPEN, 1, 1.4); if (p.now.n() > 0) { Kit.sound(at, SoundEvents.SLIME_BLOCK_PLACE, 1.6, .6); Kit.sound(at, SoundEvents.WITCH_CELEBRATE, .8, 1.9); } }
            case ZAPPED -> { for (Prop o : Props.ALL.values()) if (o.now.kind() == SENTRY && o.now.at().distanceTo(at) < 3) state(o).in[2] = 1; if (Rails.near(at, 16)) Edge.shake(.25); }
            case KEYED -> { Kit.sound(p.at(1), SoundEvents.VAULT_INSERT_ITEM, 2, .6); Edge.shake(.35); Edge.glow(0xffcf5a, .6); }
            case VENTED -> { Edge.shake(.5); Edge.glow(0xe8f4ff, .7); }
            case TOOK -> Kit.sound(at, SoundEvents.ITEM_PICKUP, 1, .7);
            case DUG -> Kit.sound(at, SoundEvents.GRAVEL_BREAK, 1.2, 1.1);
            default -> { }
        }
    }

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
            case PUP -> { if (p.now.n() == 5 && p.life % 5 == 0) Kit.sound(p.at(1), SoundEvents.CHAIN_PLACE, .7, 1.7); else if (p.now.n() > 0 && p.life % 40 == 11) Kit.sound(p.at(1), SoundEvents.NOTE_BLOCK_HAT.value(), .4, 2); }
            case SENTRY -> { double q = p.age / 44.0; if ((p.now.n() & 1) == 0 && q - Math.floor(q) < .03) Kit.sound(p.now.at(), SoundEvents.PISTON_EXTEND, .5, 1.7); if ((p.now.n() & 2) != 0 && p.life % 3 == 0) Kit.sound(p.now.at(), SoundEvents.NOTE_BLOCK_BIT.value(), .7, 1.6); }
            case LEAK -> { if (p.now.n() > 0 && p.life % 12 == 0) Kit.sound(p.now.at(), SoundEvents.FIRE_EXTINGUISH, .6, 1.5); }
            case SHAFT -> { if (p.now.a() > 0 && p.life % 22 == 0) Kit.sound(p.now.at(), SoundEvents.NOTE_BLOCK_HAT.value(), .35, 1.2); }
            case SLEEPER -> { if (p.life % 60 == 20) Kit.sound(p.now.at(), SoundEvents.BLASTFURNACE_FIRE_CRACKLE, .7, .5); }
            default -> { }
        }
    }

    private static void bright(Pix x, int least) { x.light = LightTexture.pack(Math.max(least, LightTexture.block(x.light)), LightTexture.sky(x.light)); }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double s = p.s(pt), k = Math.max(.01, p.shown(pt));
        switch (p.now.kind()) {
            case CRATE -> {
                bright(x, 9);
                x.in(0, p.now.n() == 7 ? -13 * (1 - k) : 0, 0).ry(Kit.turn(p)).size(p.now.n() == 7 ? 1 : k); Rig.of("gear_crate").still(x, new Moves.Pose().r("lid", -.06 - Math.abs(x.sn(2.2, .12)), 0, 0)); x.out();
                x.glow("#ffc85a", 0, 12, 0, 46, .5 * k);
                for (int i = 0; i < 6; i++) { double q = x.loop(i, .5); x.spark("#ffd87a", (rnd(i, 1) - .5) * 14, 12 + q * 22, (rnd(i, 2) - .5) * 14, 2 * (1 - q) * k); }
            }
            case JACK -> {
                Moves.State o = state(p); bright(x, 9);
                if (x.melt == null) { o.clock(x.t); o.feed(8, 0, 0, Rails.near(p.now.at(), 5) ? 1 : 0); }
                x.in(0, -20 * (p.life < 40 && p.now.n() == 2 ? 1 - k : 0), 0).ry(Kit.face(p.now.at())); Rig.of("jackbox").still(x, Moves.of("jackbox", o)); x.out();
                x.glow("#ff7a5a", 0, 14, 0, 50, .4 * k);
            }
            case HOPPED -> {
                double q = cl(s * 20 / p.now.n()), X = p.now.a() * 16 * q, Y = p.now.yaw() * 16 * q + Math.sin(q * 3.14) * 40, Z = p.now.b() * 16 * q;
                Moves.State o = state(p); o.clock(x.t); o.in[0] = 1; bright(x, 9);
                x.in(X, Y, Z).ry(Math.atan2(p.now.a(), p.now.b())).rx(q * 6.283); x.in(0, -6, 0); Rig.of("jackbox").still(x, Moves.of("jackbox", o)); x.out(); x.out();
                for (int i = 0; i < 10; i++) { double a = i * .628, r = 8 + 22 * ez(q); x.spark("#c8b89a", Math.cos(a) * r, 3 + 4 * q, Math.sin(a) * r, 4 * (1 - q)); }
            }
            case SPRUNG -> sprung(p, x, s);
            case TOOK -> took(p, x, s);
            case DUG -> { for (int i = 0; i < 16; i++) { double u = s + rnd(i, 4) * .2, a = rnd(i, 1) * 6.283, r = u * (10 + 22 * rnd(i, 2)), y = u * 46 * (.6 + rnd(i, 3)) - u * u * 70; if (y > -1) { x.in(Math.cos(a) * r, y, Math.sin(a) * r).ry(i + s * 6).rx(s * 7); x.box(m(i % 3 == 0 ? "#8a6a44" : "#5e4630"), 0, 0, 0, 2.4, 2.4, 2.4); x.out(); } } x.box(m("#4a3624"), 0, .1, 0, 16, .8, 14); x.box(m("#4a3624"), 0, .1, 0, 11, 1.4, 18); }
            case MILL -> mill(p, x, pt, k);
            case TOWER -> tower(p, x, k);
            case BELLS -> bell(p, x, k);
            case RUNG -> {
                double q = cl(s / 1.1); String c = p.now.a() > 0 ? "#8a7a7a" : TONE[p.now.n() % 3];
                x.in(0, 14, 0); Kit.ring(x, lit(c).fade(1 - q), 6 + 34 * ez(q), 26, 3, .4); if (p.now.a() == 0) { Kit.ring(x, lit(c).fade(1 - q), 22 * ez(q), 18, 2, 8); x.glow(c, 0, 0, 0, 90, .8 * (1 - q)); }
                x.in((p.now.n() - 1) * 3, 16 + 26 * ez(q), 0).ry(Kit.face(p.now.at())); x.box(lit(c).fade(1 - q), -2, 0, 0, 5, 4, 1.4); x.box(lit(c).fade(1 - q), .2, 2, 0, 1.4, 11, 1.4); x.box(lit(c).fade(1 - q), 2.2, 10, 0, 4, 3, 1.4); x.out(); x.out();
            }
            case SONGBOX -> {
                double open = p.a(pt); boolean play = Kit.cue(RUNG, p.now.at(), 6) != null; bright(x, 9);
                x.in(0, 0, 0).ry(-Math.toRadians(p.now.yaw())).size(k);
                p.look += play ? .02 : 0;
                Rig.of("songbox").still(x, new Moves.Pose().r("drum", p.look * 6, 0, 0).r("door-1", 0, 0, .25 + 1.7 * open).r("door1", 0, 0, -.25 - 1.7 * open));
                for (int i = 0; i < 3; i++) { boolean on = i < p.now.n() || open > .5; x.box(on ? lit("#ffd84a") : m("#3a2a20"), (i - 1) * 4, 3, 6.3, 2.4, 2.4, .8); if (on) x.glow("#ffd84a", (i - 1) * 4, 4, 7, 14, .6 * k); }
                if (open > .05) { x.glow("#8fe8ff", 0, 14, 0, 70, open); x.box(lit("#8fe8ff").fade(.2 * open), 0, 9, 0, 9, 40 * open, 7); }
                x.out();
            }
            case PART -> {
                boolean eaten = p.now.a() > 0; bright(x, 11);
                x.in(0, 9 + x.sn(2, 1.5), 0).ry(x.t).rz(eaten ? x.sn(17, .06) : 0).size(1.3 * k); Rig.of(PART3[Math.min(2, p.now.n())]).still(x, REST); x.out();
                x.glow("#8fe0ff", 0, 12, 0, 60, .7 * k); x.box(lit("#8fe0ff").fade(.14 * k), 0, 0, 0, 9, 90, 9); x.box(lit("#dff8ff").fade(.12 * k), 0, 0, 0, 4, 100, 4); Kit.ring(x, lit("#8fe0ff").fade(.5 * k), 13, 14, 3, .3);
                if (eaten) for (int i = 0; i < 8; i++) { double q = x.loop(i, 1.4); x.spark("#d07a34", (rnd(i, 1) - .5) * 16 * (1 + q), 9 * (1 - q * q), (rnd(i, 2) - .5) * 16 * (1 + q), 1.8); }
            }
            case PRINT -> { bright(x, 13); Kit.before(p, x, pt, 21, 25 + x.sn(1.4, .6), 34).ry(3.6).rx(-.1).size(.4 * k); print(x, p.now.n(), p.life + pt); x.out(); }
            case SENTRY -> sentry(p, x, pt, k);
            case ZAPPED -> {
                double q = cl(s / .6); Vec3 to = new Vec3(p.now.a(), p.now.yaw(), p.now.b()).scale(16);
                Kit.bolt(x, "#ff5a3a", Vec3.ZERO, to, 3.4 * (1 - q), (int) (s * 20), 1 - q); Kit.bolt(x, "#fff0d0", Vec3.ZERO, to, 1.6 * (1 - q), 7 + (int) (s * 20), 1 - q);
                x.glow("#ff6a3a", 0, 0, 0, 70 * (1 - q), 1); x.in(to.x, to.y, to.z); Kit.burst(x, "#ffb05a", 22, 30, q, 0, 3); x.glow("#ff6a3a", 0, 0, 0, 80, 1 - q); x.out();
            }
            case PRESS -> press(p, x, pt, k);
            case GEAR -> socket(p, x, k);
            case SHAFT -> shaft(p, x, pt, k);
            case SLEEPER -> {
                Moves.State o = state(p); bright(x, 9);
                for (Prop q : Props.ALL.values()) if (q.now.kind() == DZYHAR) return;
                if (x.melt == null) { o.clock(x.t); o.move = 0; o.feed(4, 1); }
                x.in(0, 0, 0).ry(-Math.toRadians(p.now.yaw())).size(SCALE_D * k); Rig.of("dzyhar").still(x, Moves.of("dzyhar", o));
                for (int i = 0; i < 3; i++) { boolean on = i < p.now.n(); x.in((i - 1) * 7, 62, 4); x.box(m("#dcaa3e"), 0, -1, 0, 4, 1.4, 4); x.box(on ? lit("#ffd84a") : m("#4a3a30"), 0, .4, 0, 3, 4, 3); if (on) x.glow("#ffd84a", 0, 2, 0, 40, .8 + x.sn(5, .15, i)); x.out(); }
                x.out();
                for (int i = 0; i < 3; i++) { double q = x.loop(i, .25); Kit.label(x, net.minecraft.network.chat.Component.literal("z"), 66 + q * 26 + i * 3, .8 + q * .5, 0xffe0c890); }
            }
            case SWEPT -> swept(p, x, pt);
            case KEYED -> {
                double q = cl(s / 1.4);
                x.in(0, 34, 0); Kit.burst(x, "#ffd84a", 40, 60, q, 0, 4); Kit.ring(x, lit("#ffcf5a").fade(1 - q), 60 * ez(q), 30, 4, 0);
                for (int i = 0; i < 9; i++) { double a = rnd(i, 1) * 6.283, r = 50 * ez(q) * (.4 + rnd(i, 2)); x.in(Math.cos(a) * r, 30 * q - 74 * q * q, Math.sin(a) * r).ry(i).rx(s * 9).size(.3 * (1 - q * .5)); Rig.of("cog_small").still(x, REST); x.out(); }
                x.out();
            }
            case BIRD -> bird(p, x, s);
            case BOILER -> boiler(p, x, pt, k);
            case LEAK -> leak(p, x, pt, k);
            case PATCHED -> { double q = cl(s / .7); x.in(0, 12, 0); Kit.burst(x, "#ffd07a", 20, 26, q, 0, 2.6); x.glow("#ffb05a", 0, 0, 0, 60, 1 - q); x.out(); if (p.now.n() == 0) Kit.ring(x, lit("#7aff9a").fade(1 - q), 30 * ez(q), 20, 3, 2); }
            case VENTED -> {
                double q = cl(s / 1.7);
                for (int j = 0; j < 3; j++) Kit.ring(x, m("#f4f8fc").fade(.7 * (1 - q)), 14 + (130 - 20 * j) * ez(q), 40, 15 * (1 - q * .4), 4 + 12 * j);
                for (int i = 0; i < 46; i++) { double a = rnd(i, 1) * 6.283, r = 12 + 128 * ez(cl(q * 1.3 - rnd(i, 2) * .3)), z = 9 * (1 - q) * (.6 + rnd(i, 3)); x.box(m(i % 3 == 0 ? "#d8e4ec" : "#ffffff").fade(.8 * (1 - q)), Math.cos(a) * r, 4 + 26 * rnd(i, 4) * (.4 + q), Math.sin(a) * r, z, z, z); }
                Kit.smoke(x, "#ffffff", 14, 0, 56, 0, 20, 70, 1.4, 1 - q);
            }
            case REBUILT -> {
                double q = s < 1 ? ez(s / .5) : 1 - ez((s - 1.2) / 1.4);
                for (int i = 0; i < 26; i++) { double a = rnd(i, 1) * 6.283, r = q * (14 + 34 * rnd(i, 2)); x.in(Math.cos(a) * r, 2 + 28 * rnd(i, 3) * (1 - q * .9), Math.sin(a) * r).ry(i + q * 6).rx(q * 5 + i); if (i % 5 < 2) { x.size(.42); Rig.of(i % 5 == 0 ? "cog_small" : "cog_mid").still(x, REST); } else x.box(i % 3 == 0 ? "verd" : "copper", 0, 0, 0, 3 + rnd(i, 4) * 3, 3, 2 + rnd(i, 5) * 3); x.out(); }
                x.glow("#ffb45a", 0, 18, 0, 120, s < 1 ? .3 : 1 - cl((s - 1.2) / 1.6));
            }
            default -> { }
        }
    }

    // ── Гвинтик і Дзиґар ───────────────────────────────────────────────────

    private static final double SCALE_D = .82;
    @Override boolean replaces(Prop p) { return p.now.kind() == PUP || p.now.kind() == DZYHAR; }

    @Override
    void entity(Prop p, LivingEntity m, Pix x, float pt) {
        Prop a = Props.act(m);
        int move = a == null ? 0 : a.now.n();
        double u = a == null ? 0 : a.s(pt), k = Math.max(.05, p.shown(pt));
        Moves.State o = Rig.state(m);
        bright(x, 10);
        x.hurt = m.hurtTime > 0 && m.isAlive();
        x.in(0, 0, 0).ry(Kit.body(m, pt));
        if (p.now.kind() == PUP) {
            int n = p.now.n();
            if (x.melt == null) { double[] to = {n == 0 ? p.now.a() * .6 : 1, n == 2 ? 1 : 0, n == 3 ? 1 : 0, n == 4 ? 1 : 0, n == 5 ? 1 : 0}; o.n = n; o.feed(7, to); }
            x.in(0, 0, 0).size(1.05 * k); Rig.of("cog_pup").draw(m, x, pt, 0, u); x.out();
            x.hurt = false;
            if (x.melt == null) {
                if (n > 0) x.glow("#ffcf5a", 2, 17, 12, 22, .6 * o.in[0]);
                if (n == 0) { x.in(0, 27 + x.sn(3, 1), 0).ry(-x.t * 2); Kit.ring(x, lit("#ffcf5a").fade(.7), 8, 10, 1.6, 0); x.out(); Kit.smoke(x, "#8a8078", 2, 0, 14, 0, 4, 20, .4, .4); }
                if (n == 4) for (int i = 0; i < 6; i++) { double q = x.loop(i, .8); x.spark(i % 2 == 0 ? "#ffe07a" : "#8fe8ff", (rnd(i, 1) - .5) * 22, 12 + q * 24, (rnd(i, 2) - .5) * 22, 2.4 * (1 - q)); }
                if (n == 5) for (int i = 0; i < 12; i++) { double q = x.loop(i, 1.3), r = 24 * (1 - q); x.spark("#ffd84a", Math.cos(i * 2.4 + q * 5) * r, 8 + q * 18, Math.sin(i * 2.4 + q * 5) * r, 2.4 * q); }
            }
            x.out();
            return;
        }
        if (x.melt == null) { o.n = p.now.n(); o.feed(6, 0); }
        x.in(0, 0, 0).size(SCALE_D * k); Rig.of("dzyhar").draw(m, x, pt, move, u); x.out();
        x.hurt = false;
        if (x.melt != null) { x.out(); return; }
        double loose = p.a(pt), stuck = p.b(pt);
        x.glow("#fff0c0", 0, 30, 10, 60, .45 * (1 - loose)); 
        if (stuck > .3) {                                                                               // сюди: золоте коло біля ключа
            x.in(0, 30, -14); x.in(0, 0, 0).rz(x.t * 3); for (int i = 0; i < 12; i++) { double r = i * .5236; x.box(lit("#ffe07a").fade(stuck), Math.cos(r) * 13, Math.sin(r) * 13 - 1, 0, 2.4, 2.4, 1.4); } x.out(); x.glow("#ffd84a", 0, 0, -3, 60, .8 * stuck); x.out();
            x.in(0, 1, -26); Kit.ring(x, lit("#ffe07a").fade(.8 * stuck), 14 + x.sn(6, 1.5), 20, 3, .2); x.out();
        }
        for (int i = 0; i < 3; i++) { boolean on = i < p.now.n(); x.in((i - 1) * 6.4, 58, 0).ry(Kit.face(p.at(pt)) - Kit.body(m, pt)); x.box(on ? lit("#ffcf5a") : m("#3a2e28"), 0, 0, 0, 3.4, 3.4, 1.2); x.out(); }      // скільки ще обертів у пружині
        if (loose > .1) { Kit.smoke(x, "#e8eef2", 12, 0, 34, 0, 18, 46, .8, .8 * loose); for (int i = 0; i < 14; i++) { double q = x.loop(i, 1.1), r = i * 2.4 + q * 2; x.spark(i % 2 == 0 ? "#ffe07a" : "#ff8a3a", Math.cos(r) * (10 + 16 * q), 34 + 12 * q - 50 * q * q, Math.sin(r) * (10 + 16 * q), 3 * (1 - q)); } }
        if (move == CogMoves.HAMMER && u < 1.05) { x.in(0, .6, 52); Kit.ring(x, lit("#ff6a3a").fade(.4 + .5 * u), 42, 26, 4, .1); Kit.ring(x, lit("#ffcf5a").fade(.8), 42 * (1 - cl(u / 1.05)), 18, 4, .3); x.out(); }
        x.out();
        if (m.isAlive() && !x.far) Kit.label(x, m.getDisplayName(), 78, 1.1, 0xffffe0a0);
    }

    /** Стрілка годинника йде по землі довкола Дзиґаря. Перед нею біжить світла смуга, щоб встигнути стрибнути. */
    private static void swept(Prop p, Pix x, float pt) {
        double t = p.age + pt, on = cl(t / 5) * cl((CogTrials.AROUND + 3 - t) / 4), a = -Math.toRadians(p.now.yaw() + CogTrials.sweep(t)), R = 7 * 16;
        bright(x, 13);
        for (int i = 0; i < 12; i++) { double r = i * .5236; x.in(Math.sin(r) * R, .4, Math.cos(r) * R).ry(r); x.box(lit("#fff0c0").fade(.7 * on), 0, 0, 0, i % 3 == 0 ? 5 : 3, .6, i % 3 == 0 ? 14 : 8); x.out(); }
        Kit.ring(x, lit("#ffcf5a").fade(.5 * on), R + 9, 60, 3, .2);
        for (int j = 7; j >= 0; j--) { x.in(0, 0, 0).ry(a + .07 * (j + 1)); x.box(lit("#ffb05a").fade((.32 - .036 * j) * on), 0, 3, 12, 3, 5, 0); for (int i = 0; i < 6; i++) x.box(lit("#ffb05a").fade((.3 - .034 * j) * on), 0, 2.4, 20 + i * 16, 4, 5, 15); x.out(); }
        x.in(0, 0, 0).ry(a - .32); x.box(lit("#fff6d0").fade(.35 * on), 0, .3, 58, 3, .5, 100); x.out();      // тут стрілка буде за мить
        x.in(0, 4, 0).ry(a);
        x.box(m("#322c30"), 0, 0, 48, 5, 5, 76 * on); x.box(m("#322c30"), 0, 0, 74, 15, 5, 18 * on); x.box(m("#322c30"), 0, 0, 86, 10, 5, 12 * on); x.box(m("#dcaa3e"), 0, -.4, 30, 7, 6, 5); x.box(lit("#ffe8b0"), 0, .6, 102, 4, 4, 16 * on); x.glow("#ffcf5a", 0, 3, 104, 50, .8 * on);
        x.out();
        for (int i = 0; i < 10; i++) { double q = x.loop(i, 1.6), r = 40 + 70 * rnd(i, 1); x.spark("#ffd08a", Math.sin(a + q * .5) * r, 3 + q * 10, Math.cos(a + q * .5) * r, 3 * (1 - q) * on); }
    }

    /** Зозуля-бомба: махає крильцями, а тоді каменем униз. Коло показує, куди впаде. */
    private static void bird(Prop p, Pix x, double s) {
        double fly = p.now.n() / 20.0, q = s / fly, X = p.now.a() * 16, Y = p.now.yaw() * 16, Z = p.now.b() * 16;
        if (q < 1) {
            bright(x, 12);
            double up = Math.sin(Math.pow(q, .8) * 3.14) * 44, dive = cl((q - .65) / .35);
            x.in(X, Y + .6, Z); Kit.ring(x, lit("#ff5a3a").fade(.4 + .5 * q), 33, 24, 4, .1); Kit.ring(x, lit("#ffd84a").fade(.8), 33 * (1 - q), 16, 4, .3); x.out();
            x.in(X * q, Y * q + up, Z * q).ry(Math.atan2(X, Z)).rx(-.5 + 1.7 * dive).size(1.1);
            double f = Math.sin(s * 34) * (1 - dive);
            Rig.of("cuckoo_bomb").still(x, new Moves.Pose().r("wing1", 0, .7 * dive, .7 * f).r("wing-1", 0, -.7 * dive, -.7 * f).r("head", .2 * Math.sin(s * 17), 0, 0));
            x.glow("#ff9a3a", 0, 5, -7, 22, .9); x.spark("#ffe07a", rnd((int) (s * 40), 1) * 3 - 1.5, 6 + rnd((int) (s * 40), 2) * 3, -7, 2.4);
            x.out();
            for (int i = 1; i < 7; i++) { double b = Math.max(0, q - .035 * i); x.spark("#c8c0b8", X * b, Y * b + Math.sin(Math.pow(b, .8) * 3.14) * 44 + 4, Z * b, 3.4 - .4 * i); }
            return;
        }
        if (p.life == 0) { p.life = 1; if (Rails.near(p.now.at().add(p.now.a(), p.now.yaw(), p.now.b()), 8)) Edge.shake(.35); }
        double u = cl((s - fly) / .9);
        x.in(X, Y, Z); Kit.burst(x, "#ffb03a", 26, 44, u, 6, 5); Kit.burst(x, "#8fc8e8", 14, 36, u, 8, 3); Kit.ring(x, lit("#ffd08a").fade(1 - u), 36 * ez(u), 22, 5, 1); Kit.smoke(x, "#5a5458", 6, 0, 4, 0, 14, 30, .9, 1 - u); x.glow("#ff9a3a", 0, 8, 0, 130, 1 - u); x.out();
    }

    // ── ключ на спині ──────────────────────────────────────────────────────

    @Override
    void worn(Prop p, Body b, float pt) {
        if (p.now.kind() != WOUND) return;
        double w = p.a(pt), a = net.minecraft.util.Mth.lerp(pt, p.plook, p.look), k = Math.max(.01, p.shown(pt));
        Pix x = b.torso();
        x.in(0, 6.5, -2.4).size(k); Rig.of("windkey").still(x, new Moves.Pose().r("key", 0, 0, a)); x.out();
        x.glow("#ffb45a", 0, 6.5, -8, 26, .35 * w);
        for (int e = -1; e <= 1; e += 2) { x.box("verd", 5.4 * e, 11.4, 0, 6, 1.6, 5.2); if (w < .3) Kit.smoke(x, "#f0f0f0", 5, 6 * e, 12, 0, 3, 14, 1, .7); }
        x.out();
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

    /** Ящик розчинено: звичайний відкидає кришку, зі стрибунця вистрибує блазень на пружині. */
    private static void sprung(Prop p, Pix x, double s) {
        double q = cl(s / .5), out = cl((3 - s) / .6); bright(x, 10);
        x.in(0, -14 * (1 - ez(out)), 0).ry(p.now.n() > 0 ? Kit.face(p.now.at()) : Kit.turn(p));
        if (p.now.n() > 0) { Moves.State o = state(p); o.clock(x.t); o.s = s; o.in[1] = ez(q * 1.6); Rig.of("jackbox").still(x, Moves.of("jackbox", o)); }
        else Rig.of("gear_crate").still(x, new Moves.Pose().r("lid", -1.9 * ez(q) - .25 * Math.sin(s * 12) * Math.exp(-s * 3), 0, 0));
        x.out();
        x.glow("#ffd86a", 0, 14, 0, 90, .9 * cl(1.6 - s));
        for (int i = 0; i < 24; i++) { double a = rnd(i, 1) * 6.283, r = s * (8 + 20 * rnd(i, 2)), y = 14 + s * 60 * rnd(i, 3) - s * s * 40; if (y > 0 && s < 2) { x.in(Math.cos(a) * r, y, Math.sin(a) * r).ry(s * 5 + i).rx(s * 4); x.box(lit(new String[]{"#ffd84a", "#ff6a5a", "#6ac8ff", "#7aff9a"}[i % 4]).fade(cl(2 - s)), 0, 0, 0, 2.2, .6, 1.4); x.out(); } }
    }

    /** Здобич летить до гравця дугою і спалахує, коли долетіла. */
    private static void took(Prop p, Pix x, double s) {
        double q = ez(cl(s / .9)), X = p.now.a() * 16 * q, Y = p.now.yaw() * 16 * q + Math.sin(q * 3.14) * 22, Z = p.now.b() * 16 * q, u = cl((s - .9) / .6); int n = Math.min(4, p.now.n());
        bright(x, 13);
        x.in(X, Y, Z);
        if (u <= 0) { x.in(0, 0, 0).ry(s * 7).rx(s * 3).size(n == 3 ? .8 : n == 4 ? 1.2 : .9); Rig.of(PART3[n]).still(x, REST); x.out(); x.glow(n > 2 ? "#ffcf5a" : "#8fe8ff", 0, 0, 0, 50, .8); }
        else { Kit.burst(x, n > 2 ? "#ffd84a" : "#8fe8ff", 22, 24, u, 0, 2.6); x.glow("#ffffff", 0, 0, 0, 60, 1 - u); }
        x.out();
        for (int i = 1; i < 9 && u <= 0; i++) { double b = Math.max(0, q - .05 * i); x.spark(n > 2 ? "#ffe07a" : "#c8f4ff", p.now.a() * 16 * b, p.now.yaw() * 16 * b + Math.sin(b * 3.14) * 22, p.now.b() * 16 * b, 3 - .3 * i); }
    }

    /** Мідна вежа: виростає із землі, стрілки годинника біжать, шестерні крутяться, а вогник угорі видно здалеку. */
    private static void tower(Prop p, Pix x, double k) {
        bright(x, 9);
        double t = x.t * (1 + .3 * p.now.n());
        x.in(0, -150 * (1 - k), 0).ry(p.now.n() * 1.9 + .4);
        Rig.of("tower").still(x, new Moves.Pose().r("gear", 0, 0, t * .7).r("gear2", 0, 0, -t * .7).r("hand", 0, 0, -t * 1.1).r("hand2", 0, 0, -t * .1).r("vane", 0, Math.sin(t * .4) * 1.2, 0));
        x.glow("#ffc85a", 0, 143, 0, 150 + x.sn(3, 16), .75 * k);
        x.out();
        if (k > .9) Kit.smoke(x, "#e8e4dc", 8, 6, 158, 0, 7, 40, 1.4, .7);
    }

    private static void mill(Prop p, Pix x, float pt, double k) {
        double a = net.minecraft.util.Mth.lerp(pt, p.plook, p.look), q = p.a(pt), jam = p.b(pt), spin = Math.abs(p.look - p.plook) > .02 ? 1 : 0, shake = jam > .3 ? x.sn(44, .02) * jam : spin * x.sn(38, .006); bright(x, 9);
        x.in(0, 0, 0).ry(Kit.turn(p)).rz(shake).size(k);
        Moves.Pose w = new Moves.Pose().r("wheel", 0, 0, a).r("stone", 0, a, 0).r("grip", 0, 0, -a).s("ore", 1 - .9 * q, 1 - .85 * q, 1 - .9 * q).r("hopper", 0, 0, spin * x.sn(30, .03));
        CogMoves.spin(w, "side", -a * 1.4); CogMoves.spin(w, "side2", a * 1.8);
        Rig.of("mill").still(x, w);
        for (int i = 0; i < (int) (q * 6 + .2); i++) { x.in((i % 3 - 1) * 5.4, .2 + i / 3 * 3, 17).ry(.1 * (i % 2)); Rig.of("ingot").still(x, REST); x.out(); }
        if (spin > 0) for (int i = 0; i < 16; i++) { double u = x.loop(i, 2); x.spark(i % 4 == 0 ? "#f0a060" : "#e8dcc0", Math.cos(i * 1.3) * (7 + 8 * u), 12 - 9 * u, Math.sin(i * 1.3) * (7 + 8 * u), 2.4 * (1 - u * .5)); }
        if (jam > .3) { x.glow("#ff5a3a", 0, 13, 0, 60, .6 * jam); for (int i = 0; i < 6; i++) { double u = x.loop(i, 2.2); x.spark("#ffb05a", (rnd(i, 1) - .5) * 14 * (1 + u), 14 + 12 * u - 20 * u * u, 8 + 8 * u, 2 * (1 - u)); } x.in(6, 12.5, 6).ry(.4); x.box("#6a6460", 0, 0, 0, 5, 3.4, 4); x.out(); }
        x.out();
        x.in(0, 34, 0).ry(Kit.face(p.now.at())); for (int i = 0; i < 12; i++) x.box(q * 12 > i + .4 ? lit(jam > .3 ? "#ff6a3a" : "#ffb45a") : m("#4a3a2a"), (i - 5.5) * 2.4, 0, 0, 1.7, 2.6, 1); x.out();
    }

    // ── II ─────────────────────────────────────────────────────────────────

    private static void bell(Prop p, Pix x, double k) {
        Prop c = Kit.cue(RUNG, p.now.at(), .8);
        double s = c == null ? 9 : c.s(0) + (x.t * 20 % 1) / 20, swing = Math.sin(s * 15) * .45 * Math.exp(-s * 3), hit = Moves.key(s, 0, 1, .12, .9, .4, 0); bright(x, 9);
        x.in(0, 0, 0).ry(-Math.toRadians(p.now.yaw())).size(k);
        Rig.of("chime" + p.now.n() % 3).still(x, new Moves.Pose().r("bell", swing + x.sn(1.3, .02, p.now.n()), 0, 0).r("clap", -swing * 1.8, 0, 0).r("hammer", .75 * hit - .05 * x.sn(1.7, 1), 0, 0));
        x.out();
        x.glow(TONE[p.now.n() % 3], 0, 17, 0, 34 + 40 * hit, (.25 + .7 * hit) * k);
    }

    /** Турель: сектор, який вона бачить, світиться на землі. Зелене кільце за спиною показує, звідки підходити. */
    private static void sentry(Prop p, Pix x, float pt, double k) {
        Moves.State o = state(p); boolean dead = (p.now.n() & 1) != 0, seen = (p.now.n() & 2) != 0;
        double yaw = Math.toRadians(p.now.yaw() + CogTrials.turn(p.age + pt)); bright(x, 10);
        if (seen && !dead && x.melt == null) p.age--;                                                    // дивиться на здобич і не повертається
        if (dead) { if (p.look == 0) p.look = p.life + pt; o.s = (p.life + pt - p.look) / 20; }
        if (x.melt == null) { o.clock(x.t); o.yaw = -yaw; o.feed(9, seen ? 1 : 0, dead ? 1 : 0, 0); }
        x.in(0, 0, 0).size(k); Rig.of("sentry").still(x, Moves.of("sentry", o)); x.out();
        if (dead) { Kit.smoke(x, "#4a4448", 8, 0, 20, 0, 8, 40, .7, .8); for (int i = 0; i < 8; i++) { double q = x.loop(i, 1.7); x.spark("#ffd08a", (rnd(i, 1) - .5) * 14 * (1 + q), 22 + 16 * q - 40 * q * q, (rnd(i, 2) - .5) * 14 * (1 + q), 2.2 * (1 - q)); } return; }
        String c = seen ? "#ff3a2a" : "#ffb05a"; double R = 12 * 16;
        for (int i = -6; i <= 6; i++) for (int j = 0; j < 7; j++) {                                      // промінь лягає на землю
            double a = -yaw + i * .092, d = 26 + j * 24; if (d > R) continue;
            double y = Kit.ground(p.now.at(), Math.sin(a) * d, Math.cos(a) * d); if (Double.isNaN(y)) continue;
            x.in(Math.sin(a) * d, y + .4, Math.cos(a) * d).ry(a); x.box(lit(c).fade((Math.abs(i) == 6 ? .55 : .16) * (1 - j * .09) * k), 0, 0, 0, Math.abs(i) == 6 ? 2 : d * .08, .4, 23); x.out();
        }
        x.in(0, 23, 0).ry(-yaw); x.glow(c, 0, 0, 12, seen ? 80 : 46, .9 * k); x.in(0, 0, 10); x.box(lit(c).fade(.18 * k), 0, -1, 30, 3, 3, 60); x.out();
        x.glow("#7aff9a", 0, 0, -14, 34, (.4 + x.sn(4, .2)) * k); x.out();
        x.in(0, .5, 0).ry(-yaw); x.in(0, 0, -22); Kit.ring(x, lit("#7aff9a").fade((.5 + x.sn(4, .2)) * k), 8, 12, 2.4, 0); x.out(); x.out();
    }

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
            if (i < found) { x.size(1.1); Rig.of(PART3[i]).still(x, REST); } else { x.size(1, 1, .1); part(x, i, lit("#a8d0ff").fade(.35 + .15 * Math.sin(age * .1 + i))); }
            x.out();
            if (i < found) x.box(lit("#7aff9a"), (i - 1) * 14, -10, .8, 6, 1, .4);
        }
        x.glow("#5a9aff", 0, 0, -4, 60, .35);
    }

    /** Прес із кружалом: стрілка бігає, під молотом із кожним влучанням виростає новий автомат. */
    private static void press(Prop p, Pix x, float pt, double k) {
        double q = p.a(pt), at = (p.age + pt) % p.now.n() / p.now.n(), hit = cl(1 - (p.age + pt) / 9), grown = q * 6; bright(x, 9);
        x.in(0, 0, 0).ry(Kit.turn(p)).size(k);
        double fall = Moves.key(1 - hit, 0, 1, .15, .96, 1, 0) * (p.age < 9 ? 1 : 0), step = CogMoves.tick(x.t * 1.4);
        Moves.Pose w = new Moves.Pose().t("ram", 0, 4 - (12 + 6 * (1 - q)) * fall + x.sn(2.2, .4), 0); CogMoves.spin(w, "gear1", -step * .5 - fall * 2); CogMoves.spin(w, "gear-1", step * .5 + fall * 2);
        Rig.of("press").still(x, w);
        Moves.Pose b = new Moves.Pose(); String[] order = {"legs", "chest", "arm_r", "arm_l", "head", "key"};
        for (int i = 0; i < 6; i++) { double g = cl(grown - i); if (g < .02) b.hide(order[i]); else { double e = Math.max(.05, ez(g)) + .18 * Math.sin(g * 3.14); b.s(order[i], e, e, e); } }
        if (grown > 1) b.r("chest", 0, x.sn(2, .05), 0).r("head", 0, x.sn(1.1, .4), 0).r("arm_r", -.2 - fall * .5, 0, -.05 - .4 * fall).r("arm_l", -.2 - fall * .5, 0, .05 + .4 * fall).r("key", 0, 0, step * .8);
        x.in(0, 6, 0).size(.74, .74 * (1 - .22 * fall), .74); if (grown > .02) Rig.of("newbody").still(x, b); x.out();
        x.in(0, 56, 8); Kit.dial(x, 11, p.now.b(), p.now.yaw() / 100, at, "#ffffff"); boolean ok = at >= p.now.b() && at <= p.now.yaw() / 100; if (ok) x.glow("#4aff6a", 0, 0, 3, 50, .7); x.out();
        if (hit > 0 && q > .05) { Kit.burst(x, "#ffd84a", 26, 40, 1 - hit, 18, 3); x.glow("#ff9a3a", 0, 14, 6, 80, hit); }
        for (int e = -1; e <= 1; e += 2) Kit.smoke(x, "#e8eef2", 3, 14 * e, 46, 0, 3, 24, .6, .4 + .6 * hit);
        x.out();
    }

    // ── III ────────────────────────────────────────────────────────────────

    /** Стояк дістає до землі, хоч як вона лежить. */
    private static void foot(Pix x) { x.box("#6a4a34", 0, -60, -4, 4, 61, 3); }

    /** Гніздо на валу. Мала шестерня подвоює, рівна нічого не міняє, велика ділить навпіл. */
    private static void socket(Prop p, Pix x, double k) {
        int g = p.now.n(); boolean ok = p.now.a() > 0; bright(x, 9);
        if (p.now.n() != (int) p.turn - 1) { p.turn = g + 1; p.look = x.t; }                               // нова шестерня стає з підскоком
        double in = cl((x.t - p.look) * 3.4), pop = g == 0 ? 1 : ez(in) + .3 * Math.sin(in * 3.14);
        x.in(0, 0, 0).size(k); foot(x);
        x.in(0, 0, 0).ry(Kit.flip(p));
        Rig.of("shaft_post").still(x, REST); x.box("#8e929c", 0, 12.6, 1, 2.8, 2.8, 9);
        if (g == 0) { x.box(lit("#ffd86a").fade(.4 + x.sn(3, .25)), 0, 9.6, 3, 9, 9, .6); x.box("#322c30", 0, 10.6, 3.2, 7, 7, .6); }
        else { double sp = g == 1 ? .8 : g == 2 ? 1.6 : 3.2, a = (ok ? x.t * sp * 1.4 : CogMoves.tick(x.t * sp) * .4) * (p.now.at().x % 4 < 2 ? 1 : -1); x.in(0, 14, 4).size(Math.max(.05, pop)); Rig.of(g == 1 ? "cog_big" : g == 2 ? "cog_mid" : "cog_small").still(x, new Moves.Pose().r("g", 0, 0, a)); x.out(); }
        x.out();
        if (ok) { x.glow("#7aff9a", 0, 14, 4, 44, .5); for (int i = 0; i < 4; i++) { double q = x.loop(i, 1.2); x.spark("#a8ffb8", (rnd(i, 1) - .5) * 18, 14 + q * 16, 5, 2 * (1 - q)); } }
        x.out();
    }

    /** Циферблат над кінцем валу: зелена зона там, де треба, стрілка там, де є. */
    private static void shaft(Prop p, Pix x, float pt, double k) {
        int now = p.now.n() >> 16, want = p.now.n() & 255; boolean ok = p.now.a() > 0; bright(x, 10);
        x.in(0, 0, 0).size(k);
        x.in(0, -16, 0); foot(x); Rig.of("shaft_post").still(x, REST); x.out();
        double turn = ok ? x.t * 5 : CogMoves.tick(x.t) * .4;
        x.in(-26, -2, 1).rx(turn); x.box("#8e929c", 0, -1.4, 0, 96, 2.8, 2.8); for (int i = 0; i < 5; i++) x.box("#dcaa3e", -40 + i * 20, -2, 0, 3, 4, 4); x.out();
        x.in(0, 8, 0).ry(Kit.flip(p));
        double to = now == 0 ? 0 : now / 14.0;
        p.look += (to - p.look) * .06;
        x.box("#7a4a2a", 0, -12, -1, 24, 24, 2); x.box("#dcaa3e", 0, -13, -1, 26, 1.6, 2.6); x.box("#dcaa3e", 0, 11.6, -1, 26, 1.6, 2.6);
        Kit.dial(x, 10, want / 14.0 - .035, want / 14.0 + .035, p.look + (now == 0 ? 0 : x.sn(23, ok ? .002 : .008)), ok ? "#4aff6a" : "#ff5a3a");
        x.out();
        Kit.label(x, net.minecraft.network.chat.Component.literal((now == 0 ? "?" : "" + (1 << now)) + " / " + (1 << want)), 29, .9, ok ? 0x7aff9a : 0xffe0a0);
        if (ok) { x.glow("#4aff6a", 0, 8, 3, 60, .6); for (int i = 0; i < 7; i++) { double q = (x.t * 1.3 + i / 7.0) % 1; x.box(lit("#8fffa8").fade(Math.sin(q * 3.14)), 14 + 60 * q, -1 + Math.sin(q * 3.14) * 10, 0, 4, 2, 2); } }      // сила біжить до Дзиґаря
        x.out();
    }

    // ── IV ─────────────────────────────────────────────────────────────────

    private static void boiler(Prop p, Pix x, float pt, double k) {
        double h = p.a(pt), hp = p.b(pt), j = h > .75 ? x.sn(40, .3) : 0, puff = .5 + .5 * x.sn(3 + 5 * h, 1); Prop vent = Kit.cue(VENTED, p.now.at(), 2), fed = Kit.cue(STOKE, p.now.at(), 2); bright(x, 9);
        double v = vent == null ? 0 : Moves.key(vent.s(pt), 0, 0, .15, 1, 1, 1, 1.8, 0), f = fed == null ? 0 : Moves.key(fed.s(pt), 0, 1, .7, 1, 1.1, 0);
        x.in(j, 0, 0).ry(Kit.turn(p)).size(k);
        double sw = .012 * puff * (1 + 2 * h) - .05 * v;
        Rig.of("steamheart").still(x, new Moves.Pose().s("tank", 1 + sw, 1 - sw * .6, 1 + sw).r("wheel", 0, 9 * v + x.sn(.7, .1), 0).t("valve", 0, 3 * v, 0).r("hatch", 0, -1.9 * f, 0).s("pipe", 1 + .1 * puff * h, 1 - .05 * puff * h, 1 + .1 * puff * h).r("tank", 0, 0, x.sn(27, .012) * cl(h * 3 - 2)));
        x.fire(0, 2, 12, .3 + .7 * h);
        if (h > .55) for (int e = 0; e < 2; e++) { x.in(0, 10, 0).ry(e * .785); x.box(lit("#ff4a1a").fade((h - .5) * .5), 0, .2, 0, 22.6, 9, 22.6); x.out(); }
        x.in(0, 25, 12.6); Kit.dial(x, 6, .3, .9, .06 + h * .88, h < .25 ? "#ff3a2a" : "#ffffff"); x.out();
        if (hp < .98) { x.in(0, 10, 0); Kit.cracks(x, 18, 18, 11.6, hp); x.in(0, 0, 0).ry(1.57); Kit.cracks(x, 18, 18, 11.6, hp); x.out(); x.out(); }
        if (h > .1) Kit.smoke(x, "#f4f6f8", (int) (4 + 14 * h), 7, 54, -5, 5, 40, .9, 1.1);
        if (h * 100 > 35) { x.glow("#c8f0ff", -5, 48, 2, 24, .4 + .3 * puff); }                               // клапан світиться, коли пари досить
        x.out();
        x.in(0, 66, 0).ry(Kit.face(p.now.at())); for (int i = 0; i < 10; i++) x.box(hp * 10 > i ? lit("#7aff9a") : m("#3a2a24"), (i - 4.5) * 2.6, 0, 0, 2, 2.4, 1); x.out();
        x.glow("#ff8a2a", 0, 8, 10, 70 * h + 20, .4 + h * .5);
    }

    /** Труба від котла: ціла дрижить, лусла сичить парою і світить червоним. */
    private static void leak(Prop p, Pix x, float pt, double k) {
        int n = p.now.n(); double dx = p.now.a() * 16, dy = p.now.yaw() * 16, dz = p.now.b() * 16, far = Math.hypot(dx, dz), a = Math.atan2(dx, dz); Prop hit = Kit.cue(PATCHED, p.now.at(), 1); bright(x, 9);
        double j = n > 0 ? x.sn(41, .03) : 0, knock = hit == null ? 0 : Math.exp(-hit.s(pt) * 6);
        x.in(0, 0, 0).ry(a).rz(j).size(k);
        Rig.of("leakpipe").still(x, new Moves.Pose().r("wheel", 0, 0, 3 - n + knock * 2).t("cap", 0, n > 0 ? 1.4 + Math.abs(x.sn(29, 1.2)) : 0, 0).r("cap", 0, 0, n > 0 ? .12 + x.sn(29, .06) : 0).s("root", 1 + .1 * knock, 1 - .12 * knock, 1 + .1 * knock));
        x.in(0, 4, far / 2).rx(-Math.atan2(dy, far)); x.box("#b4642f", 0, 0, 0, 4, 4, far - 12); for (int i = 0; i < 3; i++) x.box("#dcaa3e", 0, -.6, (i - 1) * far * .28, 5.4, 5.4, 2); x.out();
        if (n > 0) {
            Kit.smoke(x, "#ffffff", 12, 0, 20, 0, 9, 46, 1.6, 1.2); x.glow("#ff4a2a", 0, 12, 0, 70, .6 + x.sn(9, .3));
            for (int i = 0; i < 14; i++) { double q = x.loop(i, 1.8), b = rnd(i, 1) * 6.283; x.box(m("#ffffff").fade(.7 * (1 - q)), Math.cos(b) * q * 26, 18 + q * 10, Math.sin(b) * q * 26, 3 + 3 * q, 3 + 3 * q, 3 + 3 * q); }
        }
        x.out();
        if (n > 0) { x.in(0, 44 + x.sn(5, 1.5), 0).ry(Kit.face(p.now.at())); for (int i = 0; i < 3; i++) x.box(i < n ? lit("#ff5a3a") : m("#3a2a24"), (i - 1) * 5, 0, 0, 3.6, 3.6, 1.2); x.box(lit("#ffcf5a"), 0, 7, 0, 2.4, 8, 1.4); x.box(lit("#ffcf5a"), 0, 14, 0, 9, 4, 2); x.out(); }
    }
}
