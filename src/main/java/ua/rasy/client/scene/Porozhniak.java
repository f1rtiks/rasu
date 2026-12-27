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

/** Сцени Порожняка: ендермени зі світлом, силует Стрибка, стіни лабіринту, розломи з рукою, маски, що шепочуть. */
final class Porozhniak extends Act {
    private static final String VOID = "#a83ad6", PINK = "#d88aff";
    private static final String[] FACES = {"#7ad8ff", "#ffc83a", "#d8f0e8"};

    @Override int lasts(int k) { return switch (k) { case CAUGHT -> 30; case GIVEN -> 36; default -> 0; }; }

    @Override
    void cue(Prop p) {
        Vec3 at = p.now.at();
        switch (p.now.kind()) {
            case CAUGHT -> { Kit.sound(at, SoundEvents.ENDERMAN_DEATH, .8, 1.4); Kit.sound(at, SoundEvents.PLAYER_LEVELUP, .7, 1.6); if (Rails.near(at, 5)) Edge.flash(0xd88aff, .35); }
            case GIVEN -> { Kit.sound(at, SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.4, .6); Kit.sound(at, SoundEvents.SOUL_ESCAPE.value(), 2, .7); if (p.now.n() == 1 && Rails.near(at, 6)) Edge.flash(0xc01030, .4); }
            default -> { }
        }
    }

    @Override
    void tick(Prop p) {
        switch (p.now.kind()) {
            case HOLDER -> { if (p.now.a() < .3 && p.life % 8 == 0) Kit.sound(p.at(1), SoundEvents.NOTE_BLOCK_HAT.value(), .8, 1.4); }
            case WALLS -> { if (p.now.b() > .5 && Rails.near(p.now.at(), 9)) Edge.glow(rgb(VOID), .3 + .3 * Math.sin(p.life * .5)); if (Rails.near(p.now.at(), 9)) Edge.gauge(p.now.a(), p.now.b() > .5 ? 0xd88aff : 0x5a3a8a); }
            case RIFT -> { if (p.now.a() < .5 && p.life % 70 == p.now.n() * 20) Kit.sound(p.now.at(), SoundEvents.PORTAL_AMBIENT, .4, .5); }
            default -> { }
        }
    }

    @Override boolean replaces(Prop p) { return p.now.kind() == HOLDER; }

    /** Ендермен, що грається: у руках світний блок, який згасає, коли він зібрався тікати. */
    @Override
    void entity(Prop p, LivingEntity m, Pix x, float pt) {
        double left = p.a(pt), jit = left < .3 ? x.sn(40, .6) : 0; Vec3 cam = Minecraft.getInstance().player.position().subtract(m.position()).normalize(), f = Vec3.directionFromRotation(0, m.yBodyRot); boolean behind = cam.dot(f) < -.25;
        x.in(jit, 0, 0).ry(Kit.body(m, pt));
        for (int e = -1; e <= 1; e += 2) x.box("#0c0a12", 2 * e, 0, 0, 2.2, 30, 2.2);
        x.box("#0c0a12", 0, 30, 0, 8, 12, 4); if (behind) x.box(lit(PINK).fade(.65 + x.sn(8, .3)), 0, 31, -2.3, 7, 10, .8);
        for (int e = -1; e <= 1; e += 2) { x.in(5 * e, 41, 0).rx(-1.15); x.box("#0c0a12", 0, -22, 0, 2.2, 23, 2.2); x.out(); }
        x.in(0, 42 + x.sn(2, .4), 0); x.box("#0c0a12", 0, 0, 0, 8, 7.6, 8); for (int e = -1; e <= 1; e += 2) { x.box(lit("#e06aff"), 2.2 * e, 3, 4, 3, 1.2, .6); x.box(lit("#ffe0ff"), 2.2 * e, 3, 4.2, 1, 1.2, .6); } x.out();
        x.in(0, 27, 21).ry(x.t).size(.5 + .3 * left); x.box(lit(left < .3 ? "#ff8ad0" : "#fff0c0").fade(.5 + .5 * left), 0, -5, 0, 10, 10, 10); for (int e = -1; e <= 1; e += 2) { x.box("#5a3a78", 5 * e, -6, 5, 1.6, 12, 1.6); x.box("#5a3a78", 5 * e, -6, -5, 1.6, 12, 1.6); } x.out(); x.glow(left < .3 ? "#ff8ad0" : "#fff0c0", 0, 28, 21, 44 * left + 26, .25 + .25 * left);
        for (int i = 0; i < 10; i++) { double q = x.loop(i, .5); x.spark(PINK, (rnd(i, 1) - .5) * 26, 6 + rnd(i, 2) * 40 - 12 * q, (rnd(i, 4) - .5) * 26, 2.4 * (1 - q)); }
        x.out();
    }

