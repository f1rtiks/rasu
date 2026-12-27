package io.redspace.ironsspellbooks.api.registry; import io.redspace.ironsspellbooks.spells.NoneSpell; import io.redspace.ironsspellbooks.api.spells.*; import net.minecraft.resources.ResourceLocation;
public class SpellRegistry { static final NoneSpell N=new NoneSpell(); public static NoneSpell none(){return N;}
 public static AbstractSpell getSpell(String s){ var x=new NoneSpell(); x.id=s; return x; } public static AbstractSpell getSpell(ResourceLocation r){return getSpell(r.toString());} }
