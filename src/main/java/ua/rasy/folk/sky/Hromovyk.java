package ua.rasy.folk.sky;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.*;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Громовик: народжений у грозі. */
public final class Hromovyk extends Folk {
    public static final Hromovyk KIN = new Hromovyk();
    public final Skill SPARK = skill("SPARK", 1, 3), EATER = skill("EATER", 2, 3), BALL = spell("BALL", 3, "ball_lightning"), RAIN = skill("RAIN", 3, 3), LANCE = spell("LANCE", 4, "lightning_lance"), ARC = skill("ARC", 4, 3),
            ASCEND = spell("ASCEND", 5, "ascension"), FRIEND = action("FRIEND", 5, 3);

    private Hromovyk() {
        super(14, "hromovyk");
        flaw("clear", "irons_spellbooks:spell_power", PART, p -> !p.level().isRaining(), -.2);
        gift(RAIN, "generic.movement_speed", PART, p -> p.level().isRainingAt(p.blockPosition().above()), .15, .2, .25);

        trail(1).from(Level.OVERWORLD).add(0, new Tenth());
        trail(2).from(Level.OVERWORLD).add(0, new Dodge());
        trail(3).from(Level.OVERWORLD)
                .add(0, new Marks(5, Marks.How.CLICK, "", () -> Rasy.MARK.get().defaultBlockState(), () -> Rasy.MARK.get().defaultBlockState()).spread(14, 34).ordered().glow(ParticleTypes.ELECTRIC_SPARK)
                        .drawn(Hromovyk::pylons).second(Hromovyk::burden)
                        .done((r, i) -> { Look.show(r.p, Look.at(Look.ZAP, BlockPos.of(Marks.all(r).get(i).getLong("p"))).n(1)); if (i < 4) Hold.foes(r, 2, "minecraft:husk"); })
                        .oops((r, l) -> { for (BlockPos b : l) Look.show(r.p, Look.at(Look.ZAP, b)); }).within(180).soft())
                .add(1, new Giant().deadly());
        trail(4).from(Level.OVERWORLD).add(0, new Hexed().deadly().rules(Rule.NO_ARMOR, new Rule("shield", false, p -> true, Hromovyk::pierce)));
        trail(5).from(Level.OVERWORLD).add(0, new Slay(Foe.of("Сциллу", "Древнього вартового", "cataclysm:scylla", "minecraft:elder_guardian"), Foe.of("", "", "minecraft:warden")) {
            @Override protected void begin(Run r) { storm(r.l(), 2400); }
            @Override protected void second(Run r) { if (!r.l().isThundering()) storm(r.l(), 60); }
            @Override protected void died(Run r, LivingEntity dead, Entity killer) {
                if (bosses().contains(Quests.id(dead)) && Run.since(r.p, r.m, "bolted") > 2) { r.note("hromovyk.not_bolt"); return; }
                super.died(r, dead, killer);
            }
        }.within(2400).deadly());
    }

    static void storm(ServerLevel l, int seconds) { l.setWeatherParameters(0, seconds * 20, true, true); }

    // ── блискавка ──────────────────────────────────────────────────────────

