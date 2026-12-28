package ua.rasy.folk.space;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.util.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.entity.living.*;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Порожняк: істота з розломів Енду. */
public final class Porozhniak extends Folk {
    public static final Porozhniak KIN = new Porozhniak();
    public final Skill JUMP = action("JUMP", 1, 3), OURS = skill("OURS", 1, 1), FAR = skill("FAR", 2, 3), DODGE = skill("DODGE", 3, 3), SEEP = skill("SEEP", 3, 1), BLIND = skill("BLIND", 4, 3), DENSE = skill("DENSE", 4, 3),
            PORTAL = spell("PORTAL", 5, "portal"), GHOST = action("GHOST", 5, 3), ANCHOR = skill("ANCHOR", 5, 1);

    private Porozhniak() {
        super(18, "porozhniak");
        flaw("water", "generic.movement_speed", PART, Entity::isInWaterRainOrBubble, -.15);
        gift(DENSE, "generic.max_health", ADD, 6, 8, 10);

        trail(1).from(Level.OVERWORLD).add(0, new Tag());
        trail(2).add(0, new Maze().within(420).soft());
        trail(3).add(0, new Marks(3, Marks.How.CLICK, "", () -> Rasy.MARK.get().defaultBlockState(), () -> Rasy.MARK.get().defaultBlockState()) {
            @Override protected void begin(Run r) { Planet.land(r, Planet.FACET, Masters.RADIUS); Planet.second(r, Planet.FACET, Masters.RADIUS); super.begin(r); }
            @Override protected void second(Run r) { if (!Planet.here(r, Planet.FACET)) { Planet.land(r, Planet.FACET, Masters.RADIUS); return; } Planet.second(r, Planet.FACET, Masters.RADIUS); super.second(r); if (r.p.tickCount / 20 % 14 == 0 && r.mine(60).size() < 4) r.foe("minecraft:endermite", 5, 9, 14, 3, null); }
            @Override protected void tick(Run r) { Planet.fell(r, Planet.FACET); }
            /** Трикутником довкола середини: чанки щойно створеного світу ще сплять, тож місця не шукаємо. */
            @Override protected BlockPos find(Run r, int i) { return Planet.hall(r, Planet.FACET).offset(new int[]{0, 10, -10}[i], 0, new int[]{11, -5, -5}[i]); }
        }.spread(8, 16).glow(ParticleTypes.PORTAL).allow(Porozhniak::give)
                .drawn(r -> { List<CompoundTag> all = Marks.all(r); List<Look> out = new ArrayList<>(); for (int i = 0; i < all.size(); i++) out.add(Look.at(Look.RIFT, BlockPos.of(all.get(i).getLong("p"))).n(i).v(all.get(i).getInt("lit") > 0 ? 1 : 0, 0)); Look.show(r.p, out); }))
                .add(1, new Masters(Masters.ENDERSMITH));
        trail(4).add(0, new Whispers()).add(1, new Masters(r -> { int liar = r.m.getInt("liar"); return new int[]{Masters.FACET + (liar + 1) % 3, Masters.FACET + (liar + 2) % 3}; }).deadly());
        trail(5).add(0, new Masters(Masters.UNBLINKING, Masters.SPINNER, Masters.LAST).grim().deadly());
    }

    private static boolean night(ServerLevel l) { long t = l.getDayTime() % 24000; return t > 12800 && t < 23200; }

    // ── стрибок ────────────────────────────────────────────────────────────

