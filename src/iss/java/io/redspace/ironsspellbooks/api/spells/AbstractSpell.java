package io.redspace.ironsspellbooks.api.spells;
import net.minecraft.server.level.ServerPlayer; import net.minecraft.world.entity.player.Player; import net.minecraft.world.item.ItemStack; import net.minecraft.world.level.Level;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent; import io.redspace.ironsspellbooks.api.magic.MagicData;
public abstract class AbstractSpell {
  public abstract net.minecraft.resources.ResourceLocation getSpellResource(); public abstract io.redspace.ironsspellbooks.api.config.DefaultConfig getDefaultConfig();
  public final String getSpellId(){return getSpellResource().toString();} public int getMaxLevel(){return 10;} public int getManaCost(int l){return 8;}
  // значки підставних заклять — звичайні предмети гри: id "minecraft:fire_charge" показує вогняний заряд
  public final net.minecraft.resources.ResourceLocation getSpellIconResource(){return net.minecraft.resources.ResourceLocation.parse(getSpellId()).withPath(p->"textures/item/"+p+".png");}
  public final int getLevelFor(int l,net.minecraft.world.entity.LivingEntity e){var v=new io.redspace.ironsspellbooks.api.events.ModifySpellLevelEvent(this,e,l,l+1); net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(v); return v.getLevel();}   // +1: ніби на гравцеві перстень, що підсилює закляття
  public net.minecraft.network.chat.MutableComponent getDisplayName(Player p){return net.minecraft.network.chat.Component.translatable("item."+getSpellId().replace(':','.'));}
  public abstract CastType getCastType();
  public int getCastTime(int l){return getCastType()==CastType.INSTANT?0:100;} public int getEffectiveCastTime(int l,net.minecraft.world.entity.LivingEntity e){return getCastTime(l);} public int getSpellCooldown(){return 300;}
  public java.util.List<net.minecraft.network.chat.MutableComponent> getUniqueInfo(int l,net.minecraft.world.entity.LivingEntity e){return java.util.stream.Stream.of(String.valueOf(3+l),String.valueOf(8+l*.5),(18+2*l)+"s").map(v->net.minecraft.network.chat.Component.translatable("ui.irons_spellbooks.damage",v)).toList();}
  public void castSpell(Level level,int l,ServerPlayer p,CastSource s,boolean c){}
  public boolean attemptInitiateCast(ItemStack st,int l,Level level,Player p,CastSource s,boolean c,String slot){
    if(net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new SpellPreCastEvent(p,getSpellId(),l,new SchoolType(),s)).isCanceled())return false;
    if(getCastType()==CastType.INSTANT){ onCast(level,l,p,s,MagicData.getPlayerMagicData(p)); return true; }
    MagicData.getPlayerMagicData(p).casting=getSpellId(); return true; }
  public void onCast(Level level,int l,net.minecraft.world.entity.LivingEntity e,CastSource s,MagicData d){}
  public java.util.Optional<net.minecraft.sounds.SoundEvent> getCastFinishSound(){return java.util.Optional.empty();}
}
