package ua.rasy.folk.craft;

import java.util.*;
import java.util.function.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.*;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Випробування Мідного автомата: песик Гвинтик і млин, три деталі та прес, вали й баштовий годинник Дзиґар, паровий котел, заводний двобій. */
public final class CogTrials extends Play {
    private CogTrials() {}

    // ── Гвинтик ────────────────────────────────────────────────────────────

    /** Що робить Гвинтик, див. {@link Look#PUP}. */
    static final int LIMP = 0, RUN = 1, DIG = 2, WHEEL = 3, GLAD = 4, WINDING = 5;

    /** Заводний песик. Загубився — знайдеться поруч. */
    static Mob pup(Run r) {
        if (r.m.hasUUID("pup") && r.l().getEntity(r.m.getUUID("pup")) instanceof Mob m && m.isAlive()) return m;
        Mob m = r.spawn("minecraft:pig", near(r, 3, 6), 20, 0, Rasy.t("avtomat.pup"));
        if (m == null) return null;
        Run.bind(m);
        Run.set(m, Attributes.MOVEMENT_SPEED, .34);
        m.setInvulnerable(true); m.setSilent(true);
        r.m.putUUID("pup", m.getUUID());
        return m;
    }
    static void show(Run r, Mob m, int state, double wound) { if (m != null) Look.show(r.p, Look.on(Look.PUP, m).n(state).v(wound, 0)); }
    private static void bark(Run r, Mob m, double pitch) { noise(r, m.position(), SoundEvents.WOLF_AMBIENT, .8, pitch); }

    /** Біжить до місця; далеко — з'являється ближче. */
    private static void run(Run r, Mob m, Vec3 at, double speed) {
        if (m.distanceTo(r.p) > 28) { Vec3 n = near(r, 3, 6).getBottomCenter(); m.teleportTo(n.x, n.y, n.z); }
        m.getNavigation().moveTo(at.x, at.y, at.z, speed);
    }
    /** Тримається біля гравця. */
    static void heel(Run r, int state) {
        Mob m = pup(r);
        if (m == null) return;
        if (m.distanceTo(r.p) > 4) run(r, m, r.p.position(), 1); else { m.getNavigation().stop(); face(m, to(m, r.p.position())); }
        show(r, m, state, 1);
    }

    // ── I. перший оберт ────────────────────────────────────────────────────

