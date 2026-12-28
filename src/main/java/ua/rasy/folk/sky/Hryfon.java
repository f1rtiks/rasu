package ua.rasy.folk.sky;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.entity.living.*;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Грифон: крилатий хижак. */
public final class Hryfon extends Folk {
    public static final Hryfon KIN = new Hryfon();
    public final Skill PLUME = skill("PLUME", 1, 1), FLAP = action("FLAP", 1, 3), WINGS = skill("WINGS", 2, 1), DIVE = skill("DIVE", 3, 3), TAIL = action("TAIL", 4, 3), HUNTER = skill("HUNTER", 4, 3),
            FLIGHT = action("FLIGHT", 5, 3), SCREAM = action("SCREAM", 5, 3), CRASH = skill("CRASH", 5, 3);

    private Hryfon() {
        super(13, "hryfon");
        flaw("low", "generic.attack_damage", PART, Hryfon::cramped, -.25);
        gift(HUNTER, "generic.max_health", ADD, 6, 8, 10);
        gift(FLIGHT, "neoforge:creative_flight", ADD, p -> on(p, FLIGHT), 1, 1, 1);

        Rule bare = Rule.fatal("no_elytra", p -> !p.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA));
        trail(1).from(Level.OVERWORLD).add(0, new Feathers());
        trail(2).from(Level.OVERWORLD).add(0, new Leaps().within(420).soft().rules(bare));
        trail(3).from(Level.OVERWORLD).add(0, new Egg());
        trail(4).from(Level.END).add(0, new Rings(15, 5, Rings.wave(30, 12, 9)) {
            @Override protected void begin(Run r) { super.begin(r); r.s().putLong("base", r.p.blockPosition().asLong()); }
            @Override protected void second(Run r) { super.second(r); column(r, BlockPos.of(r.s().getLong("base")), 30); if (r.p.getY() < r.l().getMinBuildHeight() + 5) { BlockPos b = BlockPos.of(r.s().getLong("base")); r.p.teleportTo(b.getX() + .5, b.getY(), b.getZ() + .5); r.p.resetFallDistance(); r.redo("again"); } }
            @Override protected void tick(Run r) { lift(r, BlockPos.of(r.s().getLong("base")), 30); super.tick(r); }
        }.rival(95).drawn(1).passed(r -> push(r.p, r.p.getLookAngle().scale(1.5).add(0, .25, 0))).soft())
                .add(1, new Slay(Foe.of("", "", "minecraft:ender_dragon")).deadly().rules(Rule.blow("no_bow", (p, s) -> !s.is(DamageTypeTags.IS_PROJECTILE))));
        trail(5).add(0, new Slay(Foe.of("Ур-гаста", "Древнього вартового", "twilightforest:ur_ghast", "minecraft:elder_guardian"), Foe.of("", "", "minecraft:wither"), Foe.of("", "", "minecraft:ender_dragon")) {
            @Override protected void second(Run r) { aloft(r, bosses()); }
        }.deadly());
    }

    // ── вітер ──────────────────────────────────────────────────────────────

    /** Штовхає гравця, не гублячи його власного руху: сервер той рух знає лише з пакетів клієнта. */
    static void push(ServerPlayer p, Vec3 v) { p.setDeltaMovement(p.getKnownMovement().scale(.4).add(v)); p.hurtMarked = true; p.resetFallDistance(); }

    static void column(Run r, BlockPos at, int height) { Look.show(r.p, Look.at(Look.THERMAL, at).n(height)); }

    /** Стовп теплого вітру несе вгору кожного, хто в ньому. Присядь, щоб не ніс. */
    static boolean lift(Run r, BlockPos at, int height) {
        Vec3 d = r.p.position().subtract(at.getBottomCenter());
        if (Math.hypot(d.x, d.z) > (r.p.isFallFlying() ? 5.5 : 3) || d.y < -3 || d.y > height || r.p.isShiftKeyDown()) return false;
        if (r.p.tickCount % 3 == 0) {
            Vec3 k = r.p.getKnownMovement();
            r.p.setDeltaMovement(k.x, Math.max(k.y, r.p.isFallFlying() ? 1.5 : .85), k.z);
            r.p.hurtMarked = true;
        }
        r.p.resetFallDistance();
        return true;
    }

    private static int top(Run r, double x, double z) { return r.l().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)); }

    // ── I ──────────────────────────────────────────────────────────────────

    /** Крива падіння пір'їни для клієнта. */
    public static Vec3 feather(double t) { return Feathers.way(t); }

    /** П'ять пір'їн падають маятником. Ловити лише в повітрі. */
    private static final class Feathers extends Stage {
        static final int HIGH = 36;
        static final double SINK = .16;

        @Override protected void begin(Run r) { r.s().putLong("base", Site.near(r.l(), r.p.blockPosition(), 3, 7, r.p.getRandom()).asLong()); drop(r); }
        private static BlockPos base(Run r) { return BlockPos.of(r.s().getLong("base")); }
        private void drop(Run r) {
            double a = r.p.getRandom().nextDouble() * Math.PI * 2, d = 6 + have(r) * 1.6;
            Vec3 at = base(r).getBottomCenter().add(Math.cos(a) * d, HIGH + 2, Math.sin(a) * d);
            r.s().putDouble("x", at.x); r.s().putDouble("y", at.y); r.s().putDouble("z", at.z);
            r.s().putInt("t", 0);
        }
        private static Vec3 start(Run r) { return new Vec3(r.s().getDouble("x"), r.s().getDouble("y"), r.s().getDouble("z")); }
        /** Де пір'їна за t тактів; клієнт рахує так само. */
        public static Vec3 way(double t) { return new Vec3(Math.sin(t * .085) * 1.9, -SINK * t - Math.abs(Math.cos(t * .085)) * .5, Math.sin(t * .031) * 1.2); }
        private void show(Run r) { Look.show(r.p, Look.at(Look.FEATHER, start(r)).n(have(r)).v(r.s().getInt("t") > 0 ? 1 : 0, 0).age(r.s().getInt("t"))); }

        @Override protected void second(Run r) { show(r); column(r, base(r), HIGH); }
        @Override protected void tick(Run r) {
            lift(r, base(r), HIGH);
            int t = r.s().getInt("t");
            if (t == 0) { if (r.p.getY() < base(r).getY() + HIGH - 12) return; r.sound(SoundEvents.ELYTRA_FLYING, 1.6f); }          // чекає, доки гравець підлетить
            r.s().putInt("t", t + 1);
            if (t == 0) show(r);
            Vec3 at = start(r).add(way(t));
            if (!r.p.onGround() && r.p.getEyePosition().subtract(0, .5, 0).distanceTo(at) < 2.7) {
                r.sound(SoundEvents.AMETHYST_BLOCK_CHIME, .9f + have(r) * .15f);
                Look.show(r.p, Look.at(Look.SLAPPED, at).n(2));
                r.s().putInt("n", have(r) + 1);
                if (have(r) >= 5) { r.next(); return; }
                Quests.step(r.p, "hryfon.feather", have(r));
                drop(r);
            } else if (at.y < top(r, at.x, at.z) + .1) { r.note("hryfon.feather_lost"); r.sound(SoundEvents.WOOL_FALL, .8f); drop(r); }
        }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 5; }
        @Override protected BlockPos goal(Run r) { return base(r); }
    }

    // ── II ─────────────────────────────────────────────────────────────────

    /** Три стрибки з висоти в гніздо три на три. */
    private static final class Leaps extends Stage {
        static final int HIGH = 62;
        @Override protected void begin(Run r) { set(r); }
        private void set(Run r) {
            int i = have(r);
            if (r.s().contains("nest")) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) r.place(nest(r).offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState());
            BlockPos b = Site.near(r.l(), r.p.blockPosition(), 3, 8, r.p.getRandom()), n = Site.near(r.l(), b, 20 + i * 6, 28 + i * 7, r.p.getRandom());
            r.s().putLong("base", b.asLong()); r.s().putLong("nest", n.asLong());
            r.s().putBoolean("up", false);
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) { r.place(n.offset(x, -1, z), Blocks.HAY_BLOCK.defaultBlockState()); for (int y = 0; y < 3; y++) if (!r.l().getBlockState(n.offset(x, y, z)).isAir()) r.place(n.offset(x, y, z), Blocks.AIR.defaultBlockState()); }
            second(r);
        }
        private static BlockPos nest(Run r) { return BlockPos.of(r.s().getLong("nest")); }
        private static BlockPos base(Run r) { return BlockPos.of(r.s().getLong("base")); }
        @Override protected void second(Run r) { column(r, base(r), HIGH); Look.show(r.p, Look.at(Look.NEST, nest(r)).n(1).v(r.s().getBoolean("up") ? 1 : 0, 0)); r.beacon(ParticleTypes.WAX_ON, nest(r), 20); }
        @Override protected void tick(Run r) {
            CompoundTag s = r.s();
            boolean in = lift(r, base(r), HIGH);
            if (!s.getBoolean("up")) { if (r.p.getY() > base(r).getY() + HIGH - 8) { s.putBoolean("up", true); r.sound(SoundEvents.ELYTRA_FLYING, 1.3f); r.note("hryfon.leap"); } return; }
            if (!in && have(r) > 0 && !r.p.onGround() && r.p.tickCount % 12 == 0) {               // бічний вітер на другому й третьому стрибку
                double a = r.p.tickCount * .02;
                Vec3 k = r.p.getKnownMovement();
                r.p.setDeltaMovement(k.add(Math.cos(a) * .07 * have(r), 0, Math.sin(a) * .07 * have(r))); r.p.hurtMarked = true;
                r.puff(ParticleTypes.CLOUD, r.p.position().subtract(Math.cos(a) * 2, -1, Math.sin(a) * 2), 3, .3, .02);
            }
            if (!r.p.onGround() && !r.p.isInWater()) return;
            Vec3 d = r.p.position().subtract(nest(r).getBottomCenter());
            if (Math.abs(d.x) < 1.9 && Math.abs(d.z) < 1.9 && Math.abs(d.y) < 1.5) {
                Look.show(r.p, Look.at(Look.DIVED, nest(r)));
                s.putInt("n", have(r) + 1);
                if (have(r) >= 3) { r.next(); return; }
                Quests.step(r.p, "hryfon.nest", have(r));
                set(r);
            } else { s.putBoolean("up", false); r.note("hryfon.beside", (int) Math.hypot(d.x, d.z)); r.sound(SoundEvents.WOOL_FALL, .6f); }
        }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 3; }
        @Override protected BlockPos goal(Run r) { return r.s().getBoolean("up") ? nest(r) : base(r); }
    }

    // ── III ────────────────────────────────────────────────────────────────

    /** Яйце в пазурах: стовпи тепла несуть угору, різкий рух, удар чи земля лишають тріщину. Четверта — кінець. */
    private static final class Egg extends Stage {
        static final int LENGTH = 1500, STEP = 95, HIGH = 55;
        Egg() { soft(); }
        /** Повернувся: знову стоїть на землі біля стовпа вітру, це не посадка. */
        @Override protected void back(Run r) { r.s().putBoolean("up", false); r.s().putInt("low", 0); }
        @Override protected void begin(Run r) {
            CompoundTag s = r.s();
            Vec3 at = r.p.position();
            s.putDouble("x", at.x); s.putDouble("z", at.z);
            s.putDouble("a", Math.toRadians(r.p.getYRot()));
            s.putString("dim", r.l().dimension().location().toString());
            s.putIntArray("h", new int[0]);
        }
        private Vec3 spot(Run r, int i) {
            double a = r.s().getDouble("a"), d = 10 + i * STEP, side = Math.sin(i * 1.9) * 22 * Math.min(1, i);
            return new Vec3(r.s().getDouble("x") - Math.sin(a) * d + Math.cos(a) * side, 0, r.s().getDouble("z") + Math.cos(a) * d + Math.sin(a) * side);
        }
        private BlockPos base(Run r, int i) { Vec3 v = spot(r, i); int[] h = r.s().getIntArray("h"); return BlockPos.containing(v.x, i < h.length ? h[i] : r.p.getBlockY(), v.z); }
        private double gone(Run r) { double a = r.s().getDouble("a"); return -(r.p.getX() - r.s().getDouble("x")) * Math.sin(a) + (r.p.getZ() - r.s().getDouble("z")) * Math.cos(a); }
        private int next(Run r) { return Math.max(0, (int) Math.ceil((gone(r) - 14) / STEP)); }

        @Override protected void second(Run r) {
            CompoundTag s = r.s();
            if (!s.getString("dim").equals(r.l().dimension().location().toString())) { r.fail("dimension"); return; }
            int[] h = s.getIntArray("h");
            while (h.length <= LENGTH / STEP) { Vec3 v = spot(r, h.length); if (!r.l().isLoaded(BlockPos.containing(v.x, 64, v.z))) break; h = Arrays.copyOf(h, h.length + 1); h[h.length - 1] = top(r, v.x, v.z); }
            s.putIntArray("h", h);
            int now = next(r);
            for (int i = Math.max(0, now - 1); i < Math.min(h.length, now + 3); i++) if (i * STEP + 10 < LENGTH) column(r, base(r, i), HIGH);
            Look.show(r.p, Look.on(Look.EGG, r.p).v(s.getInt("cracks") / 3.0, s.getInt("fear") > 0 ? 1 : 0));
            s.putInt("fear", Math.max(0, s.getInt("fear") - 1));
            int far = (int) gone(r);
            if (far > s.getInt("far")) s.putInt("far", far);
            if (s.getInt("far") >= LENGTH && !s.contains("nest")) { s.putLong("nest", Site.near(r.l(), BlockPos.containing(r.p.getX(), top(r, r.p.getX(), r.p.getZ()), r.p.getZ()), 0, 24, r.p.getRandom()).asLong()); r.note("hryfon.home"); }
            if (s.contains("nest")) {
                Look.show(r.p, Look.at(Look.NEST, nest(r)).n(2)); r.beacon(ParticleTypes.WAX_ON, nest(r), 24);
                if (r.p.position().distanceTo(nest(r).getBottomCenter()) < 4) { Quests.data(r.p).putBoolean("chick", true); Look.show(r.p, Look.at(Look.HATCH, nest(r))); r.next(); }
                return;
            }
            boolean up = s.getBoolean("up");
            if (!up && r.p.getY() > base(r, 0).getY() + 10) { up = true; s.putBoolean("up", true); }
            int low = up && (r.p.onGround() || r.p.isInWater()) ? s.getInt("low") + 1 : 0;
            s.putInt("low", low);
            if (low >= 3) { s.putInt("low", 0); crack(r); return; }
            if (up && r.p.tickCount / 20 % 14 == 0 && r.mine(80).size() < 3) for (int i = 0; i < 2; i++) {
                Mob m = r.spawn(i == 0 && Quests.exists("mowziesmobs:naga") && r.p.getRandom().nextInt(3) == 0 ? "mowziesmobs:naga" : "minecraft:phantom", r.p.blockPosition().offset(12 - 24 * i, 10, 12), 0, 0, null);
                if (m != null) m.setTarget(r.p);
            }
            r.each(200, m -> { if (m.distanceTo(r.p) > 90) m.discard(); });
        }
        private static BlockPos nest(Run r) { return BlockPos.of(r.s().getLong("nest")); }

        @Override protected void tick(Run r) {
            CompoundTag s = r.s();
            if (!s.contains("h")) return;
            boolean wind = false;
            for (int i = Math.max(0, next(r) - 1), n = s.getIntArray("h").length; i <= next(r) && i < n; i++) wind |= lift(r, base(r, i), HIGH);
            Vec3 k = r.p.getKnownMovement(), was = new Vec3(s.getDouble("kx"), s.getDouble("ky"), s.getDouble("kz"));
            s.putDouble("kx", k.x); s.putDouble("ky", k.y); s.putDouble("kz", k.z);
            int calm = wind ? 12 : Math.max(0, s.getInt("calm") - 1);
            s.putInt("calm", calm);
            if (calm == 0 && s.getBoolean("up") && k.subtract(was).length() > .6) crack(r);
        }
        @Override protected void hurt(Run r, DamageSource d, float amount) { if (r.s().getBoolean("up")) crack(r); }
        private void crack(Run r) {
            CompoundTag s = r.s();
            if (Run.since(r.p, s, "last") < 50) return;
            s.putInt("last", r.p.tickCount);
            int n = s.getInt("cracks") + 1;
            s.putInt("cracks", n); s.putInt("fear", 3);
            Look.show(r.p, Look.on(Look.EGG, r.p).v(n / 3.0, 1), Look.on(Look.CRACKED, r.p).n(n));
            if (n > 3) r.broken("egg"); else r.note("hryfon.crack", n);
        }
        @Override protected void end(Run r) { r.each(120, r::vanish); }
        @Override protected int have(Run r) { return Math.min(LENGTH, r.s().getInt("far")); }
        @Override protected int need(Run r) { return LENGTH; }
        @Override protected BlockPos goal(Run r) { return r.s().contains("nest") ? nest(r) : base(r, Math.min(next(r), LENGTH / STEP)); }
    }

    // ── V ──────────────────────────────────────────────────────────────────

    /** Поруч із босом на землі можна лише десять секунд поспіль. */
    private static void aloft(Run r, List<String> bosses) {
        boolean fight = !r.l().getEntitiesOfClass(LivingEntity.class, r.p.getBoundingBox().inflate(72), e -> e.isAlive() && bosses.contains(Quests.id(e))).isEmpty();
        int low = !fight || !(r.p.onGround() || r.p.isInWater()) ? 0 : r.s().getInt("low") + 1;
        r.s().putInt("low", low);
        if (low > 0) Look.show(r.p, Look.on(Look.ALOFT, r.p).v(1 - low / 10.0, 0));
        if (low == 6) r.note("hryfon.up");
        if (low > 10) r.fail("grounded");
    }

    // ── тіло й навички ─────────────────────────────────────────────────────

    private static boolean cramped(ServerPlayer p) { BlockPos at = BlockPos.containing(p.getEyePosition()); for (int i = 1; i <= 3; i++) if (!p.level().getBlockState(at.above(i)).getCollisionShape(p.level(), at.above(i)).isEmpty()) return true; return false; }
    private static boolean heavy(ItemStack s) { return s.getItem() instanceof ArmorItem a && (a.getMaterial().value().toughness() > 0 || a.getMaterial().value().getDefense(ArmorItem.Type.CHESTPLATE) >= 6); }

    @Override
    public void live(ServerPlayer p, int tier) {
        power(p, "glide", Quests.level(p, WINGS) > 0);
        if (Quests.data(p).getBoolean("chick")) Look.show(p, Look.on(Look.CHICK, p));
        if (p.isCreative()) return;
        for (EquipmentSlot s : EquipmentSlot.values()) if (s.isArmor() && heavy(p.getItemBySlot(s))) {
            ItemStack i = p.getItemBySlot(s);
            p.setItemSlot(s, ItemStack.EMPTY);
            if (!p.getInventory().add(i)) p.drop(i, false);
            Quests.note(p, "hryfon.heavy");
        }
    }

    @Override protected void lost(ServerPlayer p) { super.lost(p); if (!p.isCreative()) p.getAbilities().flying = false; p.onUpdateAbilities(); }

    @Override
    public void tick(ServerPlayer p, int tier) {
        Vec3 k = p.getKnownMovement();
        CompoundTag d = Quests.data(p);
        if (running(p, FLIGHT) == 1) { p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200)); p.getAbilities().flying = false; p.onUpdateAbilities(); }
        boolean falls = !p.onGround() && k.y < -.1 && !p.isFallFlying() && !p.getAbilities().flying;
        if (Quests.level(p, PLUME) > 0 && falls && !p.isShiftKeyDown()) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 10, 0, true, false, false));
        else if (p.isShiftKeyDown() && p.getEffect(MobEffects.SLOW_FALLING) instanceof MobEffectInstance e && e.getDuration() <= 10) p.removeEffect(MobEffects.SLOW_FALLING);
        // Удар бурі: приземлився з пікірування
        double fast = d.getDouble("fast");
        if (p.onGround() && fast > .75 && Quests.level(p, CRASH) > 0 && Run.since(p, d, "boom") > 60) {
            d.putInt("boom", p.tickCount);
            int l = Quests.level(p, CRASH);
            for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(5), e -> e != p && (e instanceof Enemy || e instanceof Mob m && m.getTarget() == p))) { e.hurt(p.damageSources().playerAttack(p), 6 + 4 * l); e.knockback(1.5, p.getX() - e.getX(), p.getZ() - e.getZ()); }
            Look.show(p, Look.on(Look.DIVED, p).n(1));
        }
        d.putDouble("fast", p.onGround() ? 0 : Math.max(-k.y, fast * .9));
    }

    @Override public void fell(ServerPlayer p, int tier, LivingFallEvent e) { if (Quests.level(p, CRASH) > 0) e.setCanceled(true); else if (Quests.level(p, DIVE) > 0) e.setDistance(e.getDistance() / 2); }

    @Override
    public void strike(ServerPlayer p, int tier, LivingEntity to, LivingIncomingDamageEvent e) {
        int l = Quests.level(p, DIVE);
        if (l > 0 && e.getSource().getDirectEntity() == p && Quests.data(p).getDouble("fast") > .4) {
            e.setAmount(e.getAmount() * (1.75f + .25f * l));
            Look.show(p, Look.at(Look.FLAP, to.position().add(0, 1, 0)).n(1));
        }
    }

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        if (s == FLAP) {
            Vec3 k = p.getKnownMovement();
            p.setDeltaMovement(k.x * .6 + look.x * .5, .72 + .1 * level, k.z * .6 + look.z * .5);
            p.hurtMarked = true;
            p.resetFallDistance();
            Look.show(p, Look.on(Look.FLAP, p));
            return 6 - level;
        }
        if (s == TAIL) {
            if (!p.isFallFlying()) { Quests.note(p, "hryfon.not_flying"); return 0; }
            p.setDeltaMovement(p.getKnownMovement().scale(.3).add(look.scale(1.5 + .2 * level)));
            p.hurtMarked = true;
            Look.show(p, Look.on(Look.FLAP, p));
            return 14 - 3 * level;
        }
        if (s == FLIGHT) {
            run(p, FLIGHT, 15 + 15 * level);
            body(p, tier(p));
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            Look.show(p, Look.on(Look.FLAP, p));
            return 90;
        }
        for (Mob m : l.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(8 + 4 * level), m -> m instanceof Enemy || m.getTarget() == p)) {
            m.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100 + 40 * level, 1));
            if (m.getMaxHealth() > 100) continue;                        // боси лише слабнуть
            Vec3 away = m.position().subtract(p.position()).normalize().scale(14).add(m.position());
            m.setTarget(null);
            m.getNavigation().moveTo(away.x, away.y, away.z, 1.5);
            m.knockback(.8, p.getX() - m.getX(), p.getZ() - m.getZ());
        }
        Look.show(p, Look.on(Look.SHRIEK, p));
        return 50 - 8 * level;
    }
}
