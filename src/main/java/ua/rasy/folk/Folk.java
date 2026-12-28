package ua.rasy.folk;

import java.util.*;
import java.util.function.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.network.PacketDistributor;
import ua.rasy.*;

/**
 * Раса, описана списком: дари й вади тіла — рядки {@link #gift} і {@link #flaw}, квести — п'ять {@link Trail} зі сходинок {@link Stage}.
 * Події світу роздає {@link Folks}. Тексти й дерево генерує tools/kins.py.
 */
public abstract class Folk extends Kin {
    protected static final AttributeModifier.Operation ADD = AttributeModifier.Operation.ADD_VALUE, PART = AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
    protected static final Predicate<ServerPlayer> ALWAYS = p -> true;
    private record Gift(String id, String attr, AttributeModifier.Operation op, ToDoubleBiFunction<ServerPlayer, Integer> value) {}

    private final List<Gift> gifts = new ArrayList<>();
    /** Навички без закляття, які гравець вмикає клавішею. */
    private final Set<Skill> active = new HashSet<>();
    private final Trail[] trails = new Trail[5];

    protected Folk(int index, String id) { super(index, id); }

    // ── опис раси ──────────────────────────────────────────────────────────

    protected final Skill spell(String name, int tier, String spell) { return skill(name, tier, 5, "irons_spellbooks:" + spell); }

    protected final Skill action(String name, int tier, int max) { Skill s = skill(name, tier, max); active.add(s); return s; }

    /** Дар: атрибут росте з рівнем навички, поки виконується умова. */
    protected final void gift(Skill s, String attr, AttributeModifier.Operation op, Predicate<ServerPlayer> when, double... perLevel) {
        put(s.name.toLowerCase(Locale.ROOT), attr, op, (p, t) -> { int l = Quests.level(p, s); return l > 0 && when.test(p) ? perLevel[Math.min(l, perLevel.length) - 1] : 0; });
    }

    protected final void gift(Skill s, String attr, AttributeModifier.Operation op, double... perLevel) { gift(s, attr, op, ALWAYS, perLevel); }

    /** Вада або сталий дар раси: значення на кожен ступінь, останнє тягнеться до V. */
    protected final void flaw(String id, String attr, AttributeModifier.Operation op, Predicate<ServerPlayer> when, double... perTier) {
        put(id, attr, op, (p, t) -> when.test(p) ? perTier[Math.min(t, perTier.length) - 1] : 0);
    }

    private void put(String id, String attr, AttributeModifier.Operation op, ToDoubleBiFunction<ServerPlayer, Integer> v) {
        gifts.add(new Gift("k/" + this.id + "/" + id + "/" + attr.replace(':', '/'), attr.contains(":") ? attr : "minecraft:" + attr, op, v));
    }

    /** Чи належить модифікатор цій расі: чужі й застарілі прибирають під час входу в гру. */
    final boolean owns(String id) { return gifts.stream().anyMatch(g -> g.id.equals(id)); }

    protected final Trail trail(int q) { return trails[q - 1] = new Trail(this, q); }

    public final Trail quest(int q) { return trails[q - 1]; }

    @Override public final boolean isActive(Skill s) { return active.contains(s); }

    @Override public final Item book() { return Rasy.BOOKS.get(id).get(); }

    // ── тіло ───────────────────────────────────────────────────────────────

