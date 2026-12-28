package rasytest;
import static rasytest.FolkTest.*;
import static rasytest.RasyTest.*;
import java.util.*;
import java.util.function.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import ua.rasy.*;
import ua.rasy.folk.*;
import ua.rasy.folk.craft.*;

/** Ходи рас механізмів: ті самі торкання й удари, що й у гравця. */
final class Craft {
  static final Item[] MEALS={Items.MUSHROOM_STEW,Items.BREAD,Items.COOKED_COD,Items.COOKED_BEEF,Items.COOKIE};
  static void use(ServerPlayer p,Item i){ hold(p,i); p.getCooldowns().removeCooldown(i); NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(p,InteractionHand.MAIN_HAND)); }
  static boolean on(ServerPlayer p,Stage s){ return act(p)&&Trail.of(p)!=null&&Trail.of(p).stage()==s; }
  /** Потягові потрібна завантажена земля попереду, як і в грі. */
  static void load(ServerLevel l,double x,double z){ var c=new ChunkPos(BlockPos.containing(x,0,z)); for(int i=-2;i<=2;i++) for(int j=-2;j<=2;j++) l.setChunkForced(c.x+i,c.z+j,true); long end=System.currentTimeMillis()+2000;
    for(int i=-1;i<=1;i++) for(int j=-1;j<=1;j++) l.getChunk(c.x+i,c.z+j); 
    while(!l.isPositionEntityTicking(c.getMiddleBlockPosition(100))&&System.currentTimeMillis()<end) if(!l.getChunkSource().pollTask()) Thread.yield(); }

  static boolean turn(ServerPlayer p,Run r,Stage s,String n){
    CompoundTag c=r.s(); ServerLevel l=p.serverLevel(); var goal=(BlockPos)call(s,"goal",r); String id=r.kin.id;
    p.setInvisible(id.equals("hremlin")); 
    if(id.equals("koval")&&s instanceof Duel) hold(p,Items.IRON_PICKAXE);
    if(s instanceof Signal){ use(p,Items.COPPER_INGOT); return true; }
    if(s instanceof Dial){ int bad=c.getInt("bad"),had=c.getInt("n"); if(had==0&&bad==0){ ticks(p); click(p,goal); ok(c.getInt("bad")==1,"промах видно"); } for(int i=0;i<200;i++){ double a=c.getInt("t")%(int)call(s,"pace",r)/(double)(int)call(s,"pace",r); if(a>.44&&a<.56) break; ticks(p); } click(p,goal); return true; }
    if(s instanceof Ember){ if(c.getInt("heat")<40){ @SuppressWarnings("unchecked") var f=(Predicate<ItemStack>)field(s,"food"); hold(p,Items.DIRT); int h=c.getInt("heat"); click(p,goal); ok(c.getInt("heat")==h,"земля не горить"); for(Item i:BuiltInRegistries.ITEM) if(f.test(new ItemStack(i))){ hold(p,i); break; } p.getMainHandItem().setCount(4); for(int i=0;i<3;i++) click(p,goal); ok(c.getInt("heat")>h,"підкинуто"); } clear(p,o->true); sec(p,1); return true; }
    if(s instanceof Ride) return ride(p,r,(Ride)s);
    switch(n){
      case "Wake"->{ var m=r.l().getEntity(r.m.getUUID("pup")); ok(m!=null,"Гвинтик є"); for(int i=0;i<5;i++){ p.tickCount+=6; ok(on(p,s)&&touch(p,m,ItemStack.EMPTY),"поворот "+i); } ok(!on(p,s),"заведено"); return true; }
      case "Fetch"->{ var m=(Mob)r.l().getEntity(r.m.getUUID("pup")); for(int i=0;i<30&&c.getInt("up")==0;i++){ if(i==8){ var b=BlockPos.of(c.getLong("c")).getBottomCenter(); m.teleportTo(b.x,b.y,b.z); } sec(p,1); } ok(c.getInt("up")>0,"викопав"); told(p); var at=BlockPos.of(c.getLong("c")); if(c.getInt("n")==0){ ok(click(p,at)&&c.getInt("n")==1,"перша шестерня"); return true; }
        for(int h=1;h<=2;h++){ click(p,at); var to=BlockPos.of(c.getLong("c")); ok(!to.equals(at)&&c.getInt("hops")==h,"стрибнув "+h); ok(!click(p,to),"у польоті не взяти"); for(int i=0;i<15;i++) ticks(p); ok(l.getBlockState(to).is(Rasy.MARK.get()),"приземлився"); at=to; } click(p,at); ok(!on(p,s),"дві шестерні"); return true; }
      case "Mill"->{ for(int i=0;i<7;i++){ p.tickCount+=7; click(p,goal); } ok(c.getInt("n")==7,"сім обертів"); told(p); p.tickCount+=7; click(p,goal); ok(c.getInt("n")==7,"заклинило"); p.setShiftKeyDown(true); p.tickCount+=7; click(p,goal); p.setShiftKeyDown(false); for(int i=0;i<5;i++){ p.tickCount+=7; click(p,goal); } ok(!on(p,s),"змелено"); return true; }
      case "Chimes"->{ var set=new java.util.HashSet<Long>(); for(int i=0;i<3;i++) set.add(c.getLong("b"+i)); ok(set.size()==3,"три дзвони окремо"); for(int g=0;g<3;g++){ for(int i=0;i<120&&c.contains("play");i++) ticks(p); ok(c.getInt("len")==2+g,"нот: "+c.getInt("len")); int[] u=c.getIntArray("tune"); if(g==1){ click(p,BlockPos.of(c.getLong("b"+(u[0]+1)%3))); ok(c.contains("play")&&c.getInt("len")==3,"фальш: слухай ще"); for(int i=0;i<120&&c.contains("play");i++) ticks(p); } for(int i=0;i<2+g;i++) click(p,BlockPos.of(c.getLong("b"+u[i]))); } ok(c.contains("won"),"скринька відчинилася"); for(int i=0;i<40&&on(p,s);i++) ticks(p); ok(!on(p,s),"серце взято"); return true; }
      case "Mites"->{ sec(p,1); ok(r.mine(48).size()==5,"п'ять жуків"); click(p,goal); ok(on(p,s),"спершу жуки"); clear(p,o->true); told(p); ok(click(p,goal)&&!on(p,s),"колбу взято"); return true; }
      case "Sentry"->{ var at=goal.getBottomCenter(); double yaw=Math.toRadians(c.getInt("base")); var see=at.add(-Math.sin(yaw)*4,0,Math.cos(yaw)*4); var blind=at.add(Math.sin(yaw)*2,0,-Math.cos(yaw)*2); c.putInt("t",0); c.putInt("alert",0); p.setPos(see); click(p,goal); ok(!c.contains("won"),"спереду не взяти"); c.putInt("alert",0); p.setHealth(p.getMaxHealth()); p.invulnerableTime=0; for(int i=0;i<18;i++) ticks(p); ok(p.getHealth()<p.getMaxHealth(),"турель влучила: "+c); p.setHealth(p.getMaxHealth()); c.putInt("t",0); c.putInt("alert",0); p.setPos(blind); for(int i=0;i<9;i++) ticks(p); ok(c.getInt("alert")==0,"за спиною не бачить"); c.putInt("t",0); click(p,goal); ok(c.contains("won"),"пружину висмикнуто"); for(int i=0;i<45&&on(p,s);i++) ticks(p); return true; }
      case "Dzyhar"->{ var m=(Mob)r.entity("foe"); ok(m!=null,"Дзиґар є"); told(p); for(int i=0;i<62;i++) ticks(p); var stand=p.position(); p.setOnGround(true);
        for(int v=1;v<=4&&on(p,s);v++){ m.teleportTo(stand.x+3,stand.y,stand.z); p.setPos(stand); m.setYRot(90); m.yBodyRot=90; c.putInt("move",v); c.putInt("t",0); p.setHealth(p.getMaxHealth()); p.invulnerableTime=0; boolean hit=false; for(int i=0;i<(v==2?84:v==3?64:v==1?24:36);i++){ p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO); ticks(p); p.setPos(stand); if(v==4) m.teleportTo(stand.x+1,stand.y,stand.z); hit|=p.getHealth()<p.getMaxHealth(); } ok(hit,"прийом "+v+" влучає"); told(p); }
        c.putInt("move",0); c.putInt("t",0); m.invulnerableTime=0; float hp=m.getHealth(); m.hurt(p.damageSources().playerAttack(p),10); ok(hp-m.getHealth()<4,"заведений майже не відчуває: "+(hp-m.getHealth()));
        for(int k=2;k>=0;k--){ c.putInt("move",5); c.putInt("t",0); m.teleportTo(stand.x+3,stand.y,stand.z); m.setYRot(90); m.yBodyRot=90; p.setPos(stand); touch(p,m,ItemStack.EMPTY); ok(c.getInt("left")==k+1,"спереду ключа не дістати"); p.setPos(stand.x+6,stand.y,stand.z); touch(p,m,ItemStack.EMPTY); ok(c.getInt("left")==k,"ключ повернуто: "+c.getInt("left")); } ok(c.getInt("move")==6,"завод скінчився"); told(p);
        m.invulnerableTime=0; hp=m.getHealth(); m.hurt(p.damageSources().playerAttack(p),10); ok(hp-m.getHealth()>5,"тепер відчуває"); for(int i=0;i<175;i++) ticks(p); ok(c.getInt("left")==3,"закрутився знову"); p.setHealth(p.getMaxHealth()); slay(p,m); return true; }
      case "Boiler"->{ if(!c.contains("tried")){ c.putBoolean("tried",true); hold(p,Items.DIRT); int h=c.getInt("heat"); click(p,goal); ok(c.getInt("heat")==h,"земля не горить"); sec(p,1); ok(r.mine(40).size()>=2,"іржавці йдуть"); var m=r.mine(40).get(0); m.teleportTo(goal.getX()+2.5,goal.getY(),goal.getZ()+.5); float hp=m.getHealth(); c.putInt("heat",60); p.tickCount+=70; p.setShiftKeyDown(true); click(p,goal); p.setShiftKeyDown(false); ok(c.getInt("heat")==30&&m.getHealth()<hp,"пара обпекла: "+c.getInt("heat")); c.putInt("leak1",3); told(p); for(int i=0;i<3;i++){ p.tickCount+=7; click(p,BlockPos.of(c.getLong("pipe1"))); } ok(c.getInt("leak1")==0,"трубу залатано"); }
        if(c.getInt("heat")<40){ hold(p,Items.COAL); p.getMainHandItem().setCount(4); int h=c.getInt("heat"); for(int i=0;i<3;i++) click(p,goal); ok(c.getInt("heat")>h,"підкинуто"); } for(int i=0;i<4;i++) for(int j=0;j<3;j++){ p.tickCount+=7; click(p,BlockPos.of(c.getLong("pipe"+i))); } clear(p,o->true); sec(p,1); return true; }
      case "Gears"->{ gears(p,r,s); return true; }
      case "Odd"->{ int odd=c.getInt("odd"); if(c.getInt("n")==1&&!c.contains("tried")){ c.putBoolean("tried",true); click(p,(BlockPos)call(s,"slot",r,(odd+1)%8)); ok(!r.mine(32).isEmpty()&&c.getInt("n")==1,"помилка кличе майстрів"); clear(p,o->true); odd=c.getInt("odd"); } click(p,(BlockPos)call(s,"slot",r,odd)); return true; }
      case "Domino"->{ int[] want={0,0,0,0,1, 1,2,2,2,2, 0,0,0,0,0}; if(!c.contains("tried")){ c.putBoolean("tried",true); for(int i=0;i<15;i++) while(c.getIntArray("d")[i]!=0) click(p,(BlockPos)call(s,"slot",r,i)); click(p,(BlockPos)call(s,"button",r)); for(int i=0;i<80;i++) ticks(p); ok(on(p,s)&&c.getInt("lit")==0,"повз діжку не рахується"); }
        for(int i=0;i<15;i++) for(int t=0;t<4&&c.getIntArray("d")[i]!=want[i];t++) click(p,(BlockPos)call(s,"slot",r,i)); click(p,(BlockPos)call(s,"button",r)); for(int i=0;i<200&&on(p,s);i++) ticks(p); return true; }
      case "Knocks"->{ sec(p,1); if(!on(p,s)) return true; int who=c.getInt("who"); if(who==1){ hold(p,Items.BREAD); click(p,goal); } else if(who==2&&c.getInt("n")==1&&!c.contains("tried")){ c.putBoolean("tried",true); click(p,goal); ok(c.getInt("n")==0,"чужого впущено: спочатку"); clear(p,o->true); } return true; }
      case "Things"->{ sec(p,1); int now=(int)call(s,"now",r); told(p); for(Mob m:r.mine(48)) if(m.getPersistentData().getInt("rasy_thing")==now){ touch(p,m,ItemStack.EMPTY); break; } ok(c.getBoolean("held"),"річ упіймано"); told(p); click(p,BlockPos.of(c.getLong("p"+now))); return true; }
      case "Guests"->{ sec(p,1); for(Mob m:r.mine(48)) if(on(p,s)&&m.getPersistentData().contains("rasy_guest")){ int w=m.getPersistentData().getInt("rasy_guest"); if(c.getInt("n")==0) touch(p,m,new ItemStack(MEALS[(w+1)%5])); touch(p,m,new ItemStack(MEALS[w])); } return true; }
      case "Blades"->{ told(p); var a=(BlockPos)call(s,"spot",r,0); if(!c.contains("tried")){ c.putBoolean("tried",true); hold(p,Items.IRON_INGOT); click(p,a); for(int i=0;i<170;i++) ticks(p); ok(c.getInt("at")==0,"перегріто"); }
        hold(p,Items.IRON_INGOT); click(p,a); for(int i=0;i<95;i++) ticks(p); click(p,a); ok(c.getInt("at")==2,"витягнуто"); told(p); for(int h=0;h<3;h++){ for(int i=0;i<12;i++) ticks(p); click(p,(BlockPos)call(s,"spot",r,1)); } ok(c.getInt("at")==3,"викувано"); told(p); click(p,(BlockPos)call(s,"spot",r,2)); return true; }
      case "Rubble"->{ sec(p,9); if(!on(p,s)) return true; ok(r.mine(64).size()==3,"троє шахтарів"); p.setPos(goal.getBottomCenter()); sec(p,1); return true; }
    }
    if(s instanceof Need){ switch(id){ case "domovyk"->p.getInventory().add(new ItemStack(Items.BREAD,8)); case "koval"->{ var i=new ItemStack(Items.IRON_PICKAXE); var e=p.registryAccess().registryOrThrow(Registries.ENCHANTMENT); i.enchant(e.getHolderOrThrow(Enchantments.EFFICIENCY),5); i.enchant(e.getHolderOrThrow(Enchantments.FORTUNE),3); i.enchant(e.getHolderOrThrow(Enchantments.UNBREAKING),3); p.getInventory().add(i); } default->{ return false; } } sec(p,3); return true; }
    return false;
  }

  static void gears(ServerPlayer p,Run r,Stage s){
    var c=r.s(); int[] pool=c.getIntArray("pool").clone(),from=c.getIntArray("from"),want={5,6,7},now=new int[9]; for(int g:c.getIntArray("now")) if(g>0) pool[g-1]++;
    ok(solve(0,pool,from,want,now),"загадка має розв'язок"); for(int pass=0;pass<6&&on(p,s);pass++) for(int k=0;k<9;k++) for(int t=0;t<4&&on(p,s)&&c.getIntArray("now")[k]!=now[k];t++) click(p,(BlockPos)call(s,"slot",r,k)); told(p); }
  static boolean solve(int i,int[] pool,int[] from,int[] want,int[] now){ if(i==3) return true; for(int a=0;a<27;a++){ int[] g={a%3,a/3%3,a/9}; if(from[i]+g[0]+g[1]+g[2]-3!=want[i]) continue; int[] q=pool.clone(); boolean fit=true; for(int j:g) if(--q[j]<0) fit=false; if(!fit) continue; for(int j=0;j<3;j++) now[i*3+j]=g[j]+1; if(solve(i+1,q,from,want,now)) return true; } return false; }

  static final boolean DEBUG=true;
  static boolean ride(ServerPlayer p,Run r,Ride s){
    int each=(int)field(s,"barrels"),length=(int)field(s,"length"); CompoundTag c=r.s(); boolean plan=c.contains("clock");
    for(int k=0;k<100&&on(p,s);k++){
      double d=Ride.gone(r); var at=(net.minecraft.world.phys.Vec3)call(s,"flat",c,d+60); if(k%50==0) load(p.serverLevel(),at.x,at.z); if(!c.contains("near")){ c.putBoolean("near",true); for(int i=0;i<60;i+=16){ var b=(net.minecraft.world.phys.Vec3)call(s,"flat",c,(double)i); load(p.serverLevel(),b.x,b.z); } }
      p.zza=1; if(plan){ double lag=258*(48-c.getInt("clock")+k%20/20.)/46-d,v=Ride.speed(r); p.zza=lag/40+.28>v?1:lag/40+.24<v?-1:0; } if(c.contains("calm")&&Ride.speed(r)>Ride.TOP) p.zza=0;
      if(each>0){ int i=(int)(d/each)+1; double side=(double)call(s,"side",i); p.xxa=(float)-side; if(i*each-d>18) p.xxa=0; }
      if(!plan&&!c.contains("calm")&&k==0) use(p,Items.COAL);
      ticks(p); ok(Ride.speed(r)<=Ride.TOP*1.46,"швидкість має межу"); if(k%25==0&&DEBUG) System.out.println("[RIDE] d="+d+" v="+Ride.speed(r)+" h="+c.getIntArray("h").length+" seat="+r.entity("seat")+" veh="+p.getVehicle()+" off="+c.getInt("off")+" p="+p.position()+" z="+p.zza); if(k%20==19){ p.setHealth(p.getMaxHealth()); Quests.second(p); if(on(p,s)&&r.s().getBoolean("held")){ p.setHealth(p.getMaxHealth()); clear(p,o->true); } } }
    p.zza=0; p.xxa=0; if(!act(p)) return true; if(Trail.of(p).stage()!=s) ok(p.getVehicle()==null,"зійшов з потяга");
    return true; }

  /** Навичкам, що б'ють ворогів, потрібен ворог просто перед гравцем. */
  static Mob target(ServerPlayer p,Folk k,Skill s){ if(k!=Koval.KIN&&!(k==Domovyk.KIN&&s.name.equals("PANTRY"))) return null; var z=dummy(p,3); p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,z.getBoundingBox().getCenter()); return z; }
  /** Зомбі без розуму й броні на 100 здоров'я. */
  static Mob dummy(ServerPlayer p,double far){ var z=(Mob)RasyTest.mob(p.serverLevel(),EntityType.HUSK,p,far,0); z.setNoAi(true); z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100); z.setHealth(100); return z; }
  /** Удар рукою на 4 шкоди; повертає, скільки справді зняв. */
  static float punch(ServerPlayer p,LivingEntity z,float a){ for(int i=0;i<20;i++) p.tickCount++; Quests.data(p).remove("swing_at"); float was=z.getHealth(); z.invulnerableTime=0; z.hurt(p.damageSources().playerAttack(p),a); return was-z.getHealth(); }
  static void released(ServerPlayer p,String n){ ok(Folk.charged(p),n+" зарядив удар"); var z=dummy(p,2); float one=punch(p,z,4); ok(!Folk.charged(p),n+": заряд витрачено"); float two=punch(p,z,4); ok(one-two>3,n+": заряджений удар сильніший: "+one+" і "+two); z.discard(); Quests.data(p).remove("hot_wait"); }

  static void koval(ServerPlayer p){
    var k=Koval.KIN; for(int i=0;i<30;i++) ticks(p); Quests.data(p).remove("cd"); Quests.data(p).remove("swing"); var z=dummy(p,3); p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,z.getBoundingBox().getCenter());
    float a=punch(p,z,4),b=punch(p,z,4),c=punch(p,z,4); ok(a==b&&c>b*1.3,"третій удар сильніший: "+a+" "+b+" "+c); ok(z.getEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN).getAmplifier()==6,"третій удар оглушує"); z.removeAllEffects(); z.setHealth(100);
    k.use(p,"SLEDGE"); ok(z.getHealth()==100,"кувалда ще летить"); for(int i=0;i<14;i++) ticks(p); ok(z.getHealth()<=87,"кувалда б'є: "+z.getHealth()); ok(z.getEffect(Rasy.LOOSE).getAmplifier()==1,"броня тріснула"); ok(Folk.cooling(p,k.SLEDGE)>0,"кувалда перезаряджається"); z.removeAllEffects(); z.setHealth(100);
    k.use(p,"VEIN"); for(int i=0;i<20;i++) ticks(p); ok(z.getHealth()<=83,"шип руди б'є: "+z.getHealth()); ok(z.getDeltaMovement().y>.2,"шип підкидає"); z.discard();
    Quests.data(p).remove("cd"); k.use(p,"VEIN"); ok(Folk.cooling(p,k.VEIN)==0,"без ворогів навичка не витрачається");
  }
  static void domovyk(ServerPlayer p){
    var k=Domovyk.KIN; for(int i=0;i<60;i++) ticks(p); Quests.data(p).remove("cd"); var z=dummy(p,4); k.use(p,"PANTRY"); for(int i=0;i<60;i++) ticks(p); ok(z.getHealth()==68,"вісім речей по 2 серця: "+z.getHealth()); z.discard();
    var box=net.minecraft.core.NonNullList.withSize(27,ItemStack.EMPTY); box.set(3,new ItemStack(Items.DIAMOND,5)); var t=new CompoundTag(); net.minecraft.world.ContainerHelper.saveAllItems(t,box,p.registryAccess()); Quests.data(p).put("pantry",t); k.live(p,5); ok(p.getInventory().countItem(Items.DIAMOND)==5&&!Quests.data(p).contains("pantry"),"старі речі з комори повернуто"); k.live(p,5); ok(p.getInventory().countItem(Items.DIAMOND)==5,"повернуто один раз");
    p.getInventory().clearContent();
  }

  static void after(ServerPlayer p,Folk k){
    var l=p.serverLevel(); double hp=p.getMaxHealth();
    if(k==Avtomat.KIN){ ok(hp==32,"корпус: "+hp); Quests.data(p).remove("cd"); p.setHealth(1); p.invulnerableTime=0; p.hurt(p.damageSources().magic(),50); ok(p.isAlive()&&p.getHealth()==16,"перезібрався: "+p.getHealth()); var i=net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION,net.minecraft.world.item.alchemy.Potions.HEALING); ok(!k.uses(p,5,i),"зілля лікування не для нього"); p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON,200)); k.live(p,5); ok(!p.hasEffect(net.minecraft.world.effect.MobEffects.POISON),"отрута не діє"); released(p,"отрута"); p.removeAllEffects(); }
    if(k==Hremlin.KIN){ ok(hp==10,"малий: "+hp); ok(Math.abs(p.getScale()-.6)<.01,"зріст: "+p.getScale()); p.invulnerableTime=0; p.setHealth(10); p.hurt(p.damageSources().explosion(null,null),9); ok(p.getHealth()==10,"вибух не шкодить"); var z=dummy(p,2); float a=punch(p,z,8),b=0; for(int i=0;i<7;i++) b=punch(p,z,8); ok(z.getEffect(Rasy.LOOSE).getAmplifier()==4,"броня розкручена на 5"); ok(b>a*1.15,"по розкрученій сильніше: "+a+" "+b); z.discard(); var g=(LivingEntity)RasyTest.mob(l,EntityType.IRON_GOLEM,p,2,0); float c=punch(p,g,8); ok(c>15,"механізмам удвічі: "+c); g.discard(); }
    if(k==Domovyk.KIN){ ok(hp==20,"удома здоров'я повне: "+hp); Quests.data(p).remove("cd"); var z=dummy(p,3); ((Mob)z).setTarget(p); k.use(p,"PATH"); ok(z.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS)&&z.getTarget()==null,"ворог загубив утікача"); z.setTarget(p); ok(z.getTarget()==null,"засліплений не бачить"); z.discard(); ok(Folk.cooling(p,Domovyk.KIN.PATH)==2400,"стежка раз на 2 хвилини"); Quests.data(p).remove("cd"); p.moveTo(X+300.5,120,Z+.5); k.use(p,"PATH"); ok(p.blockPosition().closerThan(p.getRespawnPosition(),8),"стежка додому"); domovyk(p); }
    if(k==Koval.KIN){ ok(p.getArmorValue()==6,"пластини: "+p.getArmorValue()); var i=new ItemStack(Items.IRON_SWORD); int was=i.getMaxDamage(); k.made(p,5,i); ok(Koval.own(i)&&i.getMaxDamage()>was*1.7,"своя робота міцніша: "+i.getMaxDamage());
      koval(p); }
    if(k==Parovyk.KIN){ ok(hp==20,"здоров'я: "+hp); Quests.data(p).putLong("fuel",0); p.getFoodData().setFoodLevel(5); use(p,Items.COAL); ok(Quests.data(p).getLong("fuel")==240&&p.getFoodData().getFoodLevel()==9,"вугілля гріє й годує: "+Quests.data(p).getLong("fuel")+" "+p.getFoodData().getFoodLevel()); Quests.data(p).remove("on"); p.removeAllEffects(); p.invulnerableTime=0; p.hurt(p.damageSources().hotFloor(),1); released(p,"жар"); }
  }
}
