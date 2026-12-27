package io.redspace.ironsspellbooks.api.magic; import net.minecraft.world.entity.LivingEntity; import java.util.*;
public class MagicData { static final Map<UUID,MagicData> M=new HashMap<>(); public String casting=""; float mana=100;
 public static MagicData getPlayerMagicData(LivingEntity e){return M.computeIfAbsent(e.getUUID(),k->new MagicData());}
 final io.redspace.ironsspellbooks.capabilities.magic.PlayerCooldowns c=new io.redspace.ironsspellbooks.capabilities.magic.PlayerCooldowns(); public io.redspace.ironsspellbooks.capabilities.magic.PlayerCooldowns getPlayerCooldowns(){return c;}
 public boolean isCasting(){return !casting.isEmpty();} public String getCastingSpellId(){return casting;}
 public float getMana(){return mana;} public void setMana(float m){mana=m;} public void addMana(float m){mana+=m;} }
