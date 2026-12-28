package ua.rasy.folk.magic;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Мольфар IV. Чотири вівтарі в чотирьох боках від гравця: лінія веде до найближчого, далі до наступного. Кожен стоїть на своєму майданчику й має своє випробування. */
final class Altars extends Stage {
    static final int FIRE = 0, ICE = 1, WIND = 2, GEM = 3;
    /** Як далеко від місця, де почався квест, і з якої відстані майданчик з'являється. */
    private static final int MIN = 110, MAX = 340, SHOW = 48, LEFT = 26;
    /** Радіус майданчика. */
    private static final double YARD = 7.4;
    private static final Map<UUID, CompletableFuture<BlockPos>> SEEK = new HashMap<>();
    private static final ParticleOptions[] SIGN = {ParticleTypes.FLAME, ParticleTypes.SNOWFLAKE, ParticleTypes.CLOUD, ParticleTypes.WITCH};

    /** Вогонь: скільки разів упіймати, жарівні. */
    private static final int CATCH = 4;
    private static final int[][] BOWLS = {{6, 0}, {0, 6}, {-6, 0}, {0, -6}};
    /** Лід: дзеркала в тому порядку, яким іде промінь. */
    private static final int[][] GLASS = {{6, -2}, {-2, -6}, {-6, 3}, {3, 6}};
    /** Вітер: брили сходами вгору довкола вівтаря. */
    private static final int STEPS = 9, CALM = 90, WARN = 26;
    /** Самоцвіти: кристали й скільки нот у кожній із мелодій. */
    private static final int[][] CHIMES = {{5, 5}, {5, -5}, {-5, -5}, {-5, 5}};
    private static final int[] TUNE = {3, 4, 5};
    private static final float[] NOTE = {.75f, .94f, 1.12f, 1.5f};
    private static final int BEAT = 11;

    private static BlockState mark() { return Rasy.MARK.get().defaultBlockState(); }

    // ── пошук і дорога ─────────────────────────────────────────────────────

    @Override
    protected void begin(Run r) {
        SEEK.remove(r.p.getUUID());
        r.s().putLong("from", r.p.blockPosition().asLong());
        r.s().putInt("on", -1);
        r.s().putInt("go", -1);
        r.s().putDouble("turn", r.p.getRandom().nextDouble() * Mth.TWO_PI);
        List<Integer> o = new ArrayList<>(List.of(0, 1, 2, 3));
        Collections.shuffle(o, new Random(r.p.getRandom().nextLong()));
        r.s().putIntArray("side", o);
    }

    private static BlockPos at(Run r, int i) { return BlockPos.of(r.s().getLong("a" + i)); }
    private static double far(Run r, BlockPos at) { return Run.far(r.p, at); }
    private static boolean built(Run r, int i) { return r.s().getBoolean("b" + i); }
    private static boolean lit(Run r, int i) { return r.s().getBoolean("c" + i); }
    private static int go(Run r) { return r.s().getInt("go"); }
    private static int on(Run r) { return r.s().getInt("on"); }

    /** Вівтар, від якого пішли, засинає сам, тож після смерті чекати нема чого. */
    @Override protected boolean roams(Run r) { return true; }

    /** Усі чотири знайдено. */
    private static boolean found(Run r) { return go(r) >= 0; }

    private static void seek(Run r) {
        UUID id = r.p.getUUID();
        for (int i = 0; i < 4; i++) if (!r.s().contains("a" + i)) {
            BlockPos from = BlockPos.of(r.s().getLong("from"));
            double turn = r.s().getDouble("turn") + r.s().getIntArray("side")[i] * Math.PI / 2;
            var f = SEEK.get(id);
            if (f == null) SEEK.put(id, Site.flat(r.l(), from, MIN, MAX, turn, 6, r.p.getRandom().nextLong()));
            else if (f.isDone()) {
                SEEK.remove(id);
                BlockPos to = f.isCompletedExceptionally() ? null : f.join();
                r.s().putLong("a" + i, (to != null ? to : from.offset((int) (Math.cos(turn) * MIN), 0, (int) (Math.sin(turn) * MIN))).asLong());
                continue;
            }
            return;
        }
        nearest(r);
    }

