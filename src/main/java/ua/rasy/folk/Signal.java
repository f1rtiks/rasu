package ua.rasy.folk;

import java.util.function.*;

/** Чекає, доки гравець зробить щось своєю расою: з'їсть злиток, підкине вугілля. Раса каже про це {@link Trail#signal}. */
public class Signal extends Stage {
    private final String what;
    private final int n;
    private Consumer<Run> each = r -> {}, start = r -> {};

    public Signal(String what, int n) { this.what = what; this.n = n; }
    public Signal each(Consumer<Run> f) { each = f; return this; }
    public Signal start(Consumer<Run> f) { start = f; return this; }

    @Override protected void begin(Run r) { start.accept(r); }
    @Override protected void second(Run r) { each.accept(r); }
    @Override protected void cast(Run r, String w) {
        if (!w.equals(what)) return;
        r.s().putInt("n", r.s().getInt("n") + 1);
        if (have(r) >= n) r.next();
    }
    @Override protected int have(Run r) { return r.s().getInt("n"); }
    @Override protected int need(Run r) { return n; }
    @Override protected boolean roams(Run r) { return true; }
}
