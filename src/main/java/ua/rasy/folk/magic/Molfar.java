package ua.rasy.folk.magic;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import java.util.*;
import java.util.concurrent.CompletableFuture;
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

    /** IV. Чотири вівтарі в чотирьох біомах; порядок ховається в загадках. */
    private static final class Altars extends Stage {
        private static final List<List<String>> HOMES = List.of(List.of("terralith:volcanic_crater", "terralith:volcanic_peaks", "minecraft:badlands", "minecraft:desert"),
                List.of("terralith:frozen_cliffs", "minecraft:frozen_peaks", "minecraft:snowy_slopes", "minecraft:snowy_plains"),
                List.of("terralith:windswept_spires", "minecraft:windswept_hills", "minecraft:windswept_forest", "minecraft:savanna"),
                List.of("terralith:amethyst_canyon", "minecraft:jagged_peaks", "minecraft:meadow", "minecraft:dark_forest"));
        private static final Map<UUID, CompletableFuture<Optional<BlockPos>>> SEEK = new HashMap<>();
        /** Нота кожної стихії: правильний порядок складається в мотив. */
        private static final float[] NOTE = {.75f, 1, 1.25f, 1.5f};
        private static final ParticleOptions[] SIGN = {ParticleTypes.FLAME, ParticleTypes.SNOWFLAKE, ParticleTypes.CLOUD, ParticleTypes.WITCH};

        @Override
        protected void begin(Run r) {
            SEEK.remove(r.p.getUUID());
            List<Integer> o = new ArrayList<>(List.of(0, 1, 2, 3));
            Collections.shuffle(o, new Random(r.p.getRandom().nextLong()));
            r.s().putIntArray("order", o);
        }

        private static int[] order(Run r) { return r.s().getIntArray("order"); }

        @Override
        protected void second(Run r) {
            if (r.l().dimension() != Level.OVERWORLD) return;
            look(r);
            for (int i = 0; i < 4; i++) if (!r.s().contains("a" + i)) {
                var f = SEEK.get(r.p.getUUID());
                if (f == null) SEEK.put(r.p.getUUID(), Site.biome(r.l(), r.p.blockPosition(), RasyConfig.SEARCH.get(), HOMES.get(i)));
                else if (f.isDone()) {
                    SEEK.remove(r.p.getUUID());
                    double a = i * Math.PI / 2;
                    r.s().putLong("a" + i, (f.isCompletedExceptionally() ? Optional.<BlockPos>empty() : f.join()).orElse(r.p.blockPosition().offset((int) (Math.cos(a) * 600), 0, (int) (Math.sin(a) * 600))).asLong());
                    if (i == 3) map(r);
                }
                return;
            }
            if (r.p.tickCount / 20 % 120 == 0) map(r);
            for (int i = 0; i < 4; i++) {
                BlockPos at = at(r, i);
                if (far(r, at) > 40 || !r.l().isLoaded(at)) continue;
                if (!r.s().getBoolean("b" + i)) {
                    BlockPos put = Site.near(r.l(), r.p.blockPosition(), 6, 12, r.p.getRandom());
                    r.s().putLong("a" + i, put.asLong());
                    r.s().putBoolean("b" + i, true);
                    r.place(put, mark());
                    r.l().playSound(null, put, SoundEvents.DEEPSLATE_BRICKS_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 2, .5f);
                    look(r);
                } else r.beacon(SIGN[i], at, 24);
            }
        }

        /** Вівтарі поруч і знаки на небі над найближчим із них: порядок бачить лише той, хто виконує квест. */
        private static void look(Run r) {
            List<Look> all = new ArrayList<>();
            BlockPos best = null;
            for (int i = 0; i < 4; i++) if (r.s().getBoolean("b" + i) && far(r, at(r, i)) < 90) {
                all.add(Look.at(Look.ALTAR, at(r, i)).n(i).v(lit(r, i) ? 1 : 0, 0));
                if (best == null || far(r, at(r, i)) < far(r, best)) best = at(r, i);
            }
            Look.show(r.p, all);
            if (best != null) Look.tell(r.p, List.of(Look.at(Look.SIGNS, best).n(pack(r))));
        }

        private static boolean lit(Run r, int i) { for (int n = 0; n < r.s().getInt("n"); n++) if (order(r)[n] == i) return true; return false; }
        private static int pack(Run r) { int[] o = order(r); return o[0] | o[1] << 2 | o[2] << 4 | o[3] << 6 | r.s().getInt("n") << 8; }

        private static BlockPos at(Run r, int i) { return BlockPos.of(r.s().getLong("a" + i)); }
        private static double far(Run r, BlockPos at) { return Math.hypot(at.getX() - r.p.getX(), at.getZ() - r.p.getZ()); }

        private static void map(Run r) {
            for (int i = 0; i < 4; i++) { BlockPos at = at(r, i); r.p.sendSystemMessage(r.text("altar." + i, at.getX(), at.getZ(), (int) far(r, at)).withStyle(net.minecraft.ChatFormatting.AQUA)); }
        }

        @Override
        protected boolean click(Run r, BlockPos at, ItemStack held) {
            for (int i = 0; i < 4; i++) if (r.s().getBoolean("b" + i) && at(r, i).equals(at)) {
                int n = r.s().getInt("n");
                if (order(r)[n] != i) {
                    Look.show(r.p, Look.at(Look.WAVE, at).n(pack(r) & 255));
                    r.s().putInt("n", 0);
                    r.note("wrong_order");
                    r.sound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), .53f);
                    r.sound(SoundEvents.SHIELD_BREAK, .6f);
                    look(r);
                    return true;
                }
                r.s().putInt("n", n + 1);
                thunder(r);
                r.puff(SIGN[i], at.getCenter(), 60, .5, .1);
                r.sound(SoundEvents.NOTE_BLOCK_BELL.value(), NOTE[i]);
                r.sound(SoundEvents.GRINDSTONE_USE, .5f);
                Look.show(r.p, Look.at(Look.FLY, at).n(i));
                look(r);
                if (n == 3) r.next();
                return true;
            }
            return false;
        }

        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 4; }
        @Override protected net.minecraft.network.chat.Component hint(Run r) { return r.s().contains("a3") ? r.text("riddle." + order(r)[Math.min(3, have(r))]) : Rasy.t("hint.seeking"); }
        @Override protected void end(Run r) { SEEK.remove(r.p.getUUID()); }
    }
}
