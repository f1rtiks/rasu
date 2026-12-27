package ua.rasy.upyr;

import com.cyberday1.neoorigins.api.NeoOriginsAPI;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import ua.rasy.*;

/** Сталі властивості Упиря: сонце, лікування ударом, форма кажана. */
@EventBusSubscriber(modid = Rasy.ID)
public final class Upyr extends Kin {
    public static final Upyr KIN = new Upyr();
    public static final Skill RAY = KIN.skill("RAY", 1, 5, "irons_spellbooks:ray_of_siphoning"), MANA = KIN.skill("MANA", 2, 3),
            STEP = KIN.skill("STEP", 3, 5, "irons_spellbooks:blood_step"), DEVOUR = KIN.skill("DEVOUR", 4, 5, "irons_spellbooks:devour"),
            EYES = KIN.skill("EYES", 2, 3), SPEED = KIN.skill("SPEED", 2, 3), CLAW = KIN.skill("CLAW", 2, 3), HEART = KIN.skill("HEART", 3, 3),
            THIRST = KIN.skill("THIRST", 4, 3), UNDYING = KIN.skill("UNDYING", 5, 3), BAT = KIN.skill("BAT", 5, 3), LAND = KIN.skill("LAND", 5, 1);

    private Upyr() { super(0, "upyr"); }

    @Override public String key(String s) { return s; }
    @Override public net.minecraft.world.item.Item book() { return Rasy.CHRONICLE.get(); }

    /** Щойно обраний Упир має хвилину, щоб сховатися. */
    @Override public void newcomer(ServerPlayer p, CompoundTag d) { d.putInt("grace", 60); }

    // ── квести живуть у UpyrQuests ─────────────────────────────────────────

    @Override public boolean ready(ServerPlayer p, int q) { return UpyrQuests.ready(p, q); }
    @Override public net.minecraft.network.chat.Component begin(ServerPlayer p, CompoundTag d, int q) { return UpyrQuests.begin(p, d, q); }
    @Override public void second(ServerPlayer p, CompoundTag d, int q) { UpyrQuests.second(p, d, q); }
    @Override public int steps(ServerPlayer p, CompoundTag d, int q) { return UpyrQuests.steps(d, q); }
    @Override public void describe(ServerPlayer p, CompoundTag d, int q, Quests.Tale t) { UpyrQuests.describe(p, d, q, t); }
    @Override public java.util.List<String> attempt() { return UpyrQuests.ATTEMPT; }
    @Override public boolean mortal(CompoundTag d, int q) { return d.getInt("crypt") < Crypt.INSIDE && (d.hasUUID("boss") || d.contains("end") || d.contains("tx") || d.getBoolean("running")); }
    @Override public void clear(ServerPlayer p, CompoundTag d) { Crypt.leave(p, d); }
    @Override public void died(ServerPlayer p, CompoundTag d, int q, net.minecraft.world.entity.LivingEntity dead, net.minecraft.world.entity.Entity killer) { UpyrQuests.died(p, d, dead, killer); }
    @Override public java.util.List<String> bosses() { return UpyrQuests.menu(); }
    @Override public java.util.List<String> words() {
        java.util.List<String> w = new java.util.ArrayList<>(java.util.List.of("2000", String.valueOf(RasyConfig.ROAD.get())));
        if (UpyrQuests.thirdBoss().equals("minecraft:wither")) w.addAll(java.util.List.of("Маледиктуса", "Візера"));
        return w;
    }

    // ── сонце ──────────────────────────────────────────────────────────────

    /** 0 — не Упир, 1..5 — ступінь. */
    public static int tierOf(ServerPlayer p) { return KIN.tier(p); }

    private static final boolean SHIPS = net.neoforged.fml.ModList.get().isLoaded("sable");

    /** Справжнє місце гравця у світі. На кораблі Create Aeronautics (Sable) гра тримає його в технічній зоні. */
    public static Vec3 pos(ServerPlayer p) {
        if (!SHIPS) return p.position();
        try {
            return com.cyberday1.neoorigins.compat.sable.SableTeleportCompat.toWorld(p, p.position());
        } catch (LinkageError | RuntimeException e) {
            return p.position();
        }
    }

