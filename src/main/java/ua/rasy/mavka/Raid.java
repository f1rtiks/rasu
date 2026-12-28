package ua.rasy.mavka;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.levelgen.Heightmap;
import ua.rasy.Quests;

/** Істоти квестів: підопічні (лисиця, дух, олень) і нападники, яким потрібен не гравець, а те, що він боронить. */
final class Raid {
    /** Нападник: на гравця дивиться, лише коли той його вдарив. */
    static final String RAIDER = "rasy_raider";
    /** Одержимий: бачить лише свою ціль і не зважає навіть на того, хто його б'є. */
    static final String POSSESSED = "rasy_possessed";
    /** Підопічний: шкоди від світу не отримує. Значення — хто це. */
    static final String WARD = "rasy_ward";

    static boolean raider(Entity e) { return e.getPersistentData().getBoolean(RAIDER); }
    static boolean possessed(Entity e) { return e.getPersistentData().getBoolean(POSSESSED); }
    static String ward(Entity e) { return e.getPersistentData().getString(WARD); }

    static BlockPos ground(ServerLevel l, int x, int z) { return l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z)); }

    static boolean loaded(ServerLevel l, int x, int z) { return l.isLoaded(new BlockPos(x, l.getMinBuildHeight(), z)) && l.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(x >> 4, z >> 4)); }

    /** Суха місцина на поверхні за min..max блоків від точки й на схожій висоті; краще така, якої ніхто не бачить. */
    static BlockPos spot(ServerLevel l, BlockPos c, int min, int max, net.minecraft.util.RandomSource r) {
        BlockPos open = null;
        for (int i = 0; i < 24; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = min + r.nextDouble() * (max - min);
            int x = c.getX() + (int) Math.round(Math.cos(a) * d), z = c.getZ() + (int) Math.round(Math.sin(a) * d);
            if (!loaded(l, x, z)) continue;
            BlockPos at = ground(l, x, z);
            if (Math.abs(at.getY() - c.getY()) > 8 || !l.getFluidState(at).isEmpty() || !l.getFluidState(at.below()).isEmpty()) continue;
            if (!ua.rasy.folk.Site.seen(l, at)) return at;
            if (open == null) open = at;
        }
        return open == null ? c : open;
    }

    static Mob enemy(ServerPlayer p, EntityType<? extends Mob> type, BlockPos target) { return enemy(p, type, target, 0); }

    /** Нападник за 12–16 блоків від цілі; role — у чому його малювати, див. {@link Quests#GUISE}. */
    static Mob enemy(ServerPlayer p, EntityType<? extends Mob> type, BlockPos target, int role) {
        ServerLevel l = p.serverLevel();
        Mob m = type.create(l);
        if (m == null) return null;
        BlockPos at = spot(l, target, 12, 16, p.getRandom());
        m.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, p.getRandom().nextFloat() * 360, 0);
        m.finalizeSpawn(l, l.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
        if (role > 0) m.getPersistentData().putInt(Quests.GUISE, role);
        Quests.own(m, p).getPersistentData().putBoolean(RAIDER, true);
        m.setPersistenceRequired();
        for (EquipmentSlot s : EquipmentSlot.values()) m.setDropChance(s, 0);
        l.addFreshEntity(m);
        return m;
    }

    static Mob possessed(ServerPlayer p, EntityType<? extends Mob> type, BlockPos target) { return possessed(p, type, target, 0); }

    /** Нападник, який іде лише до цілі: власних бажань у нього не лишається, ходою керує квест. */
    static Mob possessed(ServerPlayer p, EntityType<? extends Mob> type, BlockPos target, int role) {
        Mob m = enemy(p, type, target, role);
        if (m == null) return null;
        m.getPersistentData().putBoolean(POSSESSED, true);
        m.goalSelector.removeAllGoals(g -> !(g instanceof net.minecraft.world.entity.ai.goal.FloatGoal));
        m.targetSelector.removeAllGoals(g -> true);
        m.setTarget(null);
        // інакше ударом щосекунди їх можна було б відсувати без кінця
        m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE).setBaseValue(.5);
        return m;
    }

    static List<Mob> near(ServerPlayer p, BlockPos c, double r) {
        return p.serverLevel().getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(c).inflate(r), e -> e.isAlive() && raider(e) && Quests.mine(e, p));
    }

    /** Підопічний. Лисиця світиться крізь дерева, а духів малює клієнт. */
    static <T extends Mob> T ward(ServerPlayer p, EntityType<T> type, BlockPos at, String kind) {
        ServerLevel l = p.serverLevel();
        T m = type.create(l);
        if (m == null) return null;
        m.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, p.getRandom().nextFloat() * 360, 0);
        Quests.own(m, p).getPersistentData().putString(WARD, kind);
        m.setPersistenceRequired();
        m.setCanPickUpLoot(false);
        if (kind.equals("fox")) m.addEffect(new MobEffectInstance(MobEffects.GLOWING, MobEffectInstance.INFINITE_DURATION, 0, false, false));
        l.addFreshEntity(m);
        return m;
    }

    private Raid() {}
}
