package ua.rasy.folk;

import java.util.function.*;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.*;
import net.minecraft.world.item.ItemStack;
import ua.rasy.*;

/** Стрілка біжить колом, торкнутися речі треба, коли вона в зеленій зоні. Клієнт рахує стрілку сам за віком речі: {@link #at}. */
public class Dial extends Stage {
    private final int kind, n, period;
    private final double from, to;
    private int misses;
    private Consumer<Run> each = r -> {};
    private BiConsumer<Run, Boolean> hit = (r, ok) -> {};

    /** kind — вид {@link Look}; period — тактів на коло; зона від from до to частини кола. */
    public Dial(int kind, int n, int period, double from, double to) { this.kind = kind; this.n = n; this.period = period; this.from = from; this.to = to; }

    public Dial each(Consumer<Run> f) { each = f; return this; }
    public Dial hit(BiConsumer<Run, Boolean> f) { hit = f; return this; }
    /** Після стількох промахів сходинка починається знову. */
    public Dial misses(int k) { misses = k; return this; }

    /** Де стрілка, 0..1; з кожним влучанням вона швидша. */
    private double at(Run r) { return r.s().getInt("t") % pace(r) / (double) pace(r); }
    private int pace(Run r) { return Math.max(12, period - 3 * have(r)); }

    @Override
    protected void begin(Run r) {
        BlockPos at = Site.near(r.l(), r.p.blockPosition(), 3, 6, r.p.getRandom());
        r.s().putLong("c", at.asLong());
        r.place(at, Rasy.MARK.get().defaultBlockState());
        show(r);
    }

    private void show(Run r) { Look.show(r.p, Look.at(kind, goal(r)).n(pace(r)).v(have(r) / (double) n, from).yaw(to * 100).age(r.s().getInt("t"))); }

    @Override protected void second(Run r) { show(r); each.accept(r); }
    @Override protected void tick(Run r) { r.s().putInt("t", r.s().getInt("t") + 1); }

    @Override
    protected boolean click(Run r, BlockPos b, ItemStack held) {
        if (!b.equals(goal(r))) return false;
        double a = at(r);
        boolean ok = a >= from - .03 && a <= to + .05;
        r.s().putInt("t", 0);
        if (ok) r.s().putInt("n", have(r) + 1);
        else if (misses > 0) { r.s().putInt("bad", r.s().getInt("bad") + 1); if (r.s().getInt("bad") >= misses) { hit.accept(r, false); r.redo("rhythm"); return true; } }
        r.l().playSound(null, b, ok ? SoundEvents.ANVIL_LAND : SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.BLOCKS, 1, ok ? 1.2f + .1f * have(r) : .6f);
        hit.accept(r, ok);
        if (have(r) >= n) r.next(); else show(r);
        return true;
    }

    @Override protected int have(Run r) { return r.s().getInt("n"); }
    @Override protected int need(Run r) { return n; }
    @Override protected BlockPos goal(Run r) { return BlockPos.of(r.s().getLong("c")); }
}
