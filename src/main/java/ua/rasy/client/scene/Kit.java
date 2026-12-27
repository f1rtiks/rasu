package ua.rasy.client.scene;

import java.util.function.IntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import static ua.rasy.client.scene.Pix.*;

/** Спільні фігури сцен: звір, людина, багаття, кола на землі, написи. Розміри ті самі, що в макеті. */
final class Kit {
    /** Масть і розміри чотириногого. */
    record Fur(String c, String c2, String mane, String eye, double leg, double len, double w, double h, double tail, float alpha, boolean lit) {
        Mat main() { return tint(c); }
        Mat dark() { return tint(c2); }
        private Mat tint(String s) { return (lit ? Pix.lit(s) : m(s)).fade(alpha); }
        Fur fade(double k) { return new Fur(c, c2, mane, eye, leg, len, w, h, tail, (float) (alpha * k), lit); }
    }

    /** Рух звіра: крок (фаза й розмах), 0..1 ліг, нахил голови (від'ємний — угору), помах хвоста. */
    record Gait(double phase, double stride, double lie, double head, double wag) {}

    /** Звір стоїть у нулі, дивиться в +z. */
    static void beast(Pix x, Fur f, Gait g) { beast(x, f, g, k -> {}); }

    /** extra малює щось на голові: нуль — шия. */
    static void beast(Pix x, Fur f, Gait g, java.util.function.Consumer<Pix> extra) {
        double leg = f.leg * (1 - g.lie * .72);
        Mat c = f.main(), d = f.dark();
        for (int i = 0; i < 4; i++) {
            int a = i % 2 == 0 ? -1 : 1, b = i < 2 ? 1 : -1;
            x.in(a * (f.w / 2 - 1), leg, b * (f.len / 2 - 2)).rx(Math.sin(g.phase + (i % 3 == 0 ? 0 : Math.PI)) * g.stride);
            x.box(d, 0, -leg, 0, 2.4, leg, 2.4);
            x.out();
        }
        x.in(0, leg, 0);
        x.box(c, 0, 0, 0, f.w, f.h * (1 + x.sn(3, .02)), f.len);
        if (f.mane != null) x.box((f.lit ? lit(f.mane) : m(f.mane)).fade(f.alpha), 0, -.5, f.len / 2 - 3, f.w + 2, f.h + 2, 6);
        x.in(0, f.h - 1, f.len / 2).rx(g.head);
        x.box(c, 0, -2, 3, 6, 6, 5); x.box(d, 0, -2, 7, 3, 3, 4);
        for (int e = -1; e <= 1; e += 2) { x.box(lit(f.eye).fade(f.alpha), 1.8 * e, 1.4, 5.4, 1.2, 1.2, .6); x.box(d, 2 * e, 4, 2, 2, 2.4, 1); }
        extra.accept(x);
        x.out();
        x.in(0, f.h - 2, -f.len / 2).rx(.9).rz(x.sn(5, .3 * g.wag));
        x.box(d, 0, -f.tail, 0, 2.4, f.tail, 2.4);
        x.out();
        x.out();
    }

    record Look2(String skin, String shirt, String legs, String hair, String eye) {}
    /** Людина в нулі, дивиться в +z. step — розмах ніг, arms — підняті руки (кут). */
    static void man(Pix x, Look2 s, double phase, double step, double arms, double spread, double lean) {
        for (int e = -1; e <= 1; e += 2) { x.in(2 * e, 12, 0).rx(Math.sin(phase) * step * e); x.box(s.legs, 0, -12, 0, 3.9, 12, 4); x.out(); }
        x.in(0, 12, 0).rx(lean);
        x.box(s.shirt, 0, 0, 0, 8, 12, 4);
        for (int e = -1; e <= 1; e += 2) { x.in(6 * e, 11, 0).rx(arms - Math.sin(phase) * step * .8 * e).rz(spread * e); x.box(s.shirt, 0, -6, 0, 4, 7, 4); x.box(s.skin, 0, -11, 0, 3.8, 5, 3.8); x.out(); }
        x.in(0, 12, 0);
        x.box(s.skin, 0, 0, 0, 8, 8, 8); x.box(s.hair, 0, 6.5, -.3, 8.6, 2.2, 8.6); x.box(s.hair, 0, 1, -4, 8.5, 6, 1.2);
        for (int e = -1; e <= 1; e += 2) x.box(lit(s.eye), 2 * e, 3.4, 4, 1.8, 1.4, .6);
        x.out();
        x.out();
    }

