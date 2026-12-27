package rasytest.client;
import com.cyberday1.neoorigins.api.NeoOriginsAPI;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import ua.rasy.Rasy;
@EventBusSubscriber(modid="rasytest",value=Dist.CLIENT)
public class Shots {
  static int t=0,wait=0,step=0; static boolean made;
  static void shot(String n){ var mc=Minecraft.getInstance(); Screenshot.grab(mc.gameDirectory,n+".png",mc.getMainRenderTarget(),c->System.out.println("[SHOT] "+n)); }
  static void UQ(net.minecraft.server.level.ServerPlayer p){ p.setGameMode(GameType.SURVIVAL); for(int i=0;i<2;i++){ ua.rasy.Quests.complete(p); p.setExperienceLevels(200); ua.rasy.Quests.evolve(p); ua.rasy.Quests.second(p); } }
  static void wheel(int d){ var mc=Minecraft.getInstance(); mc.screen.mouseScrolled(10,10,0,d); }
  static void click(double x,double y){ var sc=Minecraft.getInstance().screen; double k=Math.min(sc.width/1600.0,sc.height/900.0); sc.mouseClicked((sc.width-1600*k)/2+x*k,(sc.height-900*k)/2+y*k,0); }
  static void srv(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> f){ var s=Minecraft.getInstance().getSingleplayerServer(); s.execute(()->f.accept(s.getPlayerList().getPlayers().get(0))); }
  @SubscribeEvent static void tick(ClientTickEvent.Post e){
    if(!Boolean.getBoolean("rasy.shots")) return; var mc=Minecraft.getInstance();
    if(!made){ if(mc.screen instanceof TitleScreen && ++t>20){ made=true; t=0; var set=new LevelSettings("shots"+System.currentTimeMillis(),GameType.SURVIVAL,false,Difficulty.PEACEFUL,true,new GameRules(),WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(set.levelName(),set,new WorldOptions(42,false,false),r->r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),mc.screen); } return; }
    if(mc.player==null) return; if(++t<wait) return; t=0; wait=60;
    System.out.println("[STEP] "+step+" screen="+(mc.screen==null?"-":mc.screen.getClass().getSimpleName()));
    double k=1; switch(step++){
      case 0->{ if(mc.screen==null) step=0; wait=60; }
      case 1->{ shot("01_race"); wheel(-1); wait=4; }
      case 2->{ shot("02_portal"); wait=40; }
      case 3->{ shot("03_second"); for(int i=0;i<6;i++) wheel(-1); }
      case 4->{ shot("04_far"); for(int i=0;i<7;i++) wheel(1); }
      case 5->{ mc.screen.keyPressed(256,0,0); System.out.println("[ESC] "+(mc.screen!=null)); mc.screen.keyPressed(257,0,0); wait=30; }
      case 6->{ shot("05_toast"); srv(p->p.serverLevel().setDayTime(18000)); wait=100; }
      case 7->{ mc.setScreen(new InventoryScreen(mc.player)); wait=80; }
      case 8->{ shot("06_inventory"); mc.screen.children().stream().filter(c->c.getClass().getName().contains("InventoryButton")).findFirst().ifPresent(c->((net.minecraft.client.gui.components.Button)c).onPress()); wait=9; }
      case 9->{ shot("07_t1"); wait=6; }
      case 10->{ shot("08_t2"); wait=6; }
      case 11->{ shot("09_t3"); wait=6; }
      case 12->{ shot("10_t4"); wait=80; }
      case 13->{ shot("11_tree"); click(1300,858); wait=24; }
      case 14->{ shot("12_taken"); srv(p->{ p.setExperienceLevels(300); ua.rasy.Quests.complete(p); for(int i=0;i<2;i++){ ua.rasy.Quests.complete(p); ua.rasy.Quests.evolve(p); ua.rasy.Quests.second(p); } p.setExperienceLevels(47); ua.rasy.Quests.showStatus(p); }); wait=100; }
      case 15->{ click(94*4,176*4); wait=20; }
      case 16->{ click(1300,858); wait=20; }
      case 17->{ shot("13_skill"); mc.screen.keyPressed(256,0,0); wait=10; }
      case 18->{ shot("14_back"); wait=60; }
      case 19->{ shot("15_inv2"); mc.setScreen(null); wait=450; }
      case 20->{ srv(p->p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE))); mc.options.guiScale().set(3); mc.resizeDisplay(); srv(p->net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p,new ua.rasy.RasyNet.Toast(0,4,3,net.minecraft.network.chat.Component.translatable("rasy.new_tier"),net.minecraft.network.chat.Component.translatable("rasy.tier.3")))); wait=26; }
      case 21->{ shot("16_tier"); mc.setScreen(new ua.rasy.client.RaceScreen()); wait=40; }
      case 22->{ shot("17_race_scale3"); System.out.println("[HAD] "+com.cyberday1.neoorigins.client.ClientOriginState.isHadAllOrigins()); mc.screen.keyPressed(256,0,0); wait=20; }
      case 23->{ System.out.println("[CLOSED] "+(mc.screen==null)); srv(p->p.setGameMode(GameType.CREATIVE)); wait=20; }
      case 24->{ mc.setScreen(new InventoryScreen(mc.player)); wait=60; }
      case 25->{ shot("18_creative"); mc.setScreen(null); srv(p->{ UQ(p); }); wait=60; }
      case 26->{ mc.setScreen(new InventoryScreen(mc.player)); wait=60; }
      case 27->{ shot("19_book"); mc.screen.children().stream().filter(c->c.getClass().getName().contains("InventoryButton")).findFirst().ifPresent(c->((net.minecraft.client.gui.components.Button)c).onPress()); wait=100; }
      case 28->{ mc.screen.keyPressed(256,0,0); wait=8; }
      case 29->{ shot("20_back"); wait=60; }
      case 30->{ shot("21_after"); mc.setScreen(null); mc.setScreen(null); mc.resizeDisplay(); }
      default->mc.stop();
    }
  }
}
