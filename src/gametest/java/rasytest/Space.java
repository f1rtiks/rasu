package rasytest;
import static rasytest.FolkTest.*;
import static rasytest.RasyTest.*;
import static rasytest.MavkaTest.go;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import ua.rasy.*;
import ua.rasy.folk.*;
import ua.rasy.folk.space.*;

/** Ходи рас космосу: кожну загадку гравець розв'язує з того, що видно, а не з підказки в коді. */
final class Space {
  static final Set<String> SEEN=new HashSet<>();
  static void look(ServerPlayer p,Vec3 v){ p.setYRot((float)Math.toDegrees(Math.atan2(-v.x,v.z))); p.setXRot((float)-Math.toDegrees(Math.asin(v.normalize().y))); }
  static boolean on(ServerPlayer p,Stage s){ return Craft.on(p,s); }
  static Object st(Stage s,String n,Object... a){ for(var m:s.getClass().getDeclaredMethods()) if(m.getName().equals(n)&&m.getParameterCount()==a.length) try{ m.setAccessible(true); return m.invoke(s,a); }catch(Exception e){ throw new RuntimeException(e); } throw new RuntimeException(n); }
  static void at(ServerPlayer p,Vec3 v,boolean g){ p.setPos(v); p.setOnGround(g); }
  static BlockPos hall(Run r,int style){ return Planet.hall(r,style); }

  static boolean masters(ServerPlayer p,Run r,Stage s,CompoundTag c){
    ok(p.level().dimension()==Trials.VOID,"бій на планеті"); sec(p,1); if(!(r.entity("foe") instanceof Mob m)){ return true; } int id=((Integer)st2(s,"id",r)); boolean first=SEEN.add(r.kin.id+id); told(p); double g=p.getAttributeValue(Attributes.GRAVITY); if(id==0) ok(g<.06,"на Марсі легше: "+g);
    if(first){ c.putInt("rest",1); boolean[] seen=new boolean[8]; for(int i=0;i<900&&on(p,s)&&c.getInt("k")<4;i++){ ticks(p); p.setHealth(p.getMaxHealth()); if(c.contains("move")) seen[c.getInt("move")]=true; if(i%40==0) at(p,hall(r,planet(s,r)).getBottomCenter().add(4,0,2),true); } ok(c.getInt("k")>=4,"майстер "+id+" робить прийоми "+c); }
    clear(p,o->o!=m); var foe=r.entity("foe"); if(foe instanceof Mob f&&on(p,s)) slay(p,f); return true; }
  static int planet(Stage s,Run r){ return (int)field(st2(s,"face",r),"planet"); }
  static Object st2(Stage s,String n,Run r){ for(Class<?> k=s.getClass();k!=null;k=k.getSuperclass()) for(var m:k.getDeclaredMethods()) if(m.getName().equals(n)&&m.getParameterCount()==1) try{ m.setAccessible(true); return m.invoke(s,r); }catch(Exception e){ throw new RuntimeException(e); } throw new RuntimeException(n); }

