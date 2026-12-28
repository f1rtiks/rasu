package rasytest;
import static rasytest.RasyTest.*;
import static rasytest.MavkaTest.go;
import com.cyberday1.neoorigins.api.NeoOriginsAPI;
import com.google.gson.*;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import java.io.*;
import java.util.*;
import java.util.function.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.*;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.*;
import ua.rasy.*;
import ua.rasy.folk.*;

/** Раси-Folk: кожна проходить усі п'ять квестів тими самими подіями, що й гравець; тексти, сили, навички й дерево звіряються між собою. RASY_ONLY=folk або назва раси. */
@GameTestHolder("rasytest") @PrefixGameTestTemplate(false)
public class FolkTest {
  static final int X=3000, Z=3000;
  static JsonObject LANG, EN, TREE;
  static JsonObject json(String f){ try(var i=new InputStreamReader(Rasy.class.getResourceAsStream("/assets/rasy/"+f),java.nio.charset.StandardCharsets.UTF_8)){ return JsonParser.parseReader(i).getAsJsonObject(); }catch(IOException e){ throw new RuntimeException(e); } }
  static void text(Component c){ if(c.getContents() instanceof TranslatableContents t){ if(t.getKey().contains("rasy")) for(var l:List.of(LANG,EN)) if(!l.has(t.getKey())) throw new GameTestAssertException("немає тексту "+t.getKey()); for(var a:t.getArgs()) if(a instanceof Component k) text(k); } c.getSiblings().forEach(FolkTest::text); }
  static void told(ServerPlayer p){ var q=Quests.describe(p); text(q.name()); text(q.hint()); text(q.time()); text(q.offer().text()); q.steps().forEach(s->text(s.name())); }
  static Object field(Object o,String n){ for(Class<?> c=o.getClass();c!=null;c=c.getSuperclass()) try{ var f=c.getDeclaredField(n); f.setAccessible(true); return f.get(o); }catch(NoSuchFieldException e){}catch(Exception e){ throw new RuntimeException(e); } return null; }
  static void sec(ServerPlayer p,int n){ for(int i=0;i<n&&act(p);i++){ p.tickCount+=20; p.setHealth(p.getMaxHealth()); Quests.second(p); } }
  static void ticks(ServerPlayer p){ p.tickCount++; if(p.tickCount%20==0) p.tickCount++; NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p)); }
  static Folk kin(ServerPlayer p){ return (Folk)Kins.of(p); }
  static String spell(ServerPlayer p){ return kin(p).skills.stream().map(s->s.spell).filter(s->!s.isEmpty()).findFirst().orElse(""); }
  static void slay(ServerPlayer p,LivingEntity e){ e.invulnerableTime=0; if(e instanceof net.minecraft.world.entity.boss.wither.WitherBoss w) w.setInvulnerableTicks(0); String s=spell(p); if(kin(p)==ua.rasy.folk.craft.Koval.KIN){ hold(p,Items.IRON_PICKAXE); kin(p).made(p,5,p.getMainHandItem()); } e.hurt(kin(p).id.equals("hremlin")?p.damageSources().explosion(p,p):s.isEmpty()?p.damageSources().playerAttack(p):SpellDamageSource.source(p,SpellRegistry.getSpell(s)),1e6f);
    if(e.isAlive()&&!(e instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon)) throw new GameTestAssertException(kin(p).id+": не вбито "+e+" "+Quests.describe(p)); if(e instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon) { e.setHealth(0); e.die(p.damageSources().playerAttack(p)); } }
  static void clear(ServerPlayer p,Predicate<Mob> f){ for(Mob m:new ArrayList<>(Trail.of(p)==null?List.<Mob>of():Trail.of(p).mine(400))) if(m.isAlive()&&!m.isInvulnerable()&&f.test(m)) slay(p,m); }
  static boolean click(ServerPlayer p,BlockPos at){ var e=new PlayerInteractEvent.RightClickBlock(p,InteractionHand.MAIN_HAND,at,new BlockHitResult(at.getCenter(),Direction.UP,at,false)); NeoForge.EVENT_BUS.post(e); return e.isCanceled(); }
  static boolean touch(ServerPlayer p,Entity t,ItemStack i){ p.setItemInHand(InteractionHand.MAIN_HAND,i); var e=new PlayerInteractEvent.EntityInteract(p,InteractionHand.MAIN_HAND,t); NeoForge.EVENT_BUS.post(e); return e.isCanceled(); }
  static void chant(ServerPlayer p,String s){ MagicData.getPlayerMagicData(p).setMana(1000); if(!ability(p,s.substring(s.indexOf(':')+1))) throw new GameTestAssertException(kin(p).id+": не читається "+s); MagicData.getPlayerMagicData(p).casting=""; }
  static void moon(ServerLevel l,long t){ l.setDayTime(((l.getDayTime()/192000)+1)*192000+t); l.setWeatherParameters(100000,0,false,false); l.updateSkyBrightness(); }
  static void hold(ServerPlayer p,Item i){ p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(i)); }

  /** Один хід гравця на поточній сходинці. */
  static void turn(ServerPlayer p){
    Run r=Trail.of(p); Stage s=r.stage(); CompoundTag c=r.s(); ServerLevel l=p.serverLevel(); String n=s.getClass().getSimpleName();
    switch(n){
      case "Altars"->{ long end=System.currentTimeMillis()+60000; while(c.getInt("go")<0&&System.currentTimeMillis()<end){ sec(p,1); try{ Thread.sleep(3); }catch(InterruptedException e){} } told(p); var from=BlockPos.of(c.getLong("from")); int go=c.getInt("go");
        for(int i=0;i<4;i++){ var a=BlockPos.of(c.getLong("a"+i)); double d=Math.hypot(a.getX()-from.getX(),a.getZ()-from.getZ()); ok(d<=350&&d>=100,"вівтар "+i+" за "+d+" блоків"); ok(Run.far(p,a)>=Run.far(p,BlockPos.of(c.getLong("a"+go)))-.01,"лінія веде до найближчого"); }
        for(int k=0;k<4;k++){ int i=c.getInt("go"); ok(!c.getBoolean("c"+i),"цей ще спить"); var q=Quests.describe(p); ok(q.goal(),"мета для лінії"); c.putLong("a"+i,new BlockPos(X+30*(k%2),(int)p.getY(),Z+30*(k/2)).asLong()); p.setPos(X+30*(k%2)+4.5,p.getY(),Z+30*(k/2)+.5); for(int x=-1;x<2;x++) for(int z=-1;z<2;z++) l.getChunk((X+30*(k%2)>>4)+x,(Z+30*(k/2)>>4)+z); sec(p,1); ok(c.getBoolean("b"+i),"майданчик "+i); var at=BlockPos.of(c.getLong("a"+i)); told(p);
          ok(l.getBlockState(at.below()).isFaceSturdy(l,at.below(),Direction.UP)&&l.getBlockState(at.offset(5,-1,3)).isFaceSturdy(l,at.offset(5,-1,3),Direction.UP),"вівтар стоїть на землі"); ok(click(p,at)&&c.getInt("on")==i,"випробування "+i); told(p);
          if(i==0){ int[][] w=(int[][])astat("BOWLS"); var t=c.getCompound("rite"); int f=t.getInt("f"); click(p,at.offset(w[f][0],0,w[f][1])); ok(t.getInt("n")==1,"вогонь упіймано"); int f2=t.getInt("f"); ok(f2!=f,"вогонь перестрибнув"); int no=(f2+1)%4; click(p,at.offset(w[no][0],0,w[no][1])); ok(t.getInt("n")==0,"помилка забирає"); int was=t.getInt("f"); for(int z=0;z<90;z++) ticks(p); for(int z=0;z<4;z++){ f=t.getInt("f"); click(p,at.offset(w[f][0],0,w[f][1])); } }
          if(i==1){ int[][] w=(int[][])astat("GLASS"); var t=c.getCompound("rite"); for(int g=0;g<4;g++) for(int z=0;z<8&&c.getInt("on")==1&&t.getIntArray("t")[g]!=0;z++) click(p,at.offset(w[g][0],0,w[g][1])); }
          if(i==2){ for(int z=0;z<200;z++) ticks(p); p.setDeltaMovement(Vec3.ZERO); BlockPos pl=null; for(var b:BlockPos.betweenClosed(at.offset(-7,9,-7),at.offset(7,12,7))) if(l.getBlockState(b).is(Rasy.MARK.get())) pl=b.immutable(); ok(pl!=null,"перо нагорі"); click(p,pl); ok(l.getBlockState(pl).isAir(),"брили прибрано"); }
          if(i==3){ int[][] w=(int[][])astat("CHIMES"); var t=c.getCompound("rite"); for(int g=0;g<3;g++){ for(int z=0;z<120;z++) ticks(p); int[] u=t.getIntArray("tune"); ok(u.length==3+g,"мелодія "+u.length); if(g==1){ int no=(u[0]+1)%4; click(p,at.offset(w[no][0],0,w[no][1])); ok(t.getInt("have")==0&&t.getInt("round")==1,"помилка: слухай знову"); for(int z=0;z<120;z++) ticks(p); } for(int x:u) click(p,at.offset(w[x][0],0,w[x][1])); } }
          ok(c.getBoolean("c"+i)||Trail.of(p).stage()!=s,"вівтар прокинувся "+i); } return; }
      case "Stump"->{ var at=BlockPos.of(r.m.getLong("stump")); if(c.getInt("wild")>0){ sec(p,1); return; }
        if(c.hasUUID("w")){ var w=(Mob)r.entity("w"); if(c.getInt("n")==2&&!c.getBoolean("tried")){ c.putBoolean("tried",true); float hp=w.getHealth(); p.setPos(at.getX()+4.5,at.getY(),at.getZ()+.5); w.teleportTo(at.getX()-4.5,at.getY(),at.getZ()+.5); for(int i=0;i<75;i++) ticks(p); w.teleportTo(at.getX()-.4,at.getY(),at.getZ()+.5); ticks(p); ok(w.getHealth()<hp&&w.isNoAi(),"рогатий врізався в пеньок: "+w.getHealth()); }
          else for(int i=0;i<140;i++) ticks(p); slay(p,w); return; }
        int g=c.getInt("n"); p.setPos(at.getX()+3.5,at.getY(),at.getZ()+.5); ticks(p); p.setPos(at.getX()+.9,at.getY()+1.1,at.getZ()+.5); ticks(p); ok(g>=3?c.getInt("wild")>0:c.hasUUID("w"),"перестрибнув пеньок "+g); return; }
      case "Clues"->{ if(c.getInt("n")==2&&c.contains("no")){ click(p,BlockPos.of(c.getLong("no"))); ok(c.getInt("snare")>0&&r.mine(40).size()==2,"хибний слід: капкан і гончаки"); for(int i=0;i<8;i++){ p.setShiftKeyDown(i%2==0); ticks(p); } p.setShiftKeyDown(false); ok(c.getInt("snare")<=0||c.getInt("snare")<30,"вириваюся: "+c.getInt("snare")); } click(p,BlockPos.of(c.getLong("yes"))); return; }
      case "Snared"->{ var d=r.entity("deer"); ok(d!=null,"олень є"); if(c.contains("bye")){ sec(p,1); return; } if(!r.mine(30).stream().allMatch(m->m==d)){ touch(p,d,ItemStack.EMPTY); ok(c.getInt("n")==0,"спершу гончаки"); clear(p,m->m!=d); } p.tickCount+=20; touch(p,d,ItemStack.EMPTY); return; }
      case "Hunt"->{ if(!c.getBoolean("trap")&&c.getInt("rest")==0&&r.mine(60).size()>0){ c.putBoolean("trap",true); var t=c.getList("traps",10).getCompound(0); var m=r.mine(60).get(0); var a=BlockPos.of(t.getLong("p")); m.teleportTo(a.getX()+.5,a.getY(),a.getZ()+.5); float hp=m.getHealth(); ticks(p); ticks(p); ok(m.getHealth()<hp&&(!m.isAlive()||m.isNoAi()),"капкан хапає ловчих"); }
        for(int i=0;i<100;i++) ticks(p); sec(p,1); clear(p,m->true); sec(p,1); return; }
      case "Brew"->{ var at=BlockPos.of(r.m.getLong("kettle")); hold(p,Items.DIRT); click(p,at); ok(c.getInt("n")==0,"земля в юшку не йде"); for(Item i:List.of(Items.BROWN_MUSHROOM,Items.CARROT,Items.BEEF)){ hold(p,i); ok(click(p,at),"у казан"); } ok(c.getInt("n")==3,"три речі в казані: "+c.getInt("n"));
        c.putInt("t",32); click(p,at); ok(c.getInt("n")==3,"не в такт"); for(int b=2;b<7&&act(p)&&Trail.of(p).stage()==s;b++){ c.putInt("t",32*b+16); click(p,at); click(p,at); ok(c.getInt("n")<=2+b,"один помах на такт"); } ok(Trail.of(p).stage()!=s&&p.getInventory().contains(new ItemStack(Items.MUSHROOM_STEW)),"юшка готова"); return; }
      case "Traders"->{ var v=r.mine(32).stream().filter(e->e.getPersistentData().contains("rasy_want")).toList(); ok(v.size()==4,"четверо крамарів"); IntFunction<Entity> w=i->v.stream().filter(e->e.getPersistentData().getInt("rasy_want")==i).findFirst().get();
        touch(p,w.apply(1),new ItemStack(Items.DIRT)); ok(c.getInt("n")==0,"не та річ"); touch(p,w.apply(0),new ItemStack(Items.MUSHROOM_STEW)); ok(p.getInventory().contains(new ItemStack(Items.STONE_PICKAXE)),"юшка → кирка"); touch(p,w.apply(1),new ItemStack(Items.STONE_PICKAXE));
        var sly=(Mob)w.apply(3); touch(p,sly,new ItemStack(Items.BOOK)); ok(c.contains("flee")&&p.getInventory().contains(new ItemStack(Items.EMERALD))==false,"шахрай тікає"); p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY); for(int i=0;i<60;i++) ticks(p); ok(!sly.isNoAi(),"побіг"); told(p);
        for(int i=0;i<3;i++){ ok(c.contains("flee"),"ще тікає "+i); sly.invulnerableTime=0; sly.hurt(p.damageSources().playerAttack(p),4); } ok(!c.contains("flee")&&p.getInventory().contains(new ItemStack(Items.BOOK)),"книгу відібрано");
        ok(p.getInventory().items.stream().noneMatch(i->i.is(Items.EMERALD)),"підробку кинув"); touch(p,w.apply(2),new ItemStack(Items.BOOK)); return; }
      case "Kutsyi"->{ var m=(Mob)r.entity("foe"); ok(m!=null,"Куций є"); for(int v=1;v<=3&&act(p);v++){ c.putInt("move",v); c.putInt("t",0); c.remove("held"); m.teleportTo(p.getX()+4,p.getY(),p.getZ()); m.setYRot(90); m.yBodyRot=90; p.setHealth(p.getMaxHealth()); p.invulnerableTime=0; var stand=p.position();
          for(int i=0;i<(v==3?12:34);i++){ ticks(p); if(v==2&&i>=16&&i<24) m.teleportTo(p.getX()+1.2,p.getY(),p.getZ()); } p.setPos(stand); if(v<3) ok(p.getHealth()<p.getMaxHealth(),"прийом "+v+" влучає"); told(p); }
        ok(c.getInt("mask")>0&&r.mine(32).stream().filter(o->o.getPersistentData().contains("rasy_twin")).count()==3,"три двійники"); var tw=r.mine(32).stream().filter(o->o.getPersistentData().contains("rasy_twin")).findFirst().get(); p.setHealth(p.getMaxHealth()); p.invulnerableTime=0; tw.hurt(p.damageSources().playerAttack(p),3);
        ok(tw.isRemoved()&&p.getHealth()<p.getMaxHealth()&&c.getInt("mask")>0,"двійник обпік"); m.invulnerableTime=0; m.hurt(p.damageSources().playerAttack(p),3); ok(c.getInt("held")>0&&c.getInt("mask")==0&&r.mine(32).size()==1,"справжнього оглушено"); told(p);
        c.putInt("held",0); c.putInt("mask",0); c.putInt("move",3); c.putInt("t",0); for(int i=0;i<200;i++) ticks(p); ok(c.getInt("mask")==0&&r.mine(32).size()==1,"двійники щезають самі"); p.setHealth(p.getMaxHealth()); slay(p,m); return; }
      case "Errands"->{ sec(p,1); Item[] w=(Item[])stat(s,"WANT"); for(int i=0;i<3;i++){ var e=r.entity("v"+i); ok(e!=null,"житель "+i); touch(p,e,ItemStack.EMPTY); touch(p,e,new ItemStack(w[c.getInt("w"+i)])); } return; }
      case "Liar"->{ int liar=r.m.getInt("liar"); p.setExperienceLevels(20); int no=(liar+1)%3; Folks.answer(p,no); if(p.experienceLevel==20) Folks.answer(p,no); ok(p.experienceLevel==15&&act(p),"помилка коштує 5 рівнів"); Folks.answer(p,liar); if(!c.contains("won")) Folks.answer(p,liar); for(int i=0;i<6&&act(p)&&Trail.of(p).stage()==s;i++) sec(p,1); return; }
      case "Shells"->{ for(int i=0;i<400;i++) ticks(p); click(p,BlockPos.of(c.getLong("p"+c.getInt("ball")))); return; }
      case "Climb"->{ if(!l.dimension().equals(Trials.MOUNTAIN)) throw new GameTestAssertException("не на горі: "+l.dimension()); if(c.getInt("best")==0) told(p); p.setItemInHand(InteractionHand.MAIN_HAND,r.relic("stone")); if((int)field(s,"zone")==1&&!c.getBoolean("fell")){ for(var b:BlockPos.betweenClosed(p.blockPosition().offset(-5,-1,-5),p.blockPosition().offset(5,-1,5))) l.setBlock(b,Blocks.STONE.defaultBlockState(),2); for(int i=0;i<7&&!c.contains("rocks");i++) sec(p,1); ok(!c.getList("rocks",10).isEmpty(),"брили летять"); c.putBoolean("fell",true); p.hasChangedDimension(); try{ var f=ServerPlayer.class.getDeclaredField("spawnInvulnerableTime"); f.setAccessible(true); f.setInt(p,0); }catch(ReflectiveOperationException e){ throw new RuntimeException(e); } p.setHealth(p.getMaxHealth()); p.invulnerableTime=0; for(int i=0;i<30;i++) ticks(p); ok(c.getList("rocks",10).isEmpty()&&p.getHealth()<p.getMaxHealth(),"брила влучила: "+p.getHealth()); } p.setPos(p.getX(),p.getY()+20,p.getZ()); p.setOnGround(true); sec(p,1); return; }
      case "Sister","Peal"->{ sec(p,1); return; }
      case "Camp"->{ var bell=BlockPos.of(c.getLong("bell")); ok(r.m.contains("belfry"),"дзвіниця є"); click(p,bell); ok(Trail.of(p).stage()==s,"спершу опришки");
        if(r.entity("boss") instanceof Mob m){ m.teleportTo(p.getX()+7,p.getY(),p.getZ()); for(int i=0;i<61;i++) ticks(p); ok(c.getInt("move")==1,"отаман кидає бартку"); p.setHealth(p.getMaxHealth()); p.invulnerableTime=0; for(int i=0;i<30;i++) ticks(p); ok(p.getHealth()<p.getMaxHealth(),"бартка влучила"); int had=r.mine(60).size(); m.setHealth(20); for(int i=0;i<120;i++) ticks(p); ok(c.getBoolean("called")&&r.mine(60).size()==had+2,"отаман покликав своїх"); }
        clear(p,o->true); sec(p,1); ok(click(p,bell)&&Trail.of(p).stage()!=s,"дзвін узято"); return; }
      case "Haul"->{ var to=BlockPos.of(r.m.getLong("belfry")); if(!c.getBoolean("rang")){ c.putBoolean("rang",true); p.setOnGround(true); for(int i=0;i<60;i++){ p.setYRot(p.getYRot()+3); ticks(p); } ok(c.getInt("quiet")==0,"плавно нести тихо"); for(int i=0;i<80&&c.getInt("quiet")==0;i++){ p.setYRot(p.getYRot()+(i/10%2==0?38:-38)); ticks(p); } ok(c.getInt("quiet")>0&&!r.mine(40).isEmpty(),"різкі повороти будять трухляків"); clear(p,o->true); }
        int hung=r.m.getInt("hung"); double d=Run.far(p,to); double k=Math.min(1,50/Math.max(1,d)); int x=(int)(p.getX()+(to.getX()-p.getX())*k),z=(int)(p.getZ()+(to.getZ()-p.getZ())*k); l.getChunk(x>>4,z>>4); p.setPos(x+.5,p.getY(),z+.5); sec(p,1); if(act(p)&&Trail.of(p).stage()!=s) ok(r.m.getInt("hung")==hung+1,"дзвін повішено"); return; }
      case "Dance"->{ int per=(int)field(s,"period"),half=per/2,t=c.getInt("t")+1,at=t%per,k=t/per,seed=c.getInt("seed"); if(c.getBoolean("rest")){ p.setShiftKeyDown(false); clear(p,o->true); sec(p,1); return; }
        int want=(int)call(s,"move",seed,k); var mid=BlockPos.of(c.getLong("c")); if(k==3&&(int)field(s,"no")==0&&c.getInt("miss")==0){ p.setShiftKeyDown(false); ticks(p); if(c.getInt("t")%20==0) sec(p,1); return; }
        if(k==4&&at==1&&(int)field(s,"no")==0) ok(c.getInt("miss")==1,"пропущений удар рахується: "+c.getInt("miss"));
        p.setShiftKeyDown(want==0&&(at==half||at==half+1)); boolean up=want==1&&(at==half||at==half+1); var spot=want==2?danceTile(mid,seed,k):mid.getBottomCenter(); p.setPos(spot.x,spot.y+(up?.6:0),spot.z); p.setOnGround(!up); ticks(p); p.setOnGround(true); if(act(p)&&Trail.of(p).stage()==s&&c.getInt("t")%20==0) sec(p,1); return; }
      case "Rival"->{ var m=(Mob)r.entity("foe"); ok(m!=null,"суперник є"); int pl=c.getInt("plates"); if(pl==3&&!c.getBoolean("hit1")){ c.putBoolean("hit1",true); float hp=m.getHealth(); hold(p,Items.AIR); m.invulnerableTime=0; m.hurt(p.damageSources().playerAttack(p),10); ok(m.getHealth()>hp-5&&m.getHealth()<hp,"щити гасять шкоду: "+hp+" → "+m.getHealth());
          c.putInt("move",1); c.putInt("t",16); m.teleportTo(p.getX()+4,p.getY(),p.getZ()); p.setOnGround(true); p.setHealth(p.getMaxHealth()); p.invulnerableTime=0; for(int i=0;i<16;i++) ticks(p); ok(c.getBoolean("waved")&&p.getHealth()<p.getMaxHealth(),"хвиля влучила"); p.setDeltaMovement(Vec3.ZERO); }
        if(pl>0){ for(int i=0;i<5;i++) if(!c.getBoolean("x"+i)){ var a=BlockPos.of(c.getLong("m"+i)).getBottomCenter(); m.setNoAi(false); m.teleportTo(a.x-3,a.y,a.z); p.setPos(a.x+4,a.y,a.z); c.putInt("held",0); c.putInt("move",3); c.putInt("t",0); for(int j=0;j<30&&c.getInt("held")==0;j++){ ticks(p); if(j>19) m.setPos(m.getX()+.7,m.getY(),m.getZ()); } ok(c.getInt("plates")==pl-1&&c.getBoolean("x"+i)&&c.getInt("held")>0,"щит злетів об менгір "+c); return; } }
        sec(p,1); slay(p,m); return; }
      case "Meet","Settle"->{ sec(p,1); return; }
      case "Fires"->{ if(!c.getBoolean("tried")){ c.putBoolean("tried",true); var keep=r.mine(60).stream().filter(m->m.getType()==EntityType.VINDICATOR).toList(); ok(keep.size()==2&&r.mine(60).size()==4,"двоє паливод і двоє вартових: "+r.mine(60).size()); var m=Marks.all(r).get(0); var at=BlockPos.of(m.getLong("p")); chant(p,(String)field(s,"what")); NeoForge.EVENT_BUS.post(new ProjectileImpactEvent(new Snowball(l,p),new BlockHitResult(at.getCenter(),Direction.UP,at,false))); ok(m.getInt("lit")==1,"багаття замерзло");
          for(var k:keep) k.teleportTo(at.getX()+1.5,at.getY(),at.getZ()+.5); for(int i=0;i<140&&m.getInt("lit")==1;i++) ticks(p); ok(m.getInt("lit")==0,"паливода роздмухав багаття");
          var home=p.position(); p.setPos(at.getX()+.5,at.getY(),at.getZ()+2.5); for(int i=0;i<50;i++) ticks(p); ok(c.getDouble("heat")>.3,"біля вогню спекотно: "+c.getDouble("heat")); p.setPos(at.getX()+.5,at.getY()+30,at.getZ()+.5); for(int i=0;i<60;i++) ticks(p); ok(c.getDouble("heat")==0,"далі від вогню холоне"); p.setPos(home); } }
      case "Zharovar"->{ var m=(Mob)r.entity("foe"); ok(m!=null,"Жаровар є"); for(int v=1;v<=4&&act(p);v++){ c.putInt("move",v); c.putInt("t",0); c.remove("wave"); m.teleportTo(p.getX()+(v==3?9:4),p.getY(),p.getZ()); var stand=p.position(); m.setYRot(90); float hp=p.getMaxHealth(); boolean hurt=false; for(int i=0;i<80&&!hurt;i++){ p.setOnGround(true); p.setHealth(hp); p.invulnerableTime=0; p.setPos(stand); if(v==3&&c.getInt("t")>30) m.teleportTo(stand.x+1,stand.y,stand.z); ticks(p); hurt=p.getHealth()<hp; } ok(hurt,"прийом "+v+" влучає"); p.setHealth(hp); p.setDeltaMovement(Vec3.ZERO); }
        c.putInt("move",0); c.putInt("t",0); c.remove("wave"); m.setHealth(m.getMaxHealth()); m.invulnerableTime=0; float hp=m.getHealth(); m.hurt(p.damageSources().playerAttack(p),30); float hot=hp-m.getHealth(); for(int i=0;i<3;i++){ p.tickCount+=12; m.invulnerableTime=0; m.hurt(SpellDamageSource.source(p,SpellRegistry.getSpell(spell(p))),1); } ok(c.getInt("held")>0&&c.getInt("chill")==3,"замерз за третім разом: "+c); m.setHealth(hp); m.invulnerableTime=0; m.hurt(p.damageSources().playerAttack(p),30); ok(hp-m.getHealth()>hot*2,"замерзлого б'ють сильніше: "+hot+" → "+(hp-m.getHealth())); told(p); for(int i=0;i<7;i++) sec(p,1); ok(c.getInt("held")==0&&c.getInt("chill")==0&&c.getInt("wave")>0,"вирвався з криги"); slay(p,m); return; }
    }
    if(Space.turn(p,r,s,n)||Craft.turn(p,r,s,n)||Sky.turn(p,r,s,n)) return;
    if(s instanceof Slay){ for(String b:kin(p).bosses()) if(act(p)&&Trail.of(p)!=null&&Trail.of(p).stage()==s&&((List<?>)call(s,"bosses")).contains(b)&&!r.s().getList("kills",8).contains(net.minecraft.nbt.StringTag.valueOf(b))) { @SuppressWarnings("unchecked") var t=(EntityType<? extends LivingEntity>)BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(b)); slay(p,mob(l,t,p,4,0)); } return; }
    if(n.equals("Alpha")||n.equals("Catcher")){ if(r.entity("foe") instanceof Mob m){ for(int i=0;i<160&&act(p)&&Trail.of(p).stage()==s;i++){ if(i%50==0) m.teleportTo(p.getX()+3+i/50*3,p.getY(),p.getZ()); ticks(p); if(i%20==19) sec(p,1); } if(!c.getBoolean("low")){ c.putBoolean("low",true); m.setHealth(m.getMaxHealth()*(n.equals("Alpha")?.5f:.6f)); return; } if(n.equals("Alpha")){ ok(c.getInt("calls")>0,"альфа скликав зграю"); m.setHealth(5); sec(p,1); ok(c.getBoolean("down"),"альфа ліг"); told(p); } } }
    if(s instanceof Duel){ if(l.dimension().equals(Trials.MOUNTAIN)){ var w=EntityType.HUSK.create(l); w.setUUID(c.getUUID("foe")); slay(p,w); return; } sec(p,1); if(r.entity("foe") instanceof Mob m){ clear(p,o->o!=m); slay(p,m); } return; }
    if(s instanceof Summit){ long end=System.currentTimeMillis()+60000; while(!c.contains("to")&&System.currentTimeMillis()<end){ sec(p,1); try{ Thread.sleep(3); }catch(InterruptedException e){} } told(p); ok(Run.far(p,BlockPos.of(c.getLong("to")))<=500,"вершина поблизу"); c.putLong("to",p.blockPosition().asLong()); p.setOnGround(true); sec(p,1); return; }
    if(s instanceof Reach){ c.putLong("to",p.blockPosition().asLong()); sec(p,1); return; }
    if(s instanceof Carry){ if(!c.contains("to")){ long end=System.currentTimeMillis()+60000; while(!c.contains("to")&&System.currentTimeMillis()<end){ sec(p,1); try{ Thread.sleep(3); }catch(InterruptedException e){} } told(p); } c.putLong("to",p.blockPosition().asLong()); sec(p,1); return; }
    if(s instanceof Hold){ clear(p,o->true); sec(p,1); return; }
    if(s instanceof Quiz){ for(int i=0;i<5;i++) if(act(p)&&Trail.of(p).stage()==s) Folks.answer(p,i); return; }
    if(s instanceof Rhythm){ int per=(int)field(s,"period"),half=per/2; int at=(c.getInt("t")+1)%per; p.setShiftKeyDown(at==half||at==half+1); ticks(p); if(c.getInt("t")%20==0) sec(p,1); return; }
    if(s instanceof Rings){ var v=(Vec3)call(s,"ring",r,(double)c.getInt("ring")); p.setPos(v.x,v.y-1,v.z); ticks(p); return; }
    if(s instanceof Marks){ sec(p,1); if(!act(p)||Trail.of(p).stage()!=s) return; var how=(Marks.How)field(s,"how"); String what=(String)field(s,"what"); @SuppressWarnings("unchecked") var held=(Predicate<ItemStack>)field(s,"held");
      if(held!=null) for(Item i:BuiltInRegistries.ITEM) if(held.test(new ItemStack(i))){ hold(p,i); break; }
      for(var m:Marks.all(r)) if(m.getInt("lit")==0){ var at=BlockPos.of(m.getLong("p")); var home=p.position(); clear(p,o->true);
        switch(how){ case CLICK->click(p,at); case STAND->{ p.setPos(at.getBottomCenter()); sec(p,1); } case BREAK->NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(l,at,l.getBlockState(at),p));
          case SPELL->{ chant(p,what); var b=new Snowball(l,p); NeoForge.EVENT_BUS.post(new ProjectileImpactEvent(b,new BlockHitResult(at.getCenter(),Direction.UP,at,false))); }
          case SKILL->{ p.setPos(at.getBottomCenter()); if(what.contains(":")) chant(p,what); else { kin(p).use(p,what); Quests.data(p).remove("cd"); } } }
        p.setPos(home); return; } return; }
    Extra.turn(p,r,s,n);
  }
  static Vec3 danceTile(BlockPos c,int seed,int k){ try{ var d=Class.forName("ua.rasy.folk.magic.HillTrials$Dance"); var a=d.getDeclaredMethod("tile",int.class,int.class); a.setAccessible(true); var b=d.getDeclaredMethod("tile",BlockPos.class,int.class); b.setAccessible(true); return (Vec3)b.invoke(null,c,a.invoke(null,seed,k)); }catch(Exception e){ throw new RuntimeException(e); } }
  static Object astat(String n){ try{ var f=Class.forName("ua.rasy.folk.magic.Altars").getDeclaredField(n); f.setAccessible(true); return f.get(null); }catch(Exception e){ throw new RuntimeException(e); } }
  static Object stat(Object o,String n){ try{ var f=o.getClass().getDeclaredField(n); f.setAccessible(true); return f.get(null); }catch(Exception e){ throw new RuntimeException(e); } }
  static Object call(Object o,String n,Object... a){ for(Class<?> c=o.getClass();c!=null;c=c.getSuperclass()) for(var m:c.getDeclaredMethods()) if(m.getName().equals(n)&&m.getParameterCount()==a.length) try{ m.setAccessible(true); return m.invoke(o,a); }catch(Exception e){ throw new RuntimeException(e); } return null; }

  static void home(ServerPlayer p,Level where){ if(p.level()!=where) p.teleportTo((ServerLevel)where,X+.5,100,Z+.5,0,0); p.serverLevel().getChunk(X>>4,Z>>4); if(where.dimension()==Level.OVERWORLD) go(p,X+.5,Z+.5);
    else { var l=(ServerLevel)where; for(var b:BlockPos.betweenClosed(X-30,99,Z-30,X+30,99,Z+30)) l.setBlock(b,Blocks.STONE.defaultBlockState(),2); for(var b:BlockPos.betweenClosed(X-30,100,Z-30,X+30,106,Z+30)) l.setBlock(b,Blocks.AIR.defaultBlockState(),2); p.moveTo(X+.5,100,Z+.5); } p.setOnGround(true); p.hasChangedDimension(); }

  static void play(GameTestHelper h,Folk k){
    var p=player(h); var ow=h.getLevel(); var t0=System.currentTimeMillis();
    NeoOriginsAPI.setOrigin(p,LAYER,Rasy.id(k.id+"_1")); p.getData(com.cyberday1.neoorigins.attachment.OriginAttachments.originData()).setHadAllOrigins(true); Quests.second(p); Quests.second(p); ok(k.tier(p)==1,k.id+": I");
    for(String s:List.of("welcome","welcome.text","evolved","returned","first.reward")) text(Rasy.t(k.id+"."+s));
    // дерево збігається з кодом
    var tree=TREE.getAsJsonArray("races").get(k.index).getAsJsonObject(); var nodes=tree.getAsJsonArray("nodes"); ok(nodes.size()==k.skills.size(),"вузлів стільки, скільки навичок");
    for(int i=0;i<nodes.size();i++){ var o=nodes.get(i).getAsJsonObject(); var s=k.skills.get(i); ok(o.get("id").getAsString().equalsIgnoreCase(s.name)&&o.get("t").getAsInt()==s.tier&&o.getAsJsonArray("lv").size()==s.max&&(o.get("k").getAsInt()==1)==(!s.spell.isEmpty()||k.isActive(s)),"вузол "+s.name); }
    for(int q=1;q<=5;q++){
      p.getInventory().clearContent(); moon(ow,18000); for(var e:List.copyOf(ow.getEntitiesOfClass(Mob.class,new AABB(X-60,-64,Z-60,X+60,300,Z+60)))) e.discard();
      var where=field(k.quest(q),"where"); home(p,where==Level.NETHER?ow.getServer().getLevel(Level.NETHER):where==Level.END?ow.getServer().getLevel(Level.END):ow);
      var lines=tree.getAsJsonArray("quests").get(q-1).getAsJsonObject().getAsJsonArray("s"); Extra.before(p,k,q);
      ok(Quests.start(p),k.id+" "+q+": почато"); text(Rasy.t(k.id+".q"+q+".go")); ok(Quests.describe(p).steps().size()==lines.size(),"кроків стільки, скільки в дереві: "+Quests.describe(p).steps().size()+" і "+lines.size());
      Stage was=null; int same=0;
      while(act(p)){ var s=Trail.of(p).stage(); if(s!=was){ was=s; same=0; told(p); for(Rule u:rules(s)){ text(Rasy.t("rule."+u.key())); if(u.fatal()) text(Rasy.t((boolean)field(s,"soft")?"redo.rule."+u.key():"fail.k.rule."+u.key())); } } else if(++same>(s instanceof Rhythm||s.getClass().getSimpleName().equals("Dance")?3500:600)) throw new GameTestAssertException(k.id+" "+q+": застряг на "+s.getClass()+" гравець "+p.position()+" ворогів "+Trail.of(p).mine(100).stream().map(m->m.getType().toShortString()+m.position()+m.isAlive()).toList()+" "+Trail.of(p).s()); Extra.ready(p,k,q); turn(p); }
      if(q==1) ok(Quests.quest(p)==2&&p.getInventory().contains(new ItemStack(k.book())),k.id+" 1: пройдено, книга є"); else { ok(done(p),k.id+" "+q+": пройдено"); p.setExperienceLevels(200); ok(Quests.evolve(p)&&k.tier(p)==q,"еволюція "+q); Quests.second(p); }
      ok(!p.level().dimension().location().getNamespace().equals("rasy"),"гравець удома"); ok(Rasy.QUEST_ITEMS.stream().noneMatch(i->Quests.has(p,i.get())),"речей квесту не лишилось");
      home(p,ow); k.body(p,k.tier(p)); k.live(p,k.tier(p)); for(int i=0;i<25;i++) ticks(p);
      for(var s:k.skills){ var id=Rasy.id(k.id+"/"+s.name.toLowerCase(Locale.ROOT)); ok(NeoOriginsAPI.hasPower(p,id)==(s.tier<=k.tier(p)),"сила "+id); text(Component.translatable("power.rasy."+k.id+"."+s.name.toLowerCase(Locale.ROOT)+".name"));
        if(s.tier>k.tier(p)) continue; if(!s.spell.isEmpty()) chant(p,s.spell); else if(k.isActive(s)){ Quests.data(p).remove("cd"); Extra.skill(p,k,s); } }
    }
    for(var s:k.skills) for(int i=1;i<s.max;i++){ p.setExperienceLevels(100); ok(Quests.upgrade(p,s.index),s.name+" "+(i+1)); } k.body(p,5); k.live(p,5); for(var s:k.skills) if(k.isActive(s)){ Quests.data(p).remove("cd"); Extra.skill(p,k,s); }
    Extra.after(p,k);
    NeoOriginsAPI.setOrigin(p,LAYER,Rasy.id("upyr_1")); Quests.second(p); for(var a:BuiltInRegistries.ATTRIBUTE.holders().toList()){ var at=p.getAttribute(a); if(at!=null) ok(at.getModifiers().stream().noneMatch(m->m.id().getPath().startsWith("k/")),"дари забрано: "+a.getRegisteredName()); }
    new PrintStream(System.out,true,java.nio.charset.StandardCharsets.UTF_8).println("[RASY] РАСА "+k.id+" пройшла все за "+(System.currentTimeMillis()-t0)+" мс"); p.discard(); ow.getServer().getPlayerList().remove(p);
  }
  @SuppressWarnings("unchecked") static List<Rule> rules(Stage s){ return (List<Rule>)field(s,"rules"); }

  /** Тестовий сервер не читає вимірів із датапаків, тож світи квестів ставимо самі. */
  static void world(net.minecraft.server.MinecraftServer s,net.minecraft.resources.ResourceKey<Level> k,boolean mountain){
    if(s.getLevel(k)!=null) return; var reg=s.registryAccess(); var type=reg.registryOrThrow(Registries.DIMENSION_TYPE).getHolderOrThrow(net.minecraft.resources.ResourceKey.create(Registries.DIMENSION_TYPE,k.location()));
    var stem=new net.minecraft.world.level.dimension.LevelStem(type,new Trials(new net.minecraft.world.level.biome.FixedBiomeSource(reg.registryOrThrow(Registries.BIOME).getHolderOrThrow(net.minecraft.world.level.biome.Biomes.WINDSWEPT_HILLS)),mountain));
    var l=new ServerLevel(s,(java.util.concurrent.Executor)field(s,"executor"),(net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess)field(s,"storageSource"),new net.minecraft.world.level.storage.DerivedLevelData(s.getWorldData(),s.getWorldData().overworldData()),k,stem,((net.minecraft.server.level.progress.ChunkProgressListenerFactory)field(s,"progressListenerFactory")).create(1),false,0,List.of(),false,null);
    s.forgeGetWorldMap().put(k,l); s.markWorldsDirty(); }

  @GameTest(template="empty",timeoutTicks=2000,batch="d") public static void folk(GameTestHelper h){
    String only=System.getenv("RASY_ONLY"); if(only!=null&&!only.equals("folk")&&Kins.named(only)==null){ h.succeed(); return; }
    LANG=json("lang/uk_ua.json"); EN=json("lang/en_us.json"); TREE=json("ui/races.json");
    var sv=h.getLevel().getServer(); world(sv,Trials.MOUNTAIN,true); world(sv,Trials.VOID,false);
    for(var d:List.of(Level.OVERWORLD,Level.NETHER)) for(int x=-6;x<=6;x++) for(int z=-6;z<=6;z++) sv.getLevel(d).setChunkForced((X>>4)+x,(Z>>4)+z,true);
    h.runAfterDelay(60,()->{ List<String> bad=new ArrayList<>(); for(var k:Kins.ALL) if(k instanceof Folk f&&(only==null||only.equals("folk")||only.equals(f.id))) try{ play(h,f); }catch(Throwable e){ e.printStackTrace(); bad.add(f.id); String m=f.id+": "+e; new PrintStream(System.out,true,java.nio.charset.StandardCharsets.UTF_8).println("[RASY] ПРОВАЛ "+m.substring(0,Math.min(500,m.length()))); }
    if(!bad.isEmpty()) throw new GameTestAssertException("не всі раси пройшли: "+bad.size()); h.succeed(); });
  }
}
