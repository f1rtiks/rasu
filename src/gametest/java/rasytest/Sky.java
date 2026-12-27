package rasytest;
import static rasytest.FolkTest.*;
import static rasytest.RasyTest.*;
import java.util.*;
import java.util.function.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import ua.rasy.*;
import ua.rasy.folk.*;
import ua.rasy.folk.sky.*;

/** Ходи рас неба: корабель тут справді летить, керований поглядом і W/S, як у гравця. */
final class Sky {
  static Vec3 vec(CompoundTag c,String k){ return new Vec3(c.getDouble(k+"x"),c.getDouble(k+"y"),c.getDouble(k+"z")); }
  static void put(CompoundTag c,String k,Vec3 v){ c.putDouble(k+"x",v.x); c.putDouble(k+"y",v.y); c.putDouble(k+"z",v.z); }
  static boolean on(ServerPlayer p,Stage s){ return Craft.on(p,s); }

  /** Веде корабель до точки. */
  static void pilot(ServerPlayer p,Run r,Stage s,Supplier<Vec3> to,double near,int max){
    for(int i=0;i<max&&on(p,s);i++){ Vec3 at=Sail.pos(r),d=to.get().subtract(at); if(d.length()<near) break; if(i%15==0) Craft.load(p.serverLevel(),at.x+Sail.speed(r).x*18,at.z+Sail.speed(r).z*18);
      Vec3 w=d.normalize(); p.setYRot((float)Math.toDegrees(Math.atan2(-w.x,w.z))); p.setXRot((float)-Math.toDegrees(Math.asin(w.y))); double v=Sail.speed(r).length(); p.zza=d.length()<near+6&&v>.35?-1:1; ticks(p); if(i%20==19&&on(p,s)) sec(p,1); }
    p.zza=0; }
  /** Сідає просто вниз: коротко вперед, коротко гальма. */
  static void land(ServerPlayer p,Run r,Stage s){ p.setXRot(90); for(int i=0;i<1500&&on(p,s)&&!Sail.landed(r);i++){ p.zza=Sail.speed(r).y>-.25&&Math.hypot(Sail.speed(r).x,Sail.speed(r).z)<.2?1:-1; ticks(p); if(i%20==19&&on(p,s)) sec(p,1); } p.zza=0; for(int i=0;i<3&&on(p,s);i++) ticks(p); }

