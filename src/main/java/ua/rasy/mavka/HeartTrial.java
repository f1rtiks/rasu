package ua.rasy.mavka;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import ua.rasy.*;

import static ua.rasy.Quests.*;
import static ua.rasy.Rasy.t;

/**
 * IV. Серце пущі: живе дерево боронять від лісорубів, паліїв і Жаровика. Дерево — модель: стовбур має міць, а кожна з восьми
 * гілок сама тліє, горить і чорніє. Воно й саме б'ється корінням з-під землі: і тих, хто коло стовбура, і далеких.
 */
final class HeartTrial implements Trial {
    static final int BOUGHS = 8;
    /** Секунди: ріст, підготовка, перепочинок між частинами, оживання після перемоги. */
    private static final int RISE = 5, GRACE = 8, REST = 10, RENEW = 4;
    /** Скільки гілка тліє, а тоді горить; згоріла має жар CHARRED. */
    private static final int SMOULDER = 6, BURN = 20, CHARRED = 99;
    /** Скільки гілок має згоріти, щоб дерево загинуло. */
    private static final int LOST = 5;
    /** Раз на скільки секунд дерево б'є, хто для нього вже близько і як далеко дістає коріння. */
    private static final int EVERY = 4;
    private static final double NEAR = 6.5, ROOTS = 20;
    /** Удари коріння: кільце довкола стовбура, батіг справа, батіг зліва, хватка під далеким. */
    static final int RING = 1, WHIP_R = 2, WHIP_L = 3, DIG = 4;
    private static final int[] TURN = {WHIP_R, DIG, RING, WHIP_L, DIG};
    /** Ролі для {@link Quests#GUISE}. */
    private static final int CUTTER = 1, EMBER = 2, CHIEF = 3;
    /** Прийоми Жаровика; кидок палія теж перший. */
    static final int THROW = 1, SLAM = 1, FLAME = 2, POTS = 3;
    /** Скільки лісорубів і паліїв водночас у кожній частині. */
    private static final int[] CUTTERS = {5, 3, 2}, EMBERS = {0, 3, 2};

    /** Скільки секунд триває кожна з двох частин до Жаровика. */
    private static int part() { return RasyConfig.SIEGE_MINUTES.get() * 20; }

    private static int role(Entity e) { return e.getPersistentData().getInt(GUISE); }

    @Override
    public boolean ready(ServerPlayer p) {
        if (p.level().dimension() != Level.OVERWORLD) { note(p, "overworld_only"); return false; }
        if (p.level().getDifficulty() == Difficulty.PEACEFUL) { note(p, "mavka.peaceful"); return false; }
        if (!Mavka.inForest(p)) { note(p, "mavka.need_forest"); return false; }
        return true;
    }

    @Override
    public Component begin(ServerPlayer p, CompoundTag m) {
        ServerLevel l = p.serverLevel();
        BlockPos best = null;
        double room = 0, good = -1;
        for (int dx = -14; dx <= 14; dx++) for (int dz = -14; dz <= 14; dz++) {
            if (Math.hypot(dx, dz) < 6) continue;
            int x = p.getBlockX() + dx, z = p.getBlockZ() + dz;
            if (!Raid.loaded(l, x, z)) continue;
            BlockPos at = Raid.ground(l, x, z);
            if (Math.abs(at.getY() - p.getY()) > 6 || !l.getBlockState(at.below()).is(BlockTags.DIRT) || !Grove.free(l, at)) continue;
            double r = Grove.room(l, at, Grove.SPACE);
            // найпросторіше місце, а з рівних те, що перед очима за дев'ять кроків
            double score = r * 20 - Math.abs(Math.hypot(dx, dz) - 9) * .2 + new Vec3(dx, 0, dz).normalize().dot(Vec3.directionFromRotation(0, p.getYRot()));
            if (score > good) { good = score; room = r; best = at; }
        }
        if (best == null || room < .85) { note(p, "heart.glade"); return null; }
        m.putLong("pos", best.asLong());
        m.putInt("grow", RISE);
        m.putDouble("trunk", 100);
        m.putIntArray("heat", new int[BOUGHS]);
        look(p, m, best, p.position(), 0);
        l.playSound(null, best, SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.BLOCKS, 2, .6f);
        return t("heart.go");
    }

    // ── дерево ─────────────────────────────────────────────────────────────

