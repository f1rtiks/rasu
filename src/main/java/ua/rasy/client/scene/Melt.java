package ua.rasy.client.scene;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.*;
import ua.rasy.client.scene.Pix.Mat;
import ua.rasy.client.scene.Props.Prop;

import static ua.rasy.client.scene.Pix.*;

/**
 * Як зникає річ квесту. Будь-яка модель розпадається на шматки власних коробок: виконано — шматки розжарюються кольором раси
 * й летять у руку гравця, провалено — сіріють і осипаються в землю, просто минулося — здіймаються й гаснуть.
 */
final class Melt {
    static final int QUIET = 0, WON = 1, LOST = 2;
    /** Кольори рас за номером: два відтінки. */
    static final String[][] HUE = {{"#ff2036", "#8a1020"}, {"#8fd45a", "#ffb0dc"}, {"#c98aff", "#8fdcff"}, {"#9fb4d0", "#e8f0ff"}, {"#c4d45a", "#8a9440"}, {"#8fdcff", "#ffffff"}, {"#ff6ab4", "#ffb03a"}, {"#5ad8ba", "#e89c7c"},
            {"#b4f03a", "#ffc53a"}, {"#ffc85a", "#ff8a3a"}, {"#ff9a3c", "#fff0a0"}, {"#ffd0a0", "#e8e8f0"}, {"#5aa8ff", "#ffffff"}, {"#ffe08a", "#ffffff"}, {"#fff27a", "#9ad8ff"}, {"#b8a4ff", "#8affff"}, {"#8a9cff", "#fff6c8"}, {"#dfe8ff", "#8fa8d0"},
            {"#d65aff", "#5affc8"}, {"#ff7a2a", "#ffd84a"}};
    private static final String[] PLAIN = {"#fff2c8", "#c8d8ff"};

    private final int how, kin, owner;
    private final Matrix4f root = new Matrix4f(), back = new Matrix4f();
    private Vec3 to = new Vec3(0, 40, 0);
    private double q;
    private int nth;

    Melt(int how, int kin, int owner) { this.how = how; this.kin = kin; this.owner = owner; }

    static String[] hue(int kin) { return kin < 0 || kin >= HUE.length ? PLAIN : HUE[kin]; }

    double q() { return q; }

    void tick(Prop p, ClientLevel l) {
        if (p.gone == 1) Kit.sound(p.at(1), how == LOST ? net.minecraft.sounds.SoundEvents.DEEPSLATE_BREAK : net.minecraft.sounds.SoundEvents.AMETHYST_CLUSTER_BREAK, .7, how == LOST ? .5 : 1.1);
        if (how == WON && p.gone == 30) Kit.sound(p.at(1), net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.4);
    }

    /** Перед малюнком: де корінь речі й куди летіти. */
    void start(PoseStack ps, Vec3 at, float pt, int gone) {
        q = cl((gone + pt) / 38);
        nth = 0;
        root.set(ps.last().pose());
        root.invert(back);
        Entity e = net.minecraft.client.Minecraft.getInstance().level.getEntity(owner);
        if (e != null) to = e.getPosition(pt).add(0, e.getBbHeight() * .6, 0).subtract(at).scale(16);
    }

    void box(Pix x, Mat m, double bx, double by, double bz, double w, double h, double d) {
        int a = parts(w), b = parts(h), c = parts(d);
        Matrix4f local = new Matrix4f(back).mul(x.ps.last().pose());
        for (int i = 0; i < a; i++) for (int j = 0; j < b; j++) for (int k = 0; k < c; k++) {
            double cx = bx + ((i + .5) / a - .5) * w, cy = by + (j + .5) * h / b, cz = bz + ((k + .5) / c - .5) * d;
            Vector3f r = local.transformPosition((float) cx, (float) cy, (float) cz, new Vector3f());
            piece(x, m, local, r, cx, cy, cz, w / a, h / b, d / c, nth++);
        }
    }

    private static int parts(double v) { return Mth.clamp((int) java.lang.Math.round(v / 5), 1, 4); }

    private void piece(Pix x, Mat m, Matrix4f local, Vector3f r, double cx, double cy, double cz, double w, double h, double d, int n) {
        double r0 = rnd(n, 11), r1 = rnd(n, 12), r2 = rnd(n, 13), r3 = rnd(n, 14), px = r.x, py = r.y, pz = r.z, size, turn, tilt;
        if (how == LOST) {
            double e = cl((q - .22 * cl(r.y / 60) - .2 * r0) / .42), sink = cl((q - .7) / .3);
            py -= java.lang.Math.min(java.lang.Math.max(0, r.y - 2), e * e * 110) + sink * 8;
            px += (r1 - .5) * 26 * e; pz += (r2 - .5) * 26 * e;
            size = 1 - sink; turn = e * 2 * r3; tilt = e * 3 * (r0 - .5);
            m = new Mat(m.tex(), mix(m.r(), 92, q), mix(m.g(), 84, q), mix(m.b(), 80, q), false, m.alpha());
        } else {
            double e = cl((q - .42 * (1 - cl(r.y / 64)) - .12 * r0) / .44), g = e * e, a = r1 * 6.283 + e * 3, wave = java.lang.Math.sin(e * 3.14) * 16;
            if (how == WON) { px += (to.x - px) * g; py += (to.y - py) * g; pz += (to.z - pz) * g; } else py += g * 40;
            px += java.lang.Math.cos(a) * wave; py += wave * .7; pz += java.lang.Math.sin(a) * wave;
            size = 1 - e * (how == WON ? .92 : 1); turn = e * 6; tilt = e * 5 * r2;
            if (e >= 1) return;
            if (how == WON && e > .93) return;          // шматок уже в руці
            if (e > .25 + r2 * .3) m = lit(hue(kin)[r3 > .35 ? 0 : 1]);
        }
        if (size < .03) return;
        x.ps.pushPose();
        x.ps.last().pose().set(root).translate((float) px, (float) py, (float) pz).rotateY((float) turn).rotateX((float) tilt).scale((float) size).translate(-r.x, -r.y, -r.z).mul(local);
        x.solid(m, cx, cy - h / 2, cz, w, h, d);
        x.ps.popPose();
    }

    private static int mix(int a, int b, double k) { return (int) (a + (b - a) * cl(k * 1.6)); }
}
