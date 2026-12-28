package ua.rasy.folk;

import java.util.*;
import java.util.function.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import ua.rasy.*;

/**
 * Поїздка власним потягом: колію, паровоз і вагони малює клієнт, а сервер веде вздовж неї невидиму підставку з гравцем.
 * W — швидше, S — гальмо, A і D — нахил. Колія лягає на землю сама, у світі {@link Trials#VOID} висить у порожнечі.
 */
public class Ride extends Stage {
    public static final double TOP = .55;
    private final int length, cars;
    private boolean empty, clean;
    private int halts;
    private BiConsumer<Run, Integer> halt = (r, i) -> {};
    private Consumer<Run> each = r -> {}, start = r -> {};
    private double rival;
    private int barrels;

    public Ride(int length, int cars) { this.length = length; this.cars = cars; }

    /** У світі порожнечі, а не на землі. */
    public Ride empty() { empty = true; return this; }
    /** Стати не можна. */
    public Ride clean() { clean = true; return this; }
    /** Стільки зупинок дорогою; потяг рушає далі, щойно ворогів квесту не лишилося. */
    public Ride halts(int n, BiConsumer<Run, Integer> f) { halts = n; halt = f; return this; }
    public Ride each(Consumer<Run> f) { each = f; return this; }
    public Ride start(Consumer<Run> f) { start = f; return this; }
    /** Попереду їде інший потяг із такою швидкістю; його треба наздогнати до кінця колії. */
    public Ride chase(double speed) { rival = speed; return this; }
    /** Діжки на колії кожні стільки блоків: треба хилитися від них. */
    public Ride barrels(int every) { barrels = every; return this; }

    // ── колія ──────────────────────────────────────────────────────────────

    private static double wave(double d) { return Math.sin(d / 46) * 9 * Math.min(1, d / 60) + Math.sin(d / 19) * 2.2 * Math.min(1, d / 40); }

    /** Де колія через d блоків шляху, без висоти. */
    private Vec3 flat(CompoundTag s, double d) {
        double a = s.getDouble("a"), w = wave(d);
        return new Vec3(s.getDouble("x") + Math.cos(a) * d - Math.sin(a) * w, 0, s.getDouble("z") + Math.sin(a) * d + Math.cos(a) * w);
    }

    private double y(CompoundTag s, double d) {
        int[] h = s.getIntArray("h");
        if (h.length == 0) return s.getDouble("y");
        int i = Mth.clamp((int) d, 0, h.length - 1), j = Math.min(i + 1, h.length - 1);
        return Mth.lerp(d - Math.floor(d), h[i], h[j]) / 100;
    }

    private Vec3 point(Run r, double d) { return flat(r.s(), d).add(0, y(r.s(), d), 0); }
    /** Куди дивиться колія, у градусах гри. */
    private float yaw(Run r, double d) { Vec3 v = flat(r.s(), d + .5).subtract(flat(r.s(), Math.max(0, d - .5))); return (float) Math.toDegrees(Math.atan2(-v.x, v.z)); }

    /** Продовжує колію, доки землю попереду завантажено; ухил не крутіший за третину блока. */
    private void lay(Run r, int until) {
        CompoundTag s = r.s();
        int[] h = s.getIntArray("h");
        if (h.length > until) return;
        int[] n = Arrays.copyOf(h, Math.min(length + 80, until + 1));
        int i = h.length;
        for (; i < n.length; i++) {
            double base = i == 0 ? s.getDouble("y") : n[i - 1] / 100.0, want = 0;
            if (empty) want = s.getDouble("y") + Math.sin(i / 38.0) * 5 * Math.min(1, i / 50.0);
            else {
                Vec3 at = flat(s, i), on = flat(s, i + 10);
                if (!r.l().isLoaded(BlockPos.containing(at.x, 0, at.z)) || !r.l().isLoaded(BlockPos.containing(on.x, 0, on.z))) break;
                want = Math.max(Site.top(r.l(), Mth.floor(at.x), Mth.floor(at.z)).getY(), Site.top(r.l(), Mth.floor(on.x), Mth.floor(on.z)).getY());
            }
            n[i] = (int) (100 * (i == 0 ? base : base + Mth.clamp(want - base, -.3, .36)));
        }
        s.putIntArray("h", Arrays.copyOf(n, i));
    }

    // ── хід ────────────────────────────────────────────────────────────────