  static boolean sail(ServerPlayer p,Run r,Sail s,String n){
    CompoundTag c=r.s(); ServerLevel l=p.serverLevel(); if(!c.contains("yaw")) return true; for(int i=0;i<3;i++) ticks(p); ok(p.getVehicle()==r.entity("seat")&&p.getVehicle()!=null,"гравець на кораблі"); told(p);
    switch(n){
      case "Puff"->{ var yard=((BlockPos)stat2(s,"yard",r)).getBottomCenter(); if(c.getInt("n")==0){ pilot(p,r,s,()->vec(c,"c").add(0,-4,0),5,900); ok(c.getInt("n")==1,"хмарку спіймано "+Sail.pos(r)+" "+vec(c,"c")); told(p); }
        for(int k=0;k<4&&on(p,s);k++){ pilot(p,r,s,()->yard.add(0,8,0),1.6,900); for(int i=0;i<40&&on(p,s);i++){ p.zza=-1; ticks(p); } land(p,r,s); } }
      case "Course"->{ sec(p,1); for(int i=0;i<40&&on(p,s);i++){ int now=c.getInt("n"); if(c.getIntArray("h").length<=now){ var a=(Vec3)call(s,"ring",r,now); Craft.load(l,a.x,a.z); sec(p,1); } pilot(p,r,s,()->((Vec3)call(s,"ring",r,Math.min(9,now))).add(0,-2,0),2,300); for(int k=0;k<12&&on(p,s)&&c.getInt("n")==now;k++){ p.zza=1; ticks(p); } } if(on(p,s)) throw new GameTestAssertException("кілець "+c); }
      case "Charts"->{ int was=c.getInt("n"); pilot(p,r,s,()->vec(c,"c").add(0,-2,0),4,900); ok(!on(p,s)||c.getInt("n")==was+1,"клапоть "+was+" "+Sail.pos(r)+vec(c,"c")); }
      case "Seek"->{ var to=((BlockPos)call(s,"goal",r)).getBottomCenter(); Craft.load(l,to.x,to.z); pilot(p,r,s,()->to.add(3,7,0),2,900); for(int i=0;i<4&&!r.m.getBoolean("built");i++){ Craft.load(l,to.x,to.z); sec(p,1); } ok(r.m.getBoolean("built"),"острів виріс "+Sail.pos(r)+to); for(int i=0;i<30;i++){ p.zza=-1; ticks(p); } land(p,r,s); }
      case "Fleet"->{ if(!c.contains("tried")){ c.putBoolean("tried",true); land(p,r,s); for(int i=0;i<170&&on(p,s);i++) ticks(p); ok(c.getInt("hull")<6&&on(p,s),"по нерухомому влучають: "+c.getInt("hull")); c.putInt("hull",6); }
        sec(p,1); for(int i=0;i<3&&on(p,s);i++) if((c.getInt("downed")>>i&1)==0&&r.entity("f"+i) instanceof Mob m) slay(p,m); told(p); ok(c.getInt("downed")==7,"усі збиті"); land(p,r,s); for(int i=0;i<5&&on(p,s);i++) ticks(p); }
      case "Storm"->{ Vec3 up=Sail.pos(r).add(0,40,0); pilot(p,r,s,()->up,3,400); boolean[] any={false}; Vec3 far=Sail.pos(r).add(400,0,0); for(int i=0;i<200&&on(p,s);i++){ if(i%15==0) Craft.load(l,Sail.pos(r).x+18,Sail.pos(r).z); p.setXRot(0); p.setYRot(-90+((i/14)%2==0?40:-40)); p.zza=1; ticks(p); any[0]|=!c.getList("aims",10).isEmpty(); } ok(any[0],"блискавки цілять"); ok(c.getInt("hull")>=4,"зиґзаґ рятує: "+c.getInt("hull"));
        put(c,"o",Sail.pos(r).add(-2390,0,0)); Vec3 on=Sail.pos(r).add(60,0,0); for(int i=0;i<4;i++) Craft.load(l,Sail.pos(r).x+i*16,Sail.pos(r).z); pilot(p,r,s,()->on,2,200); }
      case "Broadside"->{ sec(p,1); if(!(r.entity("foe") instanceof net.minecraft.world.entity.boss.wither.WitherBoss w)) throw new GameTestAssertException("немає візера"); w.setInvulnerableTicks(0); w.setHealth(140); w.setNoAi(true); Vec3 b=Sail.pos(r).add(12,6,0); w.setPos(b.x,b.y,b.z); float h=w.getHealth(); for(int i=0;i<200&&w.getHealth()>=h&&on(p,s);i++){ Vec3 d=w.position().subtract(Sail.pos(r)).normalize(); p.setYRot((float)Math.toDegrees(Math.atan2(-d.x,d.z))); p.setXRot((float)-Math.toDegrees(Math.asin(d.y))); p.zza=1; ticks(p); w.setPos(b.x,b.y,b.z); } p.zza=0; ok(w.getHealth()<=h-30,"таран: "+h+" → "+w.getHealth()); slay(p,w); }
      default->throw new GameTestAssertException("не вмію плисти: "+n);
    }
    p.zza=0; if(!on(p,s)) ok(p.getVehicle()==null,"зійшов з корабля"); else if(act(p)&&!n.equals("Charts")&&!n.equals("Puff")) throw new GameTestAssertException(n+" не доплив: "+Sail.pos(r)+" "+Sail.speed(r)+" "+c);
    return true; }
  static Object stat2(Object s,String n,Run r){ try{ var m=s.getClass().getEnclosingClass().getDeclaredMethod(n,Run.class); m.setAccessible(true); return m.invoke(null,r); }catch(Exception e){ throw new RuntimeException(e); } }
  static void at(ServerPlayer p,Vec3 v,boolean ground){ p.setPos(v); p.setOnGround(ground); }

