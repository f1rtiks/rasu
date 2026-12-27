package ua.rasy.client.gfx;

import java.util.Arrays;

/** Невелике полотно в пам'яті: прямокутники, прозорість, зсув і масштаб. На ньому малюється весь інтерфейс раси. */
public final class Px {
    public final int w, h;
    final int[] a;
    /** Множник прозорості для наступних фігур. */
    public double alpha = 1;
    private double ox, oy, sx = 1, sy = 1;
    /** Маска: малюємо лише там, де true. */
    private boolean[] clip;

    public Px(int w, int h) { this.w = w; this.h = h; a = new int[w * h]; }

    public void clear() { Arrays.fill(a, 0); }

    public Px at(double ox, double oy) { this.ox = ox; this.oy = oy; return this; }

    public Px scale(double sx, double sy) { this.sx = sx; this.sy = sy; return this; }

    public Px reset() { ox = oy = 0; sx = sy = 1; alpha = 1; clip = null; return this; }

    void clip(boolean[] m) { clip = m; }

    /** Прямокутник у поточному масштабі, без округлення координат. */
    void f(int color, double x, double y, double rw, double rh) {
        int al = (int) Math.round((color >>> 24) * alpha);
        if (al <= 0) return;
        int x0 = (int) Math.round(ox + x * sx), y0 = (int) Math.round(oy + y * sy);
        int x1 = (int) Math.round(ox + (x + rw) * sx), y1 = (int) Math.round(oy + (y + rh) * sy);
        if (x1 < x0) { int k = x0; x0 = x1; x1 = k; }       // дзеркальний малюнок
        if (x0 < 0) x0 = 0;
        if (y0 < 0) y0 = 0;
        if (x1 > w) x1 = w;
        if (y1 > h) y1 = h;
        if (x0 >= x1) return;
        int c = al << 24 | color & 0xFFFFFF;
        for (int j = y0; j < y1; j++) {
            int i = j * w + x0, end = j * w + x1;
            if (al == 255 && clip == null) { Arrays.fill(a, i, end, c); continue; }
            for (; i < end; i++) if (clip == null || clip[i]) a[i] = over(c, a[i]);
        }
    }

    static int over(int s, int d) {
        int sa = s >>> 24;
        if (sa == 255) return s;
        if (sa == 0) return d;
        int da = (d >>> 24) * (255 - sa) / 255, oa = sa + da;
        int r = ((s >> 16 & 255) * sa + (d >> 16 & 255) * da) / oa;
        int g = ((s >> 8 & 255) * sa + (d >> 8 & 255) * da) / oa;
        int b = ((s & 255) * sa + (d & 255) * da) / oa;
        return oa << 24 | r << 16 | g << 8 | b;
    }

    /** Копіює шматок іншого полотна без згладжування. */
    void img(Px s, double x, double y, double iw, double ih, double dx, double dy, double dw, double dh) {
        double X = ox + dx * sx, Y = oy + dy * sy, W = dw * sx, H = dh * sy;
        int x0 = Math.max(0, (int) Math.round(X)), x1 = Math.min(w, (int) Math.round(X + W));
        int y0 = Math.max(0, (int) Math.round(Y)), y1 = Math.min(h, (int) Math.round(Y + H));
        for (int j = y0; j < y1; j++) {
            int v = (int) (y + (j + .5 - Y) / H * ih);
            if (v < 0 || v >= s.h) continue;
            for (int i = x0; i < x1; i++) {
                int u = (int) (x + (i + .5 - X) / W * iw), o = j * w + i;
                if (u < 0 || u >= s.w || clip != null && !clip[o]) continue;
                int c = s.a[v * s.w + u];
                if (alpha < 1) c = (int) ((c >>> 24) * alpha) << 24 | c & 0xFFFFFF;
                a[o] = over(c, a[o]);
            }
        }
    }

    void img(Px s, double dx, double dy) { img(s, 0, 0, s.w, s.h, dx, dy, s.w, s.h); }
}
