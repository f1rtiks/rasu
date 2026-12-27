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
    Runnable clean=()->{ hold=p->{}; srv(p->{ wipe(p); for(int i=-7;i<=7;i++) p.serverLevel().setBlockAndUpdate(o(i,0),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()); }); cam(CameraType.FIRST_PERSON); };
    if(only.contains("vovkulaka")){
      add(40,()->srv(p->{ race(p,"vovkulaka",3); time(p,18000); look(p,0,0,-5,0,1.4,0); })); add(4,()->hold(p->Look.show(p,Look.at(Look.STUMP,O)))); pic(60,"v1_stump");
      add(1,()->{ srv(p->{ look(p,0,0,-6,0,1,0); mob(p,EntityType.WOLF,"a",-3,0,200); mob(p,EntityType.WOLF,"b",0,1,170); mob(p,EntityType.WOLF,"c",3.5,0,150); }); }); add(4,()->hold(p->Look.show(p,Look.on(Look.GHOST,E.get("a")).n(0),Look.on(Look.GHOST,E.get("b")).n(1),Look.on(Look.GHOST,E.get("c")).n(2)))); pic(50,"v1_ghosts"); add(40,()->{ clean.run(); srv(p->{ look(p,0,0,-6,0,1.4,0); Look.show(p,Look.at(Look.PULL,O)); }); }); pic(18,"v1_pull");
      add(60,()->{ srv(p->{ look(p,0,0,-9,0,.5,4); }); hold(p->Look.show(p,Look.at(Look.SCENT,o(5,5)).n(1),Look.at(Look.SCENT,o(-5,5)).n(0))); mc.options.keyShift.setDown(true); }); pic(80,"v2_scent"); add(1,()->{ mc.options.keyShift.setDown(false); clean.run(); });
      add(80,()->srv(p->{ look(p,0,0,-6,0,1.4,0); mob(p,EntityType.WOLF,"a",0,0,160); })); add(4,()->hold(p->Look.show(p,Look.on(Look.ALPHA,E.get("a")).v(1,0)))); pic(70,"v3_choice"); add(1,()->{ clean.run(); srv(p->Look.show(p,Look.at(Look.MERCY,O).yaw(170))); }); pic(70,"v3_mercy"); add(70,()->srv(p->Look.show(p,Look.at(Look.ASH,O).yaw(170)))); pic(20,"v3_ash");
      add(60,()->srv(p->{ look(p,0,0,-7,0,1.6,0); mob(p,EntityType.PILLAGER,"a",-3,0,180); mob(p,EntityType.VINDICATOR,"b",0,2,180); mob(p,EntityType.PILLAGER,"c",4,0,180); })); add(4,()->hold(p->Look.show(p,Look.on(Look.HUNTER,E.get("a")).n(1),Look.on(Look.HUNTER,E.get("b")).n(3),Look.on(Look.HUNTER,E.get("c")).n(1),Look.on(Look.THREAD,E.get("a")).n(E.get("b").getId())))); pic(60,"v4_hunters");
      add(1,()->{ clean.run(); cam(CameraType.THIRD_PERSON_FRONT); srv(p->Look.show(p,Look.on(Look.MORPH,p))); }); pic(10,"v5_morph"); add(40,clean);
    }
    if(only.contains("chuhaister")){
      add(40,()->srv(p->{ race(p,"chuhaister",1); time(p,6000); look(p,-6,1,-5,2,0,2); })); add(4,()->hold(p->Look.show(p,Look.at(Look.TRACK,O).v(1,1).yaw(-90),Look.at(Look.TRACK,o(20,0)).yaw(0).n(1)))); pic(90,"c1_track"); pic(14,"c1_track2");
      add(1,()->{ clean.run(); srv(p->{ time(p,13500); look(p,0,0,0,-20,3,0); }); cam(CameraType.THIRD_PERSON_BACK); hold(p->{ Look.show(p,Look.on(Look.BELL,p)); Look.show(p,Look.at(Look.DONG,p.position()).v(1,0)); }); }); pic(70,"c2_bell"); add(1,()->cam(CameraType.THIRD_PERSON_FRONT)); pic(12,"c2_bell_front");
      int[] g={0}; add(1,()->{ clean.run(); cam(CameraType.THIRD_PERSON_BACK); srv(p->{ time(p,13000); look(p,0,0,-1,0,0,8); }); hold(p->Look.show(p,Look.at(Look.DANCE,O).n(1|26<<4).v(.6,0).age(g[0]+=20))); }); pic(75,"c3_dance"); add(1,()->srv(p->Look.show(p,Look.at(Look.BEAT,O).n(1)))); pic(6,"c3_beat");
      for(int z=0;z<4;z++){ int n=z; add(1,()->{ clean.run(); cam(CameraType.THIRD_PERSON_BACK); srv(p->{ time(p,6000); look(p,0,0,-3,8,3,3); }); hold(p->Look.show(p,Look.on(Look.BELT,p).n(n).v(1,0).yaw(90))); }); if(z==1) add(30,()->srv(p->Look.show(p,Look.at(Look.ROCK,o(3,1)),Look.at(Look.ROCK,o(5,-2)).age(12)))); pic(z==1?16:60,"c5_belt"+z); }
      add(1,clean);
    }
    if(only.contains("moroznyk")){
      add(40,()->srv(p->{ race(p,"moroznyk",1); time(p,14000); look(p,-3,2,-7,0,.5,0); p.serverLevel().setBlockAndUpdate(O,net.minecraft.world.level.block.Blocks.CAMPFIRE.defaultBlockState()); })); add(4,()->hold(p->Look.show(p,Look.at(Look.FROST,O).v(0,0)))); pic(60,"z1_fire"); add(1,()->{ srv(p->{ p.serverLevel().setBlockAndUpdate(O,net.minecraft.world.level.block.Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT,false)); Look.show(p,Look.at(Look.FREEZE,O)); }); hold(p->Look.show(p,Look.at(Look.FROST,O).v(1,0))); }); pic(12,"z1_freeze"); pic(60,"z1_flower");
      add(1,()->{ clean.run(); cam(CameraType.THIRD_PERSON_FRONT); srv(p->{ time(p,6000); look(p,0,0,0,8,1.6,0); }); hold(p->Look.show(p,Look.on(Look.HEART,p).v(.9,0))); }); pic(60,"z2_heart"); add(1,()->hold(p->Look.show(p,Look.on(Look.HEART,p).v(.2,1)))); pic(60,"z2_melt");
      add(1,()->{ clean.run(); srv(p->{ look(p,0,0,-8,0,2,0); mob(p,EntityType.IRON_GOLEM,"g",0,3,180); }); }); add(4,()->hold(p->{ Look.show(p,Look.on(Look.SNOW,p).v(.4,0).yaw(60)); Look.show(p,Look.on(Look.GLARE,E.get("g"))); })); pic(50,"z3_coming"); add(1,()->hold(p->{ Look.show(p,Look.on(Look.SNOW,p).v(1,0).yaw(60)); Look.show(p,Look.on(Look.GLARE,E.get("g"))); })); pic(90,"z3_storm");
      add(1,()->{ clean.run(); srv(p->{ time(p,18000); look(p,0,1,-12,0,3,0); }); hold(p->{ var l=new ArrayList<Look>(); for(int i=0;i<4;i++) l.add(Look.at(Look.GEYSER,o(-9+6*i,i%2*3)).n(i).v(i==0?1:0,i<3?6.7:0).yaw(i%2==0?-63:-117)); Look.show(p,l); }); }); pic(90,"z4_springs"); add(1,()->srv(p->Look.show(p,Look.at(Look.SHATTER,o(-9,0))))); pic(18,"z4_shatter"); add(1,clean);
    }
    if(only.contains("chort")){
      java.util.function.ToIntFunction<net.minecraft.world.item.Item> id=net.minecraft.core.registries.BuiltInRegistries.ITEM::getId;
      add(40,()->srv(p->{ race(p,"chort",1); time(p,6000); look(p,0,0,-5,0,1.8,0); mob(p,EntityType.VILLAGER,"a",-2,0,180); mob(p,EntityType.VILLAGER,"b",2,0,180); })); add(4,()->hold(p->Look.show(p,Look.on(Look.CLOUD,E.get("a")).n(id.applyAsInt(net.minecraft.world.item.Items.MUSHROOM_STEW)),Look.on(Look.CLOUD,E.get("b")).n(id.applyAsInt(net.minecraft.world.item.Items.BOOK)).v(1,0)))); pic(60,"d1_cloud"); add(1,()->srv(p->{ var l=Look.on(Look.TRADE,E.get("a")).at(p.position()); Look.show(p,l.n(id.applyAsInt(net.minecraft.world.item.Items.MUSHROOM_STEW)),l.v(1,0).n(id.applyAsInt(net.minecraft.world.item.Items.STONE_PICKAXE))); })); pic(9,"d1_trade");
      add(1,()->{ clean.run(); srv(p->{ time(p,14500); look(p,0,0,-6,0,1.8,0); mob(p,EntityType.VILLAGER,"a",-3,0,180); mob(p,EntityType.VILLAGER,"b",0,0,180); mob(p,EntityType.VILLAGER,"c",3,0,180); }); }); add(4,()->hold(p->Look.show(p,Look.on(Look.SAY,E.get("a")).n(1),Look.on(Look.SAY,E.get("b")).n(2|4).v(1,0),Look.on(Look.SAY,E.get("c")).n(id.applyAsInt(net.minecraft.world.item.Items.APPLE)<<3)))); pic(60,"d2_say"); add(1,()->srv(p->Look.show(p,Look.at(Look.HORNS,E.get("b").position()).yaw(180).n(1)))); pic(26,"d2_horns");
      add(1,()->{ clean.run(); srv(p->look(p,0,0,-5,0,1.4,0)); hold(p->Look.show(p,Look.at(Look.POTS,O).yaw(0).n(2).v(.6,0))); }); pic(70,"d3_show"); add(1,()->{ hold(p->Look.show(p,Look.at(Look.POTS,O).yaw(0).v(1,0))); srv(p->Look.show(p,Look.at(Look.SWAP,O).n(0|2<<2).v(1.4,0))); }); pic(10,"d3_swap"); add(40,()->srv(p->Look.show(p,Look.at(Look.OPEN,O).v(1,0)))); pic(10,"d3_win");
      add(1,()->{ clean.run(); srv(p->{ look(p,0,0,-5,0,1.4,0); p.serverLevel().setBlockAndUpdate(O,net.minecraft.world.level.block.Blocks.GOLD_BLOCK.defaultBlockState()); mob(p,EntityType.PIGLIN,"a",-3,1,180); mob(p,EntityType.PIGLIN_BRUTE,"b",3,1,180); mob(p,EntityType.PIGLIN,"c",5,1,180); }); }); add(4,()->hold(p->Look.show(p,Look.at(Look.CROWN,O.above()),Look.on(Look.GAZER,E.get("a")).n(0),Look.on(Look.GAZER,E.get("b")).n(1),Look.on(Look.GAZER,E.get("c")).n(2)))); pic(60,"d4_crown"); add(1,()->{ clean.run(); srv(p->{ look(p,0,0,0,-8,1.6,0); Look.show(p,Look.at(Look.ALARM,O)); }); cam(CameraType.THIRD_PERSON_FRONT); hold(p->Look.show(p,Look.on(Look.CROWNED,p).v(.7,0))); }); pic(24,"d4_run");
      add(1,()->{ clean.run(); srv(p->look(p,.5,0,-5,.5,1.8,0)); hold(p->Look.show(p,Look.at(Look.SLAB,O).yaw(0).n(2))); }); pic(70,"d5_slab"); add(1,()->{ hold=p->{}; srv(p->Look.show(p,Look.at(Look.SIGN,O).yaw(0).n(11))); }); pic(16,"d5_sign"); add(60,()->{ srv(p->look(p,0,0,0,-8,1.6,0)); cam(CameraType.THIRD_PERSON_FRONT); hold(p->Look.show(p,Look.on(Look.BRANDS,p).n(11))); }); pic(40,"d5_brands"); add(1,clean);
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