    private static final ResourceKey<DamageType> IRON = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "lightning_magic"));
    /** Шкода струмом від гравця. */
    static DamageSource volt(ServerPlayer p) { return p.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolder(IRON).map(h -> new DamageSource(h, p)).orElseGet(() -> new DamageSource(p.damageSources().lightningBolt().typeHolder(), p)); }

    /** Магія блискавки, справжня блискавка чи блискавична зброя Hazen 'n Stuff. */
    public static boolean lightning(DamageSource s) {
        if (s.is(DamageTypeTags.IS_LIGHTNING) || Rule.school(s, "lightning")) return true;
        String type = s.typeHolder().unwrapKey().map(k -> k.location().getPath()).orElse("");
        if (type.contains("lightning") || type.contains("electr")) return true;
        ItemStack w = s.getWeaponItem();
        return w != null && Rule.from(w, "hazennstuff") && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(w.getItem()).getPath().matches(".*(sky|thunder|storm|volt|lightning).*");
    }

    /** Удари, що б'ють у землю: коло звужується, тоді блискавка. Повертає -1 — нічого, 0 — золота впала повз, 1 — золота влучила в гравця. */
    private static final class Bolts {
        static void aim(Run r, Vec3 at, int ticks, boolean gold) {
            BlockPos b = Site.floor(r.l(), (int) Math.floor(at.x), (int) Math.floor(at.y), (int) Math.floor(at.z), 6);
            Vec3 to = b == null ? at : new Vec3(at.x, b.getY(), at.z);
            CompoundTag c = new CompoundTag();
            c.putDouble("x", to.x); c.putDouble("y", to.y); c.putDouble("z", to.z); c.putInt("t", ticks); c.putBoolean("g", gold);
            if (!r.s().contains("bolts")) r.s().put("bolts", new ListTag());
            r.s().getList("bolts", Tag.TAG_COMPOUND).add(c);
            Look.show(r.p, Look.at(Look.AIM, to).n(ticks | (gold ? 256 : 0)));
        }
        static int tick(Run r, float hurt) {
            ListTag all = r.s().getList("bolts", Tag.TAG_COMPOUND);
            int gold = -1;
            for (int i = all.size() - 1; i >= 0; i--) {
                CompoundTag c = all.getCompound(i);
                c.putInt("t", c.getInt("t") - 1);
                if (c.getInt("t") > 0) continue;
                all.remove(i);
                Vec3 at = new Vec3(c.getDouble("x"), c.getDouble("y"), c.getDouble("z"));
                Look.show(r.p, Look.at(Look.ZAP, at).n(c.getBoolean("g") ? 2 : 0));
                r.l().playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.WEATHER, 1.4f, .8f + r.p.getRandom().nextFloat() * .4f);
                boolean in = Math.hypot(r.p.getX() - at.x, r.p.getZ() - at.z) < 2.1 && Math.abs(r.p.getY() - at.y) < 4;
                if (c.getBoolean("g")) { gold = in ? 1 : 0; continue; }
                if (in) r.p.hurt(r.p.damageSources().magic(), hurt);
            }
            return gold;
        }
    }

    // ── I ──────────────────────────────────────────────────────────────────

    /** Дев'ять ударів по звичайних, десятий по тому, що світиться. Тричі. */
    private static final class Tenth extends Stage {
        @Override protected boolean roams(Run r) { return true; }
        @Override protected void begin(Run r) { for (int i = 0; i < 3; i++) call(r, i); mark(r); }
        private static Mob call(Run r, int i) {
            Mob m = r.foe("minecraft:zombie", 7, 13, 100, 2, null);
            if (m == null) return null;
            m.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
            r.s().putUUID("z" + i, m.getUUID());
            return m;
        }
        private static void mark(Run r) { call(r, 3); }
        private static int who(Run r, LivingEntity m) { for (int i = 0; i < 4; i++) if (r.s().hasUUID("z" + i) && r.s().getUUID("z" + i).equals(m.getUUID())) return i; return -1; }
        @Override protected void second(Run r) {
            for (int i = 0; i < 4; i++) {
                if (!(r.entity("z" + i) instanceof Mob m) || !m.isAlive() || m.distanceTo(r.p) > 48) { if (r.entity("z" + i) instanceof Mob m) m.discard(); call(r, i); continue; }
                m.setHealth(m.getMaxHealth()); m.clearFire();
                if (m.getTarget() == null) m.setTarget(r.p);
                if (i == 3) Look.show(r.p, Look.on(Look.MARKED, m).v(r.s().getInt("c") == 9 ? 1 : 0, 0));
            }
            count(r);
        }
        private static void count(Run r) { Look.show(r.p, Look.on(Look.SPARKS, r.p).n(r.s().getInt("c"))); }
        @Override protected void dealt(Run r, LivingEntity to, DamageSource s, float amount) {
            int i = who(r, to), c = r.s().getInt("c");
            if (i < 0 || r.s().getInt("tick") == r.p.tickCount) return;                                  // один замах — один удар, скільки б ворогів він не зачепив
            r.s().putInt("tick", r.p.tickCount);
            if ((c == 9) != (i == 3)) {
                r.s().putInt("c", 0);
                r.note("hromovyk.astray");
                r.sound(SoundEvents.FIRE_EXTINGUISH, 1.4f);
                Look.show(r.p, Look.at(Look.ZAP, r.p.position()));
            } else if (c < 9) { r.s().putInt("c", c + 1); r.sound(SoundEvents.NOTE_BLOCK_BIT.value(), .6f + c * .11f); if (c == 8) r.sound(SoundEvents.TRIDENT_THUNDER.value(), 1.8f); }
            else {
                r.s().putInt("c", 0);
                r.s().putInt("n", have(r) + 1);
                Look.show(r.p, Look.at(Look.ZAP, to.position()).n(1));
                r.sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 1.4f);
                to.discard();
                if (have(r) >= 3) { r.next(); return; }
                Quests.step(r.p, "hromovyk.ten", have(r));
                mark(r);
            }
            count(r);
        }
        @Override protected void end(Run r) { r.each(80, r::vanish); }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 3; }
        @Override protected net.minecraft.network.chat.Component hint(Run r) { return r.text(r.s().getInt("c") == 9 ? "now" : "count", r.s().getInt("c")); }
    }

    // ── II ─────────────────────────────────────────────────────────────────

    /** Три пагорби під блискавками; наприкінці останню треба прийняти на себе. */
    private static final class Dodge extends Stage {
        static final int[] LAST = {50, 60, 70};
        Dodge() { soft(); }
        @Override protected void begin(Run r) { storm(r.l(), 900); hill(r); }
        private void hill(Run r) {
            BlockPos best = null;
            for (int i = 0; i < 60; i++) {
                double a = r.p.getRandom().nextDouble() * Math.PI * 2, d = 18 + r.p.getRandom().nextDouble() * 30;
                int x = (int) (r.p.getX() + Math.cos(a) * d), z = (int) (r.p.getZ() + Math.sin(a) * d);
                if (!Site.loaded(r.l(), x, z)) continue;
                BlockPos at = Site.top(r.l(), x, z);
                if (Site.stand(r.l(), at) && (best == null || at.getY() > best.getY())) best = at;
            }
            if (best == null) best = r.p.blockPosition();
            r.s().putLong("hill", best.asLong());
            r.s().putInt("clock", LAST[have(r)]);
            r.s().putBoolean("on", false);
        }
        @Override protected void second(Run r) {
            CompoundTag s = r.s();
            if (r.l().getRainLevel(1) < .5) storm(r.l(), 600);
            BlockPos h = goal(r);
            double far = Math.hypot(r.p.getX() - h.getX() - .5, r.p.getZ() - h.getZ() - .5);
            if (!s.getBoolean("on")) { r.beacon(ParticleTypes.ELECTRIC_SPARK, h, 30); if (far < 6) { s.putBoolean("on", true); r.sound(SoundEvents.LIGHTNING_BOLT_THUNDER, .8f); } return; }
            if (far > 16) { r.note("hromovyk.hill"); r.beacon(ParticleTypes.ELECTRIC_SPARK, h, 30); return; }
            int left = s.getInt("clock");
            if (left > 0) s.putInt("clock", left - 1);
            else if (!s.getBoolean("gold")) {
                s.putBoolean("gold", true);
                double a = r.p.getRandom().nextDouble() * Math.PI * 2;
                Bolts.aim(r, h.getBottomCenter().add(Math.cos(a) * 6, 0, Math.sin(a) * 6), 70, true);
                r.note("hromovyk.last"); r.sound(SoundEvents.TRIDENT_THUNDER.value(), 1.6f);
            }
        }
        @Override protected void tick(Run r) {
            CompoundTag s = r.s();
            if (!s.contains("hill")) return;
            int gold = Bolts.tick(r, 5);
            if (gold == 0) { s.putBoolean("gold", false); s.putInt("clock", 8); r.note("hromovyk.missed"); return; }
            if (gold == 1) {
                r.s().putInt("n", have(r) + 1);
                s.putBoolean("gold", false);
                if (have(r) >= 3) { r.next(); return; }
                Quests.step(r.p, "hromovyk.hills", have(r));
                hill(r);
                return;
            }
            if (!s.getBoolean("on") || s.getInt("clock") <= 1 || r.p.position().distanceTo(goal(r).getBottomCenter()) > 20) return;
            int every = 26 - have(r) * 6, t = r.p.tickCount;
            if (t % every == 0) Bolts.aim(r, r.p.position().add(r.p.getKnownMovement().multiply(20, 0, 20)), 34 - 4 * have(r), false);     // туди, куди біжиш
            if (t % every == every / 2) Bolts.aim(r, r.p.position().add((r.p.getRandom().nextDouble() - .5) * 14, 0, (r.p.getRandom().nextDouble() - .5) * 14), 30, false);
        }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 3; }
        @Override protected BlockPos goal(Run r) { return BlockPos.of(r.s().getLong("hill")); }
        @Override protected net.minecraft.network.chat.Component hint(Run r) { return r.text(r.s().getBoolean("gold") ? "gold" : r.s().getBoolean("on") ? "dodge" : "climb"); }
    }

    // ── III ────────────────────────────────────────────────────────────────

    private static void pylons(Run r) {
        List<CompoundTag> all = Marks.all(r);
        List<Look> out = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) out.add(Look.at(Look.PYLON, BlockPos.of(all.get(i).getLong("p"))).n(all.get(i).getInt("lit") > 0 ? -i - 1 : i + 1));
        Look.show(r.p, out);
    }
    /** Заряд їсть здоров'я, поки його несеш. */
    private static void burden(Run r) {
        long done = Marks.all(r).stream().filter(c -> c.getInt("lit") > 0).count();
        Look.show(r.p, Look.on(Look.CHARGE, r.p).v(1 - done / 5.0 + .1, 0));
        if (r.p.tickCount / 20 % 7 == 0 && r.p.getHealth() > 4) { r.p.hurt(r.p.damageSources().magic(), 1); r.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, .5f); }
    }

    /** Мідний велетень виходить із землі й б'є навколо себе струмом. */
    private static final class Giant extends Duel {
        Giant() {
            super(Foe.of("", "", "minecraft:iron_golem"), 170, 11, "giant");
            dress((r, m) -> { Run.set(m, Attributes.MOVEMENT_SPEED, .3); Look.show(r.p, Look.on(Look.RISEN, m)); r.l().playSound(null, m.blockPosition(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.HOSTILE, 3, .4f); });
            each((r, m) -> {
                Look.show(r.p, Look.on(Look.GIANT, m).v(m.getHealth() / m.getMaxHealth(), 0));
                if (r.p.tickCount / 20 % 5 != 0) return;
                int n = m.getHealth() < m.getMaxHealth() / 2 ? 5 : 3;
                Bolts.aim(r, r.p.position(), 26, false);
                for (int i = 1; i < n; i++) { double a = i * 6.283 / (n - 1); Bolts.aim(r, r.p.position().add(Math.cos(a) * 4, 0, Math.sin(a) * 4), 32, false); }
                r.l().playSound(null, m.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 1.6f, 1.4f);
            });
        }
        @Override protected void tick(Run r) { Bolts.tick(r, 6); }
    }

    // ── IV ─────────────────────────────────────────────────────────────────

    /** Візер під шістьма пластинами: їх вибиває лише блискавка. Без пластин він беззахисний 20 секунд. */
    private static final class Hexed extends Duel {
        Hexed() {
            super(Foe.of("", "", "minecraft:wither"), 0, 0, null);
            each((r, m) -> {
                if (!r.l().isThundering()) storm(r.l(), 600);
                int n = r.m.getInt("hex"), bare = r.m.getInt("bare");
                if (n == 0 && bare > 0) { r.m.putInt("bare", bare - 1); if (bare == 1) { r.m.putInt("hex", 6); r.sound(SoundEvents.BEACON_ACTIVATE, 1.4f); r.note("hromovyk.shield"); } }
                show(r, m);
            });
        }
        static void show(Run r, Entity m) { Look.show(r.p, Look.on(Look.HEXES, m).n(r.m.getInt("hex")).v(r.m.getInt("bare") / 20.0, 0)); }
        @Override protected void begin(Run r) { r.m.putInt("hex", 6); storm(r.l(), 1200); super.begin(r); }
        @Override protected void cast(Run r, String what) { if (what.equals("BOLT")) chip(r); }
        @Override protected net.minecraft.network.chat.Component hint(Run r) { return r.m.getInt("hex") > 0 ? r.text("plates", r.m.getInt("hex")) : r.text("bare", r.m.getInt("bare")); }
        static void chip(Run r) {
            if (r.m.getInt("hex") == 0 || Run.since(r.p, r.m, "chip") < 12) return;
            r.m.putInt("chip", r.p.tickCount);
            r.m.putInt("hex", r.m.getInt("hex") - 1);
            Entity e = r.entity("foe");
            if (e != null) { Look.show(r.p, Look.on(Look.PLATED, e).n(r.m.getInt("hex"))); show(r, e); }
            if (r.m.getInt("hex") == 0) { r.m.putInt("bare", 20); r.note("hromovyk.bare"); }
        }
    }
    private static boolean pierce(ServerPlayer p, DamageSource s) {
        Run r = Trail.of(p);
        if (r == null || r.m.getInt("hex") == 0) return true;
        if (lightning(s)) Hexed.chip(r);
        return false;
    }

    // ── навички ────────────────────────────────────────────────────────────

    /** Чи саме зараз б'є наш власний струм: він не рахується новим ударом. */
    private static boolean zapping;

    @Override
    public void live(ServerPlayer p, int tier) {
        int c = Quests.data(p).getInt("spark");
        if (c > 0 && Quests.level(p, SPARK) > 0 && !(Trail.of(p) != null && Trail.of(p).stage() instanceof Tenth)) Look.show(p, Look.on(Look.SPARKS, p).n(c));
    }

    @Override
    public void strike(ServerPlayer p, int tier, LivingEntity to, LivingIncomingDamageEvent e) {
        Run r = Trail.of(p);
        if (r != null && lightning(e.getSource())) r.m.putInt("bolted", p.tickCount);
        // V: останній удар має завдати блискавка, інші його лише підводять до межі
        if (r != null && r.m.getInt("q") == 5 && (Quests.id(to).equals("minecraft:warden") || Quests.id(to).equals("cataclysm:scylla") || Quests.id(to).equals("minecraft:elder_guardian")) && !lightning(e.getSource()) && e.getAmount() >= to.getHealth()) {
            e.setAmount(Math.max(0, to.getHealth() - 1));
            r.note("hromovyk.finish");
        }
    }

    @Override
    public void struck(ServerPlayer p, int tier, LivingEntity to, LivingDamageEvent.Post e) {
        int l = Quests.level(p, SPARK);
        if (zapping || l == 0 || e.getSource().getDirectEntity() != p) return;
        CompoundTag d = Quests.data(p);
        if (d.getInt("sparkAt") == p.tickCount) return;
        d.putInt("sparkAt", p.tickCount);
        int c = d.getInt("spark") + 1;
        d.putInt("spark", c % 10);
        if (c < 10) return;
        zap(p, to, 3 + 2 * l);
        int a = Quests.level(p, ARC);
        if (a > 0) p.serverLevel().getEntitiesOfClass(LivingEntity.class, to.getBoundingBox().inflate(7), o -> o != to && o != p && o.isAlive() && (o instanceof Enemy || o instanceof Mob m && m.getTarget() == p)).stream()
                .sorted(Comparator.comparingDouble(o -> o.distanceToSqr(to))).limit(2 + a).forEach(o -> { Look.show(p, Look.on(Look.ZAP, to).at(o.position().add(0, 1, 0)).n(3)); zap(p, o, 2 + 2 * l); });
    }
    static void zap(ServerPlayer p, LivingEntity to, float dmg) {
        zapping = true;
        try { to.invulnerableTime = 0; to.hurt(volt(p), dmg); } finally { zapping = false; }
        Look.show(p, Look.at(Look.ZAP, to.position()).n(1));
        p.serverLevel().playSound(null, to.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, .5f, 1.8f);
    }

    @Override
    public void harm(ServerPlayer p, int tier, LivingIncomingDamageEvent e) {
        int l = Quests.level(p, EATER);
        if (l == 0 || !lightning(e.getSource())) return;
        e.setCanceled(true);
        if (Run.since(p, Quests.data(p), "ate") < 20) return;
        Quests.data(p).putInt("ate", p.tickCount);
        p.heal(2 + 2 * l);
        p.clearFire();
        Look.show(p, Look.at(Look.ZAP, p.position()).n(1));
    }

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        storm(p.server.overworld(), 120 + 60 * level);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 6, .8f);
        return 600;
    }
}
