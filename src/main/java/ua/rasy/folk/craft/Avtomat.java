package ua.rasy.folk.craft;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.living.*;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Мідний автомат: жива машина із заводом на спині. */
public final class Avtomat extends Folk {
    private static final Foe PROWLER = Foe.of("Нишпорку", "Спустошувача", "cataclysm:the_prowler", "minecraft:ravager"), HARBINGER = Foe.of("Провісника", "Вардена", "cataclysm:the_harbinger", "minecraft:warden");
    public static final Avtomat KIN = new Avtomat();
    public final Skill FUEL = skill("FUEL", 1, 3), SEALED = skill("SEALED", 2, 1), SLOT = action("SLOT", 3, 3), SLOT2 = action("SLOT2", 4, 3), HULL = skill("HULL", 4, 3), CHARGE = skill("CHARGE", 4, 3),
            OVERLOAD = action("OVERLOAD", 5, 3), REBUILD = skill("REBUILD", 5, 3);

    private Avtomat() {
        super(7, "avtomat");
        flaw("wet", "generic.movement_speed", PART, p -> p.isInWaterRainOrBubble(), -.25);
        for (Skill s : List.of(SLOT, SLOT2)) {
            gift(s, "generic.movement_speed", PART, p -> module(p, s) == 1, .1, .15, .2);
            gift(s, "generic.armor", ADD, p -> module(p, s) == 2, 4, 6, 8);
            gift(s, "generic.attack_damage", ADD, p -> module(p, s) == 3, 2, 3, 4);
        }
        gift(HULL, "generic.max_health", ADD, 8, 10, 12);
        gift(OVERLOAD, "generic.movement_speed", PART, p -> on(p, OVERLOAD), .5, .5, .5);

        trail(1).from(Level.OVERWORLD)
                .add(0, new CogTrials.Wake())
                .add(1, new CogTrials.Fetch())
                .add(2, new CogTrials.Mill())
                .add(3, new Signal("COPPER", 1).start(r -> r.give(new ItemStack(Items.COPPER_INGOT))).each(r -> { wind(r, 600); CogTrials.heel(r, CogTrials.GLAD); }));
        trail(2).from(Level.OVERWORLD)
                .add(0, CogTrials.way(0, "@#minecraft:village")).add(0, new CogTrials.Chimes())
                .add(0, CogTrials.way(1, "@minecraft:ruined_portal")).add(0, new CogTrials.Mites())
                .add(0, CogTrials.way(2, "@minecraft:pillager_outpost")).add(0, new CogTrials.Sentry())
                .add(1, new Dial(Look.PRESS, 6, 50, .42, .58).misses(3).hit((r, ok) -> { if (ok) Look.show(r.p, Look.on(Look.CLICK, r.p).n(3)); }));
        trail(3).add(0, new CogTrials.Gears()).add(1, new CogTrials.Dzyhar());
        trail(4).from(Level.OVERWORLD).add(0, new CogTrials.Boiler());
        trail(5).add(0, new Slay(PROWLER, HARBINGER, Foe.of("Візера", "Древнього вартового", "minecraft:wither", "minecraft:elder_guardian")) {
            @Override protected void begin(Run r) { r.m.putInt("wind", 120); }
            @Override protected void second(Run r) { CogTrials.battle(r, 120); }
        }.deadly().rules(Rule.keep("wound", p -> { Run r = Trail.of(p); return r != null && r.m.getInt("wind") > 0; })));
    }

    // ── завод ──────────────────────────────────────────────────────────────

    /** Завод спливає; на нулі автомат завмирає, і квест провалено. */
    static void wind(Run r, int full) {
        if (!r.m.contains("wind")) r.m.putInt("wind", full);
        int w = r.m.getInt("wind") - 1;
        r.m.putInt("wind", w);
        Look.show(r.p, Look.on(Look.WOUND, r.p).v(w / (double) full, 0));
        if (w < full / 4) r.effect(MobEffects.MOVEMENT_SLOWDOWN, 3, 0);
        if (w <= 0) r.fail("wound_down");
    }

    // ── навички ────────────────────────────────────────────────────────────

