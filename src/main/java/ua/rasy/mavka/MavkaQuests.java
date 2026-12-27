package ua.rasy.mavka;

import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import ua.rasy.*;

/** П'ять квестів Мавки та події світу, які їм потрібні. Кожен квест живе у своєму {@link Trial}. */
@EventBusSubscriber(modid = Rasy.ID)
public final class MavkaQuests {
    public static final int SEED = 1, WISPS = 2, ESCORT = 3, HEART = 4, SEASONS = 5;
    private static final List<Trial> TRIALS = List.of(new SeedTrial(), new WispTrial(), new EscortTrial(), new HeartTrial(), new SeasonTrial());

    /** Дари духам дерев у порядку загадок rasy.riddle.N: такими їх показує бульбашка. */
    public static final List<Item> GIFTS = List.of(Items.HONEY_BOTTLE, Items.BONE_MEAL, Items.FEATHER, Items.APPLE, Items.SNOWBALL, Items.GLOW_BERRIES, Items.RED_MUSHROOM, Items.WHITE_WOOL, Items.WATER_BUCKET, Items.LILY_PAD, Items.EGG);

    private static Trial trial(int q) { return TRIALS.get(q - 1); }

    /** Стан спроби; усе в ньому стирається разом із нею. */
    public static CompoundTag state(ServerPlayer p) { return Quests.data(p).getCompound("m"); }

    private static boolean on(ServerPlayer p, int q) { return Quests.active(p, Mavka.KIN, q); }

    static boolean ready(ServerPlayer p, int q) { return trial(q).ready(p); }

    static Component begin(ServerPlayer p, CompoundTag d, int q) {
        CompoundTag m = new CompoundTag();
        m.putInt("q", q);
        d.put("m", m);
        return trial(q).begin(p, m);
    }

    static void second(ServerPlayer p, CompoundTag d, int q) { trial(q).second(p, d.getCompound("m")); }
    static int steps(ServerPlayer p, CompoundTag d, int q) { return trial(q).steps(d.getCompound("m")); }
    static void describe(ServerPlayer p, CompoundTag d, int q, Quests.Tale t) { trial(q).describe(p, d.getCompound("m"), t); }
    static void died(ServerPlayer p, CompoundTag d, int q, LivingEntity dead, Entity killer) { trial(q).died(p, d.getCompound("m"), dead, killer); }

    static void clear(ServerPlayer p, CompoundTag d) {
        CompoundTag m = d.getCompound("m");
        if (m.getInt("q") > 0) trial(m.getInt("q")).clear(p, m);
    }

    static List<String> bosses() { return SeasonTrial.bosses(); }

    static List<String> words() {
        List<String> w = new ArrayList<>(List.of("1500", String.valueOf(RasyConfig.ESCORT.get()), "10 хвилин", RasyConfig.SIEGE_MINUTES.get() + " хвилин",
                "3 хвилини", RasyConfig.SPROUT_SECONDS.get() % 60 == 0 ? RasyConfig.SPROUT_SECONDS.get() / 60 + " хвилини" : RasyConfig.SPROUT_SECONDS.get() + " с"));
        String[][] names = {{"Нагу", "Древнього вартового"}, {"Умвуті", "Візера"}, {"Ліча", "Короля-небіжчика"}, {"Фростмо", "Вардена"}};
        for (int i = 0; i < 4; i++) if (SeasonTrial.replaced(i)) w.addAll(List.of(names[i]));
        return w;
    }

    /** ПКМ насіниною по землі. */
    public static boolean plant(ServerPlayer p, BlockPos at) {
        if (on(p, SEED)) return SeedTrial.plant(p, state(p), at);
        if (on(p, SEASONS)) return SeasonTrial.plant(p, state(p), at);
        Quests.removeQuestItems(p);
        return false;
    }

    // ── підопічні ──────────────────────────────────────────────────────────