  static boolean turn(ServerPlayer p,Run r,Stage s,String n){
    if(r.kin.index<16) return false; CompoundTag c=r.s(); ServerLevel l=p.serverLevel(); if(s instanceof Masters) return masters(p,r,s,c);
    if(r.kin==Porozhniak.KIN&&s instanceof Marks){ sec(p,1); hold(p,Items.AIR); p.setExperienceLevels(0); p.setHealth(9); for(int i=0;i<3;i++) click(p,BlockPos.of(Marks.all(r).get(i).getLong("p"))); ok(Marks.all(r).stream().allMatch(m->m.getInt("lit")==0),"розломи даром не закрити"); hold(p,Items.IRON_INGOT); p.setHealth(p.getMaxHealth()); p.setExperienceLevels(7); float hp=p.getHealth(); for(int i=0;i<3;i++) click(p,BlockPos.of(Marks.all(r).get(i).getLong("p"))); ok(!on(p,s)&&p.experienceLevel==2,"три жертви: "+hp+" → "+p.getHealth()+" "+p.experienceLevel); return true; }
    switch(n){
      case "Gazing"->{ sec(p,1); for(int i:new int[]{3,0,4,1,2}){ if(!on(p,s)) break; look(p,(Vec3)st(s,"star",c.getDouble("yaw"),i)); int had=Integer.bitCount(c.getInt("lit")); for(int k=0;k<20;k++) ticks(p); ok(c.getInt("held")>10,"зоря "+i+" гріється: "+c); told(p); for(int k=0;k<24;k++) ticks(p); ok(!on(p,s)||Integer.bitCount(c.getInt("lit"))==had+1,"зорю запалено"); } return true; }
      case "Hulk"->{ sec(p,1); ok(p.getAttributeValue(Attributes.GRAVITY)<.04,"на Місяці легко"); at(p,p.position().add(0,-40,0),false); ticks(p); ok(p.getY()>95,"край світу повертає"); BlockPos ship=hall(r,0);
        for(int i=0;i<5&&on(p,s);i++){ click(p,BlockPos.of(c.getLong("p"+i))); ok(c.getInt("held")==i,"у руках "+i); told(p); if(i==0){ click(p,BlockPos.of(c.getLong("p1"))); ok(c.getInt("held")==0,"по одній"); } click(p,ship); } for(int i=0;i<75&&on(p,s);i++) ticks(p); ok(!on(p,s),"корабель злетів"); return true; }
      case "Scope"->{ sec(p,1); ok(((BlockPos)call(s,"goal",r)).closerThan(p.blockPosition(),14),"телескоп поруч"); click(p,(BlockPos)call(s,"goal",r)); ok(c.getBoolean("seen"),"видно малюнок"); told(p); int four=c.getInt("four"),want=c.getInt("want"),pick=-1; Set<Integer> all=new HashSet<>(); for(int i=0;i<4;i++){ all.add(four>>4*i&15); if((four>>4*i&15)==want) pick=i; } ok(all.size()==4&&pick>=0,"чотири різні: "+all+" "+want);
        boolean fail=!c.contains("tried"); if(fail){ c.putBoolean("tried",true); pick=(pick+1)%4; } int had=c.getInt("n"); look(p,(Vec3)st(s,"spot",c.getDouble("yaw"),pick)); for(int k=0;k<44&&on(p,s)&&c.getInt("four")==four;k++) ticks(p); ok(!on(p,s)||c.getInt("n")==had+(fail?0:1),"вибір "+fail+c); if(fail) ok(!r.mine(40).isEmpty(),"засідка"); return true; }
      case "Pulsar"->{ sec(p,1); int seq=c.getInt("seq"),len=3+c.getInt("n"),had=c.getInt("n"); boolean fail=!c.contains("tried"); if(fail){ c.putBoolean("tried",true); for(int i=0;i<8;i++) ticks(p); click(p,(BlockPos)st(s,"key",r,1-(seq&1))); ok(c.getInt("i")==0&&c.getInt("n")==0,"не так: нове послання"); return true; }
        for(int i=0;i<len&&on(p,s);i++){ for(int k=0;k<8;k++) ticks(p); click(p,(BlockPos)st(s,"key",r,seq>>i&1)); } ok(!on(p,s)||c.getInt("n")==had+1,"послання: "+c); return true; }
      case "Ledges"->{ sec(p,1); ok(c.contains("yes"),"у небі"); if(!c.contains("tried")){ c.putBoolean("tried",true); at(p,BlockPos.of(c.getLong("no")).getBottomCenter(),true); ticks(p); ok(l.getBlockState(BlockPos.of(c.getLong("no")).below()).isAir(),"несправжній зник"); double y=BlockPos.of(c.getLong("on")).getY(); at(p,p.position().add(0,-9,0),false); ticks(p); ok(p.getY()==y&&c.getInt("n")==0,"промінь повернув"); hold(p,Items.TORCH); told(p); hold(p,Items.AIR); return true; }
        var yes=BlockPos.of(c.getLong("yes")); double y0=BlockPos.of(c.getLong("on")).getY()-yes.getY(); ok(y0>=6&&y0<=8,"сходинка "+y0); at(p,yes.getBottomCenter(),true); ticks(p); return true; }
      case "Shadows"->{ sec(p,1); int odd=c.getInt("odd"); var h=hall(r,0); click(p,(BlockPos)st(s,"stone",h,(odd+1)%8)); ok(on(p,s),"не той камінь"); for(int i=0;i<22;i++) ticks(p); click(p,((BlockPos)st(s,"stone",h,odd)).above(2)); ok(!on(p,s),"той самий"); return true; }
      case "Mirrors"->{ sec(p,1); mirrors(p,r,s,c); return true; }
      case "Tag"->{ sec(p,1); if(!(r.entity("e0") instanceof Mob)&&c.getInt("got")==0) return true; for(int i=0;i<3&&on(p,s);i++) if((c.getInt("got")>>i&1)==0&&r.entity("e"+i) instanceof Mob m){ hold(p,Items.AIR); boolean fail=!c.contains("tried"); c.putBoolean("tried",true); Vec3 f=Vec3.directionFromRotation(0,m.getYRot()); at(p,m.position().add(f.scale(fail?2:-2)),true); if(!fail||i>0) call(s,"cast",r,"JUMP"); m.invulnerableTime=0; m.hurt(p.damageSources().playerAttack(p),1); ok(((c.getInt("got")>>i&1)!=0)==!fail,"удар у спину: "+fail); } return true; }
      case "Maze"->{ maze(p,r,s,c); return true; }
      case "Whispers"->{ p.hasChangedDimension(); p.invulnerableTime=0; sec(p,1); int w=c.getInt("w"),liar=-1; for(int q=0;q<3;q++) if((boolean)st(s,"fits",w,q)){ ok(liar<0,"брехун один"); liar=q; } ok(liar==r.m.getInt("liar"),"логіка вказує на брехуна"); var h=hall(r,Planet.RIFTS); if(!c.contains("tried")){ c.putBoolean("tried",true); click(p,(BlockPos)st(s,"mask",h,(liar+1)%3)); ok(on(p,s)&&p.getHealth()<p.getMaxHealth(),"помилка болить"); for(int i=0;i<12;i++) ticks(p); return true; } click(p,(BlockPos)st(s,"mask",h,liar)); ok(!on(p,s),"брехуна знайдено"); return true; }
      case "Heat"->{ if(!c.contains("at")){ var b=p.blockPosition().offset(24,2,0); for(var q:BlockPos.betweenClosed(b.offset(-7,-2,-7),b.offset(7,14,7))) l.setBlock(q,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),2); for(var q:BlockPos.betweenClosed(b.offset(-3,0,-3),b.offset(3,2,3))) l.setBlock(q,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),2); for(int i=0;i<20&&!c.contains("at");i++) st(s,"seek",r); return true; }
        var b=BlockPos.of(c.getLong("at")); ok(l.getBlockState(b).is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK),"магма в стіні"); at(p,b.getCenter().add(2,0,0),true); told(p); int had=c.getInt("n"); for(int i=0;i<30;i++) ticks(p); var home=p.position(); click(p,b); ok(!on(p,s)||c.getInt("n")==had+1,"знайдено"); go(p,X+.5,Z+.5); return true; }
      case "River"->{ river(p,r,s,c); return true; }
      case "Furnace"->{ sec(p,1); var h=hall(r,Planet.FORGE); if(!on(p,s)) return true; double was=c.getDouble("heat"); clear(p,o->true); int[] b=(int[])st(s,"band",r); double mid=(b[0]+b[1])/2.0; for(int i=0;i<3&&on(p,s)&&Math.abs(c.getDouble("heat")-mid)>6;i++){ for(int k=0;k<8;k++) ticks(p); click(p,(BlockPos)st(s,"pump",h,c.getDouble("heat")<mid?0:1)); } if(c.getInt("clock")==239) told(p); return true; }
      case "Seal"->{ sec(p,1); var h=hall(r,Planet.MYCELIUM); boolean fail=!c.contains("tried"); c.putBoolean("tried",true); int ask=(Integer)st(s,"ask",r); told(p); for(int i=0;i<13;i++) ticks(p); for(int i=0;i<6;i++) if(((c.getInt("where")>>3*i&7)==ask)!=fail){ int had=c.getInt("n"); click(p,(BlockPos)st(s,"rune",h,i)); ok(!on(p,s)||c.getInt("n")==(fail?0:had+1),"руна: "+fail+c); break; } return true; }
    }
    return false; }

  /** Повертає дзеркала перебором: чи взагалі є розв'язок. */
  static void mirrors(ServerPlayer p,Run r,Stage s,CompoundTag c){
    int[] g=c.getIntArray("g"); var at=new ArrayList<Integer>(); for(int i=0;i<g.length;i++) if(g[i]==1||g[i]==2) at.add(i); ok(c.getInt("n")<3,"спершу темно: "+c.getInt("n")); int best=-1;
    for(int m=0;m<1<<at.size();m++){ int[] q=g.clone(); for(int k=0;k<at.size();k++) if((m>>k&1)!=0) q[at.get(k)]=3-q[at.get(k)]; if((Integer)st(s,"lit",st(s,"trace",q,c.getInt("row")),q)==5&&(best<0||Integer.bitCount(m)<Integer.bitCount(best))) best=m; }
    ok(best>=0,"розв'язок є"); var h=hall(r,0); for(int k=0;k<at.size();k++) if((best>>k&1)!=0){ for(int i=0;i<5;i++) ticks(p); click(p,(BlockPos)st(s,"cell",h,at.get(k))); } ok(c.getInt("n")==5,"усі кристали світяться: "+c.getInt("n")); told(p); sec(p,1); ok(!on(p,s),"пройдено"); }

  static void maze(ServerPlayer p,Run r,Stage s,CompoundTag c){
    BlockPos h=(BlockPos)st(s,"hall",r); at(p,h.getBottomCenter().add(0,0,3),true); if(!c.contains("tried")){ c.putBoolean("tried",true); at(p,h.getBottomCenter().add(0,-8,12),false); ticks(p); ok(p.getY()==100&&p.getZ()<h.getZ()+9,"провалля повертає: "+p.position()); }
    for(int i=0;i<9&&on(p,s);i++){ int room=(Integer)st(s,"room",r); for(int k=0;k<16&&!c.getBoolean("clear");k++) sec(p,1); ok(c.getBoolean("clear"),"стіна прозора"); told(p); int z=(room+1)*9,safe=c.getIntArray("safe")[room+1];
      at(p,h.getBottomCenter().add(safe,0,z-2),true); p.setYRot(0); p.setXRot(18); Quests.data(p).remove("cd"); kin(p).use(p,"JUMP"); ok(p.getZ()>h.getZ()+z+1,"крізь стіну: "+p.position()+" "+z); ok(!p.serverLevel().getBlockState(BlockPos.containing(p.getX(),h.getY()-1,p.getZ())).isAir(),"під ногами місток"); at(p,new Vec3(p.getX(),h.getY(),p.getZ()),true); ticks(p); ok(!on(p,s)||c.getInt("best")==room+1,"кімната "+(room+1)+c.getInt("best")); } }

  static void river(ServerPlayer p,Run r,Stage s,CompoundTag c){
    BlockPos h=(BlockPos)st(s,"hall",r); ok(p.serverLevel().getBlockState(h.offset(0,-1,50)).getFluidState().is(net.minecraft.tags.FluidTags.LAVA)||p.serverLevel().getBlockState(h.offset(0,-1,50)).is(net.minecraft.world.level.block.Blocks.SMOOTH_BASALT),"лава");
    if(!c.contains("tried")){ c.putBoolean("tried",true); var a=((BlockPos)st(s,"stone",r,1)); at(p,Vec3.atLowerCornerOf(a).add(1,1,1),true); for(int i=0;i<45;i++) ticks(p); ok(!p.serverLevel().getBlockState(a).is(net.minecraft.world.level.block.Blocks.SMOOTH_BASALT),"камінь потонув"); at(p,h.getBottomCenter().add(0,-2,40),false); ticks(p); ok(p.getZ()<h.getZ()+3&&p.getY()==100,"повернуло на берег"); sec(p,1); told(p); }
    int count=(Integer)st(s,"stones"); BlockPos was=null; for(int i=0;i<count&&on(p,s);i++){ var a=(BlockPos)st(s,"stone",r,i); if(was!=null) ok(Math.hypot(Math.max(0,Math.abs(a.getX()-was.getX())-2),2)<=3.7,"стрибок до каменя "+i+": "+(a.getX()-was.getX())); was=a; at(p,Vec3.atLowerCornerOf(a).add(1,1,1),true); for(int k=0;k<14&&on(p,s);k++) ticks(p); if(i%10==0&&on(p,s)) sec(p,1); }
    if(on(p,s)){ at(p,h.getBottomCenter().add(0,0,301),true); ticks(p); } ok(!on(p,s),"перейдено"); }

  static void skill(ServerPlayer p,Folk k,Skill s){ if(k==Porozhniak.KIN&&s.name.equals("JUMP")){ p.setXRot(-20); } if(k==Selenit.KIN) p.serverLevel().setDayTime(24000*3+18000); }
  static void after(ServerPlayer p,Folk k){
    var l=p.serverLevel();
    if(k==Zorianyn.KIN) ok(p.getMaxHealth()==20+8+14,"витривалість і ядро: "+p.getMaxHealth());
    if(k==Selenit.KIN){ p.setHealth(10); p.invulnerableTime=0; Quests.data(p).put("on",new CompoundTag()); p.setAbsorptionAmount(0); Quests.data(p).putInt("shield",1); k.live(p,5); ok(p.getAbsorptionAmount()==12,"місячний щит: "+p.getAbsorptionAmount()); Quests.data(p).remove("cd"); var z=Craft.dummy(p,3); z.setTarget(p); p.causeFallDamage(.5f,1,p.damageSources().fall()); ok(z.getTarget()==p,"крок не здіймає пилу"); p.causeFallDamage(1.4f,1,p.damageSources().fall()); ok(z.getTarget()==null&&z.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS),"місячний пил засліпив"); ok(Folk.cooling(p,Selenit.KIN.DUST)==160,"пил раз на 8 секунд"); z.discard(); }
    if(k==Porozhniak.KIN){ var c=Quests.data(p); c.put("on",new CompoundTag()); at(p,p.position(),true); k.live(p,5); var home=p.position(); at(p,new Vec3(p.getX(),-80,p.getZ()),false); p.invulnerableTime=0; p.hurt(p.damageSources().fellOutOfWorld(),4); ok(p.getY()>=home.y,"якір повернув: "+p.position()); var e=mob(l,EntityType.ENDERMAN,p,2,0); ((Mob)e).setTarget(p); ok(((Mob)e).getTarget()==null,"ендермени свої"); e.discard(); }
    if(k==Magmar.KIN){ Quests.data(p).put("on",new CompoundTag()); p.setHealth(10); p.invulnerableTime=0; p.hurt(p.damageSources().lava(),6); ok(p.getHealth()==10,"лава не шкодить: "+p.getHealth()); }
  }
}
