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
import ua.rasy.client.scene.Props.Prop;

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
            if (solid(l, q.below()) && !solid(l, q)) return (q.getY() - at.y) * 16 + snow(l.getBlockState(q));
        }
        return Double.NaN;
    }
    /** Скільки пікселів снігу лежить на землі. */
    private static double snow(BlockState s) { return s.is(net.minecraft.world.level.block.Blocks.SNOW) ? s.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) * 2 : 0; }
    private static boolean solid(ClientLevel l, BlockPos p) { return !l.getBlockState(p).getCollisionShape(l, p).isEmpty() && l.getBlockState(p).isCollisionShapeFullBlock(l, p); }
    static BlockState under(Vec3 at, double dx, double dz, double y) { return Minecraft.getInstance().level.getBlockState(BlockPos.containing(at.x + dx / 16, at.y + y / 16 - .5, at.z + dz / 16)); }

    /** Напис обличчям до гравця на темній дощечці. */
    static void label(Pix x, Component c, double y, double k, int color) {
        Minecraft mc = Minecraft.getInstance();
        var lines = mc.font.split(c, 150);
        x.in(0, y, 0);
        x.ps.mulPose(mc.gameRenderer.getMainCamera().rotation());
        x.ps.scale((float) (.4 * k), (float) (-.4 * k), (float) (.4 * k));
        float wide = 0;
        for (var l : lines) wide = Math.max(wide, mc.font.width(l));
        // дощечка: чорний обідок, рамка кольору напису, темне тло; кожен шар трохи ближче до ока
        double w = wide + 10, h = lines.size() * 10 + 5, top = -lines.size() * 10 - 3.5;
        plank(x, 0xFF000000, -w / 2 - 1, top, w + 2, h, 0); plank(x, 0xFF000000, -w / 2, top - 1, w, h + 2, 0);
        plank(x, 0xFF000000 | shade(color, .55), -w / 2, top, w, h, .1); plank(x, 0xFF000000 | shade(color, .13), -w / 2 + 1, top + 1, w - 2, h - 2, .2);
        plank(x, 0xFF000000 | color, -w / 2 + 2, top, w - 4, 1, .2);
        for (int i = 0; i < 3; i++) { plank(x, 0xFF000000, -3 + i, top + h + i, 6 - 2 * i, 1, .05); if (i < 2) plank(x, 0xFF000000 | shade(color, .55), -2 + i, top + h + i, 4 - 2 * i, 1, .1); }
        for (int i = 0; i < lines.size(); i++) {
            x.ps.pushPose(); x.ps.translate(0, 0, 1);
            mc.font.drawInBatch(lines.get(i), -mc.font.width(lines.get(i)) / 2f, (i - lines.size()) * 10, color, false, x.ps.last().pose(), x.buf, Font.DisplayMode.NORMAL, 0, 0xf000f0);
            x.ps.popPose();
        }
        x.out();
    }

    private static int shade(int c, double k) { return (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k); }
    private static void plank(Pix x, int c, double l, double t, double w, double h, double z) {
        var v = x.buf.getBuffer(net.minecraft.client.renderer.RenderType.textBackground());
        var m = x.ps.last().pose();
        float a = (float) l, b = (float) t, r = (float) (l + w), d = (float) (t + h), q = (float) z;
        v.addVertex(m, a, b, q).setColor(c).setLight(0xf000f0); v.addVertex(m, a, d, q).setColor(c).setLight(0xf000f0); v.addVertex(m, r, d, q).setColor(c).setLight(0xf000f0); v.addVertex(m, r, b, q).setColor(c).setLight(0xf000f0);
    }

    /** Повертає сцену обличчям до гравця лише навколо вертикалі. */
    static double face(Vec3 at) { Vec3 d = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(at); return Math.atan2(d.x, d.z); }

    static void sound(Vec3 at, SoundEvent s, double volume, double pitch) { Minecraft.getInstance().level.playLocalSound(at.x, at.y, at.z, s, SoundSource.BLOCKS, (float) volume, (float) pitch, false); }

    static double body(LivingEntity m, float pt) { return -Math.toRadians(net.minecraft.util.Mth.rotLerp(pt, m.yBodyRotO, m.yBodyRot)); }
    /** Крок справжньої істоти для нашої моделі. */
    static Gait walk(LivingEntity m, float pt, double lie, double head) { return new Gait(m.walkAnimation.position(pt) * .66, m.walkAnimation.speed(pt) * .9, lie, head, 1); }

    // ── механізми ──────────────────────────────────────────────────────────

    /** Шестерня у площині xy, вісь по z. */
    static void gear(Pix x, Mat c, double r, int n, double th, double turn) {
        x.in(0, 0, 0).rz(turn);
        x.box(c, 0, -r * .72, 0, r * 1.44, r * 1.44, th);
        x.in(0, 0, 0).rz(.785); x.box(c, 0, -r * .72, 0, r * 1.44, r * 1.44, th * .96); x.out();
        for (int i = 0; i < n; i++) { x.in(0, 0, 0).rz(i * 6.2832 / n); x.box(c, 0, r * .74, 0, r * .34, r * .36, th); x.out(); }
        x.box("iron", 0, -r * .2, 0, r * .4, r * .4, th + 2);
        x.out();
    }

    /** Кружало з поділками обличчям до +z; зелена зона від from до to частини кола. */
    static void dial(Pix x, double r, double from, double to, double at, String hand) {
        x.box("dark", 0, -r - 2, -1.6, r * 1.5, r * 2 + 4, 2); x.box("dark", 0, -r * .75, -1.6, r * 2 + 4, r * 1.5, 2);
        for (int i = 0; i < 32; i++) {
            double q = i / 32.0; boolean ok = q >= from && q <= to;
            x.in(0, 0, 0).rz(-q * 6.2832); x.box(ok ? lit("#4aff6a") : m("#c9b48a"), 0, r - 3.4, .2, ok ? 3 : 1.6, 3.4, 1.2); x.out();
        }
        hand(x, at, r * .82, hand, 1.4);
        x.box("gold", 0, -1.4, 1.2, 2.8, 2.8, 2);
    }
    static void hand(Pix x, double at, double r, String c, double z) { x.in(0, 0, z).rz(-at * 6.2832); x.box(lit(c), 0, -2, 0, 1.6, r + 2, .8); x.out(); }

    /** Стає перед гравцем: dx ліворуч, dy вгору, dz уперед. Закривати одним out(). */
    static Pix before(Prop p, Pix x, float pt, double dx, double dy, double dz) {
        double a = p.entity() == null ? 0 : -Math.toRadians(p.entity().getViewYRot(pt));
        x.in(0, 0, 0).ry(a);
        x.ps.translate(dx, dy, dz);
        return x;
    }

    /** Чотири сторони: та, що дивиться на гравця, коли річ з'явилася. Далі не крутиться. */
    static double turn(Prop p) { if (p.turn == 0) p.turn = Math.round(face(p.now.at()) / 1.5708) * 1.5708 + 6.2832; return p.turn; }
    /** 0 або пів оберта: лицем до гравця, коли річ стоїть уздовж x. */
    static double flip(Prop p) { return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().z < p.now.at().z ? Math.PI : 0; }

    /** Тріщини на передній стінці: що менше ціле, то більше. */
    static void cracks(Pix x, double w, double h, double z, double whole) {
        for (int i = 0; i < 9; i++) if (rnd(i, 7) > whole * 1.25) { x.in((rnd(i, 1) - .5) * w, rnd(i, 2) * h, z).rz(rnd(i, 3) * 3); x.box("#0c0808", 0, 0, 0, 1.4, 4 + rnd(i, 4) * 8, .6); x.box(lit("#ff7a2a").fade(.8), 0, 1, .1, .7, 3 + rnd(i, 4) * 5, .6); x.out(); }
    }

    /** Клуби, що летять угору: дим або пара. */
    static void smoke(Pix x, String c, int n, double px, double py, double pz, double w, double h, double f, double k) {
        for (int i = 0; i < n; i++) { double q = x.loop(i, f); x.in(px + (rnd(i, 1) - .5) * w * (.4 + q), py + q * h, pz + (rnd(i, 2) - .5) * w * (.4 + q)).ry(i); double s = (2 + 5 * q) * k; x.box(m(c).fade((1 - q) * .75), 0, 0, 0, s, s, s); x.out(); }
    }

    /** Колір розпеченого металу: 0 холодний, .3 вишневий, .6 помаранчевий, .8 жовтий, 1 білий. */
    static Mat hot(double h) {
        double[][] c = {{0x6e, 0x70, 0x78}, {0x8a, 0x1c, 0x14}, {0xff, 0x6a, 0x12}, {0xff, 0xc4, 0x3a}, {0xff, 0xf6, 0xdc}};
        double[] at = {0, .32, .62, .82, 1};
        h = Pix.cl(h);
        int i = 0; while (i < 3 && h > at[i + 1]) i++;
        double q = Pix.cl((h - at[i]) / (at[i + 1] - at[i]));
        int v = 0; for (int j = 0; j < 3; j++) v = v << 8 | (int) (c[i][j] + (c[i + 1][j] - c[i][j]) * q) & 0xf8;
        String s = String.format("#%06x", v);
        return h > .14 ? lit(s) : m(s);
    }

    /** Ламана блискавка від точки до точки; розгалуження тонші. */
    static void bolt(Pix x, String c, Vec3 a, Vec3 b, double w, int seed, double k) {
        if (k < .03) return;
        int n = 9;
        double len = Math.min(26, b.subtract(a).length() * .055);
        Vec3 was = a;
        for (int i = 1; i <= n; i++) {
            Vec3 to = a.lerp(b, i / (double) n);
            if (i < n) to = to.add((rnd(i + seed, 1) - .5) * 2 * len, (rnd(i + seed, 2) - .5) * len, (rnd(i + seed, 3) - .5) * 2 * len);
            x.line(lit("#ffffff").fade(k), was, to, w); x.line(lit(c).fade(k * .45), was, to, w * 2.6);
            if (i % 3 == 2) x.line(lit(c).fade(k * .8), to, to.add((rnd(i + seed, 4) - .5) * 6 * len, Math.signum(b.y - a.y) * 4 * len, (rnd(i + seed, 5) - .5) * 6 * len), w * .5);
            was = to;
        }
        x.glow(c, b.x, b.y, b.z, 60 + w * 14, k);
    }
    /** Чи це річ самого гравця, коли він дивиться власними очима. */
    static boolean eyes(Prop p) { return p.mine() && Minecraft.getInstance().options.getCameraType().isFirstPerson(); }
    /** Точка at речі в пікселях відносно істоти, на якій вона тримається. */
    static Vec3 rel(Prop p, float pt) { return p.now.at().subtract(p.at(pt)).scale(16); }

    /** Стає на небі в напрямку d за dist пікселів від точки (0, up, 0), лицем до неї: x праворуч для того, хто дивиться. */
    static Pix aloft(Pix x, Vec3 d, double up, double dist) { return x.in(d.x * dist, up + d.y * dist, d.z * dist).ry(Math.atan2(-d.x, -d.z)).rx(Math.asin(d.y)); }
    /** Разова подія цього виду поруч. */
    static Prop cue(int kind, Vec3 at, double d) { for (Prop p : Props.CUES) if (p.now.kind() == kind && p.now.at().distanceTo(at) < d) return p; return null; }
    /** Кругле тіло зі шарів; кольори шарів згори вниз, повторюються. */
    static void orb(Pix x, double r, double turn, int n, IntFunction<Mat> c) {
        x.in(0, 0, 0).ry(turn);
        for (int i = 0; i < n; i++) {
            double h = 2 * r / n, y = r - h * (i + 1), w = 2 * Math.sqrt(Math.max(.04, 1 - Math.pow((y + h / 2) / r, 2))) * r;
            for (int e = 0; e < 2; e++) { x.in(0, 0, 0).ry(e * .7854); x.box(c.apply(i), 0, y + e * .02 * r, 0, w * .92, h, w * .92); x.out(); }
        }
        x.out();
    }
    /** Малюнок із рядків: # і цифри — кольори, квадратики на площині z. */
    static void glyph(Pix x, String[] rows, double s, double z, IntFunction<Mat> c) {
        int h = rows.length;
        for (int j = 0; j < h; j++) for (int i = 0; i < rows[j].length(); i++) { char q = rows[j].charAt(i); if (q != '.') x.box(c.apply(q == '#' ? 0 : q - '0'), (i - (rows[j].length() - 1) / 2.0) * s, (h / 2.0 - j - 1) * s, z, s, s, .8); }
    }

    private Kit() {}
}
