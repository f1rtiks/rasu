package ua.rasy;

import com.cyberday1.neoorigins.api.NeoOriginsAPI;
import com.cyberday1.neoorigins.api.origin.SetOriginResult;
import java.util.*;
import java.util.stream.StreamSupport;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import static ua.rasy.Rasy.t;

/**
 * Спільний рушій рас: черга з п'яти квестів, ступені, навички, сповіщення й оверлей квесту.
 * Перший квест лишає на I ступені, номер решти = ступінь, який вони відкривають (2..5). Зміст квестів дає {@link Kin}.
 */
@EventBusSubscriber(modid = Rasy.ID)
public final class Quests {
    public static final int FIRST = 1, DUSK = 13000, DAWN = 23000;
    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath("neoorigins", "origin");
    /** Мітки істот: чий це бій і з якої спроби істота. */
    public static final String OWNER = "rasy_owner", TRY = "rasy_try";
    private static final String TAINT = "rasy_taint", SHARED = "rasy_shared";
    private static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();

    /** Те, що раса розповідає оверлеєві про свій квест. */
    public static final class Tale {
        public final List<RasyNet.Step> steps = new ArrayList<>();
        public Component time = Component.empty(), hint = Component.empty();
        public int left = -1, x, z;
        public boolean goal;
        /** Висота мети, коли вона під землею чи високо; інакше FLAT. */
        public int y = RasyNet.Quest.FLAT;
        /** Кого чи що треба знайти самому: туди лінію можна купити. */
        public final List<Guide.Lead> leads = new ArrayList<>();
        public RasyNet.Offer offer = RasyNet.Offer.NONE;

        public void step(Component name, boolean done) { step(name, done ? 1 : 0, 1); }
        public void step(Component name, int have, int need) { steps.add(new RasyNet.Step(name, have, need, false)); }
        /** Здоров'я того, кого треба вберегти: показує відсотки й ніколи не буває «виконаним». */
        public void health(Component name, int percent) { steps.add(new RasyNet.Step(name, percent, 0, true)); }
        public void goal(double x, double z) { goal = true; this.x = Mth.floor(x); this.z = Mth.floor(z); }
    }

    // ── стан ──────────────────────────────────────────────────────────────

    public static CompoundTag data(Player p) { return p.getData(Rasy.PROGRESS); }

    public static int tier(ServerPlayer p) { Kin k = Kins.of(p); return k == null ? 0 : k.tier(p); }

    public static boolean active(ServerPlayer p, Kin kin, int quest) {
        return data(p).getBoolean("active") && kin.tier(p) > 0 && quest(p) == quest;
    }

    /** Черговий квест гравця 1..5 або 0, якщо їх не лишилось. */
    public static int quest(ServerPlayer p) {
        int tier = tier(p);
        return tier == 0 || tier == Kin.MAX_TIER ? 0 : tier == 1 && !data(p).getBoolean("first") ? FIRST : tier + 1;
    }

    public static boolean night(Level l) {
        long t = l.getDayTime() % 24000;
        return t >= DUSK && t < DAWN;
    }

    // ── сповіщення ─────────────────────────────────────────────────────────

    /** Сповіщення над хотбаром; headKey — повний ключ перекладу. */
    public static void toast(ServerPlayer p, int event, String headKey, Component text) {
        Kin k = Kins.of(p);
        int orb = event == RasyNet.TIER ? tier(p) : quest(p);
        PacketDistributor.sendToPlayer(p, new RasyNet.Toast(k == null ? 0 : k.index, event, Math.max(1, orb), Component.translatable(headKey), text));
    }

    /** Повний ключ тексту раси гравця. */
    private static String key(ServerPlayer p, String s) {
        Kin k = Kins.of(p);
        return "rasy." + (k == null ? s : k.key(s));
    }

    private static String title(ServerPlayer p) { return key(p, "quest." + quest(p)); }

    /** Подія поточного квесту: заголовок — його назва. */
    public static void step(ServerPlayer p, String key, Object... a) { toast(p, RasyNet.STEP, title(p), t(key, a)); }

