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

/** Сцени Гремліна: шестерні, фабрика, доміно, згорток, лусочки босів. */
final class Hremlin extends Act {
    @Override
    void tick(Prop p) {
        switch (p.now.kind()) {
            case ENGINE -> { if (p.now.a() < 1 && p.life % 20 == p.now.n() * 4 % 20) Kit.sound(p.now.at(), new net.minecraft.sounds.SoundEvent[]{SoundEvents.PISTON_EXTEND, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundEvents.CHAIN_STEP, SoundEvents.NOTE_BLOCK_SNARE.value()}[p.now.n() % 5], .5, .8); }
            case BUNDLE -> { if (!p.mine()) break; double a = p.now.a(); Edge.gauge(a, a > .6 ? 0x2ad0e0 : 0x8aa0b0); if (a > .5) Edge.glow(0x0a3a44, a); }
            default -> { }
        }
    }

    @Override
    void draw(Prop p, Pix x, float pt) {
        double s = p.s(pt), k = Math.max(.01, p.shown(pt));
        switch (p.now.kind()) {
            case COG -> {
                int i = p.now.n() & 15; boolean odd = (p.now.n() & 16) != 0;
                double v = p.now.a(), a = (i % 2 == 0 ? 1 : -1) * x.t * v * (Kit.flip(p) > 0 ? -1 : 1);
                if (odd) a = a * (1 - p.now.b() * .7) + Math.sin(x.t * 5) * p.now.b() * .35;             // не в такт
                x.in(0, 0, 0).ry(Kit.flip(p)).size(k); x.box("polished_andesite", 0, 0, 0, 12, 3, 12); x.box("dark", 0, 3, -5, 4, 18, 3); x.in(0, 20, 0); x.box("iron", 0, -1.5, -2, 3, 3, 8); x.in(0, 0, 1); Kit.gear(x, m(i % 2 == 0 ? "copper" : "verd"), 14, 10, 3.4, a); x.out(); x.out(); x.out();
            }
            case ENGINE -> engine(p, x, pt, k);
            case DOMINO -> domino(p, x, pt, k);
            case BUTTON -> { boolean on = p.now.a() > 0; x.in(0, 0, 0).size(k); x.box("black", 0, 0, 0, 10, 12, 10); x.box("gold", 0, 12, 0, 11, 1.4, 11); x.box(lit(on ? "#ffd84a" : "#ff3a2a"), 0, 13, 0, 6, on ? 1 : 3, 6); x.out(); x.glow("#ff3a2a", 0, 16, 0, 40 + x.sn(4, 8), .7 * k); }
            case KEG -> { x.in(0, 0, 0).size(k); x.box("barrel_side", 0, 0, 0, 14, 17, 14); for (int i = 0; i < 2; i++) x.box("iron", 0, 3 + i * 9, 0, 14.6, 1.6, 14.6); x.box("tnt_side", 0, 5, 7.2, 9, 6, .6); x.box("bone", 0, 17, 0, 1.2, 6, 1.2); x.out(); x.spark("#ffd84a", 0, 24, 0, 3); x.glow("#ff9a2a", 0, 24, 0, 26, .6 * k); }
            case LOOT -> { x.in(0, 0, 0).size(k); x.box("sculk", 0, 0, 0, 14, 3, 14); x.box("cyan_wool", 0, 3, 0, 11, .8, 11); x.in(0, 12 + x.sn(1.6, 1.2), 0).ry(x.t * .8).size(1.3); loot(x, p.now.n()); x.out(); x.out(); x.glow("#2ad0e0", 0, 12, 0, 60, .7 * k); for (int i = 0; i < 8; i++) { double q = x.loop(i, .3); x.spark("#5af0ff", (rnd(i, 1) - .5) * 18, q * 34, (rnd(i, 2) - .5) * 18, 2 * (1 - q)); } }
            case BUNDLE -> {                                      // хвилі шуму біжать по землі
                double a = p.a(pt); if (a < .15) return;
                for (int i = 0; i < 2; i++) { double q = (x.t * (.6 + a) + i * .5) % 1; Kit.ring(x, lit("#2ad0e0").fade((1 - q) * a), 20 + q * 130 * a, 36, 4, .5); }
            }
            case SCALES -> scales(p, x, pt);
            default -> { }
        }
    }

