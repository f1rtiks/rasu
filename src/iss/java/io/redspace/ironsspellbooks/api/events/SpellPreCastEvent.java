package io.redspace.ironsspellbooks.api.events; import io.redspace.ironsspellbooks.api.spells.*; import net.minecraft.world.entity.player.Player; import net.neoforged.bus.api.ICancellableEvent; import net.neoforged.neoforge.event.entity.player.PlayerEvent;
public class SpellPreCastEvent extends PlayerEvent implements ICancellableEvent { final String id; final int l; final SchoolType t; final CastSource s;
 public SpellPreCastEvent(Player p,String id,int l,SchoolType t,CastSource s){super(p);this.id=id;this.l=l;this.t=t;this.s=s;}
 public String getSpellId(){return id;} public SchoolType getSchoolType(){return t;} public int getSpellLevel(){return l;} public CastSource getCastSource(){return s;} }
