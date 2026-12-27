package ua.rasy.folk;

import java.util.function.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import ua.rasy.*;

/** Донести реліквію до місця. Вона може танути, бути важкою й кликати ворогів. */
public class Carry extends Stage {
    private final String relic;
    private final int distance;
    private int melt, every, leg = 60;
    private Predicate<Run> safe = r -> true;
    private boolean heavy;
    private BiConsumer<Run, Integer> ambush;
    private Function<Run, BlockPos> to;

    public Carry(String relic, int distance) { this.relic = relic; this.distance = distance; }

    /** Поки safe не виконано, реліквія тане; за стільки секунд зникне. */
    public Carry melts(int seconds, Predicate<Run> safe) { melt = seconds; this.safe = safe; return this; }
    /** Нести важко: ні бігу, ні кораблів, ні елітр. */
    public Carry heavy() { heavy = true; return this; }
    /** Засідка кожні every блоків. */
    public Carry ambush(int every, BiConsumer<Run, Integer> f) { this.every = every; ambush = f; return this; }
    public Carry to(Function<Run, BlockPos> f) { to = f; return this; }
    /** Скільки блоків за секунду ще не телепорт. */
    public Carry leg(int blocks) { leg = blocks; return this; }

    @Override
    protected void begin(Run r) {
        BlockPos at = to == null ? null : to.apply(r);
        if (at == null) {
            double a = r.p.getRandom().nextDouble() * Math.PI * 2;
            at = r.p.blockPosition().offset((int) (Math.cos(a) * distance), 0, (int) (Math.sin(a) * distance));
        }
        r.s().putLong("to", at.asLong());
        r.s().putInt("len", Math.max(1, (int) Run.far(r.p, at)));
        r.s().putInt("hp", melt);
        r.s().putString("dim", r.l().dimension().location().toString());
        mark(r);
        if (!r.holds(relic)) r.give(r.relic(relic));
    }

    private static void mark(Run r) { Vec3 v = Site.pos(r.p); r.s().putDouble("px", v.x); r.s().putDouble("pz", v.z); }

    @Override
    protected void second(Run r) {
        ServerPlayer p = r.p;
        if (!r.s().getString("dim").equals(r.l().dimension().location().toString())) { r.fail("dimension"); return; }
        if (!r.holds(relic)) { r.broken("relic_lost"); return; }
        Vec3 v = Site.pos(p);
        if (Math.hypot(v.x - r.s().getDouble("px"), v.z - r.s().getDouble("pz")) > leg) { r.fail("teleport"); return; }
        mark(r);
        if (heavy) {
            if (p.isFallFlying()) p.stopFallFlying();
            if (p.isPassenger()) p.stopRiding();
            p.setSprinting(false);
            r.effect(MobEffects.MOVEMENT_SLOWDOWN, 3, 0);
        }
        if (melt > 0) {
            int hp = r.s().getInt("hp");
            hp = safe.test(r) ? Math.min(melt, hp + 5) : hp - 1;
            r.s().putInt("hp", hp);
            if (hp <= 0) { r.broken("melted"); return; }
        }
        BlockPos to = goal(r);
        double far = Run.far(p, to);
        if (every > 0) {
            int gone = (int) ((r.s().getInt("len") - far) / every);
            if (gone > r.s().getInt("leg") && far > 24) { r.s().putInt("leg", gone); ambush.accept(r, gone); Quests.step(p, "ambush"); }
        }
        r.thread(ParticleTypes.END_ROD, to);
        if (far <= 8) { Quests.removeQuestItems(p); r.next(); }
    }

    @Override protected int have(Run r) { return (int) Math.max(0, r.s().getInt("len") - Run.far(r.p, goal(r))); }
    @Override protected int need(Run r) { return r.s().getInt("len"); }
    @Override protected BlockPos goal(Run r) { return BlockPos.of(r.s().getLong("to")); }
    @Override protected Component hint(Run r) { return melt == 0 ? super.hint(r) : Rasy.t("hint.relic", Math.max(0, r.s().getInt("hp") * 100 / melt)).append(super.hint(r)); }
}
