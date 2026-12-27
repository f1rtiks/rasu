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

    private static BlockState mark() { return Rasy.MARK.get().defaultBlockState(); }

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
                .add(0, new Marks(2, Marks.How.CLICK, "", Avtomat::mark, () -> Blocks.AIR.defaultBlockState()).spread(7, 20).glow(ParticleTypes.WAX_ON)
                        .drawn(r -> Look.show(r.p, Marks.all(r).stream().filter(c -> c.getInt("lit") == 0).map(c -> Look.at(Look.CRATE, BlockPos.of(c.getLong("p"))).n(1)).toList())).second(r -> wind(r, 600)))
                .add(1, new Mill())
                .add(2, new Signal("COPPER", 1).start(r -> r.give(new ItemStack(Items.COPPER_INGOT))).each(r -> wind(r, 600)));
        Trail two = trail(2).from(Level.OVERWORLD);
        String[] places = {"@#minecraft:village", "@minecraft:ruined_portal", "@minecraft:pillager_outpost"};
        for (int i = 0; i < 3; i++) {
            int n = i;
            two.add(0, new Reach(40, 300, places[i]) { @Override protected void second(Run r) { print(r, n); super.second(r); } });
            two.add(0, new Marks(1, Marks.How.CLICK, "", Avtomat::mark, () -> Blocks.AIR.defaultBlockState()).spread(8, 24).glow(ParticleTypes.WAX_ON)
                    .drawn(r -> { print(r, n); Marks.all(r).stream().filter(c -> c.getInt("lit") == 0).forEach(c -> Look.show(r.p, Look.at(Look.PART, BlockPos.of(c.getLong("p"))).n(n))); })
                    .done((r, k) -> { print(r, n + 1); Look.show(r.p, Look.on(Look.CLICK, r.p).n(n)); }));
        }
        two.add(1, new Dial(Look.PRESS, 6, 50, .42, .58).misses(3).hit((r, ok) -> { if (ok) Look.show(r.p, Look.on(Look.CLICK, r.p).n(3)); }));
        trail(3).add(0, new Gears());
        trail(4).from(Level.OVERWORLD).add(0, new Ember(Look.BOILER, 420, 35, 100, 60, s -> s.is(ItemTags.COALS), (r, i) -> {
            Hold.foes(r, 2 + i / 3, "minecraft:husk");
            if (i % 3 == 2) Hold.foes(r, 1, "minecraft:creeper");
            if (i % 4 == 3) Hold.foes(r, 2, "minecraft:skeleton");
        }));
        trail(5).add(0, new Slay(PROWLER, HARBINGER, Foe.of("Візера", "Древнього вартового", "minecraft:wither", "minecraft:elder_guardian")) {
            @Override protected void begin(Run r) { r.m.putInt("wind", 120); }
            @Override protected void second(Run r) { spring(r); }
        }.deadly().rules(Rule.keep("wound", p -> { Run r = Trail.of(p); return r != null && r.m.getInt("wind") > 0; })));
    }

    // ── завод ──────────────────────────────────────────────────────────────

    /** Завод спливає; на нулі автомат завмирає, і квест провалено. */
    private static void wind(Run r, int full) {
        if (!r.m.contains("wind")) r.m.putInt("wind", full);
        int w = r.m.getInt("wind") - 1;
        r.m.putInt("wind", w);
        Look.show(r.p, Look.on(Look.WOUND, r.p).v(w / (double) full, 0));
        if (w < full / 4) r.effect(MobEffects.MOVEMENT_SLOWDOWN, 3, 0);
        if (w <= 0) r.fail("wound_down");
    }

    /** V. Завод на дві хвилини; присядь біля стіни, і ключ закрутиться. */
    private static void spring(Run r) {
        int w = r.m.getInt("wind");
        boolean back = r.p.isShiftKeyDown() && Direction.Plane.HORIZONTAL.stream().anyMatch(d -> { BlockPos at = r.p.blockPosition().relative(d); return r.l().getBlockState(at).isFaceSturdy(r.l(), at, d.getOpposite()); });
        int now = back ? Math.min(120, w + 15) : Math.max(0, w - 1);
        r.m.putInt("wind", now);
        if (back && w < 120) r.l().playSound(null, r.p.blockPosition(), SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 1, .6f + now / 200f);
        if (now == 20 && !back) r.note("winding_down");
        Look.show(r.p, Look.on(Look.WOUND, r.p).v(now / 120.0, back ? 1 : 0));
    }

    private static void print(Run r, int found) { Look.show(r.p, Look.on(Look.PRINT, r.p).n(found)); }

    /** I. Привід жорна: дванадцять обертів руками. */
    private static final class Mill extends Stage {
        @Override protected void begin(Run r) {
            BlockPos at = Site.near(r.l(), r.p.blockPosition(), 3, 7, r.p.getRandom());
            r.s().putLong("c", at.asLong());
            r.place(at, mark());
            show(r);
        }
        private void show(Run r) { Look.show(r.p, Look.at(Look.MILL, goal(r)).v(have(r) / 12.0, 0)); }
        @Override protected void second(Run r) { show(r); wind(r, 600); }
        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            if (!b.equals(goal(r))) return false;
            long now = r.l().getGameTime();
            if (now - r.s().getLong("last") < 6 && r.s().contains("last")) return true;
            r.s().putLong("last", now);
            r.s().putInt("n", have(r) + 1);
            r.l().playSound(null, b, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, .7f, .7f + have(r) * .05f);
            show(r);
            Look.show(r.p, Look.at(Look.WIND, b));
            if (have(r) >= 12) r.next();
            return true;
        }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 12; }
        @Override protected BlockPos goal(Run r) { return BlockPos.of(r.s().getLong("c")); }
    }

    /** III. Три вали по три гнізда. Шестерня множить оберти на пів, один чи два; рівно дев'ять шестерень на все. */
    private static final class Gears extends Stage {
        static final int[] WANT = {5, 6, 7};             // 2^5, 2^6, 2^7 об/хв

        @Override protected void begin(Run r) {
            BlockPos c = Site.room(r.l(), r.p.blockPosition(), 9, 3, 7, r.p.getRandom());
            r.s().putLong("c", c.asLong());
            int[] pool = new int[3], from = new int[3], now = new int[9];
            for (int i = 0; i < 3; i++) {
                int sum = 0;
                for (int j = 0; j < 3; j++) { int g = r.p.getRandom().nextInt(3); pool[g]++; sum += g - 1; }
                from[i] = WANT[i] - sum;
            }
            r.s().putIntArray("pool", pool); r.s().putIntArray("from", from); r.s().putIntArray("now", now);
            for (int k = 0; k < 9; k++) r.place(slot(r, k), mark());
            show(r);
        }

        static BlockPos slot(Run r, int k) { return BlockPos.of(r.s().getLong("c")).offset(2 * (k % 3) + 1, 0, 3 * (k / 3)); }
        /** Оберти валу i степенем двійки; -1 — якогось гнізда ще не заповнено. */
        private static int speed(Run r, int i) {
            int[] now = r.s().getIntArray("now");
            int e = r.s().getIntArray("from")[i];
            for (int j = 0; j < 3; j++) { int g = now[i * 3 + j]; if (g == 0) return -1; e += g - 2; }
            return e;
        }

        private void show(Run r) {
            List<Look> all = new ArrayList<>();
            int[] now = r.s().getIntArray("now"), from = r.s().getIntArray("from"), pool = r.s().getIntArray("pool");
            for (int k = 0; k < 9; k++) all.add(Look.at(Look.GEAR, slot(r, k)).n(now[k]).v(speed(r, k / 3) == WANT[k / 3] ? 1 : 0, 1 << from[k / 3]));
            for (int i = 0; i < 3; i++) all.add(Look.at(Look.SHAFT, slot(r, i * 3).east(6).above()).n(Math.max(0, speed(r, i)) << 16 | from[i] << 8 | WANT[i]).v(speed(r, i) == WANT[i] ? 1 : 0, 0));
            Look.show(r.p, all);
            r.bar(r.text("stock", pool[2], pool[1], pool[0]));
        }

        @Override protected void second(Run r) { show(r); }
        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            for (int k = 0; k < 9; k++) if (b.equals(slot(r, k))) {
                int[] now = r.s().getIntArray("now"), pool = r.s().getIntArray("pool");
                int g = now[k];
                if (g > 0) pool[g - 1]++;
                do g = (g + 1) % 4; while (g > 0 && pool[g - 1] == 0);
                if (g > 0) pool[g - 1]--;
                now[k] = g;
                r.s().putIntArray("now", now); r.s().putIntArray("pool", pool);
                r.l().playSound(null, b, SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 1, .8f + g * .2f);
                Look.show(r.p, Look.at(Look.CLICK, b).n(4));
                show(r);
                if (have(r) == 3) { r.l().playSound(null, b, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1, .7f); r.next(); }
                return true;
            }
            return false;
        }
        @Override protected int have(Run r) { int n = 0; for (int i = 0; i < 3; i++) if (speed(r, i) == WANT[i]) n++; return n; }
        @Override protected int need(Run r) { return 3; }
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
        p.displayClientMessage(Rasy.t("avtomat.module." + m).withStyle(net.minecraft.ChatFormatting.GOLD), true);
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
        for (MobEffectInstance e : c.getAllEffects()) if (e.is(MobEffects.HEAL) || e.is(MobEffects.REGENERATION)) { p.displayClientMessage(Rasy.t("avtomat.potion").withStyle(net.minecraft.ChatFormatting.GRAY), true); return false; }
        return true;
    }

    @Override
    public void live(ServerPlayer p, int tier) {
        if (!p.isAlive()) return;
        if (Quests.level(p, SEALED) > 0) { p.setAirSupply(p.getMaxAirSupply()); p.removeEffect(MobEffects.POISON); }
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