    /** Наступний — найближчий до гравця з тих, що ще сплять. */
    private static void nearest(Run r) {
        int best = -1;
        for (int i = 0; i < 4; i++) if (!lit(r, i) && (best < 0 || far(r, at(r, i)) < far(r, at(r, best)))) best = i;
        r.s().putInt("go", best);
        if (best >= 0) r.say("way." + best, (int) far(r, at(r, best)));
    }

    @Override protected BlockPos goal(Run r) { return found(r) && on(r) < 0 ? at(r, go(r)) : null; }

    @Override
    protected void second(Run r) {
        if (r.l().dimension() != Level.OVERWORLD) return;
        if (!found(r)) { seek(r); return; }
        for (int i = 0; i < 4; i++) if (!built(r, i) && far(r, at(r, i)) < SHOW) build(r, i);
        // гравець пішов геть посеред випробування: вівтар засинає
        if (on(r) >= 0 && far(r, at(r, on(r))) > LEFT) { r.note("altar_left"); stop(r); }
        look(r);
    }

    private static void look(Run r) {
        List<Look> all = new ArrayList<>(), far = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            BlockPos at = at(r, i);
            far.add(Look.at(Look.PILLAR, at).n(i).v(i == go(r) ? 1 : 0, lit(r, i) ? 1 : 0));
            if (built(r, i) && far(r, at) < 96) all.add(Look.at(Look.ALTAR, at).n(i).v(lit(r, i) ? 1 : on(r) == i ? progress(r) : 0, on(r) == i ? 1 : 0));
        }
        if (on(r) >= 0) things(r, all);
        Look.show(r.p, all);
        Look.tell(r.p, far);
    }

    // ── майданчик ──────────────────────────────────────────────────────────

    /** Кладе круглий майданчик на висоті більшості землі: під ним мур до самого ґрунту, над ним вільно. */
    private static void build(Run r, int i) {
        ServerLevel l = r.l();
        BlockPos c = at(r, i);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (!l.isLoaded(c.offset(x * 9, 0, z * 9))) return;
        List<Integer> tall = new ArrayList<>();
        List<BlockPos> yard = new ArrayList<>();
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) if (x * x + z * z <= YARD * YARD) { yard.add(new BlockPos(x, 0, z)); tall.add(Site.top(l, c.getX() + x, c.getZ() + z).getY()); }
        Collections.sort(tall);
        c = c.atY(Mth.clamp(tall.get(tall.size() / 2), l.getMinBuildHeight() + 2, l.getMaxBuildHeight() - 24));
        r.s().putLong("a" + i, c.asLong());
        r.s().putBoolean("b" + i, true);
        for (BlockPos o : yard) {
            BlockPos at = c.offset(o);
            double d = Math.hypot(o.getX(), o.getZ());
            for (int y = 0; y < 14; y++) { BlockState b = l.getBlockState(at.above(y)); if (!b.isAir() && l.getBlockEntity(at.above(y)) == null) r.place(at.above(y), Blocks.AIR.defaultBlockState()); }
            if (l.getBlockEntity(at.below()) == null) r.place(at.below(), floor(r, i, d));
            for (int y = 2; y < 24 && at.getY() - y >= l.getMinBuildHeight(); y++) {
                BlockState b = l.getBlockState(at.below(y));
                if (!b.isAir() && !b.canBeReplaced() && b.getFluidState().isEmpty() && b.isFaceSturdy(l, at.below(y), net.minecraft.core.Direction.UP)) break;
                r.place(at.below(y), (r.p.getRandom().nextInt(4) == 0 ? Blocks.COBBLESTONE : Blocks.STONE_BRICKS).defaultBlockState());
            }
        }
        r.place(c, mark());
        // решта каменів: щоб у великий постамент не можна було зайти
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (x != 0 || z != 0) r.place(c.offset(x, 0, z), Blocks.BARRIER.defaultBlockState());
        l.playSound(null, c, SoundEvents.DEEPSLATE_BRICKS_PLACE, SoundSource.BLOCKS, 3, .5f);
        l.playSound(null, c, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 3, .7f);
        look(r);
    }

    private static final Block[][] TILE = {{Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.MAGMA_BLOCK}, {Blocks.PACKED_ICE, Blocks.SNOW_BLOCK, Blocks.BLUE_ICE},
            {Blocks.CALCITE, Blocks.MOSSY_STONE_BRICKS, Blocks.CHISELED_STONE_BRICKS}, {Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.AMETHYST_BLOCK}};

    /** Візерунок підлоги: коло стихії біля вівтаря, друге по краю, між ними стара кладка. */
    private static BlockState floor(Run r, int i, double d) {
        var rnd = r.p.getRandom();
        if (d < 2.6 || d > 5.4 && d < 6.5) return TILE[i][i == FIRE && d < 2.6 ? 0 : rnd.nextInt(5) == 0 ? 1 : 0].defaultBlockState();
        if (d >= 2.6 && d < 3.4 && i != FIRE) return TILE[i][2].defaultBlockState();
        return (switch (rnd.nextInt(6)) { case 0 -> Blocks.MOSSY_STONE_BRICKS; case 1 -> Blocks.CRACKED_STONE_BRICKS; case 2 -> TILE[i][1]; default -> Blocks.STONE_BRICKS; }).defaultBlockState();
    }

    // ── випробування ───────────────────────────────────────────────────────

    private static CompoundTag rite(Run r) { if (!r.s().contains("rite")) r.s().put("rite", new CompoundTag()); return r.s().getCompound("rite"); }

    private static BlockPos thing(Run r, int k) {
        BlockPos c = at(r, on(r));
        return switch (on(r)) { case FIRE -> c.offset(BOWLS[k][0], 0, BOWLS[k][1]); case ICE -> c.offset(GLASS[k][0], 0, GLASS[k][1]); case GEM -> c.offset(CHIMES[k][0], 0, CHIMES[k][1]); default -> stone(c, k); };
    }

    /** Лівий ближній кут брили k: коло радіусом 4, кожна на блок вища. */
    private static BlockPos stone(BlockPos c, int k) { double a = k * .75; return c.offset((int) Math.round(Math.cos(a) * 4.6 - .5), k, (int) Math.round(Math.sin(a) * 4.6 - .5)); }

    private static void start(Run r, int i) {
        r.s().putInt("on", i);
        r.s().remove("rite");
        CompoundTag c = rite(r);
        var rnd = r.p.getRandom();
        switch (i) {
            case WIND -> { for (int k = 0; k < STEPS; k++) for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) { BlockPos at = stone(at(r, i), k).offset(x, 0, z); if (Site.free(r.l(), at)) r.place(at, Blocks.BARRIER.defaultBlockState()); }
                r.place(plume(r), mark()); c.putInt("t", CALM); }
            case ICE -> { int[] t = new int[4]; for (int k = 0; k < 4; k++) t[k] = 2 + rnd.nextInt(5); c.putIntArray("t", t); for (int k = 0; k < 4; k++) r.place(thing(r, k), mark()); }
            case FIRE -> { for (int k = 0; k < 4; k++) r.place(thing(r, k), mark()); c.putInt("f", rnd.nextInt(4)); c.putInt("t", wait(0) + 20); }
            default -> { for (int k = 0; k < 4; k++) r.place(thing(r, k), mark()); tune(r); }
        }
        r.say("begin." + i);
        r.l().playSound(null, at(r, i), SoundEvents.TRIAL_SPAWNER_OMINOUS_ACTIVATE, SoundSource.BLOCKS, 1.6f, 1.2f);
        look(r);
    }

    /** Прибирає речі випробування; вівтар лишається. */
    private static void stop(Run r) {
        int i = on(r);
        if (i < 0) return;
        List<BlockPos> all = new ArrayList<>();
        if (i == WIND) { for (int k = 0; k < STEPS; k++) for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) all.add(stone(at(r, i), k).offset(x, 0, z)); all.add(plume(r)); }
        else for (int k = 0; k < 4; k++) all.add(thing(r, k));
        for (BlockPos b : all) if (r.placed(b)) r.place(b, Blocks.AIR.defaultBlockState());
        r.s().putInt("on", -1);
        r.s().remove("rite");
    }

    private static double progress(Run r) {
        CompoundTag c = rite(r);
        return .9 * switch (on(r)) { case FIRE -> c.getInt("n") / (double) CATCH; case ICE -> chain(c) / 4.0; case WIND -> Mth.clamp((r.p.getY() - at(r, WIND).getY()) / STEPS, 0, 1); default -> c.getInt("round") / (double) TUNE.length; };
    }

    private static void things(Run r, List<Look> all) {
        CompoundTag c = rite(r);
        int i = on(r);
        switch (i) {
            case FIRE -> { for (int k = 0; k < 4; k++) all.add(Look.at(Look.RITE, thing(r, k)).n(i | k << 2).v(c.getInt("f") == k ? 1 : 0, 0)); }
            case ICE -> { int n = chain(c); for (int k = 0; k < 4; k++) all.add(Look.at(Look.RITE, thing(r, k)).n(i | k << 2).yaw(aim(r, k)).v(k <= n ? 1 : 0, k < n ? reach(r, k) : 9)); }
            case WIND -> { for (int k = 0; k < STEPS; k++) all.add(Look.at(Look.RITE, stone(at(r, i), k).getBottomCenter().add(.5, 1, .5)).n(i | k << 2)); all.add(Look.at(Look.RITE, plume(r)).n(i | 15 << 2).v(1, 0)); }
            default -> { for (int k = 0; k < 4; k++) all.add(Look.at(Look.RITE, thing(r, k)).n(i | k << 2)); }
        }
    }

    private static void wrong(Run r) {
        Look.show(r.p, Look.at(Look.WAVE, at(r, on(r))).n(on(r)));
        r.sound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), .53f);
        r.sound(SoundEvents.SHIELD_BREAK, .6f);
    }

    private static void woken(Run r) {
        int i = on(r);
        stop(r);
        r.s().putBoolean("c" + i, true);
        Vec3 up = at(r, i).getCenter();
        var bolt = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(r.l());
        bolt.setVisualOnly(true);
        bolt.moveTo(up.add(0, 2, 0));
        r.l().addFreshEntity(bolt);
        r.puff(SIGN[i], up, 60, .5, .1);
        r.sound(SoundEvents.NOTE_BLOCK_BELL.value(), NOTE[i]);
        r.l().playSound(null, at(r, i), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.BLOCKS, 1.4f, 1.1f);
        Look.show(r.p, Look.at(Look.FLY, at(r, i)).n(i));
        nearest(r);
        look(r);
        if (go(r) >= 0) return;
        r.next();
        Look.show(r.p, Look.on(Look.GONE, r.p).v(1, 0).n(r.kin.index));
    }

    // ── вогонь ─────────────────────────────────────────────────────────────

    /** Скільки тактів вогонь сидить на місці: щоразу менше. */
    private static int wait(int n) { return 58 - 9 * n; }

    private static void hop(Run r) {
        CompoundTag c = rite(r);
        int was = c.getInt("f"), to = (was + 1 + r.p.getRandom().nextInt(3)) % 4;
        c.putInt("f", to);
        c.putInt("t", wait(c.getInt("n")) + 14);
        Look.show(r.p, Look.from(Look.HOP, thing(r, was).getBottomCenter().add(0, 1.1, 0), thing(r, to).getBottomCenter().add(0, 1.1, 0)).n(12));
        r.l().playSound(null, thing(r, was), SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, .7f, 1.5f);
        look(r);
    }

    // ── лід ────────────────────────────────────────────────────────────────

    /** Скільки дзеркал поспіль дивляться туди, куди слід. */
    private static int chain(CompoundTag c) { int n = 0; for (int t : c.getIntArray("t")) if (t % 8 == 0) n++; else break; return n; }

    /** Куди дзеркало k має пустити промінь: далі по черзі, останнє — у вівтар. */
    private static Vec3 next(Run r, int k) { return (k < 3 ? thing(r, k + 1) : at(r, ICE)).getBottomCenter().subtract(thing(r, k).getBottomCenter()); }
    private static double aim(Run r, int k) { Vec3 v = next(r, k); return Math.toDegrees(Math.atan2(v.x, v.z)) + rite(r).getIntArray("t")[k] * 45; }
    private static double reach(Run r, int k) { return next(r, k).horizontalDistance(); }

    // ── вітер ──────────────────────────────────────────────────────────────

    /** Перо чекає над останньою брилою. */
    private static BlockPos plume(Run r) { return stone(at(r, WIND), STEPS - 1).above(2); }

    private static void wind(Run r, CompoundTag c) {
        ServerPlayer p = r.p;
        if (p.fallDistance > 2) p.resetFallDistance();                    // вітер підхоплює: хто впав, той просто починає знову
        int t = c.getInt("t") - 1;
        if (t == WARN) {
            double a = p.getRandom().nextDouble() * Mth.TWO_PI;
            c.putDouble("w", a);
            Look.show(p, Look.at(Look.GUST, at(r, WIND)).v(Math.cos(a), Math.sin(a)).n(WARN));
            r.l().playSound(null, p.blockPosition(), SoundEvents.BREEZE_INHALE, SoundSource.BLOCKS, 1.2f, .8f);
        }
        if (t <= 0) {
            t = CALM;
            r.l().playSound(null, p.blockPosition(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.BLOCKS, 1.2f, .8f);
            if (!p.isShiftKeyDown() && far(r, at(r, WIND)) < 10) {
                double a = c.getDouble("w");
                p.setDeltaMovement(p.getDeltaMovement().add(Math.cos(a) * .95, .3, Math.sin(a) * .95));
                p.connection.send(new ClientboundSetEntityMotionPacket(p));
            }
        }
        c.putInt("t", t);
    }

    // ── самоцвіти ──────────────────────────────────────────────────────────

    private static void tune(Run r) {
        CompoundTag c = rite(r);
        int[] n = new int[TUNE[c.getInt("round")]];
        for (int i = 0; i < n.length; i++) do n[i] = r.p.getRandom().nextInt(4); while (i > 0 && n[i] == n[i - 1]);
        c.putIntArray("tune", n);
        replay(c);
    }

    private static void replay(CompoundTag c) { c.putInt("t", -20); c.putInt("have", 0); }

    private static void ring(Run r, int k) {
        BlockPos at = thing(r, k);
        Look.show(r.p, Look.at(Look.NOTED, at).n(k));
        r.l().playSound(null, at, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 2, NOTE[k]);
        r.l().playSound(null, at, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 1.6f, NOTE[k]);
    }

    /** Чи кристали ще показують мелодію. */
    private static boolean plays(CompoundTag c) { return c.getInt("t") < c.getIntArray("tune").length * BEAT; }

    // ── події ──────────────────────────────────────────────────────────────

    @Override
    protected void tick(Run r) {
        int i = on(r);
        if (i < 0) return;
        CompoundTag c = rite(r);
        switch (i) {
            case FIRE -> { int t = c.getInt("t") - 1; c.putInt("t", t); if (t <= 0) hop(r); }
            case WIND -> wind(r, c);
            case GEM -> {
                if (!plays(c)) return;
                int t = c.getInt("t") + 1;
                c.putInt("t", t);
                if (t >= 0 && t % BEAT == 0 && t / BEAT < c.getIntArray("tune").length) ring(r, c.getIntArray("tune")[t / BEAT]);
            }
            default -> { }
        }
    }

    @Override
    protected boolean click(Run r, BlockPos at, ItemStack held) {
        if (!found(r)) return false;
        int i = on(r);
        if (i < 0) {
            for (int k = 0; k < 4; k++) if (built(r, k) && !lit(r, k) && at.getY() == at(r, k).getY() && at.distManhattan(at(r, k)) <= 2 && r.placed(at)) { start(r, k); return true; }
            return false;
        }
        CompoundTag c = rite(r);
        if (i == WIND) { if (!at.equals(plume(r))) return false; woken(r); return true; }
        for (int k = 0; k < 4; k++) if (thing(r, k).equals(at)) { switch (i) { case FIRE -> grab(r, c, k); case ICE -> turn(r, c, k); default -> play(r, c, k); } return true; }
        return false;
    }

    private static void grab(Run r, CompoundTag c, int k) {
        if (c.getInt("f") != k) { c.putInt("n", Math.max(0, c.getInt("n") - 1)); wrong(r); look(r); return; }
        c.putInt("n", c.getInt("n") + 1);
        Look.show(r.p, Look.from(Look.HOP, thing(r, k).getBottomCenter().add(0, 1.1, 0), at(r, FIRE).getBottomCenter().add(0, 2.2, 0)).n(12));
        r.l().playSound(null, thing(r, k), SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1, 1.2f);
        r.sound(SoundEvents.NOTE_BLOCK_BELL.value(), .7f + .15f * c.getInt("n"));
        if (c.getInt("n") >= CATCH) woken(r); else hop(r);
    }

    private static void turn(Run r, CompoundTag c, int k) {
        int was = chain(c);
        int[] t = c.getIntArray("t");
        t[k] = (t[k] + 1) % 8;
        c.putIntArray("t", t);
        Look.show(r.p, Look.at(Look.TURNS, thing(r, k)));
        r.l().playSound(null, thing(r, k), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, .5f, 1.6f);
        int now = chain(c);
        if (now > was) { r.sound(SoundEvents.NOTE_BLOCK_BELL.value(), .7f + .2f * now); r.l().playSound(null, thing(r, k), SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.BLOCKS, 1.4f, 1.4f); }
        if (now == 4) woken(r); else look(r);
    }

    private static void play(Run r, CompoundTag c, int k) {
        if (plays(c)) return;                                             // спершу дослухай
        ring(r, k);
        int[] tune = c.getIntArray("tune");
        int have = c.getInt("have");
        if (tune[have] != k) { wrong(r); replay(c); return; }
        c.putInt("have", have + 1);
        if (have + 1 < tune.length) return;
        c.putInt("round", c.getInt("round") + 1);
        r.sound(SoundEvents.PLAYER_LEVELUP, 1.5f);
        if (c.getInt("round") >= TUNE.length) woken(r); else { tune(r); look(r); }
    }

    @Override protected int have(Run r) { int n = 0; for (int i = 0; i < 4; i++) if (lit(r, i)) n++; return n; }
    @Override protected int need(Run r) { return 4; }

    @Override
    protected Component hint(Run r) {
        if (!found(r)) return Rasy.t("hint.seeking");
        int i = on(r);
        if (i < 0) return far(r, at(r, go(r))) < 8 ? r.text("wake." + go(r)) : r.text("go." + go(r));
        CompoundTag c = rite(r);
        return switch (i) {
            case FIRE -> r.text("do.0", c.getInt("n"), CATCH);
            case ICE -> r.text("do.1", chain(c), 4);
            case WIND -> r.text("do.2");
            default -> r.text("do.3", c.getInt("round"), TUNE.length);
        };
    }

    @Override protected void end(Run r) { SEEK.remove(r.p.getUUID()); }
}
