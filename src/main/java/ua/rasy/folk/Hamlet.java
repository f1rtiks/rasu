package ua.rasy.folk;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraft.world.phys.Vec3;
import ua.rasy.*;

/** Хутір, який мод ставить сам, коли справжнього села поблизу нема: колодязь, до чотирьох хат, жителі й голем. Після спроби земля стає такою, як була. */
public final class Hamlet {
    private static final String KEY = "hamlet";
    private static final int DEEP = 5, FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final String[] HOUSES = {"plains_small_house_1", "plains_small_house_3", "plains_small_house_5", "plains_medium_house_1", "plains_small_house_7", "plains_small_house_2"};

    private Hamlet() {}

    /** Чи хутір цієї спроби вже стоїть. */
    public static boolean stands(ServerPlayer p) { return Quests.data(p).contains(KEY); }

    /** Ставить хутір, щойно землю довкола завантажено; доти нічого не робить. */
    public static void build(ServerPlayer p, BlockPos at, int people, boolean guard) {
        ServerLevel l = p.serverLevel();
        if (stands(p) || Math.hypot(p.getX() - at.getX(), p.getZ() - at.getZ()) > 160) return;
        for (int x = -28; x <= 28; x += 14) for (int z = -28; z <= 28; z += 14) if (!Site.loaded(l, at.getX() + x, at.getZ() + z)) return;
        ListTag all = new ListTag();
        var rnd = p.getRandom();
        double turn = rnd.nextDouble() * Mth.TWO_PI;
        int first = rnd.nextInt(HOUSES.length);
        put(l, "town_centers/plains_fountain_01", at.getX(), at.getZ(), Rotation.NONE, all);
        for (int i = 0; i < 4; i++) for (int t = 0; t < 8; t++) {
            double a = turn + i * Mth.HALF_PI + (t % 4 - 1.5) * .22, d = 14 + t;
            int x = at.getX() + (int) Math.round(Math.cos(a) * d), z = at.getZ() + (int) Math.round(Math.sin(a) * d);
            if (put(l, "houses/" + HOUSES[(first + i) % HOUSES.length], x, z, Rotation.getRandom(rnd), all)) break;
        }
        CompoundTag h = new CompoundTag();
        h.putString("d", l.dimension().location().toString());
        h.put("boxes", all);
        Quests.data(p).put(KEY, h);
        people(p, at, people);
        if (guard) guard(p, at);
    }

    /** Жителі спроби довкола місця. */
    public static void people(ServerPlayer p, BlockPos at, int n) { for (int i = 0; i < n; i++) spawn(p, EntityType.VILLAGER, at, 4, 12); }
    public static void guard(ServerPlayer p, BlockPos at) { spawn(p, EntityType.IRON_GOLEM, at, 3, 9); }

    private static void spawn(ServerPlayer p, EntityType<? extends Mob> type, BlockPos at, double min, double max) {
        ServerLevel l = p.serverLevel();
        Mob m = type.create(l);
        if (m == null) return;
        BlockPos b = Site.near(l, Site.top(l, at.getX(), at.getZ()), min, max, p.getRandom());
        m.moveTo(b.getX() + .5, b.getY(), b.getZ() + .5, p.getRandom().nextFloat() * 360, 0);
        m.finalizeSpawn(l, l.getCurrentDifficultyAt(b), MobSpawnType.EVENT, null);
        m.setPersistenceRequired();
        l.addFreshEntityWithPassengers(Quests.own(m, p));
    }

