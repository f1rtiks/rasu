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

/** Сцени Паровика: годинник із двома стрілками, ноші, вокзал, табло, розбита колія. Сам потяг — {@link Rails}. */
final class Parovyk extends Act {
    private static final Kit.Look2 CHIEF = new Kit.Look2("#d8a888", "#2a3a6a", "#22283a", "#22283a", "#3a2a1a"), HURT = new Kit.Look2("#c8a090", "#8a6a4a", "#5a4a3a", "#4a3020", "#2a2a2a");

    @Override
    void tick(Prop p) {
        switch (p.now.kind()) {
            case STATION -> { if (p.now.entity() < 0) break; double d = p.now.b() - p.now.a(); if (p.life % 20 == 0) Kit.sound(p.at(1), SoundEvents.NOTE_BLOCK_HAT.value(), .5, p.life % 40 == 0 ? 1.5 : 1.2); if (p.mine()) { if (d < -.12) Edge.glow(0xff5a2a, .4); else if (d > .12) Edge.glow(0x5a9aff, .4); else Edge.glow(0x4aff6a, .12); } }
            case STRETCHER -> { if (p.mine()) { Edge.gauge(p.now.a(), p.now.a() < .4 ? 0xff4a3a : 0x7aff9a); if (p.now.a() < .4) Edge.glow(0x8a1020, .5); } }
            case STOP -> { if (p.mine()) { Edge.gauge((p.now.a() - .2) / .8, p.now.a() < .5 ? 0xff5a2a : 0xffc85a); if (p.now.b() > 0 && p.life % 3 == 0 && p.life % 60 < 24) Kit.sound(p.at(1), SoundEvents.WOODEN_BUTTON_CLICK_ON, .5, 1.7); } }
            default -> { }
        }
    }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double k = Math.max(.01, p.shown(pt));
        switch (p.now.kind()) {
            case STATION -> { if (p.now.entity() >= 0) watch(p, x, pt, k); else station(p, x, pt, k); }
            case STRETCHER -> { Entity v = p.entity() == null ? null : p.entity().getVehicle(); if (v != null) stretcher(p, x, pt, v, k); }
            case STOP -> { if (p.b(pt) > .05) board(p, x, pt, k * p.b(pt)); }
            case BREAK -> broken(p, x, pt, k);
            default -> { }
        }
    }

    /** Кишеньковий годинник перед гравцем: золота стрілка — де маєш бути, чорна — де ти є. */
    private static void watch(Prop p, Pix x, float pt, double k) {
        double d = Math.abs(p.b(pt) - p.a(pt));
        Kit.before(p, x, pt, 17, 23 + x.sn(1.6, .5), 26).ry(3.6).size(.32 * k);
        for (int i = 0; i < 4; i++) { x.in(0, 0, 0).rz(i * .785); x.box("gold", 0, -4.8, -1.4 + i * .01, 23, 9.6, 3); x.out(); }
        x.box("gold", 0, 13, -1, 4, 4, 2); for (int i = 0; i < 5; i++) x.box("gold", x.sn(2, i * .4), 17 + i * 3, -1, 1.6, 2.2, 1.6);
        x.in(0, 0, .6); for (int i = 0; i < 4; i++) { x.in(0, 0, .5 + i * .02).rz(i * .785); x.box("bone", 0, -4.1, 0, 19.6, 8.2, 1); x.out(); }
        for (int i = 0; i < 12; i++) { x.in(0, 0, 1.2).rz(i * .5236); x.box(m("#3a2a1a"), 0, 9, 0, i % 3 == 0 ? 1.4 : .8, 2.4, .4); x.out(); }
        x.in(0, 0, 1.6).rz(-p.a(pt) * 6.2832); x.box(lit("#ffb020"), 0, -2, 0, 2.2, 12, .7); x.out(); x.in(0, 0, 2.2).rz(-p.b(pt) * 6.2832); x.box(m("#141014"), 0, -2, 0, 1.6, 10.6, .7); x.out(); x.box("gold", 0, -1.4, 2.8, 2.8, 2.8, .8);
        x.out();
        x.glow(d < .06 ? "#4aff6a" : "#ff7a3a", 0, 0, -3, 40, d < .06 ? .7 : .25);
        x.out();
    }

    /** Кінцева: перон, семафор і начальник із прапорцем. b — чи відкрито. */
    private static void station(Prop p, Pix x, float pt, double k) {
        double go = p.b(pt);
        x.in(0, 0, 0).ry(-Math.toRadians(p.now.yaw())).size(k);
        x.box("brick", 34, 0, 0, 32, 9, 80); x.box("smooth_stone", 34, 9, 0, 34, 1.6, 82); for (int e = -1; e <= 1; e += 2) { x.box("log", 44, 10, 30 * e, 4, 40, 4); x.box("log", 26, 10, 30 * e, 4, 36, 4); }
        x.in(36, 48, 0).rz(.18); x.box("spruce_planks", 0, 0, 0, 36, 3, 78); x.out(); x.box("dark", 27, 32, 0, 1.6, 8, 40); x.glow("#ffd89a", 34, 40, 0, 90, .5); x.box(lit("#ffe9b0"), 34, 40, 0, 4, 5, 4);
        x.box("iron", -18, 0, -6, 3, 54, 3); x.in(-18, 48, -4).rz(-.8 * go); x.box("red", 9, -2.4, 0, 18, 5, 1.4); x.box("wool", 14, -2.4, .1, 3, 5, 1.5); x.out(); x.box(m("#1a1a1e"), -18, 53, -6, 7, 12, 5); x.box(go > .5 ? lit("#4aff6a") : m("#1a3a20"), -18, 54, -3.4, 4, 4, .8); x.box(go > .5 ? m("#3a1a18") : lit("#ff3a2a"), -18, 59.6, -3.4, 4, 4, .8); x.glow(go > .5 ? "#4aff6a" : "#ff3a2a", -18, 58, -2, 60, .9);
        x.in(26, 10.6, -10).ry(-1.57 - .4); Kit.man(x, CHIEF, 0, 0, go > .5 ? -2.7 + x.sn(6, .25) : 0, .1, 0); x.box(m("#22283a"), 0, 32, .6, 9.4, 2, 11); x.in(6, 23, 0).rx(go > .5 ? -2.7 + x.sn(6, .25) : 0); x.box("plank", 0, -22, 0, 1, 14, 1); x.box(lit("#3aff6a"), 0, -22, 4, .8, 7, 8); x.out(); x.out();
        Kit.ring(x, lit(go > .5 ? "#4aff6a" : "#ff9a3a").fade(.6), 16, 18, 4, .6);
        x.out();
    }

    private static void stretcher(Prop p, Pix x, float pt, Entity v, double k) {
        double calm = p.a(pt), a = -Math.toRadians(v.getViewYRot(pt)), j = (1 - calm) * 1.2;
        Vec3 d = v.getPosition(pt).subtract(p.at(pt)).scale(16);
        x.in(d.x, d.y - 10.6, d.z).ry(a);
        for (int i = 0; i < 2; i++) {
            x.in(-5 + i * 10 + x.sn(23, .3 * j, i), 17, -81).size(k); x.box("wool", 0, 0, 0, 8.6, 1.6, 30); for (int e = -1; e <= 1; e += 2) x.box("log", 4.6 * e, -.4, 0, 1.4, 1.8, 34);
            x.in(0, 4, -12).rx(1.5708).size(.8); Kit.man(x, HURT, 0, 0, x.sn(5, .1 + .5 * (1 - calm), i), .1, 0); x.out(); x.box("wool", 0, 6, -1, 8.6, 1, 15); x.box("red", 0, 6.8, -1, 2, .6, 7); x.box("red", 0, 6.8, -1, 6, .6, 2);
            if (calm < .5) for (int f = 0; f < 3; f++) { double q = (x.t * 1.2 + f / 3.0) % 1; x.spark("#ff5a5a", -3 + f * 3, 9 + q * 9, 10, 2.4 * (1 - q)); }
            x.out();
        }
        x.out();
    }

    /** Табло станції: літери перекидаються й показують, хто чекає. */
    private static void board(Prop p, Pix x, float pt, double k) {
        Kit.before(p, x, pt, 0, 46, 74).ry(3.1416).size(Math.max(.01, k));
        x.box("dark", 0, -11, 0, 84, 24, 3); x.box("gold", 0, 12.6, 0, 86, 1.6, 4); x.box("gold", 0, -12, 0, 86, 1.6, 4); for (int e = -1; e <= 1; e += 2) x.box("chain", 30 * e, 14, 0, 1.6, 20, 1.6);
        for (int i = 0; i < 14; i++) for (int j = 0; j < 2; j++) { double f = cl((p.life + pt) / 14 - i * .16 - j * .5); x.in(-36 + i * 5.6, 5.4 - j * 9.4, 1.8).rx((1 - ez(f)) * 6); x.box(m("#17171b"), 0, -3.6, 0, 4.9, 7.4, .6); if (f > .5) x.box(lit(j == 0 ? "#ffc85a" : "#ff6a3a").fade(rnd(i + j * 14, 2) > .22 ? .9 : 0), 0, -2, .4, 2.6, 1 + 3 * rnd(i, 3 + j), .3); x.out(); }
        x.out();
        Kit.before(p, x, pt, 0, 26, 74); Kit.label(x, Rasy.t("parovyk.q5.station" + Math.max(0, Math.min(2, p.now.n() - 1))), 0, 1.3, 0xffc85a); x.out();
    }

    private static void broken(Prop p, Pix x, float pt, double k) {
        double ok = ez(p.a(pt));
        x.in(0, 0, 0).ry(rnd((int) p.now.at().x, 3) * 3).size(k);
        for (int i = 0; i < 3; i++) { double b = (1 - ok) * (rnd(i, 2) - .5); x.in((i - 1) * 5.4 * (1 + b), .2, 0).ry(b * 1.4).rz(b * .3); x.box("plank", 0, 0, 0, 3.4, 1.8, 18); x.out(); }
        for (int e = -1; e <= 1; e += 2) for (int s = -1; s <= 1; s += 2) { x.in(8 * s, 2, 5.6 * e).rz((1 - ok) * s * (.5 + .2 * e)).ry((1 - ok) * e * s * .35); x.box("iron", -4 * s, 0, 0, 8.2, 1.8, 1.6); x.out(); }
        if (ok < .5) { Kit.smoke(x, "#5a5450", 5, 0, 2, 0, 10, 16, .6, .7); x.box(lit("#ff5a2a").fade(.5 + x.sn(5, .3)), 0, 22 + x.sn(2, 1), 0, 2.4, 8, 2.4); x.box(lit("#ff5a2a").fade(.5 + x.sn(5, .3)), 0, 18.6 + x.sn(2, 1), 0, 2.4, 2.4, 2.4); x.glow("#ff5a2a", 0, 22, 0, 46, .6); }
        x.out();
    }
}