    @Override
    public void body(ServerPlayer p, int tier) {
        for (Gift g : gifts) BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse(g.attr))
                .ifPresent(a -> attribute(p, a, g.id, tier == 0 ? 0 : g.value.applyAsDouble(p, tier), g.op));
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
        if (tier == 0) lost(p);
    }

    /** Раса змінилася: прибрати все, що не є атрибутом. */
    protected void lost(ServerPlayer p) { com.cyberday1.neoorigins.api.NeoOriginsAPI.revokePowers(p, Rasy.id("skills")); }

    /** Вмикає чи вимикає силу NeoOrigins rasy:раса/назва. */
    protected final void power(ServerPlayer p, String name, boolean on) {
        ResourceLocation id = Rasy.id(this.id + "/" + name);
        if (com.cyberday1.neoorigins.api.NeoOriginsAPI.hasPower(p, id) == on) return;
        if (on) com.cyberday1.neoorigins.api.NeoOriginsAPI.grantPower(p, id, Rasy.id("skills"));
        else com.cyberday1.neoorigins.api.NeoOriginsAPI.revokePower(p, id, Rasy.id("skills"));
    }

    /** Сила з рівнями: назва_1, назва_2… увімкнено лише ту, що відповідає рівню. */
    protected final void levels(ServerPlayer p, String name, int max, int level) { for (int i = 1; i <= max; i++) power(p, name + "_" + i, i == level); }

    // ── події, які раса може слухати ───────────────────────────────────────

    /** Щотакту. */
    public void tick(ServerPlayer p, int tier) {}
    /** Гравця б'ють. */
    public void harm(ServerPlayer p, int tier, LivingIncomingDamageEvent e) {}
    /** Гравець б'є. */
    public void strike(ServerPlayer p, int tier, LivingEntity to, LivingIncomingDamageEvent e) {}
    /** Удар гравця дійшов: amount — справжня шкода. */
    public void struck(ServerPlayer p, int tier, LivingEntity to, LivingDamageEvent.Post e) {}
    /** Чи відвертається істота від гравця, коли сама хоче напасти. */
    public boolean spared(ServerPlayer p, int tier, LivingEntity by) { return false; }
    public void fell(ServerPlayer p, int tier, LivingFallEvent e) {}
    public void drops(ServerPlayer p, int tier, LivingDropsEvent e) {}
    /** Гравець ударив блок; true — удар уже все зробив, копати не треба. */
    public boolean punch(ServerPlayer p, int tier, net.minecraft.core.BlockPos at, BlockState s) { return false; }
    public void broke(ServerPlayer p, int tier, net.minecraft.core.BlockPos at, BlockState s) {}
    /** Снаряд гравця у щось влучив. */
    public void landed(ServerPlayer p, int tier, net.minecraft.world.entity.projectile.Projectile by, net.minecraft.world.phys.Vec3 at) {}
    /** Гравець щось скрафтив. */
    public void made(ServerPlayer p, int tier, net.minecraft.world.item.ItemStack s) {}
    /** Чи може тут сам з'явитися ворожий моб. */
    public boolean spawns(ServerPlayer p, int tier, net.minecraft.world.phys.Vec3 at) { return true; }
    /** Чи може гравець користуватися цим предметом: лук, щит, їжа. */
    public boolean uses(ServerPlayer p, int tier, net.minecraft.world.item.ItemStack s) { return true; }
    /** Чи діє навичка просто зараз; якщо ні, раса сама каже чому. */
    public boolean allowed(ServerPlayer p, Skill s) { return true; }
    /** Смертельний удар; true — вижив. */
    public boolean survive(ServerPlayer p, int tier, LivingDeathEvent e) { return false; }
    /** Гравця відкидає удар. */
    public void knocked(ServerPlayer p, int tier, LivingKnockBackEvent e) {}
    public void ate(ServerPlayer p, int tier, net.minecraft.world.item.ItemStack s) {}
    /** ПКМ предметом у повітрі чи по блоку; true — подію з'їдено. */
    public boolean item(ServerPlayer p, int tier, net.minecraft.world.item.ItemStack s) { return false; }

    // ── активні навички без закляття ───────────────────────────────────────

    /** Виконує навичку й повертає перезарядку в секундах; 0 — не вийшло, перезарядки немає. */
    protected int act(ServerPlayer p, Skill s, int level) { return 0; }

    private static CompoundTag clocks(ServerPlayer p, String k) {
        CompoundTag d = Quests.data(p);
        if (!d.contains(k)) d.put(k, new CompoundTag());
        return d.getCompound(k);
    }

    private static long now(ServerPlayer p) { return p.server.overworld().getGameTime(); }

    /** Скільки тактів навичка ще перезаряджається. */
    public static int cooling(ServerPlayer p, Skill s) { return (int) Math.max(0, clocks(p, "cd").getLong(s.name) - now(p)); }

    /** Уся остання перезарядка навички в тактах. */
    public static int pause(ServerPlayer p, Skill s) { return (int) clocks(p, "all").getLong(s.name); }

    /** Скільки тактів ще діє ввімкнена навичка. */
    public static int running(ServerPlayer p, Skill s) { return (int) Math.max(0, clocks(p, "on").getLong(s.name) - now(p)); }

    public static boolean on(ServerPlayer p, Skill s) { return Quests.level(p, s) > 0 && running(p, s) > 0; }

    protected static void run(ServerPlayer p, Skill s, int seconds) { clocks(p, "on").putLong(s.name, now(p) + seconds * 20L); }

    protected static void cool(ServerPlayer p, Skill s, int seconds) {
        clocks(p, "cd").putLong(s.name, now(p) + seconds * 20L);
        clocks(p, "all").putLong(s.name, seconds * 20L);
        tell(p, s);
    }

    static void tell(ServerPlayer p, Skill s) {
        PacketDistributor.sendToPlayer(p, new RasyNet.Cool(s.index, cooling(p, s), pause(p, s), running(p, s)));
    }

    /** Після входу в гру: перезарядки всіх активних навичок. */
    final void tellAll(ServerPlayer p) { for (Skill s : active) tell(p, s); }

    /** Клавіша навички (дія rasy:use) або каст із кола. */
    @Override public final void use(ServerPlayer p, String name) {
        for (Skill s : active) if (s.name.equalsIgnoreCase(name)) {
            int level = Quests.level(p, s);
            if (level == 0 || !p.isAlive() || p.isSpectator()) return;
            if (!allowed(p, s)) return;
            if (cooling(p, s) > 0) { Say.line(p, Rasy.t("cooling", (cooling(p, s) + 19) / 20).withStyle(net.minecraft.ChatFormatting.GRAY)); return; }
            int cd = act(p, s, level);
            if (cd > 0) cool(p, s, cd); else tell(p, s);
            body(p, tier(p));
            if (cd != 0) Trail.used(p, s);
            return;
        }
    }

    // ── квести ─────────────────────────────────────────────────────────────

    @Override public final boolean ready(ServerPlayer p, int q) { return trails[q - 1].ready(p); }
    @Override public final Component begin(ServerPlayer p, CompoundTag d, int q) { return trails[q - 1].begin(p, d); }
    @Override public final void second(ServerPlayer p, CompoundTag d, int q) { trails[q - 1].second(p, d); }
    @Override public final int steps(ServerPlayer p, CompoundTag d, int q) { return trails[q - 1].bits(d); }
    @Override public final void describe(ServerPlayer p, CompoundTag d, int q, Quests.Tale t) { trails[q - 1].describe(p, d, t); }
    @Override public final List<String> attempt() { return List.of(Trail.KEY); }
    @Override public final void clear(ServerPlayer p, CompoundTag d) { int q = d.getCompound(Trail.KEY).getInt("q"); if (q > 0) trails[q - 1].clear(p, d); }
    @Override public final boolean mortal(CompoundTag d, int q) { return trails[q - 1].mortal(d); }
    @Override public final void died(ServerPlayer p, CompoundTag d, int q, LivingEntity dead, Entity killer) { trails[q - 1].died(p, d, dead, killer); }

    private List<String> bosses;

    @Override
    public final List<String> bosses() {
        if (bosses == null) bosses = Arrays.stream(trails).filter(Objects::nonNull).flatMap(t -> t.stages().stream()).flatMap(s -> s.bosses().stream()).distinct().toList();
        return bosses;
    }

    @Override
    public List<String> words() {
        List<String> w = new ArrayList<>();
        for (Trail t : trails) for (Stage s : t.stages()) { if (s instanceof Slay k) w.addAll(k.words()); else if (s instanceof Duel u) w.addAll(u.foe.words()); }
        return w;
    }
}
