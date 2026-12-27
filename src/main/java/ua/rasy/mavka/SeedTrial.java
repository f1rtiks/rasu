package ua.rasy.mavka;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import ua.rasy.*;

import static ua.rasy.Quests.*;
import static ua.rasy.Rasy.t;

/** I. Украдена насінина: спіймати лисицю Корінням, посадити насінину й уберегти паросток. */
final class SeedTrial implements Trial {
    private static final int FOX = 0, SEED = 1, SPROUT = 2;
    /** Як часто замість прощання виростає ціле дерево, і скільки секунд воно росте. */
    private static final double GIFT = .1;
    private static final int RISE = 5;
    /** Секунд між хвилями, найбільше нечисті водночас, шкода паростку за секунду від кожного. */
    private static final int WAVE = 10, CROWD = 10, TRAMPLE = 2;
    /** Хто приходить: перші двоє одразу, скелети з другої третини, хаски в залізі з останньої. */
    private static final List<EntityType<? extends Mob>> FOES = List.of(EntityType.ZOMBIE, EntityType.SPIDER, EntityType.SKELETON, EntityType.HUSK);
    private static final String ROOT = "irons_spellbooks:root";

    @Override
    public boolean ready(ServerPlayer p) {
        if (p.level().dimension() != Level.OVERWORLD) { note(p, "overworld_only"); return false; }
        if (p.level().getDifficulty() == Difficulty.PEACEFUL) { note(p, "mavka.peaceful"); return false; }
        return true;
    }

