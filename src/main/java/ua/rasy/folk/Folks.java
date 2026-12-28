package ua.rasy.folk;

import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import ua.rasy.*;

/** Події світу для рас-{@link Folk} і сходинок їхніх квестів. */
@EventBusSubscriber(modid = Rasy.ID)
public final class Folks {
    /** Закляття, яким завдано удару, або порожньо. */
    public static String spell(DamageSource s) { return s instanceof SpellDamageSource m && m.spell() != null ? m.spell().getSpellId() : ""; }

    /** Закляття, яке гравець саме тримає. */
    public static String casting(ServerPlayer p) { MagicData m = MagicData.getPlayerMagicData(p); return m.isCasting() ? m.getCastingSpellId() : ""; }

    private interface Act { void a(ServerPlayer p, Folk k, int tier); }

    private static void with(Entity e, Act f) { if (e instanceof ServerPlayer p && Kins.of(p) instanceof Folk k) f.a(p, k, k.tier(p)); }

    /** У квесті перезарядка цього закляття коротша: лишаємо щонайбільше ticks. */
    public static void hurry(ServerPlayer p, String spell, int ticks) {
        var m = io.redspace.ironsspellbooks.api.magic.MagicData.getPlayerMagicData(p);
        if (m.isCasting()) return;                       // пакет із перезарядками обриває каст на клієнті
        var c = m.getPlayerCooldowns();
        var had = c.getSpellCooldowns().get(spell);
        if (had == null || had.getCooldownRemaining() <= ticks) return;
        c.addCooldown(spell, ticks, ticks);
        c.syncToPlayer(p);
    }

