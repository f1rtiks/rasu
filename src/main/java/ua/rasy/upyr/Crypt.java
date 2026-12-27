package ua.rasy.upyr;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import ua.rasy.*;
import ua.rasy.folk.*;

import static ua.rasy.Quests.*;
import static ua.rasy.Rasy.t;

/**
 * Родовий склеп: кінець «Дороги без світанку». Коридор із вартовими в нішах, ґрати, які відмикають три чаші крові, і зала, де живе Предок.
 * Склеп стоїть у світі порожнечі, у кожного гравця свій. Місця рахуються від {@link #base}: z — углиб, x — убік, підлога на y 0.
 */
public final class Crypt {
    private Crypt() {}

    /** Сходинки спроби: печать відчинена, усередині, Предок спочив. */
    static final int OPEN = 1, INSIDE = 2, REST = 3;
    static final List<String> KEYS = List.of("crypt", "home", "bowls", "door", "lift", "woken", "rising", "fight", "phase", "move", "t", "wait", "turn", "spikes", "fx", "fz", "gap", "hop", "pillars", "after", "again", "seen");
    /** Прийоми Предка. */
    public static final int SCYTHE = 1, SPIKES = 2, WALL = 3, VANISH = 4, STRIKE = 5, MORPH = 6, DIVE = 7, SCREAM = 8, STUN = 9;

    private static final int DOOR = 46, BACK = 84, WIDE = 14;
    private static final int[] NICHES = {14, 21, 28};
    private static final BlockPos TOMB = new BlockPos(0, 1, 72);
    private static final double HEALTH = 300;

    static BlockPos base(ServerPlayer p) { return new BlockPos(Math.floorMod(p.getUUID().hashCode(), 900) * 3000, 60, -20000); }
    /** Гравець у склепі за завданням: рятувальник із порожніх світів його не чіпає. */
    public static boolean holds(ServerPlayer p) { return here(p) && active(p, Upyr.KIN, UpyrQuests.ROAD) && data(p).getInt("crypt") >= INSIDE; }
    static boolean here(ServerPlayer p) { return p.level().dimension() == Trials.VOID && Math.abs(p.getX() - base(p).getX()) < 60 && Math.abs(p.getZ() - base(p).getZ() - 42) < 90; }

    // ── камінь ─────────────────────────────────────────────────────────────

    /** Чи це порожнє місце всередині склепу. */
    private static boolean in(int x, int y, int z) {
        int a = Math.abs(x);
        if (y < 1) return false;
        if (z >= 0 && z <= 9 && a <= 4 && y <= 6 - (a == 4 ? 1 : 0)) return true;
        if (z > 9 && z < 34 && a <= 3 && y <= 6 - (a == 3 ? 2 : a == 2 ? 1 : 0)) return true;
        for (int n : NICHES) if (Math.abs(z - n) <= 1 && a >= 4 && a <= 5 && y <= (z == n ? 4 : 3)) return true;
        if (z >= 34 && z < DOOR && a <= 7 && y <= 8 - Math.max(0, a - 4)) return true;
        if (z >= DOOR && z < DOOR + 2 && a <= 2 && y <= 5 - (a == 2 ? 1 : 0)) return true;
        return z >= DOOR + 2 && z < BACK && a <= WIDE && y <= 14 - Math.max(0, a - 7) * 2 / 3;
    }

    private static BlockState wall(int x, int y, int z) {
        int r = Math.floorMod(x * 734287 + y * 912271 + z * 438289, 97);
        if (y % 5 == 0) return Blocks.POLISHED_BLACKSTONE.defaultBlockState();
        return (r < 12 ? Blocks.CRACKED_DEEPSLATE_BRICKS : r < 20 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : r < 45 ? Blocks.POLISHED_BLACKSTONE_BRICKS : r < 49 ? Blocks.GILDED_BLACKSTONE : Blocks.DEEPSLATE_BRICKS).defaultBlockState();
    }

    private static BlockState floor(int x, int z) {
        int r = Math.floorMod(x * 73428 + z * 91227, 89), a = Math.abs(x);
        if (z >= DOOR + 2 && Math.abs(Math.hypot(x, z - 64) - 9) < .6) return Blocks.RED_NETHER_BRICKS.defaultBlockState();                // коло печаті посеред зали
        if (a == 2 && z > 1) return Blocks.POLISHED_BLACKSTONE.defaultBlockState();
        return (r < 14 ? Blocks.CRACKED_DEEPSLATE_TILES : (x + z) % 2 == 0 ? Blocks.DEEPSLATE_TILES : Blocks.POLISHED_DEEPSLATE).defaultBlockState();
    }

