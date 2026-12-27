package ua.rasy.mavka;

import java.util.*;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.common.Tags;
import ua.rasy.*;

import static ua.rasy.Quests.*;
import static ua.rasy.Rasy.t;

/** V. Чотири пори року: чотири боси без металу, а тоді Дерево світу, яке треба доглянути в кожну пору. */
final class SeasonTrial implements Trial {
    private static final int HUNT = 0, SEED = 1, GROW = 2;
    /** Весна, літо, осінь, зима: справжній бос і заміна, якщо його мода немає. */
    private static final String[][] GUESTS = {{"twilightforest:naga", "minecraft:elder_guardian"}, {"mowziesmobs:umvuthi", "minecraft:wither"},
            {"twilightforest:lich", "irons_spellbooks:dead_king"}, {"mowziesmobs:frostmaw", "minecraft:warden"}};
    /** Що дати паростку в кожну пору. */
    private static final List<Predicate<ItemStack>> CARE = List.of(s -> s.is(Items.WATER_BUCKET), s -> s.is(Items.BONE_MEAL), s -> s.is(ItemTags.LEAVES), s -> s.is(Items.SNOWBALL));
    /** Секунд росту після кожного догляду. */
    static final int REST = 45;
    /** Секунд росте одна чверть дерева і скільки воно світиться, коли все готове. */
    private static final int RISE = 6, SHINE = 6;
    private static List<String> bosses;

    static List<String> bosses() {
        if (bosses == null) bosses = Arrays.stream(GUESTS).map(g -> exists(g[0]) ? g[0] : g[1]).toList();
        return bosses;
    }

    /** Чи стоїть замість боса якоїсь пори заміна. */
    static boolean replaced(int season) { return bosses().get(season).equals(GUESTS[season][1]); }

    /** Метал — те, що лагодять злитком: залізо, золото, кольчуга, незерит і обладунки з модів. */
    static boolean metal(ServerPlayer p) {
        for (ItemStack s : p.getArmorSlots())
            if (s.getItem() instanceof ArmorItem a && Arrays.stream(a.getMaterial().value().repairIngredient().get().getItems()).anyMatch(i -> i.is(Tags.Items.INGOTS))) return true;
        return false;
    }

    @Override public Component begin(ServerPlayer p, CompoundTag m) { return t("season.go"); }

    private static ListTag kills(CompoundTag m) { return m.getList("kills", Tag.TAG_STRING); }
    private static boolean slain(CompoundTag m, String boss) { return kills(m).contains(StringTag.valueOf(boss)); }

    @Override
    public void died(ServerPlayer p, CompoundTag m, LivingEntity dead, Entity killer) {
        String id = id(dead);
        if (m.getInt("stage") != HUNT || killer != p && dead.getKillCredit() != p || !bosses().contains(id) || slain(m, id)) return;
        if (shared(dead)) { note(p, "feast.shared"); return; }
        ListTag kills = kills(m);
        kills.add(StringTag.valueOf(id));
        m.put("kills", kills);
        if (kills.size() < 4) step(p, "season.seed." + bosses().indexOf(id), kills.size());
        else { m.putInt("stage", SEED); p.getInventory().add(new ItemStack(Rasy.SEED.get())); step(p, "season.all"); }
        sendState(p, false);
    }

    static boolean plant(ServerPlayer p, CompoundTag m, BlockPos at) {
        if (m.getInt("stage") != SEED) return false;
        ServerLevel l = p.serverLevel();
        if (!Mavka.inForest(l, at)) { note(p, "mavka.need_forest"); return false; }
        if (!Grove.free(l, at) || !l.getBlockState(at.below()).is(BlockTags.DIRT)) { note(p, "seed.dirt"); return false; }
        if (Grove.room(l, at, Grove.world()) < .8) { note(p, "season.room"); return false; }
        removeQuestItems(p);
        l.setBlockAndUpdate(at, Rasy.SPROUT.get().defaultBlockState());
        l.playSound(null, at, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1, .8f);
        m.putInt("stage", GROW);
        m.putLong("pos", at.asLong());
        m.putString("dim", l.dimension().location().toString());
        step(p, "season.planted");
        sendState(p, false);
        return true;
    }

    /** Паросток або стовбур, що виріс на його місці. */
    static boolean part(CompoundTag m, BlockPos at) {
        if (m.getInt("stage") != GROW) return false;
        BlockPos d = at.subtract(BlockPos.of(m.getLong("pos")));
        return d.equals(BlockPos.ZERO) || m.getInt("age") > 0 && Math.abs(d.getX()) <= 2 && Math.abs(d.getZ()) <= 2 && d.getY() >= 0 && d.getY() < 5;
    }

    private static void look(ServerPlayer p, CompoundTag m, BlockPos at) {
        int age = m.getInt("age"), grow = m.getInt("grow");
        List<Look> all = new ArrayList<>(List.of(Look.at(Look.VEINS, at).n(age)));
        if (p.serverLevel().getBlockState(at).is(Rasy.SPROUT.get())) all.add(Look.at(Look.SPROUT, at).v(.25, 1));
        if (grow > 0) all.add(Look.at(Look.GROW, at).n(age).v(0, RISE).age((RISE - grow) * 20));
        Look.show(p, all);
    }

