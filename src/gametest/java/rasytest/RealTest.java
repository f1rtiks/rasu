package rasytest;
import static rasytest.RasyTest.*;
import static rasytest.MavkaTest.*;
import com.cyberday1.neoorigins.api.NeoOriginsAPI;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.gametest.*;
import ua.rasy.*;
import ua.rasy.mavka.*;

/** Мавка зі справжніми модами: RASY_ONLY=real gradle -Preal runGameTestServer (jar-файли модів у run/mods) і -Preal runServer (світ Terralith, run-server/mods). */
@GameTestHolder("rasytest") @PrefixGameTestTemplate(false) @EventBusSubscriber(modid="rasytest")
public class RealTest {
  static boolean on(){ return "real".equals(System.getenv("RASY_ONLY")); }
  static void say(String s){ new java.io.PrintStream(System.out,true,java.nio.charset.StandardCharsets.UTF_8).println("[RASY] "+s); }
  static void check(boolean c,String m){ say((c?"ok ":"НІ ")+m); }
  static void use(ServerPlayer p,String s){ MagicData.getPlayerMagicData(p).setMana(500); NeoOriginsAPI.parseAction(com.google.gson.JsonParser.parseString("{\"type\":\"rasy:cast\",\"spell\":\"irons_spellbooks:"+s+"\"}").getAsJsonObject(),"t").accept(p); }
  static void look(ServerPlayer p,Entity e){ p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,e.position().add(0,e.getBbHeight()/2,0)); }

  @GameTest(template="empty",timeoutTicks=1500,batch="c") public static void real(GameTestHelper h){
    if(!on()){ h.succeed(); return; }
    ServerLevel l=h.getLevel(); var p=player(h); AM=false; time(l,18000); mavka(p,1);
    for(var id:List.of("irons_spellbooks:root","irons_spellbooks:pyromancer","irons_spellbooks:dead_king","mowziesmobs:umvuthi","mowziesmobs:frostmaw")) check(Quests.exists(id),"є "+id);
    say("боси V: "+Mavka.KIN.bosses());
    check(Quests.start(p),"квест I почато"); var fox=(Mob)l.getEntity(m(p).getUUID("fox")); fox.setNoAi(true); fox.moveTo(p.getX()+5,p.getY(),p.getZ()); 
    h.runAfterDelay(5,()->{ look(p,fox); use(p,"root"); check(MagicData.getPlayerMagicData(p).isCasting(),"Коріння читається"); });
    for(int t=6;t<90;t++) h.runAfterDelay(t,()->{ look(p,fox); p.doTick(); });
    h.runAfterDelay(90,()->{ check(fox.getVehicle()!=null,"справжнє Коріння тримає лисицю: "+fox.getVehicle()); MavkaQuests.touch(p,fox,ItemStack.EMPTY); check(m(p).getInt("stage")==1,"насінину забрано"); Quests.cancel(p); fox.discard();
      for(int i=1;i<6;i++){ Quests.complete(p); p.setExperienceLevels(200); Quests.evolve(p); Quests.second(p); } check(Mavka.KIN.tier(p)==5,"ступінь V: "+Mavka.KIN.tier(p)); use(p,"oakskin"); });
    for(int t=91;t<180;t++) h.runAfterDelay(t,p::doTick);
    var friend=player(h);
    h.runAfterDelay(180,()->{ check(p.getActiveEffects().stream().anyMatch(e->e.getEffect().getRegisteredName().contains("oak")),"Дубова кора діє: "+p.getActiveEffects()); friend.moveTo(p.getX()+4,p.getY(),p.getZ()); friend.setHealth(4); look(p,friend); use(p,"blessing_of_life"); });
    for(int t=181;t<260;t++) h.runAfterDelay(t,()->{ look(p,friend); p.doTick(); });
    h.runAfterDelay(260,()->{ check(friend.getHealth()>5,"Благословення лікує друга: "+friend.getHealth());
      for(var id:List.of("irons_spellbooks:pyromancer","mowziesmobs:umvuthi","mowziesmobs:frostmaw","irons_spellbooks:dead_king")){ @SuppressWarnings("unchecked") var ty=(EntityType<? extends LivingEntity>)BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(id)); var e=mob(l,ty,p,4,0); say(id+" здоров'я "+e.getMaxHealth()+" висота "+e.getBbHeight()); e.discard(); }
      l.getServer().getPlayerList().remove(friend); h.succeed(); });
  }

  static ServerPlayer mock(ServerLevel l){ var ck=net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(UUID.randomUUID(),"real"),false); var p=new ServerPlayer(l.getServer(),l,ck.gameProfile(),ck.clientInformation()); var con=new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND); new io.netty.channel.embedded.EmbeddedChannel(con); net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(con); l.getServer().getPlayerList().placeNewPlayer(con,p,ck); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); for(int i=0;i<62;i++) p.tick(); return p; }

  /** Раси-Folk на справжньому сервері: чи є в модах усе, на що спираються квести й навички. */
  @SuppressWarnings("unchecked") static void folks(ServerLevel l){
    var ra=l.registryAccess(); var p=mock(l); p.getData(com.cyberday1.neoorigins.attachment.OriginAttachments.originData()).setHadAllOrigins(true);
    for(var k:Kins.ALL) if(k instanceof ua.rasy.folk.Folk f){
      say("== "+f.id);
      for(Object g:(List<Object>)FolkTest.field(f,"gifts")){ var id=ResourceLocation.parse((String)FolkTest.field(g,"attr")); if(!BuiltInRegistries.ATTRIBUTE.containsKey(id)) check(false,"атрибут "+id); }
      for(int q=1;q<=5;q++) for(var s:f.quest(q).stages()){
        var foes=new ArrayList<ua.rasy.folk.Foe>(); if(FolkTest.field(s,"foes") instanceof List<?> x) foes.addAll((List<ua.rasy.folk.Foe>)x); if(FolkTest.field(s,"foe") instanceof ua.rasy.folk.Foe x) foes.add(x);
        for(var e:foes) check(!e.replaced(),q+": ворог "+e.ids()[0]+(e.replaced()?" → "+e.id():""));
        for(var n:List.of("biomes","structures")) if(FolkTest.field(s,n) instanceof List<?> x) for(var o:x){ String id=(String)o; var reg=ra.registryOrThrow(n.equals("biomes")?(ResourceKey)Registries.BIOME:(ResourceKey)Registries.STRUCTURE); boolean tag=id.startsWith("#"); var rl=ResourceLocation.parse(tag?id.substring(1):id);
          check(tag?((Registry<?>)reg).getTags().anyMatch(t->t.getFirst().location().equals(rl)):((Registry<?>)reg).containsKey(rl),q+": "+n+" "+id); } }
      NeoOriginsAPI.setOrigin(p,LAYER,Rasy.id(f.id+"_5")); Quests.second(p); f.body(p,5); f.live(p,5); check(f.tier(p)==5,"ступінь V, здоров'я "+p.getMaxHealth()+", мана "+p.getAttributeValue(BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse("irons_spellbooks:max_mana")).get()));
      for(var s:f.skills){ check(NeoOriginsAPI.hasPower(p,Rasy.id(f.id+"/"+s.name.toLowerCase(Locale.ROOT))),"сила "+s.name); if(s.spell.isEmpty()) continue; var iron=io.redspace.ironsspellbooks.api.registry.SpellRegistry.getSpell(s.spell); double have=p.getAttributeValue(BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse("irons_spellbooks:max_mana")).get()); check(iron.getManaCost(s.max)<=have,"мана "+s.spell+": "+iron.getManaCost(1)+".."+iron.getManaCost(s.max)+" з "+have); var m=MagicData.getPlayerMagicData(p); m.setMana(1000); FolkTest.call(FolkTest.call(m,"getPlayerCooldowns"),"clearCooldowns"); try{ use(p,s.spell.substring(s.spell.indexOf(':')+1)); check(m.isCasting()||m.getMana()<1000||Boolean.TRUE.equals(FolkTest.call(FolkTest.call(m,"getPlayerCooldowns"),"isOnCooldown",io.redspace.ironsspellbooks.api.registry.SpellRegistry.getSpell(s.spell))),"закляття "+s.spell); }catch(Throwable t){ check(false,"закляття "+s.spell+": "+t); } for(int i=0;i<60;i++) p.doTick(); if(m.isCasting()) FolkTest.call(m,"resetCastingState"); }
    }
    for(var k:Kins.ALL) if(!(k instanceof ua.rasy.folk.Folk)) for(var s:k.skills) if(!s.spell.isEmpty()){ var iron=io.redspace.ironsspellbooks.api.registry.SpellRegistry.getSpell(s.spell); say(k.id+" мана "+s.spell+": "+iron.getManaCost(1)+".."+iron.getManaCost(s.max)); }
    l.getServer().getPlayerList().remove(p);
  }

  /** Чи можна зійти на гору пішки, стрибаючи не вище ніж на блок; де ні, показує найвищу точку. */
  static void climb(){
    int w=700, best=0; var c=ua.rasy.folk.Trials.peak(3); var seen=new java.util.BitSet(); var q=new ArrayDeque<int[]>(); for(int z=-w;z<=w;z++){ q.add(new int[]{1990,z}); seen.set(1990*(2*w+1)+z+w); }
    while(!q.isEmpty()){ int[] a=q.poll(); int h=ua.rasy.folk.Trials.height(c.getX()+a[0],a[1]); best=Math.max(best,h); if(h>=2020) break; for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){ int x=a[0]+d[0],z=a[1]+d[1]; if(x<0||x>1995||Math.abs(z)>w||seen.get(x*(2*w+1)+z+w)) continue; int n=ua.rasy.folk.Trials.height(c.getX()+x,z); if(n-h>1||h-n>3) continue; seen.set(x*(2*w+1)+z+w); q.add(new int[]{x,z}); } }
    check(best>=2020,"на гору є стежка без копання: "+best);
  }

  @SubscribeEvent static void world(ServerStartedEvent e){
    if(!on()||e.getServer() instanceof GameTestServer) return;
    ServerLevel l=e.getServer().overworld(); var src=l.getChunkSource().getGenerator().getBiomeSource(); var reg=l.registryAccess().registryOrThrow(Registries.BIOME); var sm=l.getChunkSource().randomState().sampler();
    for(var id:List.of("terralith:sakura_grove","terralith:cloud_forest","terralith:moonlight_grove","minecraft:cherry_grove","minecraft:dark_forest","minecraft:taiga")){ var k=ResourceKey.create(Registries.BIOME,ResourceLocation.parse(id)); check(reg.containsKey(k),"біом "+id); long t=System.nanoTime(); var at=src.findClosestBiome3d(BlockPos.ZERO,5000,64,64,b->b.is(k),sm,l); say(id+" "+(at==null?"немає за 5000":"за "+(int)Math.hypot(at.getFirst().getX(),at.getFirst().getZ())+" блоків, ліс="+at.getSecond().is(Mavka.FOREST))+", "+(System.nanoTime()-t)/1000000+" мс"); }
    say("лісових біомів: "+reg.getTag(Mavka.FOREST).map(HolderSet.Named::size).orElse(0)); climb(); for(var d:List.of(ua.rasy.folk.Trials.MOUNTAIN,ua.rasy.folk.Trials.VOID)){ var w=e.getServer().getLevel(d); check(w!=null,"світ "+d.location()); if(w!=null){ long t=System.nanoTime(); w.getChunk(0,0); w.getChunk(60,0); say("шматок гори "+(System.nanoTime()-t)/1000000+" мс, верх "+w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,0,0)+" і "+w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,960,0)); } }
    try{ folks(l); }catch(Throwable t){ t.printStackTrace(); check(false,"раси: "+t); } say("WORLD DONE"); e.getServer().halt(false);
  }
}
