package ua.rasy.folk;

import java.util.function.*;
import net.minecraft.network.chat.Component;

/** Тримати умову стільки секунд поспіль (або разом, якщо loose). */
public class Need extends Stage {
    private final int seconds;
    private final Predicate<Run> test;
    private boolean loose;
    private Consumer<Run> each = r -> {}, start = r -> {};
    private ToIntFunction<Run> have, need;

    public Need(int seconds, Predicate<Run> test) { this.seconds = seconds; this.test = test; }

    public Need loose() { loose = true; return this; }
    public Need each(Consumer<Run> f) { each = f; return this; }
    public Need start(Consumer<Run> f) { start = f; return this; }
    /** Власний лічильник замість секунд. */
    public Need count(ToIntFunction<Run> have, ToIntFunction<Run> need) { this.have = have; this.need = need; return this; }

    @Override protected void begin(Run r) { start.accept(r); }

    @Override
    protected void second(Run r) {
        each.accept(r);
        if (r.stage() != this || !ua.rasy.Quests.data(r.p).getBoolean("active")) return;
        int n = r.s().getInt("n");
        n = test.test(r) ? n + 1 : loose ? n : 0;
        r.s().putInt("n", n);
        if (n >= seconds) r.next();
    }

    @Override protected int have(Run r) { return have != null ? have.applyAsInt(r) : r.s().getInt("n"); }
    @Override protected int need(Run r) { return need != null ? need.applyAsInt(r) : seconds; }
    @Override protected boolean roams(Run r) { return true; }
}
