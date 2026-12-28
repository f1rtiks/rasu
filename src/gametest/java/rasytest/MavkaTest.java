package rasytest;
import static rasytest.RasyTest.*;
import com.cyberday1.neoorigins.api.NeoOriginsAPI;
import io.redspace.ironsspellbooks.FakeIss;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.*;
import ua.rasy.*;
import ua.rasy.mavka.*;
import ua.rasy.upyr.Upyr;

/** Мавка: навички, слабкості, п'ять квестів і перехід Упир ↔ Мавка. Іде після перевірок Упиря. */
@GameTestHolder("rasytest") @PrefixGameTestTemplate(false)
public class MavkaTest {
  static final int FX=1000, FZ=1000;
  static void mavka(ServerPlayer p,int t){ NeoOriginsAPI.setOrigin(p,LAYER,Rasy.id("mavka_"+t)); ok(Mavka.KIN.tier(p)==t,"Мавка "+t); p.getData(com.cyberday1.neoorigins.attachment.OriginAttachments.originData()).setHadAllOrigins(true); Quests.second(p); Quests.second(p); }
  static CompoundTag m(ServerPlayer p){ return MavkaQuests.state(p); }
  static void s(ServerPlayer p,int n){ for(int i=0;i<n&&act(p);i++){ p.tickCount+=20; Quests.second(p); } }
  static BlockPos ground(ServerLevel l,int x,int z){ return l.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,new BlockPos(x,0,z)); }
  static void go(ServerPlayer p,double x,double z){ var g=ground(p.serverLevel(),(int)Math.floor(x),(int)Math.floor(z)); p.moveTo(x,g.getY(),z); p.setHealth(p.getMaxHealth()); }
  static void live(ServerPlayer p,int tier){ p.invulnerableTime=0; Mavka.KIN.live(p,tier); Mavka.KIN.body(p,tier); }
  static List<Mob> raiders(ServerPlayer p){ return p.serverLevel().getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(80),e->e.isAlive()&&e.getPersistentData().getBoolean("rasy_raider")); }
  static void evolve(ServerPlayer p,int to){ p.setExperienceLevels(100); ok(Quests.evolve(p)&&Mavka.KIN.tier(p)==to,"Мавка: еволюція "+to); Quests.second(p); }
  static void give(ServerPlayer p,Item i){ p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(i)); }

  @GameTest(template="empty",timeoutTicks=1200,batch="b") public static void mavka(GameTestHelper h){ if(!"mavka".equals(System.getenv().getOrDefault("RASY_ONLY","mavka"))){ h.succeed(); return; }
    ServerLevel l=h.getLevel();
    for(int x=-8;x<=8;x++) for(int z=-8;z<=8;z++) l.setChunkForced((FX>>4)+x,(FZ>>4)+z,true);
    var src=l.getServer().createCommandSourceStack().withSuppressedOutput().withLevel(l);
    h.runAfterDelay(100,()->{
      for(int x=-6;x<6;x++) for(int z=-6;z<6;z++) l.getServer().getCommands().performPrefixedCommand(src,"fillbiome "+(FX+x*16)+" -64 "+(FZ+z*16)+" "+(FX+x*16+15)+" 40 "+(FZ+z*16+15)+" minecraft:forest");
      body(h,l);
    });
  }
  /** Справжня хода: нечисть сама доходить до паростка й топче його, хоч гравець стоїть поруч і б'є її. */
  @GameTest(template="empty",timeoutTicks=900,batch="d") public static void walk(GameTestHelper h){ if(!"mavka".equals(System.getenv().getOrDefault("RASY_ONLY","mavka"))){ h.succeed(); return; }
    ServerLevel l=h.getLevel(); int x0=FX+400; for(int x=-5;x<=5;x++) for(int z=-5;z<=5;z++) l.setChunkForced((x0>>4)+x,(FZ>>4)+z,true);
    ServerPlayer[] who={null}; boolean[] angry={false}; Set<Entity> hit=new HashSet<>(); Set<EntityType<?>> came=new HashSet<>();
    h.runAfterDelay(60,()->{ var p=who[0]=player(h); time(l,18000); go(p,x0+3.5,FZ+.5); mavka(p,1); RasyConfig.SPROUT_SECONDS.set(180); Quests.start(p); m(p).putInt("stage",1); ok(MavkaQuests.plant(p,ground(l,x0,FZ)),"паросток для ходи"); });
    for(int i=1;i<=30;i++) h.runAfterDelay(60+i*20,()->{ var p=who[0]; if(!act(p)) return; p.setHealth(20); Quests.second(p); for(var r:raiders(p)){ if(hit.add(r)) r.hurt(p.damageSources().playerAttack(p),1); if(r.getTarget()!=null) angry[0]=true; if(r.distanceToSqr(BlockPos.of(m(p).getLong("pos")).getCenter())<9) came.add(r.getType()); } });
    h.runAfterDelay(680,()->{ var p=who[0]; int hp=act(p)?m(p).getInt("hp"):0; ok(hp<100&&!came.isEmpty(),"дійшли й топчуть: лишилося "+hp+", прийшли "+came); ok(!angry[0],"після удару не зляться в ході"); ok(p.getHealth()==20,"гравця не чіпали"); Quests.cancel(p); h.succeed(); });
  }
  /** Шматок рівного лісу далеко від інших перевірок. */
  static void body(GameTestHelper h,ServerLevel l){
    var p=player(h); time(l,18000); go(p,FX+.5,FZ+.5); mavka(p,1);
    ok(l.getBiome(p.blockPosition()).is(Mavka.FOREST)&&Mavka.inForest(p),"стоїть у лісі");
    ok(Quests.quest(p)==1,"перший квест");
    for(var id:List.of("root","fire","nether")) ok(NeoOriginsAPI.hasPower(p,Rasy.id("mavka/"+id)),"I: mavka/"+id);
    ok(ability(p,"root")&&!ability(p,"oakskin")&&!ability(p,"ray_of_siphoning"),"Коріння є, чужих чарів немає"); MagicData.getPlayerMagicData(p).casting="";
    // вогонь
    AM=false; p.setHealth(20); p.invulnerableTime=0; p.hurt(p.damageSources().inFire(),4); ok(p.getHealth()==14,"вогонь +50%: "+p.getHealth());
    p.setHealth(20); p.invulnerableTime=0; p.hurt(p.damageSources().generic(),4); ok(p.getHealth()==16,"інша шкода звичайна"); p.clearFire();

    // I: Украдена насінина
    RasyConfig.BLOSSOM.set(100); RasyConfig.SPROUT_SECONDS.set(60); ok(Quests.start(p),"квест I почато"); var fox=(Fox)l.getEntity(m(p).getUUID("fox")); ok(fox!=null&&fox.getMainHandItem().is(Rasy.SEED.get()),"лисиця з насіниною"); ok(hint(p).equals("rasy.hint.seed.fox"),"підказка I "+steps(p));
    MavkaQuests.touch(p,fox,ItemStack.EMPTY); ok(m(p).getInt("stage")==0,"без коріння не віддає");
    fox.hurt(p.damageSources().playerAttack(p),1); ok(!act(p),"ударила лисицю: провал"); Quests.second(p); 
    ok(Quests.start(p),"квест I знову"); fox=(Fox)l.getEntity(m(p).getUUID("fox")); var root=mob(l,FakeIss.ROOT.get(),p,3,0); fox.startRiding(root,true); s(p,1); ok(hint(p).equals("rasy.hint.seed.take"),"коріння тримає");
    var ev=new PlayerInteractEvent.EntityInteract(p,InteractionHand.MAIN_HAND,root); NeoForge.EVENT_BUS.post(ev); ok(ev.isCanceled()&&m(p).getInt("stage")==1&&p.getInventory().contains(q->q.is(Rasy.SEED.get())),"насінину забрано кліком по корінню"); root.discard(); fox.discard();
    p.drop(p.getInventory().getItem(p.getInventory().findSlotMatchingItem(new ItemStack(Rasy.SEED.get()))),false); 
    var at=ground(l,FX+5,FZ); ok(MavkaQuests.plant(p,at)&&l.getBlockState(at).is(Rasy.SPROUT.get()),"паросток посаджено"); s(p,6); ok(!raiders(p).isEmpty(),"зомбі прийшли"); var z=raiders(p).get(0); z.setTarget(p); ok(z.getTarget()==null,"нападник іде не по гравця"); for(var r:raiders(p)){ r.invulnerableTime=0; r.hurt(p.damageSources().playerAttack(p),1); r.setTarget(p); for(int i=0;i<5;i++) r.tick(); ok(r.getTarget()==null,"і після удару не злиться: "+r.getType()); } z.setNoAi(true); z.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5); s(p,1); ok(m(p).getInt("hp")<100,"зомбі топче: "+m(p).getInt("hp")); m(p).putInt("hp",30); s(p,30); ok(!act(p)&&!l.getBlockState(at).is(Rasy.SPROUT.get()),"затоптали: провал, прибрано");
    Quests.second(p); raiders(p).forEach(Entity::discard);
    Quests.start(p); m(p).putInt("stage",1); MavkaQuests.plant(p,at); var kinds=new HashSet<EntityType<?>>(); int foes=0; for(int i=0;i<70&&act(p);i++){ s(p,1); for(var r:raiders(p)){ foes++; kinds.add(r.getType()); r.discard(); } } ok(foes>=12&&kinds.size()>=3,"нападників "+foes+", різновидів "+kinds.size()); ok(!act(p)&&Quests.quest(p)==2&&!l.getBlockState(at).is(BlockTags.SAPLINGS),"квест I пройдено, садити нічого не треба"); ok(l.getBlockState(at).is(Blocks.CHERRY_WOOD)&&l.getBlockState(at.above(10)).is(Blocks.CHERRY_LEAVES),"рідкісне дерево виросло"); RasyConfig.BLOSSOM.set(10); for(var q:BlockPos.betweenClosed(at.offset(-6,0,-6),at.offset(6,11,6))) l.removeBlock(q,false); ok(p.getInventory().contains(q->q.is(Rasy.FOREST_CHRONICLE.get())),"Літопис лісу видано"); l.removeBlock(at,false);

    // II: Зниклі вогники
    ok(Quests.start(p),"квест II почато"); long end=System.currentTimeMillis()+60000; while(m(p).getList("wisps",10).stream().anyMatch(w->!((CompoundTag)w).contains("x"))&&System.currentTimeMillis()<end){ Quests.second(p); try{Thread.sleep(5);}catch(InterruptedException e){} }
    ok(m(p).getList("wisps",10).stream().allMatch(w->((CompoundTag)w).contains("x")),"місця духів знайдено"); ok(hint(p).equals("rasy.hint.wisp.song"),"пісня веде");
    Item[] gifts={Items.HONEY_BOTTLE,Items.BONE_MEAL,Items.FEATHER,Items.APPLE,Items.SNOWBALL,Items.GLOW_BERRIES,Items.RED_MUSHROOM,Items.WHITE_WOOL,Items.WATER_BUCKET,Items.LILY_PAD,Items.EGG};
    for(int i=0;i<3;i++){ var w=m(p).getList("wisps",10).getCompound(i); w.putInt("x",FX+20); w.putInt("z",FZ+10*i); go(p,FX+18.5,FZ+10*i+.5); Quests.second(p); var a=l.getEntity(w.getUUID("id")); ok(a!=null,"дух "+i+" з'явився"); give(p,Items.STICK); a.hurt(p.damageSources().playerAttack(p),100); ok(a.isAlive(),"духа не вбити");
      if(i==0){ MavkaQuests.touch(p,a,p.getMainHandItem()); ok(a.isAlive()&&w.getBoolean("heard"),"спершу загадка"); ok(a.getBbHeight()>1.6&&a.getBbWidth()>.9,"по істоті легко влучити: "+a.getBbWidth()+"x"+a.getBbHeight()); MavkaQuests.touch(p,a,p.getMainHandItem()); ok(a.isAlive()&&w.getInt("miss")==1,"перша помилка: натяк"); MavkaQuests.touch(p,a,p.getMainHandItem()); ok(a.isAlive(),"друга: попередження"); MavkaQuests.touch(p,a,p.getMainHandItem()); ok(a.isRemoved()&&w.contains("wait"),"третя: сховався до ночі"); w.remove("wait"); Quests.second(p); a=l.getEntity(w.getUUID("id")); }
      w.putBoolean("heard",true); give(p,gifts[w.getInt("gift")]); MavkaQuests.touch(p,a,p.getMainHandItem()); ok(a.isRemoved()&&!p.getMainHandItem().is(gifts[w.getInt("gift")]),"дар прийнято"); }
    ok(done(p),"квест II пройдено"); p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY); evolve(p,2);

    // дари II
    go(p,FX+.5,FZ+.5); p.setHealth(10); p.tickCount=100; live(p,2); ok(p.getHealth()==11,"Дім лікує пів серця"); p.igniteForSeconds(3); p.setHealth(10); live(p,2); ok(p.getHealth()==10,"не лікує, поки горить"); p.clearFire();
    var soil=ground(l,FX+2,FZ).below(); l.setBlockAndUpdate(soil,Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE,7)); l.setBlockAndUpdate(soil.above(),Blocks.WHEAT.defaultBlockState()); l.setBlockAndUpdate(soil.above(4),Blocks.GLOWSTONE.defaultBlockState()); light(l,p); var rt=l.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_RANDOMTICKING); rt.set(3,l.getServer()); for(int i=0;i<8000;i++) live(p,2); rt.set(0,l.getServer()); int age=l.getBlockState(soil.above()).getOptionalValue(CropBlock.AGE).orElse(-1); ok(age>2,"Зелена рука ростить пшеницю: "+age+" світло "+l.getRawBrightness(soil.above(),0)+" рівень "+Quests.level(p,Mavka.GREEN)+" стан "+l.getBlockState(soil.above())+l.getBlockState(soil)+" відстань "+p.blockPosition().subtract(soil)); l.removeBlock(soil.above(4),false); l.removeBlock(soil.above(),false); l.setBlockAndUpdate(soil,Blocks.GRASS_BLOCK.defaultBlockState()); light(l,p);

    // III: Проводи
    RasyConfig.ESCORT.set(60); time(l,18000); ok(Quests.start(p),"квест III почато"); m(p).putInt("tx",FX+60); m(p).putInt("tz",FZ); s(p,1); var d=(Mob)l.getEntity(m(p).getUUID("deer")); ok(d!=null&&d.getHealth()==24,"олень є"); ok(hint(p).equals("rasy.hint.escort.go"),"підказка III: "+hint(p)+" "+steps(p));
    d.hurt(p.damageSources().playerAttack(p),5); ok(d.getHealth()==24,"гравець оленя не ранить"); var wolf=mob(l,EntityType.ZOMBIE,p,1,1); d.invulnerableTime=0; d.hurt(l.damageSources().mobAttack(wolf),4); ok(d.getHealth()==20,"хижак ранить"); wolf.discard(); give(p,Items.APPLE); MavkaQuests.touch(p,d,p.getMainHandItem()); ok(d.getHealth()==24&&p.getMainHandItem().isEmpty(),"яблуко лікує");
    give(p,Items.TORCH); s(p,1); ok(hint(p).equals("rasy.hint.escort.light"),"смолоскип лякає"); p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY); s(p,6); ok(!hint(p).equals("rasy.hint.escort.light"),"заспокоївся");
    m(p).putInt("calm",60); s(p,1); ok(m(p).contains("lure"),"олень щось помітив: "+m(p).getInt("lure")); ok(hint(p).equals("rasy.hint.escort.lure"),"підказка: відволікся"); var bait=BlockPos.of(m(p).getLong("bait")); d.moveTo(bait.getX()+1.5,bait.getY(),bait.getZ()+.5); s(p,2); ok(m(p).getInt("busy")==m(p).getInt("lure"),"бавиться"); MavkaQuests.touch(p,d,ItemStack.EMPTY); ok(!m(p).contains("lure")&&hint(p).equals("rasy.hint.escort.go"),"покликали: іде далі"); m(p).putInt("calm",60); s(p,1); for(int i=0;i<40&&m(p).contains("lure");i++){ d.moveTo(bait.getX()+1.5,bait.getY(),bait.getZ()+.5); s(p,1); } ok(!m(p).contains("lure"),"без поклику сам надивився"); d.moveTo(p.getX()+2,p.getY(),p.getZ());
    time(l,6000); s(p,1); ok(d.isNoAi()&&hint(p).equals("rasy.hint.escort.day"),"удень спить"); time(l,18000);
    d.setHealth(1); d.invulnerableTime=0; var wf=mob(l,EntityType.ZOMBIE,p,1,1); d.hurt(l.damageSources().mobAttack(wf),50); wf.discard(); ok(!d.isAlive()&&act(p),"олень упав, квест триває"); go(p,FX+.5,FZ+.5); s(p,1); d=(Mob)l.getEntity(m(p).getUUID("deer")); ok(d!=null&&d.isAlive(),"олень повернувся до стоянки");
    d.moveTo(FX+58.5,ground(l,FX+58,FZ).getY(),FZ+.5); go(p,FX+56.5,FZ+.5); s(p,1); ok(done(p),"квест III пройдено"); ok(BlockPos.betweenClosedStream(new BlockPos(FX+60,-64,FZ),new BlockPos(FX+61,100,FZ+1)).filter(b->l.getBlockState(b).is(Blocks.WATER)).count()==4,"ставок стоїть"); Quests.second(p); evolve(p,3);
    ok(ability(p,"blessing_of_life"),"Благословення"); MagicData.getPlayerMagicData(p).casting="";
    var bee=(Mob)mob(l,EntityType.WOLF,p,2,0); bee.setTarget(p); ok(bee.getTarget()==null,"Мир: вовк не нападає"); bee.hurt(p.damageSources().playerAttack(p),1); bee.setTarget(p); ok(bee.getTarget()==p,"на удар відповідає"); bee.discard();

    // IV: Серце пущі
    RasyConfig.SIEGE_MINUTES.set(3); go(p,FX+.5,FZ-30.5); ok(Quests.start(p),"квест IV почато"); s(p,2); ok(m(p).getLongArray("blocks").length==0,"дерево ще росте"); s(p,4); var tree=m(p); var pos=BlockPos.of(tree.getLong("pos")); ok(tree.getLongArray("blocks").length>12&&l.getBlockState(pos).is(Blocks.BARRIER),"крізь стовбур не пройти: "+tree.getLongArray("blocks").length); var boughs=l.getEntitiesOfClass(Interaction.class,new AABB(pos).inflate(12)); ok(boughs.size()==8,"гілок: "+boughs.size());
    var br=new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(l,pos,l.getBlockState(pos),p); NeoForge.EVENT_BUS.post(br); ok(br.isCanceled(),"дерево не зрубати");
    p.setGameMode(net.minecraft.world.level.GameType.CREATIVE); s(p,16); ok(raiders(p).stream().anyMatch(e->e.getPersistentData().getInt("rasy_guise")==1),"лісоруби прийшли"); double trunk=m(p).getDouble("trunk"); raiders(p).forEach(e->{ e.setTarget(p); e.moveTo(pos.getX()+2.5,pos.getY(),pos.getZ()+.5); }); ok(raiders(p).stream().allMatch(e->e.getTarget()==null),"гравця не чіпають"); s(p,4); ok(m(p).getDouble("trunk")<trunk,"рубають: "+m(p).getDouble("trunk"));
    for(int far:new int[]{3,12}){ raiders(p).forEach(Entity::discard); var foe=EntityType.VINDICATOR.create(l); foe.setNoAi(true); foe.moveTo(pos.getX()+.5+far,pos.getY(),pos.getZ()+.5); var own=foe.getPersistentData(); own.putBoolean("rasy_raider",true); own.putUUID("rasy_owner",p.getUUID()); l.addFreshEntity(foe); float hp=foe.getHealth(); s(p,9); ok(foe.getHealth()<hp,"коріння дістало за "+far+": "+foe.getHealth()); }
    raiders(p).forEach(Entity::discard); int[] heat=m(p).getIntArray("heat"); heat[0]=1; heat[2]=10; m(p).putIntArray("heat",heat); s(p,1); ok(hint(p).equals("rasy.hint.heart.fire"),"підказка: гаси "+steps(p)); var b2=boughs.stream().filter(e->e.getPersistentData().getInt("bough")==2).findFirst().orElseThrow(); NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.AttackEntityEvent(p,b2)); ok(m(p).getIntArray("heat")[2]==0,"удар гасить гілку");
    give(p,Items.WATER_BUCKET); var b0h=boughs.stream().filter(e->e.getPersistentData().getInt("bough")==0).findFirst().orElseThrow().getBoundingBox().getCenter(); p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,b0h); go(p,pos.getX()+.5+(b0h.x-pos.getX()-.5)*4,pos.getZ()+.5+(b0h.z-pos.getZ()-.5)*4); p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,b0h); NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(p,InteractionHand.MAIN_HAND)); ok(m(p).getIntArray("heat")[0]==0&&p.getMainHandItem().is(Items.WATER_BUCKET),"струмінь гасить, відро повне");
    m(p).putInt("t",70); Set<Integer> roles=new HashSet<>(); boolean lit=false; for(int i=0;i<30&&act(p);i++){ s(p,1); for(var e:raiders(p)){ int r=e.getPersistentData().getInt("rasy_guise"); roles.add(r); if(r==1) e.discard(); else if(e.distanceToSqr(pos.getCenter())>80) e.moveTo(pos.getX()+8.5,pos.getY(),pos.getZ()+.5); } for(int q:m(p).getIntArray("heat")) lit|=q>0; } ok(roles.contains(2)&&lit,"палії кидають горщики: "+roles);
    for(int i=0;i<400&&act(p);i++){ s(p,1); for(var e:raiders(p)) if(e.getPersistentData().getInt("rasy_guise")==2&&e.distanceToSqr(pos.getCenter())>80) e.moveTo(pos.getX()+8.5,pos.getY(),pos.getZ()+.5); } ok(!act(p),"без захисту дерево гине"); long rest=0; for(long b:tree.getLongArray("blocks")) if(!l.getBlockState(BlockPos.of(b)).isAir()) rest++; ok(rest==0&&l.getEntitiesOfClass(Interaction.class,new AABB(pos).inflate(12)).isEmpty(),"дерево прибрано: "+rest); Quests.second(p); raiders(p).forEach(Entity::discard);
    go(p,FX+.5,FZ-30.5); Quests.start(p); s(p,7); m(p).putInt("t",127); Mob chief=null; for(int i=0;i<20&&chief==null;i++){ s(p,1); chief=raiders(p).stream().filter(e->e.getPersistentData().getInt("rasy_guise")==3).findFirst().orElse(null); } ok(chief!=null&&chief.getMaxHealth()==110,"Жаровик прийшов"); var moves=new HashSet<Integer>(); for(int i=0;i<40;i++){ chief.moveTo(p.getX()+(i<20?3:8),p.getY(),p.getZ()); s(p,1); moves.add(chief.getPersistentData().getInt("move")); m(p).putIntArray("heat",new int[8]); m(p).putDouble("trunk",100); } ok(moves.containsAll(List.of(1,2,3)),"прийоми: "+moves); kill(chief,p); ok(act(p)&&steps(p).contains("1/1"),"ще оживає: "+steps(p)); s(p,6); ok(done(p),"квест IV пройдено"); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY); Quests.second(p); evolve(p,4);
    go(p,FX+.5,FZ+.5); live(p,4); ok(p.getMaxHealth()==26,"Крона: +3 серця: "+p.getMaxHealth());

    // V: Чотири пори року
    ok(Quests.start(p),"квест V почато"); var names=Mavka.KIN.bosses(); ok(names.size()==4,"боси: "+names); var types=names.stream().map(n->(EntityType<? extends LivingEntity>)net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(n))).toList();
    var b0=mob(l,types.get(0),p,4,0); p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE)); float bh=b0.getHealth(); b0.hurt(p.damageSources().playerAttack(p),5); ok(b0.getHealth()==bh,"у залізі удар не шкодить"); p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.LEATHER_CHESTPLATE)); kill(b0,p); ok(steps(p).startsWith("1/1 0/1"),"весна: "+steps(p));
    for(int i=1;i<4;i++) kill(mob(l,types.get(i),p,4,0),p); ok(m(p).getInt("stage")==1&&p.getInventory().contains(q->q.is(Rasy.SEED.get())),"насінина Дерева світу"); go(p,FX+.5,FZ+40.5); var wt=ground(l,FX+3,FZ+40); ok(MavkaQuests.plant(p,wt),"посаджено");
    give(p,Items.SNOWBALL); var c=new PlayerInteractEvent.RightClickBlock(p,InteractionHand.MAIN_HAND,wt,new BlockHitResult(wt.getCenter(),net.minecraft.core.Direction.UP,wt,false)); NeoForge.EVENT_BUS.post(c); ok(m(p).getInt("age")==0&&c.isCanceled(),"навесні сніг не треба");
    for(var it:List.of(Items.WATER_BUCKET,Items.BONE_MEAL,Items.OAK_LEAVES,Items.SNOWBALL)){ give(p,it); NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(p,InteractionHand.MAIN_HAND,wt,new BlockHitResult(wt.getCenter(),net.minecraft.core.Direction.UP,wt,false))); ok(m(p).getInt("wait")>0,"догляд: "+it); if(it==Items.WATER_BUCKET){ s(p,3); ok(l.getBlockState(wt).is(Rasy.SPROUT.get()),"поки росте, стоїть паросток"); s(p,3); ok(l.getBlockState(wt).is(Blocks.OAK_WOOD)&&act(p),"стовбур виріс навесні"); } s(p,46); }
    ok(done(p)&&l.getBlockState(wt.above(10)).is(Blocks.OAK_WOOD),"квест V пройдено, Дерево світу стоїть"); evolve(p,5);
    ok(NeoOriginsAPI.hasPower(p,Rasy.id("mavka/fire_weak"))&&!NeoOriginsAPI.hasPower(p,Rasy.id("mavka/fire")),"V: вогонь слабший"); go(p,FX+.5,FZ+.5); p.setHealth(20); p.invulnerableTime=0; p.hurt(p.damageSources().inFire(),5); ok(p.getHealth()==14,"вогонь +20%: "+p.getHealth()); p.clearFire();
    var friend=player(h); go(friend,FX+5.5,FZ+.5); friend.setHealth(10); var foe=mob(l,EntityType.ZOMBIE,p,6,0); for(int i=0;i<5;i++){ p.tickCount+=20; live(p,5); } ok(friend.getHealth()>10,"аура лікує друга"); ok(foe.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN),"аура сповільнює ворога"); foe.discard();

    p.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);
    // Упир ↔ Мавка
    p.setExperienceLevels(50); ok(Quests.upgrade(p,Mavka.ROOT.index),"Коріння 2"); p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Rasy.HEART.get())); ok(RaceChange.change(p,0),"Мавка стає Упирем"); Quests.second(p); ok(Upyr.tierOf(p)==1&&Quests.level(p,Upyr.RAY)==1&&Mavka.KIN.tier(p)==0,"Упир з нуля"); Quests.second(p); ok(p.getMaxHealth()==20,"серця Крони знято: "+p.getMaxHealth());
    p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Rasy.HEART.get())); ok(RaceChange.change(p,1),"Упир знову Мавка"); Quests.second(p); ok(Mavka.KIN.tier(p)==5&&Quests.level(p,Mavka.ROOT)==2,"поступ Мавки повернувся"); ok(p.getAdvancements().getOrStartProgress(p.server.getAdvancements().get(Rasy.id("mavka/tier_5"))).isDone(),"досягнення Мавки повернулися");
    System.out.println("[RASY] MAVKA ALL "+n); h.succeed();
  }
}
