package ua.rasy.folk.magic;

import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import ua.rasy.*;
import ua.rasy.folk.*;

/**
 * Випробування Чугайстра: сліди кам'яної сестри, викрадені дзвони, танець у колі, суперник серед менгірів і гора.
 * Кожен удар ворога спершу видно ({@link Look#ACTED}), і лише тоді він влучає, тож від нього можна ухилитися.
 */
final class HillTrials {
    /** Роль отамана для {@link Quests#GUISE}. */
    private static final int OTAMAN = 11;
    /** Прийоми отамана. */
    static final int THROW = 1, WHISTLE = 2;
    /** Прийоми суперника; оглушений — 4, як і в інших. */
    static final int SLAM = 1, HURL = 2, CHARGE = 3, DAZED = 4, HOOK = 5;

    static BlockState mark() { return Rasy.MARK.get().defaultBlockState(); }
    private static BlockState air() { return Blocks.AIR.defaultBlockState(); }

    // ── спільне ────────────────────────────────────────────────────────────

    private static void act(Run r, Mob m, int move) { Look.show(r.p, Look.on(Look.ACTED, m).n(move)); }
    private static void noise(Run r, Vec3 at, SoundEvent s, double volume, double pitch) { r.l().playSound(null, BlockPos.containing(at), s, SoundSource.HOSTILE, (float) volume, (float) pitch); }
    private static Vec3 to(Entity a, Vec3 b) { Vec3 f = b.subtract(a.position()).multiply(1, 0, 1); return f.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : f.normalize(); }
    private static void face(Mob m, Vec3 way) { float y = (float) yaw(way); m.setYRot(y); m.yBodyRot = y; m.yHeadRot = y; }
    private static double yaw(Vec3 way) { return Math.toDegrees(Math.atan2(-way.x, way.z)); }
    private static double flat(Vec3 a, Vec3 b) { return Math.hypot(a.x - b.x, a.z - b.z); }
    private static BlockPos near(Run r, double min, double max) { return Site.near(r.l(), r.p.blockPosition(), min, max, r.p.getRandom()); }

    /** Удар ворога: шкода й відкидання від нього. */
    private static void strike(Run r, LivingEntity by, float damage, double away, double up) {
        if (r.p.isCreative() || !r.p.hurt(r.l().damageSources().mobAttack(by), damage)) return;
        Vec3 w = to(by, r.p.position());
        r.p.push(w.x * away, up, w.z * away);
        r.p.hurtMarked = true;
    }

