package ua.rasy.folk;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import ua.rasy.*;

/** Квест зі сходинок {@link Stage}, які йдуть одна по одній. */
public final class Trail {
    static final String KEY = "t";
    final Folk kin;
    final int q;
    private final List<Stage> stages = new ArrayList<>();
    private ResourceKey<Level> where;
    private boolean night;
    private java.util.function.Predicate<ServerPlayer> when = p -> true;
    private String why = "";

    Trail(Folk kin, int q) { this.kin = kin; this.q = q; }

    /** Сходинка, що закриває рядок step у списку кроків. */
    public Trail add(int step, Stage s) { s.step = step; s.order = stages.size(); stages.add(s); return this; }

    /** Почати можна лише в цьому світі. */
    public Trail from(ResourceKey<Level> where) { this.where = where; return this; }

    /** Почати можна лише вночі. */
    public Trail night() { night = true; return this; }

    /** Почати можна, лише коли виконано умову; інакше гравець бачить rasy.<why>. */
    public Trail when(String why, java.util.function.Predicate<ServerPlayer> f) { this.why = why; when = f; return this; }

    public List<Stage> stages() { return stages; }

    boolean ready(ServerPlayer p) {
        if (where != null && p.level().dimension() != where) { Quests.note(p, where == Level.OVERWORLD ? "overworld_only" : where == Level.NETHER ? "nether_only" : "end_only"); return false; }
        if (night && !Quests.night(p.server.overworld())) { Quests.note(p, "night_only"); return false; }
        if (!when.test(p)) { Quests.note(p, why); return false; }
        return true;
    }

    private Run run(ServerPlayer p, CompoundTag d) { return new Run(p, kin, this, d.getCompound(KEY)); }

    /** Спроба гравця, яка саме триває, або null. */
    public static Run of(ServerPlayer p) {
        CompoundTag d = Quests.data(p);
        if (!d.getBoolean("active") || !d.contains(KEY) || !(Kins.of(p) instanceof Folk k)) return null;
        int q = d.getCompound(KEY).getInt("q");
        return q < 1 || q != Quests.quest(p) ? null : k.quest(q).run(p, d);
    }

    Component begin(ServerPlayer p, CompoundTag d) {
        CompoundTag m = new CompoundTag();
        m.putInt("q", q);
        d.put(KEY, m);
        Run r = run(p, d);
        r.enter(0);
        return d.contains(KEY) ? r.text("go") : null;
    }

    void second(ServerPlayer p, CompoundTag d) {
        Run r = run(p, d);
        if (r.m.getBoolean("again")) { r.m.remove("again"); r.over(); return; }
        Stage s = r.stage();
        if (asleep(r)) { wake(r, s); return; }
        for (Rule u : s.rules) if (!u.keep().test(p) && u.fatal()) { r.broken("rule." + u.key()); return; }
        if (s.limit > 0) {
            int left = r.s().getInt("left") - 1;
            r.s().putInt("left", left);
            if (left <= 0) { r.broken("time"); return; }
        }
        s.second(r);
    }

    void tick(ServerPlayer p, Run r) { if (!asleep(r)) r.stage().tick(r); }

    /** Гравець загинув і ще не повернувся на місце: сходинка стоїть. */
    static boolean asleep(Run r) { return r.m.getBoolean("again") || r.m.contains("back"); }

    /** Три секунди поруч: за цей час вантажаться й істоти. */
    private static void wake(Run r, Stage s) {
        CompoundTag b = r.m.getCompound("back");
        boolean here = b.getString("d").equals(r.l().dimension().location().toString()) && Run.far(r.p, BlockPos.of(b.getLong("p"))) <= s.wake();
        b.putInt("n", here ? b.getInt("n") + 1 : 0);
        if (b.getInt("n") < 3) return;
        r.m.remove("back");
        if (b.getBoolean("fresh")) { r.over(); return; }
        s.back(r);
        r.note("back");
    }

    int bits(CompoundTag d) {
        int now = d.getCompound(KEY).getInt("at"), b = 0;
        for (Stage s : stages) if (s.step < stages.get(Math.min(now, stages.size() - 1)).step) b |= 1 << s.step;
        return b;
    }

