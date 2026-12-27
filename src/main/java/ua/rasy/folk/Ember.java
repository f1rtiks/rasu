package ua.rasy.folk;

import java.util.function.*;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.*;
import net.minecraft.world.item.ItemStack;
import ua.rasy.*;

/** Облога, під час якої середину ще й треба годувати паливом: котел, горн, піч. Згасла — сходинка спочатку. */
public class Ember extends Hold {
    private final int kind, full;
    private final Predicate<ItemStack> food;
    private int hp;

    /** full — скільки секунд горить повна; food — чим годувати. */
    public Ember(int kind, int seconds, int every, int full, int hp, Predicate<ItemStack> food, BiConsumer<Run, Integer> wave) {
        super(seconds, every, wave);
        this.kind = kind; this.full = full; this.food = food; this.hp = hp;
        guard(hp); soft();
    }

    @Override protected BlockPos center(Run r) { return Site.near(r.l(), r.p.blockPosition(), 3, 6, r.p.getRandom()); }

    @Override
    protected void begin(Run r) {
        super.begin(r);
        r.s().putInt("heat", full / 2);
        r.place(middle(r), Rasy.MARK.get().defaultBlockState());
        show(r);
    }

    private void show(Run r) { Look.show(r.p, Look.at(kind, middle(r)).v(r.s().getInt("heat") / (double) full, Math.max(0, r.s().getInt("hp")) / (double) hp)); }

    @Override
    protected void second(Run r) {
        int h = r.s().getInt("heat") - 1;
        r.s().putInt("heat", h);
        if (h <= 0) { r.broken("cold"); return; }
        if (h == full / 5) { r.note("fading"); r.sound(SoundEvents.FIRE_EXTINGUISH, .7f); }
        show(r);
        super.second(r);
    }

    @Override
    protected boolean click(Run r, BlockPos b, ItemStack held) {
        if (!b.equals(middle(r))) return false;
        if (!food.test(held)) { r.note("wrong_item"); return true; }
        if (r.s().getInt("heat") > full * .9) { r.note("too_hot"); return true; }
        held.consume(1, r.p);
        r.s().putInt("heat", Math.min(full, r.s().getInt("heat") + full / 4));
        r.l().playSound(null, b, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1, .8f);
        Look.show(r.p, Look.at(Look.STOKE, b));
        show(r);
        return true;
    }

    @Override protected BlockPos goal(Run r) { return middle(r); }
}