    /** Чверть доросла: рухомі блоки стають справжніми. */
    private static void stand(ServerPlayer p, CompoundTag m, ServerLevel l, BlockPos at) {
        int age = m.getInt("age");
        if (age == 1) l.removeBlock(at, false);
        long[] was = m.getLongArray("blocks"), now = Grove.build(l, at, Grove.part(age)).stream().mapToLong(BlockPos::asLong).toArray();
        long[] all = Arrays.copyOf(was, was.length + now.length);
        System.arraycopy(now, 0, all, was.length, now.length);
        m.putLongArray("blocks", all);
        l.sendParticles(ParticleTypes.END_ROD, at.getX() + .5, at.getY() + 14, at.getZ() + .5, 120, 6, 6, 6, .1);
        // кожна пора додає свій інструмент, під кінець грають усі чотири
        var tune = List.of(SoundEvents.NOTE_BLOCK_FLUTE, SoundEvents.NOTE_BLOCK_GUITAR, SoundEvents.NOTE_BLOCK_HARP, SoundEvents.NOTE_BLOCK_BELL);
        float[] pitch = {1, 1.26f, 1.5f, 2};
        for (int i = 0; i < age; i++) l.playSound(null, at, tune.get(i).value(), SoundSource.BLOCKS, 3, pitch[i]);
        if (p.distanceToSqr(at.getCenter()) < 9) p.teleportTo(at.getX() + 4.5, Raid.ground(l, at.getX() + 4, at.getZ()).getY() > at.getY() + 4 ? at.getY() + 1 : at.getY(), at.getZ() + .5);
    }

    private static ServerLevel level(ServerPlayer p, CompoundTag m) { return p.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(m.getString("dim")))); }

    /** ПКМ по паростку: чотири пори, чотири потреби. */
    static void care(ServerPlayer p, CompoundTag m, ItemStack s) {
        if (p.serverLevel() != level(p, m)) return;
        BlockPos at = BlockPos.of(m.getLong("pos"));
        int age = m.getInt("age");
        if (age > 3 || m.getInt("wait") > 0) { note(p, "season.wait"); return; }
        if (!CARE.get(age).test(s)) { note(p, "season.want." + age); return; }
        if (s.is(Items.WATER_BUCKET) && !p.isCreative()) p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        else s.consume(1, p);
        m.putInt("age", age + 1);
        m.putInt("wait", age < 3 ? REST : RISE + SHINE);
        m.putInt("grow", RISE);
        ServerLevel l = p.serverLevel();
        l.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + .5, at.getY() + .6, at.getZ() + .5, 30, .5, .5, .5, 0);
        l.playSound(null, at, SoundEvents.BONE_MEAL_USE, SoundSource.BLOCKS, 1, 1);
        look(p, m, at);
        step(p, "season.cared", age + 1);
    }

    @Override
    public void second(ServerPlayer p, CompoundTag m) {
        if (m.getInt("stage") == SEED && !has(p, Rasy.SEED.get())) p.getInventory().add(new ItemStack(Rasy.SEED.get()));
        if (m.getInt("stage") != GROW) return;
        ServerLevel l = level(p, m);
        BlockPos at = BlockPos.of(m.getLong("pos"));
        if (p.serverLevel() != l || p.distanceToSqr(at.getCenter()) > 64 * 64) return;       // дерево росте, поки Мавка поруч
        look(p, m, at);
        if (m.getInt("wait") == 0) return;
        if (m.getInt("grow") > 0) {
            m.putInt("grow", m.getInt("grow") - 1);
            if (m.getInt("grow") == 0) stand(p, m, l, at);
        }
        m.putInt("wait", m.getInt("wait") - 1);
        if (m.getInt("wait") > 0 || m.getInt("age") < 4) return;
        m.remove("blocks");                                // дерево лишається у світі назавжди
        l.sendParticles(ParticleTypes.END_ROD, at.getX() + .5, at.getY() + 14, at.getZ() + .5, 400, 6, 6, 6, .1);
        l.playSound(null, at, SoundEvents.TOTEM_USE, SoundSource.BLOCKS, 2, .6f);
        complete(p);
    }

    @Override
    public int steps(CompoundTag m) {
        int b = 0;
        for (int i = 0; i < 4; i++) if (slain(m, bosses().get(i))) b |= 1 << i;
        return b;
    }

    @Override
    public void describe(ServerPlayer p, CompoundTag m, Tale t) {
        int stage = m.getInt("stage"), age = m.getInt("age");
        if (stage < GROW) {
            Component next = null;
            for (int i = 0; i < 4; i++) {
                String b = bosses().get(i);
                t.step(t("step.season." + i, name(b)), slain(m, b));
                if (next == null && !slain(m, b)) next = name(b);
                if (!slain(m, b)) t.leads.add(Guide.boss(b));
            }
            t.hint = stage == SEED ? t("hint.season.plant") : t("hint.season.hunt", next == null ? "" : next);
            return;
        }
        for (int i = 0; i < 4; i++) t.step(t("step.season.care." + i), age > i);
        BlockPos at = BlockPos.of(m.getLong("pos"));
        if (p.serverLevel() == level(p, m) && p.distanceToSqr(at.getCenter()) > 100) t.goal(at.getX(), at.getZ());
        if (m.getInt("wait") > 0) { t.time = t("time.sprout"); t.left = m.getInt("wait"); t.hint = t("hint.season.wait"); }
        else t.hint = t("season.want." + Math.min(3, age));
    }

    @Override
    public void clear(ServerPlayer p, CompoundTag m) {
        ServerLevel l = m.contains("dim") ? level(p, m) : null;
        if (l != null && l.getBlockState(BlockPos.of(m.getLong("pos"))).is(Rasy.SPROUT.get())) l.removeBlock(BlockPos.of(m.getLong("pos")), false);
        if (l == null || !m.contains("blocks")) return;
        var tree = Grove.world();
        BlockPos base = BlockPos.of(m.getLong("pos"));
        for (long b : m.getLongArray("blocks")) { var s = tree.get(BlockPos.of(b).subtract(base)); if (s != null && l.getBlockState(BlockPos.of(b)).is(s.getBlock())) l.setBlock(BlockPos.of(b), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2); }
    }
}