    /** Дерево виросло: крізь стовбур уже не пройти, а гілок можна торкнутися рукою. */
    private static void stand(ServerPlayer p, CompoundTag m, ServerLevel l, BlockPos at) {
        List<Long> put = new ArrayList<>();
        for (BlockPos o : Grove.TRUNK) if (Grove.free(l, at.offset(o)) && l.setBlock(at.offset(o), Blocks.BARRIER.defaultBlockState(), Block.UPDATE_CLIENTS)) put.add(at.offset(o).asLong());
        m.putLongArray("blocks", put.stream().mapToLong(Long::longValue).toArray());
        for (int i = 0; i < BOUGHS; i++) {
            Interaction e = EntityType.INTERACTION.create(l);
            CompoundTag size = new CompoundTag();
            size.putFloat("width", 2.2f); size.putFloat("height", 1.8f); size.putBoolean("response", true);
            e.load(size);
            Vec3 c = bough(at, i);
            e.moveTo(c.x, c.y - .9, c.z);
            own(e, p).getPersistentData().putString(Raid.WARD, "bough");
            e.getPersistentData().putInt("bough", i);
            l.addFreshEntity(e);
        }
        l.playSound(null, at, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 2, .6f);
    }

    private static Vec3 bough(BlockPos at, int i) { return at.getBottomCenter().add(Grove.bough(i)); }

    /** 0 жива, 1 тліє, 2 горить, 3 згоріла. */
    private static int state(int heat) { return heat == 0 ? 0 : heat <= SMOULDER ? 1 : heat < CHARRED ? 2 : 3; }
    private static int count(int[] heat, int state) { int n = 0; for (int h : heat) if (state(h) == state) n++; return n; }
    private static BlockPos pos(CompoundTag m) { return BlockPos.of(m.getLong("pos")); }

    /** b — тривога: 0 спокій, 1 біда, -1 радість. */
    private static void look(ServerPlayer p, CompoundTag m, BlockPos at, Vec3 to, double mood) {
        int n = 0;
        int[] heat = m.getIntArray("heat");
        for (int i = 0; i < heat.length; i++) n |= state(heat[i]) << i * 2;
        Vec3 d = to.subtract(at.getBottomCenter());
        Look.show(p, Look.at(Look.OAK, at).n(n).yaw(Math.toDegrees(Math.atan2(-d.x, d.z))).v(m.getDouble("trunk") / 100, mood).age((RISE - m.getInt("grow") + m.getInt("t")) * 20));
    }

