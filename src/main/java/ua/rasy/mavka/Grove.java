package ua.rasy.mavka;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** Дерева, які вирощує мод: священне для облоги й Дерево світу. Ставляться лише в порожнє місце, чужих блоків не чіпають. */
public final class Grove {
    private static BlockState leaf(Block b) { return b.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true).setValue(LeavesBlock.DISTANCE, 1); }

    /** Священне дерево: стовбур 5 блоків, крона радіусом 3–4. Ключі відносно місця посадки. */
    static Map<BlockPos, BlockState> sacred() {
        Map<BlockPos, BlockState> m = new LinkedHashMap<>();
        for (int y = 0; y < 7; y++) m.put(new BlockPos(0, y, 0), (y == 2 ? Blocks.VERDANT_FROGLIGHT : Blocks.OAK_WOOD).defaultBlockState());
        crown(m, 6, 3.6, 2.6, (x, y, z) -> leaf((x * 7 + y * 5 + z * 3 & 3) == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES));
        return m;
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

    /** Частина, що росте за один раз: 0 — священне дерево, 1..4 — чверть Дерева світу за порою року; з першою росте й стовбур. */
    public static Map<BlockPos, BlockState> part(int n) {
        if (n == 0) return sacred();
        Map<BlockPos, BlockState> all = world(), m = new LinkedHashMap<>();
        all.forEach((o, s) -> { if (n == (wood(s) ? 1 : o.getX() >= 0 ? o.getZ() >= 0 ? 1 : 2 : o.getZ() >= 0 ? 3 : 4)) m.put(o, s); });
        return m;
    }

    private static boolean wood(BlockState s) { return s.is(Blocks.OAK_WOOD) || s.is(Blocks.VERDANT_FROGLIGHT); }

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
