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

  @SubscribeEvent static void world(ServerStartedEvent e){
    if(!on()||e.getServer() instanceof GameTestServer) return;
    ServerLevel l=e.getServer().overworld(); var src=l.getChunkSource().getGenerator().getBiomeSource(); var reg=l.registryAccess().registryOrThrow(Registries.BIOME); var sm=l.getChunkSource().randomState().sampler();
    for(var id:List.of("terralith:sakura_grove","terralith:cloud_forest","terralith:moonlight_grove","minecraft:cherry_grove","minecraft:dark_forest","minecraft:taiga")){ var k=ResourceKey.create(Registries.BIOME,ResourceLocation.parse(id)); check(reg.containsKey(k),"біом "+id); long t=System.nanoTime(); var at=src.findClosestBiome3d(BlockPos.ZERO,5000,64,64,b->b.is(k),sm,l); say(id+" "+(at==null?"немає за 5000":"за "+(int)Math.hypot(at.getFirst().getX(),at.getFirst().getZ())+" блоків, ліс="+at.getSecond().is(Mavka.FOREST))+", "+(System.nanoTime()-t)/1000000+" мс"); }
    say("лісових біомів: "+reg.getTag(Mavka.FOREST).map(HolderSet.Named::size).orElse(0)); say("WORLD DONE"); e.getServer().halt(false);
  }
}
