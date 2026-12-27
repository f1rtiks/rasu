package ua.rasy.folk.sky;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.*;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Левітан: кам'яна істота, що ширяє. */
public final class Levitan extends Folk {
    public static final Levitan KIN = new Levitan();
    public final Skill STEP = skill("STEP", 1, 3), LIGHT = skill("LIGHT", 2, 1), HOVER = action("HOVER", 3, 3), SHOVE = action("SHOVE", 4, 3), STONE = skill("STONE", 4, 3), HOLE = spell("HOLE", 5, "black_hole"),
            OWN = action("OWN", 5, 3), FIELD = skill("FIELD", 5, 3);
    /** Куди тягне: звичайно, важко, легко, вгору. */
    static final int PLAIN = 0, HEAVY = 1, FEATHER = 2, UP = 3;

    private Levitan() {
        super(15, "levitan");
        gift(STEP, "generic.jump_strength", PART, .2, .3, .4);
        gift(HOVER, "generic.gravity", PART, p -> pull(p) == PLAIN && on(p, HOVER), -1, -1, -1);
        gift(OWN, "generic.gravity", PART, p -> pull(p) == PLAIN && on(p, OWN) && !on(p, HOVER), -.7, -.7, -.7);
        gift(STONE, "generic.armor", ADD, 4, 5, 6);
        flaw("heavy", "generic.gravity", PART, p -> pull(p) == HEAVY, .8);
        flaw("feather", "generic.gravity", PART, p -> pull(p) == FEATHER, -.76);
        flaw("up", "generic.gravity", PART, p -> pull(p) == UP, -1.05);

        trail(1).from(Level.OVERWORLD).add(0, new Scales());
        trail(2).add(0, new Tower().within(360).soft());
        trail(3).add(0, new Balance().soft());
        trail(4).from(Level.END).add(0, new Reach(60, 200, "@minecraft:end_city")).add(1, new Locks())
                .add(2, new Hold(300, 30, (r, i) -> { Hold.foes(r, 3 + i / 2, "minecraft:endermite"); if (i % 3 == 2) Hold.foes(r, 1 + i / 4, Quests.exists("cataclysm:endermaptera") ? "cataclysm:endermaptera" : "minecraft:cave_spider"); })
                        .guard(60).each(r -> Look.show(r.p, Look.at(Look.ISLE, Hold.middle(r)).v(1 - r.s().getInt("clock") / 300.0, r.s().getInt("hp") / 60.0))).soft());
        trail(5).from(Level.END).add(0, new Slay(Foe.of("Ендер-вартового", "Вардена", "cataclysm:ender_guardian", "minecraft:warden"), Foe.of("", "", "minecraft:ender_dragon")) {
            @Override protected void second(Run r) {
                boolean fight = !r.l().getEntitiesOfClass(LivingEntity.class, r.p.getBoundingBox().inflate(80), e -> e.isAlive() && bosses().contains(Quests.id(e))).isEmpty();
                turn(r, fight ? new int[]{FEATHER, 20, HEAVY, 20, PLAIN, 20, UP, 3} : null);
            }
        }.deadly());
    }

    // ── гравітація ─────────────────────────────────────────────────────────

    static int pull(ServerPlayer p) { Run r = Trail.of(p); return r == null ? PLAIN : r.m.getInt("pull"); }

    /** Крутить гравітацію колом: пари «куди, скільки секунд». null — звичайна. За дві секунди до зміни пил уже летить туди. */
    private static void turn(Run r, int[] round) {
        int was = r.m.getInt("pull"), now = PLAIN, next = PLAIN, left = 0, len = 1;
        if (round != null) {
            int all = 0;
            for (int i = 1; i < round.length; i += 2) all += round[i];
            int t = r.m.getInt("beat"), at = t % all, i = 0;
            r.m.putInt("beat", t + 1);
            while (at >= round[i + 1]) { at -= round[i + 1]; i += 2; }
            now = round[i]; len = round[i + 1]; left = len - at; next = round[(i + 2) % round.length];
            Look.show(r.p, Look.on(Look.PULLED, r.p).n(now | next << 4).v(left / (double) len, left <= 2 ? 1 : 0));
            if (left == 2) r.sound(SoundEvents.RESPAWN_ANCHOR_CHARGE, next == UP ? 1.8f : next == FEATHER ? 1.4f : .6f);
        }
        if (now == was) return;
        r.m.putInt("pull", now);
        KIN.body(r.p, KIN.tier(r.p));
        r.p.resetFallDistance();
        Look.show(r.p, Look.on(Look.FLIP, r.p).n(now));
        r.note("levitan.pull" + now);
    }

