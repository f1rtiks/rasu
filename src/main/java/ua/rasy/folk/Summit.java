package ua.rasy.folk;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Стати на найвище місце довкола: справжній хребет або просто пагорб, якщо гір поблизу нема. */
public final class Summit extends Stage {
    private static final Map<UUID, CompletableFuture<BlockPos>> SEEK = new HashMap<>();
    private final int range, high;

    /** range — як далеко шукати, high — вище цього гора вже достатня будь-де. */
    public Summit(int range, int high) { this.range = range; this.high = high; }

    @Override protected void begin(Run r) { SEEK.remove(r.p.getUUID()); r.s().putString("dim", r.l().dimension().location().toString()); }

    @Override
    protected void second(Run r) {
        UUID id = r.p.getUUID();
        if (!r.s().getString("dim").equals(r.l().dimension().location().toString())) return;
        if (!r.s().contains("to")) {
            var f = SEEK.get(id);
            if (f == null) { SEEK.put(id, Site.highest(r.l(), BlockPos.containing(Site.pos(r.p)), range)); return; }
            if (!f.isDone()) return;
            SEEK.remove(id);
            r.s().putLong("to", (f.isCompletedExceptionally() ? r.p.blockPosition() : f.join()).asLong());
        }
        BlockPos to = goal(r);
        boolean up = r.p.onGround() && r.l().canSeeSky(r.p.blockPosition()) && (r.p.getY() >= high || r.p.getY() >= to.getY() - 4 && Run.far(r.p, to) <= 32);
        int n = up ? r.s().getInt("n") + 1 : 0;
        r.s().putInt("n", n);
        if (n >= 3) r.next();
    }

    @Override protected BlockPos goal(Run r) { return r.s().contains("to") ? BlockPos.of(r.s().getLong("to")) : null; }
    @Override protected int have(Run r) { return Math.min(need(r), Math.max(0, (int) r.p.getY())); }
    @Override protected int need(Run r) { BlockPos to = goal(r); return to == null ? high : Math.max(1, Math.min(high, to.getY() - 4)); }
    @Override protected Component hint(Run r) { return goal(r) == null ? ua.rasy.Rasy.t("hint.seeking") : r.text("h" + order, need(r)); }
    @Override protected boolean roams(Run r) { return true; }
    @Override protected void end(Run r) { SEEK.remove(r.p.getUUID()); }
}