    /** Підказка, чому дія не спрацювала. */
    public static void note(ServerPlayer p, String key, Object... a) { toast(p, RasyNet.NOTE, "rasy.note", t(key, a)); }

    public static void bar(ServerPlayer p, Component name, float progress) {
        ServerBossEvent b = BARS.get(p.getUUID());
        if (name == null) {
            if (b != null) { b.removeAllPlayers(); BARS.remove(p.getUUID()); }
            return;
        }
        if (b == null) {
            b = new ServerBossEvent(name, BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
            BARS.put(p.getUUID(), b);
        }
        b.setName(name);
        b.setProgress(Mth.clamp(progress, 0, 1));
        b.addPlayer(p);
    }

    /** Напрям до точки відносно погляду однією стрілкою. */
    public static String arrow(ServerPlayer p, double dx, double dz) {
        double rel = Mth.wrapDegrees(Math.toDegrees(Math.atan2(-dx, dz)) - p.getYRot());
        return new String[]{"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"}[(int) Math.round((rel + 360) % 360 / 45) % 8];
    }

    // ── спроба ─────────────────────────────────────────────────────────────

    /** Прибирає все, що стосується поточної спроби, але лишає ступінь. */
    private static void clearAttempt(ServerPlayer p) { clearAttempt(p, Kins.named(race(data(p)))); }

    private static void clearAttempt(ServerPlayer p, Kin k) {
        CompoundTag d = data(p);
        if (k != null) {
            k.clear(p, d);
            ua.rasy.folk.Hamlet.clear(p);
            for (String s : k.attempt()) d.remove(s);
        }
        if (d.contains("try")) {
            d.remove("try");
            for (ServerLevel l : p.server.getAllLevels())
                StreamSupport.stream(l.getAllEntities().spliterator(), false).filter(e -> e != null && mine(e, p) && e.getPersistentData().contains(TRY)).toList().forEach(e -> vanish(p, e));
        }
        d.remove("active");
        removeQuestItems(p);
        bar(p, null, 0);
    }

    /** Кінець спроби: речі квесту розпадаються на шматки, а не зникають миттю. Кличуть перед {@link #clearAttempt}. */
    private static void close(ServerPlayer p, boolean won) {
        Kin k = Kins.of(p);
        ended = won;
        if (data(p).getBoolean("active") && k != null) Look.show(p, Look.on(Look.GONE, p).v(won ? 1 : 0, 0).n(k.index));
    }
    /** Чим скінчилася остання спроба: так само зникають і її блоки. */
    private static boolean ended;
    public static boolean ended() { return ended; }

    /** Прибирає істоту квесту так, щоб вона розпалася на очах. */
    public static void vanish(ServerPlayer p, Entity e) {
        if (e.level() == p.level() && e.isAlive() && e.distanceToSqr(p) < 96 * 96) { Kin k = Kins.of(p); Look.show(p, Look.on(Look.PUFFED, e).v(e.getBbHeight(), 0).n(k == null ? 0 : k.index)); }
        e.discard();
    }

    private static boolean questItem(ItemStack s) { return Rasy.QUEST_ITEMS.stream().anyMatch(s::is); }

    public static void removeQuestItems(ServerPlayer p) {
        if (p.getInventory().clearOrCountMatchingItems(Quests::questItem, -1, p.inventoryMenu.getCraftSlots()) > 0 && Kins.of(p) != null) Look.show(p, Look.on(Look.SPENT, p).n(Kins.of(p).index));
        if (questItem(p.containerMenu.getCarried())) p.containerMenu.setCarried(ItemStack.EMPTY);
    }

    public static boolean has(ServerPlayer p, Item i) {
        return p.getInventory().contains(s -> s.is(i)) || p.containerMenu.getCarried().is(i);
    }

    /** Позначає істоту як частину спроби: зникне разом із нею, навіть якщо зараз не завантажена. */
    public static <T extends Entity> T own(T e, ServerPlayer p) {
        e.getPersistentData().putUUID(OWNER, p.getUUID());
        e.getPersistentData().putInt(TRY, data(p).getInt("try"));
        if (e instanceof Mob m && Kins.of(p) != null) Look.tell(p, List.of(guise(m, Kins.of(p))));
        return e;
    }

    /** Роль істоти: яке вбрання з {@link ua.rasy.client.scene} їй дати; без ролі — за расою й видом. */
    public static final String GUISE = "rasy_guise";
    private static Look guise(Mob m, Kin k) { return Look.on(Look.GUISE, m).n(k.index | m.getPersistentData().getInt(GUISE) << 8); }
    private static void guises(ServerPlayer p, Kin k) {
        Look.show(p, p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(80), m -> m.isAlive() && mine(m, p) && m.getPersistentData().contains(TRY)).stream().map(m -> guise(m, k)).toList());
    }

