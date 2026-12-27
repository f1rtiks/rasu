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

/** Сцени Домовика: двері зі стукотом, речі на ніжках, гості, піч, маленька хата зі стінами. */
final class Domovyk extends Act {
    private static final Kit.Look2 FRIEND = new Kit.Look2("#d8a888", "#6a4a34", "#4a3a2c", "#5a3a24", "#2a6a4a"), STRANGER = new Kit.Look2("#0c0a12", "#0c0a12", "#0c0a12", "#0c0a12", "#ff3a3a");

    /** Сила удару в двері просто зараз. */
    private static double knock(int who, int t) {
        if (who == 1) { t %= 56; return t < 6 ? 1 - t / 6.0 : t >= 20 && t < 26 ? 1 - (t - 20) / 6.0 : 0; }
        if (who == 2) { t %= 40; return t < 24 ? 1 - t % 4 / 4.0 : 0; }
        return 0;
    }
    private static boolean hits(int who, int t) { return who == 1 ? t % 56 == 0 || t % 56 == 20 : who == 2 && t % 40 < 24 && t % 4 == 0; }

    @Override
    void tick(Prop p) {
        switch (p.now.kind()) {
            case DOOR -> {
                int who = p.now.n() & 15;
                if (who != p.turn) { p.turn = who; p.life = 40; }                  // новий гість: стук спочатку
                if (hits(who, p.life - 40)) { Kit.sound(p.now.at(), SoundEvents.WOOD_HIT, 2.6, who == 1 ? .6 : .9); Kit.sound(p.now.at(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, who == 1 ? .25 : .5, who == 1 ? .7 : 1.1); if (who == 2) Edge.shake(.14); }
                if (who == 2) { Edge.glow(0x3a0008, .5); if (p.life % 34 == 17) Kit.sound(p.now.at(), SoundEvents.CAT_HISS, .7, .9); }
            }
            case STOVE -> { if (p.life % 30 == 0) Kit.sound(p.now.at(), SoundEvents.CAMPFIRE_CRACKLE, 1.4, .8); if (Rails.near(p.now.at(), 24)) Edge.gauge(p.now.a(), p.now.a() < .25 ? 0xff4a2a : 0xffa03a); }
            case HUT -> Edge.gauge((p.now.a() - .25) / .75, p.now.b() > 0 ? 0xff4a2a : 0xd8a86a);
            case THING -> { if (p.life % 18 == 0 && p.entity() != null && !p.mine() && p.entity().getDeltaMovement().horizontalDistanceSqr() > .002) Kit.sound(p.at(1), SoundEvents.CHICKEN_STEP, .7, 1.6); }
            default -> { }
        }
    }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double k = Math.max(.01, p.shown(pt));
        switch (p.now.kind()) {
            case DOOR -> door(p, x, pt, k);
            case THING -> { if (p.entity() instanceof net.minecraft.world.entity.player.Player) { Kit.before(p, x, pt, -13, 18 + x.sn(3, .8), 26).ry(2.8).size(.34 * k); thing(x, p.now.n()); x.out(); } }
            case PLACE -> place(p, x, pt, k);
            case GUEST -> guest(p, x, pt, k);
            case STOVE -> stove(p, x, pt, k);
            case HUT -> hut(p, x, pt, k);
            default -> { }
        }
    }

    // ── I ──────────────────────────────────────────────────────────────────

