package ua.rasy.client.gfx;

import java.util.*;

/** Розкладка заклять в оверлеї: скільки в ряд, яка сітка і як щільно скласти монети навколо зайнятих місць. */
final class Rows {
    /** Найменша відстань між серединами двох монет. */
    private static final double COIN = 18.6;
    private static final Map<String, double[][]> MEMO = new HashMap<>();

    /** Найрівніша сітка на count комірок {стовпці, рядки}: якомога менше порожніх місць і пропорції ближчі до ratio. */
    static int[] grid(int count, int lo, int hi, double ratio) {
        int best = lo;
        double min = Double.MAX_VALUE;
        for (int c = lo; c <= hi; c++) {
            int r = Math.max(1, ceil(count, c));
            double v = (r * c - count) * .8 + Math.abs(Math.log((double) c / r / ratio)) * 5;
            if (v < min) { min = v; best = c; }
        }
        return new int[]{best, Math.max(1, ceil(count, best))};
    }

    /** Ділить count на ряди з місткостями caps якомога рівніше. */
    static int[] deal(int count, int... caps) {
        int use = 0, sum = 0, left = count;
        while (sum < count && use < caps.length) sum += caps[use++];
        int[] o = new int[use];
        for (int i = 0; i < use; i++) left -= o[i] = i == use - 1 ? left : Math.min(left, Math.min(caps[i], ceil(count * caps[i], sum)));
        return o;
    }

    /** Ряди, не довші за вроджені навички, що займають len пікселів; рядів не більше ніж most. */
    static int[] under(int count, double len, double step, int most) {
        int k = Math.max(3, Math.max((int) Math.floor(len / step + .2), ceil(count, most)));
        int[] caps = new int[Math.max(1, ceil(count, k))];
        Arrays.fill(caps, k);
        return deal(count, caps);
    }

    /** Зсув i-го з k місць навколо середини ряду. */
    static double mid(int i, int k, double step) { return (i - (k - 1) / 2.0) * step; }

    /** count монет якнайближче до кута; busy — зайняті місця {u, v, найменша відстань}. */
    static double[][] corner(int count, List<double[]> busy, int far) {
        return memo("c" + count + "/" + far + key(busy), () -> {
            List<double[]> free = new ArrayList<>(), out = new ArrayList<>();
            for (int u = 11; u <= far; u++) for (int v = 11; v < 150; v++) if (clear(busy, u, v)) free.add(new double[]{u, v, Math.hypot(u, v) + Math.abs(u - v) * .04});
            free.sort(Comparator.<double[]>comparingDouble(p -> p[2]).thenComparingDouble(p -> p[0]));
            for (double[] p : free) {
                if (out.size() >= count) break;
                if (out.stream().allMatch(q -> Math.hypot(q[0] - p[0], q[1] - p[1]) >= COIN)) out.add(p);
            }
            return out.toArray(new double[0][]);
        });
    }

    /** count монет щільно одна до одної навколо точки (cx, cy) у межах box; lean тягне їх ближче до осі з напрямком (ax, ay). */
    static double[][] around(int count, List<double[]> busy, int[] box, double cx, double cy, double ax, double ay, double lean) {
        return memo("a" + count + Arrays.toString(box) + Math.round(cx) + "," + Math.round(cy) + "," + lean + key(busy), () -> {
            List<double[]> free = new ArrayList<>(), all = new ArrayList<>(busy), out = new ArrayList<>();
            for (int x = box[0]; x <= box[2]; x++) for (int y = box[1]; y <= box[3]; y++)
                if (clear(busy, x, y)) free.add(new double[]{x, y, Math.hypot(x - cx, y - cy) + Math.abs((x - cx) * ay - (y - cy) * ax) * lean});
            while (out.size() < count && !free.isEmpty()) {
                double[] best = null;
                double min = Double.MAX_VALUE;
                for (double[] p : free) {
                    int near = 0;       // що більше сусідів торкається, то менше порожнечі
                    for (double[] q : all) if (Math.hypot(q[0] - p[0], q[1] - p[1]) - q[2] < 2) near++;
                    double v = p[2] - Math.min(near, 3) * 3;
                    if (v < min) { min = v; best = p; }
                }
                double[] b = best;
                out.add(b);
                all.add(new double[]{b[0], b[1], COIN});
                free.removeIf(p -> Math.hypot(p[0] - b[0], p[1] - b[1]) < COIN);
            }
            return out.toArray(new double[0][]);
        });
    }

    private static boolean clear(List<double[]> busy, double x, double y) {
        for (double[] q : busy) if (Math.hypot(q[0] - x, q[1] - y) < q[2]) return false;
        return true;
    }

    /** Пошук місць недешевий, а повторюється щокадру. */
    private static double[][] memo(String key, java.util.function.Supplier<double[][]> find) {
        if (MEMO.size() > 64) MEMO.clear();
        double[][] was = MEMO.get(key);
        if (was == null) MEMO.put(key, was = find.get());
        return was;
    }

    private static String key(List<double[]> busy) {
        StringBuilder s = new StringBuilder();
        for (double[] p : busy) s.append('/').append(Math.round(p[0])).append(',').append(Math.round(p[1])).append(',').append(p[2]);
        return s.toString();
    }

    private static int ceil(int a, int b) { return (a + b - 1) / b; }

    private Rows() {}
}
