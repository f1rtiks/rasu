package ua.rasy.folk;

import java.util.*;
import java.util.function.*;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.*;
import net.minecraft.sounds.SoundEvents;
import ua.rasy.Rasy;

/** Питання в чаті з відповідями-кнопками. Тексти: qI — питання, aI.J — відповіді, правильна в texts перша. */
public class Quiz extends Stage {
    private final int n, options;
    private final String key;
    private Consumer<Run> wrong = r -> {};
    private boolean any;
    private BiConsumer<Run, Integer> picked = (r, i) -> {};

    public Quiz(String key, int n, int options) { this.key = key; this.n = n; this.options = options; }

    /** Що стається за хибну відповідь; питання лишається. */
    public Quiz wrong(Consumer<Run> f) { wrong = f; return this; }
    /** Правильної немає: гравець просто обирає. */
    public Quiz any(BiConsumer<Run, Integer> f) { any = true; picked = f; return this; }

    @Override protected void begin(Run r) { ask(r); }

    private void ask(Run r) {
        int i = r.s().getInt("i");
        List<Integer> order = new ArrayList<>();
        for (int j = 0; j < options; j++) if (!r.s().getBoolean("no" + j)) order.add(j);
        if (!any) Collections.shuffle(order, new Random(r.p.getRandom().nextLong()));
        r.p.sendSystemMessage(r.text(key + i).withStyle(ChatFormatting.AQUA));
        for (int j : order) r.p.sendSystemMessage(Component.literal("  ▶ ").append(r.text(key + i + "." + j)).withStyle(s -> s.withColor(ChatFormatting.GOLD)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/rasa answer " + j)).withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Rasy.t("click_answer")))));
        r.sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.4f);
    }

    @Override
    protected void second(Run r) { if (r.p.tickCount / 20 % 60 == 0) ask(r); }

    @Override
    protected void answer(Run r, int a) {
        if (a < 0 || a >= options || r.s().getBoolean("no" + a)) return;
        if (!any && a != 0) { r.note("wrong_answer"); r.sound(SoundEvents.VILLAGER_NO, 1); wrong.accept(r); return; }
        if (any) { r.s().putBoolean("no" + a, true); picked.accept(r, a); }
        int i = r.s().getInt("i") + 1;
        r.s().putInt("i", i);
        r.sound(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.2f);
        if (i >= n) r.next(); else ask(r);
    }

    @Override protected int have(Run r) { return r.s().getInt("i"); }
    @Override protected int need(Run r) { return n; }
}
