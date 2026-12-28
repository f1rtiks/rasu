package ua.rasy.folk;

import java.util.*;
import java.util.function.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import ua.rasy.Quests;

/** Мітки у світі: блоки квесту, які треба торкнути ПКМ, закляттям, снарядом, навичкою поруч чи просто стати на них. */
public class Marks extends Stage {
    public enum How { CLICK, SPELL, SKILL, STAND, BREAK }

    private final int n;
    private final How how;
    private final String what;
    private final Supplier<BlockState> cold, warm;
    private double min = 10, max = 24;
    private boolean order, single;
    private int keep, each;
    private Predicate<ItemStack> held;
    private BiConsumer<Run, Integer> shown = (r, i) -> {}, done = (r, i) -> {};
    private Consumer<Run> second = r -> {};
    private BiPredicate<Run, BlockPos> allow = (r, at) -> true;
    private BiConsumer<Run, BlockPos> dress = (r, at) -> {};
    private ParticleOptions glow = ParticleTypes.END_ROD;
    private boolean lure = true;
    private double away;
    private Consumer<Run> drawn = r -> {};

    /** what — id закляття чи назва навички для SPELL і SKILL. */
    public Marks(int n, How how, String what, Supplier<BlockState> cold, Supplier<BlockState> warm) { this.n = n; this.how = how; this.what = what; this.cold = cold; this.warm = warm; }

    public Marks spread(double min, double max) { this.min = min; this.max = max; return this; }
    /** Лише рівне місце просто неба: мітка велика й лежить на землі. */
    public Marks level() { flat = true; return this; }
    private boolean flat;
    /** Усі мітки гуртом, за стільки блоків від гравця; spread тоді міряє від середини гурту. */
    public Marks away(double blocks) { away = blocks; return this; }
    /** Що показати клієнтам: щосекунди й щойно щось змінилося. */
    public Marks drawn(Consumer<Run> f) { drawn = f; return this; }
    /** Збився з порядку: які мітки щойно згасли. */
    public Marks oops(BiConsumer<Run, List<BlockPos>> f) { oops = f; return this; }
    private BiConsumer<Run, List<BlockPos>> oops = (r, l) -> {};
    /** Мітки з'являються одна по одній, кожна за min..max блоків від гравця. */
    public Marks oneByOne() { single = true; return this; }
    /** Порядок має значення; помилка гасить усі. */
    public Marks ordered() { order = true; return this; }
    /** Мітка гасне за стільки секунд; світитися мають усі разом. */
    public Marks keep(int seconds) { keep = seconds; return this; }
    /** Секунд на кожну мітку. */
    public Marks each(int seconds) { each = seconds; return this; }
    public Marks held(Predicate<ItemStack> f) { held = f; return this; }
    /** Мітка i з'явилася. */
    public Marks shown(BiConsumer<Run, Integer> f) { shown = f; return this; }
    /** Мітку i закрито. */
    public Marks done(BiConsumer<Run, Integer> f) { done = f; return this; }
    public Marks second(Consumer<Run> f) { second = f; return this; }
    /** Додаткова умова торкання; сама каже гравцеві, що не так. */
    public Marks allow(BiPredicate<Run, BlockPos> f) { allow = f; return this; }
    /** Що ще збудувати довкола мітки. */
    public Marks dress(BiConsumer<Run, BlockPos> f) { dress = f; return this; }
    /** null — без частинок: мітку видно й так. */
    public Marks glow(ParticleOptions o) { glow = o; return this; }
    /** Без стовпа частинок і цілі на оверлеї: шукати очима. */
    public Marks hidden() { lure = false; return this; }

    public static List<CompoundTag> all(Run r) { return r.s().getList("marks", Tag.TAG_COMPOUND).stream().map(CompoundTag.class::cast).toList(); }
    static BlockPos at(CompoundTag c) { return BlockPos.of(c.getLong("p")); }
    static boolean lit(CompoundTag c) { return c.getInt("lit") != 0; }

    @Override
    protected void begin(Run r) {
        r.s().put("marks", new ListTag());
        if (away > 0) r.s().putLong("mid", Site.near(r.l(), r.p.blockPosition(), away * .7, away, r.p.getRandom()).asLong());
        for (int i = 0; i < (single ? 1 : n) && r.s().contains("marks"); i++) show(r);
    }

    protected BlockPos find(Run r, int i) {
        BlockPos best = flat ? Site.plain(r.l(), r.p.blockPosition(), min, max, r.p.getRandom()) : null;
        if (best != null) return best;
        for (int t = 0; t < 24; t++) {
            BlockPos at = Site.near(r.l(), r.s().contains("mid") ? BlockPos.of(r.s().getLong("mid")) : r.p.blockPosition(), min, max, r.p.getRandom());
            if (best == null && all(r).stream().noneMatch(c -> at(c).equals(at))) best = at;
            if (!at.equals(r.p.blockPosition()) && all(r).stream().allMatch(c -> at(c).distSqr(at) > 16)) return at;
        }
        return best;
    }

