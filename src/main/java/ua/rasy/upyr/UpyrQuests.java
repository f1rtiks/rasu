package ua.rasy.upyr;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import ua.rasy.*;

import static ua.rasy.Quests.*;
import static ua.rasy.Rasy.t;

/** П'ять випробувань Упиря; спільне робить {@link Quests}. */
@EventBusSubscriber(modid = Rasy.ID)
public final class UpyrQuests {
    public static final int FIRST = 1, GUEST = 2, DUEL = 3, ROAD = 4, FEAST = 5;
    private static final String KING = "irons_spellbooks:dead_king";
    private static final String RAY = "irons_spellbooks:ray_of_siphoning";
    private static final String DIRTY = "rasy_dirty";
    static final List<String> ATTEMPT = java.util.stream.Stream.concat(Crypt.KEYS.stream(), java.util.stream.Stream.of("running", "bites", "boss", "bossSeen", "tx", "tz", "ambush",
            "px", "pz", "len", "lost", "kills", "end", "begin", "placed", "ray", "prey", "night", "sun", "gaze", "bitten", "scene", "vil", "own", "folk", "at", "face", "knock")).distinct().toList();
    /** Кого треба висушити Променем за одну ніч. */
    private static final int PREY = 3;
    /** Скількох жителів одного села треба вкусити за ніч, скільки їх там має бути і як далеко село ще те саме. */
    public static final int GUESTS = 5;
    private static final int FOLK = 9, VILLAGE = 80;
    /** Пошук місця під власний хутір, коли села поблизу нема. */
    private static final Map<UUID, java.util.concurrent.CompletableFuture<BlockPos>> LAND = new HashMap<>();

    private static boolean active(ServerPlayer p, int quest) { return Quests.active(p, Upyr.KIN, quest); }

    private static void sound(ServerPlayer p, SoundEvent s, float pitch) {
        p.playNotifySound(s, SoundSource.PLAYERS, 1, pitch);
    }

    /** Біти виконаних кроків поточного квесту. */
    static int steps(CompoundTag d, int q) {
        return switch (q) {
            case FIRST -> (d.getBoolean("ray") ? 1 : 0) | (d.getBoolean("sun") ? 2 : 0);
            case ROAD -> d.getBoolean("placed") ? d.getBoolean("door") ? 7 : 3 : 0;
            case FEAST -> {
                int m = 0;
                ListTag kills = d.getList("kills", Tag.TAG_STRING);
                for (int i = 0; i < 3; i++) if (kills.contains(StringTag.valueOf(menu().get(i)))) m |= 1 << i;
                yield m;
            }
            default -> 0;
        };
    }

    static boolean ready(ServerPlayer p, int q) {
        if (q != FIRST && q != DUEL && p.level().dimension() != Level.OVERWORLD) { note(p, "overworld_only"); return false; }
        if (q == ROAD && Upyr.inSun(p)) { note(p, "road.start_sun"); return false; }
        return true;
    }

    static Component begin(ServerPlayer p, CompoundTag d, int q) {
        if (q == ROAD && !startRoad(p, d)) return null;
        return switch (q) {
            case FIRST -> t("first.go");
            case DUEL -> t("duel.find");
            case ROAD -> t("road.seek");
            default -> t("wait_dusk");
        };
    }

    static void second(ServerPlayer p, CompoundTag d, int q) {
        switch (q) {
            case FIRST -> firstSecond(p, d);
            case GUEST -> guestSecond(p, d);
            case DUEL -> duelSecond(p, d);
            case ROAD -> roadSecond(p, d);
            case FEAST -> feastSecond(p, d);
        }
    }

    // ── оверлей квесту ─────────────────────────────────────────────────────

