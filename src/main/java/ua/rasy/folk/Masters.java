package ua.rasy.folk;

import java.util.*;
import java.util.function.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import ua.rasy.*;

/**
 * Майстри космосу один за одним, кожен у своєму світі. Тіло — поборник, якого клієнт малює майстром; прийоми тут, і кожен видно заздалегідь.
 * Загинув посеред бою — останній переможений оживає.
 */
public class Masters extends Stage {
    public static final int RADIUS = 22;
    /** Прийоми: хвиля по землі, удари з неба, промінь, тяга, стрибок за спину, поміч, два промені колом, погляд. */
    static final int RING = 0, FALL = 1, LANCE = 2, DRAW = 3, BLINK = 4, CALL = 5, SPIN = 6, GAZE = 7;

    record Face(String key, int planet, double health, double damage, double speed, String aide, int... moves) {}
    public static final int MARS = 0, JUPITER = 1, SATURN = 2, URANUS = 3, NEPTUNE = 4, PLUTO = 5, MERCURY = 6, SPHINX = 7, COLOSSUS = 8, SHADOW = 9, ENDERSMITH = 10, FACET = 11, HIVE = 12, BREATH = 13,
            UNBLINKING = 14, SPINNER = 15, LAST = 16, SALAMANDER = 17, FORGE = 18, ASH = 19, GIANT = 20, TEARS = 21;
    static final Face[] ALL = {
            new Face("mars", Planet.MARS, 180, 9, .32, "minecraft:husk", LANCE, RING), new Face("jupiter", Planet.JUPITER, 230, 10, .27, "minecraft:vex", FALL, DRAW),
            new Face("saturn", Planet.SATURN, 230, 10, .28, "minecraft:stray", SPIN, RING), new Face("uranus", Planet.URANUS, 260, 11, .3, "minecraft:stray", RING, LANCE),
            new Face("neptune", Planet.NEPTUNE, 270, 11, .3, "minecraft:drowned", DRAW, LANCE), new Face("pluto", Planet.PLUTO, 280, 12, .26, "minecraft:stray", FALL, BLINK, CALL),
            new Face("mercury", Planet.MERCURY, 200, 9, .42, "minecraft:vex", BLINK, LANCE), new Face("sphinx", Planet.MOON, 160, 8, .3, "minecraft:silverfish", RING, FALL),
            new Face("colossus", Planet.MOON, 220, 11, .24, "minecraft:endermite", FALL, RING, SPIN), new Face("shadow", Planet.MOON, 120, 10, .4, "minecraft:vex", BLINK, LANCE, RING),
            new Face("endersmith", Planet.FACET, 190, 10, .3, "minecraft:endermite", RING, BLINK), new Face("facet", Planet.FACET, 210, 10, .28, "minecraft:endermite", LANCE, SPIN),
            new Face("hive", Planet.HIVE, 210, 9, .33, "minecraft:silverfish", CALL, DRAW), new Face("breath", Planet.BREATH, 200, 9, .3, "minecraft:phantom", DRAW, FALL),
            new Face("unblinking", Planet.RIFTS, 260, 11, .26, "minecraft:endermite", GAZE, LANCE), new Face("spinner", Planet.RIFTS, 260, 11, .34, "minecraft:cave_spider", DRAW, CALL, LANCE),
            new Face("last", Planet.RIFTS, 320, 12, .32, "minecraft:vex", SPIN, BLINK, FALL, RING), new Face("salamander", Planet.FORGE, 200, 10, .32, "minecraft:magma_cube", LANCE, RING),
            new Face("forge", Planet.FORGE, 230, 11, .27, "minecraft:blaze", RING, FALL), new Face("ash", Planet.ASH, 220, 11, .32, "minecraft:wither_skeleton", BLINK, SPIN),
            new Face("giant", Planet.FORGE, 300, 13, .24, "minecraft:magma_cube", RING, FALL, DRAW), new Face("tears", Planet.ASH, 270, 12, .29, "minecraft:ghast", FALL, SPIN)};

    private final Function<Run, int[]> who;
    private ToDoubleFunction<Run> boost = r -> 1;
    private boolean curse, grim;

    public Masters(int... who) { this(r -> who); }
    /** Кого саме, вирішує хід квесту. */
    public Masters(Function<Run, int[]> who) { this.who = who; }
    /** У скільки разів міцніший. */
    public Masters boost(ToDoubleFunction<Run> f) { boost = f; return this; }
    /** Три прокляття по колу: важкі ноги, слабкі руки, темрява. */
    public Masters cursed() { curse = true; return this; }
    /** Рани не гояться. */
    public Masters grim() { grim = true; return this; }

