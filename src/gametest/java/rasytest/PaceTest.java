package rasytest;
import static rasytest.RasyTest.*;
import static rasytest.FolkTest.*;
import com.cyberday1.neoorigins.api.NeoOriginsAPI;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import java.util.*;
import java.util.function.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.gametest.*;
import ua.rasy.*;
import ua.rasy.folk.*;
import ua.rasy.folk.craft.*;
import ua.rasy.folk.magic.*;
import ua.rasy.mavka.Mavka;

/** Відстані, смерть посеред квесту, хутір і рівні місця. RASY_ONLY=pace. */
@GameTestHolder("rasytest") @PrefixGameTestTemplate(false)
public class PaceTest {
  static void race(ServerPlayer p,Kin k,int tier){ NeoOriginsAPI.setOrigin(p,LAYER,Rasy.id(k.id+"_"+tier)); p.getData(com.cyberday1.neoorigins.attachment.OriginAttachments.originData()).setHadAllOrigins(true); Quests.second(p); Quests.second(p); }
  static void die(ServerPlayer p){ NeoForge.EVENT_BUS.post(new LivingDeathEvent(p,p.damageSources().generic())); }
  static void at(ServerPlayer p,double dx,double dz){ p.moveTo(X+.5+dx,Site.top(p.serverLevel(),X+(int)dx,Z+(int)dz).getY(),Z+.5+dz); p.setOnGround(true); }
  static String hint(ServerPlayer p){ return ((net.minecraft.network.chat.contents.TranslatableContents)Quests.describe(p).hint().getContents()).getKey(); }
  static void wait(ServerPlayer p,BooleanSupplier f,String m){ long end=System.currentTimeMillis()+60000; while(!f.getAsBoolean()&&System.currentTimeMillis()<end){ sec(p,1); try{ Thread.sleep(3); }catch(InterruptedException e){} } ok(f.getAsBoolean(),m); }
  static void near(ServerPlayer p,BlockPos to,double most,String m){ double d=Run.far(p,to); ok(d<=most,m+": "+(int)d+" блоків"); }

  @GameTest(template="empty",timeoutTicks=2000,batch="pace") public static void pace(GameTestHelper h){
    String only=System.getenv("RASY_ONLY"); if(only!=null&&!only.equals("pace")){ h.succeed(); return; }
    LANG=json("lang/uk_ua.json"); EN=json("lang/en_us.json"); TREE=json("ui/races.json");
    var ow=h.getLevel().getServer().overworld(); for(int x=-6;x<=6;x++) for(int z=-6;z<=6;z++) ow.setChunkForced((X>>4)+x,(Z>>4)+z,true);
    h.runAfterDelay(40,()->{ run(h,ow); h.succeed(); });
  }

