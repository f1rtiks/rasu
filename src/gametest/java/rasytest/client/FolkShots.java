package rasytest.client;
import static rasytest.client.Shots.*;
import com.cyberday1.neoorigins.api.NeoOriginsAPI;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import ua.rasy.*;
import ua.rasy.folk.*;
/** Дерева, книги, оверлеї рас-Folk і гора: gradle runClient -Pfolk або -Pfolk=chort,molfar. Знімки в run/screenshots. */
@EventBusSubscriber(modid="rasytest",value=Dist.CLIENT)
public class FolkShots {
  record Do(int after,Runnable a){} static final List<Do> LIST=new ArrayList<>(); static int t,at; static boolean made;
  static void add(int after,Runnable a){ LIST.add(new Do(after,a)); }
  static {
    var mc=Minecraft.getInstance(); var only=List.of(System.getProperty("rasy.folk.only","").split(","));
    add(40,()->{ if(mc.screen==null) at--; }); add(30,()->mc.screen.keyPressed(257,0,0)); add(40,()->mc.setScreen(null)); add(1,()->srv(p->{ p.server.setDifficulty(Difficulty.PEACEFUL,true); p.setInvulnerable(true); p.serverLevel().setDayTime(18000); }));
    for(var k:Kins.ALL) if(k instanceof Folk f&&(only.get(0).isEmpty()||only.contains(f.id))){
      add(5,()->srv(p->{ NeoOriginsAPI.setOrigin(p,net.minecraft.resources.ResourceLocation.parse("neoorigins:origin"),Rasy.id(f.id+"_5")); p.getInventory().clearContent(); for(int i=1;i<=5;i++) NeoOriginsAPI.setOrigin(p,net.minecraft.resources.ResourceLocation.parse("neoorigins:origin"),Rasy.id(f.id+"_"+i)); Quests.second(p); int s=0; for(var b:Rasy.BOOKS.values()) if(s<9) p.getInventory().setItem(s++,new ItemStack(b.get())); for(var b:Rasy.RELICS.values()) if(s<9) p.getInventory().setItem(s++,new ItemStack(b.get())); }));
      add(30,()->srv(p->Quests.sendState(p,true))); add(70,()->shot("folk_"+f.id+"_tree")); add(4,()->{ if(mc.screen!=null) mc.screen.keyPressed(256,0,0); }); add(40,()->{ mc.setScreen(null); }); add(10,()->shot("folk_"+f.id+"_hud"));
    }
    if(only.get(0).isEmpty()||only.contains("mountain")){ add(5,()->srv(p->{ p.setGameMode(GameType.SPECTATOR); var l=p.server.getLevel(Trials.MOUNTAIN); p.teleportTo(l,900,1240,-260,0,20); })); add(160,()->{ mc.options.hideGui=true; }); add(2,()->shot("folk_mountain")); }
    add(20,()->{ System.out.println("[UI] DONE"); mc.stop(); });
  }
  @SubscribeEvent static void tick(ClientTickEvent.Post e){
    if(!Boolean.getBoolean("rasy.folk")) return; var mc=Minecraft.getInstance();
    if(!made){ if(mc.screen instanceof TitleScreen&&++t>20){ made=true; t=0; var set=new LevelSettings("folk"+System.currentTimeMillis(),GameType.SURVIVAL,false,Difficulty.NORMAL,true,new GameRules(),WorldDataConfiguration.DEFAULT);
      mc.createWorldOpenFlows().createFreshLevel(set.levelName(),set,new WorldOptions(42,false,false),r->r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),mc.screen); } return; }
    if(mc.player==null||at>=LIST.size()) return; if(++t<LIST.get(at).after) return; t=0; System.out.println("[STEP] "+at); LIST.get(at++).a.run();
  }
}