    private static void quest(Entity e, BiConsumer<Run, Stage> f) { if (e instanceof ServerPlayer p) { Run r = Trail.of(p); if (r != null && !Trail.asleep(r)) f.accept(r, r.stage()); } }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post e) {
        if (!e.getEntity().isAlive()) return;
        with(e.getEntity(), (p, k, t) -> { k.tick(p, t); Folk.due(p); if (p.tickCount % 20 == 0) Folk.glow(p); });
        if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 0 && !inTrial(p)) Planet.heavy(p);
        if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 0 && inTrial(p) && Trail.of(p) == null && !ua.rasy.upyr.Crypt.holds(p) && !p.isCreative() && !p.isSpectator()) {
            ServerLevel l = p.server.overworld();                 // квест зник, а гравець лишився в його світі
            BlockPos at = Site.top(l, l.getSharedSpawnPos().getX(), l.getSharedSpawnPos().getZ());
            p.teleportTo(l, at.getX() + .5, at.getY(), at.getZ() + .5, p.getYRot(), 0);
            p.resetFallDistance();
        }
        quest(e.getEntity(), (r, s) -> r.trail.tick(r.p, r));
    }

    /** Прикликані вовки не переживають перезапуску світу. */
    @SubscribeEvent
    static void stale(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e) { if (e.loadedFromDisk() && e.getEntity().getPersistentData().contains("rasy_until")) e.setCanceled(true); }

    @SubscribeEvent
    static void leave(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) Folk.forget(p); }

    @SubscribeEvent
    static void join(PlayerEvent.PlayerLoggedInEvent e) {
        with(e.getEntity(), (p, k, t) -> k.tellAll(p));
        // дари рас, яких у мод більше немає або які змінили назву
        if (e.getEntity() instanceof ServerPlayer p && Kins.of(p) != null) BuiltInRegistries.ATTRIBUTE.holders().forEach(a -> {
            var at = p.getAttribute(a);
            if (at != null) for (var m : List.copyOf(at.getModifiers())) if (m.id().getNamespace().equals(Rasy.ID) && m.id().getPath().startsWith("k/") && !(Kins.of(p) instanceof Folk k && k.owns(m.id().getPath()))) at.removeModifier(m.id());
        });
    }

    // ── бій ────────────────────────────────────────────────────────────────

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void incoming(LivingIncomingDamageEvent e) {
        Entity by = e.getSource().getEntity();
        quest(by, (r, s) -> {
            if (e.getEntity() == r.p || !s.target(r, e.getEntity())) return;
            for (Rule u : s.rules) if (!u.keep().test(r.p) || !u.blow().test(r.p, e.getSource())) {
                e.setCanceled(true);
                r.bar(Rasy.t("rule." + u.key()).withStyle(ChatFormatting.RED));
                return;
            }
        });
        quest(e.getEntity(), (r, s) -> { if ((s instanceof Ride || s instanceof Sail) && (e.getSource().is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) || e.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FALL))) e.setCanceled(true); });
        if (e.isCanceled()) return;
        with(e.getEntity(), (p, k, t) -> k.harm(p, t, e));
        if (!e.isCanceled() && by != e.getEntity()) with(by, (p, k, t) -> { Folk.release(p, e.getEntity(), e); k.strike(p, t, e.getEntity(), e); });
        var loose = e.getEntity().getEffect(Rasy.LOOSE);
        if (loose != null) e.setAmount(e.getAmount() * (1.05f + .05f * loose.getAmplifier()));      // розхитана броня пускає трохи більше, навіть якщо броні нема
    }

    @SubscribeEvent
    static void damaged(LivingDamageEvent.Post e) {
        if (e.getNewDamage() <= 0) return;
        Entity by = e.getSource().getEntity();
        if (by != e.getEntity()) {
            with(by, (p, k, t) -> k.struck(p, t, e.getEntity(), e));
            quest(by, (r, s) -> s.dealt(r, e.getEntity(), e.getSource(), e.getNewDamage()));
        }
        quest(e.getEntity(), (r, s) -> s.hurt(r, e.getSource(), e.getNewDamage()));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void death(LivingDeathEvent e) { with(e.getEntity(), (p, k, t) -> { if (k.survive(p, t, e)) e.setCanceled(true); }); }

    // ── речі у світі квесту: загинувши там, гравець їх не губить ───────────

    private static boolean inTrial(ServerPlayer p) { return p.level().dimension().location().getNamespace().equals(Rasy.ID); }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void keep(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !inTrial(p)) return;
        CompoundTag k = new CompoundTag();
        k.put("inv", p.getInventory().save(new ListTag()));
        k.putInt("xp", p.experienceLevel);
        Quests.data(p).put("kept", k);
        p.getInventory().clearContent();
        p.setExperienceLevels(0);
        p.setExperiencePoints(0);
    }

    @SubscribeEvent
    static void giveBack(PlayerEvent.PlayerRespawnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !Quests.data(p).contains("kept")) return;
        CompoundTag k = Quests.data(p).getCompound("kept");
        p.getInventory().load(k.getList("inv", Tag.TAG_COMPOUND));
        p.setExperienceLevels(k.getInt("xp"));
        Quests.data(p).remove("kept");
        if (Trail.of(p) == null) Quests.removeQuestItems(p);
    }

    @SubscribeEvent
    static void aim(LivingChangeTargetEvent e) {
        if (e.getNewAboutToBeSetTarget() != null && e.getEntity().getPersistentData().getBoolean(Run.BOUND)) { e.setCanceled(true); return; }
        if (e.getNewAboutToBeSetTarget() != null && Folk.blinded(e.getEntity())) { e.setCanceled(true); return; }
        if (e.getNewAboutToBeSetTarget() instanceof ServerPlayer p && e.getEntity().getLastHurtByMob() != p && !Quests.mine(e.getEntity(), p))
            with(p, (q, k, t) -> { if (k.spared(q, t, e.getEntity())) e.setCanceled(true); });
    }

    @SubscribeEvent
    static void fall(LivingFallEvent e) { with(e.getEntity(), (p, k, t) -> k.fell(p, t, e)); }

    @SubscribeEvent
    static void drops(LivingDropsEvent e) {
        if (e.getEntity() instanceof ServerPlayer) e.getDrops().removeIf(i -> Rasy.QUEST_ITEMS.stream().anyMatch(i.getItem()::is));      // реліквію після смерті дають знову
        if (e.getEntity().getPersistentData().contains(Quests.TRY)) { e.setCanceled(true); return; }      // істоти квестів нічого не лишають
        with(e.getSource().getEntity(), (p, k, t) -> k.drops(p, t, e));
    }

    @SubscribeEvent
    static void ate(LivingEntityUseItemEvent.Finish e) {
        with(e.getEntity(), (p, k, t) -> k.ate(p, t, e.getItem()));
        quest(e.getEntity(), (r, s) -> s.ate(r, e.getItem()));
    }

    @SubscribeEvent
    static void use(LivingEntityUseItemEvent.Start e) { with(e.getEntity(), (p, k, t) -> { if (!k.uses(p, t, e.getItem())) { e.setCanceled(true); p.inventoryMenu.sendAllDataToRemote(); } }); }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void heal(LivingHealEvent e) { quest(e.getEntity(), (r, s) -> { if (!s.heals(r)) e.setCanceled(true); }); }

    // ── блоки й руки ───────────────────────────────────────────────────────

    @SubscribeEvent
    static void guard(BlockEvent.BreakEvent e) {
        if (!(e.getLevel() instanceof ServerLevel l)) return;
        for (ServerPlayer p : l.players()) {
            Run r = Trail.of(p);
            if (r == null || !r.placed(e.getPos())) continue;
            e.setCanceled(p != e.getPlayer() || !r.stage().broke(r, e.getPos()));
            return;
        }
        with(e.getPlayer(), (p, k, t) -> k.broke(p, t, e.getPos(), e.getState()));
    }

    @SubscribeEvent
    static void punch(PlayerInteractEvent.LeftClickBlock e) {
        if (e.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START) with(e.getEntity(), (p, k, t) -> { if (k.punch(p, t, e.getPos(), p.level().getBlockState(e.getPos()))) e.setCanceled(true); });
    }

    @SubscribeEvent
    static void click(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Run r = Trail.of(p);
        boolean own = r != null && r.placed(e.getPos()), done = false;
        if (r != null && e.getHand() == InteractionHand.MAIN_HAND) done = r.stage().click(r, e.getPos(), e.getItemStack());
        if (!done && !own && e.getHand() == InteractionHand.MAIN_HAND && Kins.of(p) instanceof Folk k) done = k.item(p, k.tier(p), e.getItemStack());
        if (!done) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        p.inventoryMenu.sendAllDataToRemote();
    }

    @SubscribeEvent
    static void item(PlayerInteractEvent.RightClickItem e) {
        with(e.getEntity(), (p, k, t) -> {
            if (!k.item(p, t, e.getItemStack())) return;
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
            p.inventoryMenu.sendAllDataToRemote();
        });
    }

    @SubscribeEvent
    static void touch(PlayerInteractEvent.EntityInteract e) {
        quest(e.getEntity(), (r, s) -> {
            boolean main = e.getHand() == InteractionHand.MAIN_HAND;
            if (!Quests.mine(e.getTarget(), r.p) || main && !s.touch(r, e.getTarget(), e.getItemStack())) return;
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
            r.p.inventoryMenu.sendAllDataToRemote();
        });
    }

    // ── чари ───────────────────────────────────────────────────────────────

    /** Останнє закляття гравця: потрібне снарядам, що летять кілька секунд. */
    private static final Map<UUID, String> LAST = new HashMap<>();

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void cast(SpellPreCastEvent e) {
        LAST.put(e.getEntity().getUUID(), e.getSpellId());
        quest(e.getEntity(), (r, s) -> s.cast(r, e.getSpellId()));
    }

    static String last(ServerPlayer p) { return LAST.getOrDefault(p.getUUID(), ""); }

    @SubscribeEvent
    static void knocked(LivingKnockBackEvent e) { with(e.getEntity(), (p, k, t) -> k.knocked(p, t, e)); }

    /** Гравець поставив блок. */
    @SubscribeEvent
    static void placed(BlockEvent.EntityPlaceEvent e) { quest(e.getEntity(), (r, s) -> s.cast(r, "PLACED")); }

    /** У когось влучила блискавка, яку прикликав гравець. */
    @SubscribeEvent
    static void bolt(net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent e) { quest(e.getLightning().getCause(), (r, s) -> { if (e.getEntity() != r.p) s.cast(r, "BOLT"); }); }

    @SubscribeEvent
    static void crafted(PlayerEvent.ItemCraftedEvent e) { with(e.getEntity(), (p, k, t) -> k.made(p, t, e.getCrafting())); }

    /** Природна поява ворогів: раса може тримати свій дім чистим. */
    @SubscribeEvent
    static void born(net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent e) {
        if (e.getSpawnType() != MobSpawnType.NATURAL || !(e.getEntity() instanceof net.minecraft.world.entity.monster.Enemy) || !(e.getLevel() instanceof net.minecraft.world.level.ServerLevelAccessor a)) return;
        for (ServerPlayer p : a.getLevel().getServer().getPlayerList().getPlayers()) with(p, (q, k, t) -> { if (!e.isSpawnCancelled() && !k.spawns(q, t, new net.minecraft.world.phys.Vec3(e.getX(), e.getY(), e.getZ()))) { e.setSpawnCancelled(true); e.setCanceled(true); } });
    }

    @SubscribeEvent
    static void impact(ProjectileImpactEvent e) {
        if (e.getProjectile() instanceof Projectile b) with(b.getOwner(), (p, k, t) -> k.landed(p, t, b, e.getRayTraceResult().getLocation()));
        if (!(e.getProjectile() instanceof Projectile b) || !(e.getRayTraceResult() instanceof BlockHitResult h)) return;
        quest(b.getOwner(), (r, s) -> s.hit(r, h.getBlockPos(), b));
    }

    /** Відповідь на питання квесту: кнопка в чаті виконує /rasa answer. */
    public static void answer(ServerPlayer p, int n) { quest(p, (r, s) -> s.answer(r, n)); }

    private Folks() {}
}