    /** Окремий поріг із дверима: під ними смужка світла й тінь ніг, у друга дві, у чужого забагато. */
    private static void door(Prop p, Pix x, float pt, double k) {
        int who = p.now.n() & 15, have = p.now.n() >> 4; double open = ez(p.a(pt)), hit = knock(who, p.life - 40), bow = hit * (who == 2 ? 2.6 : 1.3);
        x.in(0, 0, 0).ry(-Math.toRadians(p.now.yaw())).size(k);
        x.box("brick", 0, 0, 1, 30, 2, 18); for (int e = -1; e <= 1; e += 2) { x.box("log", 11 * e, 2, -2, 5, 38, 6); x.box("plank", 17 * e, 2, -2, 8, 36, 4); }
        x.box("log", 0, 37, -2, 42, 5, 6); x.in(0, 42, -2); for (int i = 0; i < 4; i++) x.box("hay", 0, i * 2.4, 0, 46 - i * 10, 2.6, 18 - i * 2); x.out();
        x.box(m("#06070f"), 0, 2, -4.6, 18, 35, .6);
        if (open > .05) { x.in(0, 2, -4 + 6 * open).size(.95); Kit.man(x, FRIEND, x.t * 6, open < .9 ? .4 : 0, 0, 0, 0); x.out(); x.glow("#ffd89a", 0, 20, -3, 70, open); }
        x.in(-8.4, 2, -1.4 + bow).ry(-1.9 * open); x.box("dark", 8.4, 0, 0, 16.8, 34.6, 2.4); x.box("iron", 8.4, 6, .3, 15, 1.6, 2.6); x.box("iron", 8.4, 27, .3, 15, 1.6, 2.6); x.box("gold", 14.6, 15, 1.4, 1.8, 1.8, 2); x.box(m("#2a1a10"), 8.4, 20, .2, 6, 5, 2.4); if (who == 2 && open < .1) x.box(lit("#ff3a3a"), 8.4 + x.sn(2.6, 1.6), 21.6, 1.6, 2, 1.8, .4); x.out();
        x.box(lit(who == 2 ? "#b0c0ff" : "#ffe9a8").fade(.9), 0, 1.6, 1.2, 17, 1, .4);
        int legs = who == 1 ? 2 : who == 2 ? 6 : 0; for (int i = 0; i < legs; i++) x.box(m("#0a0a10"), who == 1 ? -3 + i * 6 : -7.5 + i * 3 + x.sn(9, .7, i), 1.5, 1.5, 2.2, 1.2, .5);
        for (int i = 0; i < 5; i++) { boolean on = i < have; x.box("dark", -12 + i * 6, 33, 2, .8, 4, .8); x.box(on ? lit("#ffd84a") : m("#3a3430"), -12 + i * 6, 29.6, 2, 3, 3.6, 3); if (on) x.glow("#ffc85a", -12 + i * 6, 31, 3, 20, .6); }
        if (hit > 0) for (int i = 0; i < 8; i++) x.spark("#c8b090", (rnd(i, 1) - .5) * 18, 34 - (1 - hit) * 14 * rnd(i, 2), 2, 1.6);
        x.out();
    }

    // ── II ─────────────────────────────────────────────────────────────────

    /** Годинник, свічка, книга, дзвоник, глечик. */
    static void thing(Pix x, int n) {
        switch (n % 5) {
            case 0 -> { x.box("dark", 0, 0, 0, 12, 13, 5); x.box("dark", 0, 13, 0, 8, 2.6, 4); x.in(0, 7, 2.8); x.box("bone", 0, -4.4, 0, 8.8, 8.8, .6); Kit.hand(x, x.t * .5, 3.4, "#2a1a10", .5); Kit.hand(x, x.t * .04 + .3, 2, "#2a1a10", .5); x.out(); }
            case 1 -> { x.box("gold", 0, 0, 0, 9, 1.6, 9); x.box("bone", 0, 1.6, 0, 4, 10, 4); x.box("bone", 1.8, 4, 1.8, 1.4, 4, 1.4); x.box(lit("#ffb43a"), 0, 12, 0, 2, 4 + x.sn(9, .5), 2); x.glow("#ffb43a", 0, 14, 0, 40, .8); }
            case 2 -> { for (int e = -1; e <= 1; e += 2) { x.in(0, 1, 0).rz(e * .3 + x.sn(3, .06, e)); x.box("red", 4.6 * e, 0, 0, 9, 1.4, 12); x.box("bone", 4.4 * e, 1.2, 0, 8, 1.6, 11); x.out(); } x.box(m("#5a4a3a"), -4, 3.6, 0, 5, .2, 7); }
            case 3 -> { x.in(0, 12, 0).rz(x.sn(6, .22)); x.box("gold", 0, -9, 0, 8, 7, 8); x.box("gold", 0, -11, 0, 11, 2.4, 11); x.box("gold", 0, -2, 0, 3, 2.4, 3); x.box("iron", x.sn(6, 1.5), -13, 0, 2.4, 3, 2.4); x.out(); }
            default -> { x.box("terracotta", 0, 0, 0, 8, 2, 8); x.box("terracotta", 0, 2, 0, 11, 7, 11); x.box("terracotta", 0, 9, 0, 6, 3, 6); x.box("terracotta", 0, 12, 0, 8, 1.4, 8); x.box(m("#2f62aa"), 0, 5, 0, 11.4, 1.6, 11.4); x.box("terracotta", 7, 4, 0, 1.8, 6, 1.8); }
        }
    }