    public static boolean mine(Entity e, ServerPlayer p) {
        CompoundTag t = e.getPersistentData();
        return t.hasUUID(OWNER) && t.getUUID(OWNER).equals(p.getUUID());
    }

    /** Істота зі спроби, яка вже скінчилася, поки її шматок світу спав. */
    @SubscribeEvent
    static void stale(EntityJoinLevelEvent e) {
        CompoundTag t = e.getEntity().getPersistentData();
        if (!e.loadedFromDisk() || !t.contains(TRY) || !t.hasUUID(OWNER) || !(e.getLevel() instanceof ServerLevel l)) return;
        ServerPlayer p = l.getServer().getPlayerList().getPlayer(t.getUUID(OWNER));
        if (p != null && data(p).getInt("try") != t.getInt(TRY)) e.setCanceled(true);
    }

    /** Відкриває гравцеві дерево навичок. */
    public static void showStatus(ServerPlayer p) { sendState(p, true); }

    /** Надсилає стан дерева; open — відкрити екран, якщо він закритий. */
    public static void sendState(ServerPlayer p, boolean open) {
        CompoundTag d = data(p);
        Kin k = Kins.of(p);
        int tier = tier(p);
        PacketDistributor.sendToPlayer(p, new RasyNet.State(open, k == null ? 0 : k.index, tier, tier > 1 || d.getBoolean("first"),
                d.getBoolean("done") ? RasyNet.DONE : d.getBoolean("active") ? RasyNet.ACTIVE : RasyNet.IDLE,
                k == null || !d.getBoolean("active") || quest(p) == 0 ? 0 : k.steps(p, d, quest(p)),
                k == null ? new int[0] : k.skills.stream().mapToInt(s -> Math.max(1, level(p, s))).toArray(),
                Arrays.stream(RasyConfig.LEVEL_COST).mapToInt(c -> c.get()).toArray(), k == null ? List.of() : k.words()));
    }

    public static boolean start(ServerPlayer p) {
        Kin k = Kins.of(p);
        int q = quest(p);
        CompoundTag d = data(p);
        if (q == 0 || d.getBoolean("done") || d.getBoolean("active") || !k.ready(p, q)) return false;
        clearAttempt(p);
        d.putBoolean("active", true);
        d.putInt("try", 1 + p.getRandom().nextInt(Integer.MAX_VALUE - 1));
        Component go = k.begin(p, d, q);
        if (go == null) { clearAttempt(p); return false; }
        toast(p, RasyNet.TAKEN, title(p), go);
        tell(p);
        return true;
    }

    public static void cancel(ServerPlayer p) {
        if (!data(p).getBoolean("active")) return;
        close(p, false);
        clearAttempt(p);
        toast(p, RasyNet.FAIL, title(p), t("cancelled"));
    }

    public static void fail(ServerPlayer p, String reason, Object... a) {
        Rasy.LOG.info("Квест {} гравця {} провалено: {}", quest(p), p.getScoreboardName(), reason);
        close(p, false);
        clearAttempt(p);
        toast(p, RasyNet.FAIL, "rasy.failed", t("fail." + reason, a));
        sendState(p, false);
    }