    /** Чи падає на гравця пряме сонце. Дощ, дах і печера ховають; вода, шолом і зілля — ні. */
    public static boolean inSun(ServerPlayer p) {
        Level l = p.level();
        if (!l.isDay() || l.isRaining()) return false;
        Vec3 eye = pos(p).add(0, p.getEyeHeight(), 0);
        if (!l.canSeeSky(BlockPos.containing(eye))) return false;
        // Дах каюти — це блоки корабля, їх canSeeSky не бачить. Промінь угору влучає в них,
        // а координати влучання лежать у технічній зоні Sable, далеко від гравця.
        if (!SHIPS) return true;
        HitResult up = l.clip(new ClipContext(eye, eye.add(0, 48, 0), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
        return up.getType() == HitResult.Type.MISS || up.getLocation().distanceToSqr(eye) < 64 * 64;
    }

    /** Поки відкрите перше меню вибору (раса, потім клас), гравець невразливий і для сонця. */
    private static boolean choosing(ServerPlayer p) {
        var d = p.getData(com.cyberday1.neoorigins.attachment.OriginAttachments.originData());
        return !d.isHadAllOrigins() && d.getOrbUseCount() == 0 && !d.isPickerAbandoned();
    }

    static DamageSource sunlight(ServerLevel l) {
        return new DamageSource(l.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(Rasy.SUNLIGHT));
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        batTakeoff(p);
        batHunger(p);
        if (Quests.active(p, KIN, UpyrQuests.ROAD)) Crypt.tick(p, Quests.data(p));
        if (p.tickCount % 5 == 0) tellStatus(p);
    }

    @Override
    public void live(ServerPlayer p, int tier) {
        if (!p.isAlive() || p.isCreative() || p.isSpectator() || choosing(p) || !inSun(p)) return;
        ServerLevel l = p.serverLevel();
        if (UpyrQuests.sunGrace(p)) return;
        if (tier >= MAX_TIER) {
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, false, false, true));
            p.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 60, 0, false, false, true));
            return;
        }
        p.setAbsorptionAmount(0);
        p.igniteForSeconds(2);
        p.hurt(sunlight(l), RasyConfig.SUN_DAMAGE.get().floatValue());
        l.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY(1), p.getZ(), 12, .3, .3, .3, .02);
        p.displayClientMessage(Rasy.t("sun").withStyle(ChatFormatting.RED), true);
    }

    // Сонце не можна скасувати чи послабити предметом: слухаємо останніми й повертаємо повну шкоду.
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    static void sunIncoming(LivingIncomingDamageEvent e) {
        if (!e.getSource().is(Rasy.SUNLIGHT)) return;
        e.setCanceled(false);
        e.setAmount(e.getOriginalAmount());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void sunFinal(LivingDamageEvent.Pre e) {
        if (e.getSource().is(Rasy.SUNLIGHT)) e.setNewDamage(e.getOriginalDamage());
    }

    /** Жага: удар у ближньому бою лікує від пів серця до серця. */
    @SubscribeEvent
    static void lifesteal(LivingDamageEvent.Post e) {
        if (e.getNewDamage() > 0 && e.getSource().getDirectEntity() instanceof ServerPlayer p
                && p != e.getEntity() && e.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)
                && tierOf(p) >= 4) p.heal(.5f + .5f * Quests.level(p, THIRST));
    }

    // ── навички ────────────────────────────────────────────────────────────

    /** Тримає дари тіла (швидкість, пазурі, серця, мана, зір) відповідними до рівнів навичок. */
    @Override
    public void body(ServerPlayer p, int tier) {
        boolean night = Quests.night(p.level());
        int speed = Quests.level(p, SPEED), claw = Quests.level(p, CLAW), heart = Quests.level(p, HEART);
        attribute(p, Attributes.MOVEMENT_SPEED, "night_speed", night && speed > 0 ? .05 + .05 * speed : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        attribute(p, Attributes.ATTACK_DAMAGE, "claw", night && claw > 0 ? .5 + .5 * claw : 0, AttributeModifier.Operation.ADD_VALUE);
        attribute(p, Attributes.MAX_HEALTH, "health", heart > 0 ? 2 + 2 * heart : 0, AttributeModifier.Operation.ADD_VALUE);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
        BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse("irons_spellbooks:max_mana"))
                .ifPresent(a -> attribute(p, a, "mana", 20 * Quests.level(p, MANA), AttributeModifier.Operation.ADD_VALUE));
        int eyes = Quests.level(p, EYES);
        for (int i = 2; i <= 3; i++) {
            ResourceLocation power = Rasy.id("upyr/eyes_" + i);
            if (NeoOriginsAPI.hasPower(p, power) == (eyes == i)) continue;
            if (eyes == i) NeoOriginsAPI.grantPower(p, power, Rasy.id("skills"));
            else NeoOriginsAPI.revokePower(p, power, Rasy.id("skills"));
        }
    }

    /** Невмирущий: раз на 20, 15 або 10 хвилин переживає смертельний удар. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void undying(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        int l = Quests.level(p, UNDYING);
        CompoundTag d = Quests.data(p);
        long now = p.server.overworld().getGameTime();
        if (l == 0 || d.contains("undying") && now - d.getLong("undying") < undyingPause(l)) return;
        d.putLong("undying", now);
        tellStatus(p);
        e.setCanceled(true);
        p.setHealth(6);
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
        p.serverLevel().sendParticles(ParticleTypes.CRIMSON_SPORE, p.getX(), p.getY(.5), p.getZ(), 80, .5, .8, .5, .1);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, .6f, .7f);
        Quests.toast(p, RasyNet.STEP, "power.rasy.upyr.undying.name", Rasy.t("undying", 25 - 5 * l));
    }

    /** Перезарядка Невмирущого в тактах. */
    private static int undyingPause(int level) { return (25 - 5 * level) * 1200; }

    /** Що востаннє сказано клієнтові. Після входу чи відродження гравець новий, тож кажемо знову. */
    private static final java.util.Map<ServerPlayer, String> TOLD = new java.util.WeakHashMap<>();

    /** Надсилає оверлею перезарядку Невмирущого й форму кажана, лише коли вони змінилися. */
    private static void tellStatus(ServerPlayer p) {
        int l = Quests.level(p, UNDYING), all = l == 0 ? 0 : undyingPause(l);
        boolean bat = isBat(p);
        CompoundTag d = Quests.data(p);
        String now = bat + ":" + all + ":" + (d.contains("undying") ? d.getLong("undying") : "");
        if (now.equals(TOLD.put(p, now))) return;
        long left = all == 0 || !d.contains("undying") ? 0 : all - (p.server.overworld().getGameTime() - d.getLong("undying"));
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new RasyNet.Status((int) Math.max(0, left), all, bat));
    }

    // ── кажан ──────────────────────────────────────────────────────────────

    private static java.util.function.Consumer<ServerPlayer> batSwitch;

    @Override public boolean isActive(Skill s) { return s == BAT; }

    @Override
    public void use(ServerPlayer p, String name) { if (name.equalsIgnoreCase(BAT.name) && Quests.level(p, BAT) > 0 && p.isAlive() && !p.isSpectator()) flip(p); }

    /** Перетворює на кажана або назад. */
    private static void flip(ServerPlayer p) {
        if (batSwitch == null) batSwitch = NeoOriginsAPI.parseAction(com.google.gson.JsonParser.parseString(
                "{\"type\":\"neoorigins:toggle\",\"power\":\"rasy:upyr/bat_on\"}").getAsJsonObject(), "rasy:bat");
        batSwitch.accept(p);
        Look.show(p, Look.on(Look.BATS, p).n(isBat(p) ? 0 : 1));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.BAT_TAKEOFF, SoundSource.PLAYERS, .7f, 1.2f);
    }

    /** Політ коштує одиницю голоду за 3 секунди, з прокачуванням — за 4 або 6. */
    private static void batHunger(ServerPlayer p) {
        if (!isBat(p) || p.isCreative()) return;
        var food = p.getFoodData();
        if (p.tickCount % new int[]{60, 80, 120}[Quests.level(p, BAT) - 1] == 0) food.setFoodLevel(Math.max(0, food.getFoodLevel() - 1));
        if (food.getFoodLevel() > 0) return;
        flip(p);
        p.displayClientMessage(Rasy.t("bat.hungry").withStyle(ChatFormatting.RED), true);
    }

    private static final java.util.Set<java.util.UUID> BATS = new java.util.HashSet<>();
    private static java.util.function.Predicate<ServerPlayer> batOn;

    /** Чи гравець зараз у формі кажана. */
    public static boolean isBat(ServerPlayer p) {
        if (batOn == null) batOn = NeoOriginsAPI.parseCondition(com.google.gson.JsonParser.parseString(
                "{\"type\":\"neoorigins:power_active\",\"power\":\"rasy:upyr/bat_on\"}").getAsJsonObject(), "rasy:bat");
        return tierOf(p) >= MAX_TIER && batOn.test(p);
    }

    /** Щойно перетворився — одразу злітає, без подвійного стрибка. */
    private static void batTakeoff(ServerPlayer p) {
        if (!isBat(p)) { BATS.remove(p.getUUID()); return; }
        if (p.tickCount % 20 == 0 || !BATS.contains(p.getUUID())) Look.show(p, Look.on(Look.BATTED, p));
        if (p.mayFly() && BATS.add(p.getUUID())) {
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        }
    }

    /** Кажан літає, але не б'ється. */
    @SubscribeEvent
    static void batCannotAttack(AttackEntityEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && isBat(p)) {
            e.setCanceled(true);
            p.displayClientMessage(Rasy.t("bat.no_attack").withStyle(ChatFormatting.GRAY), true);
        }
    }
}
