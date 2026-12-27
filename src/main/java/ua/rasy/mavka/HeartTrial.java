package ua.rasy.mavka;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import ua.rasy.*;

import static ua.rasy.Quests.*;
import static ua.rasy.Rasy.t;

/** IV. Серце пущі: десять хвилин боронити священне дерево від паліїв і гасити гілки. */
final class HeartTrial implements Trial {
    /** Скільки секунд горить гілка й скільки є на підготовку. */
    static final int BURN = 15, GRACE = 15;
    /** Скільки з них лише тліє і скільки чорна гілка тримається, поки не впаде. */
    private static final int SMOULDER = 5, CHAR = 3;
    /** Секунд дерево виростає і скільки після перемоги вкривається новим листям. */
    private static final int RISE = 5, RENEW = 5;
    private static final int LEADERS = 3;
    private static final String LEADER = "rasy_leader";
    private static final EntityType<? extends Mob> PYROMANCER = leader();

    @SuppressWarnings("unchecked")
    private static EntityType<? extends Mob> leader() {
        ResourceLocation id = ResourceLocation.parse("irons_spellbooks:pyromancer");
        return BuiltInRegistries.ENTITY_TYPE.containsKey(id) ? (EntityType<? extends Mob>) BuiltInRegistries.ENTITY_TYPE.get(id) : EntityType.VINDICATOR;
    }

