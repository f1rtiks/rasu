package ua.rasy.folk;

import java.util.function.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.*;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import ua.rasy.*;

/**
 * Умова сходинки. Порушена стала умова (keep) проваленою спробу робить лише коли fatal, інакше просто не дає ранити ворогів квесту;
 * blow — яким має бути удар. Текст: rasy.rule.&lt;key&gt;, для провалу rasy.fail.rule.&lt;key&gt;.
 */
public record Rule(String key, boolean fatal, Predicate<ServerPlayer> keep, BiPredicate<ServerPlayer, DamageSource> blow) {
    private static final BiPredicate<ServerPlayer, DamageSource> ANY = (p, s) -> true;

    public static Rule keep(String key, Predicate<ServerPlayer> ok) { return new Rule(key, false, ok, ANY); }
    public static Rule fatal(String key, Predicate<ServerPlayer> ok) { return new Rule(key, true, ok, ANY); }
    public static Rule blow(String key, BiPredicate<ServerPlayer, DamageSource> ok) { return new Rule(key, false, p -> true, ok); }

    public static final Rule NO_ARMOR = keep("no_armor", p -> { for (ItemStack s : p.getArmorSlots()) if (s.getItem() instanceof ArmorItem) return false; return true; }),
            FISTS = blow("fists", (p, s) -> s.is(DamageTypes.PLAYER_ATTACK) && bare(p.getMainHandItem()) || !Folks.spell(s).isEmpty() && RacialSpells.isRacial(Folks.spell(s))),
            RACIAL = blow("racial", (p, s) -> racial(p, s)),
            RACIAL_FISTS = blow("racial_fists", (p, s) -> s.is(DamageTypes.PLAYER_ATTACK) && bare(p.getMainHandItem()) || racial(p, s)),
            NOT_BURNING = fatal("burning", p -> !p.isOnFire()),
            ON_FOOT = fatal("on_foot", p -> !p.isFallFlying() && !p.isPassenger() && (!p.getAbilities().flying || p.isCreative())),
            HALF_HEALTH = keep("half_health", p -> { if (p.getHealth() > p.getMaxHealth() / 2) p.setHealth(p.getMaxHealth() / 2); return true; });

    /** У руці немає зброї чи знаряддя. */
    public static boolean bare(ItemStack s) { return s.isEmpty() || !s.has(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS) || s.getAttributeModifiers().modifiers().isEmpty(); }

    /** Удар расовим закляттям цього гравця. */
    public static boolean racial(ServerPlayer p, DamageSource s) {
        String id = Folks.spell(s);
        Kin k = Kins.of(p);
        return !id.isEmpty() && k != null && k.skills.stream().anyMatch(q -> q.spell.equals(id));
    }

    /** Шкода школи магії Iron's Spells: lightning, ice, fire… */
    public static boolean school(DamageSource s, String school) { return s.is(ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("irons_spellbooks", school + "_magic"))); }

    public static boolean from(ItemStack s, String mod) { return !s.isEmpty() && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals(mod); }
}
