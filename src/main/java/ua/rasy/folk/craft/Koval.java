package ua.rasy.folk.craft;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Коваль: підгірський майстер. */
public final class Koval extends Folk {
    private static final Foe MONSTER = Foe.of("Незеритову потвору", "Спустошувача", "cataclysm:netherite_monstrosity", "minecraft:ravager");
    public static final Koval KIN = new Koval();
    public final Skill HAND = skill("HAND", 1, 3), SWING = skill("SWING", 2, 3), SLEDGE = action("SLEDGE", 3, 3), EYES = skill("EYES", 3, 1), HARDEN = skill("HARDEN", 4, 3), MASTER = skill("MASTER", 5, 1),
            VEIN = action("VEIN", 5, 3), PLATE = skill("PLATE", 5, 1);
    private static final String OWN = "rasy_forged";

    private static BlockState mark() { return Rasy.MARK.get().defaultBlockState(); }

    private Koval() {
        super(10, "koval");
        flaw("slow", "generic.movement_speed", PART, ALWAYS, -.1);
        flaw("short", "player.block_interaction_range", ADD, ALWAYS, -.5);
        flaw("short2", "player.entity_interaction_range", ADD, ALWAYS, -.5);
        for (int n = 1; n <= 4; n++) { int k = n; flaw("harden" + n, "generic.armor_toughness", ADD, p -> Quests.level(p, KIN.HARDEN) > 0 && worn(p) >= k, 1); }
        gift(HARDEN, "generic.armor_toughness", ADD, p -> worn(p) > 0, 0, 1, 2);
        gift(PLATE, "generic.armor", ADD, 6);

        trail(1).from(Level.OVERWORLD).add(0, new Need(1, r -> r.p.getInventory().hasAnyMatching(s -> s.is(Items.IRON_PICKAXE)))).add(1, new Bug());
        trail(2).from(Level.OVERWORLD).add(0, new Blades());
        trail(3).from(Level.OVERWORLD).add(0, new Need(1, r -> r.p.getInventory().hasAnyMatching(s -> pick(r, s)))).add(1, new Rubble());
        trail(4).from(Level.NETHER)
                .add(0, new Marks(4, Marks.How.CLICK, "", Koval::mark, () -> Blocks.AIR.defaultBlockState()).spread(20, 46).oneByOne().glow(ParticleTypes.FLAME)
                        .drawn(r -> { int i = 0; for (var c : Marks.all(r)) { if (c.getInt("lit") == 0) Look.show(r.p, Look.at(Look.SCRAP, BlockPos.of(c.getLong("p"))).n(i)); i++; } })
                        .shown((r, i) -> { if (i > 0) Hold.foes(r, 1 + i, i % 2 == 0 ? "minecraft:wither_skeleton" : "minecraft:blaze"); })
                        .done((r, i) -> Look.show(r.p, Look.on(Look.STEAL, r.p).n(8 + i))))
                .add(1, new Ember(Look.FORGE, 300, 30, 80, 60, s -> s.is(ItemTags.COALS) || s.is(Items.BLAZE_ROD) || s.is(Items.BLAZE_POWDER), (r, i) -> {
                    Hold.foes(r, 2 + i / 3, "minecraft:wither_skeleton");
                    if (i % 2 == 1) Hold.foes(r, 2, "minecraft:magma_cube");
                }));
        trail(5).add(0, new Slay(MONSTER, Foe.of("Візера", "Древнього вартового", "minecraft:wither", "minecraft:elder_guardian"), Foe.of("Дракона Енду", "Вардена", "minecraft:ender_dragon", "minecraft:warden")) {
            @Override protected void second(Run r) { Look.show(r.p, Look.on(Look.TEMPER, r.p).n(r.s().getInt("hot"))); }
            /** Удар боса гартує наступну частину броні; усі чотири — і до кінця бою вона твердіша. */
            @Override protected void hurt(Run r, net.minecraft.world.damagesource.DamageSource s, float amount) {
                if (s.getEntity() == null || !bosses().contains(Quests.id(s.getEntity())) || r.p.tickCount - r.s().getInt("last") < 200 && r.s().contains("last")) return;
                int hot = r.s().getInt("hot");
                if (hot >= 4) return;
                r.s().putInt("hot", hot + 1); r.s().putInt("last", r.p.tickCount);
                Look.show(r.p, Look.on(Look.TEMPER, r.p).n(hot + 1), Look.on(Look.FORGED, r.p).n(hot + 1));
                r.say("tempered", hot + 1);
                if (hot + 1 == 4) r.effect(MobEffects.DAMAGE_RESISTANCE, 1800, 0);
            }
        }.deadly().rules(Rule.blow("own_work", (p, s) -> own(p.getMainHandItem()) || !Folks.spell(s).isEmpty() && RacialSpells.isRacial(Folks.spell(s)))));
    }

