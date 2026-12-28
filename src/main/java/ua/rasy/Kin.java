package ua.rasy;

import com.cyberday1.neoorigins.api.NeoOriginsAPI;
import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.Item;

/**
 * Раса на сервері: навички, дари тіла й п'ять квестів. Спільне (черга квестів, досвід, сповіщення) робить {@link Quests}.
 * Нову расу дописують у {@link Kins#ALL}, а на клієнті в Overlay.ACTIVE.
 */
public abstract class Kin {
    public static final int MAX_TIER = 5;
    /** Номер у races.json. */
    public final int index;
    /** Початок назв origin: upyr_1 … upyr_5. */
    public final String id;
    public final List<Skill> skills = new ArrayList<>();

    protected Kin(int index, String id) { this.index = index; this.id = id; }

    protected Skill skill(String name, int tier, int max, String spell) {
        Skill s = new Skill(this, name, skills.size(), tier, max, spell);
        skills.add(s);
        return s;
    }

    protected Skill skill(String name, int tier, int max) { return skill(name, tier, max, ""); }

    /** 0 — інша раса, 1..5 — ступінь. */
    public final int tier(ResourceLocation origin) {
        String s = origin.getPath();
        return origin.getNamespace().equals(Rasy.ID) && s.length() == id.length() + 2 && s.startsWith(id) && s.charAt(id.length()) == '_'
                ? s.charAt(s.length() - 1) - '0' : 0;
    }

    public final int tier(ServerPlayer p) {
        for (ResourceLocation o : NeoOriginsAPI.getOrigins(p).values()) { int t = tier(o); if (t > 0) return t; }
        return 0;
    }

    /** Ключ тексту цієї раси без «rasy.» на початку. Тексти Упиря старші за решту рас і живуть без префікса. */
    public String key(String s) { return id + "." + s; }

    /** Книга, що відкриває дерево навичок; її дають за перший квест. */
    public abstract Item book();

    /** Чи вмикає гравець цю навичку сам, хоч вона й не закляття Iron's Spells: форми, виття, угода. */
    public boolean isActive(Skill s) { return false; }

    /** Вмикає таку навичку; name — її назва без огляду на регістр. */
    public void use(ServerPlayer p, String name) {}

    // ── тіло ───────────────────────────────────────────────────────────────

    /** Щосекунди тримає дари тіла відповідними до навичок; tier 0 — раса змінилася, усе прибрати. */
    public abstract void body(ServerPlayer p, int tier);

    /** Щосекунди: сталі властивості й слабкості раси. */
    public void live(ServerPlayer p, int tier) {}

    /** Гравець щойно вперше обрав расу. */
    public void newcomer(ServerPlayer p, CompoundTag d) {}

    protected static void attribute(ServerPlayer p, Holder<Attribute> a, String id, double amount, AttributeModifier.Operation op) {
        AttributeInstance at = p.getAttribute(a);
        if (at == null) return;
        AttributeModifier old = at.getModifier(Rasy.id(id));
        if (amount == 0) { if (old != null) at.removeModifier(Rasy.id(id)); }
        // постійний модифікатор, бо здоров'я понад 20 інакше обрізається під час входу у світ
        else if (old == null || old.amount() != amount) at.addOrReplacePermanentModifier(new AttributeModifier(Rasy.id(id), amount, op));
    }

    // ── квести: q — номер 1..5, d — прогрес гравця ─────────────────────────

    /** Чи можна почати просто зараз; якщо ні, раса сама пояснює чому. */
    public boolean ready(ServerPlayer p, int q) { return true; }

    /** Готує спробу й повертає текст сповіщення «квест узято»; null — почати не вдалося. */
    public abstract Component begin(ServerPlayer p, CompoundTag d, int q);

    public abstract void second(ServerPlayer p, CompoundTag d, int q);

    /** Біти виконаних кроків для дерева. */
    public abstract int steps(ServerPlayer p, CompoundTag d, int q);

    /** Кроки, відлік, мета й підказка для оверлея. */
    public abstract void describe(ServerPlayer p, CompoundTag d, int q, Quests.Tale t);

    /** Ключі прогресу, що стосуються лише поточної спроби. */
    public abstract List<String> attempt();

    /** Спроба скінчилася: прибрати поставлене у світі. Викликають до стирання ключів. */
    public void clear(ServerPlayer p, CompoundTag d) {}

    /** Чи провалює спробу смерть гравця. */
    public abstract boolean mortal(ServerPlayer p, CompoundTag d, int q);

    /** Хтось загинув, поки квест триває. */
    public void died(ServerPlayer p, CompoundTag d, int q, LivingEntity dead, Entity killer) {}

    /** Боси, яких треба здолати самому: чужий удар псує здобич. */
    public List<String> bosses() { return List.of(); }

    /** Пари «слово в races.json → слово на цьому сервері»: числа з налаштувань і заміни босів. */
    public List<String> words() { return List.of(); }
}
