package ua.rasy.folk.craft;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.entity.living.*;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Гремлін: дрібний саботажник. */
public final class Hremlin extends Folk {
    private static final Foe HARBINGER = Foe.of("Провісника", "Спустошувача", "cataclysm:the_harbinger", "minecraft:ravager");
    public static final Hremlin KIN = new Hremlin();
    public final Skill TINY = skill("TINY", 1, 1), BREAKER = skill("BREAKER", 1, 3), PAWS = skill("PAWS", 2, 3), BOMB = action("BOMB", 3, 3), USED = skill("USED", 3, 1), SHADE = skill("SHADE", 4, 1),
            PICK = skill("PICK", 4, 3), MINE = action("MINE", 5, 3), JAM = action("JAM", 5, 3), PROOF = skill("PROOF", 5, 1);

    private static BlockState mark() { return Rasy.MARK.get().defaultBlockState(); }

    private Hremlin() {
        super(8, "hremlin");
        flaw("frail", "generic.max_health", ADD, ALWAYS, -10);
        flaw("weak", "generic.attack_damage", PART, ALWAYS, -.25);
        gift(TINY, "generic.scale", ADD, -.4);

        trail(1).from(Level.OVERWORLD).add(0, new Odd());
        trail(2).from(Level.OVERWORLD).add(0, new Marks(5, Marks.How.CLICK, "", Hremlin::mark, Hremlin::mark).spread(4, 13).away(26).ordered().hidden().drawn(Hremlin::plant)
                .shown((r, i) -> { if (i < 3) Watch.post(r, "minecraft:pillager", Site.near(r.l(), BlockPos.of(r.s().getLong("mid")), 2, 12, r.p.getRandom())); })
                .done((r, i) -> { Look.show(r.p, Look.at(Look.CRASH, BlockPos.of(Marks.all(r).get(i).getLong("p")))); r.s().putInt("alarm", Math.min(90, r.s().getInt("alarm") + 15)); })
                .second(r -> { if (Watch.look(r)) r.broken("spotted"); }).within(300).soft().peaceful());
        trail(3).from(Level.OVERWORLD).add(0, new Domino());
        trail(4).from(Level.OVERWORLD)
                .add(0, new Reach(32, 200, "@minecraft:ancient_city"))
                .add(1, new Marks(3, Marks.How.CLICK, "", Hremlin::mark, () -> Blocks.AIR.defaultBlockState()).spread(8, 30).hidden()
                        .drawn(r -> { int i = 0; for (var c : Marks.all(r)) { if (c.getInt("lit") == 0) Look.show(r.p, Look.at(Look.LOOT, BlockPos.of(c.getLong("p"))).n(i)); i++; } })
                        .done((r, i) -> Look.show(r.p, Look.on(Look.STEAL, r.p).n(i))).second(Hremlin::noise).peaceful().deadly())
                .add(2, new Carry("loot", 160).each(Hremlin::noise).peaceful().deadly());
        trail(5).add(0, new Slay(Foe.of("Візера", "Древнього вартового", "minecraft:wither", "minecraft:elder_guardian"), Foe.of("Вардена", "Спустошувача", "minecraft:warden", "minecraft:ravager"), HARBINGER) {
            @Override protected void second(Run r) {
                Look.show(r.p, r.l().getEntitiesOfClass(LivingEntity.class, r.p.getBoundingBox().inflate(48), e -> bosses().contains(Quests.id(e))).stream().map(e -> Look.on(Look.SCALES, e).v(e.getHealth() / e.getMaxHealth(), e.getBbHeight())).toList());
            }
            @Override protected void dealt(Run r, LivingEntity to, net.minecraft.world.damagesource.DamageSource s, float amount) { if (bosses().contains(Quests.id(to))) Look.show(r.p, Look.on(Look.BOOM, to)); }
        }.deadly().rules(Rule.blow("blast", (p, s) -> s.is(DamageTypeTags.IS_EXPLOSION))));
    }

