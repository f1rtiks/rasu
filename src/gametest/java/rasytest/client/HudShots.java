package rasytest.client;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import io.redspace.ironsspellbooks.capabilities.magic.CooldownInstance;
import ua.rasy.upyr.*;
import ua.rasy.*;
/** Знімки оверлея: -Drasy.hud=true. Перезарядки й мана підставні. */
@EventBusSubscriber(modid="rasytest",value=Dist.CLIENT)
public class HudShots {
  static int t=0,wait=0,step=0,i=0; static boolean made; static final List<String[]> LIST=new ArrayList<>();
  static net.neoforged.neoforge.common.ModConfigSpec.ConfigValue<Object> cfg(String n) throws Exception { var f=Class.forName("ua.rasy.client.OverlayConfig").getDeclaredField(n); f.setAccessible(true); return (net.neoforged.neoforge.common.ModConfigSpec.ConfigValue<Object>)f.get(null); }
  @SuppressWarnings({"unchecked","rawtypes"}) static void set(int v,String place,int size) throws Exception { cfg("VARIANT").set(v); Class c=Class.forName("ua.rasy.client.OverlayConfig$Place"); cfg("PLACE").set(Enum.valueOf(c,place)); cfg("SIZE").set(size); }
  static { for(int v=1;v<=10;v++) for(String p: v>7?new String[]{"BR","BL"}:new String[]{"B","H","T","TR"}) LIST.add(new String[]{""+v,p,"100","0"});
    for(String[] a:new String[][]{{"4","C","100","0"},{"2","B","200","0"},{"6","BL","150","0"},{"3","B","75","0"},{"5","B","50","0"},{"1","B","100","3"},{"5","B","100","4"},{"9","L","150","3"}}) LIST.add(a);
    // п'яте число — скільки чужих заклять
    for(int v=1;v<=7;v++) for(String p:new String[]{"B","H","TL","L"}) LIST.add(new String[]{""+v,p,"100","0",""+(v*3+p.length()*2)%17});
    for(String[] a:new String[][]{{"4","C","100","0","12"},{"8","BR","100","0","12"},{"9","BR","100","0","9"},{"10","BL","100","0","12"},{"1","B","200","0","16"},{"3","BR","150","0","20"},{"5","T","50","0","12"}}) LIST.add(a); }
  static final String[] FOREIGN={"fire_charge","snowball","ender_pearl","ender_eye","feather","blaze_powder","slime_ball","golden_apple","heart_of_the_sea","nether_star","amethyst_shard","echo_shard","ghast_tear","magma_cream","lapis_lazuli","emerald","diamond","redstone","glow_ink_sac","honeycomb"};
  static void foreign(int m){ var all=ClientMagicData.selection.all; all.clear(); for(int j=0;j<m;j++) all.add(new io.redspace.ironsspellbooks.api.magic.SpellSelectionManager.SelectionOption(new io.redspace.ironsspellbooks.api.spells.SpellData(io.redspace.ironsspellbooks.api.registry.SpellRegistry.getSpell("minecraft:"+FOREIGN[j]),1),"spellbook",j,j)); ClientMagicData.selection.index=m>16?m-1:Math.min(2,m-1); }
  static int seen() throws Exception { var f=Class.forName("ua.rasy.client.Overlay").getDeclaredField("DATA"); f.setAccessible(true); return ((ua.rasy.client.gfx.Hud.Data)f.get(null)).spells.size(); }
  static double mx(double u){ var s=Minecraft.getInstance().getWindow(); return u; }
  static Object fld(Object o,String n) throws Exception { var f=o.getClass().getDeclaredField(n); f.setAccessible(true); return f.get(o); }
  static void click(double x,double y) throws Exception { var sc=Minecraft.getInstance().screen; double k=(float)fld(sc,"scale"),a=(double)fld(sc,"px"),b=(double)fld(sc,"py"); sc.mouseClicked(a+x*k,b+y*k,0); sc.mouseReleased(a+x*k,b+y*k,0); }
  static String now() throws Exception { return cfg("VARIANT").get()+" "+cfg("PLACE").get()+" "+cfg("SIZE").get()+" "+cfg("SHOW").get()+" "+cfg("X").get()+" "+cfg("Y").get(); }
  static void drag(double x0,double y0,double x1,double y1){ var sc=Minecraft.getInstance().screen; sc.mouseClicked(x0,y0,0); sc.mouseDragged(x1,y1,0,x1-x0,y1-y0); }
  static double[] mid() throws Exception { var m=Class.forName("ua.rasy.client.Overlay").getDeclaredMethod("spot"); m.setAccessible(true); Object s=m.invoke(null); double[] r=new double[4]; int j=0; for(String n:new String[]{"x0","y0","x1","y1"}){ var q=s.getClass().getDeclaredMethod(n); q.setAccessible(true); r[j++]=(double)q.invoke(s);} return r; }
  static void key(int k,boolean d){ var i=com.mojang.blaze3d.platform.InputConstants.getKey(k,0); KeyMapping.set(i,d); if(d) KeyMapping.click(i); }
  static void state(String n){ var c=ClientMagicData.getCooldowns().getSpellCooldowns(); var b=new StringBuilder(); c.forEach((k,v)->b.append(k).append(' ').append(v.getCooldownRemaining()).append('/').append(v.getSpellCooldown()).append(' ')); System.out.println("[REAL] "+n+" mana="+ClientMagicData.getPlayerMana()+" casting="+ClientMagicData.isCasting()+" "+ClientMagicData.getCastingSpellId()+" cd="+b); Shots.shot("hud/"+n); }
  static boolean done;
  static final String[] SPELLS={"heal","lightning_lance","ice_block","teleport","fireball","fang_strike","acid_orb","starfall","gust","oakskin","magic_missile","chain_lightning"};
  static String book(int m){ var b=new StringBuilder(); for(int j=0;j<m;j++) b.append(j>0?",":"").append("{id:'irons_spellbooks:").append(SPELLS[j]).append("',index:").append(j).append(",level:2}"); return b.toString(); }
  static void cmd(String c){ Shots.srv(p->p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4),c)); }
  static KeyMapping binding(String end){ for(var k:Minecraft.getInstance().options.keyMappings) if(k.getName().endsWith(end)) return k; throw new IllegalStateException(end); }
  /** Те саме зі справжнім Iron's Spells: натискаємо справжні клавіші. */
  static void real(Minecraft mc) throws Exception {
    if(++t<wait) return; t=0; wait=10;
    if(step>13&&mc.screen!=null) mc.setScreen(null);     // клавіша G відкриває ще й інвентар Curios
    switch(step++){
      case 0->{ if(!(mc.screen instanceof ua.rasy.client.RaceScreen)) step=0; wait=20; }
      case 1->{ mc.screen.keyPressed(257,0,0); wait=60; }
      case 2->{ mc.setScreen(null); cfg("WHEEL").set(false); set(1,"B",100); Shots.srv(p->{ p.serverLevel().setDayTime(18000); for(int k=0;k<5;k++){ Quests.complete(p); p.setExperienceLevels(300); Quests.evolve(p); Quests.second(p); } }); wait=700; }
      case 3->{ state("r0"); key(86,true); wait=12; }
      case 4->{ state("r1_ray"); key(86,false); wait=80; }
      case 5->{ state("r2_after"); key(71,true); wait=4; }
      case 6->{ key(71,false); wait=15; }
      case 7->{ state("r3_step"); key(66,true); wait=4; }
      case 8->{ key(66,false); wait=25; }
      case 9->{ state("r4_bat"); cfg("SHOW").set(false); wait=6; }
      case 10->{ state("r5_hidden"); cfg("SHOW").set(true); set(4,"H",100); key(71,true); wait=4; }
      case 11->{ state("r6_deny"); key(71,false); key(66,true); wait=4; }
      case 12->{ key(66,false); wait=30; }
      case 13->{ state("r7_nobat"); cmd("curios replace spellbook 0 @p with irons_spellbooks:netherite_spell_book[irons_spellbooks:spell_container={maxSpells:12,spellWheel:true,mustEquip:true,data:["+book(12)+"]}]"); wait=30; }
      case 14->{ set(1,"B",100); wait=10; }
      case 15->{ state("s0_book "+seen()); binding("spellbook_cast").setKey(com.mojang.blaze3d.platform.InputConstants.getKey(72,0)); KeyMapping.resetMapping(); cmd("effect give @p irons_spellbooks:instant_mana 1 9"); wait=40; }
      case 16->{ if(!done){ done=true; step=16; key(72,true); wait=3; } else { key(72,false); wait=55; } }
      case 17->{ state("s1_cast"); cfg("SPELLS").set(false); wait=10; }
      case 18->{ state("s2_own_bar "+seen()); cfg("SPELLS").set(true); set(2,"BR",100); wait=10; }
      case 19->{ state("s3"); set(3,"TL",100); wait=10; }
      case 20->{ state("s4"); set(5,"B",100); wait=10; }
      case 21->{ state("s5"); set(9,"BR",100); wait=10; }
      case 22->{ state("s6"); set(4,"C",100); ClientMagicData.getSpellSelectionManager().makeSelection(7); wait=10; }
      case 23->{ state("s7_pick7"); set(6,"BL",100); cmd("item replace entity @p weapon.mainhand with irons_spellbooks:scroll[irons_spellbooks:spell_container={maxSpells:1,spellWheel:false,mustEquip:false,data:[{id:'irons_spellbooks:sonic_boom',index:0,level:1}]}]"); wait=20; }
      case 24->{ state("s8_scroll "+seen()); cmd("item replace entity @p weapon.mainhand with minecraft:diamond_sword[irons_spellbooks:spell_container={maxSpells:1,spellWheel:true,mustEquip:false,data:[{id:'irons_spellbooks:sonic_boom',index:0,level:1}]}]"); wait=20; }
      case 25->{ state("s9_sword "+seen()); cmd("curios replace spellbook 0 @p with minecraft:air"); wait=20; }
      case 26->{ state("s10_nobook "+seen()); cmd("curios replace spellbook 0 @p with irons_spellbooks:netherite_spell_book[irons_spellbooks:spell_container={maxSpells:12,spellWheel:true,mustEquip:true,data:["+book(12)+"]}]"); set(1,"B",100); binding("spellbook_cast").setToDefault(); KeyMapping.resetMapping(); wait=500; }
      case 27->{ state("v0"); key(86,true); wait=6; }
      case 28->{ state("v1_both"); wait=40; }
      case 29->{ state("v2_both"); key(86,false); wait=20; }
      case 30->{ state("v3_both"); }
      default->{ System.out.println("[HUD] DONE"); mc.stop(); }
    }
  }
  @SubscribeEvent static void tick(ClientTickEvent.Post e) throws Exception {
    if(!Boolean.getBoolean("rasy.hud")) return; var mc=Minecraft.getInstance();
    if(!made){ if(mc.screen instanceof TitleScreen && ++t>20){ made=true; t=0; var s=new LevelSettings("hud"+System.currentTimeMillis(),GameType.SURVIVAL,false,Difficulty.PEACEFUL,true,new GameRules(),WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(s.levelName(),s,new WorldOptions(42,false,false),r->r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),mc.screen); } return; }
    if(mc.player==null) return; if(System.getProperty("rasy.real")!=null){ real(mc); return; } ClientMagicData.mana=70;
    var cd=ClientMagicData.getCooldowns().getSpellCooldowns(); cd.put("irons_spellbooks:blood_step",new CooldownInstance(240,140)); cd.put("minecraft:snowball",new CooldownInstance(200,90)); ClientMagicData.casting="irons_spellbooks:ray_of_siphoning";
    if(++t<wait) return; t=0; wait=8;
    switch(step){
      case 0->{ if(!(mc.screen instanceof ua.rasy.client.RaceScreen)) return; wait=20; step++; }
      case 1->{ mc.screen.keyPressed(257,0,0); wait=60; step++; }
      case 2->{ mc.setScreen(null); Shots.srv(p->{ p.serverLevel().setDayTime(18000); p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD)); }); set(1,"B",100); wait=60; step++; }
      case 3->{ Shots.shot("hud/t1"); System.out.println("[HUD] tier1"); step++; Shots.srv(p->{ for(int k=0;k<5;k++){ Quests.complete(p); p.setExperienceLevels(300); Quests.evolve(p); Quests.second(p); } p.setExperienceLevels(12); System.out.println("[HUD] tier "+Upyr.tierOf(p)); Quests.data(p).putLong("undying",p.server.overworld().getGameTime()-6000); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,9999)); }); wait=700; }
      case 4->{ if(i>0) Shots.shot("hud/"+String.format("%02d",i)+"_"+String.join("_",LIST.get(i-1))); if(i==LIST.size()){ step++; return; } var a=LIST.get(i++); set(Integer.parseInt(a[0]),a[1],Integer.parseInt(a[2])); mc.options.guiScale().set(Integer.parseInt(a[3])); mc.resizeDisplay(); foreign(a.length>4?Integer.parseInt(a[4]):0); wait=10; }
      case 5->{ foreign(7); mc.options.guiScale().set(0); mc.resizeDisplay(); set(1,"B",100); mc.gui.getChat().addMessage(net.minecraft.network.chat.Component.literal("Рядок чату для перевірки місця")); Shots.srv(p->{ var b=net.minecraft.world.entity.EntityType.WITHER.create(p.serverLevel()); }); 
        net.minecraft.client.KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.getKey(73,0)); step++; wait=10; }
      case 6->{ System.out.println("[HUD] menu by key: "+mc.screen); Shots.shot("hud/m1"); click(100,126+42*4+10); System.out.println("[HUD] pick5 "+now()); step++; wait=10; }
      case 7->{ Shots.shot("hud/m2"); click(408+340,126+20); System.out.println("[HUD] TR "+now()); click(408+350,384+50); System.out.println("[HUD] + "+now()); step++; wait=10; }
      case 8->{ Shots.shot("hud/m3"); double[] r=mid(); drag((r[0]+r[2])/2,(r[1]+r[3])/2,3,mc.screen.height/2.0); System.out.println("[HUD] drag L "+now()); step++; wait=5; }
      case 9->{ Shots.shot("hud/m4"); mc.screen.mouseReleased(0,0,0); step++; wait=5; }
      case 10->{ click(100,126+42*8+10); System.out.println("[HUD] pick9 "+now()); step++; wait=8; }
      case 11->{ double[] r=mid(); drag((r[0]+r[2])/2,(r[1]+r[3])/2,mc.screen.width*.7,mc.screen.height*.4); System.out.println("[HUD] drag9 "+now()); mc.screen.mouseReleased(0,0,0); step++; wait=8; }
      case 12->{ Shots.shot("hud/m5"); System.out.println("[HUD] foreign "+seen()+" "+cfg("SPELLS").get()); click(480,496); step++; wait=8; }
      case 13->{ System.out.println("[HUD] foreign off "+seen()+" "+cfg("SPELLS").get()); Shots.shot("hud/m7"); click(480,496); click(480,552); System.out.println("[HUD] hide "+now()); step++; wait=8; }
      case 14->{ Shots.shot("hud/m6"); click(480,552); click(690,552); System.out.println("[HUD] closed "+(mc.screen==null)+" "+now()); set(3,"BL",100); step++; wait=8; }
      case 15->{ Shots.shot("hud/chat"); step++; wait=5; }
      default->{ System.out.println("[HUD] DONE"); mc.stop(); }
    }
  }
}
