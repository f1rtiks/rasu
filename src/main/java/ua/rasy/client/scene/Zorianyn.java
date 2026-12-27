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

/** Сцени Зорянина: зорі, що запалюються від погляду, уламок у ямі, корабель із частин, телескоп і сузір'я, пульсар із важелями. */
final class Zorianyn extends Act {
    private static final String INK = "#bcd4ff", GOLD = "#ffe07a";
    private static final double[] TUNE = {0, 4, 7, 11, 14};
    /** Малюнки сузір'їв: точки й лінії між ними. Жоден не схожий на власне віддзеркалення. */
    private static final double[][][] SHAPES = {
            {{-1, .5}, {-.5, .65}, {0, .35}, {.4, .1}, {.45, -.5}, {1, -.6}, {1, .05}}, {{-.9, -.7}, {-.6, .1}, {0, .5}, {.6, .8}, {.3, -.2}, {.9, -.6}}, {{-1, .7}, {-.3, .4}, {-.6, -.3}, {.1, -.7}, {.6, -.1}, {1, .8}},
            {{-.8, .8}, {-.8, 0}, {-.8, -.8}, {0, -.8}, {.1, 0}, {.9, .3}}, {{0, 1}, {-.2, .2}, {-.9, 0}, {.4, -.1}, {.2, -.9}, {1, .4}}, {{-1, -.2}, {-.5, .3}, {0, -.1}, {.5, .4}, {1, .9}, {.1, -.9}}};
    private static final int[][][] LINKS = {{{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}, {5, 6}, {6, 3}}, {{0, 1}, {1, 2}, {2, 3}, {1, 4}, {4, 5}}, {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}, {1, 4}}, {{0, 1}, {1, 2}, {2, 3}, {1, 4}, {4, 5}}, {{0, 1}, {1, 2}, {1, 3}, {3, 4}, {3, 5}}, {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {2, 5}}};

    @Override int lasts(int k) { return switch (k) { case METEOR -> 44; case STARLIT -> 60; case FIXED -> 24; case LIFTOFF -> 80; case TREMBLE -> 24; default -> 0; }; }

    static Vec3 star(double yaw, int i) { return sky(yaw + (i - 2) * 19, 34 + new int[]{0, 17, 5, 22, 3}[i]); }
    private static Vec3 sky(double yaw, double up) { double a = Math.toRadians(yaw), e = Math.toRadians(up); return new Vec3(-Math.sin(a) * Math.cos(e), Math.sin(e), Math.cos(a) * Math.cos(e)); }

    @Override
    void cue(Prop p) {
        Vec3 at = p.now.at(); int n = p.now.n();
        switch (p.now.kind()) {
            case STARLIT -> { if (!p.mine()) return; Kit.sound(p.at(1), SoundEvents.NOTE_BLOCK_CHIME.value(), 1.5, .7 * Math.pow(2, TUNE[Math.max(0, Math.min(4, n - 1))] / 12)); Edge.flash(0xbcd4ff, .25); }
            case METEOR -> Kit.sound(at, SoundEvents.FIREWORK_ROCKET_LAUNCH, 3, .5);
            case FIXED -> { Props.drop(HAUL, at, 12); Kit.sound(at, SoundEvents.SMITHING_TABLE_USE, 1.2, .8); }
            case LIFTOFF -> { Kit.sound(at, SoundEvents.ENDER_DRAGON_GROWL, .8, .5); Edge.shake(.6); }
            case TREMBLE -> { if (p.now.entity() >= 0 && !p.mine()) return; Kit.sound(p.at(1), SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 1.4, .5); if (Rails.near(p.at(1), 16)) { Edge.shake(.35); Edge.flash(0xa03040, .3); } }
            default -> { }
        }
    }

    @Override
    void tick(Prop p) {
        switch (p.now.kind()) {
            case METEOR -> { if (p.age == 22) { Kit.sound(p.now.at(), SoundEvents.GENERIC_EXPLODE.value(), 3, .6); if (Rails.near(p.now.at(), 40)) { Edge.shake(.8); Edge.flash(0xdfe8ff, .7); } } }
            case LIFTOFF -> { if (p.age % 6 == 0) Kit.sound(p.now.at().add(0, p.age * .2, 0), SoundEvents.FIRECHARGE_USE, 1.6, .5); Edge.shake(.25); if (p.age > 58) Edge.veil(0xdfe8ff, (p.age - 58) / 18.0); }
            case STARS -> { if (p.mine() && (p.now.n() >> 5 & 7) < 5) Edge.glow(0x8fb0ff, .2 + .4 * p.now.a()); }
            case PIT -> { if (p.life % 30 == 0) Kit.sound(p.now.at(), SoundEvents.AMETHYST_BLOCK_RESONATE, .8 * p.now.a() + .1, .6); }
            case HULK -> { if (p.life % 90 == 0) Kit.sound(p.now.at(), SoundEvents.BEACON_AMBIENT, .5 + p.now.a(), .6 + p.now.a() * .5); }
            default -> { }
        }
    }

    private static void twinkle(Pix x, double z, String c, double k) { x.box(lit("#ffffff").fade(k), 0, -z / 2, 0, z, z, 3); x.box(lit(c).fade(k), 0, -z * .16, 0, z * 2.2, z * .32, 2); x.box(lit(c).fade(k), 0, -z * 1.1, 0, z * .32, z * 2.2, 2); }

    /** Сузір'я на площині; r — половина ширини, jit — тремтіння країв. */
    private static void shape(Pix x, int kind, double r, double dot, String c, double k, double jit) {
        double[][] pts = SHAPES[kind % 6]; double m = kind >= 6 ? -1 : 1;
        Vec3[] v = new Vec3[pts.length];
        for (int i = 0; i < v.length; i++) v[i] = new Vec3(pts[i][0] * m * r + x.sn(31, jit, i), pts[i][1] * r + x.sn(27, jit, i * 2), 0);
        for (int[] l : LINKS[kind % 6]) x.line(lit(c).fade(.6 * k), v[l[0]], v[l[1]], dot * .28);
        for (int i = 0; i < v.length; i++) { x.in(v[i].x, v[i].y, 1); twinkle(x, dot * (1 + x.sn(2.4, .12, i)), c, k); x.out(); x.glow(c, v[i].x, v[i].y, 2, dot * 5, .45 * k); }
    }

    // ── корабель ───────────────────────────────────────────────────────────

    /** 0 крило, 1 двигун, 2 антена, 3 ілюмінатор, 4 ніс. Нуль — місце кріплення. */
    private static void part(Pix x, int i, double on) {
        switch (i) {
            case 0 -> { x.box("iron", 9, -1, 0, 18, 2.4, 14); x.box("#2a3aa0", 20, -1, -2, 6, 2.4, 9); x.box(lit(INK).fade(.3 + .7 * on), 23.4, -.6, -2, .8, 1.6, 8); }
            case 1 -> { x.box("dark", 0, -5, 0, 11, 10, 12); x.box("iron", 0, -6, -6, 13, 12, 3); x.box("copper", 0, -4, -9, 9, 8, 4); x.box(lit(on > .5 ? "#8fd8ff" : "#ff8a3a").fade(.4 + .6 * on), 0, -3, -11.2, 6, 6, .8); }
            case 2 -> { x.box("iron", 0, 0, 0, 1.6, 14, 1.6); x.box("gold", 0, 9, 0, 9, 1.2, 1.2); x.box("gold", 0, 6, 0, 6, 1.2, 1.2); x.box(lit("#ff6a6a").fade(.35 + .65 * on * (Math.sin(x.t * 5) > 0 ? 1 : .3)), 0, 14, 0, 2.6, 2.6, 2.6); }
            case 3 -> { x.box("gold", 0, -5, 0, 12, 10, 1.6); x.box("gold", 0, -6, 0, 8, 12, 1.6); x.box(lit(on > .5 ? "#ffe9a8" : "#5a78a8"), 0, -4, .5, 8, 8, 1.6); x.box("iron", 0, -4, 1.2, 1, 8, .6); }
            default -> { for (int j = 0; j < 4; j++) x.box(j % 2 == 0 ? "#e6ebf5" : "#c43a3a", 0, -8 + j * 1.6, j * 5, 17 - j * 4, 16 - j * 3.6, 5); x.box(lit(GOLD).fade(.4 + .6 * on), 0, -1.6, 19, 3, 3, 3); }
        }
    }

    private static void ship(Pix x, int have, double fire) {
        double on = Integer.bitCount(have) / 5.0;
        x.box("#e6ebf5", 0, 0, 0, 22, 20, 46); x.box("#c8d0e0", 0, 4, 0, 26, 12, 44); x.box("#2a3aa0", 0, 8.6, 0, 26.6, 3, 45); x.box("iron", 0, -3, 0, 14, 3, 38);
        x.box("#20264a", 0, 19, 9, 14, 6, 14); x.box(lit(on > .3 ? "#9fd8ff" : "#3a4a78").fade(.9), 0, 20.4, 16, 12, 4, .8);
        for (int e = -1; e <= 1; e += 2) for (int i = 0; i < 5; i++) x.box(i < Integer.bitCount(have) ? lit("#ffe9a8") : m("#2a2f45"), 13.2 * e, 12.4, -16 + i * 8, .8, 3, 4);
        for (int e = -1; e <= 1; e += 2) { x.in(13 * e, 6, -6).ry(e < 0 ? Math.PI : 0); if (e > 0 || (have & 1) != 0) part(x, 0, on); else { x.box("dark", 1, -1, 0, 3, 3, 12); if (x.sn(9, 1) > .6) x.spark("#ffd84a", 3, 1, 3, 3); } x.out(); }
        if ((have & 2) != 0) { x.in(0, 10, -26); part(x, 1, on); x.out(); if (fire > 0) for (int i = 0; i < 16; i++) { double q = x.loop(i, 3); x.box(lit(q < .3 ? "#dff4ff" : q < .6 ? "#6ab8ff" : "#ff8a3a").fade(1 - q), (rnd(i, 1) - .5) * 9 * q, 6 + rnd(i, 2) * 6, -40 - q * 50 * fire, 6 * (1 - q * .6), 6 * (1 - q * .6), 9); } } else { x.box("#151822", 0, 4, -23, 14, 12, 1); if (x.sn(7, 1, 2) > .5) x.spark("#ff8a3a", 3, 8, -25, 3.4); Kit.smoke(x, "#3a3e4c", 7, 0, 12, -26, 10, 46, .35, 1); }
        if ((have & 4) != 0) { x.in(0, 20, -12); part(x, 2, on); x.out(); }
        if ((have & 8) != 0) { x.in(13, 11, 8).ry(1.5708); part(x, 3, on); x.out(); } else x.box("#151822", 13.2, 6, 8, .8, 10, 9);
        if ((have & 16) != 0) { x.in(0, 9, 25); part(x, 4, on); x.out(); } else x.box("#151822", 0, 3, 23, 15, 13, 1);
    }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double s = p.s(pt), k = Math.max(.01, p.shown(pt)); int n = p.now.n();
        double eye = p.entity() == null ? 0 : p.entity().getEyeHeight() * 16;
        switch (p.now.kind()) {
            case STARS -> {
                if (!p.mine()) return;
                int lit = n & 31, cur = n >> 5 & 7; double held = cur == 7 ? 0 : p.a(pt);
                Vec3[] at = new Vec3[5]; for (int i = 0; i < 5; i++) at[i] = star(p.now.yaw(), i).scale(1300).add(0, eye, 0);
                for (int i = 0; i < 5; i++) {
                    boolean on = (lit >> i & 1) != 0; double big = 30 * (1 + x.sn(3, .1, i)) * (cur == i ? 1.3 : 1) * k;
                    Kit.aloft(x, star(p.now.yaw(), i), eye, 1300); twinkle(x, big, on ? GOLD : INK, on ? 1 : .8);
                    if (cur == i) for (int j = 0; j < 16; j++) { double a = 1.5708 - j * .3927; x.box(j < held * 16.5 ? lit(GOLD) : lit("#5a6a9a").fade(.5), Math.cos(a) * 62, Math.sin(a) * 62 - 5, 0, 11, 11, 3); }
                    x.out(); x.glow(on ? GOLD : "#8fb4ff", at[i].x, at[i].y, at[i].z, 240, on ? .9 : .5 + .3 * held);
                }
                for (int i = 0; i < 4; i++) if ((lit >> i & 3) == 3) { x.line(lit(INK).fade(.85 * k), at[i], at[i + 1], 6); for (int j = 0; j < 3; j++) { Vec3 q = at[i].lerp(at[i + 1], x.loop(j + i * 3, .4)); x.spark("#ffffff", q.x, q.y, q.z, 14); } }
            }
            case STARLIT -> {
                if (!p.mine()) return;
                if (n >= 5 && s < 2.8) {                                                 // уламок відривається від сузір'я й перетинає небо
                    double q = s / 2.6; Vec3 a = new Vec3(-700, 1100, 500), b = new Vec3(900, 120, 1100);
                    for (int i = 0; i < 26; i++) { double u = q - i * .014; if (u < 0 || u > 1) continue; Vec3 v = a.lerp(b, u); double z = (i == 0 ? 34 : 24 * (1 - i / 26.0)); x.box(lit(i < 3 ? "#ffffff" : i < 10 ? INK : "#5a7ae0").fade(1 - i / 28.0), v.x, v.y, v.z, z, z, z); }
                    if (q < 1) { Vec3 v = a.lerp(b, q); x.glow(INK, v.x, v.y, v.z, 420, 1); }
                } else Kit.burst(x, INK, 14, 30, cl(s / 1.4), eye * .6, 3);
            }
            case METEOR -> {
                double q = cl(p.age + pt < 22 ? (p.age + pt) / 22 : 1), after = Math.max(0, p.age + pt - 22) / 22;
                if (q < 1) for (int i = 0; i < 30; i++) { double u = q - i * .012; if (u < 0) continue; double h = 1 - u, z = i == 0 ? 16 : 13 * (1 - i / 30.0); x.box(lit(i < 3 ? "#ffffff" : i < 12 ? INK : "#5a7ae0").fade(1 - i / 32.0), h * 700, h * 1300, -h * 500, z, z, z); }
                else { Kit.ring(x, lit("#ffffff").fade(1 - after), 20 + 130 * ez(after), 50, 7, 3); Kit.burst(x, INK, 40, 150, after, 6, 6); for (int i = 0; i < 26; i++) { double a = rnd(i, 1) * 6.283, r = 160 * after * (.3 + rnd(i, 2)), y = 110 * after * rnd(i, 3) * 2 - 170 * after * after; if (y < 0) continue; x.in(Math.cos(a) * r, y, Math.sin(a) * r).ry(i).rx(after * 8); x.box("dirt", 0, 0, 0, 7, 7, 7); x.out(); } x.glow("#dfe8ff", 0, 10, 0, 420, 1 - after); }
            }
            case PIT -> {
                double b = p.a(pt);
                if (Kit.cue(METEOR, p.now.at(), 2) instanceof Prop c && c.age < 22) return;
                for (int i = 0; i < 14; i++) { double a = i * .449, r = 24 + rnd(i, 1) * 5; x.in(Math.cos(a) * r, 0, Math.sin(a) * r).ry(-a).rz(.3); x.box(i % 3 == 0 ? "cobble" : "dirt", 0, -3, 0, 11, 6 + rnd(i, 2) * 4, 12); x.out(); }
                x.box("coal_block", 0, 0, 0, 36, .5, 36); Kit.ring(x, lit("#5a7ae0").fade(.4 + .5 * b), 13, 16, 4, .5);
                x.in(0, 4 + x.sn(1.7, 1), 0).ry(.5 + x.t * .3).rz(.5).rx(.6); x.box(lit("#8fb8ff").fade(.55 + .45 * b), 0, -6, 0, 8, 13, 8); x.box(lit("#dfeaff").fade(.4 + .6 * b), 3, -2, 2, 6, 8, 6); x.box("#2a3052", -3, -5, -2, 7, 7, 7); x.out();
                x.glow("#6aa0ff", 0, 8, 0, 60 + 130 * b * (1 + x.sn(2, .12)), .35 + .6 * b); x.box(lit(INK).fade(.10 + .22 * b), 0, 0, 0, 4, 700, 4);
                for (int i = 0; i < 14; i++) { double q = x.loop(i, .3); x.spark(INK, (rnd(i, 1) - .5) * 36, q * 50, (rnd(i, 2) - .5) * 36, 2.6 * (1 - q) * (.4 + b)); }
            }
            case HULK -> {
                if (Kit.cue(LIFTOFF, p.now.at(), 4) != null) return;
                double done = p.a(pt); x.in(0, 6 + done * 6 + (done > .95 ? x.sn(2, 1) : 0), 0).ry(.5).rz(.22 * (1 - done)).rx(.16 * (1 - done)).size(1.9); ship(x, n, 0); x.out();
                for (int i = 0; i < 12; i++) { double a = i * .5236; x.in(Math.cos(a) * 62, 0, Math.sin(a) * 58).ry(i); x.box("moon", 0, -3, 0, 14, 5 + rnd(i, 1) * 5, 12); x.out(); }
                x.glow("#8fb8ff", 0, 34, 0, 260, .15 + .5 * done);
            }
            case LIFTOFF -> { double q = Math.max(0, s - .5) / 3.2; x.in(0, 14 + 900 * q * q, 0).ry(.5).rx(-1.1 * cl(q * 2)).size(1.9); ship(x, 31, 1 + q); x.out(); for (int i = 0; i < 24; i++) { double a = i * .2618, u = cl(s / 1.6); x.in(Math.cos(a) * 160 * u, 4 + 14 * u * rnd(i, 1), Math.sin(a) * 160 * u).ry(i); x.box(m("moon").fade(1 - u * .9), 0, 0, 0, 14, 12, 14); x.out(); } x.glow("#dff4ff", 0, 10, 0, 500, 1 - cl(q)); }
            case SCRAPS -> { x.in(0, 9, 0).ry(rnd(n, 5) * 6).rz(.35); part(x, n, .2); x.out(); Kit.ring(x, lit(INK).fade(.5 + x.sn(4, .3)), 16, 16, 2.6, .5); x.box(lit(INK).fade(.16), 0, 0, 0, 3, 260, 3); x.glow(INK, 0, 10, 0, 70, .4 + x.sn(4, .2)); for (int i = 0; i < 5; i++) { double q = x.loop(i, .5); x.spark(INK, (rnd(i, 1) - .5) * 22, q * 40, (rnd(i, 2) - .5) * 22, 2.6 * (1 - q)); } }
            case HAUL -> { if (n >= 0 && Kit.eyes(p)) { Kit.before(p, x, pt, 0, 14.5, 19); x.size(.3); part(x, n, .3); x.out(); } }
            case FIXED -> { double q = cl(s / 1.1); Kit.burst(x, GOLD, 30, 90, q, 40, 5); Kit.ring(x, lit(GOLD).fade(1 - q), 70 * ez(q) + 30, 40, 4, 10); x.glow(GOLD, 0, 40, 0, 260 * (1 - q), 1 - q); }
            case SCOPE -> {
                x.in(0, 0, 0).ry(Kit.turn(p));
                for (int i = 0; i < 3; i++) { x.in(0, 21, 0).ry(i * 2.094).rx(.42); x.box("dark", 0, -23, 0, 2.2, 23, 2.2); x.out(); }
                x.box("gold", 0, 19, 0, 6, 4, 6); x.in(0, 24, 0).ry(x.sn(.4, .15)).rx(.65 + x.sn(.6, .04)); x.box("copper", 0, -3.4, -2, 6.8, 6.8, 16); x.box("gold", 0, -4, 6, 8, 8, 2); x.box("copper", 0, -2.6, -14, 5, 5, 11); x.box("gold", 0, -3, -19, 6, 6, 2); x.box(lit("#9fd0ff"), 0, -2.4, 7.3, 5, 5, .6); x.out(); x.out();
                x.glow("#9fc0ff", 0, 26, 0, 70, .35);
                if ((n & 16) != 0) { x.in(0, 54, 0).ry(Kit.face(p.now.at())); x.box(m("#0a1030").fade(.88), 0, -17, -1.6, 50, 34, 1); for (int e = -1; e <= 1; e += 2) { x.box("gold", 0, e * 17.6 - .8, -1.2, 53, 1.8, 2); x.box("gold", 25.6 * e, -17, -1.2, 1.8, 34, 2); } shape(x, n & 15, 14.5, 3, GOLD, 1, 0); for (int i = 0; i < 3; i++) x.box(i < Math.round(p.now.a() * 3) ? lit(GOLD) : m("#4a4a6a"), -8 + i * 8, -23, 0, 5, 3.4, 1.6); x.out(); }
            }
            case SKIES -> {
                if (!p.mine()) return;
                int cur = n >> 16 & 7;
                for (int i = 0; i < 4; i++) { boolean on = cur == i; double held = on ? p.a(pt) : 0; Kit.aloft(x, sky(p.now.yaw() + (i - 1.5) * 44, 38), eye, 1300); shape(x, n >> 4 * i & 15, 190 * k, 24, on ? "#ffffff" : INK, on ? 1 : .8, 0); if (on) for (int j = 0; j < 32; j++) { double a = 1.5708 - j * .19635; x.box(j < held * 33 ? lit(GOLD) : lit("#5a6a9a").fade(.5), Math.cos(a) * 260, Math.sin(a) * 260 - 6, 0, 13, 13, 3); } x.out(); }
            }
            case PULSAR -> pulsar(p, x, pt, n);
            case KEYS -> {
                Prop c = Kit.cue(STOKED, p.now.at(), .8); double down = c == null ? 0 : 1 - cl((c.s(pt) - (n == 0 ? .1 : .4)) * 4); String col = n == 0 ? "#9fe0ff" : "#c8a0ff";
                x.in(0, 0, 0).ry(Math.PI); x.box("dark", 0, 0, 0, 15, 4, 15); x.box("iron", 0, 4, 0, 12, 7, 11); x.in(0, 10, -1).rx(-.7 + 1.4 * down); x.box("dark", 0, 0, 0, 2.4, 13, 2.4); x.box(lit(col), 0, 12, 0, 5, 5, 5); x.out();
                x.box(m("#141a30"), 0, 4.6, 5.6, 10, 5, .6); if (n == 0) x.box(lit(col), 0, 6, 6, 2.4, 2.4, .8); else x.box(lit(col), 0, 6, 6, 8, 2.4, .8); x.out(); x.glow(col, 0, 16, 0, 40 + 80 * down, .3 + .7 * down);
            }
            default -> { }
        }
    }

    private static void pulsar(Prop p, Pix x, float pt, int n) {
        int seq = n & 31, len = n >> 5 & 7, have = n >> 8 & 3, i0 = n >> 10 & 7; double all = 70; for (int i = 0; i < len; i++) all += (seq >> i & 1) != 0 ? 36 : 20;
        double t = (p.age + pt) % all, on = 0; int now = -1; double from = 0;
        if (p.now.a() > .5) for (int i = 0; i < len; i++) { boolean big = (seq >> i & 1) != 0; double w = big ? 24 : 8; if (t >= from && t < from + w) { on = 1; now = i; } from += big ? 36 : 20; }
        double y = 150;
        x.in(0, y, 0); double b = .25 + .75 * on; Kit.orb(x, 22 * (1 + .12 * on), x.t * 2, 7, i -> lit(i % 2 == 0 ? "#dff0ff" : "#9fc8ff").fade(.5 + .5 * b)); x.out();
        x.glow("#8fc8ff", 0, y, 0, 160 + 340 * on, .3 + .7 * on); x.in(0, y, 0).rz(.4).ry(x.t * 2); for (int e = -1; e <= 1; e += 2) x.box(lit("#9fd8ff").fade(.12 + .5 * on), 0, e < 0 ? -420 : 20, 0, 6 + 8 * on, 400, 6 + 8 * on); x.out();
        for (int i = 0; i < 3; i++) { double q = x.loop(i, .5); Kit.ring(x, lit("#9fd8ff").fade((1 - q) * on * .7), 30 + 100 * q, 36, 5, y); }
        for (int i = 0; i < len; i++) { double px = ((len - 1) / 2.0 - i) * 16; x.box("dark", px, 28, 0, 12, 12, 3); x.box(i < i0 ? lit("#7affa0") : m("#26304e"), px, 30, -1.6, 8, 8, 1); if (i < i0) x.glow("#7affa0", px, 34, -3, 26, .6); }
        x.box("iron", 0, 0, 0, 10, 28, 5); x.box("iron", 0, 25, 0, len * 16 + 8, 3, 5); for (int i = 0; i < 3; i++) x.box(i < have ? lit("#ffe07a") : m("#4a4a6a"), -8 + i * 8, 20, -3, 5, 4, 1);
        for (int e = -1; e <= 1; e += 2) for (int i = 0; i < 6; i++) { double q = x.loop(i, .9); if (on > .5) x.spark("#9fe0ff", e * 32 * q, 26 - 20 * q, -64 * q, 3); }     // хвиля біжить дротом до важелів
    }

    @Override void worn(Prop p, Body b, float pt) { if (p.now.kind() == HAUL && p.now.n() >= 0) { Pix x = b.torso(); x.in(0, 5, 11).size(.75); part(x, p.now.n(), .3); x.out(); x.out(); } }
    @Override void pose(Prop p, PlayerModel<?> m, float pt) { if (p.now.kind() == HAUL && p.now.n() >= 0) { m.rightArm.xRot = m.leftArm.xRot = -1.2f; m.rightArm.yRot = -.1f; m.leftArm.yRot = .1f; } }
}