    /** Випробування пройдено: лишилося спалити досвід. */
    public static void complete(ServerPlayer p) {
        int q = quest(p);
        if (q == 0) return;
        close(p, true);
        clearAttempt(p);
        if (q == FIRST) {                          // перший квест не змінює ступінь, лише відкриває дорогу далі
            toast(p, RasyNet.FINISHED, "rasy.done", Component.translatable(key(p, "first.reward")));
            data(p).putBoolean("first", true);
            award(p, 1);
            giveBook(p);
            sendState(p, false);
            return;
        }
        data(p).putBoolean("done", true);
        toast(p, RasyNet.FINISHED, "rasy.done", t("ready", RasyConfig.LEVEL_COST[q - 2].get()));
        sendState(p, false);
    }

    public static void giveBook(ServerPlayer p) {
        Kin k = Kins.of(p);
        if (k == null) return;
        ItemStack book = new ItemStack(k.book());
        if (!p.getInventory().contains(book) && !p.getInventory().add(book)) p.drop(book, false);
    }

    /** Гравець не кидає домовину чи насінину: вона вертається до нього. */
    @SubscribeEvent
    static void noDrop(ItemTossEvent e) {
        if (!questItem(e.getEntity().getItem())) return;
        e.setCanceled(true);
        e.getPlayer().getInventory().add(e.getEntity().getItem());
    }

    // ── ступені ────────────────────────────────────────────────────────────

    public static boolean evolve(ServerPlayer p) {
        Kin k = Kins.of(p);
        int tier = tier(p);
        CompoundTag d = data(p);
        if (tier == 0 || tier == Kin.MAX_TIER || !d.getBoolean("done")) return false;
        int cost = RasyConfig.LEVEL_COST[tier - 1].get();
        if (p.experienceLevel < cost) { note(p, "no_xp", cost); return false; }
        ResourceLocation layer = NeoOriginsAPI.getOrigins(p).entrySet().stream()
                .filter(en -> en.getValue().getNamespace().equals(Rasy.ID)).map(Map.Entry::getKey).findFirst().orElse(LAYER);
        SetOriginResult r = NeoOriginsAPI.setOrigin(p, layer, Rasy.id(k.id + "_" + (tier + 1)));
        if (r != SetOriginResult.SUCCESS) { Rasy.LOG.error("Еволюція {} не вдалася: {}", p.getScoreboardName(), r); return false; }
        p.giveExperienceLevels(-cost);
        d.remove("done");
        d.putInt("tier", tier + 1);
        award(p, tier + 1);
        ServerLevel l = p.serverLevel();
        l.sendParticles(k.index == 0 ? ParticleTypes.CRIMSON_SPORE : ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY(.5), p.getZ(), 200, 1, 1, 1, .1);
        l.playSound(p, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, .6f, 1.4f);
        toast(p, RasyNet.TIER, "rasy.new_tier", t("tier." + (tier + 1)));
        for (ServerPlayer o : p.server.getPlayerList().getPlayers()) if (o != p)
            PacketDistributor.sendToPlayer(o, new RasyNet.Toast(k.index, RasyNet.TIER, tier + 1, p.getDisplayName(), t(k.key("evolved"), t("tier." + (tier + 1)))));
        sendState(p, false);
        return true;
    }

    private static AdvancementHolder advancement(ServerPlayer p, Kin k, int tier) { return p.server.getAdvancements().get(Rasy.id(k.id + "/tier_" + tier)); }

    private static void award(ServerPlayer p, int tier) {
        AdvancementHolder a = advancement(p, Kins.of(p), tier);
        if (a != null) p.getAdvancements().award(a, "evolved");
    }

    private static void revokeAll(ServerPlayer p, Kin k) {
        for (int i = 1; i <= Kin.MAX_TIER; i++) {
            AdvancementHolder a = advancement(p, k, i);
            if (a != null) p.getAdvancements().revoke(a, "evolved");
        }
    }

    // ── навички ────────────────────────────────────────────────────────────

    /** Рівень навички: 0 — ще закрита ступенем або чужа, одразу після відкриття 1. */
    public static int level(ServerPlayer p, Skill s) {
        return s.kin.tier(p) < s.tier ? 0 : Mth.clamp(data(p).getCompound("skills").getInt(s.name), 1, s.max);
    }