    /** Найдальше місце за поглядом, де можна стати; крізь стіну, тоншу за два блоки, якщо thin. null — нікуди. */
    static Vec3 aim(ServerPlayer p, double reach, boolean thin) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), best = null;
        double wall = 0, eh = p.getEyeHeight();
        for (double d = .5; d <= reach; d += .25) {
            Vec3 at = eye.add(look.scale(d));
            BlockPos b = BlockPos.containing(at);
            if (!p.level().getBlockState(b).getCollisionShape(p.level(), b).isEmpty()) { wall += .25; if (!thin || wall > 2) break; continue; }
            wall = 0;
            for (double dy : new double[]{0, .5, 1, -.5, -1}) {                         // ноги трохи вище чи нижче, аби лише влізти
                Vec3 feet = at.subtract(0, eh - dy, 0);
                if (p.level().noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(feet).deflate(.02))) { best = feet; break; }
            }
        }
        return best != null && best.distanceTo(p.position()) > 1 ? best : null;
    }
    private static double reach(ServerPlayer p) { int l = Quests.level(p, KIN.FAR); return l > 0 ? 10 + 2 * l : 6; }
    private static boolean maze(ServerPlayer p) { return Trail.of(p) != null && Trail.of(p).stage() instanceof Maze; }
    private static Vec3 target(ServerPlayer p) { return aim(p, reach(p), Quests.level(p, KIN.SEEP) > 0 || maze(p)); }
    /** Куди перенесе Стрибок: силует бачить лише сам гравець. */
    private static void spot(Run r) { if (r.p.tickCount % 3 != 0) return; Vec3 to = target(r.p); Look.tell(r.p, List.of(Look.on(Look.SPOT, r.p).at(to == null ? r.p.position() : to).n(to == null || cooling(r.p, KIN.JUMP) > 0 ? 0 : 1))); }

    // ── I ──────────────────────────────────────────────────────────────────

    /** Три ендермени зі світлом у руках. Вдарити голою рукою в спину одразу після Стрибка. */
    private static final class Tag extends Stage {
        @Override protected boolean roams(Run r) { return true; }
        static final int STAY = 160;
        @Override protected void second(Run r) {
            CompoundTag s = r.s();
            if (!night(r.l())) { r.each(80, r::vanish); return; }
            for (int i = 0; i < 3; i++) if ((s.getInt("got") >> i & 1) == 0) {
                if (!(r.entity("e" + i) instanceof Mob m) || !m.isAlive() || m.distanceTo(r.p) > 40) {
                    if (r.entity("e" + i) instanceof Mob m) m.discard();
                    Mob m = r.spawn("minecraft:enderman", Site.near(r.l(), r.p.blockPosition(), 6, 12, r.p.getRandom()), 500, 0, null);
                    if (m == null) continue;
                    m.setNoAi(true);
                    s.putUUID("e" + i, m.getUUID()); s.putInt("t" + i, STAY - 30 * i);
                } else Look.show(r.p, Look.on(Look.HOLDER, m).v(s.getInt("t" + i) / (double) STAY, 0).n(i));
            }
        }
        private static void hop(Run r, int i, Mob m) {
            BlockPos to = Site.near(r.l(), r.p.blockPosition(), 5, 11, r.p.getRandom());
            Look.show(r.p, Look.at(Look.BLINKED, m.position()).n(255 << 8));
            m.teleportTo(to.getX() + .5, to.getY(), to.getZ() + .5);
            r.l().playSound(null, to, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1, 1.2f);
            r.s().putInt("t" + i, STAY);
        }
        @Override protected void tick(Run r) {
            spot(r);
            for (int i = 0; i < 3; i++) if ((r.s().getInt("got") >> i & 1) == 0 && r.entity("e" + i) instanceof Mob m && m.isAlive()) {
                int t = r.s().getInt("t" + i) - 1;
                r.s().putInt("t" + i, t);
                if (t <= 0) { hop(r, i, m); continue; }
                Vec3 d = r.p.position().subtract(m.position());                             // повертається за гравцем, але повільно
                float want = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), y = m.getYRot() + Mth.clamp(Mth.wrapDegrees(want - m.getYRot()), -2.6f, 2.6f);
                m.setYRot(y); m.setYBodyRot(y); m.setYHeadRot(y);
            }
        }
        @Override protected void cast(Run r, String what) { if (what.equals("JUMP")) r.s().putInt("jump", r.p.tickCount); }
        @Override protected void dealt(Run r, LivingEntity to, DamageSource src, float amount) {
            for (int i = 0; i < 3; i++) if (r.s().hasUUID("e" + i) && r.s().getUUID("e" + i).equals(to.getUUID()) && to instanceof Mob m) {
                m.setHealth(m.getMaxHealth());
                Vec3 d = r.p.position().subtract(m.position()).multiply(1, 0, 1).normalize();
                boolean back = d.dot(Vec3.directionFromRotation(0, m.getYRot())) < -.25, bare = r.p.getMainHandItem().isEmpty() && src.getDirectEntity() == r.p, fast = Run.since(r.p, r.s(), "jump") < 70;
                if (!back || !bare || !fast) { r.note(!bare ? "porozhniak.bare" : !fast ? "porozhniak.jump" : "porozhniak.back"); hop(r, i, m); return; }
                r.s().putInt("got", r.s().getInt("got") | 1 << i);
                Look.show(r.p, Look.at(Look.CAUGHT, m.position()).n(i));
                m.discard();
                if (have(r) >= 3) r.next(); else Quests.step(r.p, "porozhniak.caught", have(r));
                return;
            }
        }
        @Override protected void end(Run r) { r.each(80, r::vanish); }
        @Override protected int have(Run r) { return Integer.bitCount(r.s().getInt("got")); }
        @Override protected int need(Run r) { return 3; }
        @Override protected Component hint(Run r) { return night(r.l()) ? super.hint(r) : r.text("wait"); }
    }

    // ── II ─────────────────────────────────────────────────────────────────

    /** Вісім кімнат у чорному склі. Дверей немає: лише Стрибок крізь стіну. За стіною тверда підлога тільки в одному місці, і щочверть хвилини воно інше. */
    private static final class Maze extends Stage {
        static final int ROOMS = 8, LONG = 8, HALF = 4, HIGH = 5, BEAT = 15;
        static BlockPos hall(Run r) { return new BlockPos(Math.floorMod(r.p.getUUID().hashCode(), 900) * 3000, 100, 29000); }
        /** Середина стіни перед кімнатою i (1…7); кімната i лежить за нею. */
        private static int wall(int i) { return i * (LONG + 1); }
        @Override protected void begin(Run r) {
            BlockPos c = hall(r);
            ServerLevel l = r.p.server.getLevel(Trials.VOID);
            l.getChunk(c);
            for (int z = 0; z <= wall(ROOMS); z++) for (int x = -HALF - 1; x <= HALF + 1; x++) for (int y = -1; y <= HIGH; y++) {
                boolean edge = Math.abs(x) > HALF || y == HIGH || z % (LONG + 1) == 0;
                BlockState b = edge ? Blocks.BLACK_CONCRETE.defaultBlockState() : y == -1 ? (((x + z) & 1) == 0 ? Blocks.OBSIDIAN : Blocks.PURPUR_BLOCK).defaultBlockState() : Blocks.AIR.defaultBlockState();
                l.setBlock(c.offset(x, y, z), b, 2);
            }
            r.leave(l, c.offset(0, 0, 3).getBottomCenter());
            r.s().putLong("c", c.asLong());
            r.s().putInt("beat", BEAT);
            shift(r);
        }
        /** Нові тверді місця за кожною стіною: троє клітинок завширшки, решта смуги — провалля. */
        private void shift(Run r) {
            ServerLevel l = r.l();
            BlockPos c = hall(r);
            int[] safe = new int[ROOMS];
            for (int i = 1; i < ROOMS; i++) {
                safe[i] = r.p.getRandom().nextInt(HALF * 2 - 1) - HALF + 1;
                for (int x = -HALF; x <= HALF; x++) for (int z = 1; z <= 5; z++) {
                    BlockPos at = c.offset(x, -1, wall(i) + z);
                    boolean solid = Math.abs(x - safe[i]) <= 1;
                    if (!solid && r.p.blockPosition().distManhattan(at) < 3) solid = true;                // не вибиваємо підлогу з-під ніг
                    l.setBlock(at, (solid ? (x + z & 1) == 0 ? Blocks.OBSIDIAN : Blocks.PURPUR_BLOCK : Blocks.AIR).defaultBlockState(), 2);
                }
            }
            r.s().putIntArray("safe", safe);
            glass(r, false);
            r.l().playSound(null, r.p.blockPosition(), SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 1.4f, .5f);
        }
        private void glass(Run r, boolean clear) {
            r.s().putBoolean("clear", clear);
            for (int i = 1; i < ROOMS; i++) for (int x = -HALF; x <= HALF; x++) for (int y = 0; y < HIGH; y++) r.l().setBlock(hall(r).offset(x, y, wall(i)), (clear ? Blocks.PURPLE_STAINED_GLASS : Blocks.BLACK_CONCRETE).defaultBlockState(), 2);
            show(r);
        }
        private static int room(Run r) { return Mth.clamp((int) Math.floor((r.p.getZ() - hall(r).getZ()) / (LONG + 1)), 0, ROOMS - 1); }
        private void show(Run r) {
            int now = room(r), left = r.s().getInt("beat");
            List<Look> all = new ArrayList<>();
            for (int i = Math.max(1, now); i <= Math.min(ROOMS - 1, now + 2); i++) all.add(Look.at(Look.WALLS, hall(r).offset(0, 0, wall(i))).n(r.s().getIntArray("safe")[i] + 8 | i << 5).v(left / (double) BEAT, r.s().getBoolean("clear") ? 1 : 0));
            Look.show(r.p, all);
        }
        @Override protected void second(Run r) {
            if (!r.s().contains("beat") || r.l().dimension() != Trials.VOID) return;
            int left = r.s().getInt("beat") - 1;
            r.s().putInt("beat", left <= 0 ? BEAT : left);
            if (left == 5) { glass(r, true); r.sound(SoundEvents.AMETHYST_BLOCK_RESONATE, .6f); }         // п'ять секунд видно, куди можна
            else if (left <= 0) shift(r); else show(r);
        }
        @Override protected void tick(Run r) {
            if (!r.s().contains("beat") || r.l().dimension() != Trials.VOID) return;
            spot(r);
            if (r.p.getY() < hall(r).getY() - 5) {
                BlockPos to = hall(r).offset(0, 0, wall(have(r)) + 7);
                r.p.teleportTo(to.getX() + .5, to.getY(), to.getZ() + .5); r.p.setDeltaMovement(Vec3.ZERO); r.p.resetFallDistance();
                r.note("porozhniak.fell");
                return;
            }
            if (!r.p.onGround()) return;
            int now = room(r);
            if (now > have(r)) { r.s().putInt("best", now); r.sound(SoundEvents.AMETHYST_BLOCK_CHIME, .7f + now * .1f); show(r); }
            if (now >= ROOMS - 1) r.next();
        }
        @Override protected int have(Run r) { return r.s().getInt("best"); }
        @Override protected int need(Run r) { return ROOMS - 1; }
    }

    // ── III ────────────────────────────────────────────────────────────────

    /** Кожен розлом хоче свого: річ, здоров'я, рівні. */
    private static boolean give(Run r, BlockPos at) {
        List<CompoundTag> all = Marks.all(r);
        int i = 0;
        while (i < 2 && all.get(i).getLong("p") != at.asLong()) i++;
        ServerPlayer p = r.p;
        ItemStack held = p.getMainHandItem();
        String no = switch (i) {
            case 0 -> held.is(net.neoforged.neoforge.common.Tags.Items.GEMS) || held.is(net.neoforged.neoforge.common.Tags.Items.INGOTS) || held.is(net.neoforged.neoforge.common.Tags.Items.ENDER_PEARLS) ? null : "porozhniak.want0";
            case 1 -> p.getHealth() > 11 ? null : "porozhniak.want1";
            default -> p.experienceLevel >= 5 ? null : "porozhniak.want2";
        };
        if (no != null) { r.note(no); return false; }
        if (i == 0) held.shrink(1); else if (i == 1) p.setHealth(p.getHealth() - 10); else p.giveExperienceLevels(-5);
        Look.show(p, Look.at(Look.GIVEN, at).n(i));
        return true;
    }

    // ── IV ─────────────────────────────────────────────────────────────────

    /** Три маски шепочуть. Одна бреше, дві кажуть правду. Торкнися брехуна. */
    private static final class Whispers extends Stage {
        @Override protected void begin(Run r) {
            BlockPos c = Planet.land(r, Planet.RIFTS, Masters.RADIUS);
            Planet.second(r, Planet.RIFTS, Masters.RADIUS);
            for (int i = 0; i < 3; i++) for (int y = 0; y < 3; y++) r.place(mask(c, i).above(y), Rasy.MARK.get().defaultBlockState());
            deal(r);
        }
        static BlockPos mask(BlockPos c, int i) { return c.offset(-5 + 5 * i, 0, i == 1 ? 6 : 4); }
        /** Слова: про кого каже k і чи називає його брехуном. Лишаємо лише ті, з яких брехун один. */
        static int deal(RandomSource rnd) {
            while (true) {
                int liar = rnd.nextInt(3), words = 0;
                for (int k = 0; k < 3; k++) { int about = (k + 1 + rnd.nextInt(2)) % 3; boolean lies = (about == liar) == (k != liar); words |= (about | (lies ? 4 : 0)) << 3 * k; }
                if (fits(words, liar) && single(words)) return words | liar << 9;
            }
        }
        /** Чи сходяться слова, якщо бреше саме liar. */
        static boolean fits(int words, int liar) { for (int k = 0; k < 3; k++) { int w = words >> 3 * k & 7; if (((w & 4) != 0 == ((w & 3) == liar)) != (k != liar)) return false; } return true; }
        static boolean single(int words) { int n = 0; for (int q = 0; q < 3; q++) if (fits(words, q)) n++; return n == 1; }
        private void deal(Run r) { int w = deal(r.p.getRandom()); r.s().putInt("w", w & 511); r.m.putInt("liar", w >> 9); show(r); tell(r); }
        private void tell(Run r) {
            List<Say.Voice> all = new ArrayList<>();
            for (int k = 0; k < 3; k++) { int w = r.s().getInt("w") >> 3 * k & 7; all.add(new Say.Voice(Rasy.t("whisper." + k), Rasy.t("whisper.says." + ((w & 4) != 0 ? "lies" : "true"), Rasy.t("whisper." + (w & 3))))); }
            Say.talk(r.p, all);
        }
        private void show(Run r) { BlockPos c = Planet.hall(r, Planet.RIFTS); List<Look> all = new ArrayList<>(); for (int k = 0; k < 3; k++) all.add(Look.at(Look.MASK, mask(c, k)).n(k | (r.s().getInt("w") >> 3 * k & 7) << 4)); Look.show(r.p, all); }
        @Override protected void second(Run r) {
            if (!Planet.here(r, Planet.RIFTS)) { Planet.land(r, Planet.RIFTS, Masters.RADIUS); return; }
            Planet.second(r, Planet.RIFTS, Masters.RADIUS);
            show(r);
            if (r.p.tickCount / 20 % 6 == 0) r.sound(SoundEvents.SOUL_ESCAPE.value(), .6f + r.p.tickCount / 120 % 3 * .3f);
        }
        @Override protected void tick(Run r) { Planet.fell(r, Planet.RIFTS); }
        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            BlockPos c = Planet.hall(r, Planet.RIFTS);
            for (int k = 0; k < 3; k++) if (b.getX() == mask(c, k).getX() && b.getZ() == mask(c, k).getZ()) {
                if (Run.since(r.p, r.s(), "click") < 10) return true;
                r.s().putInt("click", r.p.tickCount);
                if (k == r.m.getInt("liar")) { Look.show(r.p, Look.at(Look.VANISH, mask(c, k)).n(1)); r.sound(SoundEvents.WITCH_CELEBRATE, .6f); r.next(); return true; }
                r.note("porozhniak.honest");
                r.p.hurt(r.p.damageSources().magic(), 8);
                Look.show(r.p, Look.on(Look.TREMBLE, r.p).n(9));
                if (r.s().contains("w")) deal(r);
                return true;
            }
            return false;
        }
    }

    // ── навички ────────────────────────────────────────────────────────────

    @Override public boolean spared(ServerPlayer p, int tier, LivingEntity by) { return Quests.level(p, OURS) > 0 && (by.getType() == EntityType.ENDERMAN || by.getType() == EntityType.ENDERMITE || by.getType() == EntityType.SHULKER); }

    @Override
    public void live(ServerPlayer p, int tier) {
        if (p.isInWaterRainOrBubble() && !p.isCreative()) p.hurt(p.damageSources().drown(), 1);
        if (p.onGround()) { CompoundTag c = new CompoundTag(); c.putString("d", p.level().dimension().location().toString()); c.putDouble("x", p.getX()); c.putDouble("y", p.getY()); c.putDouble("z", p.getZ()); Quests.data(p).put("firm", c); }
        if (on(p, GHOST)) p.serverLevel().sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY(.5), p.getZ(), 12, .3, .6, .3, .02);
    }

    @Override
    public void harm(ServerPlayer p, int tier, LivingIncomingDamageEvent e) {
        DamageSource s = e.getSource();
        if (s.is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD) && Quests.level(p, ANCHOR) > 0 && p.getY() < p.level().getMinBuildHeight()) {
            CompoundTag c = Quests.data(p).getCompound("firm");
            if (!c.getString("d").equals(p.level().dimension().location().toString())) return;
            e.setCanceled(true);
            p.teleportTo(c.getDouble("x"), c.getDouble("y") + .1, c.getDouble("z"));
            p.setDeltaMovement(Vec3.ZERO); p.resetFallDistance();
            Look.show(p, Look.at(Look.BLINKED, p.position()).n(1 | 255 << 8));
            return;
        }
        if (s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (on(p, GHOST)) { e.setCanceled(true); return; }
        int l = Quests.level(p, DODGE);
        if (l == 0 || s.getEntity() == null || p.getRandom().nextFloat() > .1f + .06f * l) return;
        e.setCanceled(true);
        for (int i = 0; i < 12; i++) {
            Vec3 to = p.position().add((p.getRandom().nextDouble() - .5) * 6, 0, (p.getRandom().nextDouble() - .5) * 6);
            BlockPos f = Site.floor(p.serverLevel(), Mth.floor(to.x), p.getBlockY(), Mth.floor(to.z), 2);
            if (f != null) { leap(p, f.getBottomCenter()); break; }
        }
    }

    private static void leap(ServerPlayer p, Vec3 to) {
        Look.show(p, Look.at(Look.BLINKED, p.position()).n(255 << 8));
        p.teleportTo(to.x, to.y, to.z);
        p.resetFallDistance();
        Look.show(p, Look.at(Look.BLINKED, to).n(1 | 255 << 8));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, .8f, 1.3f);
        int l = Quests.level(p, KIN.BLIND);
        if (l > 0) for (LivingEntity o : p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(6), o -> o != p && (o instanceof Enemy || o instanceof Mob m && m.getTarget() == p))) {
            o.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20 + 20 * l));
            o.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 + 20 * l));
            if (o instanceof Mob m && m.getMaxHealth() <= 100) m.setTarget(null);
        }
    }

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        if (s == GHOST) { run(p, GHOST, 4 + level); p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80 + 20 * level, 0, false, false)); p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1, .7f); return 100 - 10 * level; }
        Vec3 to = target(p);
        if (to == null) { Quests.note(p, "porozhniak.nowhere"); return 0; }
        leap(p, to);
        return 6 - level;
    }
}
