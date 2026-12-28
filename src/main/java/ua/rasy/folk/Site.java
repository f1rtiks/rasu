package ua.rasy.folk;

import com.mojang.datafixers.util.Pair;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.*;
import net.minecraft.Util;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.tags.TagKey;
import net.minecraft.util.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.phys.*;

/** Пошук місця: де стати, де поставити, де найближчий біом чи споруда. */
public final class Site {
    public static boolean loaded(ServerLevel l, int x, int z) { return l.isLoaded(new BlockPos(x, l.getMinBuildHeight(), z)) && l.areEntitiesLoaded(ChunkPos.asLong(x >> 4, z >> 4)); }

    public static boolean free(ServerLevel l, BlockPos at) { BlockState s = l.getBlockState(at); return s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty(); }

    /** Чи можна тут стояти. */
    public static boolean stand(ServerLevel l, BlockPos at) {
        return free(l, at) && free(l, at.above()) && l.getFluidState(at.below()).isEmpty() && l.getBlockState(at.below()).isFaceSturdy(l, at.below(), Direction.UP);
    }

    /** Поверхня над точкою просто неба. */
    public static BlockPos top(ServerLevel l, int x, int z) { return l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z)); }

    /** Підлога, найближча за висотою до y; працює в печері, Незері й на Місяці. null — стати ніде. */
    public static BlockPos floor(ServerLevel l, int x, int y, int z, int reach) {
        for (int d = 0; d <= reach; d++) for (int s = -1; s <= 1; s += 2) {
            BlockPos at = new BlockPos(x, y + d * s, z);
            if (stand(l, at)) return at;
        }
        return null;
    }

    /** Чи бачить це місце хтось із гравців: воно перед очима й нічим не заступлене. */
    public static boolean seen(ServerLevel l, BlockPos at) {
        Vec3 to = at.getCenter().add(0, .6, 0);
        for (ServerPlayer p : l.players()) {
            Vec3 eye = p.getEyePosition(), d = to.subtract(eye);
            double far = d.length();
            if (far > 96 || p.isSpectator() || far > 3 && d.scale(1 / far).dot(p.getLookAngle()) < .4) continue;
            if (l.clip(new ClipContext(eye, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }

    /** Місце за min..max блоків від точки, якого ніхто не бачить; як усе навколо на видноті, то будь-яке, а якщо не знайшлося, сама точка. Просто неба шукає спершу просто неба, а не в печері. */
    public static BlockPos near(ServerLevel l, BlockPos c, double min, double max, RandomSource r) {
        BlockPos open = null, cave = null;
        boolean sky = outside(l, c);
        for (int i = 0; i < 40; i++) {
            double a = r.nextDouble() * Mth.TWO_PI, d = min + r.nextDouble() * (max - min);
            int x = c.getX() + (int) Math.round(Math.cos(a) * d), z = c.getZ() + (int) Math.round(Math.sin(a) * d);
            if (!loaded(l, x, z)) continue;
            BlockPos at = floor(l, x, c.getY(), z, i < 20 ? 10 : 24);
            if (at == null) continue;
            if (sky && !outside(l, at)) { if (cave == null) cave = at; continue; }
            if (!seen(l, at)) return at;
            if (open == null) open = at;
        }
        return open != null ? open : cave != null ? cave : c;
    }

    /** Рівне вільне місце w×d×h поруч: кут із найменшими x і z. Немає такого, то високо над головою. */
    public static BlockPos room(ServerLevel l, BlockPos c, int w, int h, int d, RandomSource r) {
        for (int t = 0; t < 60; t++) {
            BlockPos at = near(l, c, 2, 6 + t / 4, r).offset(-w / 2, 0, -d / 2);
            if (clear(l, at, w, h, d) && stand(l, at.offset(w / 2, 0, d / 2))) return at;
        }
        for (int y = 0; y < 60; y++) if (clear(l, c.offset(-w / 2, y, 2), w, h, d)) return c.offset(-w / 2, y, 2);
        return c.offset(-w / 2, 60, 2);
    }

    private static boolean clear(ServerLevel l, BlockPos at, int w, int h, int d) {
        for (BlockPos b : BlockPos.betweenClosed(at, at.offset(w - 1, h - 1, d - 1))) if (!loaded(l, b.getX(), b.getZ()) || !free(l, b)) return false;
        return true;
    }

    /** Рівне місце просто неба під річ завбільшки 5 на 7 блоків: ні печери, ні схилу. Нема зовсім рівного — найрівніше з того, що трапилось; null — неба тут нема. */
    public static BlockPos plain(ServerLevel l, BlockPos c, double min, double max, RandomSource r) {
        BlockPos best = null;
        int cost = 99;
        if (l.dimensionType().hasCeiling()) return null;
        for (int i = 0; i < 90 && cost > 0; i++) {
            double a = r.nextDouble() * Mth.TWO_PI, d = min + r.nextDouble() * (max - min);
            int x = c.getX() + (int) Math.round(Math.cos(a) * d), z = c.getZ() + (int) Math.round(Math.sin(a) * d), off = 0;
            if (!loaded(l, x, z)) continue;
            BlockPos at = top(l, x, z);
            if (!stand(l, at)) continue;
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
                if (dx * dx + dz * dz > 13) continue;
                BlockPos b = top(l, x + dx, z + dz);
                off += Math.min(4, Math.abs(b.getY() - at.getY())) + (l.getFluidState(b.below()).isEmpty() ? 0 : 3);
            }
            if (off == 0 && seen(l, at) && i < 45) off = 1;                   // краще поза очима
            if (off < cost) { cost = off; best = at; }
        }
        return best;
    }

    private static boolean outside(ServerLevel l, BlockPos at) { return at.getY() >= top(l, at.getX(), at.getZ()).getY(); }

    /** Чи гравець зараз у біомі з цією назвою; «#тег» теж можна. */
    public static boolean in(ServerLevel l, BlockPos at, String biome) {
        Holder<Biome> b = l.getBiome(at);
        return biome.startsWith("#") ? b.is(TagKey.create(Registries.BIOME, ResourceLocation.parse(biome.substring(1)))) : b.is(ResourceLocation.parse(biome));
    }

    /** Шукає у фоні найближчий біом зі списку: на великій відстані це триває секунди й спинило б сервер. */
    public static CompletableFuture<Optional<BlockPos>> biome(ServerLevel l, BlockPos from, int range, List<String> names) {
        var src = l.getChunkSource().getGenerator().getBiomeSource();
        var sampler = l.getChunkSource().randomState().sampler();
        return CompletableFuture.supplyAsync(() -> {
            List<Predicate<Holder<Biome>>> any = new ArrayList<>();
            for (String n : names) {
                if (n.startsWith("#")) { TagKey<Biome> k = TagKey.create(Registries.BIOME, ResourceLocation.parse(n.substring(1))); any.add(b -> b.is(k)); }
                else { ResourceLocation k = ResourceLocation.parse(n); any.add(b -> b.is(k)); }
            }
            Pair<BlockPos, Holder<Biome>> at = src.findClosestBiome3d(from, range, range <= HIKE ? 32 : 64, 64, b -> any.stream().anyMatch(f -> f.test(b)), sampler, l);
            // пошук іде квадратами, тож у кутку місце буває дальшим за межу
            return at == null || range <= HIKE && Math.hypot(at.getFirst().getX() - from.getX(), at.getFirst().getZ() - from.getZ()) > range ? Optional.<BlockPos>empty() : Optional.of(at.getFirst());
        }, Util.backgroundExecutor());
    }

    /**
     * Найрівніше сухе місце радіусом r у секторі навколо напрямку turn, за min..max блоків від точки. Рельєф рахується за зерном світу, чанки не вантажаться.
     * Працює у фоні; висота в відповіді приблизна.
     */
    public static CompletableFuture<BlockPos> flat(ServerLevel l, BlockPos from, double min, double max, double turn, int r, long seed) {
        var gen = l.getChunkSource().getGenerator();
        var state = l.getChunkSource().randomState();
        return CompletableFuture.supplyAsync(() -> flat(gen, state, l, from, min, max, turn, r, seed).getFirst(), Util.backgroundExecutor());
    }

    /** Те саме, але в будь-який бік: де суша й рівніше. */
    public static CompletableFuture<BlockPos> land(ServerLevel l, BlockPos from, double min, double max, int r, long seed) {
        var gen = l.getChunkSource().getGenerator();
        var state = l.getChunkSource().randomState();
        return CompletableFuture.supplyAsync(() -> {
            double turn = RandomSource.create(seed).nextDouble() * Mth.TWO_PI;
            Pair<BlockPos, Double> best = null;
            for (int i = 0; i < 4 && (best == null || best.getSecond() > 4); i++) {
                Pair<BlockPos, Double> at = flat(gen, state, l, from, min, max, turn + i * Mth.HALF_PI, r, seed + i);
                if (best == null || at.getSecond() < best.getSecond()) best = at;
            }
            return best.getFirst();
        }, Util.backgroundExecutor());
    }

    /** Найвище місце не далі ніж за range блоків. */
    public static CompletableFuture<BlockPos> highest(ServerLevel l, BlockPos from, int range) {
        var gen = l.getChunkSource().getGenerator();
        var state = l.getChunkSource().randomState();
        return CompletableFuture.supplyAsync(() -> {
            BlockPos best = from.atY(gen.getBaseHeight(from.getX(), from.getZ(), Heightmap.Types.WORLD_SURFACE_WG, l, state));
            for (int step : new int[]{48, 16, 6}) {
                BlockPos c = step == 48 ? from : best;
                int n = step == 48 ? range / step : 3;
                for (int i = -n; i <= n; i++) for (int j = -n; j <= n; j++) {
                    int x = c.getX() + i * step, z = c.getZ() + j * step;
                    if (Math.hypot(x - from.getX(), z - from.getZ()) > range) continue;
                    int y = gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, l, state);
                    if (y > best.getY()) best = new BlockPos(x, y, z);
                }
            }
            return best;
        }, Util.backgroundExecutor());
    }

    private static Pair<BlockPos, Double> flat(net.minecraft.world.level.chunk.ChunkGenerator gen, net.minecraft.world.level.levelgen.RandomState state, ServerLevel l, BlockPos from, double min, double max, double turn, int r, long seed) {
            RandomSource rnd = RandomSource.create(seed);
            BlockPos best = null;
            double cost = Double.MAX_VALUE;
            for (int i = 0; i < 16 && cost > 1; i++) {
                double a = turn + (rnd.nextDouble() - .5) * 1.1, d = min + rnd.nextDouble() * (max - min);
                int x = from.getX() + (int) (Math.cos(a) * d), z = from.getZ() + (int) (Math.sin(a) * d), lo = 9999, hi = -9999, wet = 0;
                for (int k = 0; k < 9; k++) {
                    int X = x + (k % 3 - 1) * r, Z = z + (k / 3 - 1) * r, y = gen.getBaseHeight(X, Z, Heightmap.Types.WORLD_SURFACE_WG, l, state);
                    if (gen.getBaseHeight(X, Z, Heightmap.Types.OCEAN_FLOOR_WG, l, state) < y) wet++;
                    lo = Math.min(lo, y); hi = Math.max(hi, y);
                }
                double c = hi - lo + wet * 12;
                if (c < cost) { cost = c; best = new BlockPos(x, (lo + hi) / 2, z); }
            }
            return Pair.of(best, cost);
    }

    /** Чи є в цьому світі така споруда взагалі: мод міг її прибрати, а сервер міг вимкнути. */
    public static boolean known(ServerLevel l, String name) {
        return name.startsWith("#") || l.registryAccess().registryOrThrow(Registries.STRUCTURE).containsKey(ResourceLocation.parse(name));
    }

    /** Як далеко шукаємо споруди, блоків; споруди за правилами мода перевіряються почанково, тож ближче. */
    static final int FAR = 10000;
    private static final int OWN = 2500;

    private record Spot(double far, ChunkPos at, Holder<Structure> what, StructurePlacement by) {}

    /**
     * Найближча споруда з першої назви, яка знайшлася; fits відсіює зайві. Працює в основному потоці, як команда /locate.
     * Пошук самої гри тут не годиться: він бере першу-ліпшу споруду в кільці, інколи втричі дальшу за найближчу, а в Сутінковому лісі спиняє сервер.
     * Тож спершу лише за зерном світу рахуємо можливі місця, а перевіряємо їх від найближчого.
     */
    public static BlockPos structure(ServerLevel l, BlockPos from, List<String> names, Predicate<BlockPos> fits) { return structure(l, from, names, FAR, fits); }

    /** Далі за стільки блоків у квестах I і II рівня не посилаємо. */
    public static final int HIKE = 500;

    /** Те саме, але не далі ніж за most блоків. */
    public static BlockPos structure(ServerLevel l, BlockPos from, List<String> names, int most, Predicate<BlockPos> fits) {
        if (!l.structureManager().shouldGenerateStructures()) return null;
        var reg = l.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (String n : names) {
            HolderSet<Structure> set = n.startsWith("#") ? reg.getTag(TagKey.create(Registries.STRUCTURE, ResourceLocation.parse(n.substring(1)))).map(t -> (HolderSet<Structure>) t).orElse(null)
                    : reg.getHolder(ResourceLocation.parse(n)).map(h -> (HolderSet<Structure>) HolderSet.direct(h)).orElse(null);
            if (set == null || set.size() == 0) continue;
            double done = -1;
            for (int range = Math.min(most, FAR / 8); range <= most; range *= 2) {
                List<Spot> spots = new ArrayList<>();
                for (Holder<Structure> h : set) for (StructurePlacement w : l.getChunkSource().getGeneratorState().getPlacementsForStructure(h)) spots(l, h, w, from, done, range, spots);
                spots.sort(Comparator.comparingDouble(Spot::far));
                for (Spot s : spots) {
                    BlockPos at = s.by.getLocatePos(s.at);
                    if (fits.test(at) && real(l, s)) return at;
                }
                done = range;
            }
        }
        return null;
    }

    /** Можливі місця споруди не ближче ніж min і не далі ніж max. */
    private static void spots(ServerLevel l, Holder<Structure> h, StructurePlacement w, BlockPos from, double min, int max, List<Spot> out) {
        var state = l.getChunkSource().getGeneratorState();
        int cx = from.getX() >> 4, cz = from.getZ() >> 4;
        Consumer<ChunkPos> add = c -> {
            BlockPos at = w.getLocatePos(c);
            double far = Math.hypot(at.getX() - from.getX(), at.getZ() - from.getZ());
            if (far > min && far <= max) out.add(new Spot(far, c, h, w));
        };
        if (w instanceof ConcentricRingsStructurePlacement rings) {
            List<ChunkPos> all = state.getRingPositionsFor(rings);
            if (all != null) all.forEach(add);
        } else if (w instanceof RandomSpreadStructurePlacement grid) {
            int step = grid.spacing(), r = max / 16 / step + 2;
            for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) add.accept(grid.getPotentialStructureChunk(state.getLevelSeed(), cx + i * step, cz + j * step));
        } else {
            int r = Math.min(max, OWN) / 16 + 1;
            if (min >= OWN) return;
            for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) if (w.isStructureChunk(state, cx + i, cz + j)) add.accept(new ChunkPos(cx + i, cz + j));
        }
    }

    /** Чи споруда там справді є: спершу дешеві перевірки, а сам чанк рахується, лише коли вони пройшли. */
    private static boolean real(ServerLevel l, Spot s) {
        var src = l.getChunkSource();
        if (!s.by.isStructureChunk(src.getGeneratorState(), s.at.x, s.at.z)) return false;
        if (s.by instanceof RandomSpreadStructurePlacement || s.by instanceof ConcentricRingsStructurePlacement) {
            var seen = l.structureManager().checkStructurePresence(s.at, s.what.value(), s.by, false);
            if (seen != StructureCheckResult.CHUNK_LOAD_NEEDED) return seen == StructureCheckResult.START_PRESENT;
        } else {
            // перевірка гри тут рахувала б рельєф у кожному місці, тож досить біому
            var biome = src.getGenerator().getBiomeSource().getNoiseBiome(s.at.x * 4 + 2, l.getSeaLevel() >> 2, s.at.z * 4 + 2, src.randomState().sampler());
            if (!s.what.value().biomes().contains(biome)) return false;
        }
        var chunk = l.getChunk(s.at.x, s.at.z, ChunkStatus.STRUCTURE_STARTS);
        var start = l.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), s.what.value(), chunk);
        return start != null && start.isValid();
    }

    /** Верх споруди, якщо вона вся під землею, або її середина у світі зі стелею; null — стоїть на поверхні. */
    public static Integer depth(ServerLevel l, BlockPos at, String name) {
        var chunk = l.getChunk(at.getX() >> 4, at.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS);
        for (var e : chunk.getAllStarts().entrySet()) {
            var h = l.registryAccess().registryOrThrow(Registries.STRUCTURE).wrapAsHolder(e.getKey());
            if (!e.getValue().isValid() || !(name.startsWith("#") ? h.is(TagKey.create(Registries.STRUCTURE, ResourceLocation.parse(name.substring(1)))) : h.is(ResourceLocation.parse(name)))) continue;
            var box = e.getValue().getBoundingBox();
            if (l.dimensionType().hasCeiling()) return box.getCenter().getY();
            int top = l.getChunkSource().getGenerator().getBaseHeight(at.getX(), at.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, l, l.getChunkSource().randomState());
            return box.maxY() < top - 3 ? box.maxY() : null;
        }
        return null;
    }

    /** Справжнє місце гравця; на кораблі Create Aeronautics гра тримає його в технічній зоні. */
    public static net.minecraft.world.phys.Vec3 pos(ServerPlayer p) { return ua.rasy.upyr.Upyr.pos(p); }

    private Site() {}
}
