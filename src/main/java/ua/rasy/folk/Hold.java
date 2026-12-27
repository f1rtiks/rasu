package ua.rasy.folk;

import java.util.function.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.*;
import ua.rasy.Rasy;

/** Протриматися: хвилі ворогів кожні кілька секунд. З охороною (guard) вороги, що дійшли до середини, її нищать. */
public class Hold extends Stage {
    private final int seconds, every, waves;
    private final BiConsumer<Run, Integer> wave;
    private int health;
    private Consumer<Run> each = r -> {};
    private boolean clear;

    /** waves хвиль, по одній кожні every секунд; seconds — скільки триматися. */
    public Hold(int seconds, int every, BiConsumer<Run, Integer> wave) { this.seconds = seconds; this.every = every; this.wave = wave; this.waves = Math.max(1, seconds / every); }

    /** Середина, яку треба вберегти: стільки ударів вона витримає. */
    public Hold guard(int health) { this.health = health; return this; }
    /** Наприкінці треба ще й перебити всіх. */
    public Hold clear() { clear = true; return this; }
    public Hold each(Consumer<Run> f) { each = f; return this; }

    @Override
    protected void begin(Run r) {
        r.s().putInt("clock", seconds);
        r.s().putInt("hp", health);
        r.s().putLong("c", center(r).asLong());
        r.s().putString("dim", r.l().dimension().location().toString());
    }

    protected BlockPos center(Run r) { return r.p.blockPosition(); }
    public static BlockPos middle(Run r) { return BlockPos.of(r.s().getLong("c")); }

    @Override
    protected void second(Run r) {
        BlockPos c = middle(r);
        if (!r.s().getString("dim").equals(r.l().dimension().location().toString()) || r.p.distanceToSqr(c.getCenter()) > 64 * 64) { r.redo("left"); return; }
        int left = r.s().getInt("clock"), past = seconds - left;
        if (left > 0 && past % every == 0 && past / every < waves) wave.accept(r, past / every);
        if (left > 0) r.s().putInt("clock", left - 1);
        each.accept(r);
        if (health > 0) {
            r.beacon(ParticleTypes.END_ROD, c, 6);
            int bite = (int) r.mine(64).stream().filter(m -> m.distanceToSqr(c.getCenter()) < 7).count();
            for (Mob m : r.mine(64)) if (m.getTarget() == null || m.distanceTo(r.p) > 6) { m.setTarget(null); m.getNavigation().moveTo(c.getX() + .5, c.getY(), c.getZ() + .5, 1.1); }
            if (bite > 0) { r.s().putInt("hp", r.s().getInt("hp") - bite); r.puff(ParticleTypes.DAMAGE_INDICATOR, c.getCenter(), 6, .4, .1); }
            if (r.s().getInt("hp") <= 0) { r.broken("ruined"); return; }
        }
        if (left <= 1 && (!clear || r.mine(48).isEmpty())) r.next();
    }

    @Override protected int have(Run r) { return seconds - r.s().getInt("clock"); }
    @Override protected int need(Run r) { return seconds; }
    @Override protected net.minecraft.network.chat.Component hint(Run r) {
        if (health > 0) return Rasy.t("hint.guard", Math.max(0, r.s().getInt("hp") * 100 / health)).append(super.hint(r));
        return r.s().getInt("clock") <= 1 && clear ? Rasy.t("hint.clear") : super.hint(r);
    }
    @Override protected void end(Run r) { r.each(80, m -> { if (m.isAlive()) m.discard(); }); }

    /** Хвиля з n ворогів типу type, що йдуть на гравця. */
    public static void foes(Run r, int n, String type) { for (int i = 0; i < n; i++) r.foe(type, 10, 16, 0, 0, null); }
}