    /** Ставить склеп заново: зламані колони й погашені свічки вертаються. */
    static void build(ServerLevel l, BlockPos b) {
        for (int x = -WIDE - 2; x <= WIDE + 2; x++) for (int z = -2; z <= BACK + 2; z++) for (int y = 0; y <= 16; y++) {
            BlockState s;
            if (in(x, y, z)) s = Blocks.AIR.defaultBlockState();
            else {
                boolean near = false;
                for (int dx = -1; dx <= 1 && !near; dx++) for (int dy = -1; dy <= 1 && !near; dy++) for (int dz = -1; dz <= 1 && !near; dz++) near = in(x + dx, y + dy, z + dz);
                if (!near) continue;
                s = y == 0 ? floor(x, z) : wall(x, y, z);
            }
            BlockPos at = b.offset(x, y, z);
            if (l.getBlockState(at) != s) l.setBlock(at, s, 2 | 16);
        }
        // килим від входу до домовини
        for (int z = 1; z < 72; z++) if (z != DOOR && z != DOOR + 1) for (int x = -1; x <= 1; x++) if (Math.floorMod(x * 31 + z * 17, 13) > 0) put(l, b, x, 1, z, Blocks.RED_CARPET.defaultBlockState());
        // ребра коридору
        for (int z : new int[]{11, 17, 24, 31}) for (int e = -1; e <= 1; e += 2) { for (int y = 1; y <= 4; y++) put(l, b, 3 * e, y, z, y == 1 || y == 4 ? Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState() : Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState()); put(l, b, 2 * e, 5, z, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()); }
        for (int z : new int[]{3, 7}) for (int e = -1; e <= 1; e += 2) candles(l, b, 4 * e, 1, z, 4);
        for (int z : new int[]{12, 19, 26, 32}) for (int e = -1; e <= 1; e += 2) candles(l, b, 3 * e, 1, z, 3);
        for (int z : new int[]{36, 43}) for (int e = -1; e <= 1; e += 2) candles(l, b, 6 * e, 1, z, 4);
        // постаменти чаш
        for (int i = 0; i < 3; i++) { BlockPos q = bowl(i); put(l, b, q.getX(), 1, q.getZ(), Blocks.POLISHED_BLACKSTONE.defaultBlockState()); }
        // колони, люстри, трон
        for (int i = 0; i < 8; i++) pillar(l, b, i);
        for (int z = 52; z <= 80; z += 7) for (int e = -1; e <= 1; e += 2) candles(l, b, 13 * e, 1, z, 4);
        for (int z = 55; z <= 75; z += 10) { for (int y = 14; y > 9; y--) put(l, b, 0, y, z, Blocks.CHAIN.defaultBlockState()); put(l, b, 0, 9, z, Blocks.POLISHED_BLACKSTONE.defaultBlockState()); for (Direction d : Direction.Plane.HORIZONTAL) { put(l, b, d.getStepX(), 9, z + d.getStepZ(), Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState()); put(l, b, d.getStepX(), 10, z + d.getStepZ(), flame(4)); } }
        for (int x = -5; x <= 5; x++) for (int z = 76; z < BACK; z++) { put(l, b, x, 1, z, z == 76 ? stairs(Direction.SOUTH) : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()); if (Math.abs(x) < 4 && z > 77) put(l, b, x, 2, z, z == 78 ? stairs(Direction.SOUTH) : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()); }
        for (int x = -1; x <= 1; x++) for (int y = 3; y <= (x == 0 ? 8 : 6); y++) put(l, b, x, y, 82, y > 5 && x == 0 ? Blocks.GILDED_BLACKSTONE.defaultBlockState() : Blocks.POLISHED_BLACKSTONE.defaultBlockState());
        put(l, b, 0, 3, 81, stairs(Direction.SOUTH)); put(l, b, 0, 4, 82, Blocks.RED_NETHER_BRICKS.defaultBlockState()); put(l, b, 0, 5, 82, Blocks.RED_NETHER_BRICKS.defaultBlockState());
        for (int e = -1; e <= 1; e += 2) { put(l, b, e, 3, 81, Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState()); candles(l, b, 3 * e, 3, 81, 4); }
        // кругле вікно над троном
        for (int x = -5; x <= 5; x++) for (int y = 4; y <= 13; y++) {
            double r = Math.hypot(x, y - 9);
            if (r > 4.6) continue;
            put(l, b, x, y, BACK, (r > 3.7 || r < .5 ? Blocks.POLISHED_BLACKSTONE : (x == 0 || y == 9 || Math.abs(x) == Math.abs(y - 9)) ? Blocks.BLACK_STAINED_GLASS : Blocks.RED_STAINED_GLASS).defaultBlockState());
            put(l, b, x, y, BACK + 1, (x == 0 || y == 9 || Math.abs(x) == Math.abs(y - 9) ? Blocks.BLACK_CONCRETE : (x + y) % 3 == 0 ? Blocks.RED_CONCRETE : Blocks.REDSTONE_BLOCK).defaultBlockState()); if (r < 3.6 && (x + y) % 2 == 0 && l.getBlockState(b.offset(x, y, BACK - 1)).isAir()) put(l, b, x, y, BACK - 1, Blocks.LIGHT.defaultBlockState()); put(l, b, x, y, BACK + 2, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        }
        for (int[] w : new int[][]{{-4, 5, 0}, {4, 5, 9}, {-7, 5, 34}, {7, 5, 45}, {-14, 8, 48}, {14, 8, 83}, {5, 4, 21}, {-5, 4, 28}}) if (in(w[0], w[1], w[2])) put(l, b, w[0], w[1], w[2], Blocks.COBWEB.defaultBlockState());
        for (int[] s : new int[][]{{-4, 1, 1}, {4, 1, 5}, {-6, 1, 39}, {-13, 1, 57}, {13, 1, 69}, {12, 1, 82}}) put(l, b, s[0], s[1], s[2], (s[2] % 3 == 0 ? Blocks.BONE_BLOCK : Blocks.SKELETON_SKULL).defaultBlockState());
        gate(l, b, 0);
    }

    private static void put(ServerLevel l, BlockPos b, int x, int y, int z, BlockState s) { l.setBlock(b.offset(x, y, z), s, 2 | 16); }
    private static BlockState stairs(Direction to) { return Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, to); }
    private static BlockState flame(int n) { return Blocks.RED_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, n).setValue(CandleBlock.LIT, true); }
    private static void candles(ServerLevel l, BlockPos b, int x, int y, int z, int n) { put(l, b, x, y, z, Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState()); put(l, b, x, y + 1, z, flame(n)); }
    private static int[] pillarAt(int i) { return new int[]{i % 2 == 0 ? -8 : 8, 53 + i / 2 * 7}; }
    private static void pillar(ServerLevel l, BlockPos b, int i) {
        int[] q = pillarAt(i);
        for (int y = 1; y <= 14; y++) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            int far = Math.abs(dx) + Math.abs(dz);
            if (!in(q[0] + dx, y, q[1] + dz) || far > (y == 1 || y >= 12 ? 2 : 0)) continue;
            put(l, b, q[0] + dx, y, q[1] + dz, far == 0 ? (y % 4 == 0 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BASALT).defaultBlockState() : far == 1 ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState() : Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
        }
    }
    /** Ґрати: up — скільки рядів уже піднято, 0..5. */
    private static void gate(ServerLevel l, BlockPos b, int up) {
        for (int x = -2; x <= 2; x++) for (int y = 1; y <= 5; y++) if (in(x, y, DOOR)) put(l, b, x, y, DOOR, y <= up ? Blocks.AIR.defaultBlockState() : Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true));
    }
    private static BlockPos bowl(int i) { return new BlockPos(-4 + 4 * i, 1, i == 1 ? 38 : 41); }
    /** Свічки зали гаснуть або спалахують. */
    private static void light(ServerLevel l, BlockPos b, boolean on) {
        for (int x = -13; x <= 13; x++) for (int z = DOOR + 2; z < BACK; z++) for (int y : new int[]{2, 4, 10}) {
            BlockPos at = b.offset(x, y, z);
            BlockState s = l.getBlockState(at);
            if (s.is(Blocks.RED_CANDLE) && s.getValue(CandleBlock.LIT) != on) l.setBlock(at, s.setValue(CandleBlock.LIT, on), 3);
        }
    }

    // ── вхід і вихід ───────────────────────────────────────────────────────

    static void enter(ServerPlayer p, CompoundTag d) {
        ServerLevel l = p.server.getLevel(Trials.VOID);
        BlockPos b = base(p);
        l.getChunk(b);
        build(l, b);
        if (!d.contains("home")) {
            CompoundTag h = new CompoundTag();
            h.putString("d", p.level().dimension().location().toString());
            h.putDouble("x", p.getX()); h.putDouble("y", p.getY()); h.putDouble("z", p.getZ());
            d.put("home", h);
        }
        d.putInt("crypt", INSIDE);
        d.putInt("lost", 0);
        boolean door = d.getBoolean("door");
        d.remove("fight"); d.remove("boss"); d.remove("move"); d.remove("phase"); d.remove("pillars"); d.remove("spikes"); d.remove("scene");
        if (door) gate(l, b, 5);
        Vec3 at = b.offset(0, 1, door ? 40 : 3).getBottomCenter();
        p.teleportTo(l, at.x, at.y, at.z, 0, 0);
        p.resetFallDistance();
        Look.show(p, Look.on(Look.ENTERED, p));
        l.playSound(null, p.blockPosition(), SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 1, .6f);
        step(p, door ? "crypt.again" : "crypt.in");
    }

    /** Спроба скінчилася: повертає туди, де стояла домовина. */
    static void leave(ServerPlayer p, CompoundTag d) {
        if (!d.contains("home") || p.level().dimension() != Trials.VOID) return;
        CompoundTag h = d.getCompound("home");
        ServerLevel to = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(h.getString("d"))));
        p.teleportTo(to == null ? p.server.overworld() : to, h.getDouble("x"), h.getDouble("y"), h.getDouble("z"), p.getYRot(), p.getXRot());
        p.resetFallDistance();
        Look.show(p, Look.on(Look.ENTERED, p));
    }

    /** Домовина стоїть на печаті; за три секунди печать відчиняє сходи вниз, гравець має зійти. */
    static void above(ServerPlayer p, CompoundTag d) {
        int s = d.getInt("scene") + 1;
        d.putInt("scene", s);
        BlockPos at = BlockPos.of(d.getLong("at"));
        float face = d.getFloat("face");
        Look.show(p, Look.at(Look.SEALED, at).yaw(face).age(s * 20));
        ServerLevel l = p.serverLevel();
        if (s == 1) l.playSound(null, at, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1, .5f);
        if (s == 3) { l.playSound(null, at, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1.5f, .5f); l.playSound(null, at, SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 2, .5f); d.putInt("crypt", OPEN); step(p, "crypt.open"); }
        if (p.level().dimension() != Level.OVERWORLD || p.position().distanceTo(at.getCenter()) > 128) { d.putInt("lost", d.getInt("lost") + 1); if (d.getInt("lost") > 30) fail(p, "fled"); }
        else d.putInt("lost", 0);
    }

    /** Де на поверхні сходи: два блоки перед домовиною. */
    private static Vec3 hole(CompoundTag d) { return BlockPos.of(d.getLong("at")).getBottomCenter().add(Vec3.directionFromRotation(0, d.getFloat("face")).scale(2.4)); }

    // ── щосекунди ──────────────────────────────────────────────────────────

    static Mob boss(ServerPlayer p, CompoundTag d) { return d.hasUUID("boss") && p.serverLevel().getEntity(d.getUUID("boss")) instanceof Mob m && m.isAlive() ? m : null; }
    private static List<Mob> guards(ServerPlayer p) { return p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(60), m -> m.isAlive() && mine(m, p) && m.getPersistentData().contains("rasy_guard")); }

    static void second(ServerPlayer p, CompoundTag d) {
        if (d.getInt("crypt") == REST) {
            int s = d.getInt("after") + 1;
            d.putInt("after", s);
            if (s == 7) complete(p);
            return;
        }
        if (!here(p)) {                                                   // загинув і ожив удома: склеп чекає біля ґрат
            int s = d.getInt("again") + 1;
            d.putInt("again", s);
            if (p.isAlive() && s >= 3) { d.remove("again"); guards(p).forEach(Entity::discard); enter(p, d); }
            return;
        }
        ServerLevel l = p.serverLevel();
        BlockPos b = base(p);
        double z = p.getZ() - b.getZ();
        List<Look> all = new ArrayList<>();
        int woken = d.getInt("woken"), bowls = d.getInt("bowls");
        // варта прокидається, коли повз неї йдуть: спершу зривається віко, за секунду виходить вартовий; поки чаші порожні, підіймається знову
        if (!d.getBoolean("door")) {
            int up = d.getInt("rising");
            d.putInt("rising", 0);
            for (int i = 0; i < 6; i++) if ((up & 1 << i) != 0) wake(p, i);
            for (int i = 0; i < 6; i++) if ((woken & 1 << i) == 0 && z > NICHES[i / 2] - (i % 2 == 0 ? 3 : 0)) { woken |= 1 << i; creak(p, d, i); }
            d.putInt("woken", woken);
            if (woken == 63 && d.getInt("rising") == 0 && guards(p).isEmpty()) { int w = d.getInt("wait") + 1; d.putInt("wait", w); if (w > 5) { d.putInt("wait", 0); creak(p, d, 4); creak(p, d, 5); } }
        }
        for (int i = 0; i < 6; i++) if (Math.abs(NICHES[i / 2] - z) < 40) all.add(Look.at(Look.NICHE, b.offset(i % 2 == 0 ? -5 : 5, 1, NICHES[i / 2])).yaw(i % 2 == 0 ? -90 : 90).n(i).v((woken & 1 << i) != 0 ? 1 : 0, 0));
        for (int i = 0; i < 3; i++) all.add(Look.at(Look.BOWL, b.offset(bowl(i)).above()).n(i).v(i < bowls ? 1 : 0, 0));
        Mob m = boss(p, d);
        if (d.getBoolean("fight") && m == null) { int lost = d.getInt("lost") + 1; d.putInt("lost", lost); if (lost > 4) { d.remove("fight"); d.remove("scene"); } }
        if (d.getBoolean("door") && !d.getBoolean("fight") && z > DOOR + 5) { gate(l, b, 0); l.playSound(null, b.offset(0, 2, DOOR), SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 2, .5f); summon(p, d); m = boss(p, d); }
        if (d.getBoolean("fight")) fight(p, d, m, all);
        Look.show(p, all);
    }

    private static void creak(ServerPlayer p, CompoundTag d, int i) {
        BlockPos at = base(p).offset(i % 2 == 0 ? -5 : 5, 1, NICHES[i / 2]);
        d.putInt("rising", d.getInt("rising") | 1 << i);
        Look.show(p, Look.at(Look.CREAK, at).n(i));
        p.serverLevel().playSound(null, at, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, .8f, .6f);
    }

    private static void wake(ServerPlayer p, int i) {
        BlockPos at = base(p).offset(i % 2 == 0 ? -4 : 4, 1, NICHES[i / 2]);
        Mob m = body(p, at, 26, 6, .27, t("crypt.guard"));
        m.getPersistentData().putInt(GUISE, 5);
        m.getPersistentData().putBoolean("rasy_guard", true);
        p.serverLevel().addFreshEntity(own(m, p));
        m.setTarget(p);
        turn(m, p.position());
        p.serverLevel().playSound(null, at, SoundEvents.SKELETON_AMBIENT, SoundSource.HOSTILE, 1, .5f);
    }

    private static Mob body(ServerPlayer p, BlockPos at, double hp, double damage, double speed, net.minecraft.network.chat.Component name) {
        Mob m = EntityType.VINDICATOR.create(p.serverLevel());
        m.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 180, 0);
        m.setCustomName(name);
        m.setPersistenceRequired();
        m.setSilent(true);
        Run.set(m, Attributes.MAX_HEALTH, hp); m.setHealth((float) hp);
        Run.set(m, Attributes.ATTACK_DAMAGE, damage);
        Run.set(m, Attributes.MOVEMENT_SPEED, speed);
        Run.set(m, Attributes.FOLLOW_RANGE, 64);
        return m;
    }

    /** Вартового висушено Променем: його кров тече в чашу. */
    static void drained(ServerPlayer p, CompoundTag d, LivingEntity dead, boolean ray) {
        if (d.getBoolean("door")) return;
        int n = d.getInt("bowls");
        if (!ray) { if (d.getInt("seen") == 0) { d.putInt("seen", 1); note(p, "crypt.need_ray"); } return; }
        BlockPos b = base(p);
        Vec3 to = b.offset(bowl(Math.min(n, 2))).above().getCenter().subtract(dead.position());
        Look.show(p, new Look(Look.BLED, -1, dead.position().add(0, 1, 0), (float) to.y, (float) to.x, (float) to.z, n, 0));
        p.serverLevel().playSound(null, dead.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1, .5f);
        d.putInt("bowls", ++n);
        if (n < 3) { step(p, "crypt.bowl", n); return; }
        d.putBoolean("door", true);
        d.putInt("lift", 100);
        step(p, "crypt.door");
        guards(p).forEach(m -> vanish(p, m));
    }

    // ── Предок ─────────────────────────────────────────────────────────────

    private static void summon(ServerPlayer p, CompoundTag d) {
        BlockPos b = base(p), at = b.offset(TOMB);
        Mob m = body(p, at, HEALTH, 9, .29, t("ancestor"));
        m.moveTo(at.getX() + .5, at.getY(), at.getZ() - 1.4, 180, 0); m.setYBodyRot(180); m.setYHeadRot(180);
        Run.set(m, Attributes.KNOCKBACK_RESISTANCE, 1);
        Run.set(m, Attributes.SCALE, 1.55);
        m.setNoAi(true);
        m.setInvulnerable(true);
        p.serverLevel().addFreshEntity(own(m, p));
        for (int i = 0; i < 8; i++) pillar(p.serverLevel(), b, i);
        light(p.serverLevel(), b, true);
        d.putUUID("boss", m.getUUID());
        d.putBoolean("fight", true);
        d.putInt("phase", 1); d.putInt("scene", 0); d.putInt("lost", 0); d.putInt("pillars", 0); d.remove("move"); d.remove("spikes");
        step(p, "road.rise");
    }

    private static final int SCENE = 9;

    private static void fight(ServerPlayer p, CompoundTag d, Mob m, List<Look> all) {
        int s = d.getInt("scene") + 1;
        d.putInt("scene", s);
        BlockPos at = base(p).offset(TOMB);
        ServerLevel l = p.serverLevel();
        if (s < SCENE + 6) all.add(Look.at(Look.COFFIN, at).yaw(180).age(s * 20));
        if (m == null) return;
        d.putInt("lost", 0);
        all.add(Look.on(Look.ANCESTOR, m).n(s < SCENE ? 0 : d.getInt("phase")).v(m.getHealth() / m.getMaxHealth(), 0).age(s * 20));
        bar(p, t("ancestor"), m.getHealth() / m.getMaxHealth());
        if (s >= SCENE && m.getTarget() == null && !p.isCreative()) m.setTarget(p);
        switch (s) {
            case 1 -> l.playSound(null, at, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.HOSTILE, 1, .5f);
            case 3 -> { l.playSound(null, at, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 2, .5f); l.playSound(null, at, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.HOSTILE, 3, .5f); }
            case 4, 6 -> { l.playSound(null, at, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.HOSTILE, 3, s == 4 ? .6f : .5f); l.playSound(null, at, SoundEvents.BAT_TAKEOFF, SoundSource.HOSTILE, 1, .6f); }
            case SCENE -> { l.playSound(null, at, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1, .7f); m.setNoAi(false); m.setInvulnerable(false); m.setTarget(p); d.putInt("wait", 40); }
            default -> { }
        }
    }

    private static Vec3 flat(Vec3 v) { return new Vec3(v.x, 0, v.z); }
    private static void turn(Entity m, Vec3 to) { Vec3 d = to.subtract(m.position()); float y = (float) Math.toDegrees(Math.atan2(-d.x, d.z)); m.setYRot(y); m.setYBodyRot(y); m.setYHeadRot(y); }
    /** Укус Предка вертає йому частину крові. */
    private static void hurt(ServerPlayer p, Mob m, float n) { if (p.hurt(p.damageSources().mobAttack(m), n)) { m.heal(5); Look.show(p, Look.on(Look.SIPPED, m)); } }

    static void tick(ServerPlayer p, CompoundTag d) {
        if (d.getInt("crypt") == OPEN) { if (p.level().dimension() == Level.OVERWORLD && p.position().distanceTo(hole(d)) < 1.3) enter(p, d); return; }
        if (d.getInt("crypt") != INSIDE || !here(p)) return;
        ServerLevel l = p.serverLevel();
        BlockPos b = base(p);
        int lift = d.getInt("lift");
        if (lift > 0) {                                                  // ґрати повзуть угору
            d.putInt("lift", --lift);
            if (lift % 14 == 0 && lift <= 56) { gate(l, b, 5 - lift / 14); l.playSound(null, b.offset(0, 3, DOOR), SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 2, .5f); }
        }
        if (p.getY() < b.getY() - 4) { p.teleportTo(b.getX() + .5, b.getY() + 1, b.getZ() + 40.5); p.resetFallDistance(); }
        spikes(p, d);
        Mob m = boss(p, d);
        if (m == null || !d.getBoolean("fight") || d.getInt("scene") < SCENE) return;
        Vec3 mid = b.offset(0, 1, 64).getBottomCenter();
        if (d.getInt("phase") == 1 && (m.getY() < b.getY() || m.getZ() < b.getZ() + DOOR + 2 || Math.abs(m.getX() - b.getX()) > WIDE + 1)) m.teleportTo(mid.x, mid.y, mid.z);
        if (!d.contains("move")) {
            if (d.getInt("phase") == 2) hover(p, d, m, mid);
            int w = d.getInt("wait") - 1;
            d.putInt("wait", w);
            if (d.getInt("phase") == 1 && m.getHealth() < m.getMaxHealth() * .45) cast(p, d, m, MORPH);
            else if (w <= 0 && p.isAlive()) cast(p, d, m, next(p, d, m));
            return;
        }
        int t = d.getInt("t") + 1;
        d.putInt("t", t);
        if (run(p, d, m, d.getInt("move"), t, b, mid)) { d.remove("move"); if (d.getInt("phase") == 1) m.setNoAi(false); d.putInt("wait", d.getInt("phase") == 1 ? 46 : 34); }
    }

    private static int next(ServerPlayer p, CompoundTag d, Mob m) {
        int k = d.getInt("turn");
        d.putInt("turn", k + 1);
        if (d.getInt("phase") == 2) return new int[]{DIVE, SCREAM, DIVE, SPIKES}[k % 4];
        if (k % 2 == 0) return flat(p.position().subtract(m.position())).length() < 5.5 ? SCYTHE : SPIKES;
        return k % 4 == 1 ? WALL : VANISH;
    }

    public static void cast(ServerPlayer p, CompoundTag d, Mob m, int move) {
        d.putInt("move", move); d.putInt("t", 0); d.putInt("hop", 0);
        m.setNoAi(true);
        m.getNavigation().stop();
        turn(m, p.position());
        Vec3 to = flat(p.position().subtract(m.position())).normalize();
        Look c = Look.on(Look.ANCIENT, m).n(move);
        ServerLevel l = p.serverLevel();
        switch (move) {
            case WALL -> {
                boolean z = Math.abs(to.z) >= Math.abs(to.x);
                Vec3 dir = z ? new Vec3(0, 0, Math.signum(to.z)) : new Vec3(Math.signum(to.x), 0, 0);
                BlockPos b = base(p);
                double side = z ? p.getX() - b.getX() - .5 : p.getZ() - b.getZ() - 66, gap = Mth.clamp(side + (p.getRandom().nextBoolean() ? 1 : -1) * (3 + p.getRandom().nextDouble() * 3), -11, 11);
                Vec3 at = z ? new Vec3(b.getX() + .5, b.getY() + 1, m.getZ()) : new Vec3(m.getX(), b.getY() + 1, b.getZ() + 66);
                d.putDouble("fx", z ? at.z : at.x); d.putDouble("fz", z ? dir.z : dir.x); d.putDouble("gap", gap); d.putBoolean("axis", z);
                c = c.at(at).yaw(Math.toDegrees(Math.atan2(-dir.x, dir.z))).v(gap, z ? 15 : 18);
                l.playSound(null, m.blockPosition(), SoundEvents.BAT_AMBIENT, SoundSource.HOSTILE, 2, .5f);
            }
            case VANISH -> { light(l, base(p), false); p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 70, 0, false, false)); l.playSound(null, m.blockPosition(), SoundEvents.CANDLE_EXTINGUISH, SoundSource.HOSTILE, 3, .5f); }
            case DIVE -> {
                Vec3 end = p.position().add(to.scale(3.5));
                d.putDouble("fx", end.x); d.putDouble("fz", end.z);
                c = c.at(new Vec3(end.x, base(p).getY() + 1.05, end.z)).v(m.getX() - end.x, m.getZ() - end.z);
                l.playSound(null, m.blockPosition(), SoundEvents.PHANTOM_SWOOP, SoundSource.HOSTILE, 3, .5f);
            }
            case MORPH -> { m.setInvulnerable(true); step(p, "crypt.beast"); l.playSound(null, m.blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 2, 1.2f); }
            case SCREAM -> l.playSound(null, m.blockPosition(), SoundEvents.WARDEN_LISTENING_ANGRY, SoundSource.HOSTILE, 2, .7f);
            default -> l.playSound(null, m.blockPosition(), SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.HOSTILE, 1.6f, .6f);
        }
        Look.show(p, c);
    }

    /** Кажан кружляє над залою. */
    private static void hover(ServerPlayer p, CompoundTag d, Mob m, Vec3 mid) {
        double a = p.tickCount * .035;
        Vec3 to = mid.add(Math.cos(a) * 8, 3.2 + Math.sin(a * 3) * .5, Math.sin(a) * 9), go = to.subtract(m.position());
        m.setPos(m.position().add(go.length() > .38 ? go.normalize().scale(.38) : go));
        turn(m, p.position());
    }

    /** Криваві шипи: спершу калюжа, за мить удар із землі. */
    private static void spike(ServerPlayer p, CompoundTag d, Vec3 at, int ticks) {
        CompoundTag c = new CompoundTag();
        double y = base(p).getY() + 1;
        c.putDouble("x", at.x); c.putDouble("z", at.z); c.putInt("t", ticks);
        if (!d.contains("spikes")) d.put("spikes", new ListTag());
        d.getList("spikes", Tag.TAG_COMPOUND).add(c);
        Look.show(p, Look.at(Look.SPIKED, new Vec3(at.x, y, at.z)).n(ticks));
    }

    private static void spikes(ServerPlayer p, CompoundTag d) {
        ListTag all = d.getList("spikes", Tag.TAG_COMPOUND);
        Mob m = boss(p, d);
        for (int i = all.size() - 1; i >= 0; i--) {
            CompoundTag c = all.getCompound(i);
            c.putInt("t", c.getInt("t") - 1);
            if (c.getInt("t") > 0) continue;
            all.remove(i);
            Vec3 at = new Vec3(c.getDouble("x"), 0, c.getDouble("z"));
            p.serverLevel().playSound(null, BlockPos.containing(at.x, p.getY(), at.z), SoundEvents.POINTED_DRIPSTONE_LAND, SoundSource.HOSTILE, 1.2f, .7f);
            if (m != null && flat(p.position()).distanceTo(at) < 1.35 && p.getY() - base(p).getY() < 3.6) hurt(p, m, 8);
        }
    }

    /** Такт прийому; true — скінчився. */
    private static boolean run(ServerPlayer p, CompoundTag d, Mob m, int move, int t, BlockPos b, Vec3 mid) {
        ServerLevel l = p.serverLevel();
        Vec3 to = flat(p.position().subtract(m.position()));
        double far = to.length(), high = p.getY() - b.getY() - 1;
        switch (move) {
            case SCYTHE -> {                                             // коса з плаща йде на рівні грудей: треба присісти
                if (t == 18) l.playSound(null, m.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 2, .4f);
                if (t >= 19 && t <= 24 && d.getInt("hop") == 0 && far < 5.6 && !p.isCrouching() && high < 1.7) { d.putInt("hop", 1); hurt(p, m, 9); p.setDeltaMovement(to.normalize().scale(.9).add(0, .35, 0)); p.hurtMarked = true; }
                return t >= 34;
            }
            case SPIKES -> {
                if (t >= 14 && t < 50 && t % 6 == 2) spike(p, d, p.position().add(p.getKnownMovement().multiply(7, 0, 7)), 16);
                return t >= 58;
            }
            case WALL -> {
                if (t < 16) return false;
                boolean z = d.getBoolean("axis");
                double at = d.getDouble("fx") + d.getDouble("fz") * (t - 16) * .42, me = z ? p.getZ() : p.getX(), side = z ? p.getX() - b.getX() - .5 : p.getZ() - b.getZ() - 66;
                if (d.getInt("hop") == 0 && Math.abs(me - at) < .5 && Math.abs(side - d.getDouble("gap")) > 1.5) { d.putInt("hop", 1); hurt(p, m, 7); }
                if (t % 6 == 0) l.playSound(null, p.blockPosition(), SoundEvents.BAT_LOOP, SoundSource.HOSTILE, .5f, .8f);
                return t >= 90;
            }
            case VANISH -> {
                if (t == 30) {
                    Vec3 back = p.position().subtract(flat(p.getLookAngle()).normalize().scale(2.4));
                    if (!in((int) Math.floor(back.x) - b.getX(), 1, (int) Math.floor(back.z) - b.getZ()) || back.z < b.getZ() + DOOR + 2) back = p.position().add(flat(mid.subtract(p.position())).normalize().scale(2.2));
                    m.teleportTo(back.x, b.getY() + 1, back.z);
                    turn(m, p.position());
                    Look.show(p, Look.on(Look.ANCIENT, m).n(STRIKE));
                    l.playSound(null, m.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 3, .5f);
                }
                if (t == 46) { l.playSound(null, m.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.HOSTILE, 2, .5f); if (far < 3.6 && high < 2) hurt(p, m, 11); }
                if (t == 58) { light(l, b, true); l.playSound(null, m.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1, 1.4f); }
                return t >= 62;
            }
            case MORPH -> {
                if (t == 30) { d.putInt("phase", 2); Run.set(m, Attributes.SCALE, 1.9); m.setNoGravity(true); Look.show(p, Look.on(Look.ANCESTOR, m).n(2).v(m.getHealth() / m.getMaxHealth(), 0)); }
                if (t > 30) hover(p, d, m, mid);
                if (t >= 60) m.setInvulnerable(false);
                return t >= 60;
            }
            case DIVE -> {
                if (t < 24) { m.setPos(m.getX(), Math.min(b.getY() + 6, m.getY() + .1), m.getZ()); return false; }
                Vec3 end = new Vec3(d.getDouble("fx"), b.getY() + 1, d.getDouble("fz")), go = end.subtract(m.position());
                for (int i = 0; i < 8; i++) {                            // врізався в колону: вона падає, а йому боляче
                    int[] q = pillarAt(i);
                    if ((d.getInt("pillars") & 1 << i) == 0 && Math.hypot(m.getX() - b.getX() - q[0] - .5, m.getZ() - b.getZ() - q[1] - .5) < 1.7) {
                        d.putInt("pillars", d.getInt("pillars") | 1 << i);
                        for (int y = 1; y <= 14; y++) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) { BlockPos k = b.offset(q[0] + dx, y, q[1] + dz); BlockState s = l.getBlockState(k); if (s.isAir() || !in(q[0] + dx, y, q[1] + dz)) continue; if (y < 7) l.levelEvent(2001, k, Block.getId(s)); l.setBlock(k, Blocks.AIR.defaultBlockState(), 2 | 16); }
                        l.playSound(null, m.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2, .6f);
                        m.setHealth(Math.max(1, m.getHealth() - m.getMaxHealth() * .1f));
                        Look.show(p, Look.on(Look.SHAKE, p).v(.8, 0));
                        step(p, "crypt.pillar");
                        cast(p, d, m, STUN);
                        return false;
                    }
                }
                if (d.getInt("hop") == 0 && m.position().add(0, 1, 0).distanceTo(p.position().add(0, 1, 0)) < 2.3) { d.putInt("hop", 1); hurt(p, m, 11); p.setDeltaMovement(go.normalize().scale(1).add(0, .4, 0)); p.hurtMarked = true; }
                if (go.length() > .95) { m.setPos(m.position().add(go.normalize().scale(.95))); return t > 80; }
                if (d.getInt("hop") == 0) { cast(p, d, m, STUN); return false; }       // промахнувся: лежить і його можна бити
                return true;
            }
            case STUN -> { double y = b.getY() + 1; if (m.getY() > y) m.setPos(m.getX(), Math.max(y, m.getY() - .4), m.getZ()); return t >= 60; }
            case SCREAM -> {
                if (t < 20) { m.setPos(m.position().add(mid.add(0, 1.4, 0).subtract(m.position()).scale(.12))); turn(m, p.position()); return false; }
                if ((t - 20) % 16 == 0 && t < 60) l.playSound(null, m.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1.4f, 1.6f);
                for (int i = 0; i < 3; i++) { double r = (t - 20 - i * 16) * .5; if (r > 0 && (d.getInt("hop") & 1 << i) == 0 && Math.abs(far - r) < .6 && high < .7) { d.putInt("hop", d.getInt("hop") | 1 << i); hurt(p, m, 6); } }
                return t >= 96;
            }
            default -> { return true; }
        }
    }

    /** Предка здолано: він знову людина, кладе корону й розсипається. */
    static void won(ServerPlayer p, CompoundTag d, LivingEntity dead) {
        d.putInt("crypt", REST);
        d.remove("spikes");
        BlockPos b = base(p);
        Look.show(p, new Look(Look.KNEEL, -1, new Vec3(dead.getX(), b.getY() + 1, dead.getZ()), dead.yBodyRot, 0, 0, 0, 0));
        light(p.serverLevel(), b, true);
        p.serverLevel().playSound(null, dead.blockPosition(), SoundEvents.BAT_TAKEOFF, SoundSource.HOSTILE, 2, .5f);
        bar(p, null, 0);
        step(p, "crypt.rest");
    }
}