    private void show(Run r) {
        int i = all(r).size();
        BlockPos at = find(r, i);
        if (at == null) { r.fail("room"); return; }
        CompoundTag c = new CompoundTag();
        c.putLong("p", at.asLong());
        if (each > 0) r.s().putInt("clock", each);
        r.s().getList("marks", Tag.TAG_COMPOUND).add(c);
        dress.accept(r, at);
        r.place(at, cold.get());
        shown.accept(r, i);
        drawn.accept(r);
    }

    @Override
    protected void second(Run r) {
        List<CompoundTag> all = all(r);
        for (CompoundTag c : all) {
            if (lit(c) && keep > 0) {
                c.putInt("lit", c.getInt("lit") - 1);
                if (!lit(c)) { r.place(at(c), cold.get()); r.sound(SoundEvents.FIRE_EXTINGUISH, 1.2f); }
            }
            if (lure && glow != null && !lit(c)) r.beacon(glow, at(c), 14);
        }
        if (each > 0) {
            int left = r.s().getInt("clock") - 1;
            r.s().putInt("clock", left);
            if (left <= 0) { r.broken("time"); return; }
        }
        if (how == How.STAND) for (CompoundTag c : all) if (!lit(c) && r.p.position().distanceToSqr(at(c).getBottomCenter()) < 4) { light(r, c); return; }
        second.accept(r);
        drawn.accept(r);
    }

    /** Гравець зробив із міткою те, що треба. */
    protected void light(Run r, CompoundTag c) {
        BlockPos at = at(c);
        if (lit(c) || !allow.test(r, at)) return;
        List<CompoundTag> all = all(r);
        if (order && all.stream().filter(o -> !lit(o)).findFirst().orElse(c) != c) {
            oops.accept(r, all.stream().filter(Marks::lit).map(Marks::at).toList());
            for (CompoundTag o : all) { o.putInt("lit", 0); r.place(at(o), cold.get()); }
            r.note("wrong_order");
            r.sound(SoundEvents.FIRE_EXTINGUISH, .7f);
            wrong(r);
            return;
        }
        c.putInt("lit", keep > 0 ? keep : 1);
        r.place(at, warm.get());
        if (glow != null) r.puff(glow, at.getCenter(), 30, .4, .08);
        r.l().playSound(null, at, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 2, .8f + .1f * have(r));
        drawn.accept(r);
        done.accept(r, all.indexOf(c));
        if (!Quests.data(r.p).getBoolean("active") || r.stage() != this || !r.s().contains("marks")) return;      // done міг закінчити сходинку
        if (have(r) >= n) r.next();
        else if (single) show(r);
    }

    protected void wrong(Run r) {}

    /** Повертає мітку в темний стан. */
    public static void dim(Run r, CompoundTag c, BlockState cold) { c.putInt("lit", 0); r.place(at(c), cold); }

    private CompoundTag mark(Run r, BlockPos at, double reach) {
        return all(r).stream().filter(c -> !lit(c) && at(c).distSqr(at) <= reach * reach).min(Comparator.comparingDouble(c -> at(c).distSqr(at))).orElse(null);
    }

    @Override
    protected boolean click(Run r, BlockPos at, ItemStack h) {
        CompoundTag c = how == How.CLICK ? mark(r, at, 0) : null;
        if (c == null) return false;
        if (held != null && !held.test(h)) { r.note("wrong_item"); return true; }
        light(r, c);
        return true;
    }

    @Override
    protected boolean broke(Run r, BlockPos at) {
        CompoundTag c = how == How.BREAK ? mark(r, at, 0) : null;
        if (c != null) light(r, c);
        return false;
    }

    @Override
    protected void hit(Run r, BlockPos at, Projectile by) {
        if (how != How.SPELL || !Folks.last(r.p).equals(what)) return;
        CompoundTag c = mark(r, at, 1.8);
        if (c != null) light(r, c);
    }

    /** Закляття-струмінь снарядів не має: важить, куди дивиться гравець. */
    @Override
    protected void tick(Run r) {
        if (how != How.SPELL || !Folks.casting(r.p).equals(what)) return;
        for (CompoundTag c : all(r)) if (!lit(c) && r.aims(Vec3.atCenterOf(at(c)), 12, 1.6)) { light(r, c); return; }
    }

    @Override
    protected void cast(Run r, String w) {
        if (how != How.SKILL || !w.equals(what)) return;
        CompoundTag c = mark(r, r.p.blockPosition(), 4);
        if (c != null) light(r, c); else r.note("closer");
    }

    @Override protected int have(Run r) { return (int) all(r).stream().filter(Marks::lit).count(); }
    @Override protected int need(Run r) { return n; }
    @Override protected BlockPos goal(Run r) { return !lure ? null : all(r).stream().filter(c -> !lit(c)).map(Marks::at).findFirst().orElse(null); }
}
