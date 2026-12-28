package ua.rasy.folk.magic;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Мольфар: карпатський чаклун грози. */
public final class Molfar extends Folk {
    public static final Molfar KIN = new Molfar();
    public final Skill SHOCK = spell("SHOCK", 1, "electrocute"), BREATH = skill("BREATH", 2, 3), BOLT = spell("BOLT", 3, "lightning_bolt"), LORE = skill("LORE", 3, 3),
            CHAIN = spell("CHAIN", 4, "chain_lightning"), ROD = skill("ROD", 4, 3), STORM = spell("STORM", 5, "thunderstorm"), WEATHER = action("WEATHER", 5, 3), WISDOM = skill("WISDOM", 5, 3);

    /** Скільки секунд тримає заряд стрижень і скільки є, щоб добігти до наступного. */
    private static final int KEEP = 20, RUN = 10;

    private static BlockState mark() { return Rasy.MARK.get().defaultBlockState(); }

    /** Громовідводи: заряд показують кільця, а в другому квесті видно, як близько блискавка. */
    private static void rods(Run r, boolean sky) {
        double near = sky ? 1 - r.s().getInt("clock") / (double) RUN : 0;
        Look.show(r.p, Marks.all(r).stream().map(c -> {
            int lit = c.getInt("lit");
            return Look.at(Look.ROD, BlockPos.of(c.getLong("p"))).v(sky ? Math.min(1, lit) : lit / (double) KEEP, lit == 0 ? near : 0);
        }).toList());
    }

    private Molfar() {
        super(2, "molfar");
        flaw("frail", "generic.max_health", ADD, ALWAYS, -8);
        gift(BREATH, "irons_spellbooks:max_mana", ADD, 50, 75, 100);
        gift(WISDOM, "irons_spellbooks:max_mana", ADD, 200, 250, 300);
        gift(LORE, "irons_spellbooks:spell_power", PART, .15, .2, .25);
        gift(WISDOM, "irons_spellbooks:spell_power", PART, .15, .2, .25);
        gift(ROD, "irons_spellbooks:mana_regen", PART, p -> p.level().isThundering(), 1);
        // посох Hazen 'n Stuff у руці підсилює грозу
        flaw("staff", "irons_spellbooks:lightning_spell_power", PART, p -> hazen(p.getMainHandItem()), .1);

        String shock = SHOCK.spell;
        trail(1).from(Level.OVERWORLD)
                .add(0, new Reach(40, 80, "@#minecraft:village"))
                .add(1, new Marks(3, Marks.How.SPELL, shock, Molfar::mark, Molfar::mark).away(44).spread(6, 13).keep(KEEP).glow(ParticleTypes.ELECTRIC_SPARK).drawn(r -> rods(r, false)));
        trail(2).from(Level.OVERWORLD)
                .add(0, new Need(3, r -> r.p.getY() >= 140 && r.p.onGround() && r.l().canSeeSky(r.p.blockPosition())).count(r -> (int) Math.min(140, Math.max(0, r.p.getY())), r -> 140))
                .add(1, new Marks(3, Marks.How.STAND, "", Molfar::mark, Molfar::mark).spread(14, 26).oneByOne().each(RUN).glow(ParticleTypes.ELECTRIC_SPARK).drawn(r -> rods(r, true))
                        .second(Molfar::thunder).done(Molfar::strike).soft());
        trail(3).add(0, new Slay(Foe.of("Верховного заклинача", "Заклинача", "irons_spellbooks:archevoker", "minecraft:evoker")).deadly().rules(Rule.RACIAL, Rule.NO_ARMOR));
        trail(4).from(Level.OVERWORLD)
                .add(0, new Altars())
                .add(1, new Slay(Foe.of("Короля-небіжчика", "Візера", "irons_spellbooks:dead_king", "minecraft:wither")).deadly());
        trail(5).add(0, new Slay(Foe.of("Ліча", "Короля-небіжчика", "twilightforest:lich", "irons_spellbooks:dead_king", "minecraft:wither"),
                Foe.of("Тироса", "Візера", "irons_spellbooks:fire_boss", "minecraft:wither"), Foe.of("", "", "minecraft:ender_dragon")).deadly().rules(Rule.blow("racial_staff", Molfar::ownMagic)));
    }

    private static boolean hazen(ItemStack s) { return !s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals("hazennstuff"); }

    /** Расова магія або закляття з одного посоха Hazen 'n Stuff: того, яким ударено вперше. */
    private static boolean ownMagic(ServerPlayer p, DamageSource s) {
        if (Rule.RACIAL.blow().test(p, s)) return true;
        ItemStack held = p.getMainHandItem();
        if (Folks.spell(s).isEmpty() || !hazen(held)) return false;
        CompoundTag t = Quests.data(p).getCompound("t");
        String id = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
        if (!t.contains("staff")) t.putString("staff", id);
        return t.getString("staff").equals(id);
    }

    private static void thunder(Run r) { if (!r.l().isThundering()) r.l().setWeatherParameters(0, 2400, true, true); }

    /** Громовідвід ловить блискавку тієї ж миті, як гравець добіг. */
    private static void strike(Run r, int i) {
        var b = EntityType.LIGHTNING_BOLT.create(r.l());
        b.setVisualOnly(true);
        b.moveTo(BlockPos.of(Marks.all(r).get(i).getLong("p")).getBottomCenter());
        r.l().addFreshEntity(b);
        Look.show(r.p, Look.at(Look.FLASH, b.position()));
    }

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        ServerLevel l = p.server.overworld();
        if (p.level().dimension() != Level.OVERWORLD) { Quests.note(p, "overworld_only"); return 0; }
        if (l.isThundering()) l.setWeatherParameters(12000, 0, false, false); else l.setWeatherParameters(0, 6000, true, true);
        p.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY(1), p.getZ(), 80, .6, 1.4, .6, .4);
        p.playNotifySound(SoundEvents.LIGHTNING_BOLT_THUNDER, net.minecraft.sounds.SoundSource.PLAYERS, .7f, 1);
        return new int[]{600, 420, 240}[level - 1];
    }

    @Override
    public void harm(ServerPlayer p, int tier, LivingIncomingDamageEvent e) {
        int rod = Quests.level(p, ROD);
        if (rod == 0 || !e.getSource().is(DamageTypeTags.IS_LIGHTNING)) return;
        e.setCanceled(true);
        p.clearFire();
        if (rod > 1) MagicData.getPlayerMagicData(p).addMana(50 * (rod - 1));
    }
}
