package ua.rasy.folk;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import ua.rasy.*;

/**
 * Політ власним кораблем: сервер веде невидиму підставку з гравцем, корабель малює клієнт.
 * W — летіти туди, куди дивишся, S — гальмо, A і D — вбік. Об землю й скелі на швидкості корабель тріщить.
 */
public abstract class Sail extends Stage {
    public static final double TOP = .9;
    protected final int hull;

    /** hull — скільки ударів витримає корабель. */
    protected Sail(int hull) { this.hull = hull; }

    /** Щотакту польоту. */
    protected void fly(Run r) {}
    /** Щосекунди. */
    protected void watch(Run r) {}

    public static Vec3 pos(Run r) { return get(r.s(), ""); }
    public static Vec3 speed(Run r) { return get(r.s(), "v"); }
    protected static Vec3 get(CompoundTag s, String k) { return new Vec3(s.getDouble(k + "x"), s.getDouble(k + "y"), s.getDouble(k + "z")); }
    protected static void put(CompoundTag s, String k, Vec3 v) { s.putDouble(k + "x", v.x); s.putDouble(k + "y", v.y); s.putDouble(k + "z", v.z); }
    /** Чи стоїть корабель на землі. */
    public static boolean landed(Run r) { return r.s().getBoolean("ground"); }
    protected int left(Run r) { return r.s().getInt("hull"); }
    protected ArmorStand seat(Run r) { return r.entity("seat") instanceof ArmorStand a ? a : null; }

    @Override
    protected void begin(Run r) {
        CompoundTag s = r.s();
        put(s, "", r.p.position());
        s.putInt("hull", hull);
        s.putInt("off", 26);
        s.putFloat("yaw", r.p.getYRot());
        s.putString("dim", r.l().dimension().location().toString());
    }

    private static boolean solid(ServerLevel l, Vec3 at) { BlockPos b = BlockPos.containing(at); return !l.getBlockState(b).getCollisionShape(l, b).isEmpty() || !l.getFluidState(b).isEmpty(); }

    @Override
    protected final void tick(Run r) {
        CompoundTag s = r.s();
        if (!s.contains("hull") || !s.getString("dim").equals(r.l().dimension().location().toString())) return;
        Vec3 at = pos(r), v = speed(r);
        ArmorStand a = Ride.chair(r, at, s.getFloat("yaw"));
        boolean on = r.p.getVehicle() == a;
        if (on) {
            s.putInt("off", 0);
            Vec3 look = r.p.getLookAngle(), side = new Vec3(look.z, 0, -look.x).normalize();
            Vec3 want = r.p.zza > 0 ? look.scale(TOP) : r.p.zza < 0 ? Vec3.ZERO : v.scale(.96);
            want = want.add(side.scale(Math.signum(r.p.xxa) * .45));
            v = v.add(want.subtract(v).scale(r.p.zza < 0 ? .12 : .07));
            float turn = Mth.wrapDegrees(r.p.getYRot() - s.getFloat("yaw"));
            s.putFloat("yaw", s.getFloat("yaw") + Mth.clamp(turn * .12f, -5, 5));
            s.putFloat("bank", turn);
        } else {                                                        // випав за борт: корабель підхоплює
            v = v.scale(.85);
            s.putInt("off", s.getInt("off") + 1);
            if (s.getInt("off") > 25 && r.p.isAlive() && !(r.p.isShiftKeyDown() && landed(r))) {
                if (r.p.distanceTo(a) > 5) r.p.teleportTo(a.getX(), a.getY(), a.getZ());
                r.p.startRiding(a, true);
            }
        }
        Vec3 flat = new Vec3(v.x, 0, v.z);
        Vec3 nose = flat.lengthSqr() < 1e-4 ? Vec3.ZERO : flat.normalize().scale(1.4);
        if (!r.l().isLoaded(BlockPos.containing(at.add(flat.scale(18))))) { v = Vec3.ZERO; flat = Vec3.ZERO; }
        if (solid(r.l(), at.add(flat).add(nose).add(0, .3, 0)) || solid(r.l(), at.add(flat).add(nose).add(0, 1.6, 0))) {
            if (flat.length() > .35) crash(r);
            if (!r.s().contains("hull")) return;
            v = new Vec3(-v.x * .4, Math.max(.05, v.y), -v.z * .4);
        }
        boolean down = v.y <= .02 && solid(r.l(), at.add(0, v.y - .08, 0));
        if (down) {
            if (v.y < -.42) crash(r);
            if (!r.s().contains("hull")) return;
            v = new Vec3(v.x * .8, 0, v.z * .8);
            at = new Vec3(at.x, Math.floor(at.y + .5), at.z);
        }
        s.putBoolean("ground", down);
        at = at.add(v);
        at = new Vec3(at.x, Math.min(at.y, r.l().getMaxBuildHeight() + 60), at.z);
        put(s, "", at); put(s, "v", v);
        a.moveTo(at.x, at.y + .7, at.z, s.getFloat("yaw"), 0);
        r.p.resetFallDistance();
        shots(r);
        if (r.s().contains("hull")) fly(r);
    }

