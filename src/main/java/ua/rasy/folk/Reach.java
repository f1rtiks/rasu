package ua.rasy.folk;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import ua.rasy.*;

/** Дійти до біому (назва чи #тег) або споруди (@назва чи @#тег). Якщо нічого немає в межах пошуку, просто за fallback блоків. */
public class Reach extends Stage {
    private static final Map<UUID, CompletableFuture<Optional<BlockPos>>> SEEK = new HashMap<>();
    private final List<String> biomes, structures;
    private final int fallback, near;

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
        BlockPos at = Site.structure(r.l(), r.p.blockPosition(), 60, structures);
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
            if (f == null && !biomes.isEmpty()) { SEEK.put(p.getUUID(), Site.biome(r.l(), here, RasyConfig.SEARCH.get(), biomes)); return; }
            if (f != null && !f.isDone()) return;
            SEEK.remove(p.getUUID());
            double a = p.getRandom().nextDouble() * Math.PI * 2;
            BlockPos at = f == null || f.isCompletedExceptionally() ? null : f.join().orElse(null);
            r.s().putLong("to", (at != null ? at : here.offset((int) (Math.cos(a) * fallback), 0, (int) (Math.sin(a) * fallback))).asLong());
        }
        BlockPos to = goal(r);
        r.thread(ParticleTypes.END_ROD, to);
        if (Run.far(p, to) <= near) r.next();
    }

    @Override protected BlockPos goal(Run r) { return r.s().contains("to") ? BlockPos.of(r.s().getLong("to")) : null; }
    @Override protected Component hint(Run r) { return goal(r) == null ? Rasy.t("hint.seeking") : super.hint(r); }
    @Override protected void end(Run r) { SEEK.remove(r.p.getUUID()); }
}