    /** Скількох уже переможено. */
    protected static int won(Run r) { return r.m.getInt("won"); }
    private Face face(Run r) { return ALL[id(r)]; }
    private int id(Run r) { int[] w = who.apply(r); return w[Math.min(won(r), w.length - 1)]; }

    @Override
    protected void begin(Run r) {
        if (r.m.getBoolean("fight") && won(r) > 0) { r.m.putInt("won", won(r) - 1); r.note("master.back", Rasy.t("master." + face(r).key)); }
        r.m.putBoolean("fight", true);
        call(r);
    }

    private void call(Run r) {
        Face f = face(r);
        BlockPos c = Planet.land(r, f.planet, RADIUS);
        Planet.second(r, f.planet, RADIUS);
        CompoundTag s = r.s();
        s.remove("move"); s.remove("hits"); s.putInt("rest", 60); s.putInt("lost", 0);
        double hp = f.health * boost.applyAsDouble(r) * (1 + .1 * won(r));
        Mob m = r.spawn("minecraft:vindicator", c.offset(0, 0, 8), hp, f.damage, Rasy.t("master." + f.key));
        if (m == null) return;
        m.setSilent(true);
        m.setItemSlot(EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
        Run.set(m, Attributes.MOVEMENT_SPEED, f.speed);
        Run.set(m, Attributes.KNOCKBACK_RESISTANCE, .8);
        Run.set(m, Attributes.FOLLOW_RANGE, 64);
        Run.set(m, Attributes.SCALE, 1.5);
        m.setTarget(r.p);
        s.putUUID("foe", m.getUUID());
        r.sound(SoundEvents.WITHER_SPAWN, 1.5f);
        show(r, m);
    }

    protected final Mob foe(Run r) { return r.entity("foe") instanceof Mob m && m.isAlive() ? m : null; }
    private static boolean late(Mob m) { return m.getHealth() < m.getMaxHealth() / 2; }
    private void show(Run r, Mob m) { Look.show(r.p, Look.on(Look.MASTER, m).n(id(r)).v(m.getHealth() / m.getMaxHealth(), late(m) ? 1 : 0)); }

    @Override
    protected void second(Run r) {
        Face f = face(r);
        if (r.l().dimension() != Trials.VOID) { Planet.land(r, f.planet, RADIUS); return; }
        Planet.second(r, f.planet, RADIUS);
        Mob m = foe(r);
        if (m == null) { int lost = r.s().getInt("lost") + 1; r.s().putInt("lost", lost); if (lost > 4) call(r); return; }
        r.s().putInt("lost", 0);
        if (m.getTarget() == null && !r.p.isCreative()) m.setTarget(r.p);
        show(r, m);
        if (curse) {
            int t = r.p.tickCount / 20;
            if (t % 12 == 0) { var e = List.of(MobEffects.MOVEMENT_SLOWDOWN, MobEffects.WEAKNESS, MobEffects.DARKNESS).get(t / 12 % 3); r.p.addEffect(new MobEffectInstance(e, 160, 0)); r.sound(SoundEvents.ELDER_GUARDIAN_CURSE, 1.4f); }
        }
    }

    // ── прийоми ────────────────────────────────────────────────────────────

    private static Vec3 flat(Vec3 v) { return new Vec3(v.x, 0, v.z); }
    private static void turn(Mob m, Vec3 to) { Vec3 d = to.subtract(m.position()); float y = (float) Math.toDegrees(Math.atan2(-d.x, d.z)); m.setYRot(y); m.setYBodyRot(y); m.setYHeadRot(y); }

    @Override
    protected void tick(Run r) {
        Mob m = foe(r);
        CompoundTag s = r.s();
        if (m == null || r.l().dimension() != Trials.VOID) return;
        Face f = face(r);
        if (Planet.fell(r, f.planet)) hurt(r, m, 6);
        BlockPos c = Planet.hall(r, f.planet);
        if (m.getY() < c.getY() - 6 || flat(m.position().subtract(c.getBottomCenter())).length() > RADIUS + 6) { m.teleportTo(c.getX() + .5, c.getY() + .5, c.getZ() + .5); m.resetFallDistance(); }
        hits(r, m);
        if (!s.contains("move")) {
            int rest = s.getInt("rest") - 1;
            s.putInt("rest", rest);
            if (rest <= 0 && r.p.isAlive()) cast(r, m, f);
            return;
        }
        int t = s.getInt("t") + 1;
        s.putInt("t", t);
        if (run(r, m, f, s.getInt("move"), t)) { s.remove("move"); m.setNoAi(false); s.putInt("rest", late(m) ? 34 : 56); }
    }

    /** Наступний прийом: по колу, а в другій половині ще й частіше. */
    private void cast(Run r, Mob m, Face f) {
        CompoundTag s = r.s();
        int k = s.getInt("k"), move = f.moves[k % f.moves.length], id = id(r) << 8;
        s.putInt("k", k + 1); s.putInt("move", move); s.putInt("t", 0);
        turn(m, r.p.position());
        boolean late = late(m);
        switch (move) {
            case RING -> { Look.show(r.p, Look.on(Look.RINGED, m).at(m.position()).n(20 | id)); s.putInt("hop", 0); }
            case FALL -> {
                for (int i = 0; i < (late ? 9 : 6); i++) {
                    double a = r.p.getRandom().nextDouble() * 6.283, d = i == 0 ? 0 : 2 + r.p.getRandom().nextDouble() * 7;
                    drop(r, r.p.position().add(Math.cos(a) * d, 0, Math.sin(a) * d), 26 + i * 5, id);
                }
            }
            case LANCE -> {
                double y = Math.atan2(r.p.getX() - m.getX(), r.p.getZ() - m.getZ());
                s.putDouble("yaw", y); s.putInt("fan", late ? 1 : 0);
                for (int i = late ? -1 : 0; i <= (late ? 1 : 0); i++) Look.show(r.p, Look.on(Look.LANCED, m).at(m.position()).yaw(Math.toDegrees(y + i * .45)).n(26 | id));
            }
            case DRAW -> Look.show(r.p, Look.on(Look.DRAWN, m).at(m.position()).n(44 | id));
            case BLINK -> Look.show(r.p, Look.on(Look.BLINKED, m).at(m.position()).n(id));
            case CALL -> { for (int i = 0; i < (late ? 4 : 2) && r.mine(60).size() < 8; i++) { Mob a = r.foe(f.aide, 5, 9, 0, 0, null); if (a instanceof net.minecraft.world.entity.monster.Vex v) v.setLimitedLife(400); } }
            case SPIN -> { s.putDouble("yaw", Math.atan2(r.p.getX() - m.getX(), r.p.getZ() - m.getZ()) + .9); Look.show(r.p, Look.on(Look.SPUN, m).at(m.position()).yaw(Math.toDegrees(s.getDouble("yaw"))).n((late ? 140 : 100) | id)); }
            case GAZE -> Look.show(r.p, Look.on(Look.GAZED, m).at(m.position()).n(80 | id));
            default -> { }
        }
        if (move != BLINK && move != CALL && move != FALL) m.setNoAi(true);
        r.l().playSound(null, m.blockPosition(), move == GAZE ? SoundEvents.ELDER_GUARDIAN_CURSE : SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.HOSTILE, 1.6f, .6f + .12f * move);
    }

    private static void drop(Run r, Vec3 at, int ticks, int id) {
        CompoundTag c = new CompoundTag();
        BlockPos b = Site.floor(r.l(), Mth.floor(at.x), Mth.floor(at.y), Mth.floor(at.z), 6);
        c.putDouble("x", at.x); c.putDouble("y", b == null ? at.y : b.getY()); c.putDouble("z", at.z); c.putInt("t", ticks);
        if (!r.s().contains("hits")) r.s().put("hits", new ListTag());
        r.s().getList("hits", Tag.TAG_COMPOUND).add(c);
        Look.show(r.p, Look.at(Look.FALLING, new Vec3(at.x, c.getDouble("y"), at.z)).n(ticks | id));
    }

    private void hits(Run r, Mob m) {
        ListTag all = r.s().getList("hits", Tag.TAG_COMPOUND);
        for (int i = all.size() - 1; i >= 0; i--) {
            CompoundTag c = all.getCompound(i);
            c.putInt("t", c.getInt("t") - 1);
            if (c.getInt("t") > 0) continue;
            all.remove(i);
            Vec3 at = new Vec3(c.getDouble("x"), c.getDouble("y"), c.getDouble("z"));
            if (flat(r.p.position().subtract(at)).length() < 2.2 && Math.abs(r.p.getY() - at.y) < 4) hurt(r, m, 7);
        }
    }

    private static void hurt(Run r, Mob m, float n) { r.p.hurt(r.p.damageSources().mobAttack(m), n); }

    /** Такт прийому; true — скінчився. */
    private boolean run(Run r, Mob m, Face f, int move, int t) {
        CompoundTag s = r.s();
        Vec3 d = flat(r.p.position().subtract(m.position()));
        double far = d.length(), high = r.p.getY() - Planet.hall(r, f.planet).getY();
        switch (move) {
            case RING -> {
                if (t < 20) return false;
                if (t == 20) { m.setNoAi(false); r.l().playSound(null, m.blockPosition(), SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.HOSTILE, 1.6f, .7f); }
                double at = (t - 20) * .55;
                if (s.getInt("hop") == 0 && Math.abs(far - at) < .6 && high < .85) { s.putInt("hop", 1); hurt(r, m, 7); r.p.setDeltaMovement(d.normalize().scale(.5).add(0, .5, 0)); r.p.hurtMarked = true; }
                return at > RADIUS;
            }
            case FALL -> { return t > 60; }
            case LANCE -> {
                if (t < 26) return false;
                r.l().playSound(null, m.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1.4f, 1.3f);
                for (int i = -s.getInt("fan"); i <= s.getInt("fan"); i++) {
                    double y = s.getDouble("yaw") + i * .45;
                    Vec3 dir = new Vec3(Math.sin(y), 0, Math.cos(y));
                    double along = d.dot(dir);
                    if (along > 0 && along < 34 && d.subtract(dir.scale(along)).length() < 1.35 && high < 4) { hurt(r, m, 9); break; }
                }
                return true;
            }
            case DRAW -> {
                if (t < 44) { if (t % 2 == 0 && far > 2 && far < 20) { r.p.setDeltaMovement(r.p.getKnownMovement().multiply(.9, 1, .9).subtract(d.normalize().scale(.17))); r.p.hurtMarked = true; } return false; }
                r.l().playSound(null, m.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.4f, .8f);
                if (far < 6) hurt(r, m, 10);
                return true;
            }
            case BLINK -> {
                if (t == 12) {
                    Vec3 to = r.p.position().subtract(flat(r.p.getLookAngle()).normalize().scale(2.6));
                    if (Site.floor(r.l(), Mth.floor(to.x), Mth.floor(r.p.getY()), Mth.floor(to.z), 3) == null) to = r.p.position().add(1.5, 0, 0);
                    m.teleportTo(to.x, r.p.getY() + .1, to.z);
                    turn(m, r.p.position());
                    m.setNoAi(true);
                    Look.show(r.p, Look.on(Look.BLINKED, m).at(m.position()).n(1 | id(r) << 8));
                    return false;
                }
                if (t < 28) return false;
                m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                r.l().playSound(null, m.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.4f, .6f);
                if (far < 3.4) hurt(r, m, 9);
                return true;
            }
            case SPIN -> {
                int all = late(m) && t > 100 ? 140 : late(m) ? 140 : 100;
                if (t < 18) return false;
                double y = s.getDouble("yaw") + (t - 18) * .032, a = Math.atan2(d.x, d.z), off = Math.abs(Math.IEEEremainder(a - y, Math.PI));     // два промені навхрест через тіло
                if (far > 1.5 && far < RADIUS && off * far < .8 && high < .85 && Run.since(r.p, s, "spun") > 16) { s.putInt("spun", r.p.tickCount); hurt(r, m, 6); }
                return t >= all;
            }
            case GAZE -> {
                if (t > 20 && t % 5 == 0 && r.aims(m.getEyePosition(), 48, 1.9)) hurt(r, m, 3);
                return t >= 80;
            }
            default -> { return t > 10; }
        }
    }

    // ── лік ────────────────────────────────────────────────────────────────

    @Override
    protected void died(Run r, LivingEntity dead, Entity killer) {
        if (!r.s().hasUUID("foe") || !r.s().getUUID("foe").equals(dead.getUUID())) return;
        Look.show(r.p, Look.at(Look.FELLED, dead.position()).n(id(r) << 8));
        r.s().remove("foe");
        beaten(r, id(r));
        r.m.putInt("won", won(r) + 1);
        r.each(80, m -> { if (m != dead) m.discard(); });
        if (won(r) >= who.apply(r).length) { r.m.remove("won"); r.m.remove("fight"); r.next(); return; }
        Quests.step(r.p, "master.won", Rasy.t("master." + face(r).key));
        call(r);
    }

    /** Переможено саме цього. */
    protected void beaten(Run r, int id) {}

    @Override protected boolean heals(Run r) { return !grim; }
    @Override protected void end(Run r) { r.each(80, m -> { if (m.isAlive()) m.discard(); }); if (r.m.getInt("at") + 1 >= r.trail.stages().size()) Planet.heavy(r.p); }
    @Override protected boolean percent() { return true; }
    @Override protected int have(Run r) { return Quests.hurt(foe(r)); }
    @Override protected Component hint(Run r) { return Component.empty().append(Rasy.t("master." + face(r).key).withStyle(net.minecraft.ChatFormatting.WHITE)).append(". ").append(Rasy.t("master." + face(r).key + ".how")); }
}