    /** Місце гравця у світі порожнечі: далеко від колій Паровика. */
    private static BlockPos hall(Run r) { return new BlockPos(Math.floorMod(r.p.getUUID().hashCode(), 900) * 3000, 100, 9000 + 400 * r.m.getInt("q")); }
    private static ServerLevel enter(Run r, BlockPos at) {
        ServerLevel l = r.p.server.getLevel(Trials.VOID);
        l.getChunk(at);
        return l;
    }

    // ── I ──────────────────────────────────────────────────────────────────

    /** Чотири платформи на ланцюгах. Важча висить нижче; вага гравця теж рахується. Вантажі носять по одному. */
    private static final class Scales extends Stage {
        static final int EVEN = 6, TOP = 10, SELF = 2;
        private static final int[][] PARTS = {{3, 3}, {3, 2, 1}, {2, 2, 2}, {3, 1, 1, 1}, {2, 2, 1, 1}};

        @Override protected void begin(Run r) {
            RandomSource rnd = r.p.getRandom();
            BlockPos c = Site.room(r.l(), r.p.blockPosition(), 13, 11, 13, rnd);
            if (!Site.stand(r.l(), c.offset(6, 0, 6))) { r.fail("room"); return; }
            r.s().putLong("c", c.asLong());
            List<Integer> pool = new ArrayList<>();
            for (int i = 0; i < 4; i++) for (int w : PARTS[rnd.nextInt(PARTS.length)]) pool.add(w);
            int[] load = new int[4];
            for (int t = 0; t < 400; t++) {
                Arrays.fill(load, 0);
                Collections.shuffle(pool, new Random(rnd.nextLong()));
                for (int w : pool) { int i = rnd.nextInt(4); load[i] = load[i] << 2 | w; }
                boolean ok = true;
                int even = 0;
                for (int i = 0; i < 4; i++) { int s = sum(load[i]); if (s < 3 || s > 9 || Integer.toString(load[i], 4).length() > 6) ok = false; if (s == EVEN) even++; }
                if (ok && even < 2) break;
            }
            r.s().putIntArray("load", load);
            int[] y = new int[4];
            for (int i = 0; i < 4; i++) { y[i] = TOP - Mth.clamp(sum(load[i]), 1, 9); slab(r, i, y[i], Blocks.BARRIER.defaultBlockState()); }
            r.s().putIntArray("y", y);
            show(r);
        }
        static int sum(int load) { int s = 0; for (; load > 0; load >>= 2) s += load & 3; return s; }
        static BlockPos spot(Run r, int i) { return BlockPos.of(r.s().getLong("c")).offset(2 + 8 * (i & 1), 0, 2 + 8 * (i >> 1)); }
        private static void slab(Run r, int i, int y, BlockState b) { for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) r.place(spot(r, i).offset(x, y, z), b); }
        /** На якій платформі стоїть гравець; -1 — ні на якій. */
        static int on(Run r) {
            for (int i = 0; i < 4; i++) { Vec3 d = r.p.position().subtract(spot(r, i).getBottomCenter()); if (Math.abs(d.x) < 1.9 && Math.abs(d.z) < 1.9 && Math.abs(d.y - r.s().getIntArray("y")[i] - 1) < 1.3) return i; }
            return -1;
        }
        private static int weight(Run r, int i) { return sum(r.s().getIntArray("load")[i]) + (on(r) == i ? SELF + r.s().getInt("held") : 0); }
        private void show(Run r) {
            List<Look> all = new ArrayList<>();
            for (int i = 0; i < 4; i++) { int w = weight(r, i); all.add(Look.at(Look.SCALE, spot(r, i)).n(r.s().getIntArray("load")[i]).v(Mth.clamp(TOP - w, 1, 9) / 10.0, w == EVEN ? 1 : 0)); }
            all.add(Look.at(Look.LEVEL, spot(r, 0).offset(4, 0, 4)).v((TOP - EVEN) / 10.0, have(r) / 4.0));
            all.add(Look.on(Look.BURDEN, r.p).n(r.s().getInt("held")));
            Look.show(r.p, all);
        }
        @Override protected void second(Run r) { if (Run.far(r.p, goal(r)) > 60) { r.redo("left"); return; } show(r); }
        @Override protected void tick(Run r) {
            if (r.p.tickCount % 4 != 0 || !r.s().contains("y")) return;
            int[] y = r.s().getIntArray("y").clone();
            int at = on(r);
            boolean moved = false;
            for (int i = 0; i < 4; i++) {
                int want = TOP - Mth.clamp(weight(r, i), 1, 9);
                if (want == y[i]) continue;
                slab(r, i, y[i], Blocks.AIR.defaultBlockState());
                y[i] += Integer.signum(want - y[i]);
                if (at == i && want >= y[i]) r.p.teleportTo(r.p.getX(), spot(r, i).getY() + y[i] + 1.02, r.p.getZ());
                slab(r, i, y[i], Blocks.BARRIER.defaultBlockState());
                moved = true;
            }
            if (moved) { r.s().putIntArray("y", y); show(r); if (r.p.tickCount % 8 == 0) r.l().playSound(null, goal(r), SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 1, .7f); }
            else if (have(r) == 4 && r.s().getInt("held") == 0) {
                if (at >= 0) return;
                Look.show(r.p, Look.at(Look.FREED, goal(r)));
                r.sound(SoundEvents.BELL_RESONATE, 1.2f);
                r.next();
            }
        }
        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            int[] load = r.s().getIntArray("load").clone(), y = r.s().getIntArray("y");
            for (int i = 0; i < 4; i++) {
                BlockPos c = spot(r, i);
                if (b.getY() != c.getY() + y[i] || Math.abs(b.getX() - c.getX()) > 1 || Math.abs(b.getZ() - c.getZ()) > 1) continue;
                if (Run.since(r.p, r.s(), "click") < 5) return true;
                r.s().putInt("click", r.p.tickCount);
                int h = r.s().getInt("held");
                if (h > 0) { if (Integer.toString(load[i], 4).length() >= 7) { r.note("levitan.full"); return true; } load[i] = load[i] << 2 | h; r.s().putInt("held", 0); }
                else if (load[i] == 0) { r.note("levitan.empty"); return true; }
                else { r.s().putInt("held", load[i] & 3); load[i] >>= 2; }
                r.s().putIntArray("load", load);
                Look.show(r.p, Look.at(Look.CHIME, c.offset(0, y[i], 0)).n(i));
                show(r);
                return true;
            }
            return false;
        }
        @Override protected int have(Run r) { int n = 0; for (int w : r.s().getIntArray("load")) if (sum(w) == EVEN) n++; return n; }
        @Override protected int need(Run r) { return 4; }
        @Override protected BlockPos goal(Run r) { return spot(r, 0).offset(4, 0, 4); }
        @Override protected Component hint(Run r) { return r.text(have(r) == 4 ? "down" : r.s().getInt("held") > 0 ? "put" : "take", r.s().getInt("held")); }
    }

    // ── II ─────────────────────────────────────────────────────────────────

    /** Вежа з уламків у порожнечі. Угору лізти можна лише тоді, коли легко. */
    private static final class Tower extends Stage {
        static final int N = 18;
        static BlockPos ledge(Run r, int i) { double a = i * .95, d = i == 0 || i == N ? 0 : 6; return hall(r).offset((int) Math.round(Math.cos(a) * d), i * 3 + (i > 0 ? 1 : 0), (int) Math.round(Math.sin(a) * d)); }

        @Override protected void begin(Run r) {
            BlockPos c = hall(r);
            ServerLevel l = enter(r, c);
            Ride.deck(l, c.below(), 8);
            for (int i = 1; i <= N; i++) { BlockPos at = ledge(r, i).below(); int w = i == N ? 3 : 1; for (int x = -w; x <= w; x++) for (int z = -w; z <= w; z++)
                l.setBlock(at.offset(x, 0, z), (i % 6 == 0 ? Blocks.AMETHYST_BLOCK : (x + z & 1) == 0 ? Blocks.PURPUR_BLOCK : Blocks.END_STONE_BRICKS).defaultBlockState(), 2); }
            r.m.putInt("beat", 0);
            r.leave(l, c.getBottomCenter());
            r.s().putInt("best", 0);
        }
        @Override protected void second(Run r) { turn(r, new int[]{FEATHER, 10, HEAVY, 6, FEATHER, 10, UP, 3}); r.beacon(ParticleTypes.END_ROD, ledge(r, Math.min(N, have(r) + 1)), 6); }
        @Override protected void tick(Run r) {
            if (!r.s().contains("best") || r.l().dimension() != Trials.VOID) return;
            BlockPos save = ledge(r, have(r) / 6 * 6);
            if (r.p.getY() < Math.max(hall(r).getY() - 6, save.getY() - 14)) { r.p.teleportTo(save.getX() + .5, save.getY(), save.getZ() + .5); r.p.setDeltaMovement(Vec3.ZERO); r.p.resetFallDistance(); r.note("levitan.fell"); return; }
            if (!r.p.onGround()) return;
            for (int i = have(r) + 1; i <= N; i++) if (r.p.blockPosition().closerThan(ledge(r, i), i == N ? 4 : 2.3)) {
                r.s().putInt("best", i);
                Look.show(r.p, Look.at(Look.CHIME, r.p.position()).n(i % 8));
                if (i == N) { r.m.putInt("pull", PLAIN); KIN.body(r.p, KIN.tier(r.p)); r.next(); return; }
            }
        }
        @Override protected void cast(Run r, String what) { if (what.equals("PLACED")) r.broken("placed"); }
        @Override protected void end(Run r) { r.m.putInt("pull", PLAIN); }
        @Override protected int have(Run r) { return r.s().getInt("best"); }
        @Override protected int need(Run r) { return N; }
    }

    // ── III ────────────────────────────────────────────────────────────────

    /** Плита на вістрі: ящики падають, плита хилиться. Скидай зайве, ставай навпроти. */
    private static final class Balance extends Stage {
        static final int R = 5, LAST = 150;
        @Override protected void begin(Run r) {
            BlockPos c = hall(r);
            ServerLevel l = enter(r, c);
            for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) l.setBlock(c.offset(x, -1, z), Blocks.BARRIER.defaultBlockState(), 2);
            r.leave(l, c.getBottomCenter());
            r.s().put("loads", new ListTag());
            r.s().putInt("clock", LAST);
        }
        private static ListTag loads(Run r) { return r.s().getList("loads", Tag.TAG_COMPOUND); }
        private void show(Run r) {
            BlockPos c = hall(r);
            List<Look> all = new ArrayList<>(List.of(Look.at(Look.TILT, c).v(r.s().getDouble("tx"), r.s().getDouble("tz"))));
            for (Tag t : loads(r)) { CompoundTag o = (CompoundTag) t; all.add(Look.at(Look.LOAD, c.getBottomCenter().add(o.getDouble("x"), 0, o.getDouble("z"))).v(r.s().getDouble("tx"), r.s().getDouble("tz")).n(o.getInt("w") | (int) (o.getDouble("x") * 10 + 100) << 4 | (int) (o.getDouble("z") * 10 + 100) << 12).age(o.getInt("t"))); }
            Look.show(r.p, all);
        }
        @Override protected void second(Run r) {
            if (!r.s().contains("loads") || r.l().dimension() != Trials.VOID) return;
            int left = r.s().getInt("clock") - 1, past = LAST - left;
            r.s().putInt("clock", left);
            if (left <= 0) { r.next(); return; }
            RandomSource rnd = r.p.getRandom();
            if (past % (past < 60 ? 6 : 4) == 2) {
                CompoundTag o = new CompoundTag();
                double a = rnd.nextDouble() * Math.PI * 2, d = 1.5 + rnd.nextDouble() * 3;
                o.putDouble("x", Math.cos(a) * d); o.putDouble("z", Math.sin(a) * d); o.putInt("w", 1 + rnd.nextInt(3));
                loads(r).add(o);
            }
            if (past % 25 == 20) { Mob m = r.spawn(past > 80 ? "minecraft:vindicator" : "minecraft:husk", hall(r).offset(rnd.nextInt(5) - 2, 8, rnd.nextInt(5) - 2), 24, 4, null); if (m != null) { m.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80)); m.setTarget(r.p); } }
            show(r);
        }
        @Override protected void tick(Run r) {
            CompoundTag s = r.s();
            if (!s.contains("loads") || r.l().dimension() != Trials.VOID) return;
            BlockPos c = hall(r);
            double tx = 0, tz = 0;
            boolean fell = false;
            for (Tag t : loads(r)) { CompoundTag o = (CompoundTag) t; int n = o.getInt("t") + 1; o.putInt("t", n); if (n == 44) { fell = true; r.l().playSound(null, c, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.BLOCKS, .8f, .7f); } if (n >= 44) { tx += o.getDouble("x") * o.getInt("w"); tz += o.getDouble("z") * o.getInt("w"); } }
            Vec3 me = r.p.position().subtract(c.getBottomCenter());
            if (Math.abs(me.y) < 3) { tx += me.x * 3; tz += me.z * 3; }
            for (Mob m : r.mine(24)) { Vec3 d = m.position().subtract(c.getBottomCenter()); if (d.y < -8) { m.kill(); continue; } if (m.onGround()) { tx += d.x * 2; tz += d.z * 2; } }
            double ax = s.getDouble("tx") + Mth.clamp(tx / 34 - s.getDouble("tx"), -.02, .02), az = s.getDouble("tz") + Mth.clamp(tz / 34 - s.getDouble("tz"), -.02, .02), lean = Math.hypot(ax, az);
            s.putDouble("tx", ax); s.putDouble("tz", az);
            if (fell || r.p.tickCount % 10 == 0) show(r);
            if (r.p.getY() < c.getY() - 8) { r.broken("off_plate"); return; }
            int over = lean > 1 ? s.getInt("over") + 1 : 0;
            s.putInt("over", over);
            if (over == 1) r.note("levitan.tips");
            if (over > 70) { r.broken("tipped"); return; }
            if (lean > .35 && r.p.tickCount % 5 == 0) {
                Vec3 v = new Vec3(ax, 0, az).scale(.07);
                if (r.p.onGround()) { r.p.setDeltaMovement(r.p.getKnownMovement().add(v)); r.p.hurtMarked = true; }
                r.each(24, m -> { if (m.onGround()) m.setDeltaMovement(m.getDeltaMovement().add(v)); });
            }
        }
        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            if (b.getY() != hall(r).getY() - 1 || Run.since(r.p, r.s(), "click") < 9) return false;
            Vec3 at = b.getBottomCenter().subtract(hall(r).getBottomCenter());
            ListTag all = loads(r);
            int best = -1;
            double near = 1.7;
            for (int i = 0; i < all.size(); i++) { CompoundTag o = all.getCompound(i); double d = Math.hypot(o.getDouble("x") - at.x, o.getDouble("z") - at.z); if (o.getInt("t") >= 44 && d < near) { near = d; best = i; } }
            if (best < 0) return false;
            CompoundTag o = all.getCompound(best);
            r.s().putInt("click", r.p.tickCount);
            all.remove(best);
            Look.show(r.p, Look.at(Look.SHOVE, hall(r).getBottomCenter().add(o.getDouble("x"), 0, o.getDouble("z"))).n(o.getInt("w")).yaw(Math.toDegrees(Math.atan2(o.getDouble("x"), o.getDouble("z")))));
            r.l().playSound(null, r.p.blockPosition(), SoundEvents.WOOD_STEP, SoundSource.PLAYERS, 1.4f, .6f);
            show(r);
            return true;
        }
        @Override protected void end(Run r) { r.each(40, Entity::discard); }
        @Override protected int have(Run r) { return LAST - r.s().getInt("clock"); }
        @Override protected int need(Run r) { return LAST; }
    }

    // ── IV ─────────────────────────────────────────────────────────────────

    /** Чотири якорі. На кожному замок із трьох кілець: рядок знаків має зійтися. Кільце тягне за собою нижнє. */
    private static final class Locks extends Stage {
        @Override protected void begin(Run r) { chain(r); }
        private void chain(Run r) {
            BlockPos at = Site.near(r.l(), r.p.blockPosition(), have(r) == 0 ? 6 : 14, have(r) == 0 ? 16 : 30, r.p.getRandom());
            r.s().putLong("p", at.asLong());
            int n;
            do n = r.p.getRandom().nextInt(64); while ((n & 3) == 0 || (n >> 4 & 3) == 0);
            r.s().putInt("lock", n);
            for (int y = 0; y < 3; y++) r.place(at.above(y), Rasy.MARK.get().defaultBlockState());
            show(r);
        }
        private void show(Run r) { Look.show(r.p, Look.at(Look.LOCK, goal(r)).n(r.s().getInt("lock") | have(r) << 8)); }
        @Override protected void second(Run r) { show(r); r.beacon(ParticleTypes.END_ROD, goal(r).above(4), 20); }
        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            int k = goal(r).getY() + 2 - b.getY(), n = r.s().getInt("lock");                  // згори вниз: 0, 1, 2
            if (k < 0 || k > 2 || b.getX() != goal(r).getX() || b.getZ() != goal(r).getZ()) return false;
            if (Run.since(r.p, r.s(), "click") < 5) return true;
            r.s().putInt("click", r.p.tickCount);
            for (int i = k; i <= Math.min(2, k + 1); i++) n = n & ~(3 << 2 * i) | ((n >> 2 * i & 3) + 1 & 3) << 2 * i;
            r.s().putInt("lock", n);
            Look.show(r.p, Look.at(Look.CHIME, b).n(k));
            if (n == 0) {
                Look.show(r.p, Look.at(Look.FREED, goal(r)).n(1));
                for (int y = 0; y < 3; y++) r.place(goal(r).above(y), Blocks.AIR.defaultBlockState());
                r.s().putInt("n", have(r) + 1);
                if (have(r) >= 4) { r.next(); return true; }
                Quests.step(r.p, "levitan.anchor", have(r));
                chain(r);
            } else show(r);
            return true;
        }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 4; }
        @Override protected BlockPos goal(Run r) { return BlockPos.of(r.s().getLong("p")); }
    }

    // ── навички ────────────────────────────────────────────────────────────

    @Override
    public void tick(ServerPlayer p, int tier) {
        if (Quests.level(p, LIGHT) > 0) {
            p.removeEffect(MobEffects.LEVITATION);
            if (!p.onGround() && p.getKnownMovement().y < -.2 && !p.isShiftKeyDown() && !p.isFallFlying() && pull(p) == PLAIN && !on(p, OWN)) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 10, 0, true, false, false));
        }
        if (running(p, HOVER) == 1 || running(p, OWN) == 1) { p.resetFallDistance(); p.server.execute(() -> body(p, tier(p))); }
        int l = Quests.level(p, FIELD);
        if (l > 0) for (Projectile o : p.serverLevel().getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(3 + l), o -> o.getOwner() != p && !o.onGround())) {
            Vec3 v = o.getDeltaMovement();
            if (v.length() < .12) continue;
            o.setDeltaMovement(v.scale(.72)); o.hurtMarked = true;
            if (p.tickCount % 3 == 0) p.serverLevel().sendParticles(ParticleTypes.REVERSE_PORTAL, o.getX(), o.getY(), o.getZ(), 2, .1, .1, .1, .01);
        }
    }

    @Override public void knocked(ServerPlayer p, int tier, LivingKnockBackEvent e) { e.setStrength(e.getStrength() * 2); }

    @Override public void fell(ServerPlayer p, int tier, LivingFallEvent e) { if (Quests.level(p, LIGHT) > 0 && pull(p) != HEAVY) e.setCanceled(true); }

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        ServerLevel l = p.serverLevel();
        if (s == HOVER) {
            run(p, HOVER, 6 + 2 * level);
            p.setDeltaMovement(p.getKnownMovement().x, p.onGround() ? .4 : 0, p.getKnownMovement().z);
            p.hurtMarked = true;
            Look.show(p, Look.on(Look.FLIP, p).n(FEATHER));
            return 40;
        }
        if (s == OWN) { run(p, OWN, 15 + 15 * level); Look.show(p, Look.on(Look.FLIP, p).n(FEATHER)); return 75; }
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(4 + level), e -> e != p && (e instanceof Enemy || e instanceof Mob m && m.getTarget() == p))) {
            Vec3 v = e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.3);
            e.setDeltaMovement(v.x, .75 + .2 * level, v.z);
            e.hurtMarked = true;
            e.hurt(p.damageSources().indirectMagic(p, p), 2 * level);
        }
        Look.show(p, Look.on(Look.FLIP, p).n(UP | 16));
        return 18 - 2 * level;
    }
}
