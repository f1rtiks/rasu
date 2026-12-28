package ua.rasy.folk;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import ua.rasy.Quests;

/** Сходинка квесту: одне завдання. Стан тримає в {@link Run#s}, що зникає, щойно сходинку пройдено. */
public abstract class Stage {
    /** Номер рядка в races.json, який ця сходинка закриває; кілька сходинок поспіль можуть мати той самий. */
    int step;
    /** Ключ підказки: h0, h1… за номером сходинки. */
    int order;
    boolean deadly, soft, peaceful;
    int limit;
    String timeKey = "time.left";
    final List<Rule> rules = new ArrayList<>();

    /** Смерть на першому ж і єдиному босі провалює квест; якщо щось уже пройдено, знову починається лише ця сходинка. */
    public Stage deadly() { deadly = true; return this; }
    /** Секунд на сходинку. */
    public Stage within(int seconds) { limit = seconds; return this; }
    /** Провал умови чи часу повертає до початку цієї сходинки, а не всього квесту. */
    public Stage soft() { soft = true; return this; }
    /** Убив когось — спроба пропала. */
    public Stage peaceful() { peaceful = true; return this; }
    public Stage rules(Rule... r) { rules.addAll(List.of(r)); return this; }

    protected void begin(Run r) {}
    protected void second(Run r) {}
    protected void tick(Run r) {}
    protected int have(Run r) { return 0; }
    protected int need(Run r) { return 1; }
    protected boolean percent() { return false; }
    /** Куди йти: null — нікуди. */
    protected BlockPos goal(Run r) { return null; }
    /** Кого гравець має знайти сам: туди можна купити лінію. */
    protected List<ua.rasy.Guide.Lead> leads(Run r) { return List.of(); }
    protected Component hint(Run r) { return r.text("h" + order); }
    protected void died(Run r, LivingEntity dead, Entity killer) {}
    /** ПКМ по блоку; true — подію з'їдено. */
    protected boolean click(Run r, BlockPos at, ItemStack held) { return false; }
    protected boolean touch(Run r, Entity e, ItemStack held) { return false; }
    /** Гравець ламає блок, який поставив квест; true — дозволити. */
    protected boolean broke(Run r, BlockPos at) { return false; }
    /** Гравець застосував закляття чи навичку. */
    protected void cast(Run r, String what) {}
    /** Снаряд гравця влучив у блок. */
    protected void hit(Run r, BlockPos at, Projectile by) {}
    private java.util.function.BiConsumer<Run, LivingEntity> dealt = (r, to) -> {};
    /** Гравець завдав шкоди істоті квесту. */
    public Stage onDealt(java.util.function.BiConsumer<Run, LivingEntity> f) { dealt = f; return this; }
    protected void dealt(Run r, LivingEntity to, DamageSource s, float amount) { dealt.accept(r, to); }
    protected void hurt(Run r, DamageSource s, float amount) {}
    protected void answer(Run r, int n) {}
    protected void ate(Run r, ItemStack s) {}
    /** Чи може гравець зараз лікуватися. */
    protected boolean heals(Run r) { return true; }
    protected void end(Run r) {}

    // ── після смерті гравця: місце сходинки чекає там, де було ─────────────

    /** Сходинка не прив'язана до місця: після смерті триває, де б гравець не був. */
    protected boolean roams(Run r) { return false; }
    /** Після смерті не триває, а починається знову, на тому ж місці: двобій зі свіжим ворогом. */
    protected boolean fresh() { return deadly; }
    /** Куди вертатися після смерті; null — туди, де гравець загинув. */
    protected BlockPos place(Run r) {
        BlockPos g = goal(r);
        if (g != null) return g;
        for (String k : List.of("mid", "c")) if (r.s().contains(k, net.minecraft.nbt.Tag.TAG_LONG)) return BlockPos.of(r.s().getLong(k));
        return null;
    }
    /** З якої відстані сходинка прокидається. */
    protected int wake() { return 32; }
    /** Гравець повернувся. */
    protected void back(Run r) {}
    /** Гравець щойно загинув. */
    protected void fell(Run r) {}
    /** Скільки босів у сходинці. */
    protected int fights(Run r) { return 0; }

    /** Чи стосуються умови сходинки цієї істоти. */
    protected boolean target(Run r, Entity e) { return Quests.mine(e, r.p) || bosses().contains(Quests.id(e)); }
    protected List<String> bosses() { return List.of(); }
}