    // ── удари, про які видно заздалегідь ───────────────────────────────────

    /** За ticks тактів удар прийде туди, де корабель буде, якщо не звернути. by — звідки летить, null — з неба. */
    protected void aim(Run r, int cue, int ticks, Entity by) {
        Vec3 to = pos(r).add(speed(r).scale(ticks)).add(0, 1.4, 0);
        CompoundTag c = new CompoundTag();
        put(c, "", to);
        c.putInt("t", ticks);
        if (!r.s().contains("aims")) r.s().put("aims", new ListTag());
        r.s().getList("aims", Tag.TAG_COMPOUND).add(c);
        Entity e = by != null ? by : seat(r);
        if (e != null) Look.show(r.p, Look.on(cue, e).at(to).n(ticks));
    }

    private void shots(Run r) {
        ListTag all = r.s().getList("aims", Tag.TAG_COMPOUND);
        for (int i = all.size() - 1; i >= 0; i--) {
            CompoundTag c = all.getCompound(i);
            c.putInt("t", c.getInt("t") - 1);
            if (c.getInt("t") > 0) continue;
            Vec3 at = get(c, "");
            all.remove(i);
            Look.show(r.p, Look.at(Look.BURST, at));
            if (at.distanceTo(pos(r).add(0, 1.4, 0)) < 4) crash(r);
            if (!r.s().contains("hull")) return;
        }
    }

    /** Корабель дістав: за одну секунду не більш як один удар. */
    protected void crash(Run r) {
        CompoundTag s = r.s();
        if (Run.since(r.p, s, "hurt") < 20) return;
        s.putInt("hurt", r.p.tickCount);
        s.putInt("hull", left(r) - 1);
        Look.show(r.p, Look.at(Look.SPLINTER, pos(r)));
        if (left(r) <= 0) r.broken("wrecked");
    }

    @Override
    protected final void second(Run r) {
        CompoundTag s = r.s();
        if (!s.contains("hull") || !s.getString("dim").equals(r.l().dimension().location().toString())) return;
        ArmorStand a = seat(r);
        if (a != null) Look.show(r.p, Look.on(Look.SHIP, a).yaw(s.getFloat("yaw")).v(left(r) / (double) hull, speed(r).length() / TOP).n(style(r)));
        watch(r);
    }

    /** Що ще показати на кораблі: 1 — хмарка на щоглі, 2 — буря. */
    protected int style(Run r) { return 0; }

    @Override
    protected void end(Run r) {
        r.p.stopRiding();
        if (r.entity("seat") != null) r.entity("seat").discard();
        r.each(120, r::vanish);
        if (!r.p.onGround() && !landed(r)) r.effect(MobEffects.SLOW_FALLING, 40, 0);
    }
    @Override protected BlockPos place(Run r) { return BlockPos.containing(pos(r)); }
    @Override protected void back(Run r) { put(r.s(), "v", Vec3.ZERO); r.s().putInt("hull", Math.max(left(r), (hull + 1) / 2)); r.s().putInt("off", 26); r.s().remove("aims"); }
    @Override protected int fights(Run r) { return deadly ? 1 : 0; }
}