    /** Багаття з двома полінами. */
    static void camp(Pix x, double px, double pz, double s) {
        for (int i = 0; i < 2; i++) { x.in(px, i * 3, pz).ry(i * 1.57); x.box("log", 0, 0, 0, 15 * s, 4, 4); x.out(); }
        x.fire(px, 5, pz, s);
    }

    /** Коло з квадратиків на землі. */
    static void ring(Pix x, Mat m, double r, int n, double size, double y) {
        for (int i = 0; i < n; i++) { double a = i * 6.2832 / n; x.in(Math.cos(a) * r, y, Math.sin(a) * r).ry(-a); x.box(m, 0, 0, 0, size, 1.2, size); x.out(); }
    }

    /** Іскри врозтіч від точки; q — поступ 0..1. */
    static void burst(Pix x, String c, int n, double reach, double q, double y, double size) {
        for (int i = 0; i < n; i++) {
            double a = rnd(i, 1) * 6.283, e = rnd(i, 2) * 2.6 - 1;
            x.spark(c, Math.cos(a) * reach * q * (1 - Math.abs(e) * .3), y + e * reach * q * .6 - q * q * 8, Math.sin(a) * reach * q, size * (1 - q * .7));
        }
    }

    /** Висота землі в цьому стовпі відносно речі, у пікселях; де різниця завелика, рівень самої речі. */
    static double ground(Vec3 at, double dx, double dz) {
        ClientLevel l = Minecraft.getInstance().level;
        if (l == null) return 0;
        BlockPos p = BlockPos.containing(at.x + dx / 16, at.y + .1, at.z + dz / 16);
        for (int d = 0; d <= 4; d++) for (int s = 1; s >= -1; s -= 2) {
            BlockPos q = p.above(d * s);
            if (solid(l, q.below()) && !solid(l, q)) return (q.getY() - at.y) * 16;
        }
        return Double.NaN;
    }
    private static boolean solid(ClientLevel l, BlockPos p) { return !l.getBlockState(p).getCollisionShape(l, p).isEmpty() && l.getBlockState(p).isCollisionShapeFullBlock(l, p); }
    static BlockState under(Vec3 at, double dx, double dz, double y) { return Minecraft.getInstance().level.getBlockState(BlockPos.containing(at.x + dx / 16, at.y + y / 16 - .5, at.z + dz / 16)); }

    /** Напис обличчям до гравця на темній дощечці. */
    static void label(Pix x, Component c, double y, double k, int color) {
        Minecraft mc = Minecraft.getInstance();
        var lines = mc.font.split(c, 150);
        x.in(0, y, 0);
        x.ps.mulPose(mc.gameRenderer.getMainCamera().rotation());
        x.ps.scale((float) (.4 * k), (float) (-.4 * k), (float) (.4 * k));
        for (int i = 0; i < lines.size(); i++) {                 // тло окремо й трохи далі, інакше воно з'їдає літери
            float w = mc.font.width(lines.get(i)), y0 = (i - lines.size()) * 10;
            mc.font.drawInBatch(" ".repeat((int) Math.ceil(w / 4)), -w / 2, y0, color, false, x.ps.last().pose(), x.buf, Font.DisplayMode.NORMAL, 0x90180c14, 0xf000f0);
            x.ps.pushPose(); x.ps.translate(0, 0, 1);
            mc.font.drawInBatch(lines.get(i), -w / 2, y0, color, false, x.ps.last().pose(), x.buf, Font.DisplayMode.NORMAL, 0, 0xf000f0);
            x.ps.popPose();
        }
        x.out();
    }

    /** Повертає сцену обличчям до гравця лише навколо вертикалі. */
    static double face(Vec3 at) { Vec3 d = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(at); return Math.atan2(d.x, d.z); }

    static void sound(Vec3 at, SoundEvent s, double volume, double pitch) { Minecraft.getInstance().level.playLocalSound(at.x, at.y, at.z, s, SoundSource.BLOCKS, (float) volume, (float) pitch, false); }

    static double body(LivingEntity m, float pt) { return -Math.toRadians(net.minecraft.util.Mth.rotLerp(pt, m.yBodyRotO, m.yBodyRot)); }
    /** Крок справжньої істоти для нашої моделі. */
    static Gait walk(LivingEntity m, float pt, double lie, double head) { return new Gait(m.walkAnimation.position(pt) * .66, m.walkAnimation.speed(pt) * .9, lie, head, 1); }

    private Kit() {}
}
