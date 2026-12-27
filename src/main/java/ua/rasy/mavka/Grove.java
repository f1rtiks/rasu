package ua.rasy.mavka;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** Дерева, які вирощує мод: рожеве з паростка й Дерево світу. Ставляться лише в порожнє місце, чужих блоків не чіпають. */
public final class Grove {
    private static BlockState leaf(Block b) { return b.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true).setValue(LeavesBlock.DISTANCE, 1); }

    /** Номер частини: рожеве дерево з паростка. Частини 1..4 — чверті Дерева світу. */
    public static final int BLOSSOM = 5;

    /** Рожеве дерево: стовбур закручений, на гілках квітуче листя, з-під нього звисають лози й світять два жаросвіти. */
    private static Map<BlockPos, BlockState> blossom() {
        Map<BlockPos, BlockState> m = new LinkedHashMap<>();
        BlockState wood = Blocks.CHERRY_WOOD.defaultBlockState();
        int[][] path = {{0, 0}, {0, 0}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {0, 0}};
        for (int y = 0; y < path.length; y++) { m.put(new BlockPos(path[y][0], y, path[y][1]), wood); if (y > 1) m.putIfAbsent(new BlockPos(path[y - 1][0], y, path[y - 1][1]), wood); }
        for (int[] c : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) m.put(new BlockPos(c[0], 0, c[1]), wood);
        for (int[] c : new int[][]{{3, 6, 1}, {-3, 5, 2}, {1, 7, -3}, {0, 9, 0}}) {
            m.put(new BlockPos(c[0] / 2, Math.min(7, c[1]), c[2] / 2), wood); m.put(new BlockPos(c[0], c[1], c[2]), wood);
            for (int x = -2; x <= 2; x++) for (int y = -1; y <= 1; y++) for (int z = -2; z <= 2; z++)
                if (x * x + z * z + y * y * 2 < 6.5) m.putIfAbsent(new BlockPos(c[0] + x, c[1] + y, c[2] + z), leaf((x * 5 + y * 3 + z * 7 & 7) == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.CHERRY_LEAVES));
        }
        m.put(new BlockPos(3, 4, 1), Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState()); m.put(new BlockPos(-3, 3, 2), Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
        return m;
    }

    /** Живе дерево — модель, а не блоки: тут лише місце, яке має бути вільним, і стовбур, крізь який не пройти. */
    static final List<BlockPos> TRUNK = new ArrayList<>();
    static final Map<BlockPos, BlockState> SPACE = new LinkedHashMap<>();
    static {
        for (int y = 0; y < 4; y++) for (int[] c : new int[][]{{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) TRUNK.add(new BlockPos(c[0], y, c[1]));
        for (int y = 0; y < 9; y++) { int r = y < 4 ? 2 : 3; for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) SPACE.put(new BlockPos(x, y, z), Blocks.BARRIER.defaultBlockState()); }
    }

    /** У скільки разів модель живого дерева більша за намальовану. */
    public static final double SIZE = 2.6;
    /** Середина листя гілки від підніжжя; числа ті самі, що в моделі (tools/rigs/grove.py, oak). */
    public static net.minecraft.world.phys.Vec3 bough(int i) {
        double a = i * .7854 + .2, r = (i % 2 == 0 ? 12.7 : 8.95) * SIZE / 16, y = (i % 2 == 0 ? 36.9 : 42.8) * SIZE / 16;
        return new net.minecraft.world.phys.Vec3(Math.sin(a) * r, y, Math.cos(a) * r);
    }

    /** Дерево світу: стовбур хрестом заввишки 16, а крона з чотирьох чвертей, по одній на пору року. */
    static Map<BlockPos, BlockState> world() {
        Map<BlockPos, BlockState> m = new LinkedHashMap<>();
        for (int y = 0; y < 18; y++) for (int[] c : new int[][]{{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}})
            if (y < 16 || c[0] == 0 && c[1] == 0) m.put(new BlockPos(c[0], y, c[1]), (y % 5 == 3 && c[0] == 0 && c[1] == 0 ? Blocks.VERDANT_FROGLIGHT : Blocks.OAK_WOOD).defaultBlockState());
        for (int[] c : new int[][]{{2, 0}, {-2, 0}, {0, 2}, {0, -2}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}}) m.put(new BlockPos(c[0], 0, c[1]), Blocks.OAK_WOOD.defaultBlockState());
        crown(m, 16, 8.5, 5.5, (x, y, z) -> {
            if (Math.hypot(x, z) < 5.3 && Math.abs(y) < 2) return null;     // усередині порожньо, інакше це дві тисячі блоків листя
            return x >= 0 ? z >= 0 ? leaf(Blocks.CHERRY_LEAVES) : leaf(Blocks.OAK_LEAVES) : z >= 0 ? Blocks.ORANGE_WOOL.defaultBlockState() : y > 1 ? Blocks.SNOW_BLOCK.defaultBlockState() : leaf(Blocks.SPRUCE_LEAVES);
        });
        return m;
    }

    /** Частина, що росте за один раз: {@link #BLOSSOM} — рожеве дерево, 1..4 — чверть Дерева світу за порою року; з першою росте й стовбур. */
    public static Map<BlockPos, BlockState> part(int n) {
        if (n == BLOSSOM) return blossom();
        Map<BlockPos, BlockState> all = world(), m = new LinkedHashMap<>();
        all.forEach((o, s) -> { if (n == (wood(s) ? 1 : o.getX() >= 0 ? o.getZ() >= 0 ? 1 : 2 : o.getZ() >= 0 ? 3 : 4)) m.put(o, s); });
        return m;
    }

    public static boolean wood(BlockState s) { return s.is(Blocks.OAK_WOOD) || s.is(Blocks.VERDANT_FROGLIGHT) || s.is(Blocks.CHERRY_WOOD); }

    private interface Pick { BlockState at(int x, int y, int z); }

    private static void crown(Map<BlockPos, BlockState> m, int cy, double r, double h, Pick f) {
        for (int y = (int) -h; y <= h; y++) for (int x = (int) -r; x <= r; x++) for (int z = (int) -r; z <= r; z++) {
            if (x * x / (r * r) + y * y / (h * h) + z * z / (r * r) > 1) continue;
            BlockState s = f.at(x, y, z);
            if (s != null) m.putIfAbsent(new BlockPos(x, cy + y, z), s);
        }
    }

    static boolean free(ServerLevel l, BlockPos at) { BlockState s = l.getBlockState(at); return s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty(); }

    /** Яка частка дерева вміститься в цьому місці. */
    static double room(ServerLevel l, BlockPos base, Map<BlockPos, BlockState> tree) {
        int ok = 0;
        for (BlockPos o : tree.keySet()) if (free(l, base.offset(o))) ok++;
        return ok / (double) tree.size();
    }

    /** Ставить дерево й повертає справді поставлені блоки. */
    static List<BlockPos> build(ServerLevel l, BlockPos base, Map<BlockPos, BlockState> tree) {
        List<BlockPos> put = new ArrayList<>();
        tree.forEach((o, s) -> {
            BlockPos at = base.offset(o);
            if (free(l, at) && l.setBlock(at, s, Block.UPDATE_CLIENTS)) put.add(at);
        });
        return put;
    }

    private Grove() {}
}
