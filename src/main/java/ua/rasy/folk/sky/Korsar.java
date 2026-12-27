package ua.rasy.folk.sky;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.entity.living.*;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Небесний корсар: капітан власного корабля. */
public final class Korsar extends Folk {
    public static final Korsar KIN = new Korsar();
    public final Skill HIGH = skill("HIGH", 1, 3), BOOTS = skill("BOOTS", 2, 1), GUST = spell("GUST", 3, "gust"), KEEN = skill("KEEN", 3, 3), CAPTAIN = skill("CAPTAIN", 4, 3), CREW = skill("CREW", 4, 1),
            HOOK = action("HOOK", 5, 3), VOLLEY = spell("VOLLEY", 5, "arrow_volley"), ABOARD = action("ABOARD", 5, 3);

    private Korsar() {
        super(12, "korsar");
        flaw("deep", "generic.max_health", ADD, p -> Site.pos(p).y < 0, -6);
        gift(HIGH, "generic.movement_speed", PART, p -> Site.pos(p).y > 120, .1, .15, .2);
        gift(CAPTAIN, "generic.max_health", ADD, Korsar::aboard, 8, 10, 12);

        trail(1).from(Level.OVERWORLD)
                .add(0, new Marks(4, Marks.How.CLICK, "", () -> Rasy.MARK.get().defaultBlockState(), () -> Blocks.AIR.defaultBlockState()).spread(4, 14).glow(ParticleTypes.CLOUD)
                        .shown((r, i) -> { if (i == 0) r.m.putLong("yard", Site.near(r.l(), r.p.blockPosition(), 5, 8, r.p.getRandom()).asLong()); })
                        .drawn(r -> { List<Look> all = new ArrayList<>(List.of(Look.at(Look.YARD, yard(r)).v(Marks.all(r).stream().filter(c -> c.getInt("lit") > 0).count() / 4.0, 0)));
                            for (CompoundTag c : Marks.all(r)) if (c.getInt("lit") == 0) all.add(Look.at(Look.CRATE, BlockPos.of(c.getLong("p"))).n(3)); Look.show(r.p, all); }))
                .add(1, new Puff());
        trail(2).from(Level.OVERWORLD).add(0, new Course(10, 240));
        trail(3).from(Level.OVERWORLD).add(0, new Charts()).add(1, new Seek()).add(1, new Rival());
        trail(4).from(Level.OVERWORLD).add(0, new Fleet());
        trail(5).from(Level.OVERWORLD).add(0, new Storm(2400).deadly()).add(1, new Broadside().deadly())
                .add(2, new Slay(Foe.of("Сциллу", "Древнього вартового", "cataclysm:scylla", "minecraft:elder_guardian")).deadly());
    }

    private static BlockPos yard(Run r) { return BlockPos.of(r.m.getLong("yard")); }

    // ── I ──────────────────────────────────────────────────────────────────

