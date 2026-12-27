package io.redspace.ironsspellbooks.capabilities.magic; import java.util.*;
public class PlayerCooldowns { final Map<String,CooldownInstance> m=new HashMap<>(); public Map<String,CooldownInstance> getSpellCooldowns(){return m;}
 public void addCooldown(String id,int all,int left){m.put(id,new CooldownInstance(all,left));} public boolean removeCooldown(String id){return m.remove(id)!=null;} public void syncToPlayer(net.minecraft.server.level.ServerPlayer p){} }
