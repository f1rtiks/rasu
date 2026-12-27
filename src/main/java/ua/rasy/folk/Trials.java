package ua.rasy.folk;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import ua.rasy.Rasy;

/**
 * Світи квестів. Гора: підніжжя на Y 20, вершина на Y 2020, що SPAN блоків уздовж осі X стоїть така сама для іншого гравця.
 * Порожнеча: нічого, крім того, що поставить квест.
 */
public final class Trials extends ChunkGenerator {
    public static final ResourceKey<Level> MOUNTAIN = ResourceKey.create(Registries.DIMENSION, Rasy.id("mountain")), VOID = ResourceKey.create(Registries.DIMENSION, Rasy.id("void"));
    public static final int TOP = 2020, FOOT = 20, SPAN = 6000;
    public static final MapCodec<Trials> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource),
            Codec.BOOL.fieldOf("mountain").forGetter(g -> g.mountain)).apply(i, Trials::new));
    private static final SimplexNoise NOISE = new SimplexNoise(new LegacyRandomSource(2020));
    private final boolean mountain;

    public Trials(BiomeSource s, boolean mountain) { super(s); this.mountain = mountain; }

    /** Середина гори гравця за номером. */
    public static BlockPos peak(int slot) { return new BlockPos(slot * SPAN, TOP, 0); }

    /** Висота землі гори: схил один до одного, з уступами, хребтами й стрімчаками. */
    public static int height(int x, int z) {
        int cx = Math.floorMod(x + SPAN / 2, SPAN) - SPAN / 2;
        double r = Math.hypot(cx, z);
        if (r < 14) return TOP;                                                              // рівна вершина для бою
        double rough = Math.min(1, (r - 14) / 60), h = TOP - (r - 14) + rough * (22 * NOISE.getValue(x / 95.0, z / 95.0) + 7 * NOISE.getValue(x / 23.0, z / 23.0));
        double t = h / 14, f = t - Math.floor(t);
        h = .5 * h + 7 * (Math.floor(t) + f * f * (3 - 2 * f));
        return (int) Mth.clamp(h, FOOT, TOP);
    }

    private static BlockState skin(int y, int deep) {
        if (y < 520) return (deep == 0 ? Blocks.GRASS_BLOCK : deep < 4 ? Blocks.DIRT : Blocks.STONE).defaultBlockState();
        if (y < 1020) return ((y * 7 + deep) % 5 == 0 ? Blocks.COBBLESTONE : (y / 9) % 3 == 0 ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState();
        if (y < 1520) return (deep < 3 ? Blocks.SNOW_BLOCK : deep < 6 ? Blocks.PACKED_ICE : Blocks.STONE).defaultBlockState();
        return ((y / 6) % 2 == 0 ? Blocks.CALCITE : Blocks.DEEPSLATE).defaultBlockState();
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender b, RandomState rs, StructureManager sm, ChunkAccess c) {
        if (!mountain) return CompletableFuture.completedFuture(c);
        int[] h = new int[256];
        int low = Integer.MAX_VALUE, high = 0, x0 = c.getPos().getMinBlockX(), z0 = c.getPos().getMinBlockZ();
        for (int i = 0; i < 256; i++) { h[i] = height(x0 + (i & 15), z0 + (i >> 4)); low = Math.min(low, h[i]); high = Math.max(high, h[i]); }
        // глибше за 24 блоки камінь суцільний: такі секції ставимо цілими
        LevelChunkSection[] all = c.getSections();
        int solid = Math.max(0, (low - 24 - c.getMinBuildHeight()) >> 4);
        for (int i = 0; i < solid; i++) all[i] = new LevelChunkSection(new PalettedContainer<>(Block.BLOCK_STATE_REGISTRY, Blocks.STONE.defaultBlockState(), PalettedContainer.Strategy.SECTION_STATES), all[i].getBiomes());
        Heightmap floor = c.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG), top = c.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 256; i++) {
            int x = i & 15, z = i >> 4;
            for (int y = c.getMinBuildHeight() + solid * 16; y <= h[i]; y++) {
                BlockState s = skin(h[i], h[i] - y);
                c.setBlockState(at.set(x0 + x, y, z0 + z), s, false);
            }
            BlockState s = skin(h[i], 0);
            floor.update(x, h[i], z, s); top.update(x, h[i], z, s);
        }
        RandomSource r = RandomSource.create(c.getPos().toLong() * 31 + 7);
        for (int n = 0; high < 520 && low > FOOT && n < 4; n++) tree(c, x0 + 3 + r.nextInt(10), z0 + 3 + r.nextInt(10), 4 + r.nextInt(3));
        return CompletableFuture.completedFuture(c);
    }

    private static void tree(ChunkAccess c, int x, int z, int tall) {
        int y = height(x, z) + 1;
        BlockState leaf = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int dy = 2; dy <= tall + 1; dy++) { int w = dy > tall ? 1 : 2; for (int dx = -w; dx <= w; dx++) for (int dz = -w; dz <= w; dz++) if (Math.abs(dx) + Math.abs(dz) <= w) {
            BlockPos at = new BlockPos(x + dx, y + dy, z + dz);
            if (c.getBlockState(at).isAir()) c.setBlockState(at, leaf, false);
        } }
        for (int dy = 0; dy < tall; dy++) c.setBlockState(new BlockPos(x, y + dy, z), Blocks.SPRUCE_LOG.defaultBlockState(), false);
    }

    @Override protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }
    @Override public void applyCarvers(WorldGenRegion r, long seed, RandomState rs, BiomeManager b, StructureManager s, ChunkAccess c, GenerationStep.Carving g) {}
    @Override public void buildSurface(WorldGenRegion r, StructureManager s, RandomState rs, ChunkAccess c) {}
    @Override public void applyBiomeDecoration(WorldGenLevel l, ChunkAccess c, StructureManager s) {}
    @Override public void spawnOriginalMobs(WorldGenRegion r) {}
    @Override public int getGenDepth() { return mountain ? 2032 : 384; }
    @Override public int getSeaLevel() { return -64; }
    @Override public int getMinY() { return 0; }
    @Override public int getBaseHeight(int x, int z, Heightmap.Types t, LevelHeightAccessor l, RandomState rs) { return mountain ? height(x, z) + 1 : 0; }
    @Override public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor l, RandomState rs) {
        BlockState[] s = new BlockState[mountain ? height(x, z) + 1 : 0];
        Arrays.fill(s, Blocks.STONE.defaultBlockState());
        return new NoiseColumn(0, s);
    }
    @Override public void addDebugScreenInfo(List<String> l, RandomState rs, BlockPos p) {}
}