    /** Гвинтик стоїть незаведений: поверни ключик п'ять разів. */
    static final class Wake extends Stage {
        private static final int TURNS = 5;
        @Override protected void begin(Run r) { Mob m = pup(r); if (m != null) m.setNoAi(true); show(r); }
        private void show(Run r) { CogTrials.show(r, pup(r), LIMP, have(r) / (double) TURNS); }
        @Override protected void second(Run r) { show(r); Avtomat.wind(r, 600); }
        @Override protected boolean touch(Run r, Entity e, ItemStack held) {
            if (!(e instanceof Mob m) || m != pup(r)) return false;
            if (Run.since(r.p, r.s(), "last") < 5) return true;
            r.s().putInt("last", r.p.tickCount);
            r.s().putInt("n", have(r) + 1);
            act(r, m, 1);
            noise(r, m.position(), SoundEvents.SPYGLASS_USE, 1, .7 + .12 * have(r));
            show(r);
            if (have(r) >= TURNS) { m.setNoAi(false); bark(r, m, 1.8); r.next(); }
            return true;
        }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return TURNS; }
        @Override protected BlockPos goal(Run r) { Mob m = pup(r); return m == null ? null : m.blockPosition(); }
    }

    /** Гвинтик нюшить і викопує ящики. Перший звичайний, другий на пружині: двічі стрибне геть, поки зловиш. */
    static final class Fetch extends Stage {
        private static final int HOPS = 2, AIR = 14;

        @Override protected void begin(Run r) { dig(r); }
        private static void dig(Run r) { r.s().putLong("c", near(r, 9, 17).asLong()); r.s().putInt("up", 0); r.s().putInt("wait", 0); }
        private static BlockPos box(Run r) { return BlockPos.of(r.s().getLong("c")); }
        private static boolean jack(Run r) { return r.s().getInt("n") == 1; }

        private static void show(Run r) {
            if (r.s().getInt("up") == 0 || r.s().getInt("air") > 0) return;
            Look.show(r.p, jack(r) ? Look.at(Look.JACK, box(r)).n(HOPS - r.s().getInt("hops")) : Look.at(Look.CRATE, box(r)).n(7));
        }

        @Override
        protected void second(Run r) {
            Avtomat.wind(r, 600);
            Mob m = pup(r);
            if (m == null) return;
            CompoundTag s = r.s();
            Vec3 at = box(r).getBottomCenter(), beside = at.subtract(to(m, at).scale(1.7));   // стоїть поруч, не в ящику
            if (m.position().distanceTo(at) < 1.1) m.setDeltaMovement(to(m, r.p.position()).scale(.3).add(0, .1, 0));
            if (s.getInt("up") > 0) {
                show(r);
                if (m.position().distanceTo(at) > 2.8) run(r, m, beside, 1.2); else { m.getNavigation().stop(); face(m, to(m, r.p.position())); }
                if (r.p.tickCount / 20 % 4 == 0) bark(r, m, 1.7);
                CogTrials.show(r, m, GLAD, 1);
                return;
            }
            int wait = s.getInt("wait") + 1;
            s.putInt("wait", wait);
            boolean there = m.position().distanceTo(at) < 2.4 || wait > 14;
            if (!there) { if (m.distanceTo(r.p) > 14) { m.getNavigation().stop(); face(m, to(m, r.p.position())); bark(r, m, 1.6); s.putInt("wait", wait - 1); } else run(r, m, beside, 1); CogTrials.show(r, m, RUN, 1); return; }
            int dig = s.getInt("dig") + 1;                                                     // три секунди лапами, тоді ящик вистромлюється
            s.putInt("dig", dig);
            m.getNavigation().stop();
            face(m, to(m, at));
            noise(r, at, SoundEvents.ROOTED_DIRT_BREAK, 1, .9);
            Look.show(r.p, Look.at(Look.DUG, at));
            CogTrials.show(r, m, DIG, 1);
            if (dig < 3) return;
            s.putInt("up", 1); s.remove("dig");
            r.place(box(r), mark());
            show(r);
        }

        @Override
        protected void tick(Run r) {
            int air = r.s().getInt("air");
            if (air <= 0) return;
            r.s().putInt("air", air - 1);
            if (air == 1) { r.place(box(r), mark()); noise(r, box(r).getCenter(), SoundEvents.CHAIN_FALL, 1, 1.3); show(r); }
        }

        @Override
        protected boolean click(Run r, BlockPos b, ItemStack held) {
            CompoundTag s = r.s();
            if (s.getInt("up") == 0 || s.getInt("air") > 0 || !b.equals(box(r))) return false;
            Vec3 at = b.getBottomCenter();
            if (jack(r) && s.getInt("hops") < HOPS) {
                s.putInt("hops", s.getInt("hops") + 1);
                Vec3 away = to(r.p, at);
                BlockPos to = Site.near(r.l(), BlockPos.containing(at.add(away.scale(6))), 0, 3, r.p.getRandom());
                if (to.equals(b)) to = near(r, 5, 8);
                r.placed(b); r.l().removeBlock(b, false);
                s.putLong("c", to.asLong()); s.putInt("air", AIR);
                Look.show(r.p, Look.from(Look.HOPPED, at, to.getBottomCenter()).n(AIR));
                noise(r, at, SoundEvents.SLIME_JUMP, 1.4, 1.4);
                r.bar(r.text("hopped"));
                return true;
            }
            Look.show(r.p, Look.at(Look.SPRUNG, at).n(jack(r) ? 1 : 0), took(r, at, 3));
            noise(r, at, SoundEvents.BARREL_OPEN, 1, 1.3);
            s.putInt("n", s.getInt("n") + 1);
            r.l().removeBlock(b, false);
            if (have(r) >= 2) r.next(); else dig(r);
            return true;
        }

        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 2; }
        @Override protected BlockPos goal(Run r) { return box(r); }
        @Override protected Component hint(Run r) { return r.text(r.s().getInt("up") == 0 ? "h1" : jack(r) ? "jack" : "open"); }
    }

    private static Look took(Run r, Vec3 at, int n) { return Look.from(Look.TOOK, at.add(0, .7, 0), r.p.position().add(0, 1.1, 0)).n(n); }

    /** Привід жорна: дванадцять обертів руками, а Гвинтик крутить поруч. На сьомому камінчик заклинює жорна: здай назад присівши. */
    static final class Mill extends Stage {
        private static final int TURNS = 12, JAM = 7;
        @Override protected void begin(Run r) { BlockPos at = near(r, 3, 7); r.s().putLong("c", at.asLong()); r.place(at, mark()); show(r); }
        private static boolean jam(Run r) { return r.s().getInt("n") == JAM && !r.s().getBoolean("free"); }
        private void show(Run r) { Look.show(r.p, Look.at(Look.MILL, goal(r)).v(have(r) / (double) TURNS, jam(r) ? 1 : 0)); }

        @Override protected void second(Run r) {
            show(r); Avtomat.wind(r, 600);
            Mob m = pup(r);
            if (m == null) return;
            Vec3 at = goal(r).getBottomCenter(), side = at.add(-1.8, 0, -.6);                       // біля корби, не перед колесом
            if (m.position().distanceTo(side) > .9) run(r, m, side, 1.1); else { m.getNavigation().stop(); face(m, to(m, at)); }
            CogTrials.show(r, m, Run.since(r.p, r.s(), "last") < 25 ? WHEEL : jam(r) ? DIG : RUN, 1);
        }

        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            if (!b.equals(goal(r))) return false;
            if (Run.since(r.p, r.s(), "last") < 6) return true;
            r.s().putInt("last", r.p.tickCount);
            if (jam(r)) {
                if (!r.p.isShiftKeyDown()) { r.bar(r.text("jam")); noise(r, b.getCenter(), SoundEvents.ANVIL_LAND, .5, 1.8); Look.show(r.p, Look.at(Look.WIND, b).n(1)); return true; }
                r.s().putBoolean("free", true);
                noise(r, b.getCenter(), SoundEvents.STONE_BREAK, 1.2, .8);
                Look.show(r.p, Look.at(Look.WIND, b).n(2));
                show(r);
                return true;
            }
            r.s().putInt("n", have(r) + 1);
            r.l().playSound(null, b, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, .7f, .7f + have(r) * .05f);
            show(r);
            Look.show(r.p, Look.at(Look.WIND, b));
            if (have(r) >= TURNS) { Look.show(r.p, took(r, b.getBottomCenter(), 4)); r.next(); }
            return true;
        }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return TURNS; }
        @Override protected BlockPos goal(Run r) { return BlockPos.of(r.s().getLong("c")); }
        @Override protected Component hint(Run r) { return r.text(jam(r) ? "jam" : "h2"); }
    }

    // ── II. самоскладання ──────────────────────────────────────────────────

    private static void print(Run r, int n) { Look.show(r.p, Look.on(Look.PRINT, r.p).n(n)); tower(r, n); }
    /** Мідна вежа, біля якої лежить деталь n: стоїть там, куди вела лінія. */
    private static void tower(Run r, int n) {
        if (!r.m.contains("tower" + n)) return;
        BlockPos at = BlockPos.of(r.m.getLong("tower" + n));
        if (Run.far(r.p, at) < 120 && Site.loaded(r.l(), at.getX(), at.getZ())) Look.show(r.p, Look.at(Look.TOWER, Site.top(r.l(), at.getX(), at.getZ())).n(n));
    }
    /** Деталь у руках: летить до гравця й стає на кресленні. */
    private static void got(Run r, Vec3 at, int n) { print(r, n + 1); Look.show(r.p, took(r, at, n), Look.on(Look.CLICK, r.p).n(n)); r.sound(SoundEvents.PLAYER_LEVELUP, 1.6f); }

    /** Село. Скринька-музика грає на трьох дзвонах; повтори за нею дві, три й чотири ноти. */
    static final class Chimes extends Stage {
        private static final int GAP = 12, FIRST = 2, LAST = 4;

        @Override protected void begin(Run r) {
            CompoundTag s = r.s();
            BlockPos c = near(r, 5, 9);
            Vec3 way = to(r.p, c.getBottomCenter()), side = new Vec3(-way.z, 0, way.x);
            s.putLong("box", spot(r, c.getBottomCenter().add(way.scale(2)), c).asLong());
            for (int i = 0; i < 3; i++) { BlockPos at = spot(r, c.getBottomCenter().add(side.scale((i - 1) * 2.2)), c); while (i > 0 && at.asLong() == s.getLong("b" + (i - 1))) at = at.above(); s.putLong("b" + i, at.asLong()); r.place(at, mark()); }
            s.putFloat("yaw", (float) yaw(way.scale(-1)));
            int[] tune = new int[LAST];
            for (int i = 0; i < LAST; i++) tune[i] = r.p.getRandom().nextInt(3);
            if (tune[0] == tune[1]) tune[1] = (tune[1] + 1) % 3;
            s.putIntArray("tune", tune); s.putInt("len", FIRST); s.putInt("play", -30);
            show(r);
        }
        private static BlockPos spot(Run r, Vec3 at, BlockPos or) { BlockPos b = BlockPos.containing(at), f = Site.floor(r.l(), b.getX(), or.getY(), b.getZ(), 3); return f != null ? f : b.atY(or.getY()); }
        private static BlockPos bell(Run r, int i) { return BlockPos.of(r.s().getLong("b" + i)); }
        private static BlockPos box(Run r) { return BlockPos.of(r.s().getLong("box")); }

        private static void show(Run r) {
            List<Look> all = new ArrayList<>();
            for (int i = 0; i < 3; i++) all.add(Look.at(Look.BELLS, bell(r, i)).n(i).yaw(r.s().getFloat("yaw")));
            all.add(Look.at(Look.SONGBOX, box(r)).n(r.s().getInt("len") - FIRST).v(r.s().contains("won") ? 1 : 0, 0).yaw(r.s().getFloat("yaw")));
            Look.show(r.p, all);
        }
        @Override protected void second(Run r) { print(r, 0); show(r); }

        private static void ring(Run r, int i, boolean bad) {
            Look.show(r.p, Look.at(Look.RUNG, bell(r, i)).n(i).v(bad ? 1 : 0, 0));
            r.l().playSound(null, bell(r, i), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 2, bad ? .5f : new float[]{.79f, 1, 1.41f}[i]);
        }

        @Override
        protected void tick(Run r) {
            CompoundTag s = r.s();
            if (s.contains("won")) { int w = s.getInt("won") - 1; s.putInt("won", w); if (w == 14) got(r, box(r).getBottomCenter(), 0); if (w <= 0) r.next(); return; }
            if (!s.contains("play")) return;
            int t = s.getInt("play") + 1;
            s.putInt("play", t);
            if (t < 0 || t % GAP != 0) return;
            if (t / GAP >= s.getInt("len")) { s.remove("play"); s.putInt("got", 0); r.bar(r.text("yours")); return; }
            ring(r, s.getIntArray("tune")[t / GAP], false);
        }

        @Override
        protected boolean click(Run r, BlockPos b, ItemStack held) {
            CompoundTag s = r.s();
            for (int i = 0; i < 3; i++) if (b.equals(bell(r, i))) {
                if (s.contains("play") || s.contains("won")) return true;
                boolean ok = s.getIntArray("tune")[s.getInt("got")] == i;
                ring(r, i, !ok);
                if (!ok) { r.bar(r.text("falsch")); s.putInt("play", -24); return true; }
                s.putInt("got", s.getInt("got") + 1);
                if (s.getInt("got") < s.getInt("len")) return true;
                if (s.getInt("len") == LAST) { s.putInt("won", 34); noise(r, box(r).getCenter(), SoundEvents.CHEST_OPEN, 1, 1.4); }
                else { s.putInt("len", s.getInt("len") + 1); s.putInt("play", -24); }
                show(r);
                return true;
            }
            return false;
        }
        @Override protected int have(Run r) { return Math.max(0, r.s().getInt("len") - FIRST) + (r.s().contains("won") ? 1 : 0); }
        @Override protected int need(Run r) { return LAST - FIRST + 1; }
        @Override protected BlockPos goal(Run r) { return bell(r, 1); }
    }

    /** Портал. Колбу обсіли іржаві жуки: спершу перебий їх. */
    static final class Mites extends Stage {
        private static final int MANY = 5;
        @Override protected void begin(Run r) {
            BlockPos c = near(r, 7, 12);
            r.s().putLong("c", c.asLong());
            for (int i = 0; i < MANY; i++) {
                Mob m = r.spawn("minecraft:cave_spider", Site.near(r.l(), c, 1, 3, r.p.getRandom()), 14, 3, null);
                if (m == null) continue;
                m.setSilent(true);
                m.targetSelector.removeAllGoals(g -> true);
                r.s().putInt("all", r.s().getInt("all") + 1);
            }
            r.place(c, mark());
            show(r);
        }
        private void show(Run r) { print(r, 1); Look.show(r.p, Look.at(Look.PART, goal(r)).n(1).v(have(r) < need(r) ? 1 : 0, 0)); }

        @Override protected void second(Run r) {
            show(r);
            Vec3 c = goal(r).getBottomCenter();
            boolean near = r.p.position().distanceTo(c) < 9 || r.s().getInt("n") > 0;
            var all = r.mine(48);
            if (all.isEmpty()) r.s().putInt("n", need(r));
            for (Mob m : all) {
                if (near) { if (!r.p.isCreative()) m.setTarget(r.p); }
                else if (m.position().distanceTo(c) > 2) m.getNavigation().moveTo(c.x, c.y, c.z, .8); else face(m, to(m, c));
                if (r.p.getRandom().nextInt(4) == 0) noise(r, m.position(), SoundEvents.CHAIN_HIT, .8, 1.6);
            }
        }
        @Override protected void died(Run r, LivingEntity dead, Entity killer) { if (Quests.mine(dead, r.p)) { r.s().putInt("n", Math.min(need(r), have(r) + 1)); show(r); } }
        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            if (!b.equals(goal(r))) return false;
            if (have(r) < need(r)) { r.bar(r.text("gnawed")); return true; }
            got(r, b.getBottomCenter(), 1);
            r.next();
            return true;
        }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return Math.max(1, r.s().getInt("all")); }
        @Override protected BlockPos goal(Run r) { return BlockPos.of(r.s().getLong("c")); }
        @Override protected Component hint(Run r) { return r.text(have(r) < need(r) ? "h3" : "take"); }
        @Override protected void end(Run r) { r.each(64, r::vanish); }
    }

    /** На скільки градусів повернулася турель за t тактів: чверть кола ривком, тоді стоїть і вдивляється. */
    public static double turn(double t) { double q = t / 44, f = Mth.clamp((q - Math.floor(q)) * 2.4, 0, 1); return 90 * (Math.floor(q) + f * f * (3 - 2 * f)); }

    /** Аванпост. Пружина стирчить у турелі з потилиці: зайди ззаду й висмикни. Навприсядки вона бачить удвічі ближче. */
    static final class Sentry extends Stage {
        private static final double SEES = 12;
        private static final int CHARGE = 14, HALF = 34;

        @Override protected void begin(Run r) { BlockPos at = near(r, 9, 16); r.s().putLong("c", at.asLong()); r.s().putInt("base", r.p.getRandom().nextInt(4) * 90); r.place(at, mark()); show(r); }
        private static double yaw(Run r) { return r.s().getInt("base") + turn(r.s().getInt("t")); }
        private void show(Run r) {
            print(r, 2);
            Look.show(r.p, Look.at(Look.SENTRY, goal(r)).yaw(r.s().getInt("base")).age(r.s().getInt("t")).n((r.s().contains("won") ? 1 : 0) | (r.s().getInt("alert") > 0 ? 2 : 0)));
        }
        @Override protected void second(Run r) { show(r); }

        /** Кут між поглядом турелі й гравцем. */
        private double off(Run r) { Vec3 c = goal(r).getBottomCenter(); return Math.abs(Mth.wrapDegrees(Play.yaw(r.p.position().subtract(c)) - yaw(r))); }

        @Override
        protected void tick(Run r) {
            CompoundTag s = r.s();
            if (s.contains("won")) { int w = s.getInt("won") - 1; s.putInt("won", w); if (w <= 0) r.next(); return; }
            int alert = s.getInt("alert");
            Vec3 eye = goal(r).getBottomCenter().add(0, 1.4, 0), me = r.p.getEyePosition();
            boolean seen = !r.p.isCreative() && !r.p.isSpectator() && eye.distanceTo(me) < (r.p.isShiftKeyDown() ? SEES / 2 : SEES) && off(r) < HALF
                    && r.l().clip(new ClipContext(eye, me, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, r.p)).getType() == HitResult.Type.MISS;
            if (alert <= 0) s.putInt("t", s.getInt("t") + 1);                                  // хто попався на око, на того вона й дивиться
            if (alert < 0) { s.putInt("alert", alert + 1); return; }
            if (alert == 0 && !seen) return;
            s.putInt("alert", alert + 1);
            if (alert == 0) { noise(r, eye, SoundEvents.NOTE_BLOCK_BIT.value(), 2, 2); show(r); }
            if (alert < CHARGE) return;
            s.putInt("alert", -30);
            show(r);
            Vec3 to = r.p.position().add(0, 1, 0);
            Look.show(r.p, Look.from(Look.ZAPPED, eye, to));
            noise(r, eye, SoundEvents.FIREWORK_ROCKET_BLAST, 1.4, 1.5);
            if (seen && r.p.hurt(r.l().damageSources().magic(), 5)) { Vec3 w = to.subtract(eye).multiply(1, 0, 1).normalize(); r.p.push(w.x * .9, .3, w.z * .9); r.p.hurtMarked = true; }
        }

        @Override
        protected boolean click(Run r, BlockPos b, ItemStack held) {
            if (!b.equals(goal(r))) return false;
            if (r.s().contains("won")) return true;
            if (off(r) < 105) { r.bar(r.text("behind")); if (r.s().getInt("alert") == 0) r.s().putInt("alert", 1); return true; }
            r.s().putInt("won", 40);
            show(r);
            got(r, b.getBottomCenter(), 2);
            noise(r, b.getCenter(), SoundEvents.ITEM_BREAK, 1.6, .6);
            return true;
        }
        @Override protected int have(Run r) { return r.s().contains("won") ? 1 : 0; }
        @Override protected BlockPos goal(Run r) { return BlockPos.of(r.s().getLong("c")); }
    }

    /** Дорога до чергової деталі: креслення висить поруч. */
    static Reach way(int n) { return new Reach(18, 150) { @Override protected void second(Run r) { if (r.s().contains("to")) r.m.putLong("tower" + n, r.s().getLong("to")); print(r, n); super.second(r); } }; }

    // ── III. вали ──────────────────────────────────────────────────────────

    /** Три вали по три гнізда. Шестерня множить оберти на пів, один чи два; рівно дев'ять шестерень на все. За валами спить Дзиґар: із кожним валом у нього загоряється око. */
    static final class Gears extends Stage {
        static final int[] WANT = {5, 6, 7};             // 2^5, 2^6, 2^7 об/хв

        @Override protected void begin(Run r) {
            BlockPos c = near(r, 6, 9).offset(-3, 0, -3);
            long[] at = new long[12];
            for (int i = 0; i < 3; i++) {                                                      // кожен вал рівний, а ніжки дістають до землі
                int y = Integer.MIN_VALUE;
                for (int j = 0; j < 4; j++) { BlockPos f = Site.floor(r.l(), c.getX() + 2 * j + 1, c.getY(), c.getZ() + 3 * i, 4); if (f != null) y = Math.max(y, f.getY()); }
                if (y == Integer.MIN_VALUE) y = c.getY();
                for (int j = 0; j < 4; j++) at[i * 4 + j] = new BlockPos(c.getX() + 2 * j + 1, y, c.getZ() + 3 * i).asLong();
            }
            r.s().putLongArray("at", at);
            BlockPos den = Site.floor(r.l(), c.getX() + 12, c.getY(), c.getZ() + 3, 8);
            r.m.putLong("den", (den != null ? den : BlockPos.of(at[7]).east(4)).asLong());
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

        static BlockPos slot(Run r, int k) { return BlockPos.of(r.s().getLongArray("at")[k / 3 * 4 + k % 3]); }
        private static BlockPos dial(Run r, int i) { return BlockPos.of(r.s().getLongArray("at")[i * 4 + 3]).above(); }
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
            for (int i = 0; i < 3; i++) all.add(Look.at(Look.SHAFT, dial(r, i)).n(Math.max(0, speed(r, i)) << 16 | from[i] << 8 | WANT[i]).v(speed(r, i) == WANT[i] ? 1 : 0, 0));
            all.add(Look.at(Look.SLEEPER, den(r)).yaw(90).n(have(r)));
            Look.show(r.p, all);
            r.bar(r.text("stock", pool[2], pool[1], pool[0]));
        }

        @Override protected void second(Run r) { show(r); }
        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            for (int k = 0; k < 9; k++) if (b.equals(slot(r, k))) {
                int[] now = r.s().getIntArray("now"), pool = r.s().getIntArray("pool");
                int g = now[k], was = have(r);
                if (g > 0) pool[g - 1]++;
                do g = (g + 1) % 4; while (g > 0 && pool[g - 1] == 0);
                if (g > 0) pool[g - 1]--;
                now[k] = g;
                r.s().putIntArray("now", now); r.s().putIntArray("pool", pool);
                r.l().playSound(null, b, SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 1, .8f + g * .2f);
                Look.show(r.p, Look.at(Look.CLICK, b).n(4));
                show(r);
                if (have(r) > was) noise(r, den(r).getCenter(), SoundEvents.BELL_BLOCK, 2, .5 + .1 * have(r));
                if (have(r) == 3) { r.l().playSound(null, b, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1, .7f); r.next(); }
                return true;
            }
            return false;
        }
        @Override protected int have(Run r) { int n = 0; for (int i = 0; i < 3; i++) if (speed(r, i) == WANT[i]) n++; return n; }
        @Override protected int need(Run r) { return 3; }
    }
    /** Скільки тактів стрілка Дзиґаря йде по колу. */
    public static final int AROUND = 62;
    /** Скільки градусів вона пройшла за t тактів: два оберти, другий швидший. */
    public static double sweep(double t) { double q = Mth.clamp(t / AROUND, 0, 1); return -720 * (.75 * q + .25 * q * q); }

    private static BlockPos den(Run r) { return BlockPos.of(r.m.getLong("den")); }

    /**
     * Дзиґар, баштовий годинник на ногах. Поки ключ у спині заведений, він майже не відчуває ударів. Молот застрягає в землі: забіжи за спину й поверни ключ (ПКМ).
     * Три повороти, і завод скінчився: стоїть і приймає все. Решта прийомів: стрілка по колу (перестрибни), зозулі-бомби й стрибок на пружинах.
     */
    static final class Dzyhar extends Duel {
        static final int HAMMER = 1, SWEEP = 2, BIRDS = 3, LEAP = 4, STUCK = 5, DOWN = 6, WAKE = 7, REWIND = 8;
        static final int TURNS = 3, STILL = 56, LOOSE = 130, FLY = 26, JUMP = 18;
        static final double REACH = 7;

        Dzyhar() {
            super(Foe.of("", "", "minecraft:ravager"), 160, 8, "dzyhar");
            dress((r, m) -> {
                m.goalSelector.removeAllGoals(g -> !(g instanceof FloatGoal));
                m.targetSelector.removeAllGoals(g -> true);
                m.setSilent(true);
                Run.set(m, Attributes.KNOCKBACK_RESISTANCE, 1);
                if (r.m.contains("den") && den(r).closerThan(r.p.blockPosition(), 40)) { Vec3 at = den(r).getBottomCenter(); m.teleportTo(at.x, at.y, at.z); face(m, Vec3.directionFromRotation(0, 90)); }
                r.s().putInt("left", TURNS);
                start(r, m, WAKE);
                r.say("wakes");
                noise(r, m.position(), SoundEvents.BELL_BLOCK, 3, .4);
                show(r, m);
            });
            each(Dzyhar::show);
        }

        private static void show(Run r, Mob m) { int v = r.s().getInt("move"); Look.show(r.p, Look.on(Look.DZYHAR, m).n(r.s().getInt("left")).v(v == DOWN ? 1 : 0, v == STUCK ? 1 : 0)); }
        private static void start(Run r, Mob m, int move) { r.s().putInt("move", move); r.s().putInt("t", 0); m.getNavigation().stop(); if (move > 0) act(r, m, move); show(r, m); }

        @Override
        protected void dealt(Run r, LivingEntity to, DamageSource src, float amount) {
            if (to != foe(r) || !to.isAlive() || r.s().getInt("move") == DOWN) return;
            to.heal(amount * .7f);
            if (Run.since(r.p, r.s(), "told") > 200) { r.s().putInt("told", r.p.tickCount); r.bar(r.text("armour")); }
        }

        /** Ключ повертає лише той, хто стоїть за спиною, і раз за одне застрягання. */
        @Override
        protected boolean touch(Run r, Entity e, ItemStack held) {
            if (e != foe(r) || !(e instanceof Mob m)) return false;
            if (r.s().getInt("move") != STUCK) return true;
            if (to(m, r.p.position()).dot(Vec3.directionFromRotation(0, m.yBodyRot)) > -.1) { r.bar(r.text("back")); return true; }
            int left = r.s().getInt("left") - 1;
            r.s().putInt("left", left);
            Look.show(r.p, Look.on(Look.KEYED, m).n(left));
            noise(r, m.position(), SoundEvents.CHAIN_BREAK, 2, .6 + .2 * left);
            if (left > 0) { r.bar(r.text("turned", left)); start(r, m, 0); r.s().putInt("t", -8); }
            else { r.say("loose"); start(r, m, DOWN); noise(r, m.position(), SoundEvents.BELL_RESONATE, 2, .5); }
            return true;
        }

        @Override
        protected void tick(Run r) {
            CompoundTag s = r.s();
            Mob m = foe(r);
            if (m == null || !m.isAlive()) return;
            birds(r, m);
            int t = s.getInt("t") + 1, move = s.getInt("move");
            s.putInt("t", t);
            boolean wild = m.getHealth() < m.getMaxHealth() * .5;
            double far = m.distanceTo(r.p);
            Vec3 me = r.p.position();
            if (move == 0) {
                if (far > 4) { if (t % 8 == 0) m.getNavigation().moveTo(r.p, wild ? 1.05 : .85); } else { m.getNavigation().stop(); face(m, to(m, me)); }
                if (t % 11 == 0) noise(r, m.position(), SoundEvents.NOTE_BLOCK_HAT.value(), 1.5, .6);
                if (t < (wild ? 22 : 36)) return;
                int c = s.getInt("count");
                s.putInt("count", c + 1);
                move = c % 2 == 0 ? far < 6.5 ? HAMMER : LEAP : c % 4 == 1 ? far < REACH + 1 ? SWEEP : BIRDS : far < 5 && wild ? SWEEP : BIRDS;
                start(r, m, move);
                noise(r, m.position(), SoundEvents.IRON_GOLEM_ATTACK, 1.4, .5);
                return;
            }
            m.getNavigation().stop();
            switch (move) {
                case WAKE -> { if (t % 10 == 0 && t < 50) noise(r, m.position(), SoundEvents.NOTE_BLOCK_HAT.value(), 2, .5 + t * .02); if (t >= 60) start(r, m, 0); }
                case HAMMER -> {
                    if (t < 15) face(m, to(m, me));
                    if (t == 21) {
                        Vec3 at = m.position().add(Vec3.directionFromRotation(0, m.yBodyRot).scale(3.2));
                        Look.show(r.p, Look.at(Look.THUMPED, at));
                        noise(r, at, SoundEvents.GENERIC_EXPLODE.value(), 1.4, .6); noise(r, at, SoundEvents.ANVIL_LAND, 1, .5);
                        if (flat(me, at) < 2.7 && Math.abs(me.y - at.y) < 2.5) strike(r, m, 10, .9, .4);
                    }
                    if (t >= 28) { start(r, m, STUCK); r.bar(r.text("stuck")); }
                }
                case STUCK -> { if (t % 12 == 0) noise(r, m.position(), SoundEvents.CHAIN_HIT, 1.4, .6); if (t >= STILL) start(r, m, 0); }
                case SWEEP -> {
                    if (t == 14) { s.putFloat("aim", (float) yaw(to(m, me)) + 100); Look.show(r.p, Look.on(Look.SWEPT, m).yaw(s.getFloat("aim")).n(AROUND)); noise(r, m.position(), SoundEvents.TRIDENT_RIPTIDE_1.value(), 1.2, .6); }
                    if (t > 14 && t <= 14 + AROUND) {
                        double a = s.getFloat("aim") + sweep(t - 14);
                        if (far < REACH && Math.abs(Mth.wrapDegrees(yaw(to(m, me)) - a)) < 13 && me.y < m.getY() + .55 && Run.since(r.p, s, "cut") > 12) { s.putInt("cut", r.p.tickCount); strike(r, m, 7, .5, .3); }
                        if ((t - 14) % 9 == 0) noise(r, m.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.4, .6);
                    }
                    if (t >= 24 + AROUND) start(r, m, 0);
                }
                case BIRDS -> {
                    face(m, to(m, me));
                    int n = wild ? 5 : 4;
                    if (t >= 14 && (t - 14) % 8 == 0 && (t - 14) / 8 < n) {
                        double a = r.p.getRandom().nextDouble() * 6.283, d = (t - 14) / 8 == 1 ? 0 : 1 + 2.2 * r.p.getRandom().nextDouble();
                        bird(r, m, me.add(Math.cos(a) * d, 0, Math.sin(a) * d).add(r.p.getDeltaMovement().multiply(1, 0, 1).scale(6)));
                    }
                    if (t >= 30 + 8 * n) start(r, m, 0);
                }
                case LEAP -> {
                    if (t < 14) face(m, to(m, me));
                    if (t == 14) {
                        Vec3 d = me.subtract(m.position());
                        s.putDouble("jx", d.x / JUMP); s.putDouble("jz", d.z / JUMP); s.putDouble("jy", d.y / JUMP);
                        Look.show(r.p, Look.at(Look.LANDING, me).n(JUMP));
                        noise(r, m.position(), SoundEvents.SLIME_JUMP, 2, .5);
                    }
                    if (t >= 14 && t < 14 + JUMP) { m.setDeltaMovement(s.getDouble("jx"), s.getDouble("jy") + .72 - .08 * (t - 14), s.getDouble("jz")); m.hasImpulse = true; m.hurtMarked = true; m.resetFallDistance(); }
                    if (t == 14 + JUMP) {
                        m.setDeltaMovement(Vec3.ZERO); m.resetFallDistance();
                        Look.show(r.p, Look.at(Look.THUMPED, m.position()));
                        noise(r, m.position(), SoundEvents.GENERIC_EXPLODE.value(), 1.6, .5);
                        if (m.distanceTo(r.p) < 3.6) strike(r, m, 9, 1.1, .5);
                    }
                    if (t >= 46) start(r, m, STUCK);                                             // пружини осіли: теж нагода
                }
                case DOWN -> { if (t % 20 == 0) noise(r, m.position(), SoundEvents.FIRE_EXTINGUISH, .8, .6); if (t >= LOOSE) start(r, m, REWIND); }
                default -> { if (t % 6 == 0) noise(r, m.position(), SoundEvents.SPYGLASS_USE, 2, .5 + t * .015); if (t >= 36) { s.putInt("left", TURNS); start(r, m, 0); } }
            }
        }

        private static void bird(Run r, Mob m, Vec3 at) {
            if (!r.s().contains("birds")) r.s().put("birds", new ListTag());
            CompoundTag c = new CompoundTag();
            c.putDouble("x", at.x); c.putDouble("y", at.y); c.putDouble("z", at.z); c.putInt("n", FLY);
            r.s().getList("birds", Tag.TAG_COMPOUND).add(c);
            Look.show(r.p, Look.from(Look.BIRD, m.position().add(Vec3.directionFromRotation(0, m.yBodyRot).scale(.8)).add(0, 1.8, 0), at).n(FLY));
            noise(r, m.position(), SoundEvents.NOTE_BLOCK_FLUTE.value(), 2, 1.5); noise(r, m.position(), SoundEvents.PARROT_FLY, 1.5, 1);
        }
        private static void birds(Run r, Mob m) {
            ListTag all = r.s().getList("birds", Tag.TAG_COMPOUND);
            for (int i = all.size() - 1; i >= 0; i--) {
                CompoundTag c = all.getCompound(i);
                int n = c.getInt("n") - 1;
                c.putInt("n", n);
                if (n > 0) continue;
                all.remove(i);
                Vec3 at = new Vec3(c.getDouble("x"), c.getDouble("y"), c.getDouble("z"));
                noise(r, at, SoundEvents.GENERIC_EXPLODE.value(), .8, 1.5);
                if (r.p.position().distanceTo(at) < 2.1) strike(r, m, 6, .4, .3);
            }
        }

        @Override protected Component hint(Run r) { return r.text(r.s().getInt("move") == DOWN ? "beat" : r.s().getInt("move") == STUCK ? "stuck" : "h1"); }
    }

    // ── IV. серце пари ─────────────────────────────────────────────────────

    /** Котел їсть вугілля й дає пару. Навприсядки ПКМ відкриває клапан: пара змітає всіх довкола, та жар падає. Труби лускають, їх треба підбити. */
    static final class Boiler extends Hold {
        private static final int FULL = 100, HP = 60, VENT = 30, PIPES = 4, BLOWS = 3;

        Boiler() {
            super(420, 35, (r, i) -> {
                foes(r, 2 + i / 3, "minecraft:husk");
                if (i % 3 == 2) foes(r, 1, "minecraft:creeper");
                if (i % 4 == 3) foes(r, 2, "minecraft:skeleton");
            });
            guard(HP); soft();
        }

        @Override protected BlockPos center(Run r) { return near(r, 3, 6); }
        private static BlockPos pipe(Run r, int i) { return BlockPos.of(r.s().getLong("pipe" + i)); }

        @Override
        protected void begin(Run r) {
            super.begin(r);
            r.s().putInt("heat", FULL / 2);
            BlockPos c = middle(r);
            r.place(c, mark());
            for (int i = 0; i < PIPES; i++) {
                double a = i * 1.571 + .785;
                int x = c.getX() + (int) Math.round(Math.cos(a) * 5), z = c.getZ() + (int) Math.round(Math.sin(a) * 5);
                BlockPos at = Site.floor(r.l(), x, c.getY(), z, 4);
                at = at != null ? at : new BlockPos(x, c.getY(), z);
                r.s().putLong("pipe" + i, at.asLong());
                r.place(at, mark());
            }
            show(r);
        }

        private static void show(Run r) {
            List<Look> all = new ArrayList<>(List.of(Look.at(Look.BOILER, middle(r)).v(r.s().getInt("heat") / (double) FULL, Math.max(0, r.s().getInt("hp")) / (double) HP)));
            for (int i = 0; i < PIPES; i++) all.add(Look.from(Look.LEAK, pipe(r, i).getBottomCenter(), middle(r).getBottomCenter()).n(r.s().getInt("leak" + i)));
            Look.show(r.p, all);
        }
        private static int leaks(Run r) { int n = 0; for (int i = 0; i < PIPES; i++) if (r.s().getInt("leak" + i) > 0) n++; return n; }

        @Override
        protected void second(Run r) {
            CompoundTag s = r.s();
            int left = s.getInt("clock"), h = s.getInt("heat") - 1 - leaks(r);
            s.putInt("heat", h);
            if (h <= 0) { r.broken("cold"); return; }
            if (h == FULL / 5) { r.note("fading"); r.sound(SoundEvents.FIRE_EXTINGUISH, .7f); }
            if (left < 400 && left % 50 == 20 && leaks(r) < 2) {
                int i = r.p.getRandom().nextInt(PIPES);
                if (s.getInt("leak" + i) == 0) { s.putInt("leak" + i, BLOWS); r.bar(r.text("leak")); noise(r, pipe(r, i).getCenter(), SoundEvents.GENERIC_EXPLODE.value(), .8, 1.8); }
            }
            show(r);
            super.second(r);
        }

        @Override
        protected boolean click(Run r, BlockPos b, ItemStack held) {
            CompoundTag s = r.s();
            for (int i = 0; i < PIPES; i++) if (b.equals(pipe(r, i))) {
                int n = s.getInt("leak" + i);
                if (n == 0 || Run.since(r.p, s, "blow") < 5) return true;
                s.putInt("blow", r.p.tickCount);
                s.putInt("leak" + i, n - 1);
                Look.show(r.p, Look.at(Look.PATCHED, b).n(n - 1));
                r.l().playSound(null, b, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, .7f, 1.2f + .2f * (BLOWS - n));
                show(r);
                return true;
            }
            if (!b.equals(middle(r))) return false;
            int h = s.getInt("heat");
            if (r.p.isShiftKeyDown()) {
                if (h <= VENT + 5) { r.bar(r.text("weak")); return true; }
                if (Run.since(r.p, s, "vent") < 60) return true;
                s.putInt("vent", r.p.tickCount);
                s.putInt("heat", h - VENT);
                Vec3 c = b.getBottomCenter();
                Look.show(r.p, Look.at(Look.VENTED, c));
                noise(r, c, SoundEvents.FIRE_EXTINGUISH, 2, .5); noise(r, c, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 2, .7);
                for (Mob m : r.mine(24)) if (m.position().distanceTo(c) < 9) {
                    Vec3 w = m.position().subtract(c).multiply(1, 0, 1).normalize();
                    m.hurt(r.l().damageSources().playerAttack(r.p), 9);
                    m.push(w.x * 1.7, .5, w.z * 1.7); m.hurtMarked = true;
                    m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
                }
                show(r);
                return true;
            }
            if (!held.is(ItemTags.COALS)) { r.note("wrong_item"); return true; }
            if (h > FULL * .9) { r.note("too_hot"); return true; }
            held.consume(1, r.p);
            s.putInt("heat", Math.min(FULL, h + FULL / 4));
            r.l().playSound(null, b, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1, .8f);
            Look.show(r.p, Look.at(Look.STOKE, b));
            show(r);
            return true;
        }
        @Override protected BlockPos goal(Run r) { return middle(r); }
    }

    // ── V. повстання машин ─────────────────────────────────────────────────

    /** Гвинтик перебігає полем бою: стань поруч, і він закрутить ключ. Біля стіни навприсядки ключ теж крутиться, та повільніше. */
    static void battle(Run r, int full) {
        int w = r.m.getInt("wind");
        Mob m = pup(r);
        boolean near = m != null && m.distanceTo(r.p) < 2.8;
        boolean wall = r.p.isShiftKeyDown() && Direction.Plane.HORIZONTAL.stream().anyMatch(d -> { BlockPos at = r.p.blockPosition().relative(d); return r.l().getBlockState(at).isFaceSturdy(r.l(), at, d.getOpposite()); });
        int now = near ? Math.min(full, w + 14) : wall ? Math.min(full, w + 6) : Math.max(0, w - 1);
        r.m.putInt("wind", now);
        if (now > w) r.l().playSound(null, r.p.blockPosition(), SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 1, .6f + now / 200f);
        if (now == 20 && w > now) r.note("winding_down");
        Look.show(r.p, Look.on(Look.WOUND, r.p).v(now / (double) full, now > w ? 1 : 0));
        if (m == null) return;
        int stay = r.m.getInt("stay") - 1;
        if (near) { stay = Math.min(stay, 5); m.getNavigation().stop(); face(m, to(m, r.p.position())); }
        else if (stay <= 0 || m.distanceTo(r.p) > 20) { stay = 14; run(r, m, near(r, 7, 12).getBottomCenter(), 1.3); bark(r, m, 1.7); }
        r.m.putInt("stay", stay);
        show(r, m, near ? WINDING : now < full / 3 ? GLAD : RUN, 1);
    }
}