    /** Що стоїть у слоті: 0 нічого, 1 швидкість, 2 захист, 3 сила. */
    private static int module(ServerPlayer p, Skill s) { return Quests.data(p).getInt("module_" + s.name); }

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        ServerLevel l = p.serverLevel();
        if (s == OVERLOAD) {
            run(p, OVERLOAD, 30);
            l.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY(1), p.getZ(), 60, .4, .8, .4, .3);
            l.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1, 1.6f);
            return new int[]{120, 105, 90}[level - 1];
        }
        int m = (module(p, s) + 1) % 4;
        Quests.data(p).putInt("module_" + s.name, m);
        Say.line(p, Rasy.t("avtomat.module." + m).withStyle(net.minecraft.ChatFormatting.GOLD));
        l.playSound(null, p.blockPosition(), SoundEvents.COPPER_PLACE, SoundSource.PLAYERS, 1, .8f + m * .2f);
        return 1;
    }

    @Override
    public boolean item(ServerPlayer p, int tier, ItemStack s) {
        if (!s.is(Items.COPPER_INGOT) || Quests.level(p, FUEL) == 0 || p.getCooldowns().isOnCooldown(Items.COPPER_INGOT)) return false;
        boolean quest = Trail.of(p) != null && Trail.of(p).stage() instanceof Signal;
        if (!quest && p.getHealth() >= p.getMaxHealth() && !p.getFoodData().needsFood()) return false;
        s.consume(1, p);
        p.getCooldowns().addCooldown(Items.COPPER_INGOT, 30);
        p.heal(Quests.level(p, FUEL));
        p.getFoodData().eat(5, .6f);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.COPPER_BREAK, SoundSource.PLAYERS, 1, .8f);
        p.serverLevel().sendParticles(new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.COPPER_INGOT)), p.getX(), p.getEyeY() - .2, p.getZ(), 12, .15, .1, .15, .05);
        Trail.signal(p, "COPPER");
        return true;
    }

    /** Лікувальні зілля залізу ні до чого. */
    @Override public boolean uses(ServerPlayer p, int tier, ItemStack s) {
        var c = s.get(DataComponents.POTION_CONTENTS);
        if (c == null) return true;
        for (MobEffectInstance e : c.getAllEffects()) if (e.is(MobEffects.HEAL) || e.is(MobEffects.REGENERATION)) { Say.line(p, Rasy.t("avtomat.potion").withStyle(net.minecraft.ChatFormatting.GRAY)); return false; }
        return true;
    }

    @Override
    public void live(ServerPlayer p, int tier) {
        if (!p.isAlive()) return;
        if (Quests.level(p, SEALED) > 0) { p.setAirSupply(p.getMaxAirSupply()); if (p.removeEffect(MobEffects.POISON)) charge(p, POISON); }
        int c = Quests.level(p, CHARGE);
        if (c > 0 && p.tickCount / 20 % 3 == 0 && p.getHealth() < p.getMaxHealth() && machine(p)) { p.heal(c); p.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY(1), p.getZ(), 6, .3, .5, .3, .1); }
    }

    /** Поруч є щось із Create або звичайний механізм. */
    static boolean machine(ServerPlayer p) {
        for (BlockPos at : BlockPos.betweenClosed(p.blockPosition().offset(-4, -2, -4), p.blockPosition().offset(4, 3, 4))) if (mechanic(p.level().getBlockState(at))) return true;
        return false;
    }

    static boolean mechanic(BlockState b) {
        String mod = BuiltInRegistries.BLOCK.getKey(b.getBlock()).getNamespace();
        return mod.equals("create") || mod.equals("aeronautics") || mod.equals("simulated") || b.is(Blocks.PISTON) || b.is(Blocks.STICKY_PISTON) || b.is(Blocks.OBSERVER) || b.is(Blocks.DISPENSER) || b.is(Blocks.DROPPER) || b.is(Blocks.HOPPER) || b.is(Blocks.CRAFTER)
                || b.is(Blocks.REDSTONE_BLOCK) || b.is(Blocks.REPEATER) || b.is(Blocks.COMPARATOR);
    }

    @Override public void strike(ServerPlayer p, int tier, LivingEntity to, LivingIncomingDamageEvent e) { if (on(p, OVERLOAD)) e.setAmount(e.getAmount() * 1.5f); }

    @Override
    public boolean survive(ServerPlayer p, int tier, LivingDeathEvent e) {
        int l = Quests.level(p, REBUILD);
        if (l == 0 || cooling(p, REBUILD) > 0 || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        cool(p, REBUILD, 2100 - 300 * l);
        p.setHealth(p.getMaxHealth() * .5f);
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 4));
        Look.show(p, Look.on(Look.REBUILT, p));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.PLAYERS, 2, .8f);
        return true;
    }
}