    static void describe(ServerPlayer p, CompoundTag d, int q, Quests.Tale tale) {
        List<RasyNet.Step> steps = tale.steps;
        Component time = Component.empty(), hint;
        int left = -1, x = 0, z = 0;
        boolean goal = false;
        ServerLevel ow = p.server.overworld();
        long clock = ow.getDayTime() % 24000;
        switch (q) {
            case FIRST -> {
                boolean ray = d.getBoolean("ray"), sun = d.getBoolean("sun");
                steps.add(new RasyNet.Step(t("step.first.ray"), ray ? PREY : Integer.bitCount(d.getInt("prey")), PREY, false)); steps.add(done("first.sun", sun));
                if (!ray && night(p.level())) for (int i = 0; i < PREY; i++) if ((d.getInt("prey") & 1 << i) == 0) {
                    int k = i;
                    tale.leads.add(Guide.mob("prey" + i, t("first.prey." + i), e -> e instanceof LivingEntity m && kind(m) == k && !m.getPersistentData().getBoolean(DIRTY)));
                }
                hint = ray ? t("hint.first.sun") : t("hint.first.ray", prey(d));
            }
            case GUEST -> {
                boolean run = d.getBoolean("running");
                steps.add(new RasyNet.Step(t("step.guest"), d.getList("bites", Tag.TAG_LONG).size(), GUESTS, false));
                time = t(run ? "time.dawn" : "time.dusk");
                left = (int) (run ? DAWN - clock : Math.floorMod(DUSK - clock, 24000L)) / 20;
                hint = t(run ? "hint.guest" : "hint.dusk");
                if (d.contains("vil") && p.level().dimension() == Level.OVERWORLD) {
                    BlockPos v = BlockPos.of(d.getLong("vil"));
                    x = v.getX(); z = v.getZ();
                    goal = Math.hypot(x - p.getX(), z - p.getZ()) > 32;
                } else hint = t(p.level().dimension() == Level.OVERWORLD ? "hint.seeking" : "hint.guest.home");
            }
            case DUEL -> {
                boolean found = d.hasUUID("boss");
                steps.add(new RasyNet.Step(name(KING), found ? hurt(duelBoss(p)) : 0, 100, true));
                if (!found) tale.leads.add(Guide.boss(KING));
                hint = t(found ? "hint.duel" : "hint.duel.find");
            }
            case ROAD -> {
                boolean placed = d.getBoolean("placed");
                int len = Math.max(1, d.getInt("len"));
                Vec3 at = Upyr.pos(p);
                if (!d.contains("tx")) { hint = t("hint.seeking"); steps.add(new RasyNet.Step(t("step.road.carry"), 0, RasyConfig.ROAD.get(), false)); break; }
                x = d.getInt("tx"); z = d.getInt("tz");
                double far = Math.hypot(x - at.x, z - at.z);
                boolean near = far <= 24;
                goal = !placed;
                steps.add(new RasyNet.Step(t("step.road.carry"), placed || near ? len : (int) Math.max(0, Math.min(len - 1, len - far)), len, false));
                steps.add(done("road.place", placed));
                int in = d.getInt("crypt");
                steps.add(new RasyNet.Step(t("step.road.bowls"), d.getInt("bowls"), 3, false));
                steps.add(new RasyNet.Step(t("step.road.fight"), in == Crypt.REST ? 100 : placed ? hurt(duelBoss(p)) : 0, 100, true));
                hint = t(placed ? in == 0 ? "hint.road.seal" : in == Crypt.OPEN ? "hint.road.down" : in == Crypt.REST ? "hint.road.rest" : !d.getBoolean("door") ? "hint.road.bowls" : !d.getBoolean("fight") ? "hint.road.hall" : d.getInt("phase") == 2 ? "hint.road.beast" : "hint.road.fight" : !near ? "hint.road.carry" : night(p.level()) ? "hint.road.place" : "hint.road.night");
            }
            default -> {
                ListTag kills = d.getList("kills", Tag.TAG_STRING);
                boolean run = d.contains("end");
                Component next = null;
                for (String b : menu()) {
                    boolean eaten = kills.contains(StringTag.valueOf(b));
                    steps.add(new RasyNet.Step(name(b), eaten ? 1 : 0, 1, false));
                    if (!eaten && next == null) next = name(b);
                    if (!eaten) tale.leads.add(Guide.boss(b));
                }
                time = t(run ? "time.feast" : "time.dusk");
                left = (int) (run ? Math.max(0, d.getLong("end") - ow.getDayTime()) : Math.floorMod(DUSK - clock, 24000L)) / 20;
                hint = run ? t("hint.feast", next == null ? "" : next) : t("hint.dusk");
            }
        }
        tale.time = time; tale.left = left; tale.hint = hint;
        if (goal) tale.goal(x, z);
    }

    private static RasyNet.Step done(String key, boolean done) { return new RasyNet.Step(t("step." + key), done ? 1 : 0, 1, false); }

    /** Чи ще діє хвилина захисту новачка; рахує лише секунди на сонці. */
    static boolean sunGrace(ServerPlayer p) {
        int left = data(p).getInt("grace");
        if (left <= 0) return false;
        data(p).putInt("grace", left - 1);
        Say.line(p, t("grace", left).withStyle(ChatFormatting.GOLD));
        return true;
    }

