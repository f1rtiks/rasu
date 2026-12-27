package rasytest;
import static rasytest.RasyTest.*;
import com.cyberday1.neoorigins.api.NeoOriginsAPI;
import com.google.gson.JsonParser;
import io.redspace.ironsspellbooks.api.magic.*;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.*;
import java.util.*;
import java.util.stream.Collectors;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.*;
import ua.rasy.*;
import ua.rasy.folk.*;
import ua.rasy.folk.magic.*;
import ua.rasy.upyr.Upyr;

/** Вроджені закляття в колі Iron's Spells. RASY_ONLY=wheel; зі справжнім Iron's Spells: RASY_ONLY=wheel gradle -Preal runGameTestServer. */
@GameTestHolder("rasytest") @PrefixGameTestTemplate(false)
public class WheelTest {
  static List<SpellSelectionManager.SelectionOption> wheel(ServerPlayer p){ return new SpellSelectionManager(p).getAllSpells(); }
  static String list(ServerPlayer p){ return wheel(p).stream().map(o->o.spellData.getSpell().getSpellId().replaceAll(".*:","")+" "+o.spellData.getLevel()+(o.slot.startsWith("spellbook")?"":"!")).collect(Collectors.joining(", ")); }
  static boolean cast(ServerPlayer p,String id,CastSource c){ var m=MagicData.getPlayerMagicData(p); m.setMana(1000); return SpellRegistry.getSpell(id).attemptInitiateCast(ItemStack.EMPTY,1,p.level(),p,c,true,"mainhand"); }
  static boolean pick(ServerPlayer p,String id){ for(var o:wheel(p)) if(o.spellData.getSpell().getSpellId().equals(id)) return cast(p,id,o.getCastSource()); return false; }
  static void key(ServerPlayer p,String json){ NeoOriginsAPI.parseAction(JsonParser.parseString(json).getAsJsonObject(),"t").accept(p); }
  static void folk(ServerPlayer p,Folk k,int t){ NeoOriginsAPI.setOrigin(p,LAYER,Rasy.id(k.id+"_"+t)); Quests.second(p); Quests.second(p); ok(k.tier(p)==t,k.id+" "+t); }