  static boolean turn(ServerPlayer p,Run r,Stage s,String n){
    CompoundTag c=r.s(); ServerLevel l=p.serverLevel(); if(s instanceof Sail a) return sail(p,r,a,n); String id=r.kin.id;
    if(id.equals("hromovyk")&&s instanceof Marks&&!c.contains("tried")){ c.putBoolean("tried",true); sec(p,1); click(p,BlockPos.of(Marks.all(r).get(3).getLong("p"))); ok(Marks.all(r).stream().allMatch(m->m.getInt("lit")==0),"не за порядком: спочатку"); return true; }
    if(id.equals("hromovyk")&&s instanceof Slay&&r.m.getInt("q")==5){ @SuppressWarnings("unchecked") var all=(List<String>)call(s,"bosses"); for(String b:all) if(on(p,s)&&!c.getList("kills",8).contains(net.minecraft.nbt.StringTag.valueOf(b))){ @SuppressWarnings("unchecked") var t=(EntityType<? extends LivingEntity>)net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(net.minecraft.resources.ResourceLocation.parse(b)); var m=mob(l,t,p,4,0);
      Quests.data(p).putInt("spark",0); m.invulnerableTime=0; m.hurt(p.damageSources().playerAttack(p),1e6f); ok(m.isAlive()&&m.getHealth()<=1.5,b+": меч не добиває, лишилось "+m.getHealth()); m.invulnerableTime=0; m.hurt(new net.minecraft.world.damagesource.DamageSource(p.damageSources().lightningBolt().typeHolder(),p),100); ok(!m.isAlive(),b+": блискавка добиває"); } return true; }
    switch(n){
      case "Feathers"->{ sec(p,1); var b=BlockPos.of(c.getLong("base")); int had=c.getInt("n"); if(had==0&&!c.contains("tried")){ c.putBoolean("tried",true); at(p,b.getBottomCenter().add(0,30,0),false); ticks(p); ok(c.getInt("t")==1,"пір'їна рушила"); at(p,b.getBottomCenter(),true); for(int i=0;i<330;i++) ticks(p); ok(c.getInt("n")==0&&c.getInt("t")==0,"впала повз: "+c.getInt("t")); }
        at(p,b.getBottomCenter().add(0,30,0),false); for(int i=0;i<30&&on(p,s)&&c.getInt("n")==had;i++){ ticks(p); if(on(p,s)&&c.getInt("n")==had){ var v=vec(c,"").add(Hryfon.feather(c.getInt("t"))); at(p,v.subtract(0,p.getEyeHeight()-.5,0),false); } } ok(!on(p,s)||c.getInt("n")==had+1,"пір'їну спіймано"); return true; }
      case "Leaps"->{ sec(p,1); var b=BlockPos.of(c.getLong("base")).getBottomCenter(); var nest=BlockPos.of(c.getLong("nest")).getBottomCenter(); int had=c.getInt("n"); at(p,b.add(0,57,0),false); ticks(p); ok(c.getBoolean("up"),"угорі"); told(p); if(had==1&&!c.contains("tried")){ c.putBoolean("tried",true); at(p,nest.add(4,0,0),true); ticks(p); ok(!c.getBoolean("up")&&c.getInt("n")==1,"повз гніздо"); return true; }
        for(int i=0;i<14;i++){ at(p,nest.add(0,30-2*i,0),false); ticks(p); } at(p,nest,true); ticks(p); ok(!on(p,s)||c.getInt("n")==had+1,"у гнізді"); return true; }
      case "Egg"->{ sec(p,1); double a=c.getDouble("a"); if(!c.contains("nest")){ c.putBoolean("up",true); p.invulnerableTime=0; p.hurt(p.damageSources().magic(),1); ok(c.getInt("cracks")==1,"удар лишив тріщину: "+c.getInt("cracks")); told(p); for(int i=0;i<60;i++) ticks(p); c.putDouble("x",c.getDouble("x")+Math.sin(a)*1500); c.putDouble("z",c.getDouble("z")-Math.cos(a)*1500); p.setOnGround(false); sec(p,1); ok(c.contains("nest"),"гніздо видно: "+c.getInt("far")); return true; }
        at(p,BlockPos.of(c.getLong("nest")).getBottomCenter(),true); sec(p,1); ok(!on(p,s)&&Quests.data(p).getBoolean("chick"),"пташеня на плечі"); return true; }
      case "Tenth"->{ sec(p,1); var z=new Mob[4]; for(int i=0;i<4;i++){ if(!(r.entity("z"+i) instanceof Mob m)){ return true; } z[i]=m; } IntConsumer hit=i->{ ticks(p); z[i].invulnerableTime=0; z[i].hurt(p.damageSources().playerAttack(p),1); };
        if(!c.contains("tried")){ c.putBoolean("tried",true); hit.accept(0); hit.accept(1); ok(c.getInt("c")==2,"два удари: "+c.getInt("c")); hit.accept(3); ok(c.getInt("c")==0,"не той ворог збиває лік"); }
        for(int i=0;i<9;i++) hit.accept(i%3); ok(c.getInt("c")==9,"дев'ять: "+c.getInt("c")); told(p); int had=c.getInt("n"); hit.accept(3); ok(!on(p,s)||c.getInt("n")==had+1&&c.getInt("c")==0,"десятий"); return true; }
      case "Dodge"->{ var h=((BlockPos)call(s,"goal",r)).getBottomCenter(); at(p,h,true); sec(p,2); ok(c.getBoolean("on"),"на пагорбі"); for(int i=0;i<60;i++) ticks(p); ok(!c.getList("bolts",10).isEmpty(),"блискавки цілять"); told(p); c.remove("bolts"); c.putInt("clock",0); sec(p,1); ok(c.getBoolean("gold"),"золоте коло"); told(p); int had=c.getInt("n");
        if(had==0&&!c.contains("tried")){ c.putBoolean("tried",true); at(p,h.add(0,0,14),true); for(int i=0;i<75;i++) ticks(p); ok(!c.getBoolean("gold")&&c.getInt("n")==0,"повз золоте"); return true; }
        for(int i=0;i<75&&on(p,s)&&c.getInt("n")==had;i++){ for(var t:c.getList("bolts",10)) if(((CompoundTag)t).getBoolean("g")) at(p,vec((CompoundTag)t,""),true); ticks(p); } ok(!on(p,s)||c.getInt("n")==had+1,"прийнято блискавку"); return true; }
      case "Hexed"->{ sec(p,1); if(!(r.entity("foe") instanceof Mob m)) return true; for(var e:EquipmentSlot.values()) if(e.isArmor()) p.setItemSlot(e,ItemStack.EMPTY); if(m instanceof net.minecraft.world.entity.boss.wither.WitherBoss w) w.setInvulnerableTicks(0); float hp=m.getHealth(); m.invulnerableTime=0; m.hurt(p.damageSources().playerAttack(p),50); ok(m.getHealth()==hp&&r.m.getInt("hex")==6,"пластини тримають"); for(int i=0;i<6;i++){ for(int k=0;k<13;k++) ticks(p); call(s,"cast",r,"BOLT"); } ok(r.m.getInt("hex")==0,"пластини вибито: "+r.m.getInt("hex")); told(p); slay(p,m); return true; }
      case "Scales"->{ scales(p,r,s,c); return true; }
      case "Tower"->{ boolean heavy=false; for(int i=0;i<30;i++){ sec(p,1); heavy|=r.m.getInt("pull")==1&&p.getGravity()>.12; } ok(heavy,"важко: "+p.getGravity()); told(p); for(int i=1;i<=18&&on(p,s);i++){ at(p,((BlockPos)call(s,"ledge",r,i)).getBottomCenter(),true); ticks(p); if(i==8){ at(p,p.position().add(0,-40,0),false); ticks(p); ok(p.getY()>100&&c.getInt("best")==8,"повернуло на уступ"); } } return true; }
      case "Balance"->{ sec(p,1); var h=((BlockPos)stat2(s,"hall",r)); for(int i=0;i<200&&on(p,s);i++){ at(p,h.getBottomCenter(),true); for(int k=0;k<20&&on(p,s);k++){ ticks(p); var a=c.getList("loads",10); if(k%10==0) for(int q=0;q<a.size();q++){ var o=a.getCompound(q); if(o.getInt("t")>=44&&i!=20){ click(p,BlockPos.containing(h.getX()+.5+o.getDouble("x"),h.getY()-1,h.getZ()+.5+o.getDouble("z"))); break; } } } clear(p,m->true); if(on(p,s)) sec(p,1); } return true; }
      case "Locks"->{ sec(p,1); var b=(BlockPos)call(s,"goal",r); for(int k=0;k<3;k++) for(int i=0;i<4&&on(p,s)&&(c.getInt("lock")>>2*k&3)!=0;i++){ for(int q=0;q<6;q++) ticks(p); if(((BlockPos)call(s,"goal",r)).equals(b)) click(p,b.above(2-k)); } return true; }
    }
    return false; }