    /** Купує наступний рівень навички за досвід. */
    public static boolean upgrade(ServerPlayer p, int index) {
        Kin k = Kins.of(p);
        if (k == null || index < 0 || index >= k.skills.size()) return false;
        Skill s = k.skills.get(index);
        int l = level(p, s);
        if (l == 0 || l >= s.max || p.experienceLevel < Skill.COST[l + 1]) return false;
        p.giveExperienceLevels(-Skill.COST[l + 1]);
        CompoundTag all = data(p).getCompound("skills");
        all.putInt(s.name, l + 1);
        data(p).put("skills", all);
        k.body(p, k.tier(p));
        p.playNotifySound(SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, .4f, 1.2f);
        return true;
    }

    // ── зміна раси Серцем перевтілення ─────────────────────────────────────

    /** Копія поступу без поточної спроби: її доведеться почати знову. */
    public static CompoundTag save(ServerPlayer p) {
        clearAttempt(p);
        return data(p).copy();
    }

    /** Гравець уже в новій расі: повертає поступ, відкладений через {@link #save}; порожній означає, що раса перша в житті. */
    public static void restore(ServerPlayer p, CompoundTag life) {
        leave(p);
        CompoundTag d = data(p);
        int tier = life.getInt("tier");
        if (tier == 0) return;                     // далі second() привітає новачка
        d.merge(life);
        d.putString("race", Kins.of(p).id);
        for (int i = d.getBoolean("first") ? 1 : 2; i <= tier; i++) award(p, i);
        if (d.getBoolean("first")) giveBook(p);
        toast(p, RasyNet.TIER, key(p, "returned"), t("tier." + tier));
        sendState(p, false);
    }

    /** Раса, якій належить прогрес; до 0.6.0 був лише Упир, і назви не писали. */
    private static String race(CompoundTag d) { return d.contains("race") ? d.getString("race") : d.contains("tier") ? "upyr" : ""; }

    /** Стирає слід попередньої раси: спробу, досягнення, книгу, дари тіла й увесь прогрес. */
    private static void leave(ServerPlayer p) {
        CompoundTag d = data(p);
        Kin old = Kins.named(race(d));
        if (old != null) {
            clearAttempt(p, old);
            revokeAll(p, old);
            p.getInventory().clearOrCountMatchingItems(s -> s.is(old.book()), -1, p.inventoryMenu.getCraftSlots());
        }
        for (String k : List.copyOf(d.getAllKeys())) d.remove(k);
        if (old != null && old != Kins.of(p)) old.body(p, 0);
    }