    @Override boolean replaces(Prop p) { return p.now.kind() == THING && !(p.entity() instanceof net.minecraft.world.entity.player.Player); }

    /** Річ тікає на двох тонких ніжках і озирається. */
    @Override
    void entity(Prop p, LivingEntity m, Pix x, float pt) {
        double run = Math.min(1, m.walkAnimation.speed(pt) * 1.5), f = x.t * 16, hop = Math.abs(Math.sin(f)) * 3 * run;
        x.in(0, 0, 0).ry(Kit.body(m, pt)).size(Math.max(.01, p.shown(pt)));
        for (int e = -1; e <= 1; e += 2) { x.in(2.6 * e, 6 + hop, 0).rx(Math.sin(f) * run * e); x.box(m("#2a2018"), 0, -6, 0, 1.3, 6.4, 1.3); x.box("red", 0, -6.4, 1, 2.4, 1.4, 4); x.out(); }
        x.in(0, 6 + hop, 0).rx(.12 * run).rz(x.sn(16, .08 * run)); thing(x, p.now.n());
        for (int e = -1; e <= 1; e += 2) { boolean blink = x.t % 3 < .12; x.box(lit("#ffffff"), 2.4 * e, p.now.n() == 2 ? 3.4 : 8.4, p.now.n() == 2 ? 5.8 : 4.6, 2.6, blink ? .5 : 2.8, 1); x.box(m("#101010"), 2.4 * e + x.sn(1.3, .5), p.now.n() == 2 ? 4.2 : 9.2, p.now.n() == 2 ? 6.2 : 5, 1.2, blink ? .2 : 1.4, .6); }
        x.out(); x.out();
        if (run > .3) for (int i = 0; i < 5; i++) { double q = x.loop(i, 1.6); x.spark("#d8c8b0", (rnd(i, 1) - .5) * 10, 1 + q * 4, (rnd(i, 2) - .5) * 10, 3 * (1 - q)); }
    }

    /** Місця речей: стіна, піч, полиця, поріг, стіл. */
    private static void place(Prop p, Pix x, float pt, double k) {
        int n = p.now.n(); double on = p.a(pt);
        x.in(0, 0, 0).ry(Kit.turn(p)).size(k);
        double[] at = new double[]{0, 0, 0};
        switch (n) {
            case 0 -> { x.box("plank", 0, 0, -5, 30, 34, 4); x.box("log", -15, 0, -5, 4, 36, 5); x.box("log", 15, 0, -5, 4, 36, 5); x.box("iron", 0, 24, -2, 1.6, 1.6, 3); at = new double[]{0, 13, -.6}; }
            case 1 -> { x.box("brick", 0, 0, 0, 24, 18, 18); x.box("brick", -5, 18, -4, 9, 18, 9); x.box(m("#140c08"), 3, 2, 9.2, 11, 9, .6); x.fire(3, 2, 7, .6); at = new double[]{7, 18, 2}; }
            case 2 -> { x.box("dark", 0, 0, -4, 28, 34, 3); for (int i = 0; i < 3; i++) { x.box("plank", 0, i * 13 + 2, 1, 26, 1.8, 9); if (i != 1) for (int j = 0; j < 6; j++) x.box(new String[]{"red", "blue_wool", "green_wool", "yellow_wool"}[(i + j) % 4], -10 + j * 4, i * 13 + 3.8, 0, 3, 8 + j % 3, 6); } at = new double[]{0, 17, 1}; }
            case 3 -> { for (int e = -1; e <= 1; e += 2) x.box("log", 12 * e, 0, 0, 4, 36, 4); x.box("log", 0, 34, 0, 30, 4, 5); x.box("brick", 0, 0, 0, 22, 1.6, 12); x.box("chain", 0, 29, 0, 1, 5, 1); at = new double[]{0, 18, 0}; }
            default -> { x.box("plank", 0, 13, 0, 28, 2.6, 18); for (int e = -1; e <= 1; e += 2) for (int f = -1; f <= 1; f += 2) x.box("dark", 11 * e, 0, 6 * f, 3, 13, 3); x.box("red", 0, 15.5, 0, 10, .4, 18.4); at = new double[]{0, 15.8, 0}; }
        }
        if (on > .02) { x.in(at[0], at[1] + (1 - ez(on)) * 14, at[2]).size(.95 * Math.max(.01, on)); thing(x, n); x.out(); x.glow("#7aff9a", at[0], at[1] + 6, at[2] + 6, 40, .5 * on); }
        else { x.box(lit("#ffd86a").fade(.35 + x.sn(3, .2)), at[0], at[1] + .2, at[2], 7, .8, 7); }
        x.out();
    }