    /** Піднятися до хмарки, зачепити її щоглою й м'яко сісти на причал. */
    private static final class Puff extends Sail {
        Puff() { super(3); soft(); }
        @Override protected void begin(Run r) {
            BlockPos at = yard(r);
            r.p.teleportTo(at.getX() + .5, at.getY(), at.getZ() + .5);
            super.begin(r);
            double a = r.p.getRandom().nextDouble() * Math.PI * 2;
            put(r.s(), "c", new Vec3(at.getX() + Math.cos(a) * 60, Math.max(200, at.getY() + 60), at.getZ() + Math.sin(a) * 60));
        }
        private Vec3 cloud(Run r) { return get(r.s(), "c"); }
        @Override protected int style(Run r) { return have(r); }
        @Override protected void watch(Run r) {
            Look.show(r.p, Look.at(Look.PIER, yard(r)).v(have(r), 0));
            if (have(r) == 0) Look.show(r.p, Look.at(Look.PUFF, cloud(r)));
        }
        @Override protected void fly(Run r) {
            Vec3 at = pos(r);
            if (have(r) == 0) {
                if (at.add(0, 4, 0).distanceTo(cloud(r)) < 6) { r.s().putInt("n", 1); r.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f); r.l().playSound(null, r.p.blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 2, .6f); r.note("korsar.caught"); Look.show(r.p, Look.at(Look.SLAPPED, cloud(r)).n(3)); }
            } else if (landed(r) && at.distanceTo(yard(r).getBottomCenter()) < 5) r.next();
        }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 2; }
        @Override protected BlockPos goal(Run r) { return have(r) == 0 ? BlockPos.containing(cloud(r)) : yard(r); }
        @Override protected Component hint(Run r) { return have(r) == 0 ? r.text("up", (int) cloud(r).y, (int) pos(r).y) : r.text("down"); }
    }

    // ── II ─────────────────────────────────────────────────────────────────

    /** Кільця з вітрильного полотна низько над землею. Три повз, і траса спочатку. */
    private static final class Course extends Sail {
        private static final double WIDE = 5.5, STEP = 46;
        private final int n;
        Course(int n, int seconds) { super(5); this.n = n; within(seconds); soft(); }

        @Override protected void begin(Run r) { super.begin(r); r.s().putDouble("a", Math.toRadians(r.p.getYRot())); put(r.s(), "o", r.p.position()); r.s().putIntArray("h", new int[0]); }

        /** Середина кільця; висоту беремо від землі, щойно її завантажено. */
        private Vec3 ring(Run r, int i) {
            CompoundTag s = r.s();
            double a = s.getDouble("a"), d = STEP * (i + 1), side = Math.sin(i * 1.5) * 20;
            Vec3 at = get(s, "o").add(-Math.sin(a) * d + Math.cos(a) * side, 0, Math.cos(a) * d + Math.sin(a) * side);
            int[] h = s.getIntArray("h");
            if (h.length <= i) return h.length == 0 ? at.add(0, 12, 0) : new Vec3(at.x, h[h.length - 1], at.z);
            return new Vec3(at.x, h[i], at.z);
        }
        private void lay(Run r) {
            int[] h = r.s().getIntArray("h");
            if (h.length >= n) return;
            Vec3 at = ring(r, h.length);
            int top = Integer.MIN_VALUE;
            for (int dx = -8; dx <= 8; dx += 4) for (int dz = -8; dz <= 8; dz += 4) {
                if (!r.l().isLoaded(BlockPos.containing(at.x + dx, 64, at.z + dz))) return;
                top = Math.max(top, r.l().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) at.x + dx, (int) at.z + dz));
            }
            int[] on = Arrays.copyOf(h, h.length + 1);
            on[h.length] = top + 9 + (h.length % 3) * 4;
            r.s().putIntArray("h", on);
        }
        @Override protected void watch(Run r) {
            for (int i = 0; i < 3; i++) lay(r);
            int now = have(r), miss = r.s().getInt("missed");
            List<Look> all = new ArrayList<>();
            for (int k = Math.max(0, now - 1); k < Math.min(r.s().getIntArray("h").length, now + 3); k++) all.add(Rings.hoop(ring(r, k), k + 1 < n ? ring(r, k + 1) : ring(r, k).scale(2).subtract(ring(r, k - 1)), WIDE, k > now ? 1 : k == now ? 0 : (miss >> k & 1) != 0 ? 3 : 2, 0));
            Look.show(r.p, all);
        }
        @Override protected void fly(Run r) {
            int now = have(r);
            if (r.s().getIntArray("h").length <= now) return;
            Vec3 c = ring(r, now), on = now + 1 < n ? ring(r, now + 1) : c.scale(2).subtract(ring(r, now - 1)), f = on.subtract(c).multiply(1, 0, 1).normalize(), d = pos(r).add(0, 2, 0).subtract(c);
            double past = d.dot(f);
            if (past < 0 || past > 12) return;
            boolean in = d.subtract(f.scale(past)).length() < WIDE;
            r.s().putInt("n", now + 1);
            if (in) { int row = r.s().getInt("row") + 1; r.s().putInt("row", row); r.sound(SoundEvents.WOOL_HIT, .7f + row * .08f); r.sound(SoundEvents.NOTE_BLOCK_CHIME.value(), .5f * (float) Math.pow(2, row / 7.0)); Look.show(r.p, Look.at(Look.SLAPPED, c).n(0)); }
            else {
                int miss = r.s().getInt("missed") | 1 << now;
                r.s().putInt("missed", miss); r.s().putInt("row", 0);
                r.sound(SoundEvents.WOOL_BREAK, .5f);
                r.note("korsar.missed", Integer.bitCount(miss));
                if (Integer.bitCount(miss) > 3) { r.broken("rings"); return; }
            }
            watch(r);
            if (now + 1 >= n) r.next();
        }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return n; }
        @Override protected BlockPos goal(Run r) { return BlockPos.containing(ring(r, Math.min(n - 1, have(r)))); }
    }

    // ── III ────────────────────────────────────────────────────────────────

    private static final String[] SIDES = {"south", "southwest", "west", "northwest", "north", "northeast", "east", "southeast"};

    /** Чотири клапті мапи прив'язано до хмаринок. Кожен каже, у який бік і як високо шукати далі; лінії туди немає. */
    private static final class Charts extends Sail {
        Charts() { super(4); soft(); }
        @Override protected void begin(Run r) { super.begin(r); hide(r); }
        private void hide(Run r) {
            int side = r.p.getRandom().nextInt(8);
            double d = 70 + r.p.getRandom().nextInt(30), a = side * Math.PI / 4;
            Vec3 at = pos(r);
            double x = at.x - Math.sin(a) * d, z = at.z + Math.cos(a) * d;
            put(r.s(), "c", new Vec3(x, Math.min(300, Site.top(r.l(), (int) x, (int) z).getY() + 40 + r.p.getRandom().nextInt(50)), z));
            r.s().putInt("side", side);
        }
        private Vec3 at(Run r) { return get(r.s(), "c"); }
        @Override protected void watch(Run r) { Look.show(r.p, Look.at(Look.CHART, at(r)).n(have(r))); if (r.p.tickCount % 60 < 20) Look.show(r.p, Look.at(Look.CHIME, at(r)).n(have(r))); }
        @Override protected void fly(Run r) {
            if (pos(r).add(0, 2, 0).distanceTo(at(r)) > 5) return;
            Look.show(r.p, Look.on(Look.PIECE, r.p).n(have(r)));
            r.s().putInt("n", have(r) + 1);
            r.sound(SoundEvents.BOOK_PAGE_TURN, .8f);
            if (have(r) >= 4) { r.next(); return; }
            Quests.step(r.p, "korsar.chart", have(r));
            hide(r);
            watch(r);
        }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 4; }
        @Override protected Component hint(Run r) { return r.text("where", Rasy.t("side." + SIDES[r.s().getInt("side")]), (int) at(r).y, (int) pos(r).y); }
    }

    /** Шматок землі з травою в небі. */
    static void isle(Run r, BlockPos c) {
        for (int dy = 0; dy > -6; dy--) { int w = 11 + dy * 2; for (int x = -w; x <= w; x++) for (int z = -w; z <= w; z++) {
            double d = Math.hypot(x, z) + ((x * 7 + z * 13 & 3) - 1) * .4;
            if (d <= w) put(r, c.offset(x, dy - 1, z), (dy == 0 ? Blocks.GRASS_BLOCK : dy > -3 ? Blocks.DIRT : Blocks.STONE).defaultBlockState());
        } }
    }
    /** Острів прибирає сама сходинка: тисяча записів у стані гравця була б заважка. */
    private static void put(Run r, BlockPos at, BlockState b) { if (r.l().getBlockState(at).isAir()) r.l().setBlock(at, b, 2); }
    static void sink(Run r, BlockPos c) {
        for (BlockPos at : BlockPos.betweenClosed(c.offset(-12, -7, -12), c.offset(12, 3, 12))) { BlockState b = r.l().getBlockState(at); if (b.is(Blocks.GRASS_BLOCK) || b.is(Blocks.DIRT) || b.is(Blocks.STONE)) r.l().setBlock(at, Blocks.AIR.defaultBlockState(), 2); }
    }

    /** Острів зі скарбом: долетіти й сісти. */
    private static final class Seek extends Sail {
        Seek() { super(4); soft(); }
        @Override protected void begin(Run r) {
            super.begin(r);
            double a = r.p.getRandom().nextDouble() * Math.PI * 2;
            Vec3 at = pos(r);
            int x = (int) (at.x + Math.cos(a) * 110), z = (int) (at.z + Math.sin(a) * 110);
            r.m.putLong("isle", new BlockPos(x, Math.min(290, Site.top(r.l(), x, z).getY() + 70), z).asLong());
            r.m.remove("built");
        }
        @Override protected void watch(Run r) {
            BlockPos c = goal(r);
            if (!r.m.getBoolean("built") && pos(r).distanceTo(c.getCenter()) < 80 && r.l().isLoaded(c.offset(-12, 0, -12)) && r.l().isLoaded(c.offset(12, 0, 12)) && r.l().isLoaded(c.offset(-12, 0, 12)) && r.l().isLoaded(c.offset(12, 0, -12))) { isle(r, c); r.m.putBoolean("built", true); }
            Look.show(r.p, Look.at(Look.TREASURE, c.offset(0, 0, 4)));
        }
        @Override protected void fly(Run r) { if (landed(r) && pos(r).distanceTo(goal(r).getBottomCenter()) < 13) r.next(); }
        @Override protected void end(Run r) { super.end(r); if (!landed(r) && r.m.getBoolean("built")) { sink(r, goal(r)); r.m.remove("built"); } }
        @Override protected BlockPos goal(Run r) { return BlockPos.of(r.m.getLong("isle")); }
    }

    /** Капітан острова: лише сам на сам. Утративши половину сил, стрибає за спину. */
    private static final class Rival extends Duel {
        Rival() {
            super(Foe.of("", "", "minecraft:vindicator"), 110, 9, "boss");
            dress((r, m) -> { m.getPersistentData().remove("rasy_help"); m.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(net.minecraft.world.item.Items.IRON_SWORD)); Run.set(m, net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, .4); });
            each((r, m) -> {
                Look.show(r.p, Look.on(Look.CAPTAIN, m).v(m.getHealth() / m.getMaxHealth(), 0), Look.at(Look.TREASURE, isle(r).offset(0, 0, 4)));
                if (m.getY() < isle(r).getY() - 8) { Vec3 at = isle(r).getBottomCenter(); m.teleportTo(at.x, at.y, at.z); m.resetFallDistance(); }
                if (r.p.tickCount / 20 % (m.getHealth() < m.getMaxHealth() / 2 ? 4 : 8) != 0) return;
                Vec3 to = r.p.position().subtract(r.p.getLookAngle().multiply(1, 0, 1).normalize().scale(2.5));
                if (r.l().getBlockState(BlockPos.containing(to).below()).isAir()) return;
                r.puff(ParticleTypes.CLOUD, m.position().add(0, 1, 0), 20, .3, .1);
                m.teleportTo(to.x, r.p.getY(), to.z);
                r.l().playSound(null, m.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.4f, .7f);
            });
        }
        private static BlockPos isle(Run r) { return BlockPos.of(r.m.getLong("isle")); }
        @Override protected void begin(Run r) {
            BlockPos c = isle(r);
            Korsar.isle(r, c);
            if (r.p.distanceToSqr(c.getBottomCenter()) > 200) r.p.teleportTo(c.getX() + .5, c.getY(), c.getZ() - 5.5);
            r.p.resetFallDistance();
            super.begin(r);
        }
        @Override protected void end(Run r) { super.end(r); sink(r, isle(r)); r.effect(MobEffects.SLOW_FALLING, 60, 0); }
    }

    // ── IV ─────────────────────────────────────────────────────────────────

    /** Три піратські кораблі кружляють і стріляють туди, де ти будеш. Корпус корабля — нерухомий гаст, якого клієнт малює кораблем. */
    private static final class Fleet extends Sail {
        Fleet() { super(6); deadly(); }
        @Override protected void begin(Run r) { super.begin(r); for (int i = 0; i < 3; i++) launch(r, i); r.sound(SoundEvents.RAID_HORN.value(), 1); }
        private Vec3 spot(Run r, int i) { double a = r.l().getGameTime() * .008 + i * 2.094; return pos(r).add(Math.cos(a) * 32, 6 + Math.sin(a * 1.7 + i) * 6, Math.sin(a) * 32); }
        private void launch(Run r, int i) {
            Mob m = r.spawn("minecraft:ghast", BlockPos.containing(spot(r, i)), 60, 0, null);
            if (m == null) return;
            m.setNoAi(true); m.setSilent(true);
            m.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 12000));
            r.s().putUUID("f" + i, m.getUUID());
        }
        @Override protected void fly(Run r) {
            int t = r.p.tickCount, down = r.s().getInt("downed");
            for (int i = 0; i < 3; i++) if ((down >> i & 1) == 0) {
                if (!(r.entity("f" + i) instanceof Mob m) || !m.isAlive() || m.distanceTo(r.p) > 90) { if (r.entity("f" + i) instanceof Mob m) m.discard(); launch(r, i); continue; }
                Vec3 v = spot(r, i).subtract(m.position()).scale(.05);
                if (v.length() > 1.1) v = v.normalize().scale(1.1);
                m.moveTo(m.getX() + v.x, m.getY() + v.y, m.getZ() + v.z, (float) Math.toDegrees(Math.atan2(-v.x, v.z)), 0);
                m.setYBodyRot(m.getYRot()); m.setYHeadRot(m.getYRot());
                if (t % 100 == i * 33) { aim(r, Look.CANNON, 34, m); r.l().playSound(null, m.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 3, 1.5f); }
            }
            if (have(r) == 3 && landed(r)) r.next();
        }
        @Override protected void watch(Run r) { for (int i = 0; i < 3; i++) if ((r.s().getInt("downed") >> i & 1) == 0 && r.entity("f" + i) instanceof Mob m) Look.show(r.p, Look.on(Look.PIRATE, m).v(m.getHealth() / m.getMaxHealth(), 0).n(i)); }
        @Override protected void died(Run r, LivingEntity dead, Entity killer) {
            for (int i = 0; i < 3; i++) if (r.s().hasUUID("f" + i) && r.s().getUUID("f" + i).equals(dead.getUUID())) {
                r.s().putInt("downed", r.s().getInt("downed") | 1 << i);
                Look.show(r.p, Look.at(Look.WRECK, dead.position()).yaw(dead.getYRot()).n(i));
                Quests.step(r.p, "korsar.downed", have(r));
                if (have(r) == 3) r.note("korsar.land");
            }
        }
        @Override protected int have(Run r) { return Integer.bitCount(r.s().getInt("downed")); }
        @Override protected int need(Run r) { return 3; }
        @Override protected Component hint(Run r) { return have(r) == 3 ? r.text("land") : super.hint(r); }
    }

    // ── V ──────────────────────────────────────────────────────────────────

    /** Крізь бурю: синя нитка тягнеться до щогли, а за мить туди б'є блискавка. */
    private static final class Storm extends Sail {
        private final int length;
        Storm(int length) { super(6); this.length = length; }
        @Override protected void begin(Run r) { super.begin(r); put(r.s(), "o", pos(r)); ServerLevel l = r.l(); l.setWeatherParameters(0, 12000, true, true); }
        @Override protected int style(Run r) { return 2; }
        @Override protected void fly(Run r) {
            if (!landed(r) && speed(r).length() > .2) { int c = r.s().getInt("c") - 1; r.s().putInt("c", c); if (c <= 0) { r.s().putInt("c", 48 - Math.min(22, have(r) / 100)); aim(r, Look.MAST, 28, null); } }
            Vec3 d = pos(r).subtract(get(r.s(), "o"));
            int far = (int) Math.hypot(d.x, d.z);
            if (far > have(r)) r.s().putInt("far", far);
            if (far >= length) r.next();
        }
        @Override protected int have(Run r) { return r.s().getInt("far"); }
        @Override protected int need(Run r) { return length; }
    }

    /** Візер з борту. Коли стріли його вже не беруть, корабель таранить. */
    private static final class Broadside extends Sail {
        Broadside() { super(8); }
        @Override protected void begin(Run r) {
            super.begin(r);
            Vec3 at = pos(r).add(r.p.getLookAngle().multiply(1, 0, 1).normalize().scale(24)).add(0, 4, 0);
            Mob m = r.spawn("minecraft:wither", BlockPos.containing(at), 0, 0, null);
            if (m == null) return;
            m.setTarget(r.p);
            r.s().putUUID("foe", m.getUUID());
        }
        @Override protected int style(Run r) { return 2; }
        @Override protected void watch(Run r) {
            if (!(r.entity("foe") instanceof WitherBoss w) || !w.isAlive()) { if (r.s().getInt("lost") > 10) r.redo("lost"); r.s().putInt("lost", r.s().getInt("lost") + 1); return; }
            r.s().putInt("lost", 0);
            if (w.getTarget() == null) w.setTarget(r.p);
            if (w.distanceTo(r.p) > 60) { Vec3 at = pos(r).add(speed(r).scale(30)).add(0, 5, 0); w.teleportTo(at.x, at.y, at.z); }
        }
        @Override protected void fly(Run r) {
            if (!(r.entity("foe") instanceof WitherBoss w) || !w.isPowered()) return;
            if (!r.s().getBoolean("told")) { r.s().putBoolean("told", true); r.note("korsar.ram"); }
            if (speed(r).length() < .45 || w.position().add(0, 1.7, 0).distanceTo(pos(r).add(0, 1.4, 0)) > 4.2 || Run.since(r.p, r.s(), "ram") < 30) return;
            r.s().putInt("ram", r.p.tickCount);
            w.invulnerableTime = 0;
            Vec3 push = speed(r).normalize().scale(1.4);
            w.hurt(r.p.damageSources().playerAttack(r.p), 34);
            w.setDeltaMovement(push);
            Look.show(r.p, Look.at(Look.SPLINTER, w.position().add(0, 1.5, 0)).n(1));
        }
        @Override protected void hurt(Run r, DamageSource s, float amount) { if (s.getEntity() instanceof WitherBoss && Run.since(r.p, r.s(), "bitten") > 80) { r.s().putInt("bitten", r.p.tickCount); crash(r); } }
        @Override protected void died(Run r, LivingEntity dead, Entity killer) { if (r.s().hasUUID("foe") && r.s().getUUID("foe").equals(dead.getUUID())) r.next(); }
        @Override protected boolean percent() { return true; }
        @Override protected int have(Run r) { return r.entity("foe") instanceof Mob m ? (int) (100 - 100 * m.getHealth() / m.getMaxHealth()) : 0; }
    }

    // ── навички ────────────────────────────────────────────────────────────

    /** На кораблі: нашому, човні, вагонетці чи кораблі Create Aeronautics. */
    static boolean aboard(ServerPlayer p) { return p.getVehicle() != null && !(p.getVehicle() instanceof LivingEntity && !(p.getVehicle() instanceof net.minecraft.world.entity.decoration.ArmorStand)) || flying(p); }
    private static boolean flying(ServerPlayer p) { return !Site.pos(p).closerThan(p.position(), 4); }

    @Override
    public void live(ServerPlayer p, int tier) {
        if (!p.isAlive() || !aboard(p)) return;
        if (Quests.level(p, CREW) > 0) for (Player o : p.serverLevel().getEntitiesOfClass(Player.class, p.getBoundingBox().inflate(12), o -> o != p)) o.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, true, false, true));
        if (Quests.level(p, ABOARD) == 0 || p.getVehicle() instanceof net.minecraft.world.entity.decoration.ArmorStand) return;
        CompoundTag c = new CompoundTag();
        c.putString("d", p.level().dimension().location().toString());
        c.putDouble("x", p.getX()); c.putDouble("y", p.getY()); c.putDouble("z", p.getZ());
        Quests.data(p).put("ship", c);
    }

    @Override
    public void fell(ServerPlayer p, int tier, LivingFallEvent e) { if (Quests.level(p, BOOTS) > 0) e.setDistance(Math.max(0, e.getDistance() - 20)); }

    @Override
    public void strike(ServerPlayer p, int tier, LivingEntity to, LivingIncomingDamageEvent e) {
        int l = Quests.level(p, KEEN);
        if (l > 0 && e.getSource().is(DamageTypeTags.IS_PROJECTILE)) e.setAmount(e.getAmount() * (1.15f + .1f * l));
    }

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        ServerLevel l = p.serverLevel();
        if (s == HOOK) {
            double reach = 24 + 8 * level;
            Vec3 eye = p.getEyePosition(), to = eye.add(p.getLookAngle().scale(reach));
            BlockHitResult b = l.clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (b.getType() != HitResult.Type.MISS) to = b.getLocation();
            EntityHitResult h = ProjectileUtil.getEntityHitResult(l, p, eye, to, p.getBoundingBox().expandTowards(to.subtract(eye)).inflate(1), o -> o instanceof LivingEntity && o.isAlive() && !(o instanceof net.minecraft.world.entity.decoration.ArmorStand), .4f);
            if (h == null && b.getType() == HitResult.Type.MISS) { Quests.note(p, "korsar.nothing"); return 0; }
            Vec3 at = h != null ? h.getEntity().position().add(0, 1, 0) : to;
            Look.show(p, Look.on(Look.HOOKED, p).at(at));
            l.playSound(null, p.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.5f, .8f);
            if (h != null && h.getEntity().getBbHeight() < 3 && !p.isShiftKeyDown()) {
                Vec3 v = p.position().subtract(h.getEntity().position());
                h.getEntity().setDeltaMovement(v.scale(.16).add(0, .35, 0));
                h.getEntity().hurtMarked = true;
            } else {
                Vec3 v = at.subtract(eye);
                p.stopRiding();
                p.setDeltaMovement(v.normalize().scale(Math.min(2.6, .5 + v.length() * .11)).add(0, .3, 0));
                p.hurtMarked = true;
                p.resetFallDistance();
            }
            return 14 - 2 * level;
        }
        CompoundTag c = Quests.data(p).getCompound("ship");
        ServerLevel to = c.isEmpty() ? null : Run.level(p, c.getString("d"));
        if (to == null) { Quests.note(p, "korsar.no_ship"); return 0; }
        l.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY(1), p.getZ(), 40, .4, .8, .4, .05);
        p.stopRiding();
        p.teleportTo(to, c.getDouble("x"), c.getDouble("y") + .5, c.getDouble("z"), p.getYRot(), p.getXRot());
        p.resetFallDistance();
        to.playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.4f, 1.2f);
        return 1500 - 300 * level;
    }
}