    /** Куди дереву дивитися: на пожежу, на того, хто рубає, або на Мавку. */
    private static Vec3 care(ServerPlayer p, CompoundTag m, BlockPos at, List<Mob> foes) {
        int[] heat = m.getIntArray("heat");
        Vec3 sum = Vec3.ZERO;
        int n = 0;
        for (int i = 0; i < heat.length; i++) if (state(heat[i]) == 2) { sum = sum.add(bough(at, i)); n++; }
        if (n > 0) return sum.scale(1.0 / n);
        return foes.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(at.getCenter()))).filter(e -> e.distanceToSqr(at.getCenter()) < 100).map(Entity::position).orElse(p.position());
    }

    @Override
    public void second(ServerPlayer p, CompoundTag m) {
        ServerLevel l = p.serverLevel();
        BlockPos at = pos(m);
        boolean away = l.dimension() != Level.OVERWORLD || p.distanceToSqr(at.getCenter()) > 48 * 48;
        m.putInt("lost", away ? m.getInt("lost") + 1 : 0);
        if (m.getInt("lost") > 20) { fail(p, "left"); return; }
        if (away) return;
        if (m.getInt("grow") > 0) {
            m.putInt("grow", m.getInt("grow") - 1);
            look(p, m, at, p.position(), 0);
            if (m.getInt("grow") == 0) stand(p, m, l, at);
            return;
        }
        if (m.getInt("won") > 0) { renew(p, m, l, at); return; }
        int time = m.getInt("t") + 1, stage = Math.max(0, Math.min(2, (time - GRACE) / part()));
        m.putInt("t", time);
        List<Mob> foes = Raid.near(p, at, 48);
        if (time == GRACE || stage > m.getInt("stage")) {
            m.putInt("stage", stage);
            m.putInt("rest", stage == 0 ? 0 : REST);
            step(p, "heart.stage." + stage);
            p.playNotifySound(SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1, 1 - stage * .1f);
        }
        int rest = m.getInt("rest");
        if (rest > 0) {                                // перепочинок: дерево гоїться, ніхто новий не приходить
            m.putInt("rest", rest - 1);
            m.putDouble("trunk", Math.min(100, m.getDouble("trunk") + 2.5));
        } else if (time > GRACE) come(p, m, at, foes, stage, time);
        double was = m.getDouble("trunk");
        for (Mob e : foes) switch (role(e)) {
            case CUTTER -> chop(m, l, at, e, time);
            case EMBER -> toss(p, m, l, at, e);
            case CHIEF -> chief(p, m, l, at, e);
            default -> { }
        }
        pots(p, m, l, at);
        burn(p, m, l, at);
        smash(p, m, l, at, foes, time);
        if (m.getDouble("trunk") >= was && rest == 0) m.putDouble("trunk", Math.min(100, was + .15));
        double trunk = m.getDouble("trunk");
        int[] heat = m.getIntArray("heat");
        int fire = count(heat, 1) + count(heat, 2);
        look(p, m, at, care(p, m, at, foes), fire > 0 || trunk < was ? 1 : 0);
        if (fire > 0 && time % 5 == 0) l.playSound(null, at.above(3), SoundEvents.ELDER_GUARDIAN_AMBIENT_LAND, SoundSource.BLOCKS, 1.6f, .5f);
        if (trunk <= 0) { fail(p, "trunk"); return; }
        if (count(heat, 3) >= LOST) { fail(p, "crown"); return; }
        Mob boss = foes.stream().filter(e -> role(e) == CHIEF).findFirst().orElse(null);
        if (boss != null) bar(p, boss.getName(), boss.getHealth() / boss.getMaxHealth());
        else bar(p, t("bar.heart", (int) Math.ceil(trunk)), (float) trunk / 100);
    }

    /** Перемога: згорілі гілки по одній вкриваються новим листям, рани гояться. */
    private static void renew(ServerPlayer p, CompoundTag m, ServerLevel l, BlockPos at) {
        int left = m.getInt("won") - 1;
        m.putInt("won", left);
        int[] heat = m.getIntArray("heat");
        for (int i = 0, n = 0; i < heat.length && n < 2; i++) if (heat[i] != 0) { heat[i] = 0; n++; }
        if (left == 0) Arrays.fill(heat, 0);
        m.putIntArray("heat", heat);
        m.putDouble("trunk", Math.min(100, m.getDouble("trunk") + 30));
        look(p, m, at, p.position(), -1);
        l.playSound(null, at, SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.BLOCKS, 2, 1.3f - .15f * left);
        if (left == RENEW - 1 || left == 1) Look.show(p, Look.at(Look.BLOOM, at.above(6)));
        if (left == 0) complete(p);
    }

    // ── вогонь ─────────────────────────────────────────────────────────────

    /** Гілка тліє, горить і чорніє; з палаючої вогонь деколи перескакує на сусідню. */
    private static void burn(ServerPlayer p, CompoundTag m, ServerLevel l, BlockPos at) {
        int[] heat = m.getIntArray("heat");
        for (int i = 0; i < heat.length; i++) {
            if (heat[i] == 0 || heat[i] == CHARRED) continue;
            heat[i]++;
            if (heat[i] > SMOULDER) m.putDouble("trunk", m.getDouble("trunk") - .1);
            if (heat[i] == SMOULDER + 1) l.playSound(null, BlockPos.containing(bough(at, i)), SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1, .8f);
            if (heat[i] > SMOULDER + BURN) {
                heat[i] = CHARRED;
                Look.show(p, Look.at(Look.FALL, bough(at, i)));
                l.playSound(null, at.above(5), SoundEvents.ROOTS_BREAK, SoundSource.BLOCKS, 1.5f, .6f);
                step(p, "heart.bough", LOST - count(heat, 3));
            } else if (heat[i] > SMOULDER && l.random.nextFloat() < .03f) { int k = (i + (l.random.nextBoolean() ? 1 : BOUGHS - 1)) % BOUGHS; if (heat[k] == 0) heat[k] = 1; }
        }
        m.putIntArray("heat", heat);
    }

    /** Гасить одну гілку; згорілу вже не врятувати. */
    static boolean douse(ServerPlayer p, CompoundTag m, int i) {
        int[] heat = m.getIntArray("heat");
        if (i < 0 || i >= heat.length || heat[i] == 0 || heat[i] == CHARRED) return false;
        heat[i] = 0;
        m.putIntArray("heat", heat);
        BlockPos at = pos(m);
        Look.show(p, Look.at(Look.STEAM, bough(at, i)));
        look(p, m, at, p.position(), 0);
        p.serverLevel().playSound(null, BlockPos.containing(bough(at, i)), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .8f, 1.2f);
        return true;
    }

    /** Відро не виливається, а б'є струменем за 16 блоків: гасить гілки, збиває паліїв і дошкуляє Жаровику. */
    static void splash(ServerPlayer p, CompoundTag m) {
        if (p.getCooldowns().isOnCooldown(Items.WATER_BUCKET)) return;
        p.getCooldowns().addCooldown(Items.WATER_BUCKET, 10);
        ServerLevel l = p.serverLevel();
        Vec3 a = p.getEyePosition(), b = p.pick(16, 1, false).getLocation();
        Look.show(p, Look.from(Look.JET, a.add(p.getLookAngle().scale(.8)).add(0, -.35, 0), b));
        l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, .5f, 1.4f);
        for (int i = 0; i < BOUGHS; i++) if (off(a, b, bough(pos(m), i)) < 1.7) douse(p, m, i);
        for (Mob e : Raid.near(p, p.blockPosition(), 20)) {
            if (off(a, b, e.position().add(0, e.getBbHeight() / 2, 0)) > 1.1) continue;
            e.getPersistentData().putInt("wet", 5);
            if (role(e) != CUTTER) e.hurt(l.damageSources().playerAttack(p), role(e) == EMBER ? 5 : 3);
            if (role(e) != CHIEF) e.push((e.getX() - p.getX()) * .06, .15, (e.getZ() - p.getZ()) * .06);
        }
    }

    /** Відстань від точки до відрізка. */
    private static double off(Vec3 a, Vec3 b, Vec3 c) {
        Vec3 d = b.subtract(a);
        double k = d.lengthSqr() < 1e-6 ? 0 : Mth.clamp(c.subtract(a).dot(d) / d.lengthSqr(), 0, 1);
        return a.add(d.scale(k)).distanceTo(c);
    }

    // ── напасники ──────────────────────────────────────────────────────────

    /** Приходять не хвилями, а раз у раз по одному, доки їх менше, ніж має бути. */
    private static void come(ServerPlayer p, CompoundTag m, BlockPos at, List<Mob> foes, int stage, int time) {
        if (stage == 2 && foes.stream().noneMatch(e -> role(e) == CHIEF)) {
            m.putInt("miss", m.getInt("miss") + 1);    // відстав і зник: прийде знову, але з тим самим здоров'ям
            if (m.getInt("miss") == 1 && !m.contains("hurt") || m.getInt("miss") > 10) { m.putInt("miss", 1); arrive(p, m, at); }
        }
        if (time % 4 != 0) return;
        long cut = foes.stream().filter(e -> role(e) == CUTTER).count(), ember = foes.stream().filter(e -> role(e) == EMBER).count();
        if (ember < EMBERS[stage] && (ember <= cut || cut >= CUTTERS[stage])) foe(p, EntityType.PILLAGER, EMBER, at, "heart.ember", 22);
        else if (cut < CUTTERS[stage]) foe(p, EntityType.VINDICATOR, CUTTER, at, "heart.cutter", 26);
    }

    private static void foe(ServerPlayer p, EntityType<? extends Mob> type, int role, BlockPos at, String name, double hp) {
        Mob e = Raid.possessed(p, type, at, role);
        if (e == null) return;
        if (e instanceof net.minecraft.world.entity.raid.Raider r) r.setCanJoinRaid(false);
        e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
        e.setHealth((float) hp);
        e.setCustomName(t(name));
    }

    private static void arrive(ServerPlayer p, CompoundTag m, BlockPos at) {
        Mob e = Raid.enemy(p, EntityType.VINDICATOR, at, CHIEF);
        if (e == null) return;
        ((net.minecraft.world.entity.raid.Raider) e).setCanJoinRaid(false);
        set(e, Attributes.MAX_HEALTH, 110); set(e, Attributes.ARMOR, 6); set(e, Attributes.ATTACK_DAMAGE, 7); set(e, Attributes.KNOCKBACK_RESISTANCE, .8); set(e, Attributes.SCALE, 1.2); set(e, Attributes.MOVEMENT_SPEED, .31);
        e.setHealth(m.contains("hurt") ? m.getFloat("hurt") : 110);
        e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, MobEffectInstance.INFINITE_DURATION, 0, false, false));
        e.setCustomName(t("heart.chief"));
        e.setTarget(p);
        Look.show(p, Look.on(Look.ACTED, e).n(POTS));
        p.serverLevel().playSound(null, e.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2, .8f);
    }

    private static void set(Mob e, Holder<Attribute> a, double v) { if (e.getAttribute(a) != null) e.getAttribute(a).setBaseValue(v); }

    private static double far(Entity e, BlockPos at) { return Math.hypot(at.getX() + .5 - e.getX(), at.getZ() + .5 - e.getZ()); }

    private static void turn(Mob e, Vec3 to) {
        float yaw = (float) Math.toDegrees(Math.atan2(e.getX() - to.x, to.z - e.getZ()));
        e.setYRot(yaw); e.setYBodyRot(yaw); e.setYHeadRot(yaw);
    }

    private static void chop(CompoundTag m, ServerLevel l, BlockPos at, Mob e, int time) {
        if (far(e, at) > 3) { e.getNavigation().moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 1.05); return; }
        e.getNavigation().stop();
        turn(e, at.getCenter());
        if ((time + e.getId()) % 2 != 0) return;
        e.swing(InteractionHand.MAIN_HAND, true);
        m.putDouble("trunk", m.getDouble("trunk") - 1);
        l.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, Blocks.OAK_WOOD.defaultBlockState()), (at.getX() + .5 + e.getX()) / 2, e.getY() + 1, (at.getZ() + .5 + e.getZ()) / 2, 10, .2, .2, .2, .05);
        l.playSound(null, e.blockPosition(), SoundEvents.AXE_STRIP, SoundSource.HOSTILE, 1, .7f);
    }

    /** Палій спиняється за кілька кроків, розкручує горщик і кидає в цілу гілку. Мокрий не кидає. */
    private static void toss(ServerPlayer p, CompoundTag m, ServerLevel l, BlockPos at, Mob e) {
        CompoundTag d = e.getPersistentData();
        if (d.getInt("wet") > 0) { d.putInt("wet", d.getInt("wet") - 1); d.putInt("throw", 0); }
        if (far(e, at) > 9.5) { e.getNavigation().moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 1); return; }
        e.getNavigation().stop();
        turn(e, at.getCenter());
        int n = d.getInt("throw") + 1;
        d.putInt("throw", n % 9);
        if (n == 4) { Look.show(p, Look.on(Look.ACTED, e).n(THROW)); l.playSound(null, e.blockPosition(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.HOSTILE, 1, .8f); }
        if (n == 5) pot(p, m, l, at, e);
    }

    private static void pot(ServerPlayer p, CompoundTag m, ServerLevel l, BlockPos at, Mob e) {
        int[] heat = m.getIntArray("heat");
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < heat.length; i++) if (heat[i] == 0) free.add(i);
        if (free.isEmpty()) return;
        int i = free.get(l.random.nextInt(free.size()));
        Look.show(p, Look.from(Look.POTTED, e.position().add(0, e.getBbHeight() + .4, 0), bough(at, i)).n(20));
        l.playSound(null, e.blockPosition(), SoundEvents.SPLASH_POTION_THROW, SoundSource.HOSTILE, 1, .6f);
        ListTag all = m.getList("pots", Tag.TAG_INT);
        all.add(IntTag.valueOf(i));
        m.put("pots", all);
    }

    /** Горщики, кинуті минулої секунди, долетіли. */
    private static void pots(ServerPlayer p, CompoundTag m, ServerLevel l, BlockPos at) {
        ListTag old = m.getList("flying", Tag.TAG_INT);
        int[] heat = m.getIntArray("heat");
        for (Tag q : old) {
            int i = ((IntTag) q).getAsInt();
            if (heat[i] == 0) heat[i] = 1;
            l.playSound(null, BlockPos.containing(bough(at, i)), SoundEvents.DECORATED_POT_SHATTER, SoundSource.BLOCKS, 1.4f, .8f);
        }
        m.putIntArray("heat", heat);
        m.put("flying", m.getList("pots", Tag.TAG_INT));
        m.remove("pots");
    }

    /** Жаровик б'ється з Мавкою: удар молотом по землі (можна перестрибнути), струмінь вогню з міхів, горщики в крону. */
    private static void chief(ServerPlayer p, CompoundTag m, ServerLevel l, BlockPos at, Mob e) {
        CompoundTag d = e.getPersistentData();
        m.putFloat("hurt", e.getHealth());
        m.putInt("miss", 1);
        int move = d.getInt("move"), s = d.getInt("sec") + 1;
        d.putInt("sec", s);
        double far = e.distanceTo(p);
        if (move == 0) {
            if (e.getTarget() == null && !p.isCreative()) e.setTarget(p);
            if (s < 5) return;
            move = d.getInt("count") % 3 == 2 ? POTS : far < 5 ? SLAM : far < 11 ? FLAME : POTS;
            d.putInt("count", d.getInt("count") + 1);
            d.putInt("move", move);
            d.putInt("sec", 0);
            turn(e, move == POTS ? at.getCenter() : p.position());
            e.setNoAi(true);
            Look.show(p, Look.on(Look.ACTED, e).n(move));
            l.playSound(null, e.blockPosition(), move == FLAME ? SoundEvents.BLAZE_AMBIENT : SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.5f, move == SLAM ? 1.2f : .8f);
            return;
        }
        boolean end = switch (move) {
            case SLAM -> {
                l.playSound(null, e.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1, .7f);
                if (far < 5.5 && p.onGround()) { p.hurt(l.damageSources().mobAttack(e), 9); p.push(0, .5, 0); p.hurtMarked = true; }
                yield true;
            }
            case FLAME -> {
                if (d.getInt("wet") > 0) { d.remove("wet"); l.playSound(null, e.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 1, .8f); Look.show(p, Look.at(Look.STEAM, e.position().add(0, 1.4, 0))); Look.show(p, Look.on(Look.ACTED, e).n(0)); yield true; }
                l.playSound(null, e.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.2f, .6f);
                Vec3 to = p.position().subtract(e.position()).multiply(1, 0, 1);
                if (far < 9.5 && to.lengthSqr() > .01 && to.normalize().dot(Vec3.directionFromRotation(0, e.getYRot())) > .85 && e.hasLineOfSight(p)) { p.hurt(l.damageSources().mobAttack(e), 4); p.igniteForSeconds(2); }
                yield s >= 3;
            }
            default -> { if (s == 1) { pot(p, m, l, at, e); pot(p, m, l, at, e); } yield s >= 2; }
        };
        if (!end) return;
        d.putInt("move", 0);
        d.putInt("sec", 0);
        e.setNoAi(false);
    }

    /** Дерево замахується, а за секунду влучає: кільцем чи батогом по тих, хто біля стовбура, хваткою по тих, хто далі. Мавку не зачепить. */
    private static void smash(ServerPlayer p, CompoundTag m, ServerLevel l, BlockPos at, List<Mob> foes, int time) {
        if (m.contains("blow")) { land(m, l, at, foes); m.remove("blow"); }
        if (time % EVERY != 0) return;
        List<Mob> all = foes.stream().filter(e -> e.isAlive() && far(e, at) < ROOTS && Math.abs(e.getY() - at.getY()) < 6).sorted(Comparator.comparingDouble(e -> far(e, at))).toList();
        if (all.isEmpty()) return;
        int n = m.getInt("blows"), move = TURN[n % TURN.length];
        m.putInt("blows", n + 1);
        Mob e = move == DIG ? all.stream().filter(q -> far(q, at) > NEAR).findFirst().orElse(all.getFirst()) : all.getFirst();
        if (far(e, at) > NEAR) move = DIG;
        if (move == DIG) { e.getNavigation().stop(); e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 9, false, false)); }
        CompoundTag b = new CompoundTag();
        b.putInt("n", move); b.putDouble("x", e.getX()); b.putDouble("y", e.getY()); b.putDouble("z", e.getZ());
        m.put("blow", b);
        Vec3 d = e.position().subtract(at.getBottomCenter());
        Look.show(p, Look.at(Look.SMASH, e.position()).n(move).yaw(Math.toDegrees(Math.atan2(-d.x, d.z))));
        l.playSound(null, at, SoundEvents.ELDER_GUARDIAN_AMBIENT_LAND, SoundSource.BLOCKS, 1.6f, .55f);
        l.playSound(null, at, move == DIG ? SoundEvents.ROOTED_DIRT_BREAK : SoundEvents.ROOTS_BREAK, SoundSource.BLOCKS, 2, .5f);
    }

    /** Замах минулої секунди долетів. */
    private static void land(CompoundTag m, ServerLevel l, BlockPos at, List<Mob> foes) {
        CompoundTag b = m.getCompound("blow");
        int move = b.getInt("n");
        Vec3 c = at.getBottomCenter(), to = new Vec3(b.getDouble("x"), b.getDouble("y"), b.getDouble("z")), way = to.subtract(c).multiply(1, 0, 1).normalize();
        Vec3 side = new Vec3(-way.z, 0, way.x).scale(move == WHIP_R ? -1 : 1);                  // куди хльоскає корінь
        for (Mob e : foes) {
            if (!e.isAlive()) continue;
            Vec3 d = e.position().subtract(c).multiply(1, 0, 1);
            boolean hit = switch (move) { case WHIP_R, WHIP_L -> d.length() < NEAR + .8 && d.normalize().dot(way) > .1; case RING -> d.length() < NEAR + .5; default -> e.position().distanceTo(to) < 2.6; };
            if (!hit) continue;
            boolean chief = role(e) == CHIEF;
            e.hurt(l.damageSources().magic(), (float) (switch (move) { case RING -> 10; case DIG -> 11; default -> 9; } * (chief ? .5 : 1)));
            if (chief) continue;
            Vec3 v = switch (move) { case WHIP_R, WHIP_L -> side.scale(.95).add(way.scale(.45)).add(0, .42, 0); case RING -> d.normalize().scale(.6).add(0, .6, 0); default -> way.scale(.12).add(0, .95, 0); };
            e.setDeltaMovement(v);
            e.hurtMarked = true;
        }
        BlockPos on = BlockPos.containing(to);
        l.playSound(null, on, move == DIG ? SoundEvents.ROOTED_DIRT_BREAK : move == RING ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.BLOCKS, 2, move == DIG ? .5f : .6f);
        if (move != DIG) l.playSound(null, on, SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.BLOCKS, 1.4f, .6f);
    }

    static boolean part(CompoundTag m, BlockPos at) {
        for (long b : m.getLongArray("blocks")) if (b == at.asLong()) return true;
        return false;
    }

    @Override
    public void died(ServerPlayer p, CompoundTag m, LivingEntity dead, Entity killer) {
        if (!mine(dead, p) || role(dead) != CHIEF || m.getInt("won") > 0) return;
        m.putInt("won", RENEW);
        m.remove("blow");
        bar(p, null, 0);
        Raid.near(p, pos(m), 48).stream().filter(e -> e != dead).forEach(e -> Quests.vanish(p, e));
        step(p, "heart.won");
        sendState(p, false);
    }

    @Override public int steps(CompoundTag m) { return m.getInt("won") > 0 ? 4 : 0; }

    @Override
    public void describe(ServerPlayer p, CompoundTag m, Tale t) {
        int time = m.getInt("t"), stage = m.getInt("stage");
        int[] heat = m.getIntArray("heat");
        BlockPos at = pos(m);
        t.health(t("step.heart.trunk"), (int) Math.ceil(Math.max(0, m.getDouble("trunk"))));
        t.step(t("step.heart.boughs"), BOUGHS - count(heat, 3), BOUGHS);
        t.step(t("step.heart.chief"), m.getInt("won") > 0);
        if (stage < 2) { t.time = t("time.siege"); t.left = Math.max(0, GRACE + 2 * part() - time); }
        t.hint = t(m.getInt("won") > 0 ? "hint.heart.won" : time < GRACE ? "hint.heart.ready" : count(heat, 1) + count(heat, 2) > 0 ? "hint.heart.fire" : stage == 2 ? "hint.heart.chief" : stage == 1 ? "hint.heart.embers" : "hint.heart.cutters");
        if (p.level().dimension() == Level.OVERWORLD && p.distanceToSqr(at.getCenter()) > 20 * 20) t.goal(at.getX(), at.getZ());
    }

    @Override
    public void clear(ServerPlayer p, CompoundTag m) {
        ServerLevel l = p.server.overworld();
        for (long b : m.getLongArray("blocks")) if (l.getBlockState(BlockPos.of(b)).is(Blocks.BARRIER)) l.setBlock(BlockPos.of(b), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        if (m.contains("pos")) l.getEntitiesOfClass(Interaction.class, new AABB(pos(m)).inflate(12), e -> mine(e, p)).forEach(Entity::discard);
    }
}
