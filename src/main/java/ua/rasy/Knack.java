package ua.rasy;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.*;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Активна навичка без закляття (форма, виття, угода) у вигляді закляття Iron's Spells, щоб стояти в його колі.
 * Мани не бере, усю роботу й перезарядку веде раса. Значки й назви генерує tools/knacks.py.
 */
public final class Knack extends AbstractSpell {
    private static final Map<String, String> SCHOOL = Map.of("upyr", "blood", "mavka", "nature", "molfar", "lightning", "vovkulaka", "nature", "chuhaister", "nature", "moroznyk", "ice", "chort", "fire");

    private final Skill skill;

    private Knack(Skill skill) { this.skill = skill; }

    static ResourceLocation id(Skill s) { return Rasy.id(s.kin.id + "_" + s.name.toLowerCase(Locale.ROOT)); }

    static void register(IEventBus bus) {
        DeferredRegister<AbstractSpell> spells = DeferredRegister.create(SpellRegistry.SPELL_REGISTRY_KEY, Rasy.ID);
        for (Kin k : Kins.ALL) for (Skill s : k.skills) if (k.isActive(s)) spells.register(id(s).getPath(), () -> new Knack(s));
        spells.register(bus);
    }

    @Override public ResourceLocation getSpellResource() { return id(skill); }

    /** «Застаріле» закляття Iron's Spells не дає у здобич, сувоями, у кузню чи творчий режим, а з кола воно працює. */
    @Override
    public DefaultConfig getDefaultConfig() {
        return new DefaultConfig().setMinRarity(SpellRarity.COMMON).setMaxLevel(skill.max).setCooldownSeconds(1).setAllowCrafting(false).setDeprecated(true)
                .setSchoolResource(ResourceLocation.fromNamespaceAndPath("irons_spellbooks", SCHOOL.getOrDefault(skill.kin.id, "evocation"))).build();
    }

    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.empty(); }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource source, MagicData data) {
        if (entity instanceof ServerPlayer p && Kins.of(p) == skill.kin) skill.kin.use(p, skill.name);
    }
}
