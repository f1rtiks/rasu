package rasytest.client;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import ua.rasy.*;
/** Знімки лінії до мети: gradle runClient -Pguide. Смуга землі зі сходами, стіною, водою й провалом, а тоді справжня купівля клавішею. */
@EventBusSubscriber(modid="rasytest",value=Dist.CLIENT)
public class GuideShots {
  static int t=0,wait=0,at=0,gy=RasyNet.Quest.FLAT,gx,gz,X,Y,Z; static boolean made,real; static final List<UiShots.Do> LIST=new ArrayList<>(); static final Minecraft mc=Minecraft.getInstance();
  static void add(int w,UiShots.Act a){ LIST.add(new UiShots.Do(w,a)); }
  static void shot(String n){ add(3,()->{ Shots.shot("guide/"+n); System.out.println("[GUIDE] "+n+" "+state()); }); }
  static Object f(Object o,Class<?> c,String n) throws Exception { while(true) try { var q=c.getDeclaredField(n); q.setAccessible(true); return q.get(o); } catch(NoSuchFieldException e){ c=c.getSuperclass(); if(c==null) throw e; } }
  static double num(Object o,String n) throws Exception { return (double)f(o,o.getClass(),n); }
  /** Скільки шляху вже знайдено, чи він закінчений і чи триває пошук. */
  static String pathInfo(Object w,Class<?> c) throws Exception { var end=w.getClass().getDeclaredMethod("end"); end.setAccessible(true); return " end "+end.invoke(w)+" closed "+f(w,w.getClass(),"closed")+" search "+(f(null,c,"search")!=null); }
  static String state() throws Exception { var c=Class.forName("ua.rasy.client.GuideLine"); Object l=f(null,c,"now"); return "at "+mc.player.position()+(l==null?" no line":String.format(Locale.ROOT," s %.2f head %.2f gap %.2f",num(l,"s"),num(l,"head"),num(l,"head")-num(l,"s"))+pathInfo(f(l,l.getClass(),"path"),c))+(f(null,c,"old")==null?"":" melting"); }
  static void goal(int x,int z){ gx=x; gz=z; real=false; }
  static void look(int v){ add(4,()->HudShots.cfg("LINE_VARIANT").set(v)); }
  static void tp(double x,double y,double z,float yaw,float pitch,int w){ add(w,()->Shots.srv(p->{ p.teleportTo(p.serverLevel(),X+x,Y+y,Z+z,yaw,pitch); })); }
  static void key(int k,boolean d,int w){ add(w,()->HudShots.key(k,d)); }
  static void put(net.minecraft.server.level.ServerLevel l,int x,int y,int z,net.minecraft.world.level.block.Block b){ l.setBlock(new BlockPos(X+x,Y+y,Z+z),b.defaultBlockState(),2); }
  static void build(net.minecraft.server.level.ServerPlayer p){ var l=p.serverLevel(); X=0; Y=120; Z=0; p.setNoGravity(true); p.teleportTo(l,.5,124,.5,0,0);
    for(int x=-14;x<=14;x++) for(int z=-6;z<=74;z++){ int h=z<8?0:z<14?(z-8)/2:z<20?3:z<24?3-(z-20):0;       // сходи вгору й крутий спуск
      if(z>=18&&z<22) h=3; for(int y=-3;y<=9;y++) put(l,x,y,z,y<h-1?Blocks.DIRT:y==h-1?Blocks.GRASS_BLOCK:Blocks.AIR);
      if(z>=30&&z<33&&x>-14) for(int y=0;y<4;y++) if(x<9) put(l,x,y,z,Blocks.STONE_BRICKS);                  // стіна з проходом праворуч
      if(z>=42&&z<48){ put(l,x,-1,z,Blocks.WATER); put(l,x,-2,z,Blocks.DIRT); }
      if(z>=54&&z<58&&(x<-3||x>-1)) for(int y=-3;y<0;y++) put(l,x,y,z,Blocks.AIR); }                          // провал із містком
    p.setNoGravity(false); p.teleportTo(l,.5,120,.5,0,18); }
  static {
    add(20,()->{ if(!(mc.screen instanceof ua.rasy.client.RaceScreen)) at--; }); add(60,()->mc.screen.keyPressed(257,0,0));
    add(80,()->{ mc.setScreen(null); io.redspace.ironsspellbooks.player.ClientMagicData.casting=""; Shots.srv(p->{ p.serverLevel().setDayTime(23600); p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(),"gamerule doDaylightCycle false"); p.setGameMode(GameType.CREATIVE); p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(),"effect give @p minecraft:night_vision infinite 0 true"); if(!walkMode()) build(p); }); });
    add(80,()->goal(0,70)); if("2".equals(System.getProperty("rasy.guide.only"))) second(); else if(System.getProperty("rasy.guide.only","").startsWith("A")) tenth(); else if(flyMode()) ninth(); else if(walkMode()) fifth(); else if("6".equals(System.getProperty("rasy.guide.only"))) sixth(); else if("8".equals(System.getProperty("rasy.guide.only"))) eighth(); else if("7".equals(System.getProperty("rasy.guide.only"))) seventh(); else if("4".equals(System.getProperty("rasy.guide.only"))) fourth(); else if("3".equals(System.getProperty("rasy.guide.only"))) third(); else first(); add(9,()->{ System.out.println("[GUIDE] DONE"); mc.stop(); });
  }
  static boolean flyMode(){ return System.getProperty("rasy.guide.only","").startsWith("9"); } static boolean walkMode(){ return flyMode()||System.getProperty("rasy.guide.only","").startsWith("A")||System.getProperty("rasy.guide.only","").startsWith("5"); } static boolean flight,landed; static BlockPos peak; static volatile boolean ready; static double gapMin=1e9,offMax,low=1e9; static int noLine,under,rockets; static boolean walk; static int ticks,lost,sharp,back,cut; static double walked,best=1e9,lx,lz,seenTo,slow; static double aside; static int wide,seen,soft; static final Random RND=new Random(5);
  /** Автопілот справжнім світом: біжить за лінією, інколи збиваючись убік, і рахує перебудови та злами. -Pguide=5, інший біом: -Pguide=5minecraft:forest. */
  static void fifth(){ String b=System.getProperty("rasy.guide.only").substring(1); String biome=b.isEmpty()?"minecraft:forest":b;
    add(100,()->Shots.srv(p->{ var l=p.serverLevel(); mc.execute(()->goal(Integer.MIN_VALUE,0)); var at=l.findClosestBiome3d(h->h.is(net.minecraft.resources.ResourceLocation.parse(biome)),new BlockPos(0,70,0),6400,32,64); System.out.println("[GUIDE] biome "+biome+" "+at); var q=at==null?p.blockPosition():at.getFirst(); l.getChunk(q); int y=l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,q.getX(),q.getZ()); p.setGameMode(GameType.CREATIVE); p.teleportTo(l,q.getX()+.5,y+1,q.getZ()+.5,0,20); }));
    add(260,()->HudShots.key(32,biome.contains("ocean"))); add(160,()->goal((int)mc.player.getX()+700,(int)mc.player.getZ()-1200)); add(biome.contains("ocean")?900:1800,()->{ if(biome.contains("ocean")) Shots.srv(p->p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.WATER_MOVEMENT_EFFICIENCY).setBaseValue(1)); walk=true; if(System.getProperty("rasy.guide.only").endsWith("ocean")){ UiShots.quest(1,"TR",125); sway=.3; film=0; } lx=mc.player.getX(); lz=mc.player.getZ(); }); 
    add(5,()->{ walk=false; film=-1; HudShots.key(87,false); HudShots.key(32,false); System.out.printf(Locale.ROOT,"[GUIDE] walk %s: %.0f блоків, без лінії %d тактів, перебудов %d, зламів 40-60: %d, >60: %d, назад >120: %d, найбільше вбік від мети %.0f градусів, понад 35 градусів %d з %d відліків, до мети лишилось %.0f, найдовший такт %.1f мс%n",biome,walked,lost,swaps,soft,sharp,back,aside,wide,seen,Math.hypot(gx-mc.player.getX(),gz-mc.player.getZ()),slow); }); shot("walk_end"); }
  static double sway=.7; static int film=-1;
  /** Кадри для відео: підкова зі стін на шляху, гравець петляє. -Pguide=6. */
  static void sixth(){
    add(120,()->Shots.srv(p->{ var l=p.serverLevel(); p.setNoGravity(true); p.teleportTo(l,.5,150,.5,0,18); for(int x=-45;x<=45;x++) for(int z=-6;z<=150;z++) for(int y=-3;y<=12;y++){ boolean wall=y>=0&&y<9&&(z>=44&&z<=62&&Math.abs(x)==13||z==62&&Math.abs(x)<=13); put(l,x,y,z,wall?Blocks.STONE_BRICKS:y<-1?Blocks.DIRT:y==-1?Blocks.GRASS_BLOCK:Blocks.AIR); } p.teleportTo(l,.5,140,.5,0,18); p.setNoGravity(false); p.teleportTo(l,.5,Y,.5,0,18); }));
    add(100,()->{ goal(0,140); }); add(380,()->{ UiShots.quest(1,"TR",125); sway=1.15; film=0; walk=true; lx=mc.player.getX(); lz=mc.player.getZ(); });
    add(9,()->{ walk=false; film=-1; HudShots.key(87,false); System.out.println("[GUIDE] film: перебудов "+swaps+", зламів "+sharp+", назад "+back+" "+mc.player.position()); });
  }
  /** Купівля клавішею H вісім разів: довге й коротке утримання, утримання з розривом в один такт; рахує, скільки спрацювало. -Pguide=8. */
  static void eighth(){
    add(20,()->{ real=true; look0(); Shots.srv(p->{ var l=p.serverLevel(); l.setDayTime(18000); p.setGameMode(GameType.SURVIVAL); p.setExperienceLevels(100); p.setInvulnerable(true); p.teleportTo(l,X+.5,Y,Z+.5,0,18); System.out.println("[GUIDE] start "+Quests.start(p)); var z=EntityType.ZOMBIE.create(l); z.moveTo(X+.5,Y,Z+27.5); z.setNoAi(true); z.setPersistenceRequired(); l.addFreshEntity(z); }); });
    add(150,()->UiShots.quest(1,"TR",125)); int[] hold={20,20,13,13,20,20,30,8};
    for(int i=0;i<8;i++){ int n=i; add(2,()->{ if(n==0) film=0; Shots.srv(p->{ Quests.data(p).remove("guide"); Quests.second(p); }); }); key(72,false,7+3*n%11);
      if(n==4||n==5){ key(72,true,7); key(72,false,1); key(72,true,hold[n]-8); } else key(72,true,hold[n]); key(72,false,24);
      add(2,()->Shots.srv(p->System.out.println("[GUIDE] купівля "+n+" утримання "+hold[n]+" тактів"+(n==4||n==5?" з розривом":"")+": "+(Quests.data(p).getCompound("guide").isEmpty()?"НІ":"так")+" рівнів "+p.experienceLevel))); }
    add(5,()->film=-1);
    // сервер довго шукає місце: кнопка повна, по ній біжить відблиск
    add(8,()->Shots.srv(p->{ Quests.data(p).remove("guide"); Quests.second(p); })); add(5,()->{ var c=Class.forName("ua.rasy.client.GuideLine"); var w=c.getDeclaredField("waiting"); w.setAccessible(true); w.set(null,60); var q=c.getDeclaredField("asked"); q.setAccessible(true); var o=Class.forName("ua.rasy.client.QuestOverlay").getDeclaredMethod("quest"); o.setAccessible(true); q.set(null,((RasyNet.Quest)o.invoke(null)).offer()); }); shot("wait_0"); add(6,()->{}); shot("wait_1"); add(70,()->{}); shot("wait_end");
  }
  /** Політ на елітрах уздовж лінії й приземлення: -Pguide=9, інший біом -Pguide=9minecraft:windswept_hills. */
  static void ninth(){ String b=System.getProperty("rasy.guide.only").substring(1); String biome=b.isEmpty()?"minecraft:windswept_hills":b;
    add(100,()->Shots.srv(p->{ var l=p.serverLevel(); mc.execute(()->goal(Integer.MIN_VALUE,0)); var at=l.findClosestBiome3d(h->h.is(net.minecraft.resources.ResourceLocation.parse(biome)),new BlockPos(0,70,0),6400,32,64); var o=at.getFirst(); peak=o; var q=o.offset(-170,0,-290); for(int i=-3;i<=26;i++) for(int j=-5;j<=5;j++) l.getChunk((int)(q.getX()+170*i/20.0)/16+j,(int)(q.getZ()+290*i/20.0)/16); int y=l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,q.getX(),q.getZ()); System.out.println("[GUIDE] fly "+biome+" "+q+" "+y); p.setGameMode(GameType.SURVIVAL); p.setInvulnerable(true); p.setItemSlot(EquipmentSlot.CHEST,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ELYTRA)); p.teleportTo(l,q.getX()+.5,y+1,q.getZ()+.5,0,10); ready=true; }));
    add(200,()->{ if(!ready){ at--; } }); add(60,()->goal(peak.getX(),peak.getZ())); add(20,()->Shots.srv(p->{ p.serverLevel().setDayTime(13200); p.teleportTo(p.serverLevel(),p.getX(),p.getY()+35,p.getZ(),20,0); }));
    add(700,()->{ Shots.srv(p->{ p.startFallFlying(); p.server.tickRateManager().setTickRate(10); }); mc.player.startFallFlying(); UiShots.quest(1,"TR",125); film=0; flight=true; });
    add(5,()->{ flight=false; film=-1; Shots.srv(p->p.server.tickRateManager().setTickRate(20)); HudShots.key(87,false); System.out.printf(Locale.ROOT,"[GUIDE] політ: без лінії %d тактів, перебудов %d, найменше попереду %.1f, найбільше від лінії %.1f, лінія в землі %d, найнижче над землею %.1f, до мети %.0f, %s%n",noLine,swaps,gapMin,offMax,under,low,Math.hypot(gx-mc.player.getX(),gz-mc.player.getZ()),state()); }); }
  /** Творчий політ біля мети: кружляння, розвороти, злети й спуски, як у записі гравця; міряє, чи лінія пряма й чи починається під гравцем. -Pguide=A, інший біом -Pguide=Aminecraft:meadow. */
  static void tenth(){ String b=System.getProperty("rasy.guide.only").substring(1); String biome=b.isEmpty()?"minecraft:windswept_hills":b;
    add(100,()->Shots.srv(p->{ var l=p.serverLevel(); mc.execute(()->goal(Integer.MIN_VALUE,0)); var o=l.findClosestBiome3d(h->h.is(net.minecraft.resources.ResourceLocation.parse(biome)),new BlockPos(0,70,0),6400,32,64).getFirst(); peak=o; for(int i=-6;i<=6;i++) for(int j=-6;j<=6;j++) l.getChunk(o.getX()/16+i,o.getZ()/16+j); l.setDayTime(6000); p.setGameMode(GameType.CREATIVE); p.getAbilities().flying=true; p.onUpdateAbilities(); p.teleportTo(l,o.getX()+50,150,o.getZ(),0,20); ready=true; }));
    add(200,()->{ if(!ready) at--; }); add(5,()->{ goal(peak.getX(),peak.getZ()); UiShots.quest(1,"TR",125); swaps=0; ticks=0; }); add(360,()->{ film=0; orbit=true; Shots.srv(p->p.server.tickRateManager().setTickRate(5)); });
    add(5,()->{ orbit=false; film=-1; Shots.srv(p->p.server.tickRateManager().setTickRate(20)); System.out.printf(Locale.ROOT,"[GUIDE] кружляння: тактів %d, без лінії %d, перебудов %d, вбік від прямої найбільше %.2f, вигин угору середній %.2f найбільший %.2f, початок від гравця убік середнє %.1f найбільше %.1f, кут до мети середній %.0f найбільший %.0f, у землі %d, найнижче %.1f%n",ticks,noLine,swaps,offMax,bendSum/Math.max(1,bends),bend,startSum/Math.max(1,bends),start,angleSum/Math.max(1,bends),angle,under,low); }); }
  static boolean orbit; static int bends; static double bend,bendSum,start,startSum,angle,angleSum;
  static void circle() throws Exception { var p=mc.player; ticks++; double t=ticks/20.0,a=1.5*Math.sin(t*.45)+.5*Math.sin(t*1.3),r=45+16*Math.sin(t*.8); double x=gx+r*Math.cos(a),z=gz+r*Math.sin(a); double y=mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,gx,gz)+24+18*Math.sin(t*1.1)+6*Math.sin(t*2.3);
    y=Math.max(y,mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,(int)x,(int)z)+2.5); p.getAbilities().flying=true; if(ticks==1) p.setPos(x,y,z); p.setDeltaMovement(x-p.getX(),y-p.getY(),z-p.getZ()); p.noPhysics=true; p.setPos(x,y,z); p.setDeltaMovement(0,0,0); float yaw=(float)Math.toDegrees(Math.atan2(gz-z,gx-x))-90+(float)(12*Math.sin(t*1.7)); p.setYRot(yaw); p.setXRot(22);
    if(ticks%2==0){ mc.getToasts().clear(); Shots.shot("guide/film_"+String.format("%03d",film++)); }
    Object n=f(null,Class.forName("ua.rasy.client.GuideLine"),"now"); if(n==null){ noLine++; return; } if(ticks<40) return; Object w=f(n,n.getClass(),"path"); double s=num(n,"s")+3,h=num(n,"head"); if(h-s<6) return;
    double ax=m(w,"x",s),ay=m(n,"y",s),az=m(w,"z",s),bx=m(w,"x",h)-ax,by=m(n,"y",h)-ay,bz=m(w,"z",h)-az,len=Math.hypot(bx,bz),side=0,up=0; for(double u=s;u<h;u+=2){ double cx=m(w,"x",u)-ax,cz=m(w,"z",u)-az,k=(cx*bx+cz*bz)/len/len; side=Math.max(side,Math.abs(cx*bz-cz*bx)/len); up=Math.max(up,Math.abs(m(n,"y",u)-ay-by*k)); double g=m(n,"y",u)-mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,(int)Math.floor(m(w,"x",u)),(int)Math.floor(m(w,"z",u))); low=Math.min(low,g); if(g<0){ under++; if(under%8==1) System.out.printf(Locale.ROOT,"[GUIDE] під %.1f на %.0f з %.0f, такт %d гравець %.0f%n",g,u-s,h-s,ticks,y); } }
    double st=Math.hypot(m(w,"x",s-3)-p.getX(),m(w,"z",s-3)-p.getZ()),d=Math.toDegrees(Math.atan2(bz,bx)-Math.atan2(gz-z,gx-x)); d=Math.abs(((d+540)%360+360)%360-180); bends++; offMax=Math.max(offMax,side); bend=Math.max(bend,up); bendSum+=up; start=Math.max(start,st); startSum+=st; angle=Math.max(angle,d); angleSum+=d; }
  /** Чи рівна лінія: скільки разів змінює підйом на спуск і на скільки відходить убік від прямої. */
  static Object shape; static void shape(Object w) throws Exception { if(w==shape) return; Object o=shape; shape=w; if(o==null) return; var e=o.getClass().getDeclaredMethod("end"); e.setAccessible(true); double n=(double)e.invoke(o),ax=m(o,"x",0),az=m(o,"z",0),bx=m(o,"x",n)-ax,bz=m(o,"z",n)-az,len=Math.max(1,Math.hypot(bx,bz)),side=0,top=-1e9,bot=1e9; int waves=0,sign=0;
    for(double u=0;u+4<n;u+=4){ side=Math.max(side,Math.abs((m(o,"x",u)-ax)*bz-(m(o,"z",u)-az)*bx)/len); double dy=(m(o,"y",u+4)-m(o,"y",u))/4; top=Math.max(top,m(o,"y",u)); bot=Math.min(bot,m(o,"y",u)); int g=dy>.05?1:dy<-.05?-1:0; if(g!=0){ if(sign!=0&&g!=sign) waves++; sign=g; } }
    System.out.printf(Locale.ROOT,"[GUIDE] shape air %s length %.0f aside %.2f waves %d y %.0f..%.0f%n",f(o,o.getClass(),"air"),n,side,waves,bot,top); }
  static void fly() throws Exception { var p=mc.player; ticks++; Object n=f(null,Class.forName("ua.rasy.client.GuideLine"),"now"); double left=Math.hypot(gx-p.getX(),gz-p.getZ());
    if(ticks%2==0){ mc.getToasts().clear(); Shots.shot("guide/film_"+String.format("%03d",film++)); }
    if(n==null){ noLine++; if(ticks%20==0) System.out.println("[GUIDE] no line at "+p.position()+" left "+left); }
    if(n!=null&&p.isFallFlying()){ Object w=f(n,n.getClass(),"path"); double s=num(n,"s"),h=num(n,"head"),t=Math.min(h,s+Math.max(8,p.getDeltaMovement().length()*16)); double x=m(w,"x",t),y=m(n,"y",t),z=m(w,"z",t); double d=Math.hypot(Math.hypot(p.getX()-m(w,"x",s),p.getZ()-m(w,"z",s)),p.getY()-m(w,"y",s)); if(ticks>30){ gapMin=Math.min(gapMin,left<70?1e9:h-s); offMax=Math.max(offMax,Math.hypot(p.getX()-m(w,"x",s),p.getZ()-m(w,"z",s))); }
      shape(w); if((boolean)f(w,w.getClass(),"air")) for(double u=s;u<h;u+=4){ var q=BlockPos.containing(m(w,"x",u),m(w,"y",u),m(w,"z",u)); if(mc.level.isLoaded(q.atY(63))){ double g=m(n,"y",u)-mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,q.getX(),q.getZ()); low=Math.min(low,g); if(g<0) under++; } }
      double yaw=Math.toDegrees(Math.atan2(z-p.getZ(),x-p.getX()))-90, pitch=-Math.toDegrees(Math.atan2(y+Math.min(4,left/20)-p.getY(),Math.hypot(x-p.getX(),z-p.getZ())));
      p.setYRot(p.getYRot()+(float)Math.max(-5,Math.min(5,((yaw-p.getYRot()+540)%360+360)%360-180))); p.setXRot(p.getXRot()+(float)Math.max(-4,Math.min(4,pitch-p.getXRot())));
      if((left>120||left>25&&y>p.getY()-2)&&p.getDeltaMovement().length()<1.0&&ticks%20==0){ rockets++; Shots.srv(q->q.serverLevel().addFreshEntity(new net.minecraft.world.entity.projectile.FireworkRocketEntity(q.serverLevel(),new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.FIREWORK_ROCKET),q))); } }
    else if(n!=null){ shape(f(n,n.getClass(),"path")); if(!landed){ landed=true; System.out.println("[GUIDE] приземлився, до мети "+(int)left+" "+state()); } if(ticks%60==0) System.out.println("[GUIDE] земля "+(int)left+" "+state()+" air "+f(f(n,n.getClass(),"path"),f(n,n.getClass(),"path").getClass(),"air")); Object w=f(n,n.getClass(),"path"); double s=num(n,"s"),h=num(n,"head"),t=Math.min(h,s+3); p.setYRot((float)Math.toDegrees(Math.atan2(m(w,"z",t)-p.getZ(),m(w,"x",t)-p.getX()))-90); p.setXRot(20); HudShots.key(87,true); HudShots.key(32,p.horizontalCollision||p.isInWater()); } }
  /** Озеро на прямій до мети, берег поруч: лінія має вести водою навпростець. -Pguide=7. */
  static void seventh(){
    add(120,()->Shots.srv(p->{ var l=p.serverLevel(); p.setNoGravity(true); p.teleportTo(l,.5,150,.5,0,18); for(int x=-55;x<=45;x++) for(int z=-6;z<=150;z++){ boolean lake=Math.hypot((x+18)/40.0,(z-58)/44.0)<1; for(int y=-4;y<=12;y++) put(l,x,y,z,y<-3?Blocks.SANDSTONE:y<=-1?(lake?Blocks.WATER:y==-1?Blocks.GRASS_BLOCK:Blocks.DIRT):Blocks.AIR); } p.teleportTo(l,.5,140,.5,0,18); p.setNoGravity(false); p.teleportTo(l,.5,Y,.5,0,18); }));
    add(100,()->{ goal(0,140); }); add(500,()->{ UiShots.quest(1,"TR",125); sway=.4; film=0; walk=true; lx=mc.player.getX(); lz=mc.player.getZ(); });
    add(9,()->{ walk=false; film=-1; HudShots.key(87,false); System.out.println("[GUIDE] water: перебудов "+swaps+", зламів "+sharp+", назад "+back+" "+mc.player.position()); });
  }
  static double ang(Object w,double u) throws Exception { return Math.atan2(m(w,"z",u+2)-m(w,"z",u),m(w,"x",u+2)-m(w,"x",u)); }
  static double m(Object w,String n,double u) throws Exception { var q=w.getClass().getDeclaredMethod(n,double.class); q.setAccessible(true); return (double)q.invoke(w,u); }
  static Object path; static double checked;
  static void pilot() throws Exception { var p=mc.player; ticks++; walked+=Math.min(3,Math.hypot(p.getX()-lx,p.getZ()-lz)); lx=p.getX(); lz=p.getZ(); Object n=f(null,Class.forName("ua.rasy.client.GuideLine"),"now"); double yaw=Math.atan2(gz-p.getZ(),gx-p.getX());
    if(n==null) lost++; else { Object w=f(n,n.getClass(),"path"); double s=num(n,"s"),h=num(n,"head"); double x=m(w,"x",Math.min(h,s+(p.isInWater()?6:3))),z=m(w,"z",Math.min(h,s+(p.isInWater()?6:3))); yaw=Math.atan2(z-p.getZ(),x-p.getX());
      if(w!=path){ path=w; checked=1; } while(checked+5<h){ double d=Math.toDegrees(ang(w,checked+3)-ang(w,checked)); d=Math.abs(((d+540)%360+360)%360-180); double o=Math.abs(((Math.toDegrees(ang(w,checked)-Math.atan2(gz-m(w,"z",checked),gx-m(w,"x",checked)))+540)%360+360)%360-180); aside=Math.max(aside,o); if(o>35) wide++; seen++; if(d>40){ if(d<=60) soft++; else if(d>120) back++; else sharp++; checked+=4; Shots.shot("guide/break_"+ticks); System.out.printf(Locale.ROOT,"[GUIDE] злам %.0f у %.0f %.0f%n",d,m(w,"x",checked),m(w,"z",checked)); } checked+=.5; } }
    double off=Math.sin(ticks/(film<0?37.0:22.0))*sway; p.setYRot((float)Math.toDegrees(yaw+off)-90); p.setXRot(20); HudShots.key(87,true); p.setSprinting(!p.isInWater()); HudShots.key(32,p.horizontalCollision||p.isInWater()); if(film>=0){ mc.getToasts().clear(); if(ticks%2==0) Shots.shot("guide/film_"+String.format("%03d",film++)); } else if(ticks%220==0) Shots.shot("guide/walk_"+ticks/220); }
  static Object line; static int swaps;
  /** Скільки разів лінію замінено відтоді, як питали востаннє. */
  static void swaps(String n){ add(2,()->{ System.out.println("[GUIDE] "+n+" перебудов: "+swaps+" "+state()); Shots.shot("guide/"+n); swaps=0; }); }
  static void walk(int k,int w){ key(k,true,w); key(k,false,2); }
  /** Коли лінія перебудовується: -Pguide=4. Відхід на 3..14 блоків, далі 15, стіна між гравцем і лінією, стрибки, біг осторонь. */
  static void fourth(){
    tp(.5,0,.5,0,18,60); swaps("away_0"); for(double x:new double[]{-2.5,-6.5,-10.5,-13.5}){ tp(x,0,2.5,-20,18,50); swaps("away"+(int)-x); }
    add(60,()->Shots.srv(p->{ var l=p.serverLevel(); for(int x=-40;x<-14;x++) for(int z=-6;z<=74;z++) for(int y=-3;y<=9;y++) put(l,x,y,z,y<0?Blocks.GRASS_BLOCK:Blocks.AIR); }));
    tp(.5,0,.5,0,18,60); swaps("reset"); tp(-18.5,0,1.5,-40,18,60); swaps("away19");
    tp(.5,0,.5,0,18,80); swaps("back"); add(2,()->Shots.srv(p->{ for(int z=-6;z<8;z++) for(int y=0;y<5;y++) put(p.serverLevel(),-4,y,z,Blocks.STONE); for(int x=-14;x<-4;x++) for(int y=0;y<5;y++) put(p.serverLevel(),x,y,7,Blocks.STONE); })); tp(-7.5,0,1.5,-40,18,20); swaps("wall_1s"); add(50,()->{}); swaps("wall_3s");
    add(2,()->Shots.srv(p->{ for(int z=-6;z<8;z++) for(int y=0;y<5;y++) put(p.serverLevel(),-4,y,z,Blocks.AIR); for(int x=-14;x<-4;x++) for(int y=0;y<5;y++) put(p.serverLevel(),x,y,7,Blocks.AIR); }));
    tp(.5,0,.5,0,18,80); swaps("reset2"); add(2,()->Shots.srv(p->p.teleportTo(p.serverLevel(),X-5.5,Y,Z+.5,0,18))); key(341,true,1); key(32,true,1); key(87,true,1); for(int i=0;i<9;i++) add(10,()->System.out.println("[GUIDE] run "+state())); swaps("run_side"); key(87,false,2); key(32,false,2); key(341,false,2);
  }
  /** Великі перепади: урвище вниз, стіна вгору, мета під землею: -Pguide=3. */
  static void third(){
    add(60,()->Shots.srv(p->{ var l=p.serverLevel(); p.setNoGravity(true); p.teleportTo(l,.5,150,.5,0,18); for(int x=-60;x<=60;x++) for(int z=-4;z<=60;z++) for(int y=-3;y<=24;y++){ int h=z<10?18:z<30?0:z<34?12:12; put(l,x,y,z,y<h-1?Blocks.STONE:y==h-1?Blocks.GRASS_BLOCK:Blocks.AIR); } p.setNoGravity(false); p.teleportTo(l,.5,Y+18,.5,0,18); }));
    tp(.5,18,-2.5,0,18,100); shot("cliff_top"); tp(.5,18,7.5,0,45,50); shot("cliff_edge"); for(int i=0;i<6;i++){ add(20,()->{}); shot("cliff_still_"+i); }
    tp(.5,0,15.5,0,5,60); shot("wall_up"); tp(.5,0,24.5,0,-10,60); shot("wall_near"); for(int i=0;i<4;i++){ add(20,()->{}); shot("wall_still_"+i); }
    add(5,()->{ goal(0,50); gy=Y-23; }); tp(.5,12,37.5,0,20,60); shot("under_far"); tp(.5,12,45.5,0,15,60); shot("under"); add(4,()->gy=Y+40); shot("over");
    for(int v=1;v<=3;v++){ int k=v; add(12,()->UiShots.quest(k,"TR",100)); shot("dist_"+v); add(12,()->{ gy=RasyNet.Quest.FLAT; gx=300; UiShots.quest(k,"L",100); }); shot("dist_L"+v); add(2,()->{ gx=0; gy=Y+40; }); }
  }
  /** Довгий біг і найдовші підказки: -Pguide=2. */
  static void second(){
    tp(10.5,0,.5,0,18,50); key(341,true,1); key(32,true,1); key(87,true,20); for(int i=0;i<12;i++){ shot("far_"+i); add(4,()->{}); } key(87,false,2); key(32,false,2); key(341,false,2);
    for(int v=1;v<=3;v++) for(int b=0;b<2;b++){ int k=v,c=b; add(8,()->{ UiShots.quest(k,c==0?"TR":"L",100); show(c); }); shot("long_"+v+c); }
    add(4,()->{ UiShots.quest(1,"TR",100); show=null; }); add(20,()->KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.getKey(73,0))); shot("uk_skills"); add(20,()->HudShots.click(300,86)); shot("uk_quest"); add(20,()->HudShots.click(500,86)); shot("uk_cast"); add(20,()->HudShots.click(500,86)); shot("uk_line");
  }
  static RasyNet.Quest show;
  /** Найдовша підказка про дім боса під найдовшою підказкою квесту. */
  static void show(int c){ String h="",m=""; for(var k:LONG){ String x=net.minecraft.client.resources.language.I18n.get(k); if(k.startsWith("rasy.home.")){ if(x.length()>m.length()) m=x; } else if(x.length()>h.length()) h=x; }
    System.out.println("[GUIDE] long "+h+" | "+m); var st=new RasyNet.Step(Component.literal("Переможи боса"),0,1,false); show=new RasyNet.Quest(Component.literal("Лінія"),List.of(st,st,st),Component.empty(),-1,false,0,0,RasyNet.Quest.FLAT,Component.literal(h+" Архіворожбит: "+m+"."),new RasyNet.Offer(Component.translatable(c==0?"rasy.guide.other":"rasy.guide.buy"),5,false)); }
  static final String[] LONG={"rasy.hint.guest","rasy.home.fire_boss"};
  static void first(){
    for(int v=1;v<=3;v++){ look(v); tp(.5,0,.5,0,18,60); shot("flat_"+v); tp(.5,0,5.5,0,25,60); shot("steps_"+v); }
    look(1); tp(3.5,3,17.5,20,35,60); shot("down"); tp(.5,0,25.5,-30,15,60); shot("wall"); tp(10.5,0,38.5,20,20,60); shot("water"); tp(-1.5,0,50.5,0,22,60); shot("bridge");
    // біг уздовж лінії: кінець відступає плавно
    tp(.5,0,.5,0,18,50); key(87,true,6); for(int i=0;i<9;i++) shot("run_"+i); key(87,false,2);
    // відійшов убік: стара тане, нова росте
    tp(.5,0,.5,0,18,50); tp(-7.5,0,2.5,-20,18,7); shot("stray_0"); shot("stray_1"); add(10,()->{}); shot("stray_2"); add(30,()->{}); shot("stray_3");
    // блок на дорозі
    tp(.5,0,.5,0,18,40); add(40,()->Shots.srv(p->{ for(int x=-3;x<=3;x++) for(int y=0;y<3;y++) put(p.serverLevel(),x,y,4,Blocks.OAK_PLANKS); })); shot("blocked"); 
    // вкладка меню без квесту
    add(10,()->{ goal(0,0); gx=Integer.MIN_VALUE; }); tp(.5,0,-4.5,90,18,40); shot("off"); add(10,()->KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.getKey(73,0))); add(50,()->HudShots.click(720,86)); shot("tab_1"); add(20,()->HudShots.click(100,126+42+10)); shot("tab_2"); add(10,()->HudShots.click(570,258+50)); add(20,()->HudShots.click(100,126+84+10)); shot("tab_3"); add(10,()->mc.setScreen(null));
    // справжня купівля клавішею H
    add(20,()->{ real=true; look0(); Shots.srv(p->{ var l=p.serverLevel(); for(int x=-3;x<=3;x++) for(int y=0;y<3;y++) put(l,x,y,4,Blocks.AIR); l.setDayTime(18000); p.setGameMode(GameType.SURVIVAL); p.setExperienceLevels(2); p.setInvulnerable(true); p.teleportTo(l,X+.5,Y,Z+.5,0,18); System.out.println("[GUIDE] start "+Quests.start(p)); var z=EntityType.ZOMBIE.create(l); z.moveTo(X+.5,Y,Z+27.5); z.setNoAi(true); z.setPersistenceRequired(); l.addFreshEntity(z); }); });
    add(170,()->{}); shot("buy_poor"); add(30,()->Shots.srv(p->p.setExperienceLevels(10)));
    for(int v=1;v<=3;v++){ int k=v; add(12,()->UiShots.quest(k,"TR",100)); shot("buy_"+v); }
    add(4,()->UiShots.quest(1,"TR",100)); key(72,true,10); shot("buy_hold"); add(20,()->{}); key(72,false,40); shot("bought"); add(5,()->Shots.srv(p->System.out.println("[GUIDE] levels "+p.experienceLevel)));
    for(int v=2;v<=3;v++){ int k=v; add(12,()->UiShots.quest(k,"TR",100)); shot("bought_"+v); }
  }
  static void look0() throws Exception { HudShots.cfg("LINE_VARIANT").set(1); HudShots.cfg("LINE_SIZE").set(100); }
  @SubscribeEvent static void tick(ClientTickEvent.Post e) throws Exception {
    if(!Boolean.getBoolean("rasy.guide")) return;
    if(!made){ if(mc.screen instanceof TitleScreen && ++t>20){ made=true; t=0; var s=new LevelSettings("guide"+System.currentTimeMillis(),GameType.SURVIVAL,false,Difficulty.EASY,true,new GameRules(),WorldDataConfiguration.DEFAULT); s.gameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false,null);
        mc.createWorldOpenFlows().createFreshLevel(s.levelName(),s,new WorldOptions(42,false,false),r->r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(walkMode()?WorldPresets.NORMAL:WorldPresets.FLAT).value().createWorldDimensions(),mc.screen); } return; }
    if(mc.player==null) return;
    if(!real&&at>4) ua.rasy.client.QuestOverlay.show(show!=null?show:gx==Integer.MIN_VALUE?RasyNet.Quest.NONE:new RasyNet.Quest(Component.literal("Лінія"),List.of(new RasyNet.Step(Component.literal("Дійди до мети"),0,1,false)),Component.empty(),-1,true,gx,gz,gy,Component.literal(film>=0?"Дійди до мети за лінією.":""),RasyNet.Offer.NONE));
    if(at>4){ Object o=f(null,Class.forName("ua.rasy.client.GuideLine"),"now"); if(o!=null&&o!=line){ if(line!=null) swaps++; line=o; } }
    if(orbit) circle(); else if(flight) fly(); else if(walk) pilot(); else if(film>=0&&"8".equals(System.getProperty("rasy.guide.only"))) Shots.shot("guide/buy_"+String.format("%03d",film++));
    if(++t<wait||at>=LIST.size()) return; t=0; var d=LIST.get(at++); wait=d.after(); d.a().run();
  }
}