    private static int all() { return RasyConfig.SIEGE_MINUTES.get() * 60; }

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
        Map<BlockPos, BlockState> tree = Grove.sacred();
        BlockPos best = null;
        double room = 0;
        for (int dx = -14; dx <= 14; dx++) for (int dz = -14; dz <= 14; dz++) {
            if (Math.hypot(dx, dz) < 5) continue;
            int x = p.getBlockX() + dx, z = p.getBlockZ() + dz;
            if (!Raid.loaded(l, x, z)) continue;
            BlockPos at = Raid.ground(l, x, z);
            if (Math.abs(at.getY() - p.getY()) > 6 || !l.getBlockState(at.below()).is(BlockTags.DIRT) || !Grove.free(l, at)) continue;
            double r = Grove.room(l, at, tree);
            if (r > room) { room = r; best = at; }
        }
        if (best == null || room < .85) { note(p, "heart.glade"); return null; }
        m.putLong("pos", best.asLong());
        m.putInt("grow", RISE);
        Look.show(p, Look.at(Look.GROW, best).n(0).v(0, RISE));
        l.playSound(null, best, SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.BLOCKS, 2, .6f);
        return t("heart.go");
    }

    /** Дерево виросло: рухомі блоки стають справжніми. */
    private static void stand(ServerLevel l, CompoundTag m, BlockPos at) {
        List<BlockPos> put = Grove.build(l, at, Grove.sacred());
        m.putLongArray("blocks", put.stream().mapToLong(BlockPos::asLong).toArray());
        m.putLongArray("leaves", put.stream().filter(b -> l.getBlockState(b).is(BlockTags.LEAVES)).mapToLong(BlockPos::asLong).toArray());
        l.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + .5, at.getY() + 5, at.getZ() + .5, 150, 3, 3, 3, 0);
        l.playSound(null, at, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 2, .6f);
    }

    /** Обличчя дерева дивиться туди, де горить, а як тихо, то на Мавку; стогін чути з боку пожежі. */
    private static void look(ServerPlayer p, CompoundTag m, ServerLevel l, BlockPos at, List<Mob> foes) {
        CompoundTag fire = m.getCompound("fire");
        Vec3 to = p.position();
        if (!fire.isEmpty()) { to = Vec3.ZERO; for (String k : fire.getAllKeys()) to = to.add(BlockPos.of(Long.parseLong(k)).getCenter().scale(1.0 / fire.size())); }
        Vec3 d = to.subtract(at.getBottomCenter());
        List<Look> all = new ArrayList<>(List.of(Look.at(Look.FACE, at).yaw(Math.toDegrees(Math.atan2(-d.x, d.z))).v(Math.min(1, fire.size() / 8.0), 0)));
        for (Mob f : foes) if (f.getType() == EntityType.HUSK) all.add(Look.on(Look.EYES, f));
        Look.show(p, all);
        if (!fire.isEmpty() && m.getInt("t") % 5 == 0) l.playSound(null, at.getX() + d.x, at.getY() + 3, at.getZ() + d.z, SoundEvents.ELDER_GUARDIAN_AMBIENT_LAND, SoundSource.BLOCKS, 1.6f, .5f);
    }

    /** Перемога: нове листя виростає хвилею згори донизу. */
    private static void renew(ServerPlayer p, CompoundTag m, ServerLevel l, BlockPos at) {
        int left = m.getInt("won") - 1, top = RENEW - left;
        m.putInt("won", left);
        look(p, m, l, at, List.of());
        var tree = Grove.sacred();
        for (long b : m.getLongArray("leaves")) {
            BlockPos o = BlockPos.of(b);
            if (o.getY() - at.getY() < 9 - top * 1.4 || l.getBlockState(o).is(BlockTags.LEAVES)) continue;
            l.setBlockAndUpdate(o, tree.get(o.subtract(at)));
            l.sendParticles(ParticleTypes.HAPPY_VILLAGER, o.getX() + .5, o.getY() + .5, o.getZ() + .5, 6, .4, .4, .4, 0);
        }
        l.playSound(null, at, SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.BLOCKS, 2, .7f + .15f * top);
        if (left == 0) { Look.show(p, Look.at(Look.BLOOM, at.above(6))); complete(p); }
    }

    private static BlockPos pos(CompoundTag m) { return BlockPos.of(m.getLong("pos")); }

    /** Яка частка крони вже згоріла, 0..1. */
    static double burnt(ServerLevel l, CompoundTag m) {
        long[] leaves = m.getLongArray("leaves");
        int gone = 0;
        for (long b : leaves) { BlockState s = l.getBlockState(BlockPos.of(b)); if (!s.is(BlockTags.LEAVES) && !s.is(Rasy.BURNING.get())) gone++; }
        return leaves.length == 0 ? 0 : gone / (double) leaves.length;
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
            Look.show(p, Look.at(Look.GROW, at).n(0).v(0, RISE).age((RISE - m.getInt("grow")) * 20));
            if (m.getInt("grow") == 0) stand(l, m, at);
            return;
        }
        if (m.getInt("won") > 0) { renew(p, m, l, at); return; }
        int time = m.getInt("t") + 1, all = all();
        m.putInt("t", time);
        List<Mob> foes = Raid.near(p, at, 48);
        act(p, m, l, at, foes);
        burn(p, l, m);
        look(p, m, l, at, foes);
        double burnt = burnt(l, m);
        if (burnt >= 1 / 3.0) { fail(p, "crown"); return; }
        bar(p, t("bar.heart", (int) Math.round(burnt * 100)), 1 - (float) (burnt * 3));
        int wave = (time - GRACE) / 60, last = all / 60 - 1;
        if (time >= GRACE && (time - GRACE) % 60 == 0 && wave <= last) wave(p, m, at, wave + 1, last + 1, foes.size());
        if (wave < last || !m.getBoolean("last")) return;
        long leaders = foes.stream().filter(e -> e.getPersistentData().getBoolean(LEADER)).count();
        if (leaders < LEADERS - m.getInt("slain")) {     // ватажок утік чи зник: замість нього прийде інший
            m.putInt("miss", m.getInt("miss") + 1);
            if (m.getInt("miss") > 15) { m.putInt("miss", 0); leader(p, at); }
        } else m.putInt("miss", 0);
        if (time >= all && m.getInt("slain") >= LEADERS) {
            m.putInt("won", RENEW);
            m.remove("fire");
            foes.forEach(e -> Quests.vanish(p, e));
        }
    }

    private static void wave(ServerPlayer p, CompoundTag m, BlockPos at, int n, int of, int alive) {
        boolean last = n == of;
        int burners = last ? 3 : 2 + n * 5 / of, blazes = last ? 0 : Math.min(3, n * 10 / of / 3 - (n * 10 / of < 4 ? 1 : 0));
        for (int i = 0; i < burners && alive < 14; i++, alive++) {
            Mob h = Raid.enemy(p, EntityType.HUSK, at);
            if (h == null) continue;
            h.setCustomName(t("burner"));
            h.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TORCH));
        }
        for (int i = 0; i < blazes && alive < 14; i++, alive++) Raid.enemy(p, EntityType.BLAZE, at);
        if (last) { m.putBoolean("last", true); for (int i = 0; i < LEADERS; i++) leader(p, at); }
        p.playNotifySound(SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1, 1);
        if (last) step(p, "heart.last"); else step(p, "heart.wave", n, of);
    }

    private static void leader(ServerPlayer p, BlockPos at) {
        Mob e = Raid.enemy(p, PYROMANCER, at);
        if (e == null) return;
        e.getPersistentData().putBoolean(LEADER, true);
        e.setTarget(p);
    }

    /** Палії йдуть до стовбура, блейзи й піроманти палять крону здалеку. */
    private static void act(ServerPlayer p, CompoundTag m, ServerLevel l, BlockPos at, List<Mob> foes) {
        for (Mob e : foes) {
            double d = Math.sqrt(e.distanceToSqr(at.getX() + .5, e.getY(), at.getZ() + .5));
            if (e.getType() == EntityType.HUSK) {
                if (d < 2.6) { e.swing(InteractionHand.MAIN_HAND); if (l.random.nextFloat() < .35f) ignite(l, m, null); }
                else if (e.getTarget() == null) e.getNavigation().moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 1.1);
                continue;
            }
            if (e.getTarget() == null) e.setTarget(p);
            if (d > 16 || l.random.nextFloat() >= .15f) continue;
            BlockPos hit = ignite(l, m, null);
            if (hit == null) continue;
            Vec3 a = e.getEyePosition(), b = hit.getCenter();
            for (int i = 0; i <= 12; i++) { Vec3 q = a.lerp(b, i / 12.0); l.sendParticles(ParticleTypes.FLAME, q.x, q.y, q.z, 2, .05, .05, .05, .01); }
            l.playSound(null, hit, SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1, 1);
        }
    }

    /** Підпалює цю гілку або випадкову (at = null). */
    static BlockPos ignite(ServerLevel l, CompoundTag m, BlockPos at) {
        if (at == null) {
            List<BlockPos> green = Arrays.stream(m.getLongArray("leaves")).mapToObj(BlockPos::of).filter(b -> l.getBlockState(b).is(BlockTags.LEAVES)).toList();
            if (green.isEmpty()) return null;
            at = green.get(l.random.nextInt(green.size()));
        }
        CompoundTag fire = m.getCompound("fire");
        fire.putInt(String.valueOf(at.asLong()), BURN);
        m.put("fire", fire);
        l.setBlockAndUpdate(at, heat(0));
        l.playSound(null, at, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, .7f, 1.2f);
        return at;
    }

    private static BlockState heat(int h) { return Rasy.BURNING.get().defaultBlockState().setValue(BurningBlock.HEAT, h); }

    /** Гілка тліє, горить, чорніє й падає. */
    private static void burn(ServerPlayer p, ServerLevel l, CompoundTag m) {
        CompoundTag fire = m.getCompound("fire");
        Set<Long> crown = new HashSet<>();
        for (long b : m.getLongArray("leaves")) crown.add(b);
        for (String k : List.copyOf(fire.getAllKeys())) {
            BlockPos at = BlockPos.of(Long.parseLong(k));
            if (!l.getBlockState(at).is(Rasy.BURNING.get())) { fire.remove(k); continue; }
            int left = fire.getInt(k) - 1, h = left > BURN - SMOULDER ? 0 : left > 0 ? 1 : 2;
            if (l.getBlockState(at).getValue(BurningBlock.HEAT) != h) l.setBlockAndUpdate(at, heat(h));
            l.sendParticles(h == 1 ? ParticleTypes.FLAME : ParticleTypes.SMOKE, at.getX() + .5, at.getY() + .5, at.getZ() + .5, h == 1 ? 6 : 3, .4, .4, .4, .01);
            if (left <= -CHAR) {
                fire.remove(k);
                l.removeBlock(at, false);
                Look.show(p, Look.at(Look.FALL, at));
                l.playSound(null, at, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1, .6f);
                continue;
            }
            fire.putInt(k, left);
            if (h != 1 || l.random.nextFloat() >= .07f) continue;
            BlockPos next = at.relative(Direction.getRandom(l.random));
            if (crown.contains(next.asLong()) && l.getBlockState(next).is(BlockTags.LEAVES)) ignite(l, m, next);
        }
    }

    /** Гасить палаючі гілки навколо точки. */
    static int douse(ServerLevel l, CompoundTag m, Vec3 c, double r) {
        CompoundTag fire = m.getCompound("fire");
        int n = 0;
        for (String k : List.copyOf(fire.getAllKeys())) {
            BlockPos at = BlockPos.of(Long.parseLong(k));
            if (at.distToCenterSqr(c) > r * r || fire.getInt(k) <= 0) continue;       // чорну вже не врятувати
            fire.remove(k);
            if (!l.getBlockState(at).is(Rasy.BURNING.get())) continue;
            for (ServerPlayer o : l.players()) if (o.distanceToSqr(at.getCenter()) < 64 * 64) Look.tell(o, List.of(Look.at(Look.STEAM, at)));
            l.setBlockAndUpdate(at, Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
            n++;
        }
        if (n > 0) l.playSound(null, BlockPos.containing(c), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .7f, 1.2f);
        return n;
    }

    /** Відро води не виливається, а б'є струменем за 16 блоків. */
    static void splash(ServerPlayer p, CompoundTag m) {
        if (p.getCooldowns().isOnCooldown(Items.WATER_BUCKET)) return;
        p.getCooldowns().addCooldown(Items.WATER_BUCKET, 10);
        ServerLevel l = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        HitResult hit = p.pick(16, 1, false);
        for (int i = 2; i < eye.distanceTo(hit.getLocation()); i++) { Vec3 q = eye.add(look.scale(i)); l.sendParticles(ParticleTypes.SPLASH, q.x, q.y, q.z, 6, .15, .15, .15, 0); }
        l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, .5f, 1.4f);
        if (hit.getType() == HitResult.Type.BLOCK) douse(l, m, hit.getLocation(), 2.6);
    }

    static boolean part(CompoundTag m, BlockPos at) {
        for (long b : m.getLongArray("blocks")) if (b == at.asLong()) return true;
        return false;
    }

    @Override
    public void died(ServerPlayer p, CompoundTag m, LivingEntity dead, Entity killer) {
        if (mine(dead, p) && dead.getPersistentData().getBoolean(LEADER)) { m.putInt("slain", m.getInt("slain") + 1); sendState(p, false); }
    }

    @Override public int steps(CompoundTag m) { return m.getInt("slain") >= LEADERS ? 4 : 0; }

    @Override
    public void describe(ServerPlayer p, CompoundTag m, Tale t) {
        int time = m.getInt("t"), all = all();
        boolean here = p.level().dimension() == Level.OVERWORLD;
        BlockPos at = pos(m);
        t.health(t("step.heart.crown"), here ? (int) Math.round(100 - 100 * burnt(p.serverLevel(), m)) : 100);
        t.step(t("step.heart.time"), Math.min(time, all) / 60, all / 60);
        t.step(t("step.heart.leaders"), Math.min(LEADERS, m.getInt("slain")), LEADERS);
        t.time = t("time.siege");
        t.left = Math.max(0, all - time);
        t.hint = t(m.getInt("won") > 0 ? "hint.heart.won" : time < GRACE ? "hint.heart.ready" : !m.getCompound("fire").isEmpty() ? "hint.heart.fire" : m.getBoolean("last") ? "hint.heart.leaders" : "hint.heart.fight");
        if (here && p.distanceToSqr(at.getCenter()) > 20 * 20) t.goal(at.getX(), at.getZ());
    }

    @Override
    public void clear(ServerPlayer p, CompoundTag m) {
        ServerLevel l = p.server.overworld();
        if (p.serverLevel() == l && m.getLongArray("blocks").length > 0) Look.show(p, Look.at(Look.SINK, pos(m)));       // дерево вертається в землю
        Set<Block> ours = Set.of(Blocks.OAK_WOOD, Blocks.VERDANT_FROGLIGHT, Blocks.AZALEA_LEAVES, Blocks.FLOWERING_AZALEA_LEAVES, Rasy.BURNING.get());
        for (long b : m.getLongArray("blocks")) if (ours.contains(l.getBlockState(BlockPos.of(b)).getBlock())) l.setBlock(BlockPos.of(b), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
