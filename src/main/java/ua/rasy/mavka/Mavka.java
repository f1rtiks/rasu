package ua.rasy.mavka;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.tags.*;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.*;
import ua.rasy.*;

/** Мавка: сила лісу, слабкість до вогню й Незеру. Квести в {@link MavkaQuests}. */
@EventBusSubscriber(modid = Rasy.ID)
public final class Mavka extends Kin {
    public static final Mavka KIN = new Mavka();
    public static final Skill ROOT = KIN.skill("ROOT", 1, 5, "irons_spellbooks:root"), GREEN = KIN.skill("GREEN", 2, 3), HOME = KIN.skill("HOME", 2, 3),
            BLESS = KIN.skill("BLESS", 3, 5, "irons_spellbooks:blessing_of_life"), PEACE = KIN.skill("PEACE", 3, 1),
            OAK = KIN.skill("OAK", 4, 5, "irons_spellbooks:oakskin"), CROWN = KIN.skill("CROWN", 4, 3), AURA = KIN.skill("AURA", 5, 3);

    /** Біоми, які Мавка вважає лісом. */
    public static final TagKey<Biome> FOREST = TagKey.create(Registries.BIOME, Rasy.id("forest"));
    /** Радіус Аури пущі. */
    private static final int AURA_RANGE = 16;
    /** Скільки секунд Крона тримається після виходу з лісу, щоб серця не блимали на узліссі. */
    private static final int LINGER = 10;
    private static final Map<UUID, Integer> CROWNED = new HashMap<>();

    private Mavka() { super(1, "mavka"); }

    @Override public Item book() { return Rasy.FOREST_CHRONICLE.get(); }

    /** Ліс: лісовий біом і поверхня, а не печера під ним. */
    public static boolean inForest(ServerPlayer p) { return inForest(p.serverLevel(), p.blockPosition()); }