    /** II. Машини фабрики: жила світла біжить від тієї, що гальмує, до наступної. */
    private static void plant(Run r) {
        var all = Marks.all(r);
        List<Look> out = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            BlockPos at = BlockPos.of(all.get(i).getLong("p"));
            Vec3 d = i + 1 < all.size() ? BlockPos.of(all.get(i + 1).getLong("p")).getCenter().subtract(at.getCenter()) : Vec3.ZERO;
            out.add(Look.at(Look.ENGINE, at).n(i).v(all.get(i).getInt("lit") > 0 ? 1 : 0, d.horizontalDistance()).yaw(Math.toDegrees(Math.atan2(-d.x, d.z))));
        }
        Look.tell(r.p, out);
    }

    /** IV. Шум: біг і стрибки розмотують тканину, крок навприсядки замотує. */
    private static void noise(Run r) {
        Vec3 now = r.p.position();
        double far = r.s().contains("nx") ? now.distanceTo(new Vec3(r.s().getDouble("nx"), r.s().getDouble("ny"), r.s().getDouble("nz"))) : 0;
        r.s().putDouble("nx", now.x); r.s().putDouble("ny", now.y); r.s().putDouble("nz", now.z);
        int n = r.m.getInt("noise") + (r.p.isShiftKeyDown() || far < .5 ? -5 : r.p.isSprinting() ? 14 : 4);
        n = Math.max(0, n);
        r.m.putInt("noise", n);
        Look.show(r.p, Look.on(Look.BUNDLE, r.p).v(n / 100.0, 0));
        if (n > 60) r.sound(SoundEvents.WARDEN_HEARTBEAT, 1 + n / 200f);
        boolean seen = !r.l().getEntitiesOfClass(net.minecraft.world.entity.monster.warden.Warden.class, r.p.getBoundingBox().inflate(40)).isEmpty();
        if (n >= 100 || seen) { r.sound(SoundEvents.WARDEN_EMERGE, 1); r.fail("woken"); }
    }

    /** I. Вісім шестерень; одна ні до чого не під'єднана й крутиться не в такт. Тричі, щоразу менша різниця. */
    private static final class Odd extends Stage {
        @Override protected void begin(Run r) {
            BlockPos c = Site.room(r.l(), r.p.blockPosition(), 11, 3, 5, r.p.getRandom());
            r.s().putLong("c", c.asLong());
            for (int i = 0; i < 8; i++) r.place(slot(r, i), mark());
            mix(r);
        }
        static BlockPos slot(Run r, int i) { return BlockPos.of(r.s().getLong("c")).offset(1 + 3 * (i % 4), 0, 3 * (i / 4)); }
        private void mix(Run r) { r.s().putInt("odd", r.p.getRandom().nextInt(8)); show(r); }
        private void show(Run r) {
            List<Look> all = new ArrayList<>();
            for (int i = 0; i < 8; i++) all.add(Look.at(Look.COG, slot(r, i)).n(i | (i == r.s().getInt("odd") ? 16 : 0)).v(1 + have(r) * .2, .55 - .14 * have(r)));
            Look.tell(r.p, all);
        }
        @Override protected void second(Run r) { show(r); }
        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            for (int i = 0; i < 8; i++) if (b.equals(slot(r, i))) {
                if (!r.mine(32).isEmpty()) { r.note("kill_first"); return true; }
                if (i == r.s().getInt("odd")) {
                    Look.show(r.p, Look.at(Look.CLICK, b).n(4));
                    r.l().playSound(null, b, SoundEvents.COPPER_BREAK, SoundSource.BLOCKS, 1, 1.4f);
                    r.s().putInt("n", have(r) + 1);
                    if (have(r) >= 3) { r.next(); return true; }
                } else {
                    Look.show(r.p, Look.at(Look.CRASH, b));
                    r.note("hremlin.wrong_cog");
                    Hold.foes(r, 3, "minecraft:pillager");
                }
                mix(r);
                return true;
            }
            return false;
        }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 3; }
    }

    /** III. П'ятнадцять механізмів сіткою: кожен штовхає туди, куди дивиться. Одна кнопка має пройти щонайменше десять і дістатися діжки. */
    private static final class Domino extends Stage {
        private static final int W = 5, H = 3, LEAST = 10;
        private static final int[] DX = {1, 0, -1, 0}, DZ = {0, 1, 0, -1};

        @Override protected void begin(Run r) {
            BlockPos c = Site.room(r.l(), r.p.blockPosition(), 13, 3, 5, r.p.getRandom());
            r.s().putLong("c", c.asLong());
            int[] d = new int[W * H];
            for (int i = 0; i < d.length; i++) { d[i] = r.p.getRandom().nextInt(4); r.place(slot(r, i), mark()); }
            r.s().putIntArray("d", d);
            r.place(button(r), mark());
            show(r);
        }
        static BlockPos slot(Run r, int i) { return BlockPos.of(r.s().getLong("c")).offset(2 + 2 * (i % W), 0, 2 * (i / W)); }
        static BlockPos button(Run r) { return BlockPos.of(r.s().getLong("c")); }
        private static BlockPos keg(Run r) { return BlockPos.of(r.s().getLong("c")).offset(12, 0, 2 * (H - 1)); }

        private void show(Run r) {
            int[] d = r.s().getIntArray("d");
            int lit = r.s().getInt("lit");
            List<Look> all = new ArrayList<>(List.of(Look.at(Look.BUTTON, button(r)).v(r.s().contains("at") ? 1 : 0, 0), Look.at(Look.KEG, keg(r))));
            for (int i = 0; i < d.length; i++) all.add(Look.at(Look.DOMINO, slot(r, i)).n(i % 5).yaw(d[i] * 90).v((lit >> i & 1), 0));
            Look.show(r.p, all);
        }
        @Override protected void second(Run r) { show(r); }

        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            if (r.s().contains("at")) return b.equals(button(r));
            if (b.equals(button(r))) {
                r.s().putInt("at", 0); r.s().putInt("lit", 0); r.s().putInt("n", 0); r.s().putInt("wait", 6);
                r.l().playSound(null, b, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 1, 1);
                show(r);
                return true;
            }
            int[] d = r.s().getIntArray("d");
            for (int i = 0; i < d.length; i++) if (b.equals(slot(r, i))) {
                d[i] = (d[i] + 1) % 4;
                r.s().putIntArray("d", d);
                r.l().playSound(null, b, SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, .8f, 1 + d[i] * .1f);
                show(r);
                return true;
            }
            return false;
        }

        @Override protected void tick(Run r) {
            if (!r.s().contains("at")) return;
            int w = r.s().getInt("wait") - 1;
            r.s().putInt("wait", w);
            if (w > 0) return;
            r.s().putInt("wait", 6);
            int i = r.s().getInt("at"), lit = r.s().getInt("lit"), n = r.s().getInt("n");
            if (i == -2) { if (n >= LEAST) { Look.show(r.p, Look.at(Look.BOOM, keg(r))); r.l().playSound(null, keg(r), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 3, .9f); r.next(); } else stop(r, "short"); return; }
            if ((lit >> i & 1) != 0) { stop(r, "loop"); return; }
            r.s().putInt("lit", lit | 1 << i);
            r.s().putInt("n", n + 1);
            int d = r.s().getIntArray("d")[i], x = i % W + DX[d], z = i / W + DZ[d];
            Look.show(r.p, Look.at(Look.SPARK, slot(r, i)).yaw(d * 90).n(i % 5));
            r.l().playSound(null, slot(r, i), new SoundEvent[]{SoundEvents.PISTON_EXTEND, SoundEvents.DISPENSER_DISPENSE, SoundEvents.BELL_BLOCK, SoundEvents.CHAIN_PLACE, SoundEvents.GRINDSTONE_USE}[i % 5], SoundSource.BLOCKS, 1, .9f + n * .05f);
            show(r);
            if (x == W && z == H - 1) r.s().putInt("at", -2);
            else if (x < 0 || x >= W || z < 0 || z >= H) stop(r, "lost_spark");
            else r.s().putInt("at", x + z * W);
        }

        private void stop(Run r, String why) { r.s().remove("at"); r.s().putInt("lit", 0); r.note("hremlin." + why); r.sound(SoundEvents.FIRE_EXTINGUISH, .8f); show(r); }

        @Override protected int have(Run r) { return Math.min(LEAST, r.s().getInt("n")); }
        @Override protected int need(Run r) { return LEAST; }
    }

    // ── навички ────────────────────────────────────────────────────────────

    /** Големи й механічні боси. */
    private static final net.minecraft.tags.TagKey<EntityType<?>> MACHINES = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, Rasy.id("machines"));

    /** Ламач: кожен удар відкручує ще трохи броні. */
    @Override
    public void strike(ServerPlayer p, int tier, LivingEntity to, LivingIncomingDamageEvent e) {
        int l = Quests.level(p, BREAKER);
        if (l == 0 || !melee(e)) return;
        if (to.getType().is(MACHINES)) e.setAmount(e.getAmount() * (1.25f + .25f * l));
        loosen(p, to, 2 + l, 120);
        Look.show(p, Look.on(Look.UNSCREWED, to).n(to.hasEffect(Rasy.LOOSE) ? to.getEffect(Rasy.LOOSE).getAmplifier() + 1 : 1).v(to.getBbHeight(), 0));
    }

    @Override
    public void tick(ServerPlayer p, int tier) {
        int paws = Quests.level(p, PAWS);
        if (paws > 0 && !p.isShiftKeyDown()) for (ItemEntity i : p.serverLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(4 + paws))) if (!i.hasPickUpDelay()) i.setDeltaMovement(i.getDeltaMovement().add(p.position().add(0, .5, 0).subtract(i.position()).normalize().scale(.08)));
        if (Quests.level(p, SHADE) > 0 && p.isShiftKeyDown() && p.tickCount % 10 == 0) p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 25, 0, false, false, true));
        MINES.removeIf(m -> { if (!m.who.equals(p.getUUID())) return false; if (m.l != p.serverLevel()) return true; if (m.l.getGameTime() < m.at) { if (p.tickCount % 5 == 0) m.l.sendParticles(ParticleTypes.SMOKE, m.p.x, m.p.y, m.p.z, 3, .1, .1, .1, .01); return false; }
            m.l.explode(p, m.p.x, m.p.y, m.p.z, m.power, Level.ExplosionInteraction.NONE); return true; });
    }

    /** Замінований блок: вибухне за дві секунди, самі блоки ціліють. */
    private record Mined(UUID who, ServerLevel l, Vec3 p, long at, float power) {}
    private static final List<Mined> MINES = new ArrayList<>();
    private static final String GEAR = "rasy_gear";

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        ServerLevel l = p.serverLevel();
        if (s == BOMB) {
            Snowball b = new Snowball(l, p);
            var gear = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.parse("create:cogwheel")).orElse(Items.CLOCK);
            b.setItem(new ItemStack(gear));
            b.getPersistentData().putFloat(GEAR, 1.7f + .3f * level);
            b.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, 1.2f, .5f);
            l.addFreshEntity(b);
            l.playSound(null, p.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1, .7f);
            return 8 - level;
        }
        if (s == MINE) {
            if (!(p.pick(16 + 8 * level, 1, false) instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK) { Quests.note(p, "hremlin.no_block"); return 0; }
            MINES.add(new Mined(p.getUUID(), l, h.getLocation(), l.getGameTime() + 40, 2.4f + .4f * level));
            l.playSound(null, h.getBlockPos(), SoundEvents.TNT_PRIMED, SoundSource.PLAYERS, 2, 1);
            return 24 - 4 * level;
        }
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8), e -> e instanceof Enemy || e instanceof net.minecraft.world.entity.animal.IronGolem)) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60 + 40 * level, 6), p);
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60 + 40 * level, 2), p);
            l.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY(.6), e.getZ(), 20, .3, .4, .3, .1);
        }
        l.playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1, 1.4f);
        return 50 - 5 * level;
    }

    @Override
    public void landed(ServerPlayer p, int tier, Projectile by, Vec3 at) {
        if (!by.getPersistentData().contains(GEAR)) return;
        by.level().explode(p, at.x, at.y, at.z, by.getPersistentData().getFloat(GEAR), Level.ExplosionInteraction.NONE);
        by.discard();
    }

    @Override
    public void harm(ServerPlayer p, int tier, LivingIncomingDamageEvent e) {
        if (!e.getSource().is(DamageTypeTags.IS_EXPLOSION)) return;
        if (Quests.level(p, PROOF) > 0) e.setCanceled(true); else if (Quests.level(p, USED) > 0) e.setAmount(e.getAmount() * .5f);
    }

    /** Удар зблизька виймає з рук ворога його річ. */
    @Override
    public void struck(ServerPlayer p, int tier, LivingEntity to, LivingDamageEvent.Post e) {
        int l = Quests.level(p, PICK);
        if (l == 0 || e.getSource().getDirectEntity() != p || !(to instanceof Mob m) || Quests.mine(m, p) || p.getRandom().nextFloat() > .1f * (1 + l)) return;
        ItemStack s = m.getMainHandItem();
        if (s.isEmpty()) return;
        m.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        if (!p.getInventory().add(s)) p.drop(s, false);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1, .6f);
    }
}
