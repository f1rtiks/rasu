package ua.rasy.folk.craft;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.*;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Паровик: машиніст із вогнем усередині. */
public final class Parovyk extends Folk {
    private static final Foe[] BOSSES = {Foe.of("Верховний заклинач", "Спустошувач", "irons_spellbooks:archevoker", "minecraft:ravager"), Foe.of("Король-небіжчик", "Чаклун", "irons_spellbooks:dead_king", "minecraft:evoker"),
            Foe.of("Тирос", "Варден", "irons_spellbooks:fire_boss", "minecraft:warden")};
    public static final Parovyk KIN = new Parovyk();
    public final Skill FURNACE = skill("FURNACE", 1, 3), STEAM = action("STEAM", 1, 3), PROOF = skill("PROOF", 2, 1), JET = action("JET", 3, 3), LONG = skill("LONG", 3, 1), DRIVER = skill("DRIVER", 4, 3),
            BOILER = action("BOILER", 5, 3), RAM = skill("RAM", 5, 3), BLAST = action("BLAST", 5, 3);

    private Parovyk() {
        super(11, "parovyk");
        flaw("cold", "generic.movement_speed", PART, p -> fuel(p) <= 0 && !on(p, BOILER), -.3);
        gift(DRIVER, "generic.max_health", ADD, Parovyk::aboard, 8, 10, 12);

        trail(1).from(Level.OVERWORLD).add(0, new Ride(260, 1).start(r -> r.s().putInt("clock", 48)).each(r -> {
            int left = r.s().getInt("clock") - 1;
            r.s().putInt("clock", Math.max(0, left));
            r.s().putInt("late", Math.max(0, r.s().getInt("late") + (left < 0 ? 1 : 0)));
            Look.show(r.p, Look.on(Look.STATION, r.p).v(1 - left / 48.0, Ride.gone(r) / 260));
            Look end = ((Ride) r.stage()).last(r);
            if (end != null) Look.show(r.p, end.v(1, left <= 6 ? 1 : 0));
            if (r.s().getInt("late") > 5) r.broken("late");
            // надто рано теж погано: семафор закритий, доки не лишилося п'яти секунд
            if (Ride.gone(r) > 240 && left > 6) { r.note("parovyk.early"); Ride.slow(r, .3); r.s().putInt("early", r.s().getInt("early") + 1); if (r.s().getInt("early") > 6) r.broken("too_early"); }
        }).soft());
        trail(2).from(Level.OVERWORLD)
                .add(0, new Marks(6, Marks.How.CLICK, "", () -> Rasy.MARK.get().defaultBlockState(), () -> Rasy.MARK.get().defaultBlockState()).spread(8, 20).oneByOne().held(s -> s.is(ItemTags.RAILS) || net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals("create:track"))
                        .drawn(r -> Look.show(r.p, Marks.all(r).stream().map(c -> Look.at(Look.BREAK, BlockPos.of(c.getLong("p"))).v(c.getInt("lit") > 0 ? 1 : 0, 0)).toList()))
                        .done((r, i) -> { r.p.getMainHandItem().consume(1, r.p); Look.show(r.p, Look.at(Look.REPAIR, BlockPos.of(Marks.all(r).get(i).getLong("p")))); }))
                .add(1, new Ride(700, 2).start(r -> r.s().putInt("calm", 100)).halts(1, (r, i) -> { Hold.foes(r, 5, "minecraft:pillager"); Hold.foes(r, 2, "minecraft:vindicator"); r.sound(SoundEvents.RAID_HORN.value(), 1); }).each(Parovyk::wounded).within(200).soft());
        trail(3).from(Level.OVERWORLD)
                .add(0, new Ride(1100, 1).chase(.42).barrels(34).soft())
                .add(1, new Duel(Foe.of("", "", "minecraft:evoker"), 90, 0, "boss").with(4, "minecraft:pillager").each((r, m) -> { if (r.p.tickCount / 20 % 20 == 0) Hold.foes(r, 1, "minecraft:vindicator"); }).deadly());
        trail(4).from(Level.NETHER).add(0, new Ride(1100, 2).empty().clean().barrels(60).halts(3, (r, i) -> { Hold.foes(r, 3 + i, "minecraft:blaze"); Hold.foes(r, 2, "minecraft:wither_skeleton"); })
                .each(r -> { if (Ride.speed(r) > .1 && r.p.tickCount / 20 % 14 == 0 && r.mine(80).size() < 2) ghast(r); r.each(200, m -> { if (m instanceof net.minecraft.world.entity.monster.Ghast && m.distanceTo(r.p) > 80) m.discard(); }); }).deadly());
        trail(5).add(0, new Ride(2000, 3).empty().barrels(70).halts(3, (r, i) -> {
            Mob m = r.foe(BOSSES[i].id(), 7, 11, 0, 0, null);
            if (m != null) m.setPersistenceRequired();
            r.say("station" + i);
        }).start(r -> r.s().putInt("load", 100)).each(Parovyk::load).deadly());
    }

