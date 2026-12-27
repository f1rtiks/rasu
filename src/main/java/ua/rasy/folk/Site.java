package ua.rasy.folk;

import com.mojang.datafixers.util.Pair;
import java.util.*;
import java.util.concurrent.CompletableFuture;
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

    private static boolean outside(ServerLevel l, BlockPos at) { return at.getY() >= top(l, at.getX(), at.getZ()).getY(); }

    /** Чи гравець зараз у біомі з цією назвою; «#тег» теж можна. */
    public static boolean in(ServerLevel l, BlockPos at, String biome) {
        Holder<Biome> b = l.getBiome(at);
        return biome.startsWith("#") ? b.is(TagKey.create(Registries.BIOME, ResourceLocation.parse(biome.substring(1)))) : b.is(ResourceLocation.parse(biome));
    }

    /** Шукає у фоні перший знайдений біом зі списку: на великій відстані це триває секунди й спинило б сервер. */
    public static CompletableFuture<Optional<BlockPos>> biome(ServerLevel l, BlockPos from, int range, List<String> names) {
        var src = l.getChunkSource().getGenerator().getBiomeSource();
        var sampler = l.getChunkSource().randomState().sampler();
        return CompletableFuture.supplyAsync(() -> {
            for (String n : names) {
                Pair<BlockPos, Holder<Biome>> at = src.findClosestBiome3d(from, range, 64, 64, b -> n.startsWith("#")
                        ? b.is(TagKey.create(Registries.BIOME, ResourceLocation.parse(n.substring(1)))) : b.is(ResourceLocation.parse(n)), sampler, l);
                if (at != null) return Optional.of(at.getFirst());
            }
            return Optional.empty();
        }, Util.backgroundExecutor());
    }

    /** Найближча споруда; працює в основному потоці, як команда /locate. */
    static BlockPos structure(ServerLevel l, BlockPos from, int chunks, List<String> names) { return structure(l, from, chunks, names, false); }

    /** Чи є в цьому світі така споруда взагалі: мод міг її прибрати, а сервер міг вимкнути. */
    public static boolean known(ServerLevel l, String name) {
        return name.startsWith("#") || l.registryAccess().registryOrThrow(Registries.STRUCTURE).containsKey(ResourceLocation.parse(name));
    }

    /** Те саме, але споруда щоразу інша: знайдену раз гра позначає й удруге так не дає. */
    public static BlockPos fresh(ServerLevel l, BlockPos from, int chunks, List<String> names) { return structure(l, from, chunks, names, true); }

    private static BlockPos structure(ServerLevel l, BlockPos from, int chunks, List<String> names, boolean fresh) {
        var reg = l.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (String n : names) {
            HolderSet<Structure> set = n.startsWith("#") ? reg.getTag(TagKey.create(Registries.STRUCTURE, ResourceLocation.parse(n.substring(1)))).map(t -> (HolderSet<Structure>) t).orElse(null)
                    : reg.getHolder(ResourceLocation.parse(n)).map(h -> (HolderSet<Structure>) HolderSet.direct(h)).orElse(null);
            if (set == null || set.size() == 0) continue;
            if (own(l, set)) {
                BlockPos near = scan(l, set, from, chunks, fresh);
                if (near != null) return near;
                continue;
            }
            Pair<BlockPos, Holder<Structure>> at = l.getChunkSource().getGenerator().findNearestMapStructure(l, set, from, chunks, fresh);
            if (at != null) return at.getFirst();
        }
        return null;
    }

    /** Чи розставляє цю споруду мод за власними правилами (Сутінковий ліс), а не звичайними сітками гри. */
    private static boolean own(ServerLevel l, HolderSet<Structure> set) {
        var state = l.getChunkSource().getGeneratorState();
        for (Holder<Structure> h : set) for (StructurePlacement w : state.getPlacementsForStructure(h))
            if (!(w instanceof RandomSpreadStructurePlacement) && !(w instanceof ConcentricRingsStructurePlacement)) return true;
        return false;
    }

    /**
     * Пошук для таких споруд. Власний пошук Сутінкового лісу рахує рельєф у кожному місці навколо й спиняє сервер більш ніж на хвилину,
     * тож тут спершу дешеві перевірки (місце й біом), а сама споруда рахується лише там, де вони пройшли.
     */
    private static BlockPos scan(ServerLevel l, HolderSet<Structure> set, BlockPos from, int chunks, boolean fresh) {
        var src = l.getChunkSource();
        var state = src.getGeneratorState();
        int cx = from.getX() >> 4, cz = from.getZ() >> 4, tries = 0;
        for (int r = 0; r <= chunks; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz += Math.abs(dx) == r || r == 0 ? 1 : 2 * r) {
            int x = cx + dx, z = cz + dz;
            for (Holder<Structure> h : set) for (StructurePlacement w : state.getPlacementsForStructure(h)) {
                if (!w.isStructureChunk(state, x, z)) continue;
                var biome = src.getGenerator().getBiomeSource().getNoiseBiome(x * 4 + 2, l.getSeaLevel() >> 2, z * 4 + 2, src.randomState().sampler());
                if (!h.value().biomes().contains(biome)) continue;
                if (++tries > 8) return null;
                var chunk = l.getChunk(x, z, ChunkStatus.STRUCTURE_STARTS);
                var start = l.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), h.value(), chunk);
                if (start == null || !start.isValid() || fresh && !start.canBeReferenced()) continue;
                if (fresh) l.structureManager().addReference(start);
                return w.getLocatePos(start.getChunkPos());
            }
        }
        return null;
    }

    /** Справжнє місце гравця; на кораблі Create Aeronautics гра тримає його в технічній зоні. */
    public static net.minecraft.world.phys.Vec3 pos(ServerPlayer p) { return ua.rasy.upyr.Upyr.pos(p); }

    private Site() {}
}
