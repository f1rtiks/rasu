package ua.rasy.client.scene;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.*;
import ua.rasy.client.scene.Moves.Pose;

import java.lang.Math;

/**
 * Не дає кінцям рук тонути в тілі. Після того, як {@link Moves} зібрали позу, кисті, що влізли в тулуб, таз чи голову,
 * відводяться рівно настільки, щоб торкатися їх, а морда не тоне в грудях. Плече й лікоть лишаються щільно до тіла: біля
 * основи рука трохи заходить у тулуб, і це гарніше за розставлені руки. Поправка тягнеться за минулим кадром, тож кисть
 * ковзає по тілу, а не стрибає.
 */
final class Clear {
    /** Наскільки глибоко ще можна: край куба під кутом, якого оком не видно. */
    static final double SLACK = .45;
    private static final double SOFT = .35;
    /** Найбільша швидкість поправки, радіан за секунду: без неї рука смикалась би. */
    private static final double QUICK = 20;
    /** Наскільки неохоче рухається суглоб: спершу згинається лікоть, а плече вбік відходить останнім. */
    private static final double[] ARM = {1.5, 4, 6, 1, 1}, EVEN = {1, 1, 1};
    /** З якої частки передпліччя починаємо стежити й наскільки глибоко там іще можна; до пальців дозвіл сходить нанівець. */
    private static final double FROM = .5, DEEP = 2;

    private record Box(double x, double y, double z, double w, double h, double d) {
        /** Скільки точці йти назовні; від'ємне, коли вона вже зовні. side — бік, з якого росте кінцівка: крізь тіло на другий бік її не ведемо. */
        double depth(Vector3d p, int side) {
            double a = p.x - x, b = p.z - z, in = Math.min(Math.min(w / 2 - Math.abs(a), h / 2 - Math.abs(p.y - y)), d / 2 - Math.abs(b));
            return in <= 0 || side == 0 ? in : Math.min(w / 2 - side * a, d / 2 - Math.abs(b));
        }
        boolean solid() { return Math.min(w, Math.min(h, d)) >= 3; }
    }
    private static final class Bone { String name; Bone up; double[] at, rot; double scale; final List<Box> boxes = new ArrayList<>(); }
    /** Точка кінцівки; loose — дозволена глибина в кожній перешкоді. */
    private record Dot(Bone bone, Vector3d at, double soft, double[] loose) {}
    private record Wall(Bone bone, Box box) {}

    /** Кінцівка: її точки, перешкоди й суглоби, якими можна рухати. */
    private static final class Limb {
        final String key; final int side; final String[] joints; final int[] axes; final double[] heavy; final List<Dot> dots = new ArrayList<>(); final List<Wall> walls = new ArrayList<>();
        Limb(String key, int side, String[] joints, int[] axes) { this.key = key; this.side = side; this.joints = joints; this.axes = axes; heavy = side == 0 ? EVEN : ARM; }
    }

    private static final Map<String, Clear> ALL = new HashMap<>();
    static Clear of(String name) { return ALL.computeIfAbsent(name, Clear::new); }

    private final Map<String, Bone> bones = new LinkedHashMap<>();
    private final List<Limb> limbs = new ArrayList<>();

