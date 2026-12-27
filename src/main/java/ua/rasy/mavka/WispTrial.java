package ua.rasy.mavka;

import com.mojang.datafixers.util.Pair;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import net.minecraft.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.phys.Vec3;
import ua.rasy.*;

import static ua.rasy.Quests.*;
import static ua.rasy.Rasy.t;

/** II. Зниклі вогники: Фея, Лісовичок і Повітруля в трьох лісах. Кожне загадує загадку й чекає свій дар, а що це — треба здогадатися. */
final class WispTrial implements Trial {
    /** Біоми кожного духа: перший з Terralith, далі заміна зі звичайної гри. */
    private static final List<List<String>> HOMES = List.of(
            List.of("terralith:sakura_grove", "minecraft:cherry_grove"),
            List.of("terralith:cloud_forest", "minecraft:old_growth_spruce_taiga", "minecraft:old_growth_pine_taiga", "minecraft:taiga"),
            List.of("terralith:moonlight_grove", "minecraft:dark_forest"));
    /** Дари; номер = номер загадки rasy.riddle.N. */
    static final List<Predicate<ItemStack>> GIFTS = List.of(is(Items.HONEY_BOTTLE), is(Items.BONE_MEAL), is(Items.FEATHER), is(Items.APPLE), is(Items.SNOWBALL),
            is(Items.GLOW_BERRIES), s -> s.is(Items.RED_MUSHROOM) || s.is(Items.BROWN_MUSHROOM), s -> s.is(ItemTags.WOOL), is(Items.WATER_BUCKET), is(Items.LILY_PAD), is(Items.EGG));
    /** У кожного духа своя мелодія з чотирьох нот. */
    private static final float[][] SONG = {{1, 1.26f, 1.5f, 1.26f}, {.75f, .89f, 1.12f, 1}, {1.5f, 1.33f, 1.12f, .84f}};
    /** Скільки помилок пробачають, перш ніж сховатися до ночі. */
    private static final int TRIES = 3;
    /** Рухи: вітається чи говорить, хитає головою. */
    static final int SPEAK = 1, NO = 2;
    private static final Map<UUID, CompletableFuture<Optional<BlockPos>>> SEEK = new HashMap<>();

    private static Predicate<ItemStack> is(Item i) { return s -> s.is(i); }

    @Override
    public boolean ready(ServerPlayer p) {
        if (p.level().dimension() == Level.OVERWORLD) return true;
        note(p, "overworld_only");
        return false;
    }

    @Override
    public Component begin(ServerPlayer p, CompoundTag m) {
        SEEK.remove(p.getUUID());
        List<Integer> gifts = new ArrayList<>(java.util.stream.IntStream.range(0, GIFTS.size()).boxed().toList());
        Collections.shuffle(gifts, new Random(p.getRandom().nextLong()));
        ListTag list = new ListTag();
        for (int i = 0; i < 3; i++) { CompoundTag w = new CompoundTag(); w.putInt("gift", gifts.get(i)); w.putInt("who", i); list.add(w); }
        m.put("wisps", list);
        return t("wisp.go");
    }

    static List<CompoundTag> wisps(CompoundTag m) { return m.getList("wisps", Tag.TAG_COMPOUND).stream().map(CompoundTag.class::cast).toList(); }

