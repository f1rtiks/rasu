package ua.rasy.client;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import ua.rasy.RasyNet;

/**
 * Шлях у польоті: завжди пряма від гравця до мети, хай куди він повертає. Окремого маршруту в пам'яті немає, тож лінія не вигинається й не лишається збоку.
 * Лише коли на прямій стоїть гора чи дерево, лінія натягується над ними, як мотузка. Місце u рахується від мети, тому малюнок лінії стоїть на місці, а не їде за гравцем.
 */
final class SkyPath extends LinePath {
    /** Найбільша довжина, наскільки нижче гравця початок, просвіт над перешкодою й крок замірів землі. */
    static final double LONG = 160, UNDER = 4, CLEAR = 3, CELL = 2;

    /** Місце мети за міткою u, мета з висотою, початок лінії, напрям і відстань до мети. */
    private final double base;
    private double tx, ty, tz, px, py, pz, ux = 1, uz, left, drop = Double.NaN;
    /** Скільки лінії видно світом: до мети, до LONG або до краю завантаженого. */
    private double reach;
    /** Підйом над прямою за відстанню до мети: який має бути і який показано зараз. */
    private double[] want = new double[0], lift = new double[0];

    SkyPath(Level level, Vec3 at, int goalX, int goalZ, int deep) {
        super(level, BlockPos.containing(at), at.x, at.z, goalX, goalZ);
        air = true;
        tx = goalX + .5; tz = goalZ + .5; ty = Double.NaN;
        base = Math.hypot(tx - at.x, tz - at.z) + 2000;
        aim(at, 0);
        tick(goalX, goalZ, deep);
    }

    /** Кадр: початок іде за гравцем, підйом плавно доходить до потрібного. */
    void aim(Vec3 at, double dt) {
        double ease = Math.min(1, dt * 6), roof = roof(at.x, at.y, at.z);
        // під деревом чи дахом початок лишається біля гравця, а не вискакує на верх
        double down = roof > at.y + 1 ? -1 : Math.max(-UNDER, Math.min(0, roof + 1.2 - at.y));
        drop = Double.isNaN(drop) ? down : drop + (down - drop) * ease;
        tx += (goalX + .5 - tx) * ease; tz += (goalZ + .5 - tz) * ease;
        px = at.x; py = at.y + drop; pz = at.z;
        left = Math.hypot(tx - px, tz - pz);
        if (left > .01) { ux = (tx - px) / left; uz = (tz - pz) / left; }
        if (!Double.isNaN(ty)) ty += (top - ty) * Math.min(1, dt * 3);
        for (int i = low; i < Math.min(high, lift.length); i++) lift[i] = Double.isNaN(lift[i]) ? want[i] : lift[i] + (want[i] - lift[i]) * ease;
    }

    /** Висота кінця лінії й заміряна частина масивів. */
    private double top;
    private int low, high;

    /** Такт: заміряє землю вздовж прямої й натягує лінію над нею. */
    void tick(int gx, int gz, int deep) {
        goalX = gx; goalZ = gz;
        double g = roof(tx, py, tz);
        // землі біля мети ще не видно: летимо рівно
        top = g < -1e8 ? py : (level.dimensionType().hasCeiling() && deep != RasyNet.Quest.FLAT ? deep : g) + 2;
        if (Double.isNaN(ty)) ty = top;
        int from = (int) Math.floor(Math.max(0, left - LONG) / CELL), to = (int) Math.ceil(left / CELL) + 1;
        if (want.length <= to) {
            int n = want.length;
            want = Arrays.copyOf(want, to + 64); lift = Arrays.copyOf(lift, to + 64);
            Arrays.fill(lift, n, lift.length, Double.NaN);
        }
        // за межами видимого пам'ятати нічого: там лінія починає з чистого
        Arrays.fill(lift, 0, from, Double.NaN); Arrays.fill(lift, to + 1, lift.length, Double.NaN);

        int n = to - from + 1, last = 0;
        double[] h = new double[n + 1], line = new double[n + 1];
        int[] hull = new int[n + 1];
        reach = Math.min(left, LONG);
        for (int i = 0; i < n; i++) {
            double v = (to - i) * CELL, d = left - v;
            line[i] = straight(v);
            h[i] = -1e9;
            if (d < 1) { if (d > -CELL) h[i] = line[i]; continue; }
            double c = crest(tx - ux * v, line[i], tz - uz * v);
            if (c < -1e8 && !known(tx - ux * v, tz - uz * v)) { reach = Math.min(reach, d); n = i; break; }
            h[i] = v == 0 ? line[i] : c + Math.min(CLEAR, Math.min(1 + d * .2, 1.5 + v * .1));
        }
        // над прямою лишаються тільки верхівки, що їй заважають; між ними лінія теж пряма
        for (int i = 0; i < n; i++) {
            double y = i == n - 1 ? Math.max(h[i], line[i]) : h[i];
            if (y < -1e8 || y < line[i] - 1e-6) continue;
            h[i] = y;
            while (last > 1 && (h[hull[last - 1]] - h[hull[last - 2]]) * (i - hull[last - 2]) <= (y - h[hull[last - 2]]) * (hull[last - 1] - hull[last - 2])) last--;
            hull[last++] = i;
        }
        double[] raw = new double[n];
        for (int k = 0; k + 1 < last; k++) for (int i = hull[k]; i <= hull[k + 1]; i++)
            raw[i] = Math.max(0, h[hull[k]] + (h[hull[k + 1]] - h[hull[k]]) * (i - hull[k]) / (hull[k + 1] - hull[k]) - line[i]);
        for (int i = 0; i < n; i++) {
            double m = 0, w = 0;
            for (int a = -3; a <= 3; a++) if (i + a >= 0 && i + a < n) { int k = 4 - Math.abs(a); m += k * raw[i + a]; w += k; }
            want[to - i] = m / w;
        }
        low = to - n + 1; high = to + 1;
        for (int i = from; i < low; i++) want[i] = 0;
    }

    /** Висота прямої на відстані v від мети. */
    private double straight(double v) { double k = left < .01 ? 1 : 1 - v / left; return py + (ty - py) * Math.max(0, Math.min(1, k)); }

    /** Найвище місце під лінією та обабіч неї: крона збоку теж її закриває. */
    private double crest(double x, double y, double z) {
        return Math.max(roof(x, y, z), Math.max(roof(x - uz * 1.5, y, z + ux * 1.5), roof(x + uz * 1.5, y, z - ux * 1.5)));
    }

    /** Де гравець і скільки лінії попереду нього. */
    double here() { return base - left; }
    double reach() { return reach; }

    @Override double end() { return base; }
    @Override double x(double u) { return tx - ux * (base - u); }
    @Override double z(double u) { return tz - uz * (base - u); }
    @Override double turn(double u) { return Math.atan2(uz, ux); }
    @Override double y(double u) {
        double v = Math.max(0, Math.min(left, base - u)), f = v / CELL;
        int i = (int) f;
        double a = lift(i), b = lift(i + 1);
        // біля гравця підйому немає, лінія завжди виходить з-під нього
        return straight(v) + (a + (b - a) * (f - i)) * Math.min(1, (left - v) / 8);
    }
    private double lift(int i) { return i >= lift.length || Double.isNaN(lift[i]) ? 0 : lift[i]; }

    /** Нахил лінії: блоків угору на блок уперед. */
    double slope(double u) { return y(u + .5) - y(u - .5); }

    @Override boolean stale(double from, double to) { return false; }
}
