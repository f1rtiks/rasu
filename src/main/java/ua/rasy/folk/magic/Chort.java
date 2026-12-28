package ua.rasy.folk.magic;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.*;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Чорт: хитрун із Незеру. */
public final class Chort extends Folk {
    public static final Chort KIN = new Chort();
    public final Skill BOLT = spell("BOLT", 1, "firebolt"), TONGUE = skill("TONGUE", 2, 3), OWN = skill("OWN", 2, 1), DASH = spell("DASH", 3, "burning_dash"), PROOF = skill("PROOF", 3, 1),
            SLOW = spell("SLOW", 4, "slow"), USURER = skill("USURER", 4, 3), DEAL = action("DEAL", 5, 3), GATE = action("GATE", 5, 3);
    /** Будь-яка юшка: Farmer's Delight або звичайна. */
    static final TagKey<Item> SOUP = TagKey.create(Registries.ITEM, Rasy.id("soup"));

    private Chort() {
        super(6, "chort");
        flaw("deal", "generic.max_health", ADD, p -> on(p, DEAL), -10);
        flaw("curse", "generic.max_health", AttributeCurse.OP, p -> curse(p, 0), -.5);

        trail(1).add(0, DealTrials.fire(BOLT.spell)).add(1, new DealTrials.Brew(SOUP)).add(2, new DealTrials.Traders(SOUP));
        trail(2).from(Level.OVERWORLD).add(0, new DealTrials.Errands()).add(1, new DealTrials.Liar()).add(2, new DealTrials.Kutsyi());
        trail(3).add(0, new DealTrials.Shells());
        trail(4).from(Level.NETHER)
                .add(0, new Reach(48, 150, "@minecraft:bastion_remnant").peaceful())
                .add(1, DealTrials.crown().second(Chort::alarm).soft().peaceful())
                .add(2, new DealTrials.Heist().peaceful().deadly());
        trail(5).add(0, new DealTrials.Deal().any(DealTrials.Deal::took))
                .add(1, new Slay(Foe.of("Ігніса", "Візера", "cataclysm:ignis", "minecraft:wither"), Foe.of("Тироса", "Вардена", "irons_spellbooks:fire_boss", "minecraft:warden")) {
                    @Override protected void second(Run r) {
                        Look.show(r.p, Look.on(Look.BRANDS, r.p).n(DealTrials.Deal.mask(r)));
                        if (curse(r.p, 1)) for (EquipmentSlot s : EquipmentSlot.values()) if (s.isArmor() && r.p.getItemBySlot(s).getItem() instanceof ArmorItem) { ItemStack a = r.p.getItemBySlot(s); r.p.setItemSlot(s, ItemStack.EMPTY); r.give(a); }
                        if (curse(r.p, 3)) r.effect(MobEffects.DARKNESS, 4, 0);
                        if (curse(r.p, 4)) r.effect(MobEffects.MOVEMENT_SLOWDOWN, 3, 1);
                    }
                    @Override protected boolean heals(Run r) { return !curse(r.p, 2); }
                }.deadly())
                .add(1, new DealTrials.Settle());
    }

    private static final class AttributeCurse { static final net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation OP = net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL; }

    /** Чи діє прокляття з «Договору»: 0 пів здоров'я, 1 без броні, 2 без лікування, 3 темрява, 4 повільність. */
    private static boolean curse(ServerPlayer p, int i) { var t = Quests.data(p).getCompound("t"); return Quests.data(p).getBoolean("active") && t.getInt("q") == 5 && t.getInt("at") == 1 && t.getBoolean("curse" + i); }

    // ── навички й вади ─────────────────────────────────────────────────────

