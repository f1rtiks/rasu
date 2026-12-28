package ua.rasy.folk;

import java.util.function.*;
import net.minecraft.core.BlockPos;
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
    private java.util.function.Consumer<Run> each = r -> {};
    private BiConsumer<Run, Integer> ambush;
    private Function<Run, BlockPos> to;
    private java.util.List<String> biomes = java.util.List.of();
    private static final java.util.Map<java.util.UUID, java.util.concurrent.CompletableFuture<java.util.Optional<BlockPos>>> SEEK = new java.util.HashMap<>();

    public Carry(String relic, int distance) { this.relic = relic; this.distance = distance; }

    /** Поки safe не виконано, реліквія тане; за стільки секунд зникне. */
    public Carry melts(int seconds, Predicate<Run> safe) { melt = seconds; this.safe = safe; return this; }
    /** Нести важко: ні бігу, ні кораблів, ні елітр. */
    public Carry heavy() { heavy = true; return this; }
    /** Засідка кожні every блоків. */
    public Carry ambush(int every, BiConsumer<Run, Integer> f) { this.every = every; ambush = f; return this; }
    public Carry to(Function<Run, BlockPos> f) { to = f; return this; }
    /** Нести до найближчого з цих біомів, а як їх немає, просто на задану відстань. */
    public Carry biome(String... names) { biomes = java.util.List.of(names); return this; }
    /** Щосекунди дороги. */
    public Carry each(java.util.function.Consumer<Run> f) { each = f; return this; }
    private boolean land;
    /** Кінець дороги: суха рівна місцина на заданій відстані. */
    public Carry land() { land = true; return this; }
    public int left(Run r) { return melt == 0 ? 100 : r.s().getInt("hp") * 100 / melt; }
    /** Скільки блоків за секунду ще не телепорт. */
    public Carry leg(int blocks) { leg = blocks; return this; }

    @Override
    protected void begin(Run r) {
        r.s().putInt("hp", melt);
        r.s().putString("dim", r.l().dimension().location().toString());
        mark(r);
        if (!r.holds(relic)) r.give(r.relic(relic));
        SEEK.remove(r.p.getUUID());
        if (land && r.l().dimension() == net.minecraft.world.level.Level.OVERWORLD) SEEK.put(r.p.getUUID(), Site.land(r.l(), r.p.blockPosition(), distance * .9, distance, 5, r.p.getRandom().nextLong()).thenApply(java.util.Optional::ofNullable));
        else if (biomes.isEmpty()) lead(r, to == null ? null : to.apply(r));
        else SEEK.put(r.p.getUUID(), Site.biome(r.l(), r.p.blockPosition(), RasyConfig.SEARCH.get(), biomes));
    }

    private void lead(Run r, BlockPos at) {
        if (at == null) {
            double a = r.p.getRandom().nextDouble() * Math.PI * 2;
            at = r.p.blockPosition().offset((int) (Math.cos(a) * distance), 0, (int) (Math.sin(a) * distance));
        }
        r.s().putLong("to", at.asLong());
        r.s().putInt("len", Math.max(1, (int) Run.far(r.p, at)));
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
        each.accept(r);
        if (!r.s().contains("to")) {
            var f = SEEK.get(p.getUUID());
            if (f != null && !f.isDone()) return;
            SEEK.remove(p.getUUID());
            lead(r, f == null || f.isCompletedExceptionally() ? null : f.join().orElse(null));
        }
        BlockPos to = goal(r);
        double far = Run.far(p, to);
        if (every > 0) {
            int gone = (int) ((r.s().getInt("len") - far) / every);
            if (gone > r.s().getInt("leg") && far > 24) { r.s().putInt("leg", gone); ambush.accept(r, gone); Quests.step(p, "ambush"); }
        }
        if (far <= (biomes.isEmpty() ? 8 : 24)) { Quests.removeQuestItems(p); r.next(); }
    }

    @Override protected void end(Run r) { SEEK.remove(r.p.getUUID()); }
    @Override protected int have(Run r) { return goal(r) == null ? 0 : (int) Math.max(0, r.s().getInt("len") - Run.far(r.p, goal(r))); }
    @Override protected int need(Run r) { return Math.max(1, r.s().getInt("len")); }
    @Override protected BlockPos goal(Run r) { return r.s().contains("to") ? BlockPos.of(r.s().getLong("to")) : null; }
    @Override protected Component hint(Run r) { return melt == 0 ? super.hint(r) : Rasy.t("hint.relic", Math.max(0, r.s().getInt("hp") * 100 / melt)).append(super.hint(r)); }
    /** Реліквія чекає там, де гравець упав, а не в кінці дороги. */
    @Override protected BlockPos place(Run r) { return null; }
    @Override protected void back(Run r) {
        mark(r);
        if (!r.holds(relic)) r.give(r.relic(relic));
        r.s().putInt("hp", Math.max(r.s().getInt("hp"), melt / 2));
    }
}