    public static boolean inForest(ServerLevel l, BlockPos at) {
        return l.getBiome(at).is(FOREST) && at.getY() >= l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) - 10;
    }

    // ── дари ───────────────────────────────────────────────────────────────

    @Override
    public void body(ServerPlayer p, int tier) {
        int crown = Quests.level(p, CROWN);
        if (crown > 0 && inForest(p)) CROWNED.put(p.getUUID(), p.server.getTickCount() + LINGER * 20);
        boolean on = crown > 0 && CROWNED.getOrDefault(p.getUUID(), Integer.MIN_VALUE) > p.server.getTickCount();
        if (!on) CROWNED.remove(p.getUUID());
        attribute(p, Attributes.MAX_HEALTH, "crown", on ? 4 + 2 * crown : 0, AttributeModifier.Operation.ADD_VALUE);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    @Override
    public void live(ServerPlayer p, int tier) {
        if (!p.isAlive() || p.isSpectator()) return;
        int second = p.tickCount / 20, home = Quests.level(p, HOME), green = Quests.level(p, GREEN), aura = Quests.level(p, AURA);
        if (home > 0 && second % (6 - home) == 0 && !p.isOnFire() && p.getHealth() < p.getMaxHealth() && inForest(p)) {
            p.heal(1);
            p.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY(.6), p.getZ(), 3, .3, .4, .3, 0);
        }
        if (green > 0) grow(p, green);
        if (aura > 0) aura(p, second, aura);
        if (p.level().dimension() == Level.NETHER && !p.isCreative() && second % 3 == 0) {
            p.hurt(new DamageSource(p.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(Rasy.WITHERING)), RasyConfig.NETHER_DAMAGE.get().floatValue());
            p.displayClientMessage(Rasy.t("mavka.nether").withStyle(net.minecraft.ChatFormatting.RED), true);
        }
    }

    /** Зелена рука: рослини навколо отримують ще стільки ж випадкових тактів, скільки дає гра, або вдвічі чи втричі більше. */
    private static void grow(ServerPlayer p, int level) {
        ServerLevel l = p.serverLevel();
        double chance = l.getGameRules().getInt(GameRules.RULE_RANDOMTICKING) * 20 / 4096.0 * level;
        int r = 2 + 2 * level;
        for (BlockPos at : BlockPos.betweenClosed(p.blockPosition().offset(-r, -2, -r), p.blockPosition().offset(r, 3, r))) {
            if (l.random.nextDouble() >= chance || !l.isLoaded(at)) continue;
            BlockState s = l.getBlockState(at);
            if (!plant(s)) continue;
            s.randomTick(l, at.immutable(), l.random);
            l.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 3, .3, .3, .3, 0);
        }
    }

    /** Те, що росте саме; трава й нілій лише розповзаються, тож не рахуються. */
    static boolean plant(BlockState s) {
        Block b = s.getBlock();
        return s.isRandomlyTicking() && !(b instanceof SpreadingSnowyDirtBlock) && !(b instanceof NyliumBlock)
                && (b instanceof BonemealableBlock || b instanceof SugarCaneBlock || b instanceof CactusBlock || b instanceof NetherWartBlock);
    }

    /** Аура пущі: союзники лікуються, вороги ледве йдуть. */
    private static void aura(ServerPlayer p, int second, int level) {
        ServerLevel l = p.serverLevel();
        boolean heal = second % (5 - level) == 0;
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(AURA_RANGE), e -> e != p && e.isAlive() && e.distanceToSqr(p) <= AURA_RANGE * AURA_RANGE)) {
            if (foe(p, e)) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, level > 2 ? 1 : 0, false, false, true), p);
            else if (heal && friend(p, e) && e.getHealth() < e.getMaxHealth()) {
                e.heal(1);
                l.sendParticles(ParticleTypes.HEART, e.getX(), e.getY(1) + .2, e.getZ(), 1, .2, .1, .2, 0);
            }
        }
        if (second % 2 == 0) for (int i = 0; i < 24; i++) {
            double a = i / 24.0 * Mth.TWO_PI;
            l.sendParticles(p, ParticleTypes.HAPPY_VILLAGER, false, p.getX() + Math.cos(a) * AURA_RANGE, p.getY() + .4, p.getZ() + Math.sin(a) * AURA_RANGE, 1, .2, .2, .2, 0);
        }
    }

    private static boolean foe(ServerPlayer p, LivingEntity e) { return !(e instanceof Player) && (e instanceof Enemy || e instanceof Mob m && m.getTarget() instanceof Player); }

    /** Свої: гравці, що не в чужій команді, і приручені звірі. */
    private static boolean friend(ServerPlayer p, LivingEntity e) {
        return e instanceof Player o ? !o.isSpectator() && (o.getTeam() == null || o.getTeam() == p.getTeam() || p.getTeam() == null) : e instanceof OwnableEntity t && t.getOwnerUUID() != null;
    }

    /** Мир: звірі та нейтральні істоти не нападають першими. На удар у відповідь мають право. */
    @SubscribeEvent
    static void peace(LivingChangeTargetEvent e) {
        if (!(e.getNewAboutToBeSetTarget() instanceof ServerPlayer p) || !(e.getEntity() instanceof NeutralMob || e.getEntity() instanceof Animal || e.getEntity() instanceof WaterAnimal)
                || e.getEntity().getLastHurtByMob() == p || e.getEntity().getPersistentData().hasUUID(Quests.OWNER) || Quests.level(p, PEACE) == 0) return;
        e.setCanceled(true);
    }

    // ── слабкості ──────────────────────────────────────────────────────────

    /** Вогонь б'є на 50% сильніше, на V ступені на 20%. */
    @SubscribeEvent
    static void fire(LivingIncomingDamageEvent e) {
        if (!e.getSource().is(DamageTypeTags.IS_FIRE) || !(e.getEntity() instanceof ServerPlayer p)) return;
        int tier = KIN.tier(p);
        if (tier > 0) e.setAmount(e.getAmount() * (tier < MAX_TIER ? 1.5f : 1.2f));
    }

    // ── квести живуть у MavkaQuests ────────────────────────────────────────

    @Override public boolean ready(ServerPlayer p, int q) { return MavkaQuests.ready(p, q); }
    @Override public Component begin(ServerPlayer p, CompoundTag d, int q) { return MavkaQuests.begin(p, d, q); }
    @Override public void second(ServerPlayer p, CompoundTag d, int q) { MavkaQuests.second(p, d, q); }
    @Override public int steps(ServerPlayer p, CompoundTag d, int q) { return MavkaQuests.steps(p, d, q); }
    @Override public void describe(ServerPlayer p, CompoundTag d, int q, Quests.Tale t) { MavkaQuests.describe(p, d, q, t); }
    @Override public List<String> attempt() { return List.of("m"); }
    @Override public void clear(ServerPlayer p, CompoundTag d) { MavkaQuests.clear(p, d); }
    @Override public boolean mortal(CompoundTag d, int q) { return q == MavkaQuests.HEART || q == MavkaQuests.SEED && d.getCompound("m").getInt("stage") > 0; }
    @Override public void died(ServerPlayer p, CompoundTag d, int q, LivingEntity dead, Entity killer) { MavkaQuests.died(p, d, q, dead, killer); }
    @Override public List<String> bosses() { return MavkaQuests.bosses(); }
    @Override public List<String> words() { return MavkaQuests.words(); }
}
