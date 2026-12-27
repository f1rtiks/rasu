package rasytest.client;
import static rasytest.client.Shots.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import ua.rasy.*;
import ua.rasy.mavka.*;
/** Знімки Мавки: gradle runClient -Pmavka. */
@EventBusSubscriber(modid="rasytest",value=Dist.CLIENT)
public class MavkaShots {
  record Do(int after,Runnable a){} static final List<Do> LIST=new ArrayList<>(); static int t,at; static boolean made;
  static void add(int after,Runnable a){ LIST.add(new Do(after,a)); }
  static void pic(int after,String n){ add(after,()->shot("mavka_"+n)); add(4,()->{}); }
  static void cmd(ServerPlayer p,String c){ p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(),c); }
  static void up(ServerPlayer p,int tier){ while(Mavka.KIN.tier(p)<tier){ Quests.complete(p); p.setExperienceLevels(200); Quests.evolve(p); Quests.second(p); } p.setExperienceLevels(47); }
  static void look(ServerPlayer p,BlockPos b,double dx,double dy,double dz){ p.teleportTo(p.serverLevel(),b.getX()+.5+dx,b.getY()+dy,b.getZ()+.5+dz,0,0); p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,b.getCenter()); }
  /** -Pmavka=siege: лише вибір раси й облога. */
  static final boolean SIEGE="siege".equals(System.getProperty("rasy.mavka.only"));
  static BlockPos O;
  static {
    var mc=Minecraft.getInstance();
    add(40,()->{ if(mc.screen==null) at--; }); add(60,()->wheel(-1)); pic(60,"01_race"); add(10,()->mc.screen.keyPressed(257,0,0)); pic(26,"02_toast");
    add(30,()->{ mc.setScreen(null); try{ UiShots.quest(1,"L",100); }catch(Exception x){ x.printStackTrace(); } srv(p->{ p.server.setDifficulty(Difficulty.NORMAL,true); p.serverLevel().setDayTime(6000); cmd(p,"gamerule doMobSpawning false"); cmd(p,"gamerule doDaylightCycle false"); cmd(p,"fillbiome ~-24 -62 ~-24 ~24 -50 ~24 forest"); p.setInvulnerable(true); O=p.blockPosition(); }); });
    if(!SIEGE){
    add(60,()->srv(p->{ Quests.start(p); var f=p.serverLevel().getEntity(MavkaQuests.state(p).getUUID("fox")); if(f instanceof Mob m) m.setNoAi(true); p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,f.position()); })); pic(30,"03_fox"); pic(120,"04_fox_overlay");
    add(5,()->srv(p->{ Quests.cancel(p); for(int i=0;i<4;i++) p.serverLevel().setBlockAndUpdate(O.offset(-3+i*2,0,5),Rasy.SPROUT.get().defaultBlockState().setValue(SproutBlock.AGE,i)); for(int i=0;i<2;i++) p.serverLevel().setBlockAndUpdate(O.offset(5+i,0,5),(i==0?Blocks.AZALEA_LEAVES:Rasy.BURNING.get()).defaultBlockState()); look(p,O.offset(1,0,5),0,1,-5); p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Rasy.SEED.get())); })); pic(60,"05_blocks");
    add(5,()->srv(p->{ up(p,2); Quests.start(p); })); pic(100,"06_escort");
    }
    add(5,()->srv(p->{ Quests.cancel(p); up(p,3); p.serverLevel().setDayTime(13500); p.teleportTo(O.getX()+.5,O.getY(),O.getZ()-10); System.out.println("[UI] IV "+Quests.quest(p)+" "+Quests.start(p)+" "+MavkaQuests.state(p).getLong("pos")+" "+p.blockPosition()+" "+p.level().getBiome(p.blockPosition()).getRegisteredName()); var b=BlockPos.of(MavkaQuests.state(p).getLong("pos")); look(p,b.above(4),0,-3,-13); })); add(560,()->srv(p->{ var b=BlockPos.of(MavkaQuests.state(p).getLong("pos")); look(p,b.above(4),0,-3,-12); p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.WATER_BUCKET)); })); pic(30,"07_siege"); pic(400,"07_siege2");
    if(!SIEGE){
    add(5,()->srv(p->{ Quests.cancel(p); up(p,4); Quests.start(p); var m=MavkaQuests.state(p); m.putInt("stage",2); m.putInt("age",4); m.putInt("wait",1); m.putString("dim","minecraft:overworld"); var b=O.offset(0,0,20); m.putLong("pos",b.asLong()); })); add(30,()->srv(p->{ look(p,O.offset(0,14,20),0,-6,-26); p.serverLevel().setDayTime(6000); })); pic(120,"08_world_tree");
    add(5,()->srv(p->{ up(p,5); Quests.showStatus(p); })); add(100,()->srv(p->Quests.sendState(p,true))); pic(100,"09_tree"); add(5,()->click(178*4,150*4)); pic(20,"10_skill"); add(5,()->click(140*4,186*4)); pic(20,"11_quest1"); add(5,()->click(196*4,52*4)); pic(20,"12_quest5"); add(5,()->mc.screen.keyPressed(256,0,0)); pic(60,"13_hud");
    }
    add(20,()->{ System.out.println("[UI] DONE"); mc.stop(); });
  }
  @SubscribeEvent static void tick(ClientTickEvent.Post e){
    if(!Boolean.getBoolean("rasy.mavka")) return; var mc=Minecraft.getInstance();
    if(!made){ if(mc.screen instanceof TitleScreen&&++t>20){ made=true; t=0; var set=new LevelSettings("mavka"+System.currentTimeMillis(),GameType.SURVIVAL,false,Difficulty.NORMAL,true,new GameRules(),WorldDataConfiguration.DEFAULT);
      mc.createWorldOpenFlows().createFreshLevel(set.levelName(),set,new WorldOptions(42,false,false),r->r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),mc.screen); } return; }
    if(mc.player==null||at>=LIST.size()) return; if(++t<LIST.get(at).after) return; t=0; System.out.println("[STEP] "+at); LIST.get(at++).a.run();
  }
}