    int lines() { return stages.stream().mapToInt(s -> s.step).max().orElse(0) + 1; }

    void describe(ServerPlayer p, CompoundTag d, Quests.Tale t) {
        Run r = run(p, d);
        Stage s = r.stage();
        for (int i = 0; i < lines(); i++) {
            Component name = r.text("s" + i);
            if (i != s.step) t.step(name, i < s.step);
            else if (s.percent()) t.steps.add(new RasyNet.Step(name, s.have(r), 100, true));
            else t.step(name, Math.min(s.have(r), s.need(r)), s.need(r));
        }
        if (r.m.contains("back")) {
            CompoundTag b = r.m.getCompound("back");
            boolean here = b.getString("d").equals(r.l().dimension().location().toString());
            BlockPos at = BlockPos.of(b.getLong("p"));
            t.hint = Rasy.t(here ? "hint.back" : "hint.back_far");
            if (here) t.goal(at.getX(), at.getZ());
            return;
        }
        t.hint = s.hint(r);
        var g = s.goal(r);
        String dim = r.s().getString("dim");           // у чужому світі ці координати нікуди не ведуть
        if (g != null && (dim.isEmpty() || dim.equals(r.l().dimension().location().toString()))) t.goal(g.getX(), g.getZ());
        t.leads.addAll(s.leads(r));
        if (s.limit > 0) { t.time = Rasy.t(s.timeKey); t.left = r.s().getInt("left"); }
        else if (r.s().contains("clock")) { t.time = Rasy.t(s.timeKey); t.left = r.s().getInt("clock"); }
    }

    void clear(ServerPlayer p, CompoundTag d) {
        Run r = run(p, d);
        r.stage().end(r);
        r.unplace(Quests.ended());
        r.home();
    }

    /**
     * Викликають, коли гравець загинув; true — квест провалено. Інакше сходинка завмирає, доки гравець не повернеться на її місце:
     * блоки, вбиті вороги й зроблене лишаються. У світі квесту, куди гравця вертають самі, сходинка починається знову.
     */
    boolean mortal(ServerPlayer p, CompoundTag d) {
        Run r = run(p, d);
        Stage s = r.stage();
        if (s.deadly && (s.peaceful || s.order == 0 && fights(r) < 2)) return true;
        if (asleep(r)) return false;
        s.fell(r);
        String dim = r.l().dimension().location().toString();
        if (r.l().dimension().location().getNamespace().equals(Rasy.ID)) { r.m.putBoolean("again", true); return false; }
        if (s.roams(r)) return false;
        if (r.m.contains("there")) { r.m.putBoolean("again", true); return false; }
        CompoundTag b = new CompoundTag();
        BlockPos at = s.fresh() ? null : s.place(r);
        if (at != null && r.s().contains("dim", Tag.TAG_STRING)) dim = r.s().getString("dim");
        if (s.fresh() && r.m.contains("from")) { at = BlockPos.of(r.m.getCompound("from").getLong("p")); dim = r.m.getCompound("from").getString("d"); }
        b.putLong("p", (at != null ? at : p.blockPosition()).asLong());
        b.putString("d", dim);
        b.putBoolean("fresh", s.fresh());
        r.m.put("back", b);
        return false;
    }

    /** Скільки ворогів, смерть від яких боляча, веде весь квест: від двох повторюють лише недобитого. */
    private int fights(Run r) { return stages.stream().filter(s -> s.deadly).mapToInt(s -> s.fights(r)).sum(); }

    void died(ServerPlayer p, CompoundTag d, LivingEntity dead, Entity killer) {
        Run r = run(p, d);
        if (killer == p && r.stage().peaceful) { r.broken("killed"); return; }
        r.stage().died(r, dead, killer);
    }

    /** Раса каже квесту, що гравець щойно зробив: див. {@link Signal}. */
    public static void signal(ServerPlayer p, String what) { Run r = of(p); if (r != null && !asleep(r)) r.stage().cast(r, what); }

    /** Гравець застосував активну навичку. */
    static void used(ServerPlayer p, Skill s) { Run r = of(p); if (r != null && !asleep(r)) r.stage().cast(r, s.name); }
}
