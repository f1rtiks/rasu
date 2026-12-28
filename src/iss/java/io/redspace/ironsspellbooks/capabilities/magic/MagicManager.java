package io.redspace.ironsspellbooks.capabilities.magic;
import io.redspace.ironsspellbooks.api.spells.*; import net.minecraft.world.entity.player.Player;
public class MagicManager { public static int getEffectiveSpellCooldown(AbstractSpell s,Player p,CastSource c){return s.getSpellCooldown();} }
