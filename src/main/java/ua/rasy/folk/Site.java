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
import net.minecraft.world.level.levelgen.structure.Structure;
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
    static BlockPos structure(ServerLevel l, BlockPos from, int chunks, List<String> names) {
        var reg = l.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (String n : names) {
            HolderSet<Structure> set = n.startsWith("#") ? reg.getTag(TagKey.create(Registries.STRUCTURE, ResourceLocation.parse(n.substring(1)))).map(t -> (HolderSet<Structure>) t).orElse(null)
                    : reg.getHolder(ResourceLocation.parse(n)).map(h -> (HolderSet<Structure>) HolderSet.direct(h)).orElse(null);
            if (set == null || set.size() == 0) continue;
            Pair<BlockPos, Holder<Structure>> at = l.getChunkSource().getGenerator().findNearestMapStructure(l, set, from, chunks, false);
            if (at != null) return at.getFirst();
        }
        return null;
    }

    /** Справжнє місце гравця; на кораблі Create Aeronautics гра тримає його в технічній зоні. */
    public static net.minecraft.world.phys.Vec3 pos(ServerPlayer p) { return ua.rasy.upyr.Upyr.pos(p); }

    private Site() {}
}
