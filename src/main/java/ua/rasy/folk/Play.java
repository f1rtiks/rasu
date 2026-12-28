package ua.rasy.folk;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import ua.rasy.*;

/** Спільне для випробувань: жести істот, напрямки, звук і удар, від якого відлітаєш. */
public abstract class Play {
    protected Play() {}

    /** Невидимий блок, який можна тиснути. */
    public static BlockState mark() { return Rasy.MARK.get().defaultBlockState(); }
    public static void act(Run r, Mob m, int move) { Look.show(r.p, Look.on(Look.ACTED, m).n(move)); }
    public static void noise(Run r, Vec3 at, SoundEvent s, double volume, double pitch) { r.l().playSound(null, BlockPos.containing(at), s, SoundSource.HOSTILE, (float) volume, (float) pitch); }
    public static Vec3 to(Entity a, Vec3 b) { Vec3 f = b.subtract(a.position()).multiply(1, 0, 1); return f.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : f.normalize(); }
    public static void face(Mob m, Vec3 way) { float y = (float) yaw(way); m.setYRot(y); m.yBodyRot = y; m.yHeadRot = y; }
    public static double yaw(Vec3 way) { return Math.toDegrees(Math.atan2(-way.x, way.z)); }
    public static double flat(Vec3 a, Vec3 b) { return Math.hypot(a.x - b.x, a.z - b.z); }
    public static BlockPos near(Run r, double min, double max) { return Site.near(r.l(), r.p.blockPosition(), min, max, r.p.getRandom()); }

    /** Удар ворога: шкода й відкидання від нього. */
    public static void strike(Run r, LivingEntity by, float damage, double away, double up) {
        if (r.p.isCreative() || !r.p.hurt(r.l().damageSources().mobAttack(by), damage)) return;
        Vec3 w = to(by, r.p.position());
        r.p.push(w.x * away, up, w.z * away);
        r.p.hurtMarked = true;
    }
}
