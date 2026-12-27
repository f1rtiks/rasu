package ua.rasy.folk;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.*;
import net.minecraft.sounds.SoundEvents;

/** Ритм: позначка біжить над хотбаром, присісти треба, коли вона посередині. */
public class Rhythm extends Stage {
    private static final int WIDTH = 21;
    private final int seconds, period, misses;
    private Consumer<Run> each = r -> {};

    /** period — тактів на один удар. */
    public Rhythm(int seconds, int period, int misses) { this.seconds = seconds; this.period = period; this.misses = misses; }

    /** Щосекунди танцю. */
    public Rhythm each(Consumer<Run> f) { each = f; return this; }

    /** Влучив чи схибив. */
    public Rhythm beat(java.util.function.BiConsumer<Run, Boolean> f) { beat = f; return this; }
    private java.util.function.BiConsumer<Run, Boolean> beat = (r, ok) -> {};
    @Override protected void begin(Run r) { r.s().putInt("clock", seconds); r.s().putLong("c", r.p.blockPosition().asLong()); }

    @Override
    protected void second(Run r) {
        int left = r.s().getInt("clock") - 1;
        r.s().putInt("clock", left);
        if (left <= 0) { r.next(); return; }
        each.accept(r);
    }

    @Override
    protected void tick(Run r) {
        int t = r.s().getInt("t") + 1, at = t % period, half = period / 2, off = Math.abs(at - half);
        r.s().putInt("t", t);
        boolean down = r.p.isShiftKeyDown(), was = r.s().getBoolean("down");
        r.s().putBoolean("down", down);
        if (at == half) { r.sound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 1); }
        if (down && !was) {
            if (off <= 3 && !r.s().getBoolean("hit")) { r.s().putBoolean("hit", true); beat.accept(r, true); r.sound(SoundEvents.NOTE_BLOCK_BELL.value(), 1.2f); r.puff(net.minecraft.core.particles.ParticleTypes.NOTE, r.p.position().add(0, 2, 0), 3, .4, 1); }
            else miss(r);
        }
        if (at == 0) {
            if (t > period && !r.s().getBoolean("hit")) miss(r);
            r.s().remove("hit");
        }
        if (r.stage() != this || !r.s().contains("clock")) return;
        int mark = at * WIDTH / period;
        MutableComponent c = Component.literal("");
        for (int i = 0; i < WIDTH; i++) c.append(Component.literal(i == mark ? "◆" : "|").withStyle(i == mark ? ChatFormatting.YELLOW : Math.abs(i - WIDTH / 2) <= 1 ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        r.bar(c);
    }

    private void miss(Run r) {
        int n = r.s().getInt("miss") + 1;
        r.s().putInt("miss", n);
        beat.accept(r, false);
        r.sound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), .6f);
        if (n >= misses) r.redo("rhythm");
    }

    @Override protected int have(Run r) { return seconds - r.s().getInt("clock"); }
    @Override protected int need(Run r) { return seconds; }
    @Override protected Component hint(Run r) { return ua.rasy.Rasy.t("hint.misses", r.s().getInt("miss"), misses).append(super.hint(r)); }
}