    /** Земля, яку не шкода: не зачіпаємо нічого, що міг збудувати гравець. */
    private static boolean wild(BlockState s) {
        return s.getFluidState().isEmpty() && (s.canBeReplaced() || s.is(BlockTags.LEAVES) || s.is(BlockTags.OVERWORLD_NATURAL_LOGS) || s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD)
                || s.is(BlockTags.TERRACOTTA) || s.is(BlockTags.SNOW) || s.is(BlockTags.ICE) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS) || s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY) || s.is(Blocks.SANDSTONE)
                || s.is(Blocks.RED_SANDSTONE) || s.is(BlockTags.COAL_ORES) || s.is(BlockTags.IRON_ORES) || s.is(BlockTags.COPPER_ORES) || s.is(Blocks.BROWN_MUSHROOM) || s.is(Blocks.RED_MUSHROOM) || s.is(Blocks.CACTUS) || s.is(Blocks.SUGAR_CANE)
                || s.is(Blocks.PUMPKIN) || s.is(Blocks.CALCITE) || s.is(Blocks.MOSS_CARPET) || s.is(Blocks.SWEET_BERRY_BUSH) || s.is(Blocks.BAMBOO) || s.is(Blocks.BEE_NEST));
    }

    private static boolean put(ServerLevel l, String name, int x, int z, Rotation turn, ListTag all) {
        StructureTemplate t = l.getStructureManager().get(ResourceLocation.withDefaultNamespace("village/plains/" + name)).orElse(null);
        if (t == null) return false;
        StructurePlaceSettings set = new StructurePlaceSettings().setRotation(turn).setIgnoreEntities(true).addProcessor(BlockIgnoreProcessor.STRUCTURE_AND_AIR).addProcessor(JigsawReplacementProcessor.INSTANCE);
        BoundingBox zero = t.getBoundingBox(set, BlockPos.ZERO);
        BlockPos at = new BlockPos(x - (zero.minX() + zero.maxX()) / 2, 0, z - (zero.minZ() + zero.maxZ()) / 2);
        BoundingBox b = zero.moved(at.getX(), 0, at.getZ());
        if (!Site.loaded(l, b.minX(), b.minZ()) || !Site.loaded(l, b.maxX(), b.maxZ())) return false;
        List<Integer> tops = new ArrayList<>();
        for (int i = b.minX(); i <= b.maxX(); i++) for (int j = b.minZ(); j <= b.maxZ(); j++) tops.add(Site.top(l, i, j).getY() - 1);
        Collections.sort(tops);
        int floor = tops.get(tops.size() / 2);
        if (tops.get(tops.size() * 9 / 10) - tops.get(tops.size() / 10) > 4) return false;
        BoundingBox whole = new BoundingBox(b.minX(), floor - DEEP, b.minZ(), b.maxX(), floor + zero.getYSpan() + 1, b.maxZ());
        for (Tag o : all) { int[] f = ((CompoundTag) o).getIntArray("box"); if (whole.inflatedBy(1).intersects(new BoundingBox(f[0], f[1], f[2], f[3], f[4], f[5]))) return false; }
        for (BlockPos c : BlockPos.betweenClosed(whole.minX(), floor, whole.minZ(), whole.maxX(), whole.maxY(), whole.maxZ())) if (!wild(l.getBlockState(c)) || l.getBlockEntity(c) != null) return false;

        CompoundTag old = new CompoundTag();                                    // земля, яку потім повернемо
        List<BlockState> kinds = new ArrayList<>();
        List<Integer> cells = new ArrayList<>();
        for (int i = whole.minX(); i <= whole.maxX(); i++) for (int k = whole.minY(); k <= whole.maxY(); k++) for (int j = whole.minZ(); j <= whole.maxZ(); j++) {
            BlockState s = l.getBlockState(new BlockPos(i, k, j));
            int n = kinds.indexOf(s);
            if (n < 0) { n = kinds.size(); kinds.add(s); }
            cells.add(n);
        }
        ListTag names = new ListTag();
        kinds.forEach(s -> names.add(NbtUtils.writeBlockState(s)));
        old.putIntArray("box", new int[]{whole.minX(), whole.minY(), whole.minZ(), whole.maxX(), whole.maxY(), whole.maxZ()});
        old.put("kinds", names);
        old.putIntArray("cells", cells);
        all.add(old);

        for (int i = b.minX(); i <= b.maxX(); i++) for (int j = b.minZ(); j <= b.maxZ(); j++) {
            for (int k = floor + 1; k <= whole.maxY(); k++) l.setBlock(new BlockPos(i, k, j), Blocks.AIR.defaultBlockState(), FLAGS);
            for (int k = floor; k >= floor - DEEP; k--) { BlockPos c = new BlockPos(i, k, j); if (l.getBlockState(c).canBeReplaced()) l.setBlock(c, (k == floor ? Blocks.GRASS_BLOCK : Blocks.COBBLESTONE).defaultBlockState(), FLAGS); }
        }
        BlockPos to = at.atY(floor - zero.minY());
        t.placeInWorld(l, to, to, set, l.random, FLAGS);
        // скарбів у хатах нема: хутір з'являється щоразу
        for (BlockPos c : BlockPos.betweenClosed(whole.minX(), whole.minY(), whole.minZ(), whole.maxX(), whole.maxY(), whole.maxZ()))
            if (l.getBlockEntity(c) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity box) { box.setLootTable(null); box.clearContent(); }
        return true;
    }

    /** Спробу закінчено: хутір розсипається, земля вертається. */
    public static void clear(ServerPlayer p) {
        CompoundTag d = Quests.data(p);
        if (!d.contains(KEY)) return;
        CompoundTag h = d.getCompound(KEY);
        d.remove(KEY);
        ServerLevel l = Run.level(p, h.getString("d"));
        if (l == null) return;
        var blocks = l.holderLookup(Registries.BLOCK);
        List<Look> gone = new ArrayList<>();
        for (Tag o : h.getList("boxes", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) o;
            int[] f = c.getIntArray("box"), cells = c.getIntArray("cells");
            List<BlockState> kinds = c.getList("kinds", Tag.TAG_COMPOUND).stream().map(s -> NbtUtils.readBlockState(blocks, (CompoundTag) s)).toList();
            for (ServerPlayer q : l.players()) if (new BoundingBox(f[0], f[1], f[2], f[3], f[4], f[5]).isInside(q.blockPosition())) q.teleportTo(q.getX(), Math.max(q.getY(), f[4] + 1), q.getZ());
            int i = 0;
            for (int x = f[0]; x <= f[3]; x++) for (int y = f[1]; y <= f[4]; y++) for (int z = f[2]; z <= f[5]; z++) {
                BlockPos at = new BlockPos(x, y, z);
                BlockState was = kinds.get(cells[i++]), now = l.getBlockState(at);
                if (was == now) continue;
                if (l.getBlockEntity(at) instanceof net.minecraft.world.Container box) box.clearContent();
                if (!now.isAir() && l == p.level() && at.closerThan(p.blockPosition(), 48)) gone.add(Look.at(Look.LIFTED, at).n(Block.getId(now)).v(0, Kins.of(p) == null ? 0 : Kins.of(p).index));
                l.setBlock(at, was, FLAGS);
            }
        }
        Collections.shuffle(gone);
        Look.show(p, gone.subList(0, Math.min(90, gone.size())));
    }

    /** Чи є поруч хтось із них, живий. */
    public static <T extends Mob> List<T> around(ServerLevel l, Class<T> what, Vec3 at, double range) {
        return l.getEntitiesOfClass(what, net.minecraft.world.phys.AABB.ofSize(at, range * 2, 96, range * 2), Entity::isAlive);
    }
}