    /** Три речі давнього міста. */
    static void loot(Pix x, int n) {
        if (n % 3 == 0) { x.box(m("#0a3a44"), 0, -4, 0, 5, 8, 5); x.box(lit("#2af0ff"), 0, -2.6, 0, 5.4, 1.4, 5.4); x.box(lit("#2af0ff"), 0, 1.6, 0, 5.4, 1.4, 5.4); x.box("gold", 0, 4, 0, 6, 1.6, 6); x.box("gold", 0, -5, 0, 6, 1.6, 6); }
        else if (n % 3 == 1) { x.box("gold", 0, -5, 0, 9, 10, 2.4); x.box("gold", 0, 5, 0, 6, 2.6, 2); for (int e = -1; e <= 1; e += 2) { x.box(lit("#2af0ff"), 2.2 * e, .8, 1.2, 2, 1.8, .8); x.box("gold", 5.4 * e, -2, 0, 2, 6, 2); } x.box(m("#1a1410"), 0, -2.6, 1.3, 3.6, 1.2, .4); }
        else { x.in(0, 0, 0).rz(.4); Kit.gear(x, m("#2a2a34"), 5.4, 10, 1.2, 0); x.box(lit("#ffd84a"), 0, -1.6, .2, 3.2, 3.2, 1.6); x.out(); }
    }

    @Override
    void worn(Prop p, Body b, float pt) {
        if (p.now.kind() != BUNDLE) return;
        double a = p.a(pt), k = Math.max(.01, p.shown(pt));
        Pix x = b.torso();
        x.in(0, 1, -6).size(k); x.box("cyan_wool", 0, 0, 0, 9 - 2 * a, 9, 7); x.box("dark", 0, 4, 0, 9.4 - 2 * a, 1.2, 7.4); x.box("cyan_wool", 0, 9, 0, 4, 2.4, 3);
        if (a > .3) { x.box("gold", 0, 8, 0, 6 * a, 3 * a, 4); x.glow("#2ad0e0", 0, 9, 0, 40 * a, a); }
        x.in(3, 8, -3); for (int i = 0; i < (int) (a * 9); i++) { x.in(0, -i * 2.4, -i * 1.6).rx(x.sn(5, .4, i)); x.box("cyan_wool", 0, 0, 0, 3.4, 2.6, .7); x.out(); } x.out();   // тканина розмотується
        x.out(); x.out();
    }

    private static void engine(Prop p, Pix x, float pt, double k) {
        double off = p.a(pt), jx = off < .5 ? x.sn(14 + p.now.n(), .2) : 0;
        x.in(0, 0, 0).size(k);
        x.in(jx, 0, 0).rz(off * .16);
        x.box("polished_andesite", 0, 0, 0, 16, 3, 16); x.box(p.now.n() % 2 == 0 ? "copper" : "verd", 0, 3, 0, 14, 15, 14); x.box("iron", 0, 8, 0, 14.6, 2, 14.6); x.box("dark", 4, 18, -4, 4, 8, 4);
        x.box(m("#1a1412"), 0, 4, 7, 7, 5, .6); if (off < .5) x.box(lit("#ffb43a"), 0, 4.6, 7.2, 5, 3 + x.sn(8, .6), .6);
        if (off < .5) { x.in(-2, 23, 2); Kit.gear(x, m("gold"), 7, 8, 3, x.t * 1.8 * (p.now.n() % 2 == 0 ? 1 : -1)); x.out(); Kit.smoke(x, "#c8c8cc", 4, 4, 27, -4, 3, 16, .8, .6); }
        else { x.in(12, 4, 8).rx(1.3).rz(.5); Kit.gear(x, m("gold"), 7, 8, 3, 0); x.out(); Kit.smoke(x, "#2a2626", 10, 0, 18, 0, 8, 34, .7, 1.2); for (int i = 0; i < 5; i++) { double q = x.loop(i, 1.7); x.spark("#ffd84a", (rnd(i, 1) - .5) * 12 * (1 + q), 18 + 10 * q - 16 * q * q, (rnd(i, 2) - .5) * 12 * (1 + q), 2 * (1 - q)); } }
        x.out(); x.out();
        double far = p.now.b() * 16, a = -Math.toRadians(p.now.yaw());                       // жила світла до наступної машини
        if (far > 8) for (int i = 0; i < Math.min(30, far / 9); i++) {
            double q = ((i + x.t * 1.6) * 9 / far) % 1, d = 8 + q * (far - 16), gx = Math.sin(a) * d, gz = Math.cos(a) * d, y = Kit.ground(p.now.at(), gx, gz);
            if (Double.isNaN(y)) continue;
            x.in(gx, y + .4, gz).ry(a); x.box(lit(off > .5 ? "#7a6a4a" : "#ffd84a").fade(k * Math.sin(q * 3.14)), 0, 0, 0, 2.6, .8, 6); x.out();
        }
    }

