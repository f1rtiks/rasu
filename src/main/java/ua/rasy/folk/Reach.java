package ua.rasy.folk;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import ua.rasy.*;

/** Дійти до біому (назва чи #тег) або споруди (@назва чи @#тег). Якщо нічого немає в межах пошуку, просто за fallback блоків. */
public class Reach extends Stage {
    private static final Map<UUID, CompletableFuture<Optional<BlockPos>>> SEEK = new HashMap<>();
    private final List<String> biomes, structures;
    private final int fallback, near;
    private int most = Integer.MAX_VALUE, people;

    /** Не далі ніж за {@link Site#HIKE} блоків: немає поблизу того, що треба, то веде на власне місце мода за fallback блоків. */
    public Reach hike() { most = Site.HIKE; return this; }
    /** Замість села, якого поблизу нема, постає хутір зі стількома жителями. */
    public Reach hamlet(int people) { this.people = people; return hike(); }

    public Reach(int near, int fallback, String... where) {
        this.near = near; this.fallback = fallback;
        biomes = Arrays.stream(where).filter(s -> !s.startsWith("@")).toList();
        structures = Arrays.stream(where).filter(s -> s.startsWith("@")).map(s -> s.substring(1)).toList();
    }

    @Override
    protected void begin(Run r) {
        SEEK.remove(r.p.getUUID());
        r.s().putString("dim", r.l().dimension().location().toString());
        if (structures.isEmpty()) return;
        BlockPos at = Site.structure(r.l(), BlockPos.containing(Site.pos(r.p)), structures, Math.min(most, Site.FAR), a -> true);
        if (at != null) r.s().putLong("to", at.asLong());
    }

    @Override
    protected void second(Run r) {
        ServerPlayer p = r.p;
        if (!r.s().getString("dim").equals(r.l().dimension().location().toString())) return;
        BlockPos here = BlockPos.containing(Site.pos(p));
        for (String b : biomes) if (Site.in(r.l(), here, b)) { r.next(); return; }
        if (!r.s().contains("to")) {
            CompletableFuture<Optional<BlockPos>> f = SEEK.get(p.getUUID());
            if (f == null && !biomes.isEmpty() && !r.s().getBoolean("own")) { SEEK.put(p.getUUID(), Site.biome(r.l(), here, Math.min(most, RasyConfig.SEARCH.get()), biomes)); return; }
            if (f != null && !f.isDone()) return;
            SEEK.remove(p.getUUID());
            BlockPos at = f == null || f.isCompletedExceptionally() ? null : f.join().orElse(null);
            if (at == null && !r.s().getBoolean("own") && r.l().dimension() == net.minecraft.world.level.Level.OVERWORLD) {      // нема чого шукати: суха рівна місцина
                r.s().putBoolean("own", true);
                SEEK.put(p.getUUID(), Site.land(r.l(), here, fallback * .8, fallback, 6, p.getRandom().nextLong()).thenApply(Optional::ofNullable));
                return;
            }
            double a = p.getRandom().nextDouble() * Math.PI * 2;
            r.s().putLong("to", (at != null ? at : here.offset((int) (Math.cos(a) * fallback), 0, (int) (Math.sin(a) * fallback))).asLong());
        }
        BlockPos to = goal(r);
        if (people > 0 && r.s().getBoolean("own")) Hamlet.build(p, to, people, false);
        if (Run.far(p, to) <= near) r.next();
    }

    @Override protected BlockPos goal(Run r) { return r.s().contains("to") ? BlockPos.of(r.s().getLong("to")) : null; }
    @Override protected Component hint(Run r) { return goal(r) == null ? Rasy.t("hint.seeking") : super.hint(r); }
    @Override protected void end(Run r) { SEEK.remove(r.p.getUUID()); }
    @Override protected boolean roams(Run r) { return true; }
}
