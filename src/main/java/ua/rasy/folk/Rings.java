package ua.rasy.folk;

import java.util.*;
import java.util.function.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import ua.rasy.*;

/** Траса з кілець у повітрі. Може летіти суперник: він проходить кільця рівним ходом. */
public class Rings extends Stage {
    private final int n;
    private final double radius;
    private final BiFunction<Run, Integer, Vec3> where;
    private int rival;
    private String course = "";

    /** where — середина кільця i відносно місця старту. */
    public Rings(int n, double radius, BiFunction<Run, Integer, Vec3> where) { this.n = n; this.radius = radius; this.where = where; }

    /** Суперник долає всю трасу за стільки секунд. */
    public Rings rival(int seconds) { rival = seconds; return this; }

    /** Кільця малює клієнт: вид style — див. {@link Look#HOOP}. */
    public Rings drawn(int style) { this.style = style; return this; }
    private int style = -1;
    /** Що робить пройдене кільце. */
    public Rings passed(Consumer<Run> f) { passed = f; return this; }
    private Consumer<Run> passed = r -> {};

    private void show(Run r) {
        int now = r.s().getInt("ring");
        List<Look> all = new ArrayList<>();
        for (int k = Math.max(0, now - 1); k < Math.min(n, now + 4); k++) all.add(hoop(ring(r, k), k + 1 < n ? ring(r, k + 1) : ring(r, k).scale(2).subtract(ring(r, k - 1)), radius, k < now ? 2 : k > now ? 1 : 0, style));
        Look.show(r.p, all);
    }
    /** Кільце, що дивиться вздовж шляху from → to. */
    public static Look hoop(Vec3 at, Vec3 to, double radius, int state, int style) { return Look.at(Look.HOOP, at).yaw(Math.toDegrees(Math.atan2(at.x - to.x, to.z - at.z))).v(radius / 10, 0).n(state | style << 4); }

    @Override protected void second(Run r) { if (style >= 0) show(r); }

    /** Хвиляста траса вперед від погляду гравця: крок між кільцями й розмах угору-вниз. */
    public static BiFunction<Run, Integer, Vec3> wave(double step, double up, double sway) {
        return (r, i) -> {
            double a = r.s().getDouble("yaw"), d = step * (i + 1), side = Math.sin(i * 1.3) * sway;
            return new Vec3(-Math.sin(a) * d + Math.cos(a) * side, up + Math.sin(i * .9) * up * .6, Math.cos(a) * d + Math.sin(a) * side);
        };
    }

    @Override
    protected void begin(Run r) {
        Vec3 v = Site.pos(r.p);
        r.s().putDouble("x", v.x); r.s().putDouble("y", v.y); r.s().putDouble("z", v.z);
        r.s().putDouble("yaw", Math.toRadians(r.p.getYRot()));
    }

    private Vec3 ring(Run r, double i) {
        Vec3 a = where.apply(r, (int) i), b = where.apply(r, Math.min(n - 1, (int) i + 1));
        Vec3 at = a.lerp(b, i - Math.floor(i)).add(r.s().getDouble("x"), r.s().getDouble("y"), r.s().getDouble("z"));
        return new Vec3(at.x, Math.min(at.y, r.l().getMaxBuildHeight() + 40), at.z);
    }

    @Override
    protected void tick(Run r) {
        int now = r.s().getInt("ring"), t = r.p.tickCount;
        Vec3 c = ring(r, now), me = Site.pos(r.p).add(0, 1, 0), was = r.s().contains("mx") ? new Vec3(r.s().getDouble("mx"), r.s().getDouble("my"), r.s().getDouble("mz")) : me;
        r.s().putDouble("mx", me.x); r.s().putDouble("my", me.y); r.s().putDouble("mz", me.z);
        if (style < 0 && t % 5 == 0) for (int k = now; k < Math.min(n, now + 2); k++) circle(r, k, k == now ? ParticleTypes.END_ROD : ParticleTypes.CLOUD);
        if (rival > 0) {
            double at = r.s().getDouble("rival") + n / (rival * 20.0);
            r.s().putDouble("rival", at);
            if (style >= 0 && t % 4 == 0) Look.show(r.p, Look.at(Look.WINDY, ring(r, Math.min(n - 1, Math.max(0, at - 1)))).v(at / n, 0));
            if (style < 0 && t % 2 == 0) { Vec3 w = ring(r, Math.min(n - 1, Math.max(0, at - 1))); r.l().sendParticles(r.p, ParticleTypes.CLOUD, true, w.x, w.y, w.z, 8, .4, .4, .4, .02); }
            if (at >= n) { r.broken("outrun"); return; }
        }
        Vec3 d = me.subtract(was);
        double k = d.lengthSqr() < 1e-6 ? 0 : Math.max(0, Math.min(1, c.subtract(was).dot(d) / d.lengthSqr()));
        if (d.length() > 30 || was.add(d.scale(k)).distanceTo(c) > radius) return;
        r.s().putInt("ring", now + 1);
        r.sound(SoundEvents.AMETHYST_BLOCK_CHIME, .8f + now * .05f);
        if (style >= 0) { Look.show(r.p, Look.at(Look.SLAPPED, c).n(1)); show(r); }
        passed.accept(r);
        if (now + 1 >= n) r.next();
    }

    private void circle(Run r, int i, ParticleOptions o) {
        Vec3 c = ring(r, i), f = (i + 1 < n ? ring(r, i + 1).subtract(c) : c.subtract(ring(r, Math.max(0, i - 1)))).multiply(1, 0, 1).normalize(), side = new Vec3(-f.z, 0, f.x);
        for (int k = 0; k < 28; k++) {
            double a = k / 28.0 * Math.PI * 2;
            Vec3 at = c.add(side.scale(Math.cos(a) * radius)).add(0, Math.sin(a) * radius, 0);
            r.l().sendParticles(r.p, o, true, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
    }

    @Override protected int have(Run r) { return r.s().getInt("ring"); }
    @Override protected int need(Run r) { return n; }
    @Override protected BlockPos goal(Run r) { return BlockPos.containing(ring(r, Math.min(n - 1, r.s().getInt("ring")))); }
    @Override protected Component hint(Run r) {
        Component h = Rasy.t("hint.ring", (int) (ring(r, Math.min(n - 1, r.s().getInt("ring"))).y)).append(super.hint(r));
        return rival == 0 ? h : Component.empty().append(h).append(Rasy.t("hint.rival", Math.min(n, (int) r.s().getDouble("rival"))));
    }
}
