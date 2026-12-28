package ua.rasy.folk;

import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import ua.rasy.*;

/** Знайти у світі й здолати босів. Порядок довільний, якщо не сказано {@link #inOrder}. */
public class Slay extends Stage {
    private final List<Foe> foes;
    private boolean order;
    private List<String> ids;

    public Slay(Foe... foes) { this.foes = List.of(foes); }

    public Slay inOrder() { order = true; return this; }

    @Override
    protected List<String> bosses() {
        if (ids == null) {
            ids = new ArrayList<>();
            // двоє відсутніх босів не можуть мати ту саму заміну: тоді другого шукаємо далі в списку
            for (Foe f : foes) {
                String id = f.id();
                for (String other : f.ids()) if (ids.contains(id) && !ids.contains(other) && !other.startsWith("~") && Quests.exists(other)) id = other;
                ids.add(id);
            }
        }
        return ids;
    }

    List<String> words() {
        List<String> w = new ArrayList<>();
        for (Foe f : foes) w.addAll(f.words());
        return w;
    }

    static ListTag kills(Run r) { return r.s().getList("kills", Tag.TAG_STRING); }
    private static boolean slain(Run r, String id) { return kills(r).contains(StringTag.valueOf(id)); }

    protected String next(Run r) { return bosses().stream().filter(b -> !slain(r, b)).findFirst().orElse(null); }

    @Override
    protected void died(Run r, LivingEntity dead, Entity killer) {
        String id = Quests.id(dead);
        if (killer != r.p && dead.getKillCredit() != r.p || !bosses().contains(id) || slain(r, id)) return;
        if (order && !id.equals(next(r))) { r.note("not_yet", Quests.name(next(r))); return; }
        if (r.trail.q > 3 && Quests.shared(dead)) { r.note("feast.shared"); return; }
        ListTag k = kills(r);
        k.add(StringTag.valueOf(id));
        r.s().put("kills", k);
        won(r, id);
        if (k.size() >= need(r)) r.next();
        else { Quests.step(r.p, "slain", dead.getType().getDescription(), k.size(), need(r)); Quests.sendState(r.p, false); }
    }

    @Override
    protected List<Guide.Lead> leads(Run r) {
        return bosses().stream().distinct().filter(b -> !slain(r, b)).limit(order ? 1 : 99).map(Guide::boss).toList();
    }

    protected void won(Run r, String id) {}

    @Override protected int have(Run r) { return kills(r).size(); }
    @Override protected int need(Run r) { return (int) bosses().stream().distinct().count(); }
    @Override protected Component hint(Run r) { String n = next(r); return Component.empty().append(super.hint(r)).append(n == null ? Component.empty() : Rasy.t("hint.next_boss", Quests.name(n))); }
    @Override protected boolean roams(Run r) { return true; }
    @Override protected int fights(Run r) { return need(r); }
    /** Боса, від якого загинув гравець, доведеться бити спочатку; переможені лишаються переможеними. */
    @Override protected void fell(Run r) {
        for (LivingEntity e : r.l().getEntitiesOfClass(LivingEntity.class, r.p.getBoundingBox().inflate(96), e -> e.isAlive() && bosses().contains(Quests.id(e)) && !slain(r, Quests.id(e)))) e.setHealth(e.getMaxHealth());
    }
}
