package rasytest;
import static rasytest.RasyTest.*;
import java.lang.reflect.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.gametest.*;
import ua.rasy.*;
import ua.rasy.folk.Site;

/** Купівля лінії до мети. RASY_ONLY=guide; зі справжніми модами й світом (jar у run-server/mods): RASY_ONLY=guide gradle -Preal runServer. */
@GameTestHolder("rasytest") @PrefixGameTestTemplate(false) @EventBusSubscriber(modid="rasytest")
public class GuideTest {
  static RasyNet.Quest q(ServerPlayer p){ var q=Quests.describe(p); FolkTest.LANG=FolkTest.json("lang/uk_ua.json"); FolkTest.EN=FolkTest.json("lang/en_us.json"); FolkTest.told(p); return q; }
  @GameTest(template="empty",timeoutTicks=600,batch="g") public static void guide(GameTestHelper h){
    if(!"guide".equals(System.getenv().getOrDefault("RASY_ONLY","guide"))){ h.succeed(); return; }
    ServerLevel l=h.getLevel(); var p=player(h); AM=false; l.getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(200)).forEach(Entity::discard); time(l,18000); origin(p,1); p.getAbilities().invulnerable=true;
    ok(!Guide.buy(p),"без квесту нічого не купити"); Quests.start(p); p.setExperienceLevels(10);
    ok(q(p).offer().price()==0&&!Guide.buy(p)&&p.experienceLevel==10,"мобів немає: не продається");
    var z=mob(l,EntityType.ZOMBIE,p,20,0); var far=mob(l,EntityType.ZOMBIE,p,30,0); ok(q(p).offer().price()==3&&!q(p).goal(),"зомбі поруч: 3 рівні");
    p.setExperienceLevels(2); ok(!Guide.buy(p)&&p.experienceLevel==2,"двох рівнів замало"); p.setExperienceLevels(10); ok(Guide.buy(p)&&p.experienceLevel==7,"куплено за 3");
    var a=q(p); ok(a.goal()&&a.x()==z.getBlockX()&&a.offer().on(),"лінія до найближчого зомбі"); ok(!Guide.buy(p)&&p.experienceLevel==7,"удруге не списує"); z.discard(); a=q(p); ok(a.goal()&&a.x()==far.getBlockX(),"цей зник: до наступного, безкоштовно");
    var s=mob(l,EntityType.SKELETON,p,-20,0); ok(q(p).x()==far.getBlockX(),"куплене важливіше за те, що продається"); far.discard(); ok(!q(p).goal()&&q(p).offer().price()==3,"скелета продають окремо");
    Quests.cancel(p); ok(!q(p).goal(),"без спроби лінії немає"); Quests.start(p); mob(l,EntityType.HUSK,p,12,0).setSilent(true); ok(q(p).goal(),"нова спроба: куплене лишилося"); s.discard();
    l.getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(90)).forEach(Entity::discard); Quests.complete(p); Quests.quest(p);
    // бос, якого викликають будь-де, і споруда, якої на сервері немає
    Quests.complete(p); p.setExperienceLevels(20); Quests.evolve(p); Quests.second(p); ok(Quests.quest(p)==3,"квест III"); Quests.start(p); var d=Quests.data(p); p.setExperienceLevels(30);
    if(!Site.known(l,"irons_spellbooks:catacombs")){ ok(q(p).offer().equals(RasyNet.Offer.NONE)&&!Guide.buy(p)&&p.experienceLevel==30,"катакомб немає: нічого не продається"); }
    // куплене місце
    var g=new CompoundTag(); g.putInt("q",3); var at=new CompoundTag(); at.putString("d","minecraft:overworld"); at.putString("place","catacombs"); at.putLong("p",p.blockPosition().offset(400,0,0).asLong()); g.put("irons_spellbooks:dead_king",at); d.put("guide",g);
    var b=q(p); ok(b.goal()&&b.x()==p.getBlockX()+400&&b.offer().on(),"лінія до катакомб"); Quests.fail(p,"death"); Quests.start(p); ok(q(p).goal(),"смерть куплене не стирає");
    at.putString("d","minecraft:the_nether"); ok(!q(p).goal()&&q(p).offer().price()==0,"місце в іншому світі: лише пояснення"); at.putString("d","minecraft:overworld");
    at.putLong("p",p.blockPosition().offset(10,0,0).asLong()); ok(!q(p).goal()&&q(p).offer().price()==5,"на місці без боса: продається інше за 5"); 
    var k=mob(l,io.redspace.ironsspellbooks.FakeIss.KING.get(),p,30,0); ok(q(p).goal()&&q(p).x()==k.getBlockX(),"бос поруч: лінія просто до нього"); k.discard();
    Quests.complete(p); p.setExperienceLevels(60); Quests.evolve(p); Quests.second(p); ok(Quests.quest(p)==4&&!q(p).goal(),"новий квест починає без купленого");
    System.out.println("[RASY] GUIDE DONE"); h.succeed();
  }
  @SubscribeEvent static void world(ServerStartedEvent e){
    if(!"guide".equals(System.getenv("RASY_ONLY"))||e.getServer() instanceof GameTestServer) return; var s=e.getServer();
    try{ Field f=Guide.class.getDeclaredField("HOMES"); f.setAccessible(true); var all=new ArrayList<>(((Map<?,?>)f.get(null)).entrySet()); 
      for(var m:all){ Object v=m.getValue(); Object[] c=new Object[3]; int i=0; for(var r:v.getClass().getRecordComponents()){ var g=r.getAccessor(); g.setAccessible(true); c[i++]=g.invoke(v); }
        @SuppressWarnings("unchecked") ServerLevel l=s.getLevel((net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level>)c[0]); String id=(String)c[1];
        RealTest.check(Quests.exists((String)m.getKey()),"істота "+m.getKey()); if(l==null){ RealTest.check(false,"світу немає "+c[0]); continue; } RealTest.check(Site.known(l,id),"споруда "+id);
        long t=System.nanoTime(); var a=Site.structure(l,BlockPos.ZERO,List.of(id),q->true); long t1=System.nanoTime(); var b=a==null?null:Site.structure(l,BlockPos.ZERO,List.of(id),q->!q.equals(a));
        RealTest.check(a!=null,id+" → "+a+" за "+(t1-t)/1000000+" мс"); RealTest.check(a==null||!a.equals(b),"удруге інша: "+b+" за "+(System.nanoTime()-t1)/1000000+" мс"); RealTest.check(a==null||b==null||a.distSqr(BlockPos.ZERO)<=b.distSqr(BlockPos.ZERO),"перша не далі за другу"); if(a!=null) System.out.println("[RASY] висота "+Site.depth(l,a,id)); var set=l.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getHolder(net.minecraft.resources.ResourceLocation.parse(id)).get(); if(a!=null&&!id.startsWith("twilight")){ var vv=l.getChunkSource().getGenerator().findNearestMapStructure(l,HolderSet.direct(set),BlockPos.ZERO,100,false); double x=Math.sqrt(a.distSqr(BlockPos.ZERO)),y=vv==null?1e9:Math.sqrt(vv.getFirst().distSqr(BlockPos.ZERO)); RealTest.check(x<=y+1,"не далі, ніж /locate: "+Math.round(x)+" і "+Math.round(y)); } }
    }catch(Throwable x){ x.printStackTrace(); } RealTest.say("GUIDE WORLD DONE"); s.halt(false);
  }
}