  static boolean pack(List<Integer> all,int i,int[] sum){ if(i==all.size()) return true; for(int k=0;k<4;k++) if(sum[k]+all.get(i)<=6){ sum[k]+=all.get(i); if(pack(all,i+1,sum)) return true; sum[k]-=all.get(i); } return false; }
  /** Чесно переносить вантажі по одному: тимчасова полиця — та платформа, де є місце. */
  static void scales(ServerPlayer p,Run r,Stage s,CompoundTag c){
    int[] load=c.getIntArray("load"); var all=new ArrayList<Integer>(); for(int x:load) for(int v=x;v>0;v>>=2) all.add(v&3); all.sort(Comparator.reverseOrder()); ok(pack(all,0,new int[4]),"загадка має розв'язок: "+all); var home=p.position();
    BlockPos zero=(BlockPos)call(s,"spot",r,0); int y0=c.getIntArray("y")[0]; at(p,zero.getBottomCenter().add(0,y0+1,0),true); for(int i=0;i<60;i++) ticks(p); ok(c.getIntArray("y")[0]<y0||y0<=1,"платформа осіла під гравцем: "+y0+" → "+c.getIntArray("y")[0]); at(p,home,true); for(int i=0;i<40;i++) ticks(p);
    IntConsumer tap=i->{ for(int k=0;k<44;k++) ticks(p); click(p,((BlockPos)call(s,"spot",r,i)).above(c.getIntArray("y")[i])); };
    var seen=new HashSet<String>(); var road=new ArrayList<int[]>(); ok(road(load.clone(),seen,road,0),"розв'язується перенесенням"); for(int[] m:road){ if(!on(p,s)) return; tap.accept(m[0]); ok(c.getInt("held")>0,"узято"); told(p); tap.accept(m[1]); ok(c.getInt("held")==0,"покладено"); }
    for(int i=0;i<60&&on(p,s);i++) ticks(p); }
  static int sum(int x){ int n=0; for(;x>0;x>>=2) n+=x&3; return n; } static int len(int x){ int n=0; for(;x>0;x>>=2) n++; return n; }
  /** Пошук у ширину: які верхні вантажі куди перекласти. */
  static boolean road(int[] from,Set<String> seen,List<int[]> out,int d){
    record At(int[] l,At was,int a,int b,int n){} var q=new PriorityQueue<At>(Comparator.comparingInt(a->a.n+4*Arrays.stream(a.l).map(x->Math.abs(sum(x)-6)).sum())); q.add(new At(from,null,0,0,0));
    while(!q.isEmpty()&&seen.size()<400000){ var x=q.poll(); if(Arrays.stream(x.l).allMatch(v->sum(v)==6)){ for(At i=x;i.was!=null;i=i.was) out.add(0,new int[]{i.a,i.b}); return true; }
      for(int a=0;a<4;a++) for(int b=0;b<4;b++) if(a!=b&&x.l[a]>0&&len(x.l[b])<7){ int[] n=x.l.clone(); n[b]=n[b]<<2|n[a]&3; n[a]>>=2; if(seen.add(Arrays.toString(n))) q.add(new At(n,x,a,b,x.n+1)); } } return false; }

