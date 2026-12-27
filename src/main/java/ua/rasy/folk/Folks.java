package ua.rasy.folk;

import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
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

    private static void quest(Entity e, BiConsumer<Run, Stage> f) { if (e instanceof ServerPlayer p) { Run r = Trail.of(p); if (r != null) f.accept(r, r.stage()); } }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post e) {
        if (!e.getEntity().isAlive()) return;
        with(e.getEntity(), (p, k, t) -> k.tick(p, t));
        quest(e.getEntity(), (r, s) -> r.trail.tick(r.p, r));
    }

    @SubscribeEvent
    static void join(PlayerEvent.PlayerLoggedInEvent e) {
        with(e.getEntity(), (p, k, t) -> k.tellAll(p));
        // дари рас, яких у мод більше немає або які змінили назву
        if (e.getEntity() instanceof ServerPlayer p && Kins.of(p) != null) BuiltInRegistries.ATTRIBUTE.holders().forEach(a -> {
            var at = p.getAttribute(a);
            if (at != null) for (var m : List.copyOf(at.getModifiers())) if (m.id().getNamespace().equals(Rasy.ID) && m.id().getPath().startsWith("k/")) at.removeModifier(m.id());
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
        if (e.isCanceled()) return;
        with(e.getEntity(), (p, k, t) -> k.harm(p, t, e));
        if (!e.isCanceled() && by != e.getEntity()) with(by, (p, k, t) -> k.strike(p, t, e.getEntity(), e));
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

    @SubscribeEvent
    static void aim(LivingChangeTargetEvent e) {
        if (e.getNewAboutToBeSetTarget() instanceof ServerPlayer p && e.getEntity().getLastHurtByMob() != p && !Quests.mine(e.getEntity(), p))
            with(p, (q, k, t) -> { if (k.spared(q, t, e.getEntity())) e.setCanceled(true); });
    }

    @SubscribeEvent
    static void fall(LivingFallEvent e) { with(e.getEntity(), (p, k, t) -> k.fell(p, t, e)); }

    @SubscribeEvent
    static void drops(LivingDropsEvent e) {
        if (e.getEntity().getPersistentData().contains(Quests.TRY)) { e.setCanceled(true); return; }      // істоти квестів нічого не лишають
        with(e.getSource().getEntity(), (p, k, t) -> k.drops(p, t, e));
    }

    @SubscribeEvent
    static void ate(LivingEntityUseItemEvent.Finish e) {
        with(e.getEntity(), (p, k, t) -> k.ate(p, t, e.getItem()));
        quest(e.getEntity(), (r, s) -> s.ate(r, e.getItem()));
    }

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
    static void impact(ProjectileImpactEvent e) {
        if (!(e.getProjectile() instanceof Projectile b) || !(e.getRayTraceResult() instanceof BlockHitResult h)) return;
        quest(b.getOwner(), (r, s) -> s.hit(r, h.getBlockPos(), b));
    }

    /** Відповідь на питання квесту: кнопка в чаті виконує /rasa answer. */
    public static void answer(ServerPlayer p, int n) { quest(p, (r, s) -> s.answer(r, n)); }

    private Folks() {}
}
