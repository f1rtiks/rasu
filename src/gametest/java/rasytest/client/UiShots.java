package rasytest.client;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.core.registries.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import ua.rasy.upyr.*;
import ua.rasy.*;
/** Знімки оверлея квесту, часу дії закляття, вкладок меню й кнопки в інвентарі: gradle runClient -Pui. */
@EventBusSubscriber(modid="rasytest",value=Dist.CLIENT)
public class UiShots {
  static int t=0,wait=0,at=0; static boolean made; record Do(int after,Act a){} interface Act { void run() throws Exception; }
  static final List<Do> LIST=new ArrayList<>(); static final Minecraft mc=Minecraft.getInstance();
  static void add(int wait,Act a){ LIST.add(new Do(wait,a)); }
  static void shot(String n,int before){ add(before,()->{}); add(4,()->Shots.shot("ui/"+n)); }
  @SuppressWarnings({"unchecked","rawtypes"}) static void quest(int v,String p,int size) throws Exception { HudShots.cfg("QUEST_VARIANT").set(v); HudShots.cfg("QUEST_PLACE").set(Enum.valueOf((Class)Class.forName("ua.rasy.client.OverlayConfig$Place"),p)); HudShots.cfg("QUEST_SIZE").set(size); }
  static String now() throws Exception { var b=new StringBuilder(); for(String n:new String[]{"SHOW","VARIANT","PLACE","SIZE","QUEST_SHOW","QUEST_VARIANT","QUEST_PLACE","QUEST_SIZE","QUEST_X","QUEST_Y","CAST_SHOW","CAST_VARIANT","CAST_SIZE"}) b.append(n).append('=').append(HudShots.cfg(n).get()).append(' '); return b.toString(); }
  static void click(String what,double x,double y){ add(4,()->{ HudShots.click(x,y); System.out.println("[UI] "+what+": "+(mc.screen==null?"closed ":"")+now()); }); }
  static void next(){ add(30,()->Shots.srv(p->{ Quests.complete(p); p.setExperienceLevels(300); Quests.evolve(p); })); }
  static void all(String n){ for(int v=1;v<=3;v++){ int k=v; for(String s:new String[]{"TR","L"}){ add(4,()->quest(k,s,100)); shot(n+"_"+v+s,18); } } }
  /** Назва предмета під час сповіщення: -Pui=name. */
  static void names(String n,GameType m){ add(30,()->Shots.srv(p->{ p.setGameMode(m); p.getInventory().clearContent(); p.getInventory().setItem(1,new ItemStack(Items.DIAMOND_SWORD)); var s=new ItemStack(Items.ENCHANTED_GOLDEN_APPLE); s.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Дуже довга назва предмета, ширша за рамку сповіщення")); p.getInventory().setItem(2,s); }));
    for(int k=1;k<3;k++){ int q=k; add(20,()->{ mc.player.getInventory().selected=0; Shots.srv(p->net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p,new ua.rasy.RasyNet.Toast(0,ua.rasy.RasyNet.FAIL,2,net.minecraft.network.chat.Component.translatable("rasy.quest.2"),net.minecraft.network.chat.Component.translatable("rasy.cancelled")))); }); add(4,()->mc.player.getInventory().selected=q); shot("name_"+n+q,8); add(110,()->{}); }
    add(8,()->{ mc.player.getInventory().selected=0; }); add(2,()->mc.player.getInventory().selected=1); shot("name_"+n+"_free",6); }
  static void tab(CreativeModeTab c) throws Exception { var m=Arrays.stream(CreativeModeInventoryScreen.class.getDeclaredMethods()).filter(q->q.getName().equals("selectTab")).findFirst().get(); m.setAccessible(true); m.invoke(mc.screen,c); }
  static {
    add(20,()->{ if(!(mc.screen instanceof ua.rasy.client.RaceScreen)) at--; }); add(60,()->mc.screen.keyPressed(257,0,0));
    add(60,()->{ mc.setScreen(null); ClientMagicData.casting=""; Shots.srv(p->{ p.serverLevel().setDayTime(18000); p.setGameMode(GameType.CREATIVE); }); });
    add(5,()->{ var c=Class.forName("com.cyberday1.neoorigins.client.CooldownHudOverlay"); var m=c.getDeclaredMethod("buildRenderSlots"); m.setAccessible(true); System.out.println("[UI] icon mixin in class="+Arrays.stream(c.getDeclaredMethods()).anyMatch(q->q.getName().contains("rasy$hide"))+" slots="+((List<?>)m.invoke(null)).size()); });
    if("name".equals(System.getProperty("rasy.ui.only"))){ names("creative",GameType.CREATIVE); names("survival",GameType.SURVIVAL); add(9,()->{ System.out.println("[UI] DONE"); mc.stop(); }); } else rest();
  }
  static void rest(){
    add(30,()->Shots.srv(p->Quests.start(p))); shot("q1_toast",0); add(120,()->{}); all("q1");
    add(2,()->{ quest(3,"TR",100); Shots.srv(p->Quests.data(p).putBoolean("ray",true)); }); shot("q1_step",30); shot("q1_orb_quiet",220);
    add(10,()->Shots.srv(p->Quests.complete(p))); add(80,()->Shots.srv(p->{ p.serverLevel().setDayTime(12900); Quests.start(p); })); add(60,()->quest(1,"TR",100)); shot("q2_dusk",10);
    add(30,()->Shots.srv(p->{ p.serverLevel().setDayTime(13050); Quests.data(p).put("bites",new net.minecraft.nbt.ListTag(){{ add(net.minecraft.nbt.LongTag.valueOf(5)); }}); })); add(120,()->{}); all("q2");
    add(5,()->HudShots.cfg("QUEST_SHOW").set(false)); shot("q2_hidden_bar",10); add(5,()->HudShots.cfg("QUEST_SHOW").set(true));
    add(20,()->Shots.srv(p->Quests.complete(p))); add(100,()->{}); all("done");
    add(30,()->Shots.srv(p->{ p.setExperienceLevels(300); Quests.evolve(p); })); add(30,()->Shots.srv(p->Quests.start(p))); add(120,()->quest(1,"TR",100)); shot("q3",10);
    next(); add(30,()->Shots.srv(p->{ p.serverLevel().setDayTime(18000); System.out.println("[UI] road start "+Quests.start(p)); })); add(140,()->{}); all("q4");
    for(int g:new int[]{1,2}){ add(5,()->{ mc.options.guiScale().set(g); mc.resizeDisplay(); quest(1,"R",g==1?200:150); }); shot("q4_scale"+g,15); } add(5,()->{ mc.options.guiScale().set(0); mc.resizeDisplay(); });
    next(); add(30,()->Shots.srv(p->{ p.serverLevel().setDayTime(13050); Quests.start(p); })); add(140,()->{}); all("q5");
    // час дії закляття
    for(int v=1;v<=3;v++){ int k=v; add(6,()->{ quest(1,"TR",100); HudShots.cfg("CAST_VARIANT").set(k); ClientMagicData.type=k==2?CastType.LONG:CastType.CONTINUOUS; ClientMagicData.percent=.35f; ClientMagicData.duration=140; ClientMagicData.casting=k==2?"irons_spellbooks:blood_step":"irons_spellbooks:ray_of_siphoning"; }); shot("cast"+v,10); }
    add(4,()->{ HudShots.cfg("VARIANT").set(4); HudShots.set(4,"C",100); }); shot("cast_arc_c",10); add(4,()->{ HudShots.set(1,"B",100); ClientMagicData.casting=""; }); shot("cast_gone",12);
    // меню
    add(12,()->{ quest(1,"TR",100); KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.getKey(73,0)); }); shot("m_skills",6);
    click("tab quest",300,86); shot("m_quest",8); click("Гілочка",100,126+42+10); shot("m_quest2",8); click("Орб",100,126+84+10); shot("m_quest3",8); click("place TL",408+20,126+20); shot("m_quest_tl",8); click("+",408+350,384+50); click("+",408+350,384+50); shot("m_quest_big",8); click("100%",408+180,384+50);
    add(5,()->{ var m=Class.forName("ua.rasy.client.QuestOverlay").getDeclaredMethod("spot"); m.setAccessible(true); Object s=m.invoke(null); double[] r=new double[4]; int j=0; for(String n:new String[]{"x0","y0","x1","y1"}){ var q=s.getClass().getDeclaredMethod(n); q.setAccessible(true); r[j++]=(double)q.invoke(s);} HudShots.drag((r[0]+r[2])/2,(r[1]+r[3])/2,mc.screen.width*.7,mc.screen.height*.6); System.out.println("[UI] drag "+now()); }); shot("m_quest_drag",4); add(4,()->mc.screen.mouseReleased(0,0,0));
    click("Віконце",100,126+10); click("place R",408+340,126+100); click("hide",480,514); shot("m_quest_off",6); click("show",480,514);
    click("tab cast",500,86); shot("m_cast",8); click("Коріння",100,126+10); shot("m_cast1",8); click("Крапля",100,126+84+10); shot("m_cast3",8); click("size -",50,258+50); click("size +",570,258+50); click("size +",570,258+50); shot("m_cast_big",8); click("hide",100,390); click("show",100,390); click("tab skills",80,86); shot("m_skills2",6); click("done",700,514);
    // кнопка в інвентарі
    for(int i=0;i<4;i++){ int k=i; add(3,()->mc.setScreen(new CreativeModeInventoryScreen(mc.player,mc.player.connection.enabledFeatures(),false))); add(k==0?8:36,()->tab(BuiltInRegistries.CREATIVE_MODE_TAB.get(CreativeModeTabs.INVENTORY))); shot("inv_creative"+k,k==0?6:30); if(k==0) shot("inv_creative_grown",30); }
    add(4,()->tab(BuiltInRegistries.CREATIVE_MODE_TAB.get(CreativeModeTabs.COMBAT))); shot("inv_other_tab",8); add(20,()->{ mc.setScreen(null); Shots.srv(p->p.setGameMode(GameType.SURVIVAL)); });
    for(int i=0;i<3;i++){ int k=i; add(3,()->mc.setScreen(new InventoryScreen(mc.player))); shot("inv_survival"+k,40); add(3,()->mc.setScreen(null)); }
    add(9,()->{ System.out.println("[UI] DONE"); mc.stop(); });
  }
  @SubscribeEvent static void tick(ClientTickEvent.Post e) throws Exception {
    if(!Boolean.getBoolean("rasy.ui")) return;
    if(!made){ if(mc.screen instanceof TitleScreen && ++t>20){ made=true; t=0; var s=new LevelSettings("ui"+System.currentTimeMillis(),GameType.SURVIVAL,false,Difficulty.PEACEFUL,true,new GameRules(),WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(s.levelName(),s,new WorldOptions(42,false,false),r->r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),mc.screen); } return; }
    if(mc.player==null||++t<wait||at>=LIST.size()) return; t=0; var d=LIST.get(at++); wait=d.after; d.a.run();
  }
}