    private Clear(String name) {
        try (InputStream in = Clear.class.getResourceAsStream("/assets/rasy/rigs/" + name + ".json")) {
            if (in == null) return;
            for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("parts")) {
                JsonObject p = e.getAsJsonObject();
                Bone b = new Bone();
                b.name = p.get("name").getAsString(); b.at = three(p, "at"); b.rot = three(p, "rot"); b.scale = p.has("scale") ? p.get("scale").getAsDouble() : 1;
                b.up = p.get("parent").isJsonNull() ? null : bones.get(p.get("parent").getAsString());
                for (JsonElement c : p.getAsJsonArray("cubes")) { double[] o = three(c.getAsJsonObject(), "o"), s = three(c.getAsJsonObject(), "s"); b.boxes.add(new Box(o[0] + s[0] / 2, o[1] + s[1] / 2, o[2] + s[2] / 2, s[0], s[1], s[2])); }
                bones.put(b.name, b);
            }
        } catch (IOException e) { throw new UncheckedIOException(e); }
        if (!bones.containsKey("body") || !bones.containsKey("head")) return;
        if (bones.get("head").up == bones.get("body")) {
            Limb head = new Limb("head", 0, new String[]{"head", "head", "head"}, new int[]{0, 4, 5});
            for (String n : List.of("head", "jaw")) dots(head, n, 0);
            walls(head, "body", "hips");
            finish(head, true);
        }
        for (String s : List.of("r", "l")) {
            if (!bones.containsKey("arm_" + s) || !bones.containsKey("fore_" + s)) continue;
            Limb arm = new Limb("arm_" + s, s.equals("r") ? -1 : 1, new String[]{"arm_" + s, "arm_" + s, "arm_" + s, "fore_" + s, "fore_" + s}, new int[]{0, 1, 2, 0, 2});
            dots(arm, "fore_" + s, FROM); dots(arm, "hand_" + s, 0);
            walls(arm, "body", "hips", "head", "jaw", "plate0", "hat", "mask");
            finish(arm, false);
        }
    }

    private static double[] three(JsonObject o, String k) { JsonArray a = o.getAsJsonArray(k); return new double[]{a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()}; }

    /** Кути, середини ребер і граней кожної коробки; skip — яку частку згори не чіпати. */
    private void dots(Limb l, String name, double skip) {
        Bone b = bones.get(name);
        if (b == null) return;
        double top = b.boxes.stream().mapToDouble(q -> q.y + q.h / 2).max().orElse(0), low = b.boxes.stream().mapToDouble(q -> q.y - q.h / 2).min().orElse(0);
        for (Box q : b.boxes) if (q.solid() || name.equals("jaw")) {
            int n = Math.max(2, (int) Math.ceil(q.h / 3));
            for (int i = 0; i <= n; i++) for (int X = -1; X <= 1; X++) for (int Z = -1; Z <= 1; Z++) {
                double y = q.y - q.h / 2 + q.h * i / n;
                if (name.equals("head") && Z < 1) continue;                      // потилиця лягає на шию, стежимо лише за мордою
                if (y > top - (top - low) * skip || X == 0 && Z == 0 && i > 0 && i < n) continue;
                l.dots.add(new Dot(b, new Vector3d(q.x + X * q.w / 2, y, q.z + Z * q.d / 2), skip > 0 ? DEEP * (y - low) / ((top - low) * (1 - skip)) : 0, null));
            }
        }
    }

    private void walls(Limb l, String... names) { for (String n : names) { Bone b = bones.get(n); if (b != null) for (Box q : b.boxes) if (q.solid()) l.walls.add(new Wall(b, q)); } }

    /** Що торкається одне одного в самій моделі, те дозволено й далі: шия. */
    private void finish(Limb l, boolean neck) {
        Map<Bone, Matrix4d> at = new HashMap<>();
        Pose rest = new Pose();
        List<Dot> all = new ArrayList<>(l.dots);
        l.dots.clear();
        for (Dot d : all) {
            double[] loose = new double[l.walls.size()];
            for (int i = 0; i < loose.length; i++) loose[i] = SLACK + d.soft + (neck ? Math.max(0, depth(d, l, l.walls.get(i), rest, at)) : 0);
            l.dots.add(new Dot(d.bone, d.at, d.soft, loose));
        }
        limbs.add(l);
    }

    private static Matrix4d place(Bone b, Pose p, Map<Bone, Matrix4d> done) {
        Matrix4d m = done.get(b);
        if (m != null) return m;
        m = b.up == null ? new Matrix4d() : new Matrix4d(place(b.up, p, done));
        double[] a = p.get(b.name);
        if (a == null) m.translate(b.at[0], b.at[1], b.at[2]).rotateZYX(b.rot[2], b.rot[1], b.rot[0]);
        else m.translate(b.at[0] + a[3], b.at[1] + a[4], b.at[2] + a[5]).rotateZYX(b.rot[2] + a[2], b.rot[1] + a[1], b.rot[0] + a[0]).scale(Math.max(.01, a[6]), Math.max(.01, a[7]), Math.max(.01, a[8]));
        if (b.scale != 1) m.scale(b.scale);
        done.put(b, m);
        return m;
    }

    private static double depth(Dot d, Limb l, Wall w, Pose p, Map<Bone, Matrix4d> at) {
        Vector3d v = place(d.bone, p, at).transformPosition(new Vector3d(d.at));
        return w.box.depth(new Matrix4d(place(w.bone, p, at)).invertAffine().transformPosition(v), l.side);
    }

    private static boolean hidden(Bone b, Pose p) { for (; b != null; b = b.up) { double[] a = p.get(b.name); if (a != null && a[6] == 0) return true; } return false; }

    /** Наскільки кожна точка глибше, ніж можна. */
    private static double[] excess(Limb l, Pose p) {
        Map<Bone, Matrix4d> at = new HashMap<>();
        double[] out = new double[l.dots.size()];
        Vector3d v = new Vector3d();
        for (int i = 0; i < l.walls.size(); i++) {
            Wall w = l.walls.get(i);
            if (hidden(w.bone, p)) continue;
            Matrix4d back = new Matrix4d(place(w.bone, p, at)).invertAffine();
            Bone last = null; Matrix4d m = null;
            for (int j = 0; j < out.length; j++) {
                Dot d = l.dots.get(j);
                if (d.bone != last) { last = d.bone; m = new Matrix4d(back).mul(place(last, p, at)); }
                out[j] = Math.max(out[j], w.box.depth(m.transformPosition(d.at, v), l.side) - d.loose[i]);
            }
        }
        return out;
    }

    /** Найбільша глибина, на яку зараз щось заходить; ключ — кінцівка. */
    Map<String, Double> worst(Pose p) { Map<String, Double> r = new LinkedHashMap<>(); for (Limb l : limbs) r.put(l.key, Arrays.stream(excess(l, p)).max().orElse(0)); return r; }

    void fix(Pose p, Moves.State o) {
        for (Limb l : limbs) {
            int n = l.joints.length;
            boolean fresh = !o.clear.containsKey(l.key) || o.dt <= 0;
            double[] d = o.clear.computeIfAbsent(l.key, k -> new double[n * 2]);
            double[] want = Arrays.copyOf(d, n);      // спершу знайдена поправка, далі та, яку видно
            Depths f = e -> { Pose q = p.with(l.joints); for (int i = 0; i < n; i++) q.of(l.joints[i])[l.axes[i]] += e[i] * unit(l.axes[i]); return excess(l, q); };
            solve(want, f, l.heavy, fresh ? 40 : 10);
            if (l.side != 0 && Arrays.stream(f.at(want)).max().orElse(0) > .6) {                 // застрягла між грудьми й мордою: шукаємо шлях збоку
                double[] out = new double[n];
                out[2] = l.side * .9;
                solve(out, f, l.heavy, 20);
                if (cost(f.at(out), out, l.heavy) < cost(f.at(want), want, l.heavy)) want = out;
            }
            for (int i = 0; i < n; i++) {
                double far = want[i] - d[n + i], most = fresh ? 9 : o.dt * QUICK;
                d[i] = want[i];
                d[n + i] += Math.max(-most, Math.min(most, far));
                if (d[n + i] != 0) p.of(l.joints[i])[l.axes[i]] += d[n + i] * unit(l.axes[i]);
            }
        }
    }

    /** Зсув міряємо десятками пікселів, щоб важив стільки ж, як поворот. */
    private static double unit(int axis) { return axis < 3 ? 1 : 10; }

    private interface Depths { double[] at(double[] d); }

    /** Найменший поворот суглобів, за якого ніщо нікуди не заходить (метод Ґаусса — Ньютона). d — поправка минулого кадру, вона ж відповідь. */
    private static void solve(double[] d, Depths f, double[] w, int steps) {
        int n = d.length;
        double[] r = f.at(d);
        double hold = SOFT;
        for (int step = 0; step < steps; step++) {
            double most = 0, turned = 0;
            for (double v : r) most = Math.max(most, v);
            for (double v : d) turned = Math.max(turned, Math.abs(v));
            if (most <= 0 && turned < .002) { Arrays.fill(d, 0); return; }
            double[][] A = new double[n][n + 1];
            for (int i = 0; i < n; i++) { A[i][i] = hold * w[i]; A[i][n] = -SOFT * w[i] * d[i]; }
            if (most > 0) {
                double[][] J = new double[n][];
                for (int i = 0; i < n; i++) { double[] e = d.clone(); e[i] += .01; J[i] = f.at(e); for (int j = 0; j < r.length; j++) J[i][j] = r[j] > 0 ? (J[i][j] - r[j]) / .01 : 0; }
                for (int i = 0; i < n; i++) for (int j = 0; j < r.length; j++) if (r[j] > 0) { A[i][n] -= J[i][j] * r[j]; for (int k = 0; k < n; k++) A[i][k] += J[i][j] * J[k][j]; }
            }
            for (int i = 0; i < n; i++) for (int k = 0; k < n; k++) if (k != i) { double q = A[k][i] / A[i][i]; for (int c = i; c <= n; c++) A[k][c] -= q * A[i][c]; }
            double far = 0;
            for (int i = 0; i < n; i++) far = Math.max(far, Math.abs(A[i][n] / A[i][i]));
            double k = far > .4 ? .4 / far : 1, now = cost(r, d, w);
            double[] e = d.clone();
            for (int i = 0; i < n; i++) e[i] = Math.max(-1.8, Math.min(1.8, d[i] + A[i][n] / A[i][i] * k));
            double[] q = f.at(e);
            if (cost(q, e, w) < now) { System.arraycopy(e, 0, d, 0, n); r = q; hold = Math.max(SOFT, hold / 4); if (now - cost(q, e, w) < .002) return; }
            else hold *= 12;                                                 // крок завеликий: пробуємо обережніший
        }
    }
    private static double cost(double[] r, double[] d, double[] w) { double c = 0; for (double v : r) c += v * v; for (int i = 0; i < d.length; i++) c += SOFT * w[i] * d[i] * d[i]; return c; }

    // ── модель гравця ──────────────────────────────────────────────────────

    private static final Box HEAD = new Box(0, -4, 0, 8, 8, 8), TORSO = new Box(0, 6, 0, 8, 12, 4);

    /** Те саме для рук гравця, коли їх веде наша поза. */
    static void player(PlayerModel<?> m) {
        for (ModelPart arm : List.of(m.rightArm, m.leftArm)) {
            double side = arm == m.rightArm ? -1 : 1;
            double[] d = new double[3];
            Matrix4d head = matrix(m.head, m.head.xRot, m.head.yRot, m.head.zRot).invertAffine(), body = matrix(m.body, m.body.xRot, m.body.yRot, m.body.zRot).invertAffine();
            solve(d, e -> {
                Matrix4d a = matrix(arm, arm.xRot + e[0], arm.yRot + e[1], arm.zRot + e[2]);
                double[] out = new double[27];
                for (int i = 0, y = 0; y < 3; y++) for (int X = -1; X <= 1; X++) for (int Z = -1; Z <= 1; Z++, i++) {
                    Vector3d v = a.transformPosition(new Vector3d(side + X * 2, 7 + y * 1.5, Z * 2));
                    out[i] = Math.max(0, Math.max(HEAD.depth(head.transformPosition(v, new Vector3d()), (int) side), TORSO.depth(body.transformPosition(v, new Vector3d()), (int) side)) - SLACK - (2 - y) * DEEP / 2);
                }
                return out;
            }, EVEN, 10);
            arm.xRot += (float) d[0]; arm.yRot += (float) d[1]; arm.zRot += (float) d[2];
        }
    }
    private static Matrix4d matrix(ModelPart p, double x, double y, double z) { return new Matrix4d().translate(p.x, p.y, p.z).rotateZYX(z, y, x); }
}