    // ── квести ─────────────────────────────────────────────────────────────

    /** II. Поранені: на швидкому повороті без нахилу й на різкому гальмі їм гірше. */
    private static void wounded(Run r) {
        double v = Ride.speed(r), was = r.s().getDouble("was");
        r.s().putDouble("was", v);
        int calm = r.s().getInt("calm");
        if (was - v > .22 && !r.s().getBoolean("held")) { calm -= 14; r.note("parovyk.groan"); r.sound(SoundEvents.VILLAGER_HURT, .8f); }
        else if (v > Ride.TOP * 1.12) calm -= 3;
        else calm = Math.min(100, calm + 1);
        r.s().putInt("calm", calm);
        Look.show(r.p, Look.on(Look.STRETCHER, r.p).v(calm / 100.0, 0));
        if (calm <= 0) r.broken("wounded");
    }

    /** V. Вантаж: удари по гравцеві в дорозі б'ють і його. */
    private static void load(Run r) {
        int n = r.s().getInt("load"), crash = r.s().getInt("crash");
        double v = Ride.speed(r), was = r.s().getDouble("was");
        r.s().putDouble("was", v);
        if (was - v > .22 && !r.s().getBoolean("held")) { n -= 12; r.s().putInt("crash", crash + 1); }
        r.s().putInt("load", n);
        int done = r.s().getIntArray("done").length;
        Look.show(r.p, Look.on(Look.STOP, r.p).n(done).v(n / 100.0, r.s().getBoolean("held") ? 1 : 0));
        if (n <= 20) r.fail("load");
    }

    private static void ghast(Run r) {
        Mob g = r.spawn("minecraft:ghast", r.p.blockPosition().offset((int) (Math.signum(r.p.getRandom().nextFloat() - .5) * 26), 8, 10), 0, 0, null);
        if (g != null) g.setTarget(r.p);
    }

    // ── паливо й навички ───────────────────────────────────────────────────

    private static long fuel(ServerPlayer p) { return Quests.data(p).getLong("fuel"); }
    private static boolean aboard(ServerPlayer p) { return p.getVehicle() != null && !(p.getVehicle() instanceof LivingEntity && !(p.getVehicle() instanceof net.minecraft.world.entity.decoration.ArmorStand)) || !Site.pos(p).closerThan(p.position(), 4); }