    @Override
    public void live(ServerPlayer p, int tier) {
        if (!p.isAlive() || p.isSpectator()) return;
        if (p.isInWaterRainOrBubble() && !p.isCreative()) {
            if (tier < MAX_TIER) { p.hurt(p.damageSources().source(net.minecraft.world.damagesource.DamageTypes.HOT_FLOOR), 1); Say.line(p, Rasy.t("chort.water").withStyle(net.minecraft.ChatFormatting.RED)); }
            else p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0, false, false, true));
        }
        int tongue = Quests.level(p, TONGUE);
        if (tongue > 0 && !p.level().getEntitiesOfClass(AbstractVillager.class, p.getBoundingBox().inflate(8)).isEmpty())
            p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 100, tongue - 1, false, false, true));
        if (Quests.level(p, PROOF) > 0 && p.isOnFire()) p.clearFire();
        if (on(p, DEAL)) Look.show(p, Look.on(Look.DEALT, p));
    }

    @Override
    public void harm(ServerPlayer p, int tier, LivingIncomingDamageEvent e) {
        boolean water = e.getSource().is(net.minecraft.world.damagesource.DamageTypes.HOT_FLOOR) && p.isInWaterRainOrBubble();
        if (e.getSource().is(DamageTypeTags.IS_FIRE) && !water && Quests.level(p, PROOF) > 0) e.setCanceled(true);
        else if (Rule.school(e.getSource(), "holy")) e.setAmount(e.getAmount() * 2);
    }

    @Override public void strike(ServerPlayer p, int tier, LivingEntity to, LivingIncomingDamageEvent e) { if (on(p, DEAL)) e.setAmount(e.getAmount() * 2); }

    @Override public boolean spared(ServerPlayer p, int tier, LivingEntity by) { return by instanceof AbstractPiglin && Quests.level(p, OWN) > 0; }

    @Override
    public void drops(ServerPlayer p, int tier, LivingDropsEvent e) {
        int l = Quests.level(p, USURER);
        if (l == 0 || e.getEntity() instanceof net.minecraft.world.entity.player.Player) return;
        for (ItemEntity i : List.copyOf(e.getDrops())) if (i.getItem().getMaxStackSize() > 1 && p.getRandom().nextFloat() < .1f + .1f * l) e.getDrops().add(new ItemEntity(i.level(), i.getX(), i.getY(), i.getZ(), i.getItem().copyWithCount(1)));
    }

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        ServerLevel l = p.serverLevel();
        if (s == DEAL) {
            run(p, DEAL, 60);
            Look.show(p, Look.on(Look.DEALT, p), Look.on(Look.STRUCK, p));
            l.playSound(null, p.blockPosition(), SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, .7f, 1.4f);
            return new int[]{300, 240, 180}[level - 1];
        }
        if (flame(l, p.blockPosition(), 3) == null) { Quests.note(p, "chort.no_fire"); return 0; }
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        for (int d = 6; d <= 32 + 32 * level; d += 2) {
            BlockPos c = BlockPos.containing(eye.add(look.scale(d)));
            BlockPos f = l.isLoaded(c) ? flame(l, c, 3) : null;
            BlockPos to = f == null ? null : Site.floor(l, f.getX(), f.getY(), f.getZ(), 0) != null ? f : Site.near(l, f, 1, 3, p.getRandom());
            if (to == null || to.closerToCenterThan(p.position(), 5)) continue;
            Look.show(p, Look.at(Look.GATED, p.position()).yaw(p.getYRot()));
            p.teleportTo(to.getX() + .5, to.getY() + .1, to.getZ() + .5);
            Look.show(p, Look.at(Look.GATED, p.position()).yaw(p.getYRot()).n(1));
            l.playSound(null, to, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1, .8f);
            return 26 - 6 * level;
        }
        Quests.note(p, "chort.no_target");
        return 0;
    }

    /** Вогонь, лава, багаття, свічка чи смолоскип неподалік. */
    private static BlockPos flame(ServerLevel l, BlockPos c, int r) {
        for (BlockPos at : BlockPos.withinManhattan(c, r, r, r)) {
            BlockState b = l.getBlockState(at);
            if (b.is(BlockTags.FIRE) || b.is(Blocks.LAVA) || b.is(BlockTags.CAMPFIRES) && b.getValue(CampfireBlock.LIT) || b.is(Blocks.TORCH) || b.is(Blocks.MAGMA_BLOCK)) return at.immutable();
        }
        return null;
    }

    // ── квести ─────────────────────────────────────────────────────────────

    private static void alarm(Run r) {
        for (Mob m : r.l().getEntitiesOfClass(Mob.class, r.p.getBoundingBox().inflate(24), m -> m instanceof AbstractPiglin && m.getTarget() == r.p)) { Look.show(r.p, Look.at(Look.ALARM, m.position())); m.setTarget(null); r.broken("alarm"); return; }
        eyes(r);
    }

    /** Око над кожним пігліном поблизу: спить, шукає, бачить. Показуємо лише тому, хто краде. */
    private static void eyes(Run r) {
        Look.tell(r.p, r.l().getEntitiesOfClass(Mob.class, r.p.getBoundingBox().inflate(32), m -> m instanceof AbstractPiglin).stream()
                .map(m -> Look.on(Look.GAZER, m).n(m.getTarget() == r.p ? 2 : m.distanceTo(r.p) < 12 && m.hasLineOfSight(r.p) ? 1 : 0)).toList());
    }
}