  @GameTest(template="empty",timeoutTicks=600,batch="e") public static void wheel(GameTestHelper h){
    if(!"wheel".equals(System.getenv().getOrDefault("RASY_ONLY","wheel"))){ h.succeed(); return; }
    ServerLevel l=h.getLevel(); time(l,18000); AM=false; var p=player(h); p.getData(com.cyberday1.neoorigins.attachment.OriginAttachments.originData()).setHadAllOrigins(true);
    final String ray="irons_spellbooks:ray_of_siphoning",bat="rasy:upyr_bat";
    origin(p,1); ok(list(p).isEmpty(),"старий спосіб: у колі лише книга"); ok(!cast(p,ray,CastSource.SPELLBOOK),"старий спосіб: з книги вроджене не кастується");
    Wheel.set(p,true); ok(list(p).equals("ray_of_siphoning 1"),"I ступінь у колі: "+list(p)); p.setExperienceLevels(5); Quests.upgrade(p,Upyr.RAY.index); ok(list(p).equals("ray_of_siphoning 2"),"рівень у колі росте: "+list(p));
    origin(p,5); p.setExperienceLevels(5); Quests.upgrade(p,Upyr.RAY.index); ok(list(p).startsWith("ray_of_siphoning 2, blood_step 1, ")&&list(p).endsWith("upyr_bat 1"),"V ступінь у колі: "+list(p));
    ok(!cast(p,ray,CastSource.SCROLL)&&!cast(p,ray,CastSource.SWORD),"сувій і меч вродженого не дають"); ok(!cast(p,"rasy:vovkulaka_form",CastSource.SPELLBOOK)&&!cast(p,"irons_spellbooks:root",CastSource.SPELLBOOK),"чужа раса недоступна");
    key(p,"{\"type\":\"rasy:use\",\"skill\":\"bat\"}"); key(p,"{\"type\":\"rasy:cast\",\"spell\":\""+ray+"\"}"); ok(!MagicData.getPlayerMagicData(p).isCasting(),"клавіша раси вимкнена");
    ok(SpellRegistry.getSpell(ray).getLevelFor(2,p)==2,"рівень вродженого лише з дерева");
    // ті самі закляття в книзі та в мечі
    var m=new SpellSelectionManager(p); m.getAllSpells().clear(); m.getAllSpells().add(new SpellSelectionManager.SelectionOption(new SpellData(SpellRegistry.getSpell(ray),9),"spellbook",0,0)); m.getAllSpells().add(new SpellSelectionManager.SelectionOption(new SpellData(SpellRegistry.getSpell("irons_spellbooks:blood_step"),9),"mainhand",0,1));
    NeoForge.EVENT_BUS.post(new SpellSelectionManager.SpellSelectionEvent(p,m)); var all=m.getAllSpells(); ok(all.get(0).spellData.getLevel()==2&&all.stream().filter(o->o.spellData.getSpell().getSpellId().equals(ray)).count()==1,"книга: без повтору, рівень раси"); ok(all.stream().filter(o->o.spellData.getSpell().getSpellId().equals("irons_spellbooks:blood_step")&&o.getCastSource()==CastSource.SPELLBOOK).count()==1,"меч: вроджене лишилося");
    h.runAfterDelay(10,()->{ ok(!Upyr.isBat(p),"клавіша раси кажана не дає"); ok(pick(p,bat),"кажан кастується з кола"); });
    h.runAfterDelay(25,()->{ for(int i=0;i<5;i++) tick2(p); ok(Upyr.isBat(p),"з кола став кажаном"); });
    h.runAfterDelay(60,()->{ MagicData.getPlayerMagicData(p).getPlayerCooldowns().removeCooldown(bat); ok(pick(p,bat),"кажан удруге"); });
    h.runAfterDelay(75,()->{ for(int i=0;i<5;i++) tick2(p); ok(!Upyr.isBat(p),"з кола знову людина");
      folk(p,Vovkulaka.KIN,2); time(l,6000); ok(!list(p).isEmpty()&&!pick(p,"rasy:vovkulaka_form"),"II ступінь: удень вовком не стати: "+list(p)); time(l,18000);
      folk(p,Vovkulaka.KIN,5); ok(!list(p).contains("upyr")&&list(p).equals("vovkulaka_form 1, charge 1, vovkulaka_howl 1"),"раса змінилась, коло теж: "+list(p));
 ok(pick(p,"rasy:vovkulaka_form"),"вовк із кола"); });
    h.runAfterDelay(90,()->{ ok(Folk.on(p,Vovkulaka.KIN.FORM),"вовча форма діє"); ok(pick(p,"rasy:vovkulaka_howl"),"виття з кола"); });
    h.runAfterDelay(105,()->{ ok(Folk.cooling(p,Vovkulaka.KIN.HOWL)>0,"виття спрацювало"); p.tickCount=100; NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p));
      var c=MagicData.getPlayerMagicData(p).getPlayerCooldowns().getSpellCooldowns().get("rasy:vovkulaka_howl"); ok(c!=null&&c.getCooldownRemaining()>3000&&c.getSpellCooldown()==3600,"коло показує перезарядку раси");
      for(var k:Kins.ALL) if(k instanceof Folk f){ folk(p,f,5); long want=f.skills.stream().filter(s->!s.wheel().isEmpty()).count(); ok(wheel(p).size()==want&&want>0,f.id+" у колі: "+list(p)); for(var o:wheel(p)) ok(SpellRegistry.REGISTRY.containsKey(o.spellData.getSpell().getSpellResource())||!o.spellData.getSpell().getSpellId().startsWith("rasy:"),"закляття є: "+o.spellData.getSpell().getSpellId()); }
      Wheel.set(p,false); ok(list(p).isEmpty(),"перемкнув назад: коло без вроджених"); Wheel.set(p,true); NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(p)); ok(!Wheel.on(p),"вихід скидає спосіб"); l.getServer().getPlayerList().remove(p); h.succeed(); });
  }
}