    /** Трухляки лізуть із землі; капелюшок гриба не дає їм згоріти вдень. */
    static void rotten(Run r, int n) {
        for (int i = 0; i < n; i++) {
            Mob m = r.foe("minecraft:zombie", 10, 16, 0, 0, null);
            if (m != null) m.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.STONE_BUTTON));
        }
    }

    private static Mob brigand(Run r, BlockPos at, boolean bow) {
        Mob m = r.spawn(bow ? "minecraft:pillager" : "minecraft:vindicator", at, 24, bow ? 0 : 6, r.text(bow ? "archer" : "brigand"));
        if (m != null) { Run.set(m, Attributes.FOLLOW_RANGE, 40); if (!r.p.isCreative()) m.setTarget(r.p); }
        return m;
    }

    // ── I. сліди сестри ────────────────────────────────────────────────────

    /** Пройдений слід розквітає, а земля хвилею веде до наступного. */
    static void tracks(Run r) {
        var all = Marks.all(r);
        List<Look> out = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            BlockPos at = BlockPos.of(all.get(i).getLong("p"));
            boolean on = i + 1 < all.size();
            Vec3 d = on ? BlockPos.of(all.get(i + 1).getLong("p")).getCenter().subtract(at.getCenter()) : Vec3.ZERO;
            out.add(Look.at(Look.TRACK, at).n(i).v(all.get(i).getInt("lit") > 0 ? 1 : 0, on ? 1 : 0).yaw(on ? yaw(d) : i * 57));
        }
        Look.show(r.p, out);
    }

    /** Кам'яна сестра підводиться із землі. Після слідів вітається і йде назад у скелю, на вершині прокидається зовсім. */
    static final class Sister extends Stage {
        private final int scene, seconds;
        Sister(int scene, int seconds) { this.scene = scene; this.seconds = seconds; }

        @Override
        protected void begin(Run r) {
            r.s().putLong("at", near(r, 5, 8).asLong());
            r.say(scene == 0 ? "sister" : "awake");
            show(r);
        }

        private void show(Run r) {
            BlockPos at = BlockPos.of(r.s().getLong("at"));
            Look.show(r.p, Look.at(Look.SISTER, at).n(scene).yaw(yaw(r.p.position().subtract(at.getBottomCenter()))).age(r.s().getInt("n") * 20));
        }

        @Override
        protected void second(Run r) {
            int n = r.s().getInt("n") + 1;
            r.s().putInt("n", n);
            if (n >= seconds) { r.next(); return; }
            show(r);
        }

        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return seconds; }
    }

    // ── II. дзвони ─────────────────────────────────────────────────────────

    private static BlockPos belfry(Run r) { return BlockPos.of(r.m.getLong("belfry")); }
    private static void belfry(Run r, boolean ring) { if (Run.far(r.p, belfry(r)) < 90) Look.show(r.p, Look.at(Look.BELFRY, belfry(r)).n(r.m.getInt("hung")).v(ring ? 1 : 0, 0)); }

    /** Дорога до табору. Порожня дзвіниця стоїть там, де квест почався: туди й нести дзвони. */
    static final class Way extends Reach {
        Way() { super(24, 230); }
        @Override protected void begin(Run r) {
            if (!r.m.contains("belfry")) r.m.putLong("belfry", near(r, 6, 11).asLong());
            super.begin(r);
            belfry(r, false);
        }
        @Override protected void second(Run r) { belfry(r, false); super.second(r); }
    }

    /** Табір опришків: дзвін на козлах, намет і вогнище. У другому таборі сам отаман. */
    static final class Camp extends Stage {
        private final int no;
        Camp(int no) { this.no = no; }

        @Override
        protected void begin(Run r) {
            BlockPos bell = near(r, 9, 15);
            r.s().putLong("bell", bell.asLong());
            r.place(bell, mark());
            var rnd = r.p.getRandom();
            r.s().putLong("tent", Site.near(r.l(), bell, 5, 8, rnd).asLong());
            r.s().putLong("fire", Site.near(r.l(), bell, 3, 4, rnd).asLong());
            for (int i = 0; i < (no == 0 ? 4 : 2); i++) brigand(r, Site.near(r.l(), bell, 2, 6, rnd), i % 2 == 1);
            if (no == 1) {
                Mob m = r.spawn("minecraft:vindicator", Site.near(r.l(), bell, 2, 5, rnd), 70, 8, r.text("otaman"));
                if (m != null) {
                    m.getPersistentData().putInt(Quests.GUISE, OTAMAN);
                    Look.show(r.p, Look.on(Look.GUISE, m).n(r.kin.index | OTAMAN << 8));
                    Run.set(m, Attributes.SCALE, 1.12);
                    Run.set(m, Attributes.KNOCKBACK_RESISTANCE, .6);
                    Run.set(m, Attributes.FOLLOW_RANGE, 40);
                    if (!r.p.isCreative()) m.setTarget(r.p);
                    r.s().putUUID("boss", m.getUUID());
                }
            }
            show(r);
        }

        private static void show(Run r) {
            BlockPos bell = BlockPos.of(r.s().getLong("bell")), tent = BlockPos.of(r.s().getLong("tent"));
            double turn = yaw(r.p.position().subtract(bell.getCenter()));
            if (!r.s().contains("turn")) r.s().putDouble("turn", turn);
            Look.show(r.p, Look.at(Look.CAMP, bell).n(2).yaw(r.s().getDouble("turn")), Look.at(Look.CAMP, tent).n(0).yaw(yaw(bell.getCenter().subtract(tent.getCenter()))), Look.at(Look.CAMP, BlockPos.of(r.s().getLong("fire"))).n(1));
        }

        @Override protected void second(Run r) { show(r); belfry(r, false); }

        /** Отаман кидає бартку, вона вертається йому в руку; поранений свистить своїх. */
        @Override
        protected void tick(Run r) {
            CompoundTag s = r.s();
            if (!(r.entity("boss") instanceof Mob m) || !m.isAlive()) return;
            int t = s.getInt("t") + 1, move = s.getInt("move");
            s.putInt("t", t);
            if (move == 0) {
                if (t < 60) return;
                double far = m.distanceTo(r.p);
                move = !s.getBoolean("called") && m.getHealth() < m.getMaxHealth() * .5 ? WHISTLE : far > 4 && far < 16 && m.hasLineOfSight(r.p) ? THROW : 0;
                if (move == 0) return;
                s.putInt("move", move);
                s.putInt("t", 0);
                act(r, m, move);
                return;
            }
            m.getNavigation().stop();
            if (move == WHISTLE) {
                if (t == 12) {
                    s.putBoolean("called", true);
                    noise(r, m.position(), SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(0).value(), 2, 1.4);
                    for (int i = 0; i < 2; i++) brigand(r, near(r, 9, 14), i == 1);
                }
                if (t >= 34) { s.putInt("move", 0); s.putInt("t", 20); }
                return;
            }
            if (t < 12) face(m, to(m, r.p.position()));
            if (t == 12) {
                Vec3 at = r.p.position();
                s.putDouble("x", at.x); s.putDouble("y", at.y); s.putDouble("z", at.z);
                Look.show(r.p, Look.from(Look.BARTKA, m.position().add(0, 1.5, 0), at.add(0, 1, 0)).n(11));
                noise(r, m.position(), SoundEvents.TRIDENT_THROW.value(), 1.4, .8);
            }
            if (t == 23 && r.p.position().distanceTo(new Vec3(s.getDouble("x"), s.getDouble("y"), s.getDouble("z"))) < 1.5) strike(r, m, 9, .5, .25);
            if (t >= 40) { s.putInt("move", 0); s.putInt("t", 0); }
        }

        @Override
        protected boolean click(Run r, BlockPos at, ItemStack held) {
            if (at.asLong() != r.s().getLong("bell")) return false;
            if (!r.mine(24).isEmpty()) { r.note("kill_first"); return true; }
            r.next();
            return true;
        }

        @Override protected BlockPos goal(Run r) { return r.s().contains("bell") ? BlockPos.of(r.s().getLong("bell")) : null; }
        @Override protected Component hint(Run r) { return r.text(r.mine(24).isEmpty() ? "take" : no == 0 ? "camp" : "camp2"); }
        @Override protected void end(Run r) { r.each(48, m -> { if (m.isAlive()) r.vanish(m); }); }
    }

    /** Нести дзвін на плечах. Він гойдається від поворотів і стрибків; розгойдався — дзенькне, і з землі вилізуть трухляки. */
    static final class Haul extends Carry {
        Haul() {
            super("bell", 230);
            heavy().to(HillTrials::belfry).ambush(70, (r, n) -> { r.sound(SoundEvents.RAID_HORN.value(), 1.3f); for (int i = 0; i < 1 + n; i++) brigand(r, near(r, 10, 15), i == 1); })
                    .each(r -> { Look.show(r.p, Look.on(Look.BELL, r.p).v(Math.min(1, Math.abs(r.s().getDouble("swing"))), 0)); belfry(r, false); if (r.s().getInt("quiet") > 0) r.s().putInt("quiet", r.s().getInt("quiet") - 1); });
        }

        @Override
        protected void tick(Run r) {
            CompoundTag s = r.s();
            double yaw = r.p.getYRot(), turn = s.contains("yaw") ? Mth.wrapDegrees(yaw - s.getDouble("yaw")) : 0, a = s.getDouble("swing"), v = s.getDouble("speed");
            boolean air = !r.p.onGround();
            v += -a * .1 + Mth.clamp(turn, -40, 40) * .0032 + (air && !s.getBoolean("air") ? .22 : 0);
            v *= .95;
            a += v;
            s.putDouble("yaw", yaw); s.putBoolean("air", air); s.putDouble("speed", v); s.putDouble("swing", a);
            if (r.p.tickCount % 3 == 0) r.gauge(r.text("swing"), Math.abs(a));
            if (Math.abs(a) < 1 || s.getInt("quiet") > 0) return;
            s.putInt("quiet", 4);
            Look.show(r.p, Look.at(Look.DONG, r.p.position()).v(1, 0));
            if (r.mine(40).size() < 5) rotten(r, 2);
        }

        @Override
        protected void end(Run r) {
            super.end(r);
            if (Run.far(r.p, belfry(r)) > 12) return;
            Vec3 up = belfry(r).getBottomCenter().add(0, 2.4, 0);
            Look.show(r.p, Look.from(Look.HUNG, r.p.position().add(0, 1.6, 0), up).n(r.m.getInt("hung")));
            r.m.putInt("hung", r.m.getInt("hung") + 1);
            belfry(r, false);
        }
    }

    /** Обидва дзвони на місці: дзвіниця дзвонить. */
    static final class Peal extends Stage {
        @Override protected void begin(Run r) { r.say("peal"); belfry(r, true); }
        @Override protected void second(Run r) { int n = r.s().getInt("n") + 1; r.s().putInt("n", n); if (n >= 7) r.next(); else belfry(r, true); }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 7; }
    }

    // ── III. танець ────────────────────────────────────────────────────────

    /**
     * Танець у колі: на кожен удар барабана свій рух. У першому лише присідають, у другому ще й стрибають, у третьому переступають на запалену плиту.
     * Посеред другого й третього танцю в коло вдираються криві маски, і музика чекає, поки їх виженуть.
     */
    static final class Dance extends Stage {
        static final int CROUCH = 0, JUMP = 1, TILE = 2;
        private static final int SLACK = 4;
        private static final String[] CALL = {"crouch", "jump", "tile"};
        private final int no, seconds, period, misses;
        Dance(int no, int seconds, int period, int misses) { this.no = no; this.seconds = seconds; this.period = period; this.misses = misses; }

        private static int dice(int seed, int k, int n) { return Math.floorMod(Mth.murmurHash3Mixer(seed + k * 7919), n); }
        /** Рух на удар k. */
        int move(int seed, int k) { return no == 0 ? CROUCH : no == 2 && k % 3 == 2 ? TILE : dice(seed, k, 5) < 3 ? CROUCH : JUMP; }
        /** Плита найближчого переступання, починаючи з удару k. */
        static int tile(int seed, int k) { return dice(seed, k / 3 + 500, 4); }
        static Vec3 tile(BlockPos c, int i) { return c.getBottomCenter().add(Math.cos(i * Mth.HALF_PI + .785) * 2.6, 0, Math.sin(i * Mth.HALF_PI + .785) * 2.6); }

        @Override
        protected void begin(Run r) {
            r.s().putInt("clock", seconds);
            r.s().putLong("c", r.p.blockPosition().asLong());
            r.s().putInt("seed", r.p.getRandom().nextInt(1 << 20));
            r.s().putInt("from", 2);                                                              // перші два удари лише слухають
            show(r);
        }

        private void show(Run r) {
            CompoundTag s = r.s();
            int t = s.getInt("t"), k = t / period, seed = s.getInt("seed");
            Look.show(r.p, Look.at(Look.DANCE, BlockPos.of(s.getLong("c"))).n(no | period << 4 | move(seed, k) << 12 | tile(seed, k) << 14 | move(seed, k + 1) << 16)
                    .v(1 - s.getInt("clock") / (double) seconds, s.getBoolean("rest") ? 1 : 0).age(t));
        }

        @Override
        protected void second(Run r) {
            CompoundTag s = r.s();
            if (r.p.distanceToSqr(BlockPos.of(s.getLong("c")).getCenter()) > (s.getBoolean("rest") ? 900 : 81)) { r.redo("left"); return; }
            if (s.getBoolean("rest")) {
                if (r.mine(48).isEmpty()) { s.putBoolean("rest", false); s.putInt("t", (s.getInt("t") / period + 1) * period); s.putInt("from", s.getInt("t") / period + 2); r.say("again"); }
                show(r);
                return;
            }
            int left = s.getInt("clock") - 1;
            s.putInt("clock", left);
            if (left <= 0) { r.next(); return; }
            if (no > 0 && left == seconds / 2) {
                s.putBoolean("rest", true);
                r.say("storm");
                r.sound(SoundEvents.RAID_HORN.value(), 1.5f);
                for (int i = 0; i < 2 + no; i++) r.foe("minecraft:husk", 9, 14, 24, 5, r.text("crooked"));
            }
            show(r);
        }

        @Override
        protected void tick(Run r) {
            CompoundTag s = r.s();
            boolean down = r.p.isShiftKeyDown(), ground = r.p.onGround();
            boolean press = down && !s.getBoolean("down"), up = !ground && s.getBoolean("ground") && r.p.getY() > s.getDouble("y") + .05;
            s.putBoolean("down", down); s.putBoolean("ground", ground); s.putDouble("y", r.p.getY());
            if (s.getBoolean("rest")) return;
            int t = s.getInt("t") + 1, at = t % period, half = period / 2, off = Math.abs(at - half), k = t / period, seed = s.getInt("seed"), want = move(seed, k);
            s.putInt("t", t);
            if (at == 0) {
                boolean hit = s.getBoolean("hit");
                s.remove("hit"); s.remove("early");
                if (k - 1 >= s.getInt("from") && !hit && miss(r)) return;
                show(r);
            }
            if (at == half) r.sound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), new float[]{.8f, 1.2f, 1.6f}[want]);
            if (press && off > SLACK) s.putInt("early", s.getInt("early") + 1);                      // хто присідає без упину, той не танцює
            if (off <= SLACK && !s.getBoolean("hit") && s.getInt("early") < 2 && (want == CROUCH ? press : want == JUMP ? up : r.p.position().distanceTo(tile(BlockPos.of(s.getLong("c")), tile(seed, k))) < 1.2)) {
                s.putBoolean("hit", true);
                Look.show(r.p, Look.at(Look.BEAT, r.p.position()).n(1));
                r.sound(SoundEvents.NOTE_BLOCK_BELL.value(), new float[]{1, 1.25f, 1.5f}[want]);
            }
            Say.beat(r.p, r.text(CALL[want]).withStyle(want == CROUCH ? ChatFormatting.AQUA : want == JUMP ? ChatFormatting.GREEN : ChatFormatting.GOLD), at / (double) period);
        }

        /** true — танець зірвано, сходинка почалася знову. */
        private boolean miss(Run r) {
            int n = r.s().getInt("miss") + 1;
            r.s().putInt("miss", n);
            Look.show(r.p, Look.at(Look.BEAT, r.p.position()));
            r.sound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), .6f);
            if (n < misses) return false;
            r.redo("rhythm");
            return true;
        }

        @Override protected int have(Run r) { return seconds - r.s().getInt("clock"); }
        @Override protected int need(Run r) { return seconds; }
        @Override protected Component hint(Run r) { return r.s().getBoolean("rest") ? r.text("storm") : Rasy.t("hint.misses", r.s().getInt("miss"), misses).append(super.hint(r)); }
    }

    // ── IV. суперник ───────────────────────────────────────────────────────

    /**
     * Кам'яний суперник серед п'яти менгірів. Поки на ньому є кам'яні щити, шкоди майже не бере. Щит злітає, коли він із розгону б'ється в менгір.
     * Ще він гупає об землю (хвилю перестрибують), жбурляє брили й б'є зблизька.
     */
    static final class Rival extends Duel {
        private static final int STONES = 5, PLATES = 3;

        Rival() {
            super(Foe.of("", "", "minecraft:ravager"), 160, 9, "rival");
            dress((r, m) -> {
                m.goalSelector.removeAllGoals(g -> !(g instanceof FloatGoal));
                m.targetSelector.removeAllGoals(g -> true);
                Run.set(m, Attributes.KNOCKBACK_RESISTANCE, 1);
                r.s().putInt("plates", PLATES);
                show(r, m);
            });
            each((r, m) -> {
                int held = r.s().getInt("held");
                if (held > 0) { r.s().putInt("held", held - 1); if (held == 1) r.s().putInt("t", 20); }
                show(r, m);
            });
        }

        private static BlockPos stone(Run r, int i) { return BlockPos.of(r.s().getLong("m" + i)); }
        private static boolean whole(Run r, int i) { return r.s().contains("m" + i) && !r.s().getBoolean("x" + i); }

        @Override
        protected void begin(Run r) {
            BlockPos c = r.p.blockPosition();
            for (int i = 0; i < STONES; i++) {
                double a = i * Mth.TWO_PI / STONES + .4;
                BlockPos at = Site.near(r.l(), c.offset((int) Math.round(Math.cos(a) * 9), 0, (int) Math.round(Math.sin(a) * 9)), 0, 1.5, r.p.getRandom());
                r.s().putLong("m" + i, at.asLong());
                for (int y = 0; y < 3; y++) if (Site.free(r.l(), at.above(y))) r.place(at.above(y), mark());
            }
            super.begin(r);
        }

        private static void show(Run r, Mob m) {
            List<Look> all = new ArrayList<>(List.of(Look.on(Look.RIVAL, m).n(r.s().getInt("plates"))));
            for (int i = 0; i < STONES; i++) if (r.s().contains("m" + i)) all.add(Look.at(Look.MENHIR, stone(r, i)).n(i).v(whole(r, i) ? 0 : 1, 0).yaw(i * 72 + 20));
            Look.show(r.p, all);
        }

        @Override
        protected void tick(Run r) {
            CompoundTag s = r.s();
            wave(r);
            if (!(foe(r) instanceof Mob m) || !m.isAlive()) return;
            boulder(r, m);
            if (s.getInt("held") > 0) { m.getNavigation().stop(); m.setDeltaMovement(0, Math.min(0, m.getDeltaMovement().y), 0); return; }
            int t = s.getInt("t") + 1, move = s.getInt("move");
            boolean bare = s.getInt("plates") == 0;
            s.putInt("t", t);
            double far = m.distanceTo(r.p);
            if (move == 0) {
                if (far > 3) { if (t % 8 == 0) m.getNavigation().moveTo(r.p, bare ? 1.15 : .95); } else { m.getNavigation().stop(); face(m, to(m, r.p.position())); }
                if (t < (bare ? 26 : 38)) return;
                int c = s.getInt("count");
                move = far < 3.6 && c % 2 == 0 ? HOOK : far < 6 ? SLAM : c % 3 == 1 ? HURL : CHARGE;
                s.putInt("count", c + 1);
                s.putInt("move", move);
                s.putInt("t", 0);
                m.getNavigation().stop();
                act(r, m, move);
                noise(r, m.position(), move == CHARGE ? SoundEvents.RAVAGER_ROAR : SoundEvents.STONE_BREAK, 1.6, move == CHARGE ? .8 : .5);
                return;
            }
            m.getNavigation().stop();
            switch (move) {
                case HOOK -> {
                    if (t < 8) face(m, to(m, r.p.position()));
                    if (t == 11 && far < 4.2 && to(m, r.p.position()).dot(Vec3.directionFromRotation(0, m.yBodyRot)) > .2) strike(r, m, 9, 1, .35);
                    if (t >= 26) rest(s);
                }
                case SLAM -> {
                    if (t < 14) face(m, to(m, r.p.position()));
                    if (t == 18 || bare && t == 34) {
                        s.putDouble("wx", m.getX()); s.putDouble("wy", m.getY()); s.putDouble("wz", m.getZ()); s.putInt("wave", 1); s.remove("waved");
                        Look.show(r.p, Look.at(Look.SHOCK, m.position()).v(14, 0));
                        noise(r, m.position(), SoundEvents.GENERIC_EXPLODE.value(), 1.4, .6);
                    }
                    if (t >= (bare ? 56 : 40)) rest(s);
                }
                case HURL -> {
                    if (t < 20) face(m, to(m, r.p.position()));
                    if (t == 20) {
                        Vec3 at = r.p.position();
                        s.putDouble("bx", at.x); s.putDouble("by", at.y); s.putDouble("bz", at.z); s.putInt("rock", 16);
                        Look.show(r.p, Look.from(Look.HURLED, m.position().add(0, 3.4, 0), at).n(16));
                    }
                    if (t >= 40) rest(s);
                }
                default -> charge(r, m, t);
            }
        }

        private void charge(Run r, Mob m, int t) {
            CompoundTag s = r.s();
            if (t < 16) face(m, to(m, r.p.position()));
            if (t == 16) { Vec3 w = to(m, r.p.position()); s.putDouble("cx", w.x); s.putDouble("cz", w.z); s.remove("did"); }
            if (t < 20) return;
            Vec3 w = new Vec3(s.getDouble("cx"), 0, s.getDouble("cz"));
            face(m, w);
            m.setDeltaMovement(w.x * .72, Math.min(0, m.getDeltaMovement().y), w.z * .72);
            m.hasImpulse = true;
            m.hurtMarked = true;
            if (t % 5 == 0) noise(r, m.position(), SoundEvents.RAVAGER_STEP, 2, .6);
            if (!s.getBoolean("did") && m.distanceTo(r.p) < 2.6) { s.putBoolean("did", true); strike(r, m, 12, 1.5, .5); }
            for (int i = 0; i < STONES; i++) if (whole(r, i) && flat(m.position(), stone(r, i).getBottomCenter()) < 2.3) { crash(r, m, i, w); return; }
            if (t >= 46) rest(s);
        }

        /** Влетів у менгір: камінь валиться, щит злітає, а сам суперник чотири секунди не тямить себе. */
        private void crash(Run r, Mob m, int i, Vec3 way) {
            CompoundTag s = r.s();
            s.putBoolean("x" + i, true);
            for (int y = 0; y < 3; y++) if (r.placed(stone(r, i).above(y))) r.place(stone(r, i).above(y), air());
            m.setDeltaMovement(Vec3.ZERO);
            int plates = s.getInt("plates");
            if (plates > 0) {
                s.putInt("plates", --plates);
                Look.show(r.p, Look.on(Look.SPLIT, m).n(plates));
                r.say(plates == 0 ? "bare" : "plate");
            }
            Look.show(r.p, Look.at(Look.TOPPLED, stone(r, i)).yaw(yaw(way)));
            noise(r, m.position(), SoundEvents.GENERIC_EXPLODE.value(), 2, .8);
            rest(s);
            s.putInt("held", 4);
            act(r, m, DAZED);
            show(r, m);
        }

        /** Хвиля біжить по землі; хто в повітрі, того минає. */
        private static void wave(Run r) {
            CompoundTag s = r.s();
            int n = s.getInt("wave");
            if (n == 0) return;
            s.putInt("wave", n > 26 ? 0 : n + 1);
            double at = 1 + n * .5, far = Math.hypot(r.p.getX() - s.getDouble("wx"), r.p.getZ() - s.getDouble("wz"));
            if (s.getBoolean("waved") || Math.abs(far - at) > .7 || !r.p.onGround() || Math.abs(r.p.getY() - s.getDouble("wy")) > 2.5 || !(r.entity("foe") instanceof LivingEntity m)) return;
            s.putBoolean("waved", true);
            strike(r, m, 7, .5, .6);
        }

        private static void boulder(Run r, Mob m) {
            CompoundTag s = r.s();
            int n = s.getInt("rock");
            if (n == 0) return;
            s.putInt("rock", n - 1);
            if (n > 1) return;
            Vec3 at = new Vec3(s.getDouble("bx"), s.getDouble("by"), s.getDouble("bz"));
            noise(r, at, SoundEvents.GENERIC_EXPLODE.value(), 1, 1.2);
            if (r.p.position().distanceTo(at) < 2.3) strike(r, m, 10, .8, .4);
        }

        private static void rest(CompoundTag s) { s.putInt("move", 0); s.putInt("t", 0); }

        /** Цілі щити гасять дві третини шкоди, поки суперник на ногах. */
        @Override
        protected void dealt(Run r, LivingEntity to, DamageSource src, float amount) {
            if (to == foe(r) && to.isAlive() && r.s().getInt("plates") > 0 && r.s().getInt("held") == 0) to.heal(amount * .67f);
        }

        @Override protected Component hint(Run r) { return r.text(r.s().getInt("held") > 0 ? "dazed" : r.s().getInt("plates") > 0 ? "lure" : "h2"); }
    }

    // ── V. Плечі світу ─────────────────────────────────────────────────────

    /** П'ятсот блоків підйому з каменем сестри в руці. Хто зірвався, вертається на останню стоянку. */
    static final class Climb extends Stage {
        /** Скільки тактів летить брила: спершу видно тінь. */
        private static final int FALL = 25;
        private final int zone;
        Climb(int zone) { this.zone = zone; }

        private static ServerLevel mountain(Run r) { return r.p.server.getLevel(Trials.MOUNTAIN); }
        private static BlockPos camp(Run r) { return BlockPos.of(r.m.getLong("camp")); }

        @Override
        protected void begin(Run r) {
            ServerLevel l = mountain(r);
            if (l == null) { r.fail("dimension"); return; }
            if (!r.m.contains("slot")) {
                r.m.putInt("slot", Math.floorMod(r.p.getUUID().hashCode(), 900));
                double a = r.p.getRandom().nextDouble() * Math.PI * 2;
                BlockPos c = Trials.peak(r.m.getInt("slot"));
                int x = c.getX() + (int) (Math.cos(a) * 1990), z = (int) (Math.sin(a) * 1990);
                r.m.putLong("camp", new BlockPos(x, Trials.height(x, z) + 1, z).asLong());
            }
            BlockPos camp = camp(r);
            if (r.l() != l || r.p.distanceToSqr(camp.getCenter()) > 40 * 40) r.leave(l, camp.getBottomCenter().add(1.6, .2, 0));
            if (!r.holds("stone")) r.give(r.relic("stone"));
            r.s().putInt("best", r.p.getBlockY());
            Look.show(r.p, Look.at(Look.CAMP, camp).n(1));
        }

        @Override
        protected void second(Run r) {
            ServerPlayer p = r.p;
            if (r.l() != mountain(r)) { r.redo("again"); return; }
            if (p.isFallFlying()) p.stopFallFlying();
            if (p.getAbilities().flying && !p.isCreative()) { p.getAbilities().flying = false; p.onUpdateAbilities(); }
            if (p.isPassenger()) p.stopRiding();
            p.setSprinting(false);
            if (p.getY() - r.s().getInt("last") > 24 && r.s().contains("last") || p.getY() < r.s().getInt("best") - 60) { r.redo("slipped"); return; }
            r.s().putInt("last", p.getBlockY());
            if (p.onGround()) r.s().putInt("best", Math.max(r.s().getInt("best"), p.getBlockY()));
            Item stone = Rasy.RELICS.get("stone").get();
            if (!p.getMainHandItem().is(stone) && !p.getOffhandItem().is(stone)) { r.effect(MobEffects.MOVEMENT_SLOWDOWN, 2, 3); r.bar(r.text("hold").withStyle(ChatFormatting.RED)); }
            int t = p.tickCount / 20;
            boolean gust = zone == 2 && t % 20 < 5, thin = zone == 3 && t % 25 < 8, soon = zone == 2 && t % 20 >= 18;
            BlockPos peak = Trials.peak(r.m.getInt("slot"));
            Vec3 down = p.position().subtract(peak.getBottomCenter());
            Look.show(p, Look.on(Look.BELT, p).n(zone).v(gust || thin ? 1 : soon ? .4 : .1, 0).yaw(yaw(down)));
            if (Run.far(p, camp(r)) < 90) Look.show(p, Look.at(Look.CAMP, camp(r)).n(1));
            switch (zone) {
                case 0 -> { if (t % 45 == 0 && r.mine(40).size() < 5) { if (p.getRandom().nextBoolean()) Hold.foes(r, 2, "minecraft:spider"); else rotten(r, 2); } }
                case 1 -> { if (t % 6 == 0) rock(r); }
                case 2 -> {
                    if (gust && !p.isCrouching()) { Vec3 d = down.multiply(1, 0, 1).normalize().scale(.35); p.push(d.x, .05, d.z); p.hurtMarked = true; }
                    if (gust && t % 20 == 0) r.l().playSound(null, p.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.WEATHER, .8f, .7f);
                    p.setTicksFrozen(Math.min(p.getTicksFrozen() + 25, 160));
                    if (warm(r)) p.setTicksFrozen(0);
                }
                default -> { if (thin) { r.effect(MobEffects.WEAKNESS, 3, 0); r.effect(MobEffects.MOVEMENT_SLOWDOWN, 3, 1); p.causeFoodExhaustion(.6f); r.bar(r.text("thin")); } }
            }
            if (!p.onGround() || p.getY() < goalY()) return;
            r.m.putLong("camp", (zone == 3 ? new BlockPos(peak.getX(), Trials.TOP + 1, 0) : p.blockPosition()).asLong());
            r.next();
        }

        private int goalY() { return zone == 3 ? Trials.TOP + 1 : 520 + 500 * zone; }

        private static boolean warm(Run r) {
            if (r.p.blockPosition().closerThan(camp(r), 5)) return true;
            for (BlockPos q : BlockPos.betweenClosed(r.p.blockPosition().offset(-3, -1, -3), r.p.blockPosition().offset(3, 2, 3))) { BlockState b = r.l().getBlockState(q); if (b.is(Blocks.CAMPFIRE) || b.is(Blocks.TORCH)) return true; }
            return false;
        }

        /** Одна брила летить просто в гравця, друга поруч: тікати треба, дивлячись, куди. */
        private static void rock(Run r) {
            ListTag all = r.s().getList("rocks", Tag.TAG_COMPOUND);
            for (int i = 0; i < 2; i++) {
                double x = r.p.getX() + (i == 0 ? 0 : (r.p.getRandom().nextDouble() - .5) * 8), z = r.p.getZ() + (i == 0 ? 0 : (r.p.getRandom().nextDouble() - .5) * 8);
                BlockPos at = Site.floor(r.l(), Mth.floor(x), r.p.getBlockY(), Mth.floor(z), 6);
                if (at == null) continue;
                CompoundTag c = new CompoundTag();
                c.putLong("p", at.asLong());
                c.putInt("t", FALL);
                all.add(c);
                Look.show(r.p, Look.at(Look.ROCK, at));
            }
            r.s().put("rocks", all);
        }

        @Override
        protected void tick(Run r) {
            if (zone != 1 || !r.s().contains("rocks")) return;
            ListTag all = r.s().getList("rocks", Tag.TAG_COMPOUND);
            for (int i = all.size() - 1; i >= 0; i--) {
                CompoundTag c = all.getCompound(i);
                int t = c.getInt("t") - 1;
                c.putInt("t", t);
                if (t > 0) continue;
                all.remove(i);
                Vec3 at = BlockPos.of(c.getLong("p")).getBottomCenter();
                r.l().playSound(null, BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, .9f, 1.3f);
                if (r.p.position().distanceTo(at) < 1.7 && !r.p.isCreative()) r.p.hurt(r.l().damageSources().fallingBlock(null), 8);
            }
        }

        @Override protected int have(Run r) { return Math.max(0, Math.min(need(r), r.p.getBlockY() - (zone == 0 ? 20 : 20 + 500 * zone))); }
        @Override protected int need(Run r) { return 500; }
        @Override protected BlockPos goal(Run r) { return Trials.peak(r.m.getInt("slot")); }
    }

    private HillTrials() {}
}
