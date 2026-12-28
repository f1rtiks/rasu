package ua.rasy.client.scene;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.*;
import ua.rasy.client.scene.Pix.Mat;
import ua.rasy.client.scene.Props.Prop;

import static ua.rasy.client.scene.Pix.*;

/**
 * Як зникає річ квесту. Будь-яка модель розпадається на шматки власних коробок: вони осипаються згори донизу й тонуть у землі.
 * Виконано — над купкою здіймаються жаринки кольору раси, провалено — усе сіріє.
 */
final class Melt {
    static final int QUIET = 0, WON = 1, LOST = 2;
    /** Кольори рас за номером: два відтінки. */
    static final String[][] HUE = {{"#ff2036", "#8a1020"}, {"#8fd45a", "#ffb0dc"}, {"#c98aff", "#8fdcff"}, {"#9fb4d0", "#e8f0ff"}, {"#c4d45a", "#8a9440"}, {"#8fdcff", "#ffffff"}, {"#ff6ab4", "#ffb03a"}, {"#5ad8ba", "#e89c7c"},
            {"#b4f03a", "#ffc53a"}, {"#ffc85a", "#ff8a3a"}, {"#ff9a3c", "#fff0a0"}, {"#ffd0a0", "#e8e8f0"}, {"#5aa8ff", "#ffffff"}, {"#ffe08a", "#ffffff"}, {"#fff27a", "#9ad8ff"}, {"#b8a4ff", "#8affff"}, {"#8a9cff", "#fff6c8"}, {"#dfe8ff", "#8fa8d0"},
            {"#d65aff", "#5affc8"}, {"#ff7a2a", "#ffd84a"}};
    private static final String[] PLAIN = {"#fff2c8", "#c8d8ff"};

    private final int how, kin;
    private final Matrix4f root = new Matrix4f(), back = new Matrix4f();
    private double q;
    private int nth;

    Melt(int how, int kin, int owner) { this.how = how; this.kin = kin; }

    static String[] hue(int kin) { return kin < 0 || kin >= HUE.length ? PLAIN : HUE[kin]; }

    double q() { return q; }

    void tick(Prop p, ClientLevel l) {
        if (p.gone == 1) Kit.sound(p.at(1), net.minecraft.sounds.SoundEvents.DEEPSLATE_BREAK, .7, how == LOST ? .5 : .8);
        if (how == WON && p.gone == 30) Kit.sound(p.at(1), net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.4);
    }

    /** Перед малюнком: де корінь речі й куди летіти. */
    void start(PoseStack ps, Vec3 at, float pt, int gone) {
        q = cl((gone + pt) / 38);
        nth = 0;
        root.set(ps.last().pose());
        root.invert(back);
    }

    /** Малює шматок: зсув і частки коробки від 0 до 1, далі наскільки він посірів. */
    interface Bit { void draw(double x, double y, double z, double w, double h, double d, float[] from, float[] to, double grey); }

    void box(Pix x, Mat m, double bx, double by, double bz, double w, double h, double d) {
        split(x, bx, by, bz, w, h, d, (cx, cy, cz, pw, ph, pd, from, to, grey) -> x.solid(new Mat(m.tex(), mix(m.r(), 92, grey), mix(m.g(), 84, grey), mix(m.b(), 80, grey), m.lit() && grey < .3, m.alpha()), cx, cy, cz, pw, ph, pd));
    }

    void split(Pix x, double bx, double by, double bz, double w, double h, double d, Bit bit) {
        int a = parts(w), b = parts(h), c = parts(d);
        Matrix4f local = new Matrix4f(back).mul(x.ps.last().pose());
        for (int i = 0; i < a; i++) for (int j = 0; j < b; j++) for (int k = 0; k < c; k++) {
            double cx = bx + ((i + .5) / a - .5) * w, cy = by + (j + .5) * h / b, cz = bz + ((k + .5) / c - .5) * d;
            Vector3f r = local.transformPosition((float) cx, (float) cy, (float) cz, new Vector3f());
            piece(x, local, r, cx, cy, cz, w / a, h / b, d / c, nth++, new float[]{i / (float) a, j / (float) b, k / (float) c}, new float[]{(i + 1f) / a, (j + 1f) / b, (k + 1f) / c}, bit);
        }
    }

    private static int parts(double v) { return Mth.clamp((int) java.lang.Math.round(v / 5), 1, 4); }

    /** Шматок відривається згори донизу, падає, трохи лежить купкою й тоне в землі. Виконано — лишає свій колір і жаринки кольору раси, провалено — сіріє. */
    private void piece(Pix x, Matrix4f local, Vector3f r, double cx, double cy, double cz, double w, double h, double d, int n, float[] from, float[] to, Bit bit) {
        double r0 = rnd(n, 11), r1 = rnd(n, 12), r2 = rnd(n, 13), r3 = rnd(n, 14);
        double e = cl((q - .22 * cl(r.y / 60) - .2 * r0) / .42), sink = cl((q - .7) / .3);
        double px = r.x + (r1 - .5) * 26 * e, pz = r.z + (r2 - .5) * 26 * e, py = r.y - java.lang.Math.min(java.lang.Math.max(0, r.y - 2), e * e * 110) - sink * 8, size = 1 - sink;
        if (how == WON && n % 4 == 0 && e > .3) { double u = cl((q - .35 - r3 * .25) / .4); if (u > 0 && u < 1) x.ember(root, hue(kin)[n / 4 & 1], px + java.lang.Math.sin(u * 6 + n) * 5, java.lang.Math.max(2, py) + u * 40, pz + java.lang.Math.cos(u * 6 + n) * 5, 2.6 * (1 - u)); }
        if (size < .03) return;
        x.ps.pushPose();
        x.ps.last().pose().set(root).translate((float) px, (float) py, (float) pz).rotateY((float) (e * 2 * r3)).rotateX((float) (e * 3 * (r0 - .5))).scale((float) size).translate(-r.x, -r.y, -r.z).mul(local);
        bit.draw(cx, cy - h / 2, cz, w, h, d, from, to, how == WON ? 0 : q);
        x.ps.popPose();
    }

    static int mix(int a, int b, double k) { return (int) (a + (b - a) * cl(k * 1.6)); }
}