    // ── III ────────────────────────────────────────────────────────────────

    /** Бульбашка з натяком: ложка, колос, хвиля, вогник, крапля меду. Обличчя поруч показує настрій. */
    private static void guest(Prop p, Pix x, float pt, double k) {
        double mood = p.a(pt);
        x.in(0, 46 + x.sn(2, .8, p.now.n()), 0).ry(Kit.face(p.at(pt))).size(k);
        if (mood > .5) { x.box(lit("#ffe07a"), 0, 0, 0, 9, 9, 1.4); x.box(m("#3a2a10"), -2, 5.4, .8, 1.3, 1.6, .4); x.box(m("#3a2a10"), 2, 5.4, .8, 1.3, 1.6, .4); x.box(m("#3a2a10"), 0, 2, .8, 4.4, 1.2, .4); x.box(m("#3a2a10"), -2.6, 2.8, .8, 1.2, 1.2, .4); x.box(m("#3a2a10"), 2.6, 2.8, .8, 1.2, 1.2, .4); x.glow("#ffd84a", 0, 4, 2, 40, .7); x.out(); return; }
        x.box("wool", 0, 0, 0, 20, 14, 1.4); x.box("wool", 0, -1.4, 0, 16, 17, 1.2); x.box("wool", -2, -4, 0, 4, 3, 1.2); x.box("wool", -3, -6.4, 0, 2, 2, 1);
        x.in(-3, 3.4, 1.2);
        switch (p.now.n()) {
            case 0 -> { x.in(0, 0, 0).rz(-.6); x.box("dark", 0, 0, 0, 1.4, 8, .8); x.box("dark", 0, 7, 0, 4, 4, .9); x.out(); Kit.smoke(x, "#b8c0c8", 4, 4, 4, 0, 3, 7, .8, .3); }
            case 1 -> { x.box(m("#c89a2a"), 0, -1, 0, 1, 9, .8); for (int i = 0; i < 3; i++) for (int e = -1; e <= 1; e += 2) { x.in(1 * e, 3 + i * 2, 0).rz(-.6 * e); x.box(m("#e0b83a"), 0, 0, 0, 1.8, 3.4, .9); x.out(); } }
            case 2 -> { for (int i = 0; i < 3; i++) x.box(m("#3f7fd8"), -3 + i * 3.4, 1 + x.sn(4, 1, i), 0, 3, 2, .8); x.box(m("#8ab0c8"), 0, 5.6 + x.sn(2, .7), 0, 6, 2.6, .8); x.box(m("#8ab0c8"), 4, 5 + x.sn(2, .7), 0, 1.6, 4, .8); }
            case 3 -> { x.box("dark", 0, -.6, 0, 9, 1.6, .8); x.box(lit("#ff7a1a"), 0, 1, 0, 6, 6 + x.sn(8, .7), .8); x.box(lit("#ffd84a"), 0, 1, .3, 3, 4 + x.sn(11, .6), .8); }
            default -> { x.box(m("#ffb020"), 0, 0, 0, 5, 5, .9); x.box(m("#ffb020"), 0, 5, 0, 3, 2, .9); x.box(m("#ffb020"), 0, 7, 0, 1.2, 2, .9); x.box(lit("#fff0a0"), -1, 2, .4, 1.2, 2, .7); }
        }
        x.out();
        double bad = cl(-mood / 3); x.box(bad > .6 ? lit("#ff4a3a") : bad > .2 ? lit("#ffa03a") : lit("#c8e07a"), 6, 4, 1, 5.4, 5.4, .8); for (int e = -1; e <= 1; e += 2) x.box(m("#2a2010"), 6 + 1.3 * e, 7, 1.5, 1, 1.2, .3); x.box(m("#2a2010"), 6, 5.2, 1.5, 2.6, .8, .3);
        x.out();
    }