    private static void ghost(Pix x, String c, double a) {
        Mat m = lit(c).fade(a); for (int e = -1; e <= 1; e += 2) { x.box(m, 2 * e, 0, 0, 3.6, 12, 3.8); x.box(m, 6 * e, 12, 0, 3.6, 12, 3.8); }
        x.box(m, 0, 12, 0, 7.8, 12, 3.8); x.box(m, 0, 24, 0, 7.8, 8, 7.8); for (int e = -1; e <= 1; e += 2) x.box(lit("#ffd8ff"), 2 * e, 27.4, 4, 1.8, 1.4, .6);
    }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double s = p.s(pt), k = Math.max(.01, p.shown(pt)); int n = p.now.n();
        switch (p.now.kind()) {
            case SPOT -> {
                if (!p.mine() || n == 0) return;
                Vec3 to = p.last == null ? p.now.at() : p.last.lerp(p.now.at(), .35); p.last = to.distanceTo(p.now.at()) > 3 ? p.now.at() : to;
                Vec3 v = p.last.subtract(p.at(pt)).scale(16); x.in(v.x, v.y, v.z).ry(-Math.toRadians(p.entity().getViewYRot(pt))); ghost(x, "#c86aff", .3 + x.sn(6, .08)); Kit.ring(x, lit(PINK).fade(.7), 9 + x.sn(4, 1), 12, 2.4, .6); x.out(); x.glow("#c86aff", v.x, v.y + 16, v.z, 60, .35);
            }
            case WALLS -> {
                int safe = (n & 31) - 8, wall = n >> 5; double left = p.a(pt), clear = p.now.b(); Mat edge = lit(clear > .5 ? PINK : VOID).fade(clear > .5 ? .9 : .5 + x.sn(1.5, .15));
                for (int f = -1; f <= 1; f += 2) { for (int e = -1; e <= 1; e += 2) x.box(edge, 71 * e, 0, 8.3 * f, 2, 80, .6); x.box(edge, 0, 78, 8.3 * f, 144, 2, .6); x.box(edge, 0, .2, 8.3 * f, 144, 1.4, .6);
                    for (int i = 0; i < 15; i++) x.box(i < left * 15.2 ? lit(left < .34 ? "#ff8ad0" : PINK) : m("#2a1838"), -56 + i * 8, 70, 8.5 * f, 6, 4, .8);
                    if (clear < .5) for (int i = 0; i < 9; i++) { double q = x.loop(i, .16); x.box(lit(VOID).fade(.45 * Math.sin(q * 3.14)), (rnd(i, wall) - .5) * 130, 6 + rnd(i, 2) * 60, 8.3 * f, 3, 10 * q + 2, .5); } }
                if (clear > .5) { x.in(safe * 16, 0, 48); for (int e = -1; e <= 1; e += 2) { x.box(lit("#ffd8ff"), 23 * e, .4, 0, 2, 1.4, 80); x.box(lit("#ffd8ff"), 0, .4, 39 * e, 48, 1.4, 2); } x.box(lit(PINK).fade(.22), 0, 0, 0, 46, 34 + x.sn(3, 4), 78); for (int i = 0; i < 3; i++) { double q = x.t * .8 + i / 3.0; q -= Math.floor(q); x.box(lit("#ffffff").fade(1 - q), 0, 2 + 26 * q, 0, 26, 1, 40); } x.out(); }
            }
            case RIFT -> {
                double shut = p.a(pt), open = (1 - shut) * k; x.in(0, 0, 0).ry(Kit.face(p.now.at()));
                for (int i = 0; i < 9; i++) { double h = i / 8.0, w = Math.sin(h * 3.14) * 11 * open + 1, jx = (rnd(i, n) - .5) * 7; x.box(lit(VOID).fade(.9), jx, 2 + i * 5.4, -1, w + 3, 5.6, 1); x.box("#050008", jx, 2 + i * 5.4, -.4, w, 5.6, 1.4); }
                if (open > .3) {                                                                      // рука простягає долоню
                    double r = 10 + x.sn(1.3, 2); x.in(0, 17, 0); x.box("#241038", 0, -2, r / 2, 5, 5, r); x.box("#3a1a58", 0, -2.4, r + 3, 7, 2.6, 8); for (int i = 0; i < 4; i++) x.box("#3a1a58", -2.7 + i * 1.8, -1.6 + x.sn(2, .3, i), r + 8.6, 1.4, 1.4, 4.4); x.out();
                    x.in(0, 27 + x.sn(2, 1.2), r + 5).ry(x.t * 1.2); want(x, n, 1); x.out(); x.glow(new String[]{"#ffe07a", "#ff5a6a", "#8aff7a"}[n % 3], 0, 28, r + 5, 34, .3);
                }
                x.out(); x.glow(VOID, 0, 24, 0, 90 * open + 10, .3 * open + .05); for (int i = 0; i < 16; i++) { double q = x.loop(i, .5), a = rnd(i, 1) * 6.283, r = 40 * (1 - q) * open; x.spark(PINK, Math.cos(a) * r, 24 + (rnd(i, 2) - .5) * 40 * (1 - q), Math.sin(a) * r, 2.6); }
            }
            case GIVEN -> { double q = cl(s / 1.1); x.in(0, 0, 0).ry(Kit.face(p.now.at())); for (int i = 0; i < 5; i++) { double u = cl(q * 1.6 - i * .12); if (u < 1) { x.in((rnd(i, 1) - .5) * 14 * (1 - u), 24 + 20 * (1 - u) * rnd(i, 2), 40 * (1 - u)).ry(u * 9).size(1 - u * .7); want(x, n, 1); x.out(); } } x.out(); Kit.ring(x, lit(PINK).fade(1 - q), 50 * q, 26, 4, 2); x.glow(PINK, 0, 24, 0, 160 * (1 - q), .5 * (1 - q)); }
            case CAUGHT -> { double q = cl(s / 1.3); for (int i = 0; i < 20; i++) { double u = cl(q * 1.4 - i * .015); x.box(lit(PINK).fade(1 - u), Math.sin(i * .9 + s * 9) * 9 * (1 - u), 4 + i * 2.4 + 60 * u * u, Math.cos(i * .9 + s * 9) * 9 * (1 - u), 6 * (1 - u), 2, 2); } x.box(lit("#fff0c0").fade(1 - q), 0, 30 + 40 * q, 0, 10, 10, 10); x.glow("#fff0c0", 0, 34 + 40 * q, 0, 100, .5 * (1 - q)); }
            case MASK -> {
                int who = n & 3, word = n >> 4 & 7; String c = FACES[who % 3]; double y = 26 + x.sn(1.3, 2, who * 2);
                x.in(0, y, 0).ry(Kit.face(p.now.at())).rz(x.sn(.9, .05, who)).size(1.5 * k); mask(x, who, c, Math.max(0, Math.sin(x.t * 9 + who) * Math.sin(x.t * 1.1 + who * 2.1))); x.out();
                x.glow(c, 0, y + 6, -4, 120, .45); for (int i = 0; i < 8; i++) { double q = x.loop(i, .3); x.box(m("#1a0c28").fade((1 - q) * .8), (rnd(i, 1) - .5) * 26, y - 10 - 26 * q, (rnd(i, 2) - .5) * 10, 6, 9 * (1 - q) + 1, 6); }
                Kit.label(x, ua.rasy.Rasy.t("whisper." + who).withStyle(net.minecraft.ChatFormatting.BOLD), y + 45, 1.3, rgb(c)); Kit.label(x, ua.rasy.Rasy.t("whisper.says." + ((word & 4) != 0 ? "lies" : "true"), ua.rasy.Rasy.t("whisper." + (word & 3))), y + 36, 1.2, 0xffffff);
            }
            default -> { }
        }
    }

    /** 0 річ, 1 здоров'я, 2 рівні. */
    private static void want(Pix x, int n, double k) {
        switch (n % 3) {
            case 0 -> { x.box(lit("#ffc83a"), 0, -2, 0, 8, 3, 4); x.box(lit("#ffe89a"), 0, 1, 0, 6.6, 1, 3); }
            case 1 -> { x.box(lit("#ff3a4a"), -2, 0, 0, 3.4, 3.4, 2.4); x.box(lit("#ff3a4a"), 2, 0, 0, 3.4, 3.4, 2.4); x.box(lit("#ff3a4a"), 0, -1.4, 0, 6, 3.4, 2.4); x.box(lit("#ff3a4a"), 0, -3.4, 0, 3, 2.4, 2.4); x.box(lit("#ffc0c8"), -2.2, 1.6, 1.3, 1.2, 1.2, .4); }
            default -> { x.box(lit("#8aff4a"), 0, -3, 0, 6, 6, 6); x.box(lit("#e8ff9a"), 0, -1.6, 0, 6.6, 3, 3); x.box(lit("#e8ff9a"), 0, -1.6, 0, 3, 3, 6.6); }
        }
    }

    /** Грань з граней кристала, Вулик зі стільників, Подих з туману. */
    static void mask(Pix x, int who, String c, double talk) {
        switch (who) {
            case 0 -> { x.box("amet", 0, -9, 0, 14, 20, 4); x.in(0, 9, 0).rz(.785); x.box("amet", 0, -5, 0, 10, 10, 3.6); x.out(); for (int e = -1; e <= 1; e += 2) { x.in(3.4 * e, 3, 2.3).rz(.5 * e); x.box(lit(c), 0, 0, 0, 4, 1.8, .8); x.out(); x.in(8 * e, -2, 0).rz(-.35 * e); x.box("purple_stained_glass", 0, -6, 0, 3, 15, 3); x.out(); } }
            case 1 -> { for (int i = 0; i < 7; i++) { double a = i * 1.047; x.box(i == 6 ? "honeycomb_block" : "honey_block_side", i == 6 ? 0 : Math.cos(a) * 6, (i == 6 ? 0 : Math.sin(a) * 6) - 3, i == 6 ? .6 : 0, 6.6, 6.6, 4); } for (int e = -1; e <= 1; e += 2) for (int j = 0; j < 3; j++) x.box(lit(j == 0 ? "#fff2a0" : c), (2 + j * 2) * e, 3 - j * 2.2, 2.8, 1.8, 1.8, .8); for (int e = -1; e <= 1; e += 2) { x.in(3 * e, 9, 0).rz(-.4 * e); x.box("#3a2608", 0, 0, 0, 1, 8, 1); x.box(lit(c), 0, 8, 0, 2, 2, 2); x.out(); } }
            default -> { for (int i = 0; i < 6; i++) x.box(m("white_wool").fade(.85), (rnd(i, 1) - .5) * 9 + x.sn(1.2, .8, i), -10 + i * 3.4, 0, 13 - Math.abs(i - 3) * 1.6, 4, 4.6 - i * .2); for (int e = -1; e <= 1; e += 2) x.box("#22303a", 3 * e, 2, 2.4, 3, 4.6, .8); }
        }
        x.box(who == 2 ? m("#22303a") : lit(c), 0, -6 - talk * 1.5, 2.6, 5, 1.2 + talk * 4, .8);
    }

}