    @Override
    public Component begin(ServerPlayer p, CompoundTag m) {
        Fox f = Raid.ward(p, EntityType.FOX, Raid.spot(p.serverLevel(), p.blockPosition(), 18, 30, p.getRandom()), "fox");
        if (f == null) return null;
        f.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Rasy.SEED.get()));
        f.setDropChance(EquipmentSlot.MAINHAND, 0);
        m.putUUID("fox", f.getUUID());
        return t("seed.go");
    }

    private static Fox fox(ServerPlayer p, CompoundTag m) { return m.hasUUID("fox") && p.serverLevel().getEntity(m.getUUID("fox")) instanceof Fox f ? f : null; }

    private static boolean rooted(Entity f) { return f.getVehicle() != null && id(f.getVehicle()).equals(ROOT); }

    /** ПКМ по лисиці або по корінню, що її тримає. */
    static void take(ServerPlayer p, CompoundTag m, Entity hit) {
        Fox f = fox(p, m);
        if (m.getInt("stage") != FOX || f == null || hit != f && hit != f.getVehicle()) return;
        if (!rooted(f)) { note(p, "seed.root_first"); return; }
        ItemStack s = new ItemStack(Rasy.SEED.get());
        if (!p.getInventory().add(s)) { note(p, "seed.no_space"); return; }
        f.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        f.removeEffect(net.minecraft.world.effect.MobEffects.GLOWING);
        m.putInt("stage", SEED);
        p.serverLevel().playSound(null, f.blockPosition(), SoundEvents.FOX_SCREECH, SoundSource.NEUTRAL, 1, 1.2f);
        step(p, "seed.got");
        sendState(p, false);
    }

    static boolean plant(ServerPlayer p, CompoundTag m, BlockPos at) {
        if (m.getInt("stage") != SEED) return false;
        ServerLevel l = p.serverLevel();
        if (!Grove.free(l, at) || !l.getBlockState(at.below()).is(BlockTags.DIRT) || l.dimension() != Level.OVERWORLD) { note(p, "seed.dirt"); return false; }
        removeQuestItems(p);
        l.setBlockAndUpdate(at, Rasy.SPROUT.get().defaultBlockState());
        l.playSound(null, at, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1, 1);
        m.putInt("stage", SPROUT);
        m.putLong("pos", at.asLong());
        m.putInt("hp", 100);
        look(p, m, List.of());
        step(p, "seed.guard");
        sendState(p, false);
        return true;
    }

    @Override
    public void second(ServerPlayer p, CompoundTag m) {
        switch (m.getInt("stage")) {
            case FOX -> {
                Fox f = fox(p, m);
                int lost = f == null || f.distanceTo(p) > 80 ? m.getInt("lost") + 1 : 0;
                m.putInt("lost", lost);
                if (lost > 30) fail(p, "fox_lost");
            }
            case SEED -> { if (!has(p, Rasy.SEED.get())) p.getInventory().add(new ItemStack(Rasy.SEED.get())); }
            default -> guard(p, m);
        }
    }

    /** Паросток і вогники в очах тих, хто по нього йде. */
    private static void look(ServerPlayer p, CompoundTag m, List<Mob> foes) {
        List<Look> all = new java.util.ArrayList<>(List.of(Look.at(Look.SPROUT, BlockPos.of(m.getLong("pos"))).v(m.getInt("t") / (double) RasyConfig.SPROUT_SECONDS.get(), m.getInt("hp") / 100.0)));
        for (Mob f : foes) all.add(Look.on(Look.EYES, f));
        Look.show(p, all);
    }

    /** Скільки пелюсток лишилося: по одній на третину здоров'я. */
    private static int petals(int hp) { return hp > 67 ? 3 : hp > 34 ? 2 : 1; }

    private static void guard(ServerPlayer p, CompoundTag m) {
        ServerLevel l = p.serverLevel();
        BlockPos at = BlockPos.of(m.getLong("pos"));
        if (m.getInt("rise") > 0) { rise(p, m, l, at); return; }
        boolean away = l.dimension() != Level.OVERWORLD || p.distanceToSqr(at.getCenter()) > 48 * 48;
        m.putInt("lost", away ? m.getInt("lost") + 1 : 0);
        if (m.getInt("lost") > 20) { fail(p, "left"); return; }
        if (away) return;
        int time = m.getInt("t") + 1, all = RasyConfig.SPROUT_SECONDS.get(), hp = m.getInt("hp");
        m.putInt("t", time);
        var state = Rasy.SPROUT.get().defaultBlockState().setValue(SproutBlock.AGE, Math.min(3, time * 4 / all));
        if (l.getBlockState(at) != state) l.setBlockAndUpdate(at, state);
        var raiders = Raid.near(p, at, 40);
        for (Mob z : raiders) {
            if (z.distanceToSqr(at.getCenter()) < 3.2) {
                hp -= TRAMPLE;
                z.swing(InteractionHand.MAIN_HAND);
                l.sendParticles(ParticleTypes.CRIT, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 6, .3, .3, .3, .1);
                l.playSound(null, at, SoundEvents.ALLAY_HURT, SoundSource.BLOCKS, .8f, 1.7f);
            } else z.getNavigation().moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 1);
        }
        if (petals(hp) < petals(m.getInt("hp"))) { Look.show(p, Look.at(Look.PETAL, at)); l.playSound(null, at, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 1, .6f); }
        m.putInt("hp", hp);
        look(p, m, raiders);
        if (time * 4 / all > (time - 1) * 4 / all) l.playSound(null, at, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.5f, .8f + .2f * (time * 4 / all));
        if (hp <= 0) { fail(p, "sprout"); return; }
        if (time >= all) {
            l.removeBlock(at, false);
            Look.show(p, Look.at(Look.SCATTER, at));
            for (float f : new float[]{1, 1.26f, 1.5f}) l.playSound(null, at, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 1.5f, f);
            raiders.forEach(e -> Quests.vanish(p, e));
            if (p.getRandom().nextDouble() < GIFT && Grove.room(l, at, Grove.part(Grove.BLOSSOM)) > .85) { m.putInt("rise", RISE); step(p, "seed.tree"); } else complete(p);
            return;
        }
        if (time % WAVE == 5) wave(p, at, time * 3 / all, raiders.size());
    }

    /** Рідкісний подарунок: паросток не прощається, а сам виростає рожевим деревом, яке лишається у світі. */
    private static void rise(ServerPlayer p, CompoundTag m, ServerLevel l, BlockPos at) {
        int left = m.getInt("rise") - 1;
        Look.show(p, Look.at(Look.GROW, at).n(Grove.BLOSSOM).v(0, RISE).age((RISE - left - 1) * 20));
        l.playSound(null, at, SoundEvents.CHERRY_WOOD_PLACE, SoundSource.BLOCKS, 2, .6f + .1f * (RISE - left));
        if (left > 0) { m.putInt("rise", left); return; }
        Grove.build(l, at, Grove.part(Grove.BLOSSOM));
        Look.show(p, Look.at(Look.BLOOM, at.above(7)));
        l.playSound(null, at, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 2, .8f);
        complete(p);
    }

    /** Хвиля нечисті; part — третина облоги 0..2: спершу по двоє, далі по троє, а наприкінці приходять і міцні. */
    private static void wave(ServerPlayer p, BlockPos at, int part, int alive) {
        List<EntityType<? extends Mob>> kinds = FOES.subList(0, 2 + part);
        for (int i = 0; i < (part == 0 ? 2 : 3) && alive + i < CROWD; i++) {
            Mob e = Raid.possessed(p, kinds.get(p.getRandom().nextInt(kinds.size())), at);
            if (e == null) continue;
            if (e.getType() == EntityType.HUSK) e.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            else if (e.getType() != EntityType.SPIDER) e.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));      // щоб не згорів удень
            if (e.getType() == EntityType.SKELETON) e.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
        }
    }

    @Override public int steps(CompoundTag m) { return new int[]{0, 1, 3}[m.getInt("stage")]; }

    @Override
    public void describe(ServerPlayer p, CompoundTag m, Tale t) {
        int stage = m.getInt("stage"), all = RasyConfig.SPROUT_SECONDS.get();
        t.step(t("step.seed.fox"), stage > FOX);
        t.step(t("step.seed.plant"), stage > SEED);
        t.health(t("step.seed.sprout"), stage < SPROUT ? 100 : m.getInt("hp"));
        if (stage == FOX) { Fox f = fox(p, m); if (f != null && f.distanceTo(p) > 10) t.goal(f.getX(), f.getZ()); t.hint = t(f != null && rooted(f) ? "hint.seed.take" : "hint.seed.fox"); }
        else if (stage == SEED) t.hint = t("hint.seed.plant");
        else {
            t.time = t("time.sprout");
            t.left = Math.max(0, all - m.getInt("t"));
            t.hint = t("hint.seed.guard");
            BlockPos at = BlockPos.of(m.getLong("pos"));
            if (p.distanceToSqr(at.getCenter()) > 100) t.goal(at.getX(), at.getZ());
        }
    }

    @Override
    public void clear(ServerPlayer p, CompoundTag m) {
        ServerLevel l = p.server.overworld();
        if (m.getInt("stage") == SPROUT && l.getBlockState(BlockPos.of(m.getLong("pos"))).is(Rasy.SPROUT.get())) l.removeBlock(BlockPos.of(m.getLong("pos")), false);
    }
}
