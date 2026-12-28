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
                .add(0, new Marks(1, Marks.How.STAND, "", WolfTrials::mark, WolfTrials::mark).spread(28, 50).hidden().drawn(r -> Marks.all(r).forEach(c -> Look.show(r.p, Look.at(Look.STUMP, BlockPos.of(c.getLong("p"))))))
                        .second(Vovkulaka::call).done((r, i) -> r.m.putLong("stump", Marks.all(r).get(0).getLong("p"))))
                .add(1, new WolfTrials.Stump().rules(Rule.FISTS));
        trail(2).from(Level.OVERWORLD).night()
                .add(0, new Reach(16, 300, "terralith:siberian_taiga", "terralith:siberian_grove", "minecraft:snowy_taiga", "minecraft:snowy_plains", "minecraft:grove"))
                .add(1, new WolfTrials.Clues())
                .add(2, new WolfTrials.Snared());
        trail(3).add(0, new WolfTrials.Alpha().deadly().rules(Rule.FISTS, Rule.NO_ARMOR));
        trail(4).from(Level.OVERWORLD).when("full_moon_only", p -> fullMoon(p.level()))
                .add(0, new WolfTrials.Hunt().deadly())
                .add(1, new WolfTrials.Catcher().deadly());
        trail(5).add(0, new WolfTrials.Hearts(Foe.of("Фростмо", "Спустошувача", "mowziesmobs:frostmaw", "minecraft:ravager"), Foe.of("Альфа-єті", "Древнього вартового", "twilightforest:alpha_yeti", "minecraft:elder_guardian"),
                Foe.of("", "", "minecraft:warden")).rules(Rule.NO_ARMOR, Rule.keep("beast_form", this::formed)).within(9600));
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
        if (on(p, FORM) && !beast(p)) { run(p, FORM, 0); morph(p, false); }
        levels(p, "sense", 3, beast(p) ? Quests.level(p, SENSE) : 0);
    }

    @Override
    public void live(ServerPlayer p, int tier) {
        if (!p.isAlive()) return;
        if (formed(p)) Look.show(p, Look.on(Look.WERE, p));
        Look.show(p, WOLVES.stream().filter(w -> !w.isRemoved() && w.level() == p.level() && p.getUUID().equals(w.getOwnerUUID())).map(w -> Look.on(Look.ALPHA, w).n(1)).toList());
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

    /** Стає звіром або людиною. */
    static void morph(ServerPlayer p, boolean wild) {
        if (wild) Look.show(p, Look.on(Look.WERE, p));
        Look.show(p, Look.on(Look.MORPH, p).n(wild ? 0 : 1));
        p.serverLevel().playSound(null, p.blockPosition(), wild ? SoundEvents.WOLF_GROWL : SoundEvents.WOLF_WHINE, SoundSource.PLAYERS, 1.4f, .55f);
    }

    static void howl(ServerPlayer p) {
        Look.show(p, Look.on(Look.HOWLED, p));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.PLAYERS, 3, .8f);
    }

    private static final Set<Wolf> WOLVES = new HashSet<>();

    @Override
    protected int act(ServerPlayer p, Skill s, int level) {
        ServerLevel l = p.serverLevel();
        if (s == FORM) {
            boolean now = !on(p, FORM);
            run(p, FORM, now ? 36000 : 0);
            morph(p, now);
            return 2;
        }
        howl(p);
        for (Player o : l.getEntitiesOfClass(Player.class, p.getBoundingBox().inflate(20), o -> o == p || o.getTeam() == p.getTeam())) o.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400 + 100 * level, 0));
        for (int i = 0; i < (Quests.data(p).getString("alpha").equals("spared") ? 4 : 3); i++) {
            Wolf w = EntityType.WOLF.create(l);
            w.moveTo(Site.near(l, p.blockPosition(), 2, 4, p.getRandom()).getBottomCenter());
            w.tame(p);
            Run.set(w, net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, 4 + 2 * level);
            w.getPersistentData().putLong("rasy_until", l.getGameTime() + 1200);
            l.addFreshEntity(w);
            WOLVES.add(w);
            Look.show(p, Look.on(Look.ALPHA, w).n(1), Look.at(Look.SMOKE, w.position()));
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
}