  static void skill(ServerPlayer p,Folk k,Skill s){
    if(k==Hryfon.KIN&&s.name.equals("TAIL")) p.startFallFlying();
    if(k==Korsar.KIN&&s.name.equals("HOOK")){ p.setXRot(80); }
    if(k==Korsar.KIN&&s.name.equals("ABOARD")){ var c=new CompoundTag(); c.putString("d",p.level().dimension().location().toString()); c.putDouble("x",p.getX()); c.putDouble("y",p.getY()+3); c.putDouble("z",p.getZ()); Quests.data(p).put("ship",c); }
  }
  static void after(ServerPlayer p,Folk k){
    var l=p.serverLevel();
    if(k==Hryfon.KIN){ hold(p,Items.AIR); p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.NETHERITE_CHESTPLATE)); k.live(p,5); ok(p.getItemBySlot(EquipmentSlot.CHEST).isEmpty(),"важка броня не тримається"); ok(com.cyberday1.neoorigins.api.NeoOriginsAPI.hasPower(p,Rasy.id("hryfon/glide")),"ширяння є"); }
    if(k==Levitan.KIN){ ok(p.getArmorValue()==6,"кам'яна шкіра: "+p.getArmorValue()); }
    if(k==Hromovyk.KIN){ p.setHealth(5); p.invulnerableTime=0; Quests.data(p).remove("ate"); p.hurt(p.damageSources().lightningBolt(),5); ok(p.getHealth()>5,"блискавка лікує: "+p.getHealth()); }
    if(k==Korsar.KIN){ double hp=p.getMaxHealth(); var b=EntityType.BOAT.create(l); b.setPos(p.position()); l.addFreshEntity(b); p.startRiding(b,true); k.body(p,5); ok(p.getMaxHealth()==hp+12,"капітан на борту: "+hp+" → "+p.getMaxHealth()); p.stopRiding(); b.discard(); }
  }
}