    // ── IV–V ───────────────────────────────────────────────────────────────

    private static void stove(Prop p, Pix x, float pt, double k) {
        double h = p.a(pt), hp = p.b(pt);
        x.in(0, 0, 0).ry(Kit.turn(p)).size(k);
        x.box("brick", 0, 0, 0, 30, 5, 24); x.box("calcite", 0, 5, -1, 28, 22, 21); x.box("brick", 0, 27, -1, 30, 2.6, 23); x.box("calcite", 0, 29, -5, 14, 26, 12); x.box("brick", 0, 54, -5, 16, 3, 14);
        for (int i = 0; i < 5; i++) { x.box("blue_glazed_terracotta", -10 + i * 5, 22, 9.8, 4, 4, .6); }
        x.box("brick", 0, 5, 9.6, 17, 14, 1.4); x.box(m("#120a06"), 0, 6, 10.2, 12, 11, 1); for (int i = 0; i < 3; i++) x.box("log", -3 + i * 3, 6, 9, 3, 3, 6); if (h > .02) x.fire(0, 7, 9.4, .35 + .75 * h);
        if (h > .5) { double b = .7 + x.sn(2, .3); for (int e = -1; e <= 1; e += 2) { x.box(lit("#ffb43a").fade(b), 8 * e, 31, 1.2, 2.4, 1.6, .5); } }       // піч задоволена: теплі очі над припічком
        Kit.cracks(x, 24, 16, 10, hp); x.in(0, 0, 0).ry(1.57); Kit.cracks(x, 18, 18, 14.4, hp); x.out();
        Kit.smoke(x, h > .25 ? "#d8d4d0" : "#5a5450", (int) (5 + 9 * h), 0, 58, -5, 7, 46, .5, 1.3);
        for (int i = 0; i < 10; i++) x.box(hp * 10 > i ? lit("#7aff9a") : m("#3a2a24"), (i - 4.5) * 2.6, 20, 10.2, 2, 1.4, .6);
        x.out();
        x.glow("#ff9a3a", 0, 12, 0, 90 * h + 20, .5);
    }

    /** Маленька хата висить над справжньою: де стіни пробито, там діри й жарини. */
    private static void hut(Prop p, Pix x, float pt, double k) {
        double w = p.a(pt), near = p.b(pt);
        x.in(near > .1 ? x.sn(40, .6 * near) : 0, 62 + x.sn(1.2, 2), 0).ry(x.t * .25).size(1.5 * k);
        x.box("brick", 0, 0, 0, 36, 3, 30);
        for (int f = 0; f < 4; f++) { x.in(0, 3, 0).ry(f * 1.5708); double z = f % 2 == 0 ? 13 : 16, half = f % 2 == 0 ? 16 : 13;
            for (int i = 0; i < 4; i++) for (int j = 0; j < 3; j++) { int id = f * 12 + i * 3 + j; double px = -half + half / 4 + i * half / 2; if (f == 0 && i == 1 && j < 2) { x.box("dark", px, j * 6, z, half / 2 - 1, 6, 1.4); continue; } boolean in = rnd(id, 9) < (w - .1) * 1.15; if (in) x.box(rnd(id, 9) > (w - .25) * 1.15 ? m("#6a4a30") : m("plank"), px, j * 6, z, half / 2, 6, 2); else if (rnd(id, 5) > .5) { x.box(lit("#ff6a2a"), px, j * 6, z, 2, 1.4, 2); } }
            x.box("log", half, 0, z, 3, 18, 3); x.out(); }
        for (int i = 0; i < 5; i++) x.box("hay", 0, 21 + i * 3, 0, 40 - i * 8, 3.2, 34 - i * 3); x.box("brick", 9, 28, 5, 5, 12, 5); Kit.smoke(x, "#d8d4d0", 5, 9, 41, 5, 3, 16, .5, .6);
        x.glow(near > .3 ? "#ff4a2a" : "#ffc85a", 0, 14, 0, 90, .5);
        x.out();
    }
}
