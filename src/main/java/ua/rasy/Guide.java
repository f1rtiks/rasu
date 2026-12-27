package ua.rasy;

import java.util.*;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import ua.rasy.folk.Site;

import static ua.rasy.Rasy.t;

/**
 * Лінія до того, кого чи що квест просить знайти, а де воно, не каже: боси, села, звичайні моби. Її купують за досвід.
 * Місце пам'ятає прогрес гравця, поки не пройдено квест: смерть, провал і нова спроба його не стирають.
 * Місця, куди квест веде сам ({@link Quests.Tale#goal}), безкоштовні й сюди не потрапляють.
 */
public final class Guide {
    /** Споруда, де живе бос. */
    private record Home(ResourceKey<Level> dim, String structure, String place) {}

    /** Ціль, яку можна купити: live — чи це вона сама, homes — де її шукати (порожньо — лише серед живих поруч), fits — чи годиться знайдене місце. */
    public record Lead(String key, Component name, Predicate<Entity> live, List<Home> homes, Predicate<BlockPos> fits, boolean mob) {}

    /** Скільки блоків довкола шукати живу ціль; ближче за HERE до споруди лінія вже не потрібна. */
    private static final int SIGHT = 64, HERE = 24, CLOSE = 6;
    private static final ResourceKey<Level> TWILIGHT = ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, ResourceLocation.parse("twilightforest:twilight_forest"));
    private static final Map<String, Home> HOMES = new HashMap<>();
    /** Боси, про яких є підказка rasy.home.*, хоч би де вони жили. */
    private static final Set<String> TOLD = new HashSet<>(Set.of("minecraft:wither", "minecraft:ravager"));

    static {
        home("irons_spellbooks:dead_king", Level.OVERWORLD, "irons_spellbooks:catacombs");
        home("irons_spellbooks:archevoker", Level.OVERWORLD, "irons_spellbooks:evoker_fort");
        home("irons_spellbooks:fire_boss", Level.NETHER, "irons_spellbooks:citadel");
        home("cataclysm:ignis", Level.NETHER, "cataclysm:burning_arena");
        home("cataclysm:maledictus", Level.OVERWORLD, "cataclysm:frosted_prison");
        home("cataclysm:kobolediator", Level.OVERWORLD, "cataclysm:cursed_pyramid");
        home("mowziesmobs:frostmaw", Level.OVERWORLD, "mowziesmobs:frostmaw_spawn");
        home("mowziesmobs:umvuthi", Level.OVERWORLD, "mowziesmobs:umvuthana_grove");
        home("mowziesmobs:ferrous_wroughtnaut", Level.OVERWORLD, "mowziesmobs:wrought_chamber");
        home("twilightforest:naga", TWILIGHT, "twilightforest:naga_courtyard");
        home("twilightforest:lich", TWILIGHT, "twilightforest:lich_tower");
        home("twilightforest:alpha_yeti", TWILIGHT, "twilightforest:yeti_cave");
        home("cataclysm:the_prowler", Level.OVERWORLD, "cataclysm:ancient_factory");
        home("cataclysm:the_harbinger", Level.OVERWORLD, "cataclysm:ancient_factory");
        home("cataclysm:netherite_monstrosity", Level.NETHER, "cataclysm:soul_black_smith");
        home("cataclysm:scylla", Level.OVERWORLD, "cataclysm:acropolis");
        home("cataclysm:ender_guardian", Level.END, "cataclysm:ruined_citadel");
        home("twilightforest:ur_ghast", TWILIGHT, "twilightforest:dark_tower");
        home("minecraft:warden", Level.OVERWORLD, "minecraft:ancient_city");
        home("minecraft:elder_guardian", Level.OVERWORLD, "minecraft:monument");
        home("minecraft:evoker", Level.OVERWORLD, "minecraft:mansion");
        home("minecraft:ender_dragon", Level.OVERWORLD, "minecraft:stronghold");
    }

    private static void home(String boss, ResourceKey<Level> dim, String structure) {
        HOMES.put(boss, new Home(dim, structure, structure.substring(structure.indexOf(':') + 1)));
        TOLD.add(boss);
    }

    // ── цілі ───────────────────────────────────────────────────────────────

    public static Lead boss(String id) {
        Home h = HOMES.get(id);
        return new Lead(id, Quests.name(id), e -> Quests.id(e).equals(id), h == null ? List.of() : List.of(h), at -> true, false);
    }

    /** Село, про яке ще не йшлося: fits відсіює ті, де гравець уже був. */
    public static Lead village(Predicate<BlockPos> fits) {
        return new Lead("village", t("place.village"), e -> false, List.of(new Home(Level.OVERWORLD, "#minecraft:village", "village")), fits, false);
    }

    /** Звичайний моб: веде до найближчого живого. */
    public static Lead mob(String key, Component name, Predicate<Entity> live) { return new Lead(key, name, live, List.of(), at -> true, true); }

    // ── що показати ────────────────────────────────────────────────────────

    /** Чим зараз є ціль: rank — що менший, то важливіше показати саме її; goal — куди вести. */
    private record Pick(Lead lead, int rank, RasyNet.Offer offer, BlockPos goal) {}

    /** Куплене в цьому квесті. */
    private static CompoundTag bought(ServerPlayer p) {
        CompoundTag g = Quests.data(p).getCompound("guide");
        return g.getInt("q") == Quests.quest(p) ? g : new CompoundTag();
    }

    /** Жива ціль поруч; доки вона жива, лінія не перескакує на іншу. */
    private static final Map<UUID, UUID> AIM = new HashMap<>();
    private static final Map<UUID, Map<String, BlockPos>> MISSED = new HashMap<>();

    private static Entity near(ServerPlayer p, Lead l) {
        ServerLevel w = p.serverLevel();
        UUID was = AIM.get(p.getUUID());
        if (was != null && w.getEntity(was) instanceof LivingEntity e && e.isAlive() && l.live.test(e) && e.distanceTo(p) < SIGHT * 1.5) return e;
        return w.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(SIGHT), e -> e != p && e.isAlive() && l.live.test(e))
                .stream().min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
    }

    private static double far(ServerPlayer p, BlockPos at) { var v = Site.pos(p); return Math.hypot(at.getX() + .5 - v.x, at.getZ() + .5 - v.z); }

    private static Pick look(ServerPlayer p, Lead l) {
        CompoundTag all = bought(p);
        boolean own = all.contains(l.key);
        int price = (l.mob ? RasyConfig.GUIDE_MOB : RasyConfig.GUIDE_BOSS).get();
        String dim = p.level().dimension().location().toString();
        if (l.mob) {
            Entity e = near(p, l);
            if (e == null) return new Pick(l, own ? 2 : 4, RasyNet.Offer.info(t("guide.nobody", l.name)), null);
            return own ? on(p, l, e) : new Pick(l, 1, RasyNet.Offer.sell(t("guide.buy"), price), null);
        }
        CompoundTag at = all.getCompound(l.key);
        if (own && l.fits.test(BlockPos.of(at.getLong("p")))) {
            Entity e = near(p, l);
            if (e != null) return on(p, l, e);
            Component place = t("place." + at.getString("place"));
            if (!at.getString("d").equals(dim)) return new Pick(l, 3, RasyNet.Offer.info(go(at.getString("d"))), null);
            BlockPos to = BlockPos.of(at.getLong("p"));
            // на місці, а боса немає: хтось випередив; можна купити інше
            if (far(p, to) < HERE) return new Pick(l, 1, RasyNet.Offer.sell(t("guide.other"), price), null);
            return new Pick(l, 0, RasyNet.Offer.on(t("guide.on", place)), at.contains("y") ? to.atY(at.getInt("y")) : to.atY(RasyNet.Quest.FLAT));
        }
        BlockPos missed = MISSED.getOrDefault(p.getUUID(), Map.of()).get(l.key);
        for (Home h : l.homes) if (h.dim.location().toString().equals(dim) && Site.known(p.serverLevel(), h.structure)) {
            if (missed != null && far(p, missed) < 500) return new Pick(l, 4, RasyNet.Offer.info(t("guide.none", t("place." + h.place))), null);
            return new Pick(l, 1, RasyNet.Offer.sell(t("guide.buy"), price), null);
        }
        if (!l.homes.isEmpty() && !l.homes.getFirst().dim.location().toString().equals(dim) && p.server.getLevel(l.homes.getFirst().dim) != null) return new Pick(l, 3, RasyNet.Offer.info(go(l.homes.getFirst().dim.location().toString())), null);
        return new Pick(l, 5, RasyNet.Offer.NONE, null);
    }

    private static Pick on(ServerPlayer p, Lead l, Entity e) {
        AIM.put(p.getUUID(), e.getUUID());
        return new Pick(l, 0, RasyNet.Offer.on(t("guide.on", l.name)), e.distanceTo(p) > CLOSE ? e.blockPosition() : null);
    }

    private static Component go(String dim) { return t("guide.go." + dim.substring(dim.indexOf(':') + 1)); }

    /** Найкраща з цілей: спершу куплена в цьому світі, далі та, яку тут можна купити. */
    private static Pick pick(ServerPlayer p, List<Lead> leads) {
        return leads.stream().map(l -> look(p, l)).min(Comparator.comparingInt(Pick::rank)).orElse(null);
    }

    /** Дописує в розповідь про квест, де шукати ціль, пропозицію купити шлях і саму мету, якщо шлях куплено. */
    static void tell(ServerPlayer p, Quests.Tale tale) {
        if (tale.goal || tale.leads.isEmpty()) return;
        Pick k = pick(p, tale.leads);
        String id = k.lead.key;
        if (TOLD.contains(id)) tale.hint = tale.hint.copy().append(" ").append(k.lead.name).append(": ").append(t("home." + id.substring(id.indexOf(':') + 1))).append(".");
        tale.offer = k.offer;
        if (k.goal != null) { tale.goal(k.goal.getX(), k.goal.getZ()); tale.y = k.goal.getY(); }
    }

    // ── купівля ────────────────────────────────────────────────────────────

    /** Клієнт утримав клавішу. Досвід списується, лише коли місце справді знайдено. */
    public static boolean buy(ServerPlayer p) {
        CompoundTag d = Quests.data(p);
        Kin kin = Kins.of(p);
        int q = Quests.quest(p);
        if (kin == null || q == 0 || !d.getBoolean("active") || !p.isAlive()) return false;
        Quests.Tale tale = new Quests.Tale();
        kin.describe(p, d, q, tale);
        if (tale.goal || tale.leads.isEmpty()) return false;
        Pick k = pick(p, tale.leads);
        if (k.offer.price() <= 0) return false;
        if (p.experienceLevel < k.offer.price()) { Quests.note(p, "no_xp", k.offer.price()); return false; }
        CompoundTag at = new CompoundTag();
        if (!k.lead.mob && !find(p, k.lead, bought(p).getCompound(k.lead.key), at)) return false;
        p.giveExperienceLevels(-k.offer.price());
        CompoundTag all = bought(p);
        all.putInt("q", q);
        all.put(k.lead.key, at);
        d.put("guide", all);
        p.playNotifySound(SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, .4f, 1.4f);
        return true;
    }

    /** Найближча споруда, крім тих, де гравець уже був і боса не застав. */
    private static boolean find(ServerPlayer p, Lead l, CompoundTag was, CompoundTag at) {
        BlockPos here = BlockPos.containing(Site.pos(p));
        List<Long> seen = new ArrayList<>();
        for (long n : was.getLongArray("seen")) seen.add(n);
        if (was.contains("p")) seen.add(was.getLong("p"));
        for (Home h : l.homes) if (p.level().dimension() == h.dim) {
            BlockPos to = Site.structure(p.serverLevel(), here, List.of(h.structure), a -> l.fits.test(a) && !seen.contains(a.asLong()));
            if (to != null) {
                at.putString("d", h.dim.location().toString());
                at.putLong("p", to.asLong());
                at.putString("place", h.place);
                at.putLongArray("seen", seen);
                Integer y = Site.depth(p.serverLevel(), to, h.structure);
                if (y != null) at.putInt("y", y);
                return true;
            }
            MISSED.computeIfAbsent(p.getUUID(), u -> new HashMap<>()).put(l.key, here);
            Quests.note(p, "guide.none", t("place." + h.place));
        }
        return false;
    }

    static void forget(ServerPlayer p) { AIM.remove(p.getUUID()); MISSED.remove(p.getUUID()); }

    private Guide() {}
}
