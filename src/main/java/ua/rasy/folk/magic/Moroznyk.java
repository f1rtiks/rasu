package ua.rasy.folk.magic;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.event.entity.living.*;
import net.minecraft.world.phys.Vec3;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Морозник: дитя зими. */
public final class Moroznyk extends Folk {
    private static final Foe FROSTMAW = Foe.of("Фростмо", "Короля-небіжчика", "mowziesmobs:frostmaw", "irons_spellbooks:dead_king", "minecraft:warden");
    public static final Moroznyk KIN = new Moroznyk();
    public final Skill ICICLE = spell("ICICLE", 1, "icicle"), WALK = skill("WALK", 2, 3), TEMPER = skill("TEMPER", 2, 1), STEP = spell("STEP", 3, "frost_step"), HANDS = skill("HANDS", 3, 3),
            WAVE = spell("WAVE", 4, "frostwave"), WINTER = skill("WINTER", 4, 3), BLIZZARD = action("BLIZZARD", 5, 3), SHELL = skill("SHELL", 5, 3), GUARD = skill("GUARD", 5, 1);

    private static BlockState fire(boolean lit) { return Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, lit); }

    private Moroznyk() {
        super(5, "moroznyk");
        flaw("heat", "generic.movement_speed", PART, p -> hot(p), -.15);
        gift(WINTER, "generic.max_health", ADD, Moroznyk::cold, 6, 8, 10);
        // крижана зброя Hazen 'n Stuff у руці підсилює лід
        flaw("ice_blade", "irons_spellbooks:ice_spell_power", PART, p -> iceBlade(p.getMainHandItem()), .1);

        trail(1).from(Level.OVERWORLD).night().add(0, new Marks(5, Marks.How.SPELL, ICICLE.spell, () -> fire(true), () -> fire(false)).spread(16, 30).glow(ParticleTypes.SNOWFLAKE)
                .drawn(r -> Look.show(r.p, Marks.all(r).stream().map(c -> Look.at(Look.FROST, BlockPos.of(c.getLong("p"))).v(c.getInt("lit") > 0 ? 1 : 0, 0)).toList()))
                .done((r, i) -> freeze(r, i))
                .dress((r, at) -> r.spawn("minecraft:pillager", Site.near(r.l(), at, 1, 3, r.p.getRandom()), 0, 0, null))
                .second(r -> { for (var c : Marks.all(r)) if (c.getInt("lit") == 0 && BlockPos.of(c.getLong("p")).closerToCenterThan(r.p.position(), 8)) { r.broken("warmed"); return; } }).soft());
        trail(2).from(Level.OVERWORLD)
                .add(0, new Reach(16, 200, "#c:is_snowy", "minecraft:snowy_plains", "minecraft:snowy_taiga", "minecraft:frozen_river"))
                .add(1, new Carry("ice", 2000).biome("terralith:ancient_sands", "terralith:desert_canyon", "minecraft:desert").melts(300, r -> chill(r.p)).each(r -> Look.show(r.p, Look.on(Look.HEART, r.p).v(((Carry) r.stage()).left(r) / 100.0, chill(r.p) ? 0 : 1))));
        trail(3).add(0, new Slay(FROSTMAW) {
            @Override protected void second(Run r) {
                // щохвилини над босом здіймається хурделиця: десять секунд сунеться, п'ятнадцять мете
                var near = r.l().getEntitiesOfClass(LivingEntity.class, r.p.getBoundingBox().inflate(40), e -> bosses().contains(Quests.id(e)));
                int t = r.s().getInt("snow") + 1;
                r.s().putInt("snow", near.isEmpty() ? 0 : t);
                if (near.isEmpty()) return;
                if (t % 60 == 34) { r.s().putFloat("wind", r.p.getRandom().nextFloat() * 360); r.say("storm"); }
                double k = t % 60 < 34 ? 0 : t % 60 < 44 ? (t % 60 - 34) / 25.0 : 1;
                if (k > 0) Look.tell(r.p, List.of(Look.on(Look.SNOW, r.p).v(k, 0).yaw(r.s().getFloat("wind"))));
                Look.tell(r.p, near.stream().map(e -> Look.on(Look.GLARE, e)).toList());
            }
        }.deadly().rules(Rule.fatal("no_fire", p -> !fiery(p.getMainHandItem()) && !fiery(p.getOffhandItem()))));
        trail(4).from(Level.NETHER)
                .add(0, new Marks(5, Marks.How.SPELL, ICICLE.spell, () -> Rasy.MARK.get().defaultBlockState(), () -> Rasy.MARK.get().defaultBlockState()).spread(10, 26).ordered().hidden().drawn(Moroznyk::springs).done((r, i) -> freeze(r, i))
                        .oops((r, l) -> Look.show(r.p, l.stream().map(at -> Look.at(Look.SHATTER, at)).toList()))
                        .soft().rules(Rule.NOT_BURNING))
                .add(1, new Duel(Foe.of("", "", "cataclysm:ignited_revenant", "minecraft:blaze"), 0, 0, null).with(2, "minecraft:blaze").deadly());
        trail(5).add(0, new Slay(Foe.of("Ігніса", "Візера", "cataclysm:ignis", "minecraft:wither"), Foe.of("Тироса", "Вардена", "irons_spellbooks:fire_boss", "minecraft:warden")) {
            @Override protected void second(Run r) {
                boolean on = r.p.isOnFire(), was = r.s().getBoolean("on");
                r.s().putBoolean("on", on);
                if (!on || was) return;
                int n = r.s().getInt("burns") + 1;
                r.s().putInt("burns", n);
                if (n >= 3) r.broken("rule.burning"); else r.note("burns", n);
            }
        }.deadly().rules(Rule.blow("ice", Moroznyk::icy)));
    }

    private static void freeze(Run r, int i) { Look.show(r.p, Look.at(Look.FREEZE, BlockPos.of(Marks.all(r).get(i).getLong("p")))); }

    /** Джерела: висота стовпа показує чергу, жила в землі тягнеться до наступного. */
    private static void springs(Run r) {
        var all = Marks.all(r);
        List<Look> out = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            BlockPos at = BlockPos.of(all.get(i).getLong("p"));
            Vec3 d = i + 1 < all.size() ? BlockPos.of(all.get(i + 1).getLong("p")).getCenter().subtract(at.getCenter()) : Vec3.ZERO;
            out.add(Look.at(Look.GEYSER, at).n(i).v(all.get(i).getInt("lit") > 0 ? 1 : 0, d.horizontalDistance()).yaw(Math.toDegrees(Math.atan2(-d.x, d.z))));
        }
        Look.show(r.p, out);
    }

    // ── холод і спека ──────────────────────────────────────────────────────

    private static boolean cold(ServerPlayer p) { return p.level().getBiome(p.blockPosition()).value().coldEnoughToSnow(p.blockPosition()); }
    private static boolean hot(ServerPlayer p) { return p.level().dimension() == Level.NETHER || p.level().getBiome(p.blockPosition()).value().getBaseTemperature() >= 1; }

    /** Холодне місце, де крижинка не тане: сніжний біом або лід чи сніг під ногами. */
    private static boolean chill(ServerPlayer p) {
        BlockState b = p.level().getBlockState(p.getOnPos());
        return cold(p) || b.is(BlockTags.ICE) || b.is(BlockTags.SNOW) || p.isInPowderSnow;
    }

    private static boolean fiery(ItemStack s) { return s.is(Items.TORCH) || s.is(Items.LANTERN) || s.is(Items.FLINT_AND_STEEL) || s.is(Items.FIRE_CHARGE) || s.is(Items.LAVA_BUCKET) || s.is(Items.CAMPFIRE) || s.is(Items.SOUL_TORCH); }

    private static boolean iceBlade(ItemStack s) {
        var id = BuiltInRegistries.ITEM.getKey(s.getItem());
        return id.getNamespace().equals("hazennstuff") && (id.getPath().contains("ice") || id.getPath().contains("frost") || id.getPath().contains("permafrost"));
    }

    private static boolean icy(ServerPlayer p, DamageSource s) { return Rule.RACIAL.blow().test(p, s) || Rule.school(s, "ice") || iceBlade(p.getMainHandItem()); }

    // ── навички ────────────────────────────────────────────────────────────

    @Override
    public void tick(ServerPlayer p, int tier) {
        int walk = Quests.level(p, WALK);
        if (walk > 0 && p.onGround() && !p.isShiftKeyDown() && p.tickCount % 2 == 0) {
            int r = 1 + walk;
            for (BlockPos at : BlockPos.betweenClosed(p.blockPosition().offset(-r, -1, -r), p.blockPosition().offset(r, -1, r))) {
                BlockState b = p.level().getBlockState(at);
                if (!at.closerToCenterThan(p.position(), r + .5) || !b.is(Blocks.WATER) || b.getFluidState().getType() != Fluids.WATER || !p.level().getBlockState(at.above()).isAir()) continue;
                p.level().setBlockAndUpdate(at, Blocks.FROSTED_ICE.defaultBlockState());
                p.level().scheduleTick(at.immutable(), Blocks.FROSTED_ICE, 60 + p.getRandom().nextInt(60));
            }
        }
        if (Quests.level(p, TEMPER) > 0) { if (p.getTicksFrozen() > 0) charge(p, FROST); p.setTicksFrozen(0); }
        if (on(p, BLIZZARD) && p.tickCount % 20 == 0) {
            int l = Quests.level(p, BLIZZARD);
            p.serverLevel().sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY(1), p.getZ(), 200, 3, 1.2, 3, .1);
            for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(4 + 2 * l), e -> e != p && (e instanceof Enemy || e instanceof Mob m && m.getTarget() == p))) {
                e.hurt(p.damageSources().indirectMagic(p, p), 1 + l);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2), p);
                e.setTicksFrozen(e.getTicksRequiredToFreeze() + 60);
            }
        }
    }

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        run(p, BLIZZARD, 15);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1, .6f);
        return new int[]{60, 50, 40}[level - 1];
    }

    @Override
    public void harm(ServerPlayer p, int tier, LivingIncomingDamageEvent e) {
        if (e.getSource().is(DamageTypeTags.IS_FREEZING) && Quests.level(p, TEMPER) > 0) { charge(p, FROST); e.setCanceled(true); return; }
        if (e.getSource().is(DamageTypeTags.IS_FIRE) && tier < MAX_TIER) e.setAmount(e.getAmount() * 2);
        int shell = Quests.level(p, SHELL);
        if (shell == 0 || cooling(p, SHELL) > 0 || p.getHealth() - e.getAmount() > p.getMaxHealth() * .3f || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        cool(p, SHELL, 720 - 120 * shell);
        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 1 + shell));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 1));
        e.setAmount(e.getAmount() * .5f);
        p.serverLevel().sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY(.5), p.getZ(), 80, .5, .8, .5, .1);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1, .7f);
    }

    @Override
    public void struck(ServerPlayer p, int tier, LivingEntity to, LivingDamageEvent.Post e) {
        int l = Quests.level(p, HANDS);
        if (l > 0 && e.getSource().getDirectEntity() == p) to.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40 + 20 * l, l > 2 ? 1 : 0), p);
    }
}