    @Override
    public boolean item(ServerPlayer p, int tier, ItemStack s) {
        int l = Quests.level(p, FURNACE);
        if (l == 0 || !(s.is(ItemTags.COALS) || s.is(Items.COAL_BLOCK) || s.is(Items.BLAZE_ROD)) || p.getCooldowns().isOnCooldown(s.getItem())) return false;
        boolean ride = Trail.of(p) != null && Trail.of(p).stage() instanceof Ride;
        long full = 600 + 300L * l;
        if (!ride && fuel(p) > full * .8 && !p.getFoodData().needsFood()) return false;
        p.getCooldowns().addCooldown(s.getItem(), 20);
        int gives = s.is(Items.COAL_BLOCK) ? 9 : 1;
        s.consume(1, p);
        Quests.data(p).putLong("fuel", Math.min(full, fuel(p) + 240L * gives));
        p.getFoodData().eat(4 * gives, .5f);
        p.serverLevel().sendParticles(ParticleTypes.LAVA, p.getX(), p.getY(1), p.getZ(), 4, .2, .2, .2, 0);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, .7f, 1.3f);
        Trail.signal(p, "COAL");
        return true;
    }

    @Override
    public void live(ServerPlayer p, int tier) {
        if (!p.isAlive()) return;
        if (fuel(p) > 0) Quests.data(p).putLong("fuel", fuel(p) - 1);
        if (fuel(p) == 30) Quests.note(p, "parovyk.low");
        int d = Quests.level(p, DRIVER);
        if (d > 0 && aboard(p) && p.tickCount / 20 % 3 == 0) p.heal(d);
    }

    @Override
    public void tick(ServerPlayer p, int tier) {
        if (on(p, BOILER)) { p.clearFire(); if (p.tickCount % 8 == 0) p.serverLevel().sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY(1.6), p.getZ(), 3, .2, .1, .2, .03); }
        if (dash(p) > 0) {
            Quests.data(p).putInt("dash", dash(p) - 1);
            int l = Quests.level(p, RAM);
            if (l > 0) for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(1), e -> e != p && (e instanceof Enemy || e instanceof Mob m && m.getTarget() == p))) {
                if (e.hurt(p.damageSources().playerAttack(p), 4 + 3 * l)) e.knockback(1.4, p.getX() - e.getX(), p.getZ() - e.getZ());
            }
        }
    }
    private static int dash(ServerPlayer p) { return Quests.data(p).getInt("dash"); }

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        if (s == STEAM) {
            double k = Quests.level(p, LONG) > 0 ? 2.2 : 1.35;
            Vec3 v = new Vec3(look.x, 0, look.z).normalize().scale(k);
            p.setDeltaMovement(v.x, Math.max(.25, look.y * .7), v.z);
            p.hurtMarked = true;
            Quests.data(p).putInt("dash", 14);
            l.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY(.4), p.getZ(), 26, .3, .3, .3, .08);
            l.playSound(null, p.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1, 1.3f);
            return 9 - level;
        }
        if (s == JET) {
            for (int i = 1; i < 14; i++) l.sendParticles(ParticleTypes.CLOUD, p.getX() + look.x * i * .5, p.getEyeY() - .3 + look.y * i * .5, p.getZ() + look.z * i * .5, 5, .05 * i, .05 * i, .05 * i, .03);
            for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(7), e -> e != p && !(e instanceof net.minecraft.world.entity.player.Player) && e.position().subtract(p.position()).normalize().dot(look) > .6)) {
                e.hurt(p.damageSources().indirectMagic(p, p), 2 + 2 * level);
                e.knockback(1.6 + .4 * level, -look.x, -look.z);
            }
            l.playSound(null, p.blockPosition(), SoundEvents.LAVA_EXTINGUISH, SoundSource.PLAYERS, 1, .8f);
            return 16 - 2 * level;
        }
        if (s == BOILER) {
            run(p, BOILER, 60);
            p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200, 0));
            l.playSound(null, p.blockPosition(), SoundEvents.BLAZE_AMBIENT, SoundSource.PLAYERS, 1, .6f);
            return 240 - 30 * level;
        }
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8), e -> e != p && (e instanceof Enemy || e instanceof Mob m && m.getTarget() == p))) {
            e.hurt(p.damageSources().indirectMagic(p, p), 8 + 4 * level);
            e.knockback(1.8, p.getX() - e.getX(), p.getZ() - e.getZ());
        }
        l.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY(.5), p.getZ(), 260, 3, .8, 3, .25);
        l.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1, 1.4f);
        return 75 - 10 * level;
    }

    @Override
    public void harm(ServerPlayer p, int tier, LivingIncomingDamageEvent e) {
        if (!e.getSource().is(DamageTypeTags.IS_FIRE)) return;
        if (Quests.level(p, PROOF) > 0) charge(p, Folk.STEAM);
        if (on(p, BOILER) || Quests.level(p, PROOF) > 0 && (e.getSource().is(DamageTypes.HOT_FLOOR) || e.getSource().is(DamageTypes.CAMPFIRE) || p.level().getBlockState(p.getOnPos()).is(Blocks.MAGMA_BLOCK))) e.setCanceled(true);
    }
}