    @Override
    protected void begin(Run r) {
        CompoundTag s = r.s();
        if (empty && r.l().dimension() != Trials.VOID) {
            ServerLevel l = r.p.server.getLevel(Trials.VOID);
            BlockPos at = new BlockPos(Math.floorMod(r.p.getUUID().hashCode(), 900) * 3000, 140, 0);
            l.getChunk(at);
            deck(l, at.below(), 3);
            r.leave(l, at.getBottomCenter());
        }
        double a = Math.toRadians(r.p.getYRot() + 90);
        s.putDouble("a", a); s.putDouble("x", r.p.getX()); s.putDouble("y", r.p.getY()); s.putDouble("z", r.p.getZ());
        s.putString("dim", r.l().dimension().location().toString());
        s.putDouble("front", 60);
        lay(r, 60);
        start.accept(r);
    }

    /** Круглий майданчик станції; у світі квесту його не прибирають. */
    public static void deck(ServerLevel l, BlockPos c, int radius) {
        for (BlockPos at : BlockPos.betweenClosed(c.offset(-radius, 0, -radius), c.offset(radius, 0, radius))) if (at.closerToCenterThan(c.getCenter(), radius + .6))
            l.setBlock(at, (at.closerToCenterThan(c.getCenter(), radius - 1) ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.GILDED_BLACKSTONE).defaultBlockState(), 2);
    }

    /** Місце зупинки i: у світі квесту там майданчик. */
    public BlockPos stop(Run r) { return BlockPos.containing(point(r, r.s().getDouble("d"))); }
    /** Кінець колії, щойно її докладено; null — ще ні. */
    public Look last(Run r) { return r.s().getIntArray("h").length > length + 1 ? Look.at(Look.STATION, point(r, length)).yaw(yaw(r, length)) : null; }
    public static double gone(Run r) { return r.s().getDouble("d"); }
    public static double speed(Run r) { return r.s().getDouble("v"); }
    public static void slow(Run r, double k) { r.s().putDouble("v", speed(r) * k); }

    private ArmorStand seat(Run r) { return chair(r, point(r, gone(r)), yaw(r, gone(r))); }

    /** Невидима підставка, на якій сидить гравець; усе довкола неї малює клієнт. */
    static ArmorStand chair(Run r, Vec3 at, float yaw) {
        if (r.entity("seat") instanceof ArmorStand a) return a;
        ArmorStand a = EntityType.ARMOR_STAND.create(r.l());
        CompoundTag c = new CompoundTag();
        c.putBoolean("Marker", true); c.putBoolean("Invisible", true); c.putBoolean("NoGravity", true); c.putBoolean("Invulnerable", true);
        a.load(c);
        a.moveTo(at.x, at.y + .7, at.z, yaw, 0);
        r.l().addFreshEntity(Quests.own(a, r.p));
        r.s().putUUID("seat", a.getUUID());
        return a;
    }

    @Override
    protected void tick(Run r) {
        CompoundTag s = r.s();
        if (!s.contains("h") || !s.getString("dim").equals(r.l().dimension().location().toString())) return;
        double d = s.getDouble("d"), v = s.getDouble("v");
        lay(r, (int) d + 48);
        ArmorStand a = seat(r);
        boolean held = s.getBoolean("held"), on = r.p.getVehicle() == a;
        if (!on && !held) {                       // зійшов: потяг чекає, а щойно він поруч, сідає знову
            s.putInt("off", s.getInt("off") + 1);
            v *= .8;
            if (s.getInt("off") > 25 && (empty || r.p.distanceTo(a) < 5) && !r.p.isShiftKeyDown()) { if (r.p.distanceTo(a) > 5) r.p.teleportTo(a.getX(), a.getY(), a.getZ()); r.p.startRiding(a, true); s.putInt("off", 0); }
        } else if (on) {
            s.putInt("off", 0);
            int hot = s.getInt("hot");
            if (hot > 0) s.putInt("hot", hot - 1);
            double top = hot > 0 ? TOP * 1.45 : TOP;
            double was = v;
            if (r.p.zza > 0) v += hot > 0 ? .012 : .006; else if (r.p.zza < 0) v -= .02; else v -= .0008;
            v = Mth.clamp(v, 0, Math.max(top, was - .004));
            double lean = s.getDouble("lean");
            s.putDouble("lean", lean + Mth.clamp(-Math.signum(r.p.xxa) * 1.0 - lean, -.09, .09));
        }
        if (held) v = 0;
        if (s.getIntArray("h").length <= d + 2) v = 0;
        s.putDouble("v", v);
        double to = Math.min(length, d + v);
        s.putDouble("d", to);
        Vec3 at = point(r, to);
        a.moveTo(at.x, at.y + .7, at.z, yaw(r, to), 0);
        r.p.resetFallDistance();
        int[] stops = s.getIntArray("done");
        if (halts > 0 && !held && stops.length < halts && to >= length * (stops.length + 1.0) / (halts + 1)) {
            int i = stops.length;
            s.putIntArray("done", Arrays.copyOf(stops, i + 1));
            s.putBoolean("held", true); s.putDouble("v", 0);
            BlockPos c = stop(r);
            if (empty) deck(r.l(), c.below(), 13);
            r.p.stopRiding();
            r.p.teleportTo(at.x, at.y + .2, at.z);
            r.l().playSound(null, c, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 3, .7f);
            halt.accept(r, i);
            return;
        }
        if (barrels > 0 && Math.floor(to / barrels) > Math.floor(d / barrels)) {
            int i = (int) (to / barrels);
            if (Math.abs(s.getDouble("lean") - side(i)) > .75) { s.putDouble("v", v * .35); Look.show(r.p, Look.at(Look.CRASH, at)); r.note("bump"); }
        }
        if (rival > 0) {
            double f = s.getDouble("front") + rival;
            s.putDouble("front", f);
            if (to > f - 5) { r.next(); return; }
            if (f >= length) { r.broken("outrun"); return; }
        } else if (to >= length) r.next();
    }