    @SubscribeEvent
    static void touch(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Entity hit = e.getTarget(), ward = Raid.ward(hit).isEmpty() && hit.getFirstPassenger() != null ? hit.getFirstPassenger() : hit;
        String kind = Raid.ward(ward);
        if (kind.isEmpty()) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getHand() != InteractionHand.MAIN_HAND) return;
        touch(p, ward, p.getMainHandItem());
        p.inventoryMenu.sendAllDataToRemote();       // клієнт міг подумати, що віддав предмет
    }

    /** ПКМ гравця по лисиці, духу чи оленю. */
    public static void touch(ServerPlayer p, Entity ward, ItemStack held) {
        if (!Quests.mine(ward, p)) return;
        switch (Raid.ward(ward)) {
            case "fox" -> { if (on(p, SEED)) SeedTrial.take(p, state(p), ward); }
            case "wisp" -> { if (on(p, WISPS)) WispTrial.talk(p, state(p), ward, held); }
            case "deer" -> { if (on(p, ESCORT)) EscortTrial.feed(p, ward, held); }
            default -> { }
        }
    }

    /** Лисицю бити не можна, духа не вбити, а оленя кривдять лише хижаки. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void shield(LivingIncomingDamageEvent e) {
        String kind = Raid.ward(e.getEntity());
        if (kind.isEmpty() || e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Entity by = e.getSource().getEntity();
        if (kind.equals("deer") && by instanceof Mob) return;
        e.setCanceled(true);
        if (kind.equals("fox") && by instanceof ServerPlayer p && Quests.mine(e.getEntity(), p) && on(p, SEED)) Quests.fail(p, "fox_hurt");
    }

    @SubscribeEvent
    static void noLoot(LivingDropsEvent e) { if (!Raid.ward(e.getEntity()).isEmpty()) e.setCanceled(true); }

    /** Нападникам потрібен не гравець; зляться лише на того, хто їх ударив, а одержимі навіть на нього ні. Блейзи й піроманти б'ють Мавку завжди. */
    @SubscribeEvent
    static void aim(LivingChangeTargetEvent e) {
        LivingEntity m = e.getEntity(), to = e.getNewAboutToBeSetTarget();
        if (to != null && Raid.possessed(m)) { e.setCanceled(true); return; }
        if (to == null || !Raid.raider(m) || to == m.getLastHurtByMob() || !Raid.ward(to).isEmpty() || !(m instanceof net.minecraft.world.entity.monster.Zombie || m instanceof net.minecraft.world.entity.monster.Spider || m instanceof net.minecraft.world.entity.monster.AbstractSkeleton)) return;
        e.setCanceled(true);
    }

    // ── священне дерево ────────────────────────────────────────────────────

    @SubscribeEvent
    static void water(PlayerInteractEvent.RightClickItem e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !e.getItemStack().is(Items.WATER_BUCKET) || !on(p, HEART)) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        HeartTrial.splash(p, state(p));
        p.inventoryMenu.sendAllDataToRemote();
    }

    @SubscribeEvent
    static void click(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        boolean siege = on(p, HEART), care = on(p, SEASONS) && SeasonTrial.part(state(p), e.getPos());
        if (siege && e.getItemStack().is(Items.WATER_BUCKET)) HeartTrial.splash(p, state(p));
        else if (siege && p.level().getBlockState(e.getPos()).is(Rasy.BURNING.get())) HeartTrial.douse(p.serverLevel(), state(p), e.getPos().getCenter(), .5);
        else if (care) { if (e.getHand() == InteractionHand.MAIN_HAND) SeasonTrial.care(p, state(p), e.getItemStack()); }
        else return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        p.inventoryMenu.sendAllDataToRemote();
    }

    /** Палаючу гілку можна й збити рукою. */
    @SubscribeEvent
    static void punch(PlayerInteractEvent.LeftClickBlock e) {
        if (e.getEntity() instanceof ServerPlayer p && on(p, HEART) && p.level().getBlockState(e.getPos()).is(Rasy.BURNING.get()))
            HeartTrial.douse(p.serverLevel(), state(p), e.getPos().getCenter(), .5);
    }

    @SubscribeEvent
    static void guard(BlockEvent.BreakEvent e) {
        if (!(e.getLevel() instanceof ServerLevel l) || l.dimension() != net.minecraft.world.level.Level.OVERWORLD) return;
        for (ServerPlayer p : l.players()) if (on(p, HEART) && HeartTrial.part(state(p), e.getPos())) e.setCanceled(true);
    }

    /** Кулі блейзів з облоги не підпалюють справжній ліс, лише гілки священного дерева. */
    @SubscribeEvent
    static void fireball(ProjectileImpactEvent e) {
        if (!(e.getProjectile() instanceof SmallFireball f) || !(f.getOwner() instanceof Mob m) || !Raid.raider(m) || !(e.getRayTraceResult() instanceof BlockHitResult hit) || !(f.level() instanceof ServerLevel l)) return;
        e.setCanceled(true);
        f.discard();
        for (ServerPlayer p : l.players())
            if (Quests.mine(m, p) && on(p, HEART) && HeartTrial.part(state(p), hit.getBlockPos()) && l.getBlockState(hit.getBlockPos()).is(net.minecraft.tags.BlockTags.LEAVES)) HeartTrial.ignite(l, state(p), hit.getBlockPos());
    }

    // ── боси пір року ──────────────────────────────────────────────────────

    /** Ліс не дає битися в металі: такий удар просто не шкодить. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void noMetal(LivingIncomingDamageEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || !on(p, SEASONS) || !bosses().contains(Quests.id(e.getEntity())) || !SeasonTrial.metal(p)) return;
        e.setCanceled(true);
        p.displayClientMessage(Rasy.t("season.metal").withStyle(ChatFormatting.RED), true);
    }

    private MavkaQuests() {}
}
