package ua.rasy.folk.magic;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Вовкулака: удень людина, уночі звір. */
public final class Vovkulaka extends Folk {
    private static final Foe HUNTER = Foe.of("", "", "irons_spellbooks:magehunter_vindicator", "minecraft:vindicator");
    public static final Vovkulaka KIN = new Vovkulaka();
    public final Skill BEAST = skill("BEAST", 1, 3), FORM = action("FORM", 2, 3), SENSE = skill("SENSE", 2, 3), CHARGE = spell("CHARGE", 3, "charge"), HIDE = skill("HIDE", 3, 3),
            HOWL = action("HOWL", 4, 3), FREE = skill("FREE", 5, 1), FANGS = skill("FANGS", 5, 3), HEAL = skill("HEAL", 5, 3);

    private Vovkulaka() {
        super(3, "vovkulaka");
        gift(BEAST, "generic.attack_damage", ADD, this::beast, 1, 1.5, 2);
        gift(BEAST, "generic.movement_speed", PART, this::beast, .1, .15, .2);
        gift(FORM, "generic.movement_speed", PART, this::formed, .15, .2, .25);
        gift(FORM, "generic.attack_damage", ADD, this::formed, 2, 3, 4);
        gift(FORM, "generic.jump_strength", PART, this::formed, .2);
        gift(HIDE, "generic.max_health", ADD, this::beast, 4, 6, 8);
        gift(FANGS, "generic.attack_damage", ADD, this::beast, 4, 5, 6);
        flaw("moon", "generic.attack_damage", ADD, p -> fullMoon(p.level()), 0, 0, 0, 0, 6);
        flaw("moon", "generic.movement_speed", PART, p -> fullMoon(p.level()), 0, 0, 0, 0, .1);
        flaw("killer", "generic.attack_damage", ADD, p -> beast(p) && Quests.data(p).getString("alpha").equals("killed"), 1);

        trail(1).from(Level.OVERWORLD).night()
                .add(0, new Marks(1, Marks.How.STAND, "", () -> MARK(), () -> MARK()).spread(28, 50).hidden().drawn(r -> Marks.all(r).forEach(c -> Look.show(r.p, Look.at(Look.STUMP, BlockPos.of(c.getLong("p"))))))
                        .second(Vovkulaka::call).done((r, i) -> r.m.putLong("stump", Marks.all(r).get(0).getLong("p"))))
                .add(1, new Stump().rules(Rule.FISTS));
        trail(2).from(Level.OVERWORLD).night()
                .add(0, new Reach(16, 300, "terralith:siberian_taiga", "terralith:siberian_grove", "minecraft:snowy_taiga", "minecraft:snowy_plains", "minecraft:grove"))
                .add(1, new Clues());
        trail(3).add(0, new Alpha().deadly().rules(Rule.FISTS, Rule.NO_ARMOR));
        trail(4).from(Level.OVERWORLD).when("full_moon_only", p -> fullMoon(p.level()))
                .add(0, new Hold(600, 30, Vovkulaka::party) {
                    @Override protected void second(Run r) { super.second(r); Look.show(r.p, r.mine(64).stream().map(m -> Look.on(Look.HUNTER, m).n(1)).toList()); }
                    @Override protected void died(Run r, LivingEntity dead, Entity killer) { if (dead instanceof AbstractVillager && dead.distanceToSqr(r.p) < 4096) r.fail("villager"); }
                }.deadly())
                .add(1, new Duel(HUNTER, 140, 10, "leader").with(2, "irons_spellbooks:priest").each(Vovkulaka::priests).deadly()
                        // удар по священнику рве нитку лікування на три секунди
                        .onDealt((r, to) -> { if (r.s().hasUUID("foe") && !to.getUUID().equals(r.s().getUUID("foe"))) { r.s().putInt("cut", 3); Look.show(r.p, Look.at(Look.SNAP, to.position())); } }));
        trail(5).add(0, new Slay(Foe.of("Фростмо", "Спустошувача", "mowziesmobs:frostmaw", "minecraft:ravager"), Foe.of("Альфа-єті", "Древнього вартового", "twilightforest:alpha_yeti", "minecraft:elder_guardian"),
                Foe.of("", "", "minecraft:warden")).rules(Rule.NO_ARMOR, Rule.keep("beast_form", this::formed)).within(9600));
    }

