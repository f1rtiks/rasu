package ua.rasy.client.gfx;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Двадцять рас: тексти, кольори, піктограми, квести й побудова дерева з assets/rasy/ui/races.json. */
public final class Races {
    public record Trunk(int a, int b, double[][] path) {}
    public record Root(double w, double[][] path) {}
    /** Назва гілки на дереві; x, y у пікселях екрана 1600×900. */
    public record Label(String name, int x, int y) {}
    public record Quest(String name, String text, String[] steps, String reward) {}
    /** up — орб, з якого росте навичка, або -1, якщо вона росте з іншої навички upNode. */
    public record Node(String id, String name, String branch, boolean spell, int tier, int x, int y, int up, String upNode,
                       String text, String[] levels, String[] icon, double[][] path) {}

    public static final class Race {
        public int index, color, width;
        public String name, tag, about, story;
        public String[] icon;
        public String[][] plus, minus;
        public String[] tiers;
        boolean night;
        double[] fall;
        public int[] orbX, orbY;
        int[] fallColor, parent, toast;
        Art.Theme theme;
        public Trunk[] trunk;
        Root[] roots;
        public Quest[] quests;
        public Node[] nodes;
        public Label[] labels;

        public Node node(String id) { for (Node n : nodes) if (n.id.equals(id)) return n; return null; }
    }

    public static final Race[] ALL;

    static {
        JsonObject o;
        try (Reader in = new InputStreamReader(Objects.requireNonNull(Races.class.getResourceAsStream("/assets/rasy/ui/races.json")), StandardCharsets.UTF_8)) {
            o = JsonParser.parseReader(in).getAsJsonObject();
        } catch (IOException e) { throw new UncheckedIOException(e); }
        JsonArray rs = o.getAsJsonArray("races");
        ALL = new Race[rs.size()];
        for (int i = 0; i < ALL.length; i++) ALL[i] = race(rs.get(i).getAsJsonObject(), i);
    }

    private interface F<T> { T a(JsonElement e); }

    private static <T> T[] map(JsonArray a, java.util.function.IntFunction<T[]> mk, F<T> f) {
        T[] r = mk.apply(a.size());
        for (int i = 0; i < r.length; i++) r[i] = f.a(a.get(i));
        return r;
    }

    private static double[][] path(JsonArray a) {
        return map(a, double[][]::new, e -> new double[]{e.getAsJsonArray().get(0).getAsDouble(), e.getAsJsonArray().get(1).getAsDouble()});
    }

    private static String[] strings(JsonElement a) { return map(a.getAsJsonArray(), String[]::new, JsonElement::getAsString); }

    static int color(String s) { return 0xFF000000 | Integer.parseInt(s.length() == 4 ? "" + s.charAt(1) + s.charAt(1) + s.charAt(2) + s.charAt(2) + s.charAt(3) + s.charAt(3) : s.substring(1), 16); }

    private static int[] colors(JsonElement a) { return Arrays.stream(strings(a)).mapToInt(Races::color).toArray(); }

    private static String s(JsonObject o, String k) { return o.get(k).getAsString(); }

    private static int n(JsonObject o, String k) { return o.get(k).getAsInt(); }

    private static String[][] pairs(String v, String by) {
        return Arrays.stream(v.split(";")).map(q -> { String[] p = q.split(by, 2); return p.length == 2 ? p : new String[]{p[0], ""}; }).toArray(String[][]::new);
    }

    private static Race race(JsonObject o, int i) {
        Race r = new Race();
        r.index = i;
        r.name = s(o, "n"); r.color = color(s(o, "c")); r.tag = s(o, "tag"); r.about = s(o, "d"); r.story = s(o, "h");
        r.plus = pairs(s(o, "p"), "\\|"); r.minus = pairs(s(o, "m"), "\\|");
        r.tiers = strings(o.get("t"));
        r.icon = strings(o.get("i"));
        r.night = o.get("night").getAsBoolean();
        JsonArray f = o.getAsJsonArray("f"), sz = f.get(3).getAsJsonArray(), th = o.getAsJsonArray("theme"), src = o.getAsJsonArray("src");
        r.fall = new double[]{f.get(0).getAsDouble(), f.get(1).getAsDouble(), sz.get(0).getAsDouble(), sz.get(1).getAsDouble()};
        r.fallColor = colors(f.get(2));
        r.theme = new Art.Theme(th.get(0).getAsString(), color(th.get(1).getAsString()), color(th.get(2).getAsString()), color(th.get(3).getAsString()),
                colors(th.get(4)), th.get(5).getAsInt(), th.get(6).getAsInt());
        r.toast = new int[]{src.get(0).getAsInt(), src.get(1).getAsInt()};
        r.width = n(o, "w");
        double[][] orb = path(o.getAsJsonArray("orb"));
        r.orbX = Arrays.stream(orb).mapToInt(p -> (int) p[0]).toArray();
        r.orbY = Arrays.stream(orb).mapToInt(p -> (int) p[1]).toArray();
        r.parent = new int[5];
        for (int j = 0; j < 5; j++) r.parent[j] = o.getAsJsonArray("tp").get(j).getAsInt();
        r.trunk = map(o.getAsJsonArray("trunk"), Trunk[]::new, e -> { JsonObject q = e.getAsJsonObject(); return new Trunk(n(q, "a"), n(q, "b"), path(q.getAsJsonArray("p"))); });
        r.roots = map(o.getAsJsonArray("roots"), Root[]::new, e -> { JsonObject q = e.getAsJsonObject(); return new Root(q.get("w").getAsDouble(), path(q.getAsJsonArray("p"))); });
        r.quests = map(o.getAsJsonArray("quests"), Quest[]::new, e -> { JsonObject q = e.getAsJsonObject(); return new Quest(s(q, "n"), s(q, "d"), strings(q.get("s")), s(q, "r")); });
        r.nodes = map(o.getAsJsonArray("nodes"), Node[]::new, e -> {
            JsonObject q = e.getAsJsonObject();
            return new Node(s(q, "id"), s(q, "n"), s(q, "b"), n(q, "k") == 1, n(q, "t"), n(q, "x"), n(q, "y"), n(q, "up"), s(q, "upn"),
                    s(q, "d"), strings(q.get("lv")), strings(q.get("i")), path(q.getAsJsonArray("p")));
        });
        r.labels = !o.has("labels") ? new Label[0] : map(o.getAsJsonArray("labels"), Label[]::new, e -> { JsonArray q = e.getAsJsonArray(); return new Label(q.get(0).getAsString(), q.get(1).getAsInt(), q.get(2).getAsInt()); });
        return r;
    }

    private Races() {}
}