    private static boolean pick(Run r, ItemStack s) {
        var e = r.p.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        return s.is(ItemTags.PICKAXES) && s.getEnchantmentLevel(e.getHolderOrThrow(Enchantments.EFFICIENCY)) >= 5 && s.getEnchantmentLevel(e.getHolderOrThrow(Enchantments.FORTUNE)) >= 3 && s.getEnchantmentLevel(e.getHolderOrThrow(Enchantments.UNBREAKING)) >= 3;
    }

    // ── своя робота ────────────────────────────────────────────────────────

    public static boolean own(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBoolean(OWN); }
    private static int worn(ServerPlayer p) { int n = 0; for (ItemStack s : p.getArmorSlots()) if (own(s)) n++; return n; }

    @Override
    public void made(ServerPlayer p, int tier, ItemStack s) {
        int l = Quests.level(p, HAND);
        if (l == 0 || !s.isDamageableItem()) return;
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putBoolean(OWN, true));
        s.set(DataComponents.MAX_DAMAGE, (int) (s.getMaxDamage() * (1 + .25 * l)));
        s.set(DataComponents.LORE, new ItemLore(List.of(Rasy.t("koval.forged", p.getDisplayName()).withStyle(net.minecraft.ChatFormatting.GOLD))));
    }

    @Override
    public void live(ServerPlayer p, int tier) {
        if (Quests.level(p, EYES) > 0) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, false, false, false));
        if (Quests.level(p, MASTER) > 0) for (int i = 0; i < p.getInventory().getContainerSize(); i++) { ItemStack s = p.getInventory().getItem(i); if (s.isDamaged() && own(s)) s.setDamageValue(0); }
    }

    /** Кожен третій удар оглушує й збиває щит. Замах зброєю зачіпає кількох, але рахується один раз. */
    @Override
    public void strike(ServerPlayer p, int tier, LivingEntity to, LivingIncomingDamageEvent e) {
        int l = Quests.level(p, SWING);
        if (l == 0 || !melee(e)) return;
        var d = Quests.data(p);
        long now = p.level().getGameTime();
        if (now - d.getLong("swing_at") < 8 && now >= d.getLong("swing_at")) return;
        d.putLong("swing_at", now);
        int n = d.getInt("swing") + 1;
        d.putInt("swing", n % 3);
        if (n < 3) return;
        if (to.isBlocking()) { if (to instanceof Player o) o.getCooldowns().addCooldown(o.getUseItem().getItem(), 100); to.stopUsingItem(); }
        e.setAmount(e.getAmount() * (1.15f + .1f * l));
        stun(p, to, 10 + 10 * l);
        p.serverLevel().playSound(null, to.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, .6f, 1.5f);
    }

    /** Куди дивиться гравець: ворог біля прицілу або блок. */
    private static Vec3 aim(ServerPlayer p, double far) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity best = null;
        double near = .97;
        for (LivingEntity e : foes(p, eye, far)) { double k = e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look); if (k > near && p.hasLineOfSight(e)) { near = k; best = e; } }
        if (best != null) return best.position();
        return p.pick(far, 1, false) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK ? h.getLocation() : null;
    }

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        ServerLevel l = p.serverLevel();
        if (s == SLEDGE) {
            Vec3 at = aim(p, 16);
            if (at == null) { Quests.note(p, "koval.no_spot"); return 0; }
            p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
            Look.show(p, Look.at(Look.HAMMER, at).n(FALLS).yaw(p.getYRot()));
            after(p, FALLS, () -> { for (LivingEntity e : foes(p, at, 3)) { hit(p, e, 5 + 3 * level); stun(p, e, 20 + 10 * level); loosen(p, e, 3, 120); loosen(p, e, 3, 120); } });
            return 16 - 2 * level;
        }
        List<LivingEntity> all = foes(p, p.position(), 7 + level);
        if (all.isEmpty()) { Quests.note(p, "koval.no_foes"); return 0; }
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        Look.show(p, Look.at(Look.FORGED, p.position().add(p.getForward().multiply(1, 0, 1).normalize().scale(2.4))));
        l.playSound(null, p.blockPosition(), SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS, 1.2f, .7f);
        for (LivingEntity e : all) {                                  // хвиля: до дальших доходить пізніше
            int wait = 4 + (int) (e.distanceTo(p) * 1.2);
            Look.show(p, Look.at(Look.ORE, e.position()).n(wait | p.getRandom().nextInt(4) << 8).v(e.getBbHeight(), 0));
            after(p, wait, () -> {
                if (!e.isAlive() || !hit(p, e, 6 + 4 * level)) return;
                e.setDeltaMovement(e.getDeltaMovement().multiply(.3, 0, .3).add(0, .6 * (1 - e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE)), 0));
                e.hurtMarked = true;
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2), p);
            });
        }
        return 46 - 6 * level;
    }
    /** За скільки тактів падає примарна кувалда. */
    private static final int FALLS = 12;

    // ── квести ─────────────────────────────────────────────────────────────

    /** I. Гроттол із зорею на спині: тікає, закопується, боїться лише залізної кирки. */
    private static final class Bug extends Duel {
        Bug() {
            super(Foe.of("", "", "minecraft:silverfish"), 30, 0, "bug");
            dress((r, m) -> {
                Run.set(m, net.minecraft.world.entity.ai.attributes.Attributes.SCALE, 2);
                Run.set(m, net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, .33);
                m.goalSelector.removeAllGoals(g -> true); m.targetSelector.removeAllGoals(g -> true);
                m.goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.AvoidEntityGoal<>((PathfinderMob) m, Player.class, 14, 1.2, 1.5));
                m.goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.RandomStrollGoal((PathfinderMob) m, 1));
            });
            each((r, m) -> {
                m.setTarget(null);
                int t = r.s().getInt("dig") + 1;
                if (t >= 45) {                                       // закопався й виліз в іншому кутку
                    t = 0;
                    Look.show(r.p, Look.at(Look.CRASH, m.position()));
                    var at = Site.near(r.l(), m.blockPosition(), 8, 16, r.p.getRandom()).getBottomCenter();
                    m.teleportTo(at.x, at.y, at.z);
                    r.note("koval.dug");
                }
                r.s().putInt("dig", t);
                Look.show(r.p, Look.on(Look.BUG, m).v(1 - m.getHealth() / m.getMaxHealth(), Math.max(0, (t - 38) / 7.0)));
            });
            rules(Rule.blow("iron_pick", (p, s) -> p.getMainHandItem().is(ItemTags.PICKAXES)));
        }
    }

    /** II. Горн, ковадло й корито. Метал сам показує тепло; витягни помаранчевим, тричі вдар, загартуй. */
    private static final class Blades extends Stage {
        static final int HEAT = 160, ORANGE = 88, HOT = 116;

        @Override protected void begin(Run r) {
            BlockPos c = Site.room(r.l(), r.p.blockPosition(), 7, 3, 3, r.p.getRandom());
            r.s().putLong("c", c.asLong());
            for (int i = 0; i < 3; i++) r.place(spot(r, i), mark());
            show(r);
        }
        static BlockPos spot(Run r, int i) { return BlockPos.of(r.s().getLong("c")).offset(3 * i, 0, 1); }

        /** Крок: 0 чекає злиток, 1 гріється, 2 на ковадлі, 3 у корито. */
        private void show(Run r) {
            int at = r.s().getInt("at"), t = r.s().getInt("t");
            Look.show(r.p, Look.at(Look.HEARTH, spot(r, 0)).n(at == 1 ? HEAT : 0).v(have(r) / 5.0, 0).age(t), Look.at(Look.ANVIL, spot(r, 1)).n(at == 2 ? 1 + r.s().getInt("hits") : 0).v(at == 2 ? 1 - r.s().getInt("cool") / 200.0 : 0, 0).age(t),
                    Look.at(Look.TROUGH, spot(r, 2)).n(at == 3 ? 1 : 0));
        }
        @Override protected void tick(Run r) {
            int at = r.s().getInt("at");
            if (at == 0) return;
            r.s().putInt("t", r.s().getInt("t") + 1);
            if (at == 1 && r.s().getInt("t") >= HEAT) spoil(r, "burnt");
            if (at >= 2) { r.s().putInt("cool", r.s().getInt("cool") + 1); if (r.s().getInt("cool") >= 200) spoil(r, "chilled"); }
        }
        @Override protected void second(Run r) { show(r); }
        private void spoil(Run r, String why) { to(r, 0); r.note("koval." + why); r.sound(SoundEvents.ITEM_BREAK, .8f); Look.show(r.p, Look.at(Look.QUENCH, spot(r, 0)).v(1, 0)); show(r); }
        private static void to(Run r, int at) { r.s().putInt("at", at); r.s().putInt("t", 0); r.s().putInt("cool", 0); r.s().putInt("hits", 0); }

        @Override protected boolean click(Run r, BlockPos b, ItemStack held) {
            int i = b.equals(spot(r, 0)) ? 0 : b.equals(spot(r, 1)) ? 1 : b.equals(spot(r, 2)) ? 2 : -1, at = r.s().getInt("at"), t = r.s().getInt("t");
            if (i < 0) return false;
            if (at == 0) {
                if (i != 0) return true;
                if (!held.is(Items.IRON_INGOT)) { r.note("koval.need_iron"); return true; }
                held.consume(1, r.p);
                to(r, 1);
                r.l().playSound(null, b, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1, .7f);
            } else if (at == 1 && i == 0) {
                if (t < ORANGE) { r.note("koval.cold"); return true; }
                if (t > HOT) { spoil(r, "burnt"); return true; }
                to(r, 2);
                r.sound(SoundEvents.ARMOR_EQUIP_IRON.value(), 1);
            } else if (at == 2 && i == 1) {
                if (t < 10) return true;
                r.s().putInt("t", 0);
                r.s().putInt("hits", r.s().getInt("hits") + 1);
                r.l().playSound(null, b, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, .8f, 1.2f + .15f * r.s().getInt("hits"));
                Look.show(r.p, Look.at(Look.FORGED, b));
                if (r.s().getInt("hits") >= 3) { int cool = r.s().getInt("cool"); to(r, 3); r.s().putInt("cool", cool); }
            } else if (at == 3 && i == 2) {
                to(r, 0);
                r.s().putInt("n", have(r) + 1);
                r.l().playSound(null, b, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 1, 1);
                Look.show(r.p, Look.at(Look.QUENCH, b));
                if (have(r) >= 5) { r.next(); return true; }
            }
            show(r);
            return true;
        }
        @Override protected net.minecraft.network.chat.Component hint(Run r) { return r.text("step" + r.s().getInt("at")); }
        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 5; }
    }

    /** III. Завал на поверхні: курган каміння, а в ньому порожнина з шахтарями. Каміння осідає, тож прохід засипає. */
    private static final class Rubble extends Stage {
        Rubble() { within(180); soft(); }

        @Override protected void begin(Run r) {
            BlockPos c = null;
            for (int t = 0; t < 30 && c == null; t++) { BlockPos at = Site.near(r.l(), r.p.blockPosition(), 14, 26, r.p.getRandom()); if (at.distSqr(r.p.blockPosition()) > 100) c = at; }
            if (c == null) { r.fail("room"); return; }
            r.s().putLong("c", c.asLong());
            for (BlockPos b : BlockPos.betweenClosed(c.offset(-7, -1, -7), c.offset(7, 7, 7))) {
                double d = Math.sqrt(b.distSqr(c) + (b.getY() - c.getY()) * .4);
                if (d > 7.4 || d < 2.3 || !Site.free(r.l(), b)) continue;
                r.place(b.immutable(), (r.p.getRandom().nextInt(4) == 0 ? Blocks.TUFF : r.p.getRandom().nextInt(3) == 0 ? Blocks.ANDESITE : r.p.getRandom().nextInt(6) == 0 ? Blocks.DEEPSLATE : Blocks.COBBLESTONE).defaultBlockState());
            }
            for (int i = 0; i < 3; i++) { Mob v = r.spawn("minecraft:villager", c.offset(i - 1, 0, 0), 0, 0, r.text("miner" + i)); if (v != null) { v.setNoAi(true); v.setInvulnerable(true); } }
        }
        @Override protected boolean broke(Run r, BlockPos at) { r.l().levelEvent(2001, at, net.minecraft.world.level.block.Block.getId(r.l().getBlockState(at))); r.l().setBlock(at, Blocks.AIR.defaultBlockState(), 3); r.s().putLong("dug", at.asLong()); return false; }
        @Override protected void second(Run r) {
            if (!r.s().contains("c")) return;
            BlockPos c = goal(r);
            int left = r.s().getInt("left");
            Look.show(r.p, Look.at(Look.RUBBLE, c).v(left / 180.0, 0));
            if (left % 9 == 0) {                                      // десь над гравцем осідає каміння
                BlockPos b = r.p.blockPosition().relative(r.p.getDirection().getOpposite(), 2).above();
                if (r.placed(b) && r.l().getBlockState(b).isAir()) { r.l().setBlock(b, Blocks.COBBLESTONE.defaultBlockState(), 3); r.l().playSound(null, b, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 2, .6f); r.puff(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState()), b.getCenter(), 40, .5, .1); }
            }
            if (left % 3 == 0) r.l().playSound(null, c, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.NEUTRAL, 1.4f, 1.6f);
            if (r.p.distanceToSqr(c.getBottomCenter()) < 7) { r.sound(SoundEvents.VILLAGER_CELEBRATE, 1); r.next(); }
        }
        @Override protected BlockPos goal(Run r) { return r.s().contains("c") ? BlockPos.of(r.s().getLong("c")) : null; }
        @Override protected void end(Run r) { r.each(64, r::vanish); }
    }
}