    private static BlockState MARK() { return Rasy.MARK.get().defaultBlockState(); }

    /** Хвиля мисливців: перед нею з того ж боку гуде ріг. */
    private static void party(Run r, int i) {
        Hold.foes(r, 2 + i / 5, i % 3 == 2 ? HUNTER.id() : "minecraft:pillager");
        r.mine(24).stream().max(Comparator.comparingInt(Entity::getId)).ifPresent(m -> r.l().playSound(null, m.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 8, 1.2f));
    }

    public static boolean fullMoon(Level l) { return l.dimension() == Level.OVERWORLD && Quests.night(l) && l.getMoonPhase() == 0; }

    /** Чи прокинувся звір: уночі, а з V ступеня завжди. */
    private boolean beast(ServerPlayer p) { return Quests.night(p.server.overworld()) || Quests.level(p, FREE) > 0; }

    private boolean formed(ServerPlayer p) { return on(p, FORM) && beast(p); }

    @Override
    public boolean allowed(ServerPlayer p, Skill s) {
        if (beast(p)) return true;
        p.displayClientMessage(Rasy.t("vovkulaka.day").withStyle(net.minecraft.ChatFormatting.GRAY), true);
        return false;
    }

    @Override
    public void body(ServerPlayer p, int tier) {
        super.body(p, tier);
        if (tier == 0) return;
        if (on(p, FORM) && !beast(p)) run(p, FORM, 0);
        power(p, "wolf_shape", formed(p));
        levels(p, "sense", 3, beast(p) ? Quests.level(p, SENSE) : 0);
    }

    @Override
    public void live(ServerPlayer p, int tier) {
        if (!p.isAlive()) return;
        int heal = Quests.level(p, HEAL);
        if (heal > 0 && beast(p) && p.tickCount / 20 % (5 - heal) == 0) p.heal(1);
        if (fullMoon(p.level()) && !p.isCreative()) for (EquipmentSlot s : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            ItemStack a = p.getItemBySlot(s);
            if (!(a.getItem() instanceof ArmorItem)) continue;
            p.setItemSlot(s, ItemStack.EMPTY);
            if (!p.getInventory().add(a)) p.drop(a, false);
            p.displayClientMessage(Rasy.t("vovkulaka.moon").withStyle(net.minecraft.ChatFormatting.GOLD), true);
        }
        WOLVES.removeIf(w -> { if (w.isRemoved()) return true; if (w.level().getGameTime() < w.getPersistentData().getLong("rasy_until")) return false; w.discard(); return true; });
    }

