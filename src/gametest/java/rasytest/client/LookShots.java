package rasytest.client;
import static rasytest.client.Shots.*;
import com.cyberday1.neoorigins.api.NeoOriginsAPI;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import ua.rasy.*;
import ua.rasy.mavka.*;
import ua.rasy.upyr.*;
/** Сцени квестів: gradle runClient -Plook=upyr, mavka, molfar або кілька через кому. Знімки в run/screenshots. */
@EventBusSubscriber(modid="rasytest",value=Dist.CLIENT)
public class LookShots {
  record Do(int after,Runnable a){} static final List<Do> LIST=new ArrayList<>(); static int t,at,ticks; static boolean made; static BlockPos O; static final Map<String,Entity> E=new HashMap<>();
  /** Те, що сервер повторює щосекунди, як робить квест. */
  static Consumer<ServerPlayer> hold=p->{};
  static void add(int after,Runnable a){ LIST.add(new Do(after,a)); }
  static void pic(int after,String n){ add(after,()->shot("look_"+n)); add(3,()->{}); }
  static void hold(Consumer<ServerPlayer> f){ hold=f; srv(f); }
  static void look(ServerPlayer p,double x,double y,double z,double tx,double ty,double tz){ p.teleportTo(p.serverLevel(),O.getX()+x,O.getY()+y,O.getZ()+z,0,0); p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,new Vec3(O.getX()+tx,O.getY()+ty,O.getZ()+tz)); }
  static void time(ServerPlayer p,long t){ p.serverLevel().setDayTime(t); }
  static void cam(CameraType c){ Minecraft.getInstance().options.setCameraType(c); }
  static void race(ServerPlayer p,String r,int tier){ NeoOriginsAPI.setOrigin(p,net.minecraft.resources.ResourceLocation.parse("neoorigins:origin"),Rasy.id(r+"_"+tier)); Quests.second(p); Quests.second(p); }
  static Mob mob(ServerPlayer p,EntityType<? extends Mob> y,String k,double x,double z,float yaw){ Mob m=y.create(p.serverLevel()); m.moveTo(O.getX()+x,O.getY(),O.getZ()+z,yaw,0); m.setNoAi(true); m.setYBodyRot(yaw); m.setYHeadRot(yaw); m.setPersistenceRequired(); p.serverLevel().addFreshEntity(m); E.put(k,m); return m; }
  static void wipe(ServerPlayer p){ E.values().forEach(Entity::discard); E.clear(); }
  static BlockPos o(int x,int z){ return O.offset(x,0,z); }
  static {
    var mc=Minecraft.getInstance(); var only=List.of(System.getProperty("rasy.look.only","").split(","));
    add(40,()->{ if(mc.screen==null) at--; }); add(30,()->mc.screen.keyPressed(257,0,0)); add(40,()->mc.setScreen(null)); add(1,()->srv(p->{ p.server.setDifficulty(Difficulty.NORMAL,true); p.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false,p.server); p.server.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,p.server); p.setInvulnerable(true); O=p.blockPosition(); time(p,14000); p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(),"fillbiome ~-40 -62 ~-40 ~40 -30 ~40 forest"); }));
    if(only.contains("upyr")){
      add(40,()->{ srv(p->{ race(p,"upyr",1); time(p,23300); look(p,0,0,0,-20,2,0); }); cam(CameraType.THIRD_PERSON_FRONT); });
      int[] g={0}; add(20,()->hold(p->Look.show(p,Look.on(Look.GAZE,p).v(Math.min(3,++g[0])/3.0,0)))); pic(56,"u1_gaze"); add(1,()->{ cam(CameraType.FIRST_PERSON); srv(p->look(p,0,0,0,20,3,0)); }); pic(20,"u1_gaze_first"); add(1,()->srv(p->Look.show(p,Look.on(Look.SEAL,p)))); pic(12,"u1_seal"); add(10,()->{ hold=p->{}; cam(CameraType.THIRD_PERSON_FRONT); }); pic(10,"u1_seal_hand");
      add(20,()->{ cam(CameraType.FIRST_PERSON); srv(p->{ time(p,15000); look(p,3.4,0,-1.2,0,1.2,.4); mob(p,EntityType.VILLAGER,"v",0,0,20); mob(p,EntityType.ZOMBIE,"z",1.4,1,200); }); }); add(20,()->srv(p->Look.show(p,Look.on(Look.BITE,E.get("v")).n(E.get("z").getId()),Look.on(Look.BITTEN,E.get("v"))))); add(1,()->hold(p->Look.show(p,Look.on(Look.BITTEN,E.get("v"))))); pic(14,"u2_bite"); pic(110,"u2_marked");
      add(1,()->{ cam(CameraType.THIRD_PERSON_BACK); srv(p->{ wipe(p); look(p,0,0,0,0,1,20); }); hold(p->Look.show(p,Look.on(Look.CARRY,p).v(.2,0))); }); add(40,()->srv(p->Look.show(p,Look.on(Look.KNOCK,p).yaw(90)))); pic(6,"u4_carry"); add(1,()->{ hold(p->Look.show(p,Look.on(Look.CARRY,p).v(1,0))); cam(CameraType.THIRD_PERSON_FRONT); }); pic(40,"u4_carry_front"); add(1,()->{ cam(CameraType.FIRST_PERSON); srv(p->Look.show(p,Look.on(Look.KNOCK,p).yaw(90))); }); pic(6,"u4_knock_first");
      add(5,()->{ hold=p->{}; srv(p->{ race(p,"upyr",3); time(p,18000); look(p,0,0,-7,0,1.6,0); System.out.println("[UI] IV "+Quests.quest(p)+Quests.start(p)); var d=Quests.data(p); d.putInt("tx",O.getX()); d.putInt("tz",O.getZ()); d.putInt("len",50); UpyrQuests.placeCoffin(p,O); }); }); pic(34,"u5_rise1"); pic(42,"u5_rise2"); pic(36,"u5_rise3"); pic(40,"u5_rise4"); pic(110,"u5_fight"); add(1,()->srv(p->{ var w=(LivingEntity)p.serverLevel().getEntity(Quests.data(p).getUUID("boss")); w.setInvulnerable(false); w.moveTo(O.getX()+.5,O.getY(),O.getZ()+.5,180,0); w.hurt(p.damageSources().playerAttack(p),5000); })); pic(20,"u6_kneel"); pic(24,"u6_melt");
      add(40,()->{ cam(CameraType.THIRD_PERSON_FRONT); srv(p->{ look(p,0,0,0,0,1,20); Look.show(p,Look.on(Look.BATS,p)); }); }); pic(6,"u7_bats"); add(1,()->cam(CameraType.FIRST_PERSON));
    }
    if(only.contains("mavka")){
      add(40,()->srv(p->{ race(p,"mavka",1); time(p,18000); look(p,0,0,-4,0,.8,0); for(int i=0;i<3;i++) mob(p,i==0?EntityType.ZOMBIE:i==1?EntityType.SPIDER:EntityType.SKELETON,"e"+i,-3+i*3,3.2-(i==1?0:.6),180); }));
      add(5,()->hold(p->{ Look.show(p,Look.at(Look.SPROUT,O).v(.55,.6)); E.values().forEach(e->Look.show(p,Look.on(Look.EYES,e))); })); pic(50,"m1_sprout"); add(1,()->hold(p->Look.show(p,Look.at(Look.SPROUT,O).v(.1,1),Look.at(Look.SPROUT,o(3,0)).v(1,1)))); add(1,()->srv(LookShots::wipe)); pic(40,"m1_ages");
      add(1,()->{ hold=p->{}; srv(p->{ race(p,"mavka",1); look(p,0,0,-5,0,1.8,0); mob(p,EntityType.ALLAY,"w",.5,.5,180); mob(p,EntityType.ALLAY,"w2",4.5,1.5,180); }); }); add(4,()->hold(p->Look.show(p,Look.on(Look.WISP,E.get("w")).n(1).v(0,0),Look.on(Look.WISP,E.get("w2")).n(-1).v(-1,0),Look.at(Look.SONG,O.getCenter().add(60,0,40))))); pic(60,"m2_wisp"); add(1,()->{ hold=p->{}; srv(p->{ wipe(p); Look.show(p,Look.at(Look.GIFT,O).n(2)); }); }); pic(22,"m2_gift"); pic(22,"m2_gift2");
      add(1,()->srv(p->{ look(p,-1,0,-5,0,1.2,0); mob(p,EntityType.HORSE,"d",.5,.5,110); mob(p,EntityType.HORSE,"d2",6.5,2.5,60); })); add(4,()->hold(p->Look.show(p,Look.on(Look.DEER,E.get("d")).v(.6,0).n(4),Look.on(Look.DEER,E.get("d2")).v(1,0).n(-2)))); pic(70,"m3_deer"); add(1,()->{ hold=p->{}; srv(LookShots::wipe); });
      add(40,()->srv(p->{ race(p,"mavka",3); look(p,0,0,-10,0,3,0); var sv=p.getServer(); int fy=O.getY(); for(int fx=-48;fx<48;fx+=24) for(int fz=-48;fz<48;fz+=24) sv.getCommands().performPrefixedCommand(sv.createCommandSourceStack().withSuppressedOutput(),"fillbiome "+(O.getX()+fx)+" "+(fy-4)+" "+(O.getZ()+fz)+" "+(O.getX()+fx+24)+" "+(fy+24)+" "+(O.getZ()+fz+24)+" minecraft:forest"); System.out.println("[UI] IV "+Quests.quest(p)+Quests.start(p)); var b=BlockPos.of(MavkaQuests.state(p).getLong("pos")); var d=b.subtract(O); look(p,d.getX()+.5,0,d.getZ()-9,d.getX()+.5,4,d.getZ()+.5); })); pic(56,"m4_grow"); pic(100,"m4_face"); add(20,()->srv(p->{ try{ var c=Class.forName("ua.rasy.mavka.HeartTrial"); var f=c.getDeclaredMethod("ignite",ServerLevel.class,net.minecraft.nbt.CompoundTag.class,BlockPos.class); f.setAccessible(true); for(int i=0;i<14;i++) f.invoke(null,p.serverLevel(),MavkaQuests.state(p),null); }catch(Exception x){ x.printStackTrace(); } })); pic(50,"m4_smoulder"); pic(110,"m4_burn"); pic(130,"m4_char"); add(1,()->srv(Quests::cancel)); pic(20,"m4_sink");
      add(60,()->srv(p->{ race(p,"mavka",4); Quests.start(p); var m=MavkaQuests.state(p); m.putInt("stage",2); m.putString("dim","minecraft:overworld"); m.putLong("pos",O.asLong()); p.serverLevel().setBlockAndUpdate(O,Rasy.SPROUT.get().defaultBlockState()); look(p,0,3,-24,0,9,0); p.getAbilities().flying=true; p.setNoGravity(true); time(p,1000); }));
      for(int i=1;i<=4;i++){ int n=i; add(30,()->srv(p->{ var m=MavkaQuests.state(p); m.putInt("age",n); m.putInt("wait",n<4?45:12); m.putInt("grow",6); })); pic(n==1?64:78,"m5_part"+n); if(n==1) pic(30,"m5_part1b"); add(80,()->{}); } pic(1,"m5_done"); add(120,()->srv(p->p.setNoGravity(false)));
    }
    if(only.contains("molfar")){
      add(40,()->srv(p->{ race(p,"molfar",1); time(p,18000); look(p,0,0,-9,0,2,0); for(var x:new int[]{-5,0,5}) p.serverLevel().setBlockAndUpdate(o(x,x==0?3:0),Rasy.MARK.get().defaultBlockState()); }));
      add(5,()->hold(p->Look.show(p,Look.at(Look.ROD,o(-5,0)).v(1,0),Look.at(Look.ROD,o(0,3)).v(.5,0),Look.at(Look.ROD,o(5,0)).v(0,0)))); pic(60,"o1_rods"); add(1,()->hold(p->Look.show(p,Look.at(Look.ROD,o(-5,0)).v(1,0),Look.at(Look.ROD,o(0,3)).v(0,.9)))); pic(60,"o2_sky"); add(1,()->srv(p->Look.show(p,Look.at(Look.FLASH,O)))); pic(2,"o2_flash");
      add(100,()->{ hold(p->{ for(int i=0;i<4;i++) Look.show(p,Look.at(Look.ALTAR,o(-6+i*4,0)).n(i).v(i==1?1:0,0)); Look.show(p,Look.at(Look.SIGNS,o(0,20)).n(2|0<<2|3<<4|1<<6|1<<8)); }); srv(p->look(p,0,0,-7,0,2,0)); }); pic(60,"o3_altars"); add(1,()->srv(p->look(p,0,0,-7,0,11,20))); pic(60,"o3_signs"); pic(50,"o3_signs2"); add(1,()->{ hold=p->{}; srv(p->Look.show(p,Look.at(Look.WAVE,o(0,14)).n(2|0<<2|3<<4|1<<6))); }); pic(9,"o4_wave");
    }
    add(20,()->{ System.out.println("[UI] DONE"); mc.stop(); });
  }
  @SubscribeEvent static void tick(ClientTickEvent.Post e){
    if(!Boolean.getBoolean("rasy.look")) return; var mc=Minecraft.getInstance();
    if(!made){ if(mc.screen instanceof TitleScreen&&++t>20){ made=true; t=0; var set=new LevelSettings("look"+System.currentTimeMillis(),GameType.SURVIVAL,false,Difficulty.NORMAL,true,new GameRules(),WorldDataConfiguration.DEFAULT);
      mc.createWorldOpenFlows().createFreshLevel(set.levelName(),set,new WorldOptions(42,false,false),r->r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),mc.screen); } return; }
    if(mc.player==null||at>=LIST.size()) return; if(++ticks%20==0){ var h=hold; srv(h); } if(++t<LIST.get(at).after) return; t=0; System.out.println("[STEP] "+at); LIST.get(at++).a.run();
  }
}
