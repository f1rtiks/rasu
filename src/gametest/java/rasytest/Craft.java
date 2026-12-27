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
      case "Mill"->{ click(p,goal); for(int i=0;i<7;i++) l.getServer().overworld().getLevelData(); c.putLong("last",0); return true; }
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

  static void after(ServerPlayer p,Folk k){
    var l=p.serverLevel(); double hp=p.getMaxHealth();
    if(k==Avtomat.KIN){ ok(hp==32,"корпус: "+hp); Quests.data(p).remove("cd"); p.setHealth(1); p.invulnerableTime=0; p.hurt(p.damageSources().magic(),50); ok(p.isAlive()&&p.getHealth()==16,"перезібрався: "+p.getHealth()); var i=net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION,net.minecraft.world.item.alchemy.Potions.HEALING); ok(!k.uses(p,5,i),"зілля лікування не для нього"); p.removeAllEffects(); }
    if(k==Hremlin.KIN){ ok(hp==10,"малий: "+hp); ok(Math.abs(p.getScale()-.6)<.01,"зріст: "+p.getScale()); p.invulnerableTime=0; p.setHealth(10); p.hurt(p.damageSources().explosion(null,null),9); ok(p.getHealth()==10,"вибух не шкодить"); }
    if(k==Domovyk.KIN){ ok(hp==20,"удома здоров'я повне: "+hp); Quests.data(p).remove("cd"); p.moveTo(X+300.5,120,Z+.5); k.use(p,"PATH"); ok(p.blockPosition().closerThan(p.getRespawnPosition(),8),"стежка додому"); }
    if(k==Koval.KIN){ ok(p.getArmorValue()==6,"пластини: "+p.getArmorValue()); var i=new ItemStack(Items.IRON_SWORD); int was=i.getMaxDamage(); k.made(p,5,i); ok(Koval.own(i)&&i.getMaxDamage()>was*1.7,"своя робота міцніша: "+i.getMaxDamage());
      var at=p.blockPosition().east(2); for(int x=0;x<5;x++) l.setBlockAndUpdate(at.offset(x,0,0),Blocks.IRON_ORE.defaultBlockState()); p.setShiftKeyDown(false); hold(p,Items.IRON_PICKAXE); p.gameMode.destroyBlock(at); ok(l.getBlockState(at.offset(4,0,0)).isAir(),"жила знята цілою"); }
    if(k==Parovyk.KIN){ ok(hp==20,"здоров'я: "+hp); Quests.data(p).putLong("fuel",0); p.getFoodData().setFoodLevel(5); use(p,Items.COAL); ok(Quests.data(p).getLong("fuel")==240&&p.getFoodData().getFoodLevel()==9,"вугілля гріє й годує: "+Quests.data(p).getLong("fuel")+" "+p.getFoodData().getFoodLevel()); }
  }
}