    private static final Set<Wolf> WOLVES = new HashSet<>();

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        ServerLevel l = p.serverLevel();
        if (s == FORM) {
            run(p, FORM, on(p, FORM) ? 0 : 36000);
            Look.show(p, Look.on(Look.MORPH, p));
            l.playSound(null, p.blockPosition(), SoundEvents.WOLF_GROWL, SoundSource.PLAYERS, 1, .7f);
            return 2;
        }
        l.playSound(null, p.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.PLAYERS, 3, .9f);
        for (Player o : l.getEntitiesOfClass(Player.class, p.getBoundingBox().inflate(20), o -> o == p || o.getTeam() == p.getTeam())) o.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400 + 100 * level, 0));
        for (int i = 0; i < (Quests.data(p).getString("alpha").equals("spared") ? 4 : 3); i++) {
            Wolf w = EntityType.WOLF.create(l);
            w.moveTo(Site.near(l, p.blockPosition(), 2, 4, p.getRandom()).getBottomCenter());
            w.tame(p);
            Run.set(w, net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, 4 + 2 * level);
            w.getPersistentData().putLong("rasy_until", l.getGameTime() + 1200);
            l.addFreshEntity(w);
            WOLVES.add(w);
        }
        return new int[]{180, 150, 120}[level - 1];
    }

    // ── квести ─────────────────────────────────────────────────────────────

    /** Виття з боку пенька: що ближче, то гучніше. */
    private static void call(Run r) {
        Vec3 to = BlockPos.of(Marks.all(r).get(0).getLong("p")).getCenter(), eye = r.p.getEyePosition();
        double far = to.distanceTo(eye);
        if (r.p.tickCount / 20 % 4 == 0) {
            Vec3 at = eye.add(to.subtract(eye).normalize().scale(6));
            r.p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.WOLF_HOWL), SoundSource.NEUTRAL, at.x, at.y, at.z, (float) Math.max(.25, 1.6 - far / 36), 1, r.l().random.nextLong()));
        }
    }

    private static void priests(Run r, Mob m) {
        long n = r.mine(32).stream().filter(o -> o != m).count();
        List<Look> all = new ArrayList<>(List.of(Look.on(Look.HUNTER, m).n(3)));
        int cut = r.s().getInt("cut");
        r.s().putInt("cut", Math.max(0, cut - 1));
        for (Mob o : r.mine(32)) if (o != m) { all.add(Look.on(Look.HUNTER, o).n(1)); if (cut == 0) all.add(Look.on(Look.THREAD, o).n(m.getId())); }
        Look.show(r.p, all);
        if (cut == 0 && n > 0 && m.getHealth() < m.getMaxHealth()) { m.heal(1.5f * n); }
    }

    /** I. Тричі торкнутися меча в пеньку, щоразу здолавши привида. */
    private static final class Stump extends Stage {
        private static BlockPos at(Run r) { return BlockPos.of(r.m.getLong("stump")); }

        @Override
        protected void begin(Run r) {
            r.place(at(r), MARK());
            look(r);
        }

        private static void look(Run r) {
            Look.show(r.p, Look.at(Look.STUMP, at(r)).n(r.s().getInt("n")));
            if (r.entity("w") instanceof Mob w) Look.show(r.p, Look.on(Look.GHOST, w).n(r.s().getInt("n")));
        }

        @Override protected void second(Run r) {
            if (!Quests.night(r.l())) { r.fail("dawn"); return; }
            look(r);
            if (r.s().hasUUID("w") && r.entity("w") == null) r.s().remove("w");
        }

        @Override
        protected boolean click(Run r, BlockPos b, ItemStack held) {
            if (!b.equals(at(r))) return false;
            if (r.s().hasUUID("w")) { r.note("kill_first"); Look.show(r.p, Look.at(Look.CLANG, at(r)).v(1, 0)); return true; }
            int n = r.s().getInt("n");
            if (n >= 3) { Look.show(r.p, Look.at(Look.PULL, at(r)), Look.on(Look.PULL, r.p)); r.sound(SoundEvents.TRIDENT_RETURN, .7f); r.give(new ItemStack(Items.IRON_SWORD)); r.next(); return true; }
            Mob w = r.spawn("minecraft:wolf", Site.near(r.l(), at(r), 4, 7, r.p.getRandom()), 12 + 8 * n, 3 + n, r.text("ghost"));
            if (w == null) return true;
            w.setTarget(r.p);
            if (w instanceof NeutralMob u) { u.setPersistentAngerTarget(r.p.getUUID()); u.setRemainingPersistentAngerTime(6000); }
            r.s().putUUID("w", w.getUUID());
            Look.show(r.p, Look.at(Look.CLANG, at(r)), Look.at(Look.SMOKE, w.position()));
            look(r);
            r.sound(SoundEvents.WOLF_GROWL, .8f);
            return true;
        }

        @Override
        protected void died(Run r, LivingEntity dead, Entity killer) {
            if (!r.s().hasUUID("w") || !dead.getUUID().equals(r.s().getUUID("w"))) return;
            r.s().remove("w");
            r.s().putInt("n", r.s().getInt("n") + 1);
            Look.show(r.p, Look.at(Look.SMOKE, dead.position()), Look.at(Look.CLANG, at(r)));
            look(r);
        }

        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 3; }
        @Override protected BlockPos goal(Run r) { return at(r); }
        @Override protected net.minecraft.network.chat.Component hint(Run r) { return r.text(r.s().getInt("n") >= 3 ? "take" : r.s().hasUUID("w") ? "fight" : "h1"); }
    }

    /** II. Шість підказок: справжня має шерсть і сліди, хибна лише сліди. */
    private static final class Clues extends Stage {
        @Override protected void begin(Run r) { r.s().putDouble("a", r.p.getRandom().nextDouble() * Math.PI * 2); lay(r); }

        private void lay(Run r) {
            double a = r.s().getDouble("a") + (r.p.getRandom().nextDouble() - .5) * 1.4;
            r.s().putDouble("a", a);
            boolean flip = r.p.getRandom().nextBoolean();
            r.s().putLong("yes", put(r, a + (flip ? .5 : -.5)).asLong());
            r.s().putLong("no", put(r, a + (flip ? -.5 : .5)).asLong());
        }

        private static void look(Run r) {
            List<Look> all = new ArrayList<>();
            for (String k : List.of("yes", "no")) if (r.s().contains(k)) all.add(Look.at(Look.SCENT, BlockPos.of(r.s().getLong(k))).n(k.equals("yes") ? 1 : 0));
            Look.tell(r.p, all);
        }

        private static BlockPos put(Run r, double a) {
            BlockPos c = r.p.blockPosition().offset((int) (Math.cos(a) * 26), 0, (int) (Math.sin(a) * 26)), at = Site.near(r.l(), c, 0, 6, r.p.getRandom());
            r.place(at, MARK());
            return at;
        }

        @Override
        protected void second(Run r) {
            if (!Quests.night(r.l())) { r.fail("dawn"); return; }
            look(r);
        }

        @Override
        protected boolean click(Run r, BlockPos b, ItemStack held) {
            if (r.s().contains("no") && b.asLong() == r.s().getLong("no")) { r.note("false_trail"); Look.show(r.p, Look.at(Look.CAW, b)); Hold.foes(r, 3, "minecraft:stray"); r.place(b, Blocks.AIR.defaultBlockState()); r.s().remove("no"); return true; }
            if (b.asLong() != r.s().getLong("yes")) return false;
            int n = r.s().getInt("n") + 1;
            r.s().putInt("n", n);
            r.sound(SoundEvents.FOX_SNIFF, 1);
            r.place(b, Blocks.AIR.defaultBlockState());
            BlockPos no = BlockPos.of(r.s().getLong("no"));
            if (r.s().contains("no")) r.place(no, Blocks.AIR.defaultBlockState());
            if (n < 6) { lay(r); return true; }
            Mob deer = r.spawn(Quests.exists("twilightforest:deer") ? "twilightforest:deer" : "minecraft:goat", Site.near(r.l(), b, 4, 8, r.p.getRandom()), 0, 0, r.text("deer"));
            if (deer != null) { deer.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0)); r.puff(ParticleTypes.END_ROD, deer.position(), 40, .6, .1); }
            r.next();
            return true;
        }

        @Override protected int have(Run r) { return r.s().getInt("n"); }
        @Override protected int need(Run r) { return 6; }
    }

    /** III. Коли альфа ледве живий, він лягає: удар добиває, кістка щадить. */
    private static final class Alpha extends Duel {
        Alpha() {
            super(Foe.of("", "", "minecraft:wolf"), 120, 8, "alpha");
            dress((r, m) -> { Run.set(m, net.minecraft.world.entity.ai.attributes.Attributes.SCALE, 1.7); Run.set(m, net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, .38); });
            each((r, m) -> {
                if (m instanceof NeutralMob u && !r.s().getBoolean("down")) { u.setPersistentAngerTarget(r.p.getUUID()); u.setRemainingPersistentAngerTime(600); m.setTarget(r.p); }
                Look.show(r.p, Look.on(Look.ALPHA, m).v(r.s().getBoolean("down") ? 1 : 0, 0));
                if (m.getHealth() > m.getMaxHealth() * .14 || r.s().getBoolean("down")) return;
                r.s().putBoolean("down", true);
                m.setNoAi(true);
                Look.show(r.p, Look.on(Look.ALPHA, m).v(1, 0));
                r.say("mercy");
            });
        }

        @Override
        protected boolean touch(Run r, Entity e, ItemStack held) {
            if (!r.s().getBoolean("down") || !held.is(Items.BONE) || e != foe(r)) return false;
            held.consume(1, r.p);
            Quests.data(r.p).putString("alpha", "spared");
            Look.show(r.p, Look.at(Look.MERCY, e.position()).yaw(((LivingEntity) e).yBodyRot));
            r.l().playSound(null, e.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.NEUTRAL, 4, .7f);
            r.next();
            return true;
        }

        @Override protected void died(Run r, LivingEntity dead, Entity killer) { if (dead == foe(r)) { Quests.data(r.p).putString("alpha", "killed"); Look.show(r.p, Look.at(Look.ASH, dead.position()).yaw(dead.yBodyRot)); } super.died(r, dead, killer); }
        @Override protected net.minecraft.network.chat.Component hint(Run r) { return r.text(r.s().getBoolean("down") ? "mercy" : "h0"); }
    }
}
