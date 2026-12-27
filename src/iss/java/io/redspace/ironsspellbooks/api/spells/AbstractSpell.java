package io.redspace.ironsspellbooks.api.spells;
import net.minecraft.server.level.ServerPlayer; import net.minecraft.world.entity.player.Player; import net.minecraft.world.item.ItemStack; import net.minecraft.world.level.Level;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent; import io.redspace.ironsspellbooks.api.magic.MagicData;
public abstract class AbstractSpell {
  public String id = "irons_spellbooks:none";
  public String getSpellId(){return id;} public int getMaxLevel(){return 10;} public int getManaCost(int l){return 8;}
  // значки підставних заклять — звичайні предмети гри: id "minecraft:fire_charge" показує вогняний заряд
  public final net.minecraft.resources.ResourceLocation getSpellIconResource(){return net.minecraft.resources.ResourceLocation.parse(id).withPath(p->"textures/item/"+p+".png");}
  public final int getLevelFor(int l,net.minecraft.world.entity.LivingEntity e){return l;}
  public net.minecraft.network.chat.MutableComponent getDisplayName(Player p){return net.minecraft.network.chat.Component.translatable("item."+id.replace(':','.'));}
  public abstract CastType getCastType();
  public void castSpell(Level level,int l,ServerPlayer p,CastSource s,boolean c){}
  public boolean attemptInitiateCast(ItemStack st,int l,Level level,Player p,CastSource s,boolean c,String slot){
    if(net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new SpellPreCastEvent(p,id,l,new SchoolType(),s)).isCanceled())return false;
    MagicData.getPlayerMagicData(p).casting=id; return true; }
}