    /** Механізм доміно: сам він крутиться туди, куди штовхне. */
    private static void domino(Prop p, Pix x, float pt, double k) {
        double on = p.a(pt), a = -Math.toRadians(p.yaw(pt)) + 1.5708;
        x.in(0, 0, 0).size(k);
        x.box("polished_andesite", 0, 0, 0, 14, 2, 14);
        x.in(0, 2 + (on > .05 && on < .95 ? 4 * Math.sin(on * 3.14) : 0), 0).ry(a);
        var b = new net.minecraft.world.level.block.Block[]{Blocks.PISTON, Blocks.DISPENSER, Blocks.OBSERVER, Blocks.TARGET, Blocks.REDSTONE_LAMP}[p.now.n() % 5].defaultBlockState();
        if (p.now.n() % 5 == 0) b = b.setValue(net.minecraft.world.level.block.piston.PistonBaseBlock.FACING, net.minecraft.core.Direction.SOUTH);
        if (p.now.n() % 5 == 1) b = b.setValue(net.minecraft.world.level.block.DispenserBlock.FACING, net.minecraft.core.Direction.SOUTH);
        if (p.now.n() % 5 == 2) b = b.setValue(net.minecraft.world.level.block.ObserverBlock.FACING, net.minecraft.core.Direction.SOUTH);
        if (p.now.n() % 5 == 4) b = b.setValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT, on > .5);
        x.block(b, 0, 0, -1, .6, 0);
        if (p.now.n() % 5 == 0 && on > .1) { x.box("plank", 0, 2.6, 4 + 6 * on, 2, 2, 8 * on); x.box("plank", 0, 0, 4 + 9 * on, 9, 9, 2); }
        Mat m = lit(on > .5 ? "#ffd84a" : "#5ad8ff");                                                  // стрілка
        x.in(0, 10.4 + x.sn(3, .5), 0); x.box(m, 0, 0, -.6, 2.4, 1.2, 8); for (int e = -1; e <= 1; e += 2) { x.in(0, 0, 5).ry(2.36 * e); x.box(m, 0, 0, 2, 2.2, 1.2, 5); x.out(); } x.out();
        x.out();
        if (on > .3) x.glow("#ffc23a", 0, 10, 0, 46, on);
        x.out();
    }

    /** Замість шкали здоров'я: кільце лусочок. Вибух збиває їх пластами. */
    private static void scales(Prop p, Pix x, float pt) {
        double hp = p.a(pt), h = p.now.b() * 16, r = p.entity() == null ? 20 : p.entity().getBbWidth() * 8 + 14;
        int n = 36, left = (int) Math.ceil(hp * n);
        for (int i = 0; i < left; i++) {
            double a = i % 12 / 12.0 * 6.283 + x.t * (i / 12 % 2 == 0 ? .35 : -.35) + i / 12 * .26, y = h * (.3 + .24 * (i / 12));
            x.in(Math.cos(a) * r, y + x.sn(2, .8, i), Math.sin(a) * r).ry(-a + 1.5708).rx(.18); x.box(i % 3 == 0 ? "copper" : "#5a5a66", 0, -5, 0, 8, 11, 1.6); x.box(lit(hp < .34 ? "#ff5a2a" : "#ffc85a").fade(.9), 0, -3, .7, 1.6, 6, .6); x.out();
        }
    }
}
