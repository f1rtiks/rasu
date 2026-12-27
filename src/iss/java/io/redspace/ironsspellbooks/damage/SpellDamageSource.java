package io.redspace.ironsspellbooks.damage;

import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.Entity;

public class SpellDamageSource extends DamageSource {
    final AbstractSpell spell;
    protected SpellDamageSource(Entity direct, Entity by, AbstractSpell spell) { super(by.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.MAGIC), direct, by); this.spell = spell; }
    public static SpellDamageSource source(Entity by, AbstractSpell spell) { return new SpellDamageSource(by, by, spell); }
    public AbstractSpell spell() { return spell; }
}
