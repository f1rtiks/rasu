package rasytest.client;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import ua.rasy.*;
import ua.rasy.upyr.Upyr;
import static rasytest.client.HudShots.*;
/** Вроджені закляття в колі справжнього Iron's Spells, справжніми клавішами: gradle runClient -Pwheel -Preal. */
@EventBusSubscriber(modid="rasytest",value=Dist.CLIENT)
public class WheelShots {
  record Do(int gap,Run r){} interface Run { void run() throws Exception; }
  static final List<Do> LIST=new ArrayList<>(); static int at,left=20; static boolean made;
  static void add(int wait,Run r){ LIST.add(new Do(wait,r)); }
  static void say(String s){ new java.io.PrintStream(System.out,true,java.nio.charset.StandardCharsets.UTF_8).println("[WHEEL] "+s); }
  static void pick(String id){ var m=ClientMagicData.getSpellSelectionManager(); for(int i=0;i<m.getAllSpells().size();i++) if(m.getAllSpells().get(i).spellData.getSpell().getSpellId().endsWith(id)){ m.makeSelection(i); return; } say("НІ немає в колі "+id); }
  static void list(String n){ var b=new StringBuilder(n+": "); for(var o:ClientMagicData.getSpellSelectionManager().getAllSpells()) b.append(o.spellData.getSpell().getSpellId()).append(' ').append(o.spellData.getLevel()).append(' ').append(o.slot).append("; "); say(b.toString()); Shots.srv(p->{ var s=new StringBuilder("сервер: "); for(var o:new io.redspace.ironsspellbooks.api.magic.SpellSelectionManager(p).getAllSpells()) s.append(o.spellData.getSpell().getSpellId()).append(' ').append(o.spellData.getLevel()).append("; "); say(s.toString()); }); }
  static void press(int k,int hold,String shot){ add(hold,()->key(k,true)); add(3,()->{ if(shot!=null) state(shot); key(k,false); }); }
  static void race(Kin k,int tier){ add(40,()->Shots.srv(p->{ p.serverLevel().setDayTime(18000); com.cyberday1.neoorigins.api.NeoOriginsAPI.setOrigin(p,net.minecraft.resources.ResourceLocation.parse("neoorigins:origin"),Rasy.id(k.id+"_"+tier)); Quests.second(p); })); }
  static void looks(String name,String spell){ for(int v=1;v<=10;v++){ int w=v; add(6,()->{ Minecraft.getInstance().setScreen(null); set(w,w>7?"BR":"B",100); pick(spell); }); add(2,()->Shots.shot("hud/"+name+"_"+w)); } add(1,()->set(1,"B",100)); }
  static {
    add(60,()->Minecraft.getInstance().screen.keyPressed(257,0,0)); add(5,()->Minecraft.getInstance().setScreen(null));
    race(Upyr.KIN,1); add(5,()->list("I")); race(Upyr.KIN,5); add(120,()->{ set(1,"B",100); }); add(20,()->list("V без книги"));
    add(30,()->cmd("curios replace spellbook 0 @p with irons_spellbooks:netherite_spell_book[irons_spellbooks:spell_container={maxSpells:12,spellWheel:true,mustEquip:true,data:["+book(5)+"]}]"));
    add(5,()->list("V з книгою")); add(5,()->pick("ray_of_siphoning")); looks("w_upyr","ray_of_siphoning");
    press(82,12,"w1_wheel"); add(10,()->Minecraft.getInstance().setScreen(null));
    add(5,()->{ pick("ray_of_siphoning"); cmd("effect give @p irons_spellbooks:instant_mana 1 9"); }); press(86,15,"w2_ray"); add(30,()->{});
    add(3,()->pick("upyr_bat")); press(86,3,null); add(15,()->{}); add(2,()->{ state("w3_bat"); Shots.srv(p->say("кажан: "+Upyr.isBat(p))); }); add(25,()->{}); press(86,3,null); add(15,()->{}); add(2,()->Shots.srv(p->say("знову людина: "+!Upyr.isBat(p))));
    press(66,4,"w4_racekey"); add(10,()->Minecraft.getInstance().setScreen(null)); add(2,()->Shots.srv(p->say("клавіша B мовчить: "+!Upyr.isBat(p))));
    add(12,()->KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.getKey(73,0))); add(2,()->Shots.shot("hud/w5_menu")); add(15,()->click(100,660)); add(2,()->{ Shots.shot("hud/w6_menu_old"); say("старий: "+cfg("WHEEL").get()); }); add(15,()->Minecraft.getInstance().setScreen(null)); add(5,()->{ list("старий"); Shots.shot("hud/w7_old"); });
    press(66,3,null); add(15,()->Minecraft.getInstance().setScreen(null)); add(2,()->Shots.srv(p->say("старий, B дає кажана: "+Upyr.isBat(p)))); add(25,()->{}); press(66,3,null);
    add(12,()->Minecraft.getInstance().setScreen(null)); add(12,()->KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.getKey(73,0))); add(5,()->click(480,660)); add(15,()->{ say("новий: "+cfg("WHEEL").get()); Minecraft.getInstance().setScreen(null); });
    for(Kin k:List.of(Kins.ALL.get(3),Kins.ALL.get(6))){ race(k,5); add(20,()->{}); add(3,()->list(k.id)); }
    add(3,()->pick("chort_deal")); press(86,3,null); add(20,()->{}); looks("w_chort","chort_gate"); press(82,12,"w8_wheel_chort");
    race(Kins.ALL.get(3),5); add(20,()->{}); add(3,()->pick("vovkulaka_howl")); press(86,3,null); add(15,()->{}); press(82,12,"w9_wheel_howl");
  }
  @SubscribeEvent static void tick(ClientTickEvent.Post e) throws Exception {
    if(!Boolean.getBoolean("rasy.wheel")) return; var mc=Minecraft.getInstance();
    if(!made){ if(mc.screen instanceof TitleScreen&&--left<0){ made=true; left=0; var s=new LevelSettings("wheel"+System.currentTimeMillis(),GameType.SURVIVAL,false,Difficulty.PEACEFUL,true,new GameRules(),WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(s.levelName(),s,new WorldOptions(42,false,false),r->r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),mc.screen); } return; }
    if(mc.player==null||at==0&&!(mc.screen instanceof ua.rasy.client.RaceScreen)) return;
    if(--left>0) return; if(at==LIST.size()){ say("DONE"); mc.stop(); at++; return; } if(at>LIST.size()) return;
    var d=LIST.get(at++); left=d.gap; d.r.run();
  }
}