    // ── I. Перша кров ──────────────────────────────────────────────────────

    private static void firstStep(ServerPlayer p, String what) {
        CompoundTag d = data(p);
        d.putBoolean(what, true);
        if (d.getBoolean("sun")) complete(p);
        else step(p, "first." + what);
    }

    /** Під дахом, дивлячись просто на сонце, що сходить, треба протриматися три секунди. */
    private static void firstSecond(ServerPlayer p, CompoundTag d) {
        long night = nightOf(p);
        if (!d.getBoolean("ray") && d.getInt("prey") != 0 && d.getLong("night") != night) {      // ніч минула: здобич остигла
            d.remove("prey");
            step(p, "first.cold");
        }
        if (!d.getBoolean("ray") || d.getBoolean("sun")) return;
        boolean sees = seesDawn(p);
        int n = Math.max(0, d.getInt("gaze") + (sees ? 1 : -1));         // відвів погляд — шкала повільно спадає
        d.putInt("gaze", n);
        if (n > 0) Look.show(p, Look.on(Look.GAZE, p).v(n / 3.0, 0));
        if (!sees) return;
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, .35f, .5f + .35f * n);
        if (n >= 3) {
            Look.show(p, Look.on(Look.SEAL, p));
            p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.5f, .5f);
            firstStep(p, "sun");
        }
        else Say.line(p, t("first.gaze").withStyle(ChatFormatting.GOLD));
    }

    /** Номер ночі: змінюється опівдні. */
    private static long nightOf(ServerPlayer p) { return (p.server.overworld().getDayTime() + 18000) / 24000; }

    /** Кого ще бракує, через кому. */
    private static Component prey(CompoundTag d) {
        MutableComponent c = Component.empty();
        for (int i = 0; i < PREY; i++) if ((d.getInt("prey") & 1 << i) == 0) c.append(c.getSiblings().isEmpty() ? "" : ", ").append(t("first.prey." + i));
        return c;
    }

    private static int kind(LivingEntity e) { return e instanceof Zombie ? 0 : e instanceof AbstractSkeleton ? 1 : e instanceof Spider ? 2 : -1; }

    private static void dried(ServerPlayer p, CompoundTag d, LivingEntity dead) {
        int k = kind(dead);
        if (k < 0 || !night(p.server.overworld()) || (d.getInt("prey") & 1 << k) != 0) return;
        d.putLong("night", nightOf(p));
        d.putInt("prey", d.getInt("prey") | 1 << k);
        if (Integer.bitCount(d.getInt("prey")) == PREY) firstStep(p, "ray"); else step(p, "first.dried", prey(d));
    }

    public static boolean seesDawn(ServerPlayer p) {
        Level l = p.level();
        long time = l.getDayTime() % 24000;
        if (l.dimension() != Level.OVERWORLD || l.isRaining() || time > 2000 && time < DAWN) return false;
        double a = l.getSunAngle(1);
        Vec3 sun = new Vec3(-Math.sin(a), Math.cos(a), 0), eye = p.getEyePosition();
        if (sun.y < -.05 || p.getLookAngle().dot(sun) < .94 || l.canSeeSky(BlockPos.containing(Upyr.pos(p).add(0, p.getEyeHeight(), 0)))) return false;
        return l.clip(new ClipContext(eye, eye.add(sun.scale(48)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
    }

    private static boolean castingRay(ServerPlayer p) {
        MagicData m = MagicData.getPlayerMagicData(p);
        return m.isCasting() && RAY.equals(m.getCastingSpellId());
    }

    /** Мобу, якого зачепило щось, крім Променя, у «Першій крові» вже не радіють. */
    @SubscribeEvent
    static void onlyRay(LivingDamageEvent.Post e) {
        if (!(e.getEntity() instanceof Enemy) || e.getNewDamage() <= 0) return;
        boolean ray = e.getSource().getEntity() instanceof ServerPlayer p && castingRay(p)
                && !e.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK);
        if (!ray) e.getEntity().getPersistentData().putBoolean(DIRTY, true);
    }

    // ── II. Нічний гість ───────────────────────────────────────────────────

    private static void guestSecond(ServerPlayer p, CompoundTag d) {
        ServerLevel ow = p.server.overworld();
        boolean night = night(ow);
        village(p, d);
        marked(p, d);
        if (!d.getBoolean("running")) {
            // Почати можна на заході; посеред ночі чекаємо наступної, щоб часу було повна ніч.
            if (night && ow.getDayTime() % 24000 < DUSK + 1200) {
                d.putBoolean("running", true);
                step(p, "guest.go");
            }
            return;
        }
        if (!night) { fail(p, "dawn"); return; }
        heartbeat(p, d);
        int n = d.getList("bites", Tag.TAG_LONG).size();
        bar(p, t("bar.guest", n), (DAWN - ow.getDayTime() % 24000) / (float) (DAWN - DUSK));
    }

    /** Одне село на весь квест, не далі ніж за {@link ua.rasy.folk.Site#HIKE} блоків. Нема його — мод ставить власний хутір. Жителів і голема доставляє, коли бракує. */
    private static void village(ServerPlayer p, CompoundTag d) {
        ServerLevel l = p.serverLevel();
        if (l.dimension() != Level.OVERWORLD) return;
        if (!d.contains("vil")) {
            var land = LAND.get(p.getUUID());
            if (land == null) {
                BlockPos at = ua.rasy.folk.Site.structure(l, p.blockPosition(), List.of("#minecraft:village"), ua.rasy.folk.Site.HIKE, b -> true);
                if (at != null) { d.putLong("vil", at.asLong()); return; }
                LAND.put(p.getUUID(), ua.rasy.folk.Site.land(l, p.blockPosition(), 280, 400, 12, p.getRandom().nextLong()));
            } else if (land.isDone()) {
                LAND.remove(p.getUUID());
                if (land.isCompletedExceptionally()) return;
                d.putLong("vil", land.join().asLong());
                d.putBoolean("own", true);
            }
            return;
        }
        BlockPos at = BlockPos.of(d.getLong("vil"));
        if (d.getBoolean("folk") || Math.hypot(p.getX() - at.getX(), p.getZ() - at.getZ()) > 64) return;
        if (d.getBoolean("own")) {
            ua.rasy.folk.Hamlet.build(p, at, FOLK, true);
            if (ua.rasy.folk.Hamlet.stands(p)) d.putBoolean("folk", true);
            return;
        }
        for (int x = -48; x <= 48; x += 16) for (int z = -48; z <= 48; z += 16) if (!ua.rasy.folk.Site.loaded(l, at.getX() + x, at.getZ() + z)) return;
        d.putBoolean("folk", true);
        Vec3 c = ua.rasy.folk.Site.top(l, at.getX(), at.getZ()).getCenter();
        int live = ua.rasy.folk.Hamlet.around(l, Villager.class, c, VILLAGE).size();
        if (live < FOLK) ua.rasy.folk.Hamlet.people(p, at, FOLK - live);
        if (ua.rasy.folk.Hamlet.around(l, IronGolem.class, c, 64).isEmpty()) ua.rasy.folk.Hamlet.guard(p, at);
    }

    /** Дві цятки на шиї кожного вкушеного: їх видно всім поруч. */
    private static void marked(ServerPlayer p, CompoundTag d) {
        List<Look> all = new ArrayList<>();
        for (Tag u : d.getList("bitten", Tag.TAG_INT_ARRAY)) { Entity v = p.serverLevel().getEntity(NbtUtils.loadUUID(u)); if (v != null) all.add(Look.on(Look.BITTEN, v)); }
        Look.show(p, all);
    }

    /** Зблизька чути серце жителя; якщо поруч голем, воно б'ється вдвічі частіше: це попередження. */
    private static void heartbeat(ServerPlayer p, CompoundTag d) {
        Villager v = p.serverLevel().getNearestEntity(Villager.class, net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat().ignoreLineOfSight(), p, p.getX(), p.getY(), p.getZ(), p.getBoundingBox().inflate(6));
        if (v == null) return;
        boolean golem = !p.serverLevel().getEntitiesOfClass(IronGolem.class, p.getBoundingBox().inflate(24)).isEmpty();
        if (!golem && p.tickCount / 20 % 2 != 0) return;
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.Holder.direct(SoundEvents.WARDEN_HEARTBEAT), SoundSource.NEUTRAL, v.getX(), v.getEyeY(), v.getZ(), golem ? .9f : .5f, golem ? 1.7f : 1.1f, p.getRandom().nextLong()));
    }

    @SubscribeEvent
    static void bite(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(e.getTarget() instanceof Villager v)
                || e.getHand() != InteractionHand.MAIN_HAND || !p.isShiftKeyDown() || !p.getMainHandItem().isEmpty()
                || !active(p, GUEST)) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        tryBite(p, v);
    }

    public static void tryBite(ServerPlayer p, Villager v) {
        CompoundTag d = data(p);
        if (!d.getBoolean("running")) { note(p, "wait_dusk"); return; }
        ServerLevel l = p.serverLevel();
        BlockPos here = v.blockPosition();
        ListTag bites = d.getList("bites", Tag.TAG_LONG);
        if (!d.contains("vil") || l.dimension() != Level.OVERWORLD) { note(p, "guest.far"); return; }
        BlockPos home = BlockPos.of(d.getLong("vil"));
        if (Math.hypot(here.getX() - home.getX(), here.getZ() - home.getZ()) > VILLAGE + 16) { note(p, "guest.far"); return; }
        Set<UUID> dazed = new HashSet<>();                                     // уже вкушені нічого не тямлять, свідки з них ніякі
        for (Tag u : d.getList("bitten", Tag.TAG_INT_ARRAY)) dazed.add(NbtUtils.loadUUID(u));
        if (dazed.contains(v.getUUID())) { note(p, "guest.same"); return; }
        List<IronGolem> golems = l.getEntitiesOfClass(IronGolem.class, v.getBoundingBox().inflate(64));
        if (golems.isEmpty()) { note(p, "guest.no_guard"); return; }
        for (IronGolem g : golems)
            if (sees(g, p)) { g.setTarget(p); fail(p, "golem"); return; }
        for (Villager w : l.getEntitiesOfClass(Villager.class, v.getBoundingBox().inflate(16)))
            if (w != v && !dazed.contains(w.getUUID()) && sees(w, p)) { w.playSound(SoundEvents.VILLAGER_NO, 1.4f, 1.2f); fail(p, "witness"); return; }
        v.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 1200, 1));
        v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1));
        ListTag bitten = d.getList("bitten", Tag.TAG_INT_ARRAY);
        bitten.add(NbtUtils.createUUID(v.getUUID()));
        d.put("bitten", bitten);
        Look.show(p, Look.on(Look.BITE, v).n(p.getId()), Look.on(Look.BITTEN, v));
        l.playSound(null, here, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, .8f, 1.2f);
        l.playSound(null, here, SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, .5f, .6f);
        l.playSound(null, here, SoundEvents.VILLAGER_AMBIENT, SoundSource.NEUTRAL, .4f, .5f);
        bites.add(LongTag.valueOf(here.asLong()));
        d.put("bites", bites);
        if (bites.size() >= GUESTS) complete(p);
        else step(p, "guest.bite", bites.size());
    }

    /** Голем помічає впритул завжди, а до 24 блоків — якщо дивиться в бік гравця й нема стіни. */
    public static boolean sees(IronGolem g, ServerPlayer p) {
        double dist = g.distanceTo(p);
        if (dist > 24 || !g.hasLineOfSight(p)) return false;
        if (dist < 4) return true;
        Vec3 to = p.position().subtract(g.position()).normalize();
        return Vec3.directionFromRotation(0, g.getYHeadRot()).dot(to) > .3;
    }

    /** Житель, що не спить, помічає за 16 блоків те, що перед ним, і впритул будь-що. */
    public static boolean sees(Villager w, ServerPlayer p) {
        double dist = w.distanceTo(p);
        if (w.isSleeping() || !w.isAlive() || dist > 16 || !w.hasLineOfSight(p)) return false;
        if (dist < 3) return true;
        return Vec3.directionFromRotation(0, w.getYHeadRot()).dot(p.position().subtract(w.position()).normalize()) > .3;
    }

    // ── III. Суд крові ─────────────────────────────────────────────────────

    private static Entity duelBoss(ServerPlayer p) {
        CompoundTag d = data(p);
        return d.hasUUID("boss") ? p.serverLevel().getEntity(d.getUUID("boss")) : null;
    }

    private static void duelSecond(ServerPlayer p, CompoundTag d) {
        if (!d.hasUUID("boss")) return;
        Entity b = duelBoss(p);
        int lost = b == null || b.distanceTo(p) > 64 ? d.getInt("lost") + 1 : 0;
        d.putInt("lost", lost);
        if (lost > 20) { fail(p, "fled"); return; }
        bar(p, t("bar.duel"), p.getHealth() / p.getMaxHealth());
    }

    @SubscribeEvent
    static void duelBegins(LivingDamageEvent.Post e) {
        LivingEntity victim = e.getEntity();
        Entity attacker = e.getSource().getEntity();
        ServerPlayer p = null;
        LivingEntity king = null;
        if (attacker instanceof ServerPlayer a && is(victim, KING)) { p = a; king = victim; }
        else if (victim instanceof ServerPlayer v && attacker instanceof LivingEntity k && is(k, KING)) { p = v; king = k; }
        if (p == null || !p.isAlive() || !active(p, DUEL) || data(p).hasUUID("boss")) return;
        if (king.getHealth() + (king == victim ? e.getNewDamage() : 0) < king.getMaxHealth() - 1) {
            note(p, "duel.wounded");   // поранений кимось король не рахується
            return;
        }
        data(p).putUUID("boss", king.getUUID());
        p.setHealth(Math.min(p.getHealth(), p.getMaxHealth() / 2));
        p.setAbsorptionAmount(0);
        step(p, "duel.go");
    }

    /** Під час дуелі лікує тільки власний Промінь. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void duelHeal(LivingHealEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !data(p).hasUUID("boss") || !active(p, DUEL)) return;
        if (!castingRay(p)) e.setCanceled(true);
    }

    // ── IV. Дорога без світанку ────────────────────────────────────────────

    private static boolean startRoad(ServerPlayer p, CompoundTag d) {
        Vec3 at = Upyr.pos(p);
        SEEK.put(p.getUUID(), valley(p.serverLevel(), BlockPos.containing(at), p.getRandom().nextDouble() * Math.PI * 2));
        d.putDouble("px", at.x); d.putDouble("pz", at.z);
        d.putInt("ambush", 1);
        ItemStack c = new ItemStack(Rasy.COFFIN.get());
        if (!p.getInventory().add(c)) { note(p, "fail.no_space"); return false; }
        return true;
    }

    private static final Map<UUID, java.util.concurrent.CompletableFuture<BlockPos>> SEEK = new HashMap<>();

    /** Кінець дороги приблизно за стільки блоків, скільки сказано в налаштуваннях: місячна долина Terralith, а як її немає, темний ліс чи просто пустка. */
    private static java.util.concurrent.CompletableFuture<BlockPos> valley(ServerLevel l, BlockPos from, double a) {
        int len = RasyConfig.ROAD.get();
        var f = java.util.concurrent.CompletableFuture.completedFuture(Optional.<BlockPos>empty());
        for (String biome : List.of("terralith:moonlight_valley", "minecraft:dark_forest")) for (int i = 0; i < 4; i++) {
            BlockPos c = from.offset((int) (Math.cos(a + i * Math.PI / 2) * len), 0, (int) (Math.sin(a + i * Math.PI / 2) * len));
            f = f.thenCompose(o -> o.isPresent() ? java.util.concurrent.CompletableFuture.completedFuture(o) : ua.rasy.folk.Site.biome(l, c, len / 2, List.of(biome)));
        }
        return f.exceptionally(e -> Optional.empty()).thenApply(o -> o.orElse(from.offset((int) (Math.cos(a) * len), 0, (int) (Math.sin(a) * len))));
    }

    /** Чи знайдено, куди нести; після перезапуску сервера шукає знову. */
    private static boolean led(ServerPlayer p, CompoundTag d) {
        if (d.contains("tx")) return true;
        var f = SEEK.computeIfAbsent(p.getUUID(), u -> valley(p.serverLevel(), p.blockPosition(), p.getRandom().nextDouble() * Math.PI * 2));
        if (!f.isDone()) return false;
        SEEK.remove(p.getUUID());
        BlockPos to = f.join();
        Vec3 at = Upyr.pos(p);
        d.putInt("tx", to.getX()); d.putInt("tz", to.getZ());
        d.putInt("len", (int) Math.max(1, Math.hypot(to.getX() - at.x, to.getZ() - at.z)));
        step(p, "road.go", to.getX(), to.getZ());
        return true;
    }

    private static void roadSecond(ServerPlayer p, CompoundTag d) {
        if (d.getBoolean("placed")) {
            if (d.getInt("crypt") >= Crypt.INSIDE) Crypt.second(p, d); else Crypt.above(p, d);
            return;
        }
        if (p.level().dimension() != Level.OVERWORLD) { fail(p, "dimension"); return; }
        if (!has(p, Rasy.COFFIN.get())) { fail(p, "coffin_lost"); return; }
        if (Upyr.inSun(p)) { fail(p, "sun"); return; }
        Vec3 at = Upyr.pos(p);
        double step = Math.hypot(at.x - d.getDouble("px"), at.z - d.getDouble("pz"));
        d.putDouble("px", at.x); d.putDouble("pz", at.z);
        if (step > 60) { fail(p, "teleport"); return; }
        if (p.isFallFlying()) p.stopFallFlying();
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0, false, false, true));
        long dawn = DAWN - p.level().getDayTime() % 24000;
        double near = night(p.level()) ? Math.max(0, 1 - dawn / 2400.0) : .6;       // дві останні хвилини ночі щілина розжарюється
        Look.show(p, Look.on(Look.CARRY, p).v(near, 0));
        if (night(p.level()) && dawn < 2400 && p.tickCount / 20 % 12 == 0) sound(p, SoundEvents.SOUL_ESCAPE.value(), .6f);
        if (!led(p, d)) return;
        knock(p, d, d.getInt("tx") - at.x, d.getInt("tz") - at.z);
        double left = Math.hypot(d.getInt("tx") - at.x, d.getInt("tz") - at.z);
        int len = d.getInt("len");
        // П'ять рівних відтинків; на межі кожного чекають мисливці на упирів.
        int leg = d.getInt("ambush");
        if (leg < 5 && len - left >= len * leg / 5.0) { d.putInt("ambush", leg + 1); ambush(p, leg); }
        bar(p, t(left <= 24 ? "bar.road_end" : "bar.road", (int) left, arrow(p, d.getInt("tx") - at.x, d.getInt("tz") - at.z)), 1 - (float) (left / len));
    }

    /** Раз на хвилину предок стукає зсередини з того боку, куди треба йти. */
    private static void knock(ServerPlayer p, CompoundTag d, double dx, double dz) {
        int left = d.getInt("knock") - 1;
        d.putInt("knock", left > 0 ? left : 60);
        if (left > 0) return;
        double yaw = Math.toDegrees(Math.atan2(-dx, dz)), len = Math.max(1, Math.hypot(dx, dz));
        Look.show(p, Look.on(Look.KNOCK, p).yaw(yaw));
        p.serverLevel().playSound(null, p.getX() + dx / len * 1.5, p.getY() + 1, p.getZ() + dz / len * 1.5, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.PLAYERS, .7f, .5f);
    }

    public static int ambush(ServerPlayer p, int leg) {
        ServerLevel l = p.serverLevel();
        int spawned = 0;
        for (int i = 0; i < 1 + leg; i++) {
            BlockPos at = ambushSpot(l, p);
            if (Math.abs(at.getY() - p.getY()) > 12) at = p.blockPosition();   // під землею — поруч із гравцем
            EntityType<? extends Mob> type = i == 0 ? EntityType.VINDICATOR : EntityType.PILLAGER;
            Mob m = type.spawn(l, at, MobSpawnType.EVENT);
            if (m == null) continue;
            m.setCustomName(t("hunter"));
            own(m, p);
            m.setTarget(p);
            spawned++;
        }
        step(p, "road.ambush");
        sound(p, SoundEvents.RAID_HORN.value(), 1);
        return spawned;
    }

    /** Мисливці виходять звідти, де їх не видно: з-за дерев, пагорба чи спини. */
    private static BlockPos ambushSpot(ServerLevel l, ServerPlayer p) {
        BlockPos at = p.blockPosition();
        for (int i = 0; i < 16; i++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2, d = 10 + p.getRandom().nextInt(6);
            at = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.blockPosition().offset((int) (Math.cos(a) * d), 0, (int) (Math.sin(a) * d)));
            if (!ua.rasy.folk.Site.seen(l, at)) break;
        }
        return at;
    }

    public static void placeCoffin(ServerPlayer p, BlockPos at) {
        CompoundTag d = data(p);
        if (!active(p, ROAD) || d.getBoolean("placed")) { removeQuestItems(p); return; }
        if (!d.contains("tx")) { note(p, "hint.seeking"); return; }
        double left = Math.hypot(d.getInt("tx") - at.getX(), d.getInt("tz") - at.getZ());
        if (left > 24) { note(p, "road.not_here", (int) left); return; }
        if (!night(p.level())) { note(p, "road.need_night"); return; }
        ServerLevel l = p.serverLevel();
        if (l.getDifficulty() == Difficulty.PEACEFUL) { note(p, "road.peaceful"); return; }
        removeQuestItems(p);
        d.putBoolean("placed", true);
        d.putLong("at", at.asLong());
        d.putFloat("face", p.getYRot() + 180);
        d.putInt("lost", 0);
        l.playSound(null, at, SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 1.5f, .5f);
        Look.show(p, Look.at(Look.SEALED, at).yaw(p.getYRot() + 180));
        bar(p, null, 0);
        step(p, "crypt.seal");
    }

    // ── V. Кривавий бенкет ─────────────────────────────────────────────────

    private static String third;

    /** Маледиктус, якщо стоїть Cataclysm; інакше третім гостем стає Візер. */
    static String thirdBoss() {
        if (third == null) third = BuiltInRegistries.ENTITY_TYPE.keySet().stream()
                .filter(id -> id.getNamespace().equals("cataclysm") && id.getPath().contains("maledictus"))
                .map(ResourceLocation::toString).min(Comparator.comparingInt(String::length)).orElse("minecraft:wither");
        return third;
    }

    static List<String> menu() { return List.of(KING, "minecraft:warden", thirdBoss()); }

    private static void feastSecond(ServerPlayer p, CompoundTag d) {
        ServerLevel ow = p.server.overworld();
        long now = ow.getDayTime();
        if (!d.contains("end")) {
            if (night(ow) && now % 24000 < DUSK + 1200) {
                d.putLong("end", now - now % 24000 + 24000L * (RasyConfig.FEAST_NIGHTS.get() - 1) + DAWN);
                d.putLong("begin", now);
                step(p, "feast.go", RasyConfig.FEAST_NIGHTS.get());
            }
            return;
        }
        long end = d.getLong("end");
        if (now >= end) { fail(p, "time"); return; }
        MutableComponent left = Component.empty();
        ListTag kills = d.getList("kills", Tag.TAG_STRING);
        for (String b : menu())
            if (!kills.contains(StringTag.valueOf(b))) left.append(left.getSiblings().isEmpty() ? "" : ", ").append(name(b));
        bar(p, t("bar.feast", left), (end - now) / (float) Math.max(1, end - d.getLong("begin")));
    }

    @SubscribeEvent
    static void ate(LivingEntityUseItemEvent.Finish e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getItem().has(DataComponents.FOOD)
                && active(p, FEAST) && data(p).contains("end")) fail(p, "ate");
    }

    // ── смерть ворога ──────────────────────────────────────────────────────

    /** Земля під істотою, що могла загинути в повітрі. */
    private static double groundY(Entity e) { BlockPos at = ua.rasy.folk.Site.floor((ServerLevel) e.level(), e.getBlockX(), e.getBlockY(), e.getBlockZ(), 12); return at == null ? e.getY() : at.getY(); }

    private static boolean is(Entity e, String id) { return Quests.id(e).equals(id); }

    static void died(ServerPlayer p, CompoundTag d, LivingEntity dead, Entity killer) {
        boolean mine = d.hasUUID("boss") && d.getUUID("boss").equals(dead.getUUID());
        if (active(p, FIRST) && !d.getBoolean("ray") && killer == p && dead instanceof Enemy && castingRay(p)
                && !dead.getPersistentData().getBoolean(DIRTY)) { dried(p, d, dead); return; }
        if (active(p, ROAD) && d.getInt("crypt") == Crypt.INSIDE) { if (mine) Crypt.won(p, d, dead); else if (dead.getPersistentData().contains("rasy_guard") && Quests.mine(dead, p)) Crypt.drained(p, d, dead, killer == p && castingRay(p)); return; }
        if (mine && active(p, DUEL)) { complete(p); return; }
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType()).toString();
        if (!active(p, FEAST) || !d.contains("end") || killer != p || !menu().contains(id)) return;
        if (shared(dead)) { note(p, "feast.shared"); return; }
        ListTag kills = d.getList("kills", Tag.TAG_STRING);
        if (kills.contains(StringTag.valueOf(id))) return;
        kills.add(StringTag.valueOf(id));
        d.put("kills", kills);
        p.getFoodData().setFoodLevel(20);          // бос — єдина дозволена страва
        p.getFoodData().setSaturation(20);
        if (kills.size() >= menu().size()) complete(p);
        else step(p, "feast.course", dead.getDisplayName(), kills.size());
    }

    private UpyrQuests() {}
}