    // ── щосекунди ──────────────────────────────────────────────────────────

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        second(p);
        Kin k = Kins.of(p);
        if (k == null) return;
        k.body(p, k.tier(p));
        k.live(p, k.tier(p));
    }

    public static void second(ServerPlayer p) {
        progress(p);
        tell(p);
    }

    private static void progress(ServerPlayer p) {
        CompoundTag d = data(p);
        Kin k = Kins.of(p);
        int tier = tier(p);
        if (tier != d.getInt("tier") || k != null && !k.id.equals(race(d))) {      // раса змінилась не через еволюцію
            leave(p);
            if (tier > 0) {
                d.putString("race", k.id);
                d.putInt("tier", tier);
                if (tier > 1) {
                    d.putBoolean("first", true);
                    for (int i = 1; i <= tier; i++) award(p, i);
                    giveBook(p);
                } else {
                    k.newcomer(p, d);
                    toast(p, RasyNet.STEP, key(p, "welcome"), Component.translatable(key(p, "welcome.text")));
                }
            }
            sendState(p, false);
        }
        if (tier == 1 && !d.contains("v")) {       // світ із версії 0.1: там першого квесту ще не було
            d.putInt("v", 2);
            if (d.getBoolean("active") || d.getBoolean("done")) d.putBoolean("first", true);
        }
        if (tier > 0 && quest(p) > 0 && d.getBoolean("active") && p.isAlive()) { k.second(p, d, quest(p)); if (d.getBoolean("active")) guises(p, k); }
    }

    // ── оверлей квесту ─────────────────────────────────────────────────────

    private static final Map<UUID, RasyNet.Quest> TOLD = new HashMap<>();

    /** Надсилає оверлеєві стан квесту, якщо він змінився. */
    private static void tell(ServerPlayer p) {
        RasyNet.Quest q = describe(p);
        if (!q.equals(TOLD.put(p.getUUID(), q))) PacketDistributor.sendToPlayer(p, q);
    }

    /** Кроки поточного квесту, відлік і підказка, що робити зараз. */
    public static RasyNet.Quest describe(ServerPlayer p) {
        CompoundTag d = data(p);
        int q = quest(p);
        if (q == 0) return RasyNet.Quest.NONE;
        Component name = Component.translatable(title(p));
        if (d.getBoolean("done")) return new RasyNet.Quest(name, List.of(), Component.empty(), -1, false, 0, 0, RasyNet.Quest.FLAT, t("hint.done", RasyConfig.LEVEL_COST[q - 2].get()), RasyNet.Offer.NONE);
        if (!d.getBoolean("active")) return RasyNet.Quest.NONE;
        Tale t = new Tale();
        Kins.of(p).describe(p, d, q, t);
        Guide.tell(p, t);
        return new RasyNet.Quest(name, List.copyOf(t.steps), t.time, t.left, t.goal, t.x, t.z, t.y, t.hint, t.offer);
    }

    // ── чесний бій, смерть ─────────────────────────────────────────────────

    public static String id(Entity e) { return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString(); }

    public static boolean exists(String entity) { return BuiltInRegistries.ENTITY_TYPE.containsKey(ResourceLocation.parse(entity)); }

    public static Component name(String entity) { return BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(entity)).getDescription(); }

    /** Скільки відсотків здоров'я істота вже втратила. */
    public static int hurt(Entity e) {
        return e instanceof LivingEntity b ? (int) Math.max(0, Math.min(99, 100 - Math.ceil(b.getHealth() / b.getMaxHealth() * 100))) : 0;
    }

    /** Чи бив боса ще хтось, крім першого нападника. */
    public static boolean shared(Entity boss) { return boss.getPersistentData().getBoolean(SHARED); }

    /** Випробування IV і V проходять самі: чужий удар по босу скасовує чи псує здобич. */
    @SubscribeEvent
    static void solo(LivingIncomingDamageEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer a)) return;
        CompoundTag tag = e.getEntity().getPersistentData();
        if (tag.hasUUID(OWNER) && !tag.getUUID(OWNER).equals(a.getUUID()) && !tag.getBoolean("rasy_help")) {
            e.setCanceled(true);
            Say.line(a, t("not_your_fight").withStyle(net.minecraft.ChatFormatting.RED));
        } else if (Kins.ALL.stream().anyMatch(k -> k.bosses().contains(id(e.getEntity())))) {
            if (!tag.hasUUID(TAINT)) tag.putUUID(TAINT, a.getUUID());
            else if (!tag.getUUID(TAINT).equals(a.getUUID())) tag.putBoolean(SHARED, true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void death(LivingDeathEvent e) {
        LivingEntity dead = e.getEntity();
        if (dead instanceof ServerPlayer p) {
            Kin k = Kins.of(p);
            CompoundTag d = data(p);
            if (k != null && d.getBoolean("active") && k.mortal(p, d, quest(p))) fail(p, "death");
            return;
        }
        if (!(dead.level() instanceof ServerLevel l)) return;
        for (ServerPlayer p : List.copyOf(l.getServer().getPlayerList().getPlayers())) {
            CompoundTag d = data(p);
            Kin k = Kins.of(p);
            if (k != null && quest(p) > 0 && d.getBoolean("active") && p.isAlive()) k.died(p, d, quest(p), dead, e.getSource().getEntity());
        }
    }

    @SubscribeEvent
    static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.isEndConquered() || !(e.getEntity() instanceof ServerPlayer p)) return;
        Kin k = Kins.of(p);
        if (k == null) return;
        k.body(p, k.tier(p));
        p.setHealth(p.getMaxHealth());
    }

    @SubscribeEvent
    static void join(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) { TOLD.remove(p.getUUID()); sendState(p, false); }
    }

    @SubscribeEvent
    static void quit(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) { TOLD.remove(p.getUUID()); Guide.forget(p); bar(p, null, 0); }
    }

    private Quests() {}
}