    /** Шукає біом у фоні: на великій відстані це триває секунди й спинило б сервер. */
    private static CompletableFuture<Optional<BlockPos>> seek(ServerPlayer p, int i) {
        ServerLevel l = p.serverLevel();
        BiomeSource src = l.getChunkSource().getGenerator().getBiomeSource();
        Climate.Sampler sampler = l.getChunkSource().randomState().sampler();
        BlockPos from = p.blockPosition();
        int range = RasyConfig.SEARCH.get();
        double a = p.getRandom().nextDouble() * Math.PI * 2;
        return CompletableFuture.supplyAsync(() -> {
            for (String name : HOMES.get(i)) {
                ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, ResourceLocation.parse(name));
                Pair<BlockPos, Holder<Biome>> at = src.findClosestBiome3d(from, range, 64, 64, b -> b.is(key), sampler, l);
                if (at != null) return Optional.of(at.getFirst());
            }
            return Optional.of(from.offset((int) (Math.cos(a) * 700), 0, (int) (Math.sin(a) * 700)));
        }, Util.backgroundExecutor());
    }

    @Override
    public void second(ServerPlayer p, CompoundTag m) {
        ServerLevel l = p.serverLevel();
        if (l.dimension() != Level.OVERWORLD) return;
        List<CompoundTag> all = wisps(m);
        for (int i = 0; i < all.size(); i++) {
            CompoundTag w = all.get(i);
            if (w.contains("x")) continue;
            CompletableFuture<Optional<BlockPos>> f = SEEK.get(p.getUUID());
            if (f == null) SEEK.put(p.getUUID(), seek(p, i));
            else if (f.isDone()) {
                SEEK.remove(p.getUUID());
                BlockPos at = f.isCompletedExceptionally() ? p.blockPosition().offset(700, 0, 0) : f.join().orElseThrow();
                w.putInt("x", at.getX()); w.putInt("z", at.getZ());
            }
            break;
        }
        for (CompoundTag w : all) if (w.contains("x") && !w.getBoolean("done") && !hidden(p, w)) appear(p, w);
        CompoundTag w = next(p, m);
        if (w != null) sing(p, w, all.indexOf(w));
        for (CompoundTag q : all) if (q.hasUUID("id") && !q.getBoolean("done")) { Entity e = l.getEntity(q.getUUID("id")); if (e != null) look(p, q, e); }
    }

    /** Сумує, доки з ним не заговорили. Чого хоче, не показує: на те й загадка. */
    private static void look(ServerPlayer p, CompoundTag w, Entity e) { Look.show(p, Look.on(Look.WISP, e).n(w.getInt("who")).v(w.getInt("miss") > 0 ? -.6 : w.getBoolean("heard") ? 0 : -1, 0)); }

    /** Хто образився, ховається до наступної ночі. */
    private static boolean hidden(ServerPlayer p, CompoundTag w) { return w.getLong("wait") > p.server.overworld().getDayTime(); }

    /** Найближчий дух, до якого зараз можна йти. */
    static CompoundTag next(ServerPlayer p, CompoundTag m) {
        return wisps(m).stream().filter(w -> w.contains("x") && !w.getBoolean("done") && !hidden(p, w)).min(Comparator.comparingDouble(w -> far(p, w))).orElse(null);
    }

    static double far(ServerPlayer p, CompoundTag w) { return Math.hypot(w.getInt("x") + .5 - p.getX(), w.getInt("z") + .5 - p.getZ()); }

    private static void appear(ServerPlayer p, CompoundTag w) {
        ServerLevel l = p.serverLevel();
        int x = w.getInt("x"), z = w.getInt("z");
        if (far(p, w) > 48 || !Raid.loaded(l, x, z) || w.hasUUID("id") && l.getEntity(w.getUUID("id")) != null) return;
        BlockPos at = tree(l, x, z);
        Allay a = Raid.ward(p, EntityType.ALLAY, at, "wisp");
        if (a == null) return;
        a.setNoAi(true);
        a.setInvulnerable(true);
        a.setCustomName(name(w));
        a.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE).setBaseValue(3.1);      // на зріст як модель, щоб легко було влучити
        a.refreshDimensions();
        w.putUUID("id", a.getUUID());
        w.putInt("x", at.getX()); w.putInt("z", at.getZ());
        look(p, w, a);
    }

    private static net.minecraft.network.chat.MutableComponent name(CompoundTag w) { return t("wisp." + w.getInt("who")); }

    /** Каже гравцеві щось від свого імені. */
    private static void say(ServerPlayer p, CompoundTag w, Component what) { p.displayClientMessage(name(w).append(": ").withStyle(ChatFormatting.YELLOW).append(what.copy().withStyle(ChatFormatting.AQUA)), true); }

    /** Місце біля стовбура якнайближче до точки, а без дерев просто суха земля. */
    private static BlockPos tree(ServerLevel l, int x, int z) {
        BlockPos dry = null, best = null;
        double bd = 1e9, dd = 1e9;
        for (int dx = -14; dx <= 14; dx++) for (int dz = -14; dz <= 14; dz++) {
            if (!Raid.loaded(l, x + dx, z + dz)) continue;
            BlockPos at = Raid.ground(l, x + dx, z + dz);
            double d = dx * dx + dz * dz;
            if (!Grove.free(l, at) || !l.getFluidState(at.below()).isEmpty() || l.getBlockState(at.below()).is(BlockTags.LOGS)) continue;
            if (d < dd) { dd = d; dry = at; }
            if (d < bd) for (Direction s : Direction.Plane.HORIZONTAL) if (l.getBlockState(at.above().relative(s)).is(BlockTags.LOGS)) { bd = d; best = at; }
        }
        return best != null ? best : dry != null ? dry : Raid.ground(l, x, z);
    }

    /** Пісня: ноти летять у бік духа, а дзвін чути звідти ж. Хто йде не туди, чує її фальшивою. */
    private static void sing(ServerPlayer p, CompoundTag w, int i) {
        double far = far(p, w);
        if (far < 6) return;
        ServerLevel l = p.serverLevel();
        Vec3 dir = new Vec3(w.getInt("x") + .5 - p.getX(), 0, w.getInt("z") + .5 - p.getZ()).normalize(), eye = p.getEyePosition();
        Look.tell(p, List.of(Look.at(Look.SONG, new Vec3(w.getInt("x") + .5, p.getY(), w.getInt("z") + .5))));
        double right = dir.dot(p.getLookAngle().multiply(1, 0, 1).normalize());
        Vec3 at = eye.add(dir.scale(8));
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(SoundEvents.NOTE_BLOCK_CHIME, SoundSource.NEUTRAL, at.x, at.y, at.z,
                far < 200 ? .9f : .5f, SONG[i][p.tickCount / 20 % 4] * (right > .5 ? 1 : .94f), l.random.nextLong()));
    }

    /** ПКМ по духу: порожня рука слухає загадку, предмет — спроба вгадати. */
    static void talk(ServerPlayer p, CompoundTag m, Entity hit, ItemStack gift) {
        CompoundTag w = wisps(m).stream().filter(q -> q.hasUUID("id") && q.getUUID("id").equals(hit.getUUID())).findFirst().orElse(null);
        if (w == null || w.getBoolean("done")) return;
        ServerLevel l = p.serverLevel();
        boolean heard = w.getBoolean("heard");
        w.putBoolean("heard", true);
        if (gift.isEmpty() || !heard) {
            say(p, w, t("riddle." + w.getInt("gift")));
            Look.show(p, Look.on(Look.ACTED, hit).n(SPEAK));
            look(p, w, hit);
            sendState(p, false);
            p.playNotifySound(SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, SoundSource.NEUTRAL, 1, 1);
            return;
        }
        if (!GIFTS.get(w.getInt("gift")).test(gift)) {
            int miss = w.getInt("miss") + 1;
            w.putInt("miss", miss);
            Look.show(p, Look.on(Look.ACTED, hit).n(NO));
            l.playSound(null, hit.blockPosition(), SoundEvents.ALLAY_HURT, SoundSource.NEUTRAL, 1, .6f);
            if (miss < TRIES) {                          // спершу натяк, потім ще й попередження
                say(p, w, t("riddle.clue." + w.getInt("gift")));
                if (miss == TRIES - 1) step(p, "wisp.last");
                look(p, w, hit);
                return;
            }
            w.remove("miss");
            long now = p.server.overworld().getDayTime();
            w.putLong("wait", now - now % 24000 + DUSK + (now % 24000 >= DUSK ? 24000 : 0));
            w.remove("id");
            Quests.vanish(p, hit);
            step(p, "wisp.wrong", name(w));
            return;
        }
        if (gift.is(Items.WATER_BUCKET)) p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        else gift.shrink(1);
        w.putBoolean("done", true);
        Look.show(p, Look.at(Look.GIFT, hit.position()).n(w.getInt("gift") | w.getInt("who") << 8).yaw(net.minecraft.util.Mth.wrapDegrees(Math.toDegrees(Math.atan2(hit.getX() - p.getX(), p.getZ() - hit.getZ())))));
        for (float f : SONG[wisps(m).indexOf(w)]) l.playSound(null, hit.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, .8f, f);
        l.playSound(null, hit.blockPosition(), SoundEvents.ALLAY_ITEM_GIVEN, SoundSource.NEUTRAL, 1.5f, 1);
        hit.discard();
        int n = (int) wisps(m).stream().filter(q -> q.getBoolean("done")).count();
        if (n == 3) complete(p); else { step(p, "wisp.found", name(w), n); sendState(p, false); }
    }

    @Override public int steps(CompoundTag m) { int b = 0, i = 0; for (CompoundTag w : wisps(m)) b |= w.getBoolean("done") ? 1 << i++ : 0 << i++; return b; }

    @Override
    public void describe(ServerPlayer p, CompoundTag m, Tale t) {
        List<CompoundTag> all = wisps(m);
        for (int i = 0; i < all.size(); i++) t.step(t("step.wisp." + (i + 1)), all.get(i).getBoolean("done"));
        CompoundTag w = next(p, m);
        if (p.level().dimension() != Level.OVERWORLD) t.hint = t("hint.wisp.home");
        else if (w == null) t.hint = t(all.stream().anyMatch(q -> !q.contains("x")) ? "hint.wisp.listen" : "hint.wisp.night");
        else {
            double far = far(p, w);
            t.hint = far < 24 ? w.getBoolean("heard") ? t("riddle." + w.getInt("gift")) : t("hint.wisp.talk", name(w)) : t("hint.wisp.song", far < 100 ? 50 : (int) (far / 100) * 100);
        }
    }

    @Override public void clear(ServerPlayer p, CompoundTag m) { SEEK.remove(p.getUUID()); }
}