  static void run(GameTestHelper h,ServerLevel l){
    var p=player(h); AM=false; home(p,l); moon(l,18000);
    // рівне місце: ні яма, ні схил не годяться
    for(var b:BlockPos.betweenClosed(X-40,Site.top(l,X,Z).getY()-6,Z-40,X-2,Site.top(l,X,Z).getY()-1,Z+40)) if((b.getX()&3)==0) l.setBlock(b,Blocks.AIR.defaultBlockState(),2);
    for(int i=0;i<12;i++){ var s=Site.plain(l,new BlockPos(X,0,Z),6,24,p.getRandom()); ok(s!=null&&s.getX()>=X,"слід не над ямами: "+s); for(int a=-2;a<=2;a++) for(int b=-2;b<=2;b++) ok(Site.top(l,s.getX()+a,s.getZ()+b).getY()==s.getY(),"під слідом рівно"); }
    home(p,l);
    // Чугайстер I: місця слідів, пройдені сліди й трухляки після смерті ті самі
    race(p,Chuhaister.KIN,1); home(p,l); ok(Quests.start(p),"сліди почато"); wait(p,()->Marks.all(Trail.of(p)).size()==1,"перший слід");
    Supplier<List<Long>> where=()->Marks.all(Trail.of(p)).stream().map(m->m.getLong("p")).toList(); Supplier<Integer> lit=()->Marks.all(Trail.of(p)).stream().mapToInt(m->m.getInt("lit")==0?0:1).sum();
    for(int i=0;i<60&&lit.get()<2;i++) turn(p); ok(lit.get()==2,"два сліди пройдено"); var rot=Trail.of(p).mine(200).stream().filter(m->m.getType()==EntityType.ZOMBIE).toList(); ok(rot.size()==4,"четверо трухляків: "+rot.size()+" "+Trail.of(p).mine(400).stream().map(m->m.getType()+" "+m.position().subtract(p.position())+" "+m.getHealth()).toList());
    for(var m:rot) ok(m.getMaxHealth()==6&&m.getArmorValue()==0,"трухляк падає з одного Тупотіння: "+m.getMaxHealth()+" "+m.getArmorValue());
    var cd=MagicData.getPlayerMagicData(p).getPlayerCooldowns(); cd.addCooldown("irons_spellbooks:stomp",320,320); sec(p,1); ok(cd.getSpellCooldowns().get("irons_spellbooks:stomp").getCooldownRemaining()<=100,"перезарядка 5 секунд"); MagicData.getPlayerMagicData(p).casting="";
    slay(p,rot.get(0)); var spots=where.get(); die(p); ok(act(p),"смерть квесту не провалює"); at(p,300,0); sec(p,8); ok(act(p)&&where.get().equals(spots)&&lit.get()==2,"далеко від місця сліди не рухаються"); at(p,0,0); sec(p,8); ok(where.get().equals(spots)&&lit.get()==2,"повернувся: ті самі сліди");
    Quests.cancel(p);
    // Мольфар V: здоланий бос лишається здоланим, Вовкулака III: двобій одного боса смерть провалює
    race(p,Molfar.KIN,4); home(p,l); ok(Quests.quest(p)==5&&Quests.start(p),"останній іспит"); sec(p,1); @SuppressWarnings("unchecked") var lich=(EntityType<? extends LivingEntity>)net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(net.minecraft.resources.ResourceLocation.parse((String)((List<?>)call(Trail.of(p).stage(),"bosses")).get(0)));
    slay(p,mob(l,lich,p,4,0)); ok(act(p)&&Trail.of(p).s().getList("kills",8).size()==1,"перший бос здоланий");
    die(p); sec(p,2); ok(act(p)&&Trail.of(p).s().getList("kills",8).size()==1,"перший бос лишився здоланим"); Quests.cancel(p);
    race(p,Vovkulaka.KIN,2); home(p,l); ok(Quests.quest(p)==3&&Quests.start(p),"вожак"); sec(p,1); die(p); ok(!act(p),"двобій з одним босом смерть провалює");
    // табір опришків стоїть, де стояв
    race(p,Chuhaister.KIN,1); Quests.data(p).putBoolean("first",true); home(p,l); if(Quests.quest(p)==2&&Quests.start(p)){ wait(p,()->Trail.of(p).stage().toString()!=null&&place(p)!=null,"табір знайдено"); var camp=place(p); near(p,camp,130,"табір"); die(p); at(p,-250,40); sec(p,5); ok(act(p)&&(hint(p).equals("rasy.hint.back")||camp.equals(place(p))),"табір на місці: "+hint(p)); Quests.cancel(p); }
    // відстані квестів II рівня
    home(p,l); far(p,Vovkulaka.KIN,500); far(p,Moroznyk.KIN,500); far(p,Avtomat.KIN,160);
    // хутір постає й зникає без сліду
    home(p,l); var c=new BlockPos(X+10,0,Z); var was=new HashMap<BlockPos,BlockState>(); for(var b:BlockPos.betweenClosed(X-35,-64,Z-45,X+55,40,Z+45)) was.put(b.immutable(),l.getBlockState(b));
    race(p,Molfar.KIN,1); Quests.data(p).putBoolean("first",false); ok(Quests.start(p),"для хутора потрібна спроба"); Hamlet.build(p,c,9,true); ok(Hamlet.stands(p),"хутір стоїть"); var boxes=Quests.data(p).getCompound("hamlet").getList("boxes",10).size(); ok(boxes>=4,"колодязь і хати: "+boxes);
    long doors=was.keySet().stream().filter(b->l.getBlockState(b).getBlock() instanceof DoorBlock).count(), beds=was.keySet().stream().filter(b->l.getBlockState(b).getBlock() instanceof BedBlock).count(); ok(doors>=4&&beds>=2,"двері й ліжка є: "+doors+" "+beds); ok(was.keySet().stream().noneMatch(b->l.getBlockState(b).is(Blocks.JIGSAW)),"без технічних блоків");
    ok(Hamlet.around(l,net.minecraft.world.entity.npc.Villager.class,Site.top(l,c.getX(),c.getZ()).getCenter(),60).size()>=9,"жителі є"); ok(!Hamlet.around(l,net.minecraft.world.entity.animal.IronGolem.class,Site.top(l,c.getX(),c.getZ()).getCenter(),60).isEmpty(),"голем є");
    int size=Quests.data(p).getCompound("hamlet").sizeInBytes(); ok(size<4000000,"вага запису: "+size);
    Quests.cancel(p); ok(!Hamlet.stands(p),"хутір прибрано"); for(var e:was.entrySet()) if(!l.getBlockState(e.getKey()).equals(e.getValue())) throw new GameTestAssertException("земля не вернулася: "+e.getKey()+" "+l.getBlockState(e.getKey())+" було "+e.getValue());
    new java.io.PrintStream(System.out,true,java.nio.charset.StandardCharsets.UTF_8).println("[RASY] РАСА pace пройдено, запис хутора "+size); p.discard(); l.getServer().getPlayerList().remove(p);
  }
  static BlockPos place(ServerPlayer p){ return (BlockPos)call(Trail.of(p).stage(),"goal",Trail.of(p)); }
  static void far(ServerPlayer p,Folk k,double most){
    race(p,k,1); Quests.data(p).putBoolean("first",true); ok(Quests.quest(p)==2&&Quests.start(p),k.id+" II почато"); wait(p,()->Trail.of(p).s().contains("to"),k.id+": мету знайдено"); near(p,BlockPos.of(Trail.of(p).s().getLong("to")),most,k.id+" II"); Quests.cancel(p);
  }
}