    /** З якого боку діжка i: гравець має хилитися в інший. */
    private static double side(int i) { return Pattern.at(i) ? 1 : -1; }
    private static final class Pattern { static boolean at(int i) { return (i * 7 + i / 3) % 2 == 0; } }

    @Override
    protected void second(Run r) {
        CompoundTag s = r.s();
        if (!s.contains("h") || !s.getString("dim").equals(r.l().dimension().location().toString())) return;
        double d = gone(r);
        List<Look> all = new ArrayList<>();
        int h = s.getIntArray("h").length;
        for (int i = Math.max(0, (int) d / 4 * 4 - 16); i <= d + 44 && i + 4 < h && i <= length; i += 4) {
            Vec3 at = point(r, i), on = point(r, i + 4);
            all.add(Look.at(Look.RAIL, at).yaw(yaw(r, i + 2)).v(on.y - at.y, at.subtract(on).horizontalDistance()));
        }
        if (barrels > 0) for (int i = (int) (d / barrels) + 1; i * barrels < d + 44 && i * barrels < h; i++) {
            Vec3 at = point(r, i * barrels);
            all.add(Look.at(Look.BARREL, at).yaw(yaw(r, i * barrels)).n((int) side(i)));
        }
        if (r.entity("seat") != null) all.add(Look.on(Look.TRAIN, r.entity("seat")).yaw(yaw(r, d)).v(speed(r) / TOP, s.getDouble("lean")).n(cars | (s.getInt("hot") > 0 ? 16 : 0)));
        if (rival > 0 && s.getDouble("front") + 6 < h) all.add(Look.at(Look.BANDITS, point(r, s.getDouble("front"))).yaw(yaw(r, s.getDouble("front"))).v(rival * 20, 0).n(1));
        Look.show(r.p, all);
        if (s.getBoolean("held")) {
            s.putInt("wait", s.getInt("wait") + 1);
            if (s.getInt("wait") > 4 && r.mine(64).isEmpty()) { s.putBoolean("held", false); s.putInt("wait", 0); s.putInt("off", 20); r.sound(SoundEvents.BELL_BLOCK, 1.3f); }
        } else if (clean && d > 12) {
            int still = speed(r) < .04 ? s.getInt("still") + 1 : 0;
            s.putInt("still", still);
            if (still > 5) { r.broken("stopped"); return; }
        }
        each.accept(r);
    }

    /** Вугілля в топку. */
    @Override protected void cast(Run r, String what) {
        if (!what.equals("COAL") || !r.s().contains("h")) return;
        r.s().putInt("hot", Math.min(400, r.s().getInt("hot") + 160));
        if (r.entity("seat") != null) Look.show(r.p, Look.at(Look.STOKE, r.entity("seat").position()));
    }

    @Override protected void end(Run r) {
        r.p.stopRiding();
        if (r.entity("seat") != null) r.entity("seat").discard();
        r.each(80, r::vanish);
    }
    @Override protected int have(Run r) { return (int) gone(r); }
    @Override protected int need(Run r) { return length; }
    @Override protected BlockPos place(Run r) { return stop(r); }
    @Override protected int wake() { return 12; }
    @Override protected void back(Run r) { r.s().putDouble("v", 0); r.s().putInt("still", -20); r.s().putInt("off", 20); }
}
