package rasytest;
import com.cyberday1.neoorigins.api.NeoOriginsAPI;
import io.redspace.ironsspellbooks.api.config.*;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.FakeIss;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.*;
import ua.rasy.*;
import ua.rasy.upyr.*;

@Mod("rasytest") @GameTestHolder("rasytest") @PrefixGameTestTemplate(false)
public class RasyTest {
  /** Село квесту II просто тут, жителі вже на місці. */
  static void vil(ServerPlayer p){ Quests.data(p).putLong("vil",p.blockPosition().asLong()); Quests.data(p).putBoolean("folk",true); }
  static void away(ServerPlayer p,List<Villager> all){ for(var v:all){ double a=Math.toDegrees(Math.atan2(-(v.getX()-p.getX()),v.getZ()-p.getZ())); v.setYRot((float)a); v.setYHeadRot((float)a); } }
  static final ResourceLocation LAYER = ResourceLocation.parse("neoorigins:origin");
  static int n; static boolean AM=true;
  static void ok(boolean c, String m){ if(!c) throw new GameTestAssertException("FAIL: "+m); n++; new java.io.PrintStream(System.out,true,java.nio.charset.StandardCharsets.UTF_8).println("[RASY] ok "+m); }
  static ServerPlayer player(GameTestHelper h){ var ck=net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(UUID.randomUUID(),"t"+(++n%9)),false); var p=new ServerPlayer(h.getLevel().getServer(),h.getLevel(),ck.gameProfile(),ck.clientInformation()); var con=new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND); new io.netty.channel.embedded.EmbeddedChannel(con); net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(con); h.getLevel().getServer().getPlayerList().placeNewPlayer(con,p,ck); p.setGameMode(GameType.SURVIVAL); for(int i=0;i<62;i++) p.tick(); var b=h.absolutePos(new BlockPos(20,2,20)); p.moveTo(b.getX()+.5,b.getY(),b.getZ()+.5); return p; }
  static void origin(ServerPlayer p,int t){ var r=NeoOriginsAPI.setOrigin(p,LAYER,Rasy.id("upyr_"+t)); if(Upyr.tierOf(p)!=t) throw new GameTestAssertException("setOrigin "+r); Quests.second(p); }
  static void time(ServerLevel l,long t){ l.setDayTime(l.getDayTime()/24000*24000+24000+t); l.setWeatherParameters(100000,0,false,false); l.updateSkyBrightness(); }
  static void light(ServerLevel l,ServerPlayer p){ var e=l.getChunkSource().getLightEngine(); var f=e.waitForPendingTasks(p.chunkPosition().x,p.chunkPosition().z); long end=System.currentTimeMillis()+5000; while(!f.isDone()&&System.currentTimeMillis()<end){ e.tryScheduleUpdate(); l.getServer().pollTask(); Thread.onSpinWait(); } }
  static void tick2(ServerPlayer p){ p.tick(); p.doTick(); }
  static void sec(ServerPlayer p){ Quests.second(p); Upyr.KIN.body(p,Upyr.tierOf(p)); }
  static void tick(ServerPlayer p){ p.tickCount=20; p.invulnerableTime=0; NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p)); }
  static ServerPlayer orbIn(ServerPlayer p,Item i){ p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(i)); return p; }
  static String hint(ServerPlayer p){ return Quests.describe(p).hint().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents c?c.getKey():""; }
  static String steps(ServerPlayer p){ return Quests.describe(p).steps().stream().map(s->s.have()+"/"+s.need()).collect(java.util.stream.Collectors.joining(" ")); }
  static boolean done(ServerPlayer p){ return Quests.data(p).getBoolean("done"); }
  static boolean act(ServerPlayer p){ return Quests.data(p).getBoolean("active"); }
  static boolean cast(ServerPlayer p,String s,int l,CastSource c){ return SpellRegistry.getSpell("irons_spellbooks:"+s).attemptInitiateCast(ItemStack.EMPTY,l,p.level(),p,c,true,"mainhand"); }
  static boolean ability(ServerPlayer p,String s){ var m=MagicData.getPlayerMagicData(p); m.casting=""; NeoOriginsAPI.parseAction(com.google.gson.JsonParser.parseString("{\"type\":\"rasy:cast\",\"spell\":\"irons_spellbooks:"+s+"\"}").getAsJsonObject(),"t").accept(p); return m.casting.equals("irons_spellbooks:"+s); }
  static int lastLevel;
  static double attr(ServerPlayer p,net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> a,String id){ var m=p.getAttribute(a).getModifier(Rasy.id(id)); return m==null?0:m.amount(); }
  static void kill(LivingEntity e,ServerPlayer p){ e.invulnerableTime=0; if(e instanceof net.minecraft.world.entity.boss.wither.WitherBoss w) w.setInvulnerableTicks(0); e.hurt(p.damageSources().playerAttack(p),1e6f); }
  static LivingEntity mob(ServerLevel l,EntityType<? extends LivingEntity> t,ServerPlayer p,double dx,double dz){ var e=t.create(l); e.moveTo(p.getX()+dx,p.getY(),p.getZ()+dz,0,0); if(e instanceof Mob m)m.setNoAi(true); l.addFreshEntity(e); return e; }

  @GameTest(template="empty",timeoutTicks=600,batch="a") public static void all(GameTestHelper h){ if(System.getenv("RASY_ONLY")!=null){ h.succeed(); return; }   // RASY_ONLY=mavka: лише Мавка, real: лише справжні моди
    ServerLevel l=h.getLevel(); var p=player(h);
    time(l,18000); origin(p,1);
    ok(!p.getInventory().contains(s->s.is(Rasy.CHRONICLE)),"літопис ще не видано"); NeoForge.EVENT_BUS.addListener((io.redspace.ironsspellbooks.api.events.SpellPreCastEvent e)->lastLevel=e.getSpellLevel());
    for(var id:List.of("ray","sun","diet")) ok(NeoOriginsAPI.hasPower(p,Rasy.id("upyr/"+id)),"I: "+id);
    ok(!NeoOriginsAPI.hasPower(p,Rasy.id("upyr/blood_step")),"I без кроку");
    // сонце
    p.setHealth(20); tick(p); ok(p.getHealth()==20,"вночі не горить");
    time(l,6000); p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE,9999)); p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,9999,4)); p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,9999,4));
    for(var a:List.of(Items.NETHERITE_HELMET,Items.NETHERITE_CHESTPLATE,Items.NETHERITE_LEGGINGS,Items.NETHERITE_BOOTS)) p.setItemSlot(((ArmorItem)a).getEquipmentSlot(),new ItemStack(a));
    java.util.function.Consumer<net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent> amulet=e->{ if(e.getEntity()==p&&AM) e.setCanceled(true); };
    NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.NORMAL,false,net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent.class,amulet);
    ok(Upyr.inSun(p),"стоїть на сонці"); AM=false; p.setHealth(20); tick(p); ok(p.getHealth()==20,"під час вибору сонце не палить"); p.getData(com.cyberday1.neoorigins.attachment.OriginAttachments.originData()).setHadAllOrigins(true); tick(p); ok(p.getHealth()==20&&Quests.data(p).getInt("grace")==59,"хвилина новачка"); Quests.data(p).putInt("grace",0); AM=true; tick(p); ok(p.getHealth()==18,"сонце б'є крізь броню, зілля й амулет: "+p.getHealth());
    AM=false;
    l.setBlockAndUpdate(p.blockPosition().above(4),Blocks.STONE.defaultBlockState()); light(l,p); p.setHealth(20); ok(!Upyr.inSun(p),"дах ховає"); tick(p); ok(p.getHealth()==20,"у тіні ціле");
    l.setBlockAndUpdate(p.blockPosition().above(4),Blocks.AIR.defaultBlockState()); light(l,p); p.removeAllEffects(); p.clearFire(); time(l,18000);
    // дієта
    p.getFoodData().setFoodLevel(5);
    for(var it:List.of(Items.BREAD,Items.GOLDEN_APPLE,Items.COOKED_BEEF)){ p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(it)); p.gameMode.useItem(p,l,p.getMainHandItem(),InteractionHand.MAIN_HAND); ok(!p.isUsingItem(),"не їсть "+it); p.stopUsingItem(); }
    p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.BEEF)); p.gameMode.useItem(p,l,p.getMainHandItem(),InteractionHand.MAIN_HAND); ok(p.isUsingItem(),"їсть сиру яловичину"); p.stopUsingItem(); p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
    // закляття
    ok(ability(p,"ray_of_siphoning"),"промінь I здібністю"); ok(!ability(p,"blood_step"),"здібність кроку на I закрита"); ok(!cast(p,"ray_of_siphoning",1,CastSource.SPELLBOOK),"промінь із чужої книги ні"); ok(!cast(p,"ray_of_siphoning",1,CastSource.SCROLL),"сувій променя ні"); ok(!cast(p,"ray_of_siphoning",10,CastSource.SPELLBOOK),"книжний промінь 10 ні"); ok(!cast(p,"blood_step",1,CastSource.SPELLBOOK),"крок на I ні"); ok(cast(p,"fireball",3,CastSource.SCROLL),"звичайні сувої працюють");
    MagicData.getPlayerMagicData(p).casting="";
    var cfg=new SpellConfigHolder(); NeoForge.EVENT_BUS.post(new ModifyDefaultConfigValuesEvent(SpellRegistry.getSpell("irons_spellbooks:devour"),cfg)); ok(cfg.m.containsValue(false),"крафт вимкнено");
    ok(NeoForge.EVENT_BUS.post(new io.redspace.ironsspellbooks.api.events.InscribeSpellEvent(p,new SpellData(SpellRegistry.getSpell("irons_spellbooks:devour"),1))).isCanceled(),"вписати не можна");
    // здобич: справжня таблиця з усіма глобальними модифікаторами
    var scroll=new ItemStack(Items.MAP); scroll.set(DataComponents.CUSTOM_NAME,Component.literal("irons_spellbooks:devour"));
    var fine=new ItemStack(Items.MAP); fine.set(DataComponents.CUSTOM_NAME,Component.literal("irons_spellbooks:fireball"));
    var ctx=new net.minecraft.world.level.storage.loot.LootContext.Builder(new net.minecraft.world.level.storage.loot.LootParams.Builder(l).create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.EMPTY)).create(Optional.empty());
    var out=net.neoforged.neoforge.common.CommonHooks.modifyLoot(ResourceLocation.parse("minecraft:chests/simple_dungeon"),new it.unimi.dsi.fastutil.objects.ObjectArrayList<>(List.of(scroll,fine)),ctx);
    ok(out.size()==1&&out.get(0)==fine,"расовий сувій прибрано зі здобичі");

    // I: Перша кров
    ok(Quests.quest(p)==1,"перший квест I"); ok(Quests.describe(p).equals(ua.rasy.RasyNet.Quest.NONE),"оверлей квесту порожній"); ok(Quests.start(p),"квест I почато"); ok(hint(p).equals("rasy.hint.first.ray")&&steps(p).equals("0/3 0/1"),"оверлей I: "+hint(p)+" "+steps(p)); var md=MagicData.getPlayerMagicData(p);
    var z1=mob(l,EntityType.ZOMBIE,p,2,0); z1.hurt(p.damageSources().playerAttack(p),1); z1.invulnerableTime=0; md.casting="irons_spellbooks:ray_of_siphoning"; z1.hurt(p.damageSources().indirectMagic(p,p),1000); ok(!Quests.data(p).getBoolean("ray"),"добитий після удару мечем не рахується");
    var cow=mob(l,EntityType.COW,p,2,0); cow.hurt(p.damageSources().indirectMagic(p,p),1000); ok(!Quests.data(p).getBoolean("ray"),"корова не ворог");
    md.casting=""; var z2=mob(l,EntityType.ZOMBIE,p,2,0); z2.hurt(p.damageSources().indirectMagic(p,p),1000); ok(!Quests.data(p).getBoolean("ray"),"інша магія не рахується");
    md.casting="irons_spellbooks:ray_of_siphoning"; var z3=mob(l,EntityType.ZOMBIE,p,2,0); z3.hurt(p.damageSources().indirectMagic(p,p),1000); ok(steps(p).equals("1/3 0/1")&&hint(p).equals("rasy.hint.first.ray"),"зомбі висох: "+steps(p)); time(l,18000); sec(p); ok(steps(p).equals("0/3 0/1"),"нова ніч: полювання спочатку"); for(var ty:List.of(EntityType.HUSK,EntityType.ZOMBIE,EntityType.SKELETON,EntityType.SPIDER)) mob(l,ty,p,2,0).hurt(p.damageSources().indirectMagic(p,p),1000); md.casting=""; ok(Quests.data(p).getBoolean("ray")&&act(p),"усі троє зараховано"); ok(hint(p).equals("rasy.hint.first.sun")&&steps(p).equals("3/3 0/1"),"оверлей I після Променя: "+steps(p));
    time(l,24000); p.setYRot(-90); p.setXRot(-12); ok(!UpyrQuests.seesDawn(p),"під відкритим небом світанок не рахується");
    l.setBlockAndUpdate(p.blockPosition().above(4),Blocks.STONE.defaultBlockState()); light(l,p); for(int y=0;y<14;y++) l.setBlockAndUpdate(p.blockPosition().offset(21,y,0),Blocks.AIR.defaultBlockState());
    ok(UpyrQuests.seesDawn(p),"з тіні видно сонце"); p.setYRot(90); ok(!UpyrQuests.seesDawn(p),"дивиться на захід"); p.setYRot(-90);
    l.setBlockAndUpdate(p.blockPosition().offset(3,2,0),Blocks.STONE.defaultBlockState()); ok(!UpyrQuests.seesDawn(p),"стіна закриває сонце"); l.setBlockAndUpdate(p.blockPosition().offset(3,2,0),Blocks.AIR.defaultBlockState());
    sec(p); sec(p); ok(act(p),"дві секунди мало"); p.setYRot(90); sec(p); ok(Quests.data(p).getInt("gaze")==1,"відвів погляд: шкала спадає, а не гасне"); p.setYRot(-90); sec(p); ok(act(p),"ще секунда"); sec(p); ok(!act(p)&&!done(p)&&Quests.quest(p)==2&&Upyr.tierOf(p)==1,"квест I пройдено, далі II"); ok(p.getInventory().contains(s->s.is(Rasy.CHRONICLE)),"літопис видано"); ok(p.getAdvancements().getOrStartProgress(p.server.getAdvancements().get(Rasy.id("upyr/tier_1"))).isDone(),"досягнення I");
    l.setBlockAndUpdate(p.blockPosition().above(4),Blocks.AIR.defaultBlockState()); light(l,p); time(l,18000);
    // прокачування
    p.setExperienceLevels(4); ok(!Quests.upgrade(p,0),"4 рівнів замало"); p.setExperienceLevels(56); ok(Quests.upgrade(p,0)&&p.experienceLevel==51,"промінь 2 за 5"); ok(Quests.upgrade(p,0)&&Quests.upgrade(p,0)&&Quests.upgrade(p,0)&&p.experienceLevel==1,"промінь 5 за 10+15+25"); p.setExperienceLevels(99); ok(!Quests.upgrade(p,0),"вище п'ятого ні"); ok(!Quests.upgrade(p,Upyr.HEART.index)&&!Quests.upgrade(p,99)&&!Quests.upgrade(p,-1),"закриті й чужі номери ні"); ok(ability(p,"ray_of_siphoning")&&lastLevel==5,"закляття йде 5 рівнем"); md.casting="";
    // II: Нічний гість
    var g=(IronGolem)mob(l,EntityType.IRON_GOLEM,p,8,0);
    time(l,12500); ok(Quests.start(p),"квест II почато"); vil(p); sec(p); ok(!Quests.data(p).getBoolean("running"),"чекає ночі"); ok(hint(p).equals("rasy.hint.dusk")&&Quests.describe(p).left()==25,"оверлей II до заходу: "+Quests.describe(p).left()); time(l,13050); sec(p); ok(Quests.data(p).getBoolean("running"),"ніч: пішло");
    var v1=(Villager)mob(l,EntityType.VILLAGER,p,1,0); var v2=(Villager)mob(l,EntityType.VILLAGER,p,1,8); var v3=(Villager)mob(l,EntityType.VILLAGER,p,1,-8); var v4=(Villager)mob(l,EntityType.VILLAGER,p,7,7); var v5=(Villager)mob(l,EntityType.VILLAGER,p,-7,0); var vs=List.of(v1,v2,v3,v4,v5); for(var v:vs) v.setNoAi(true); away(p,vs);
    g.setYRot(-90); g.setYHeadRot(-90); ok(!UpyrQuests.sees(g,p),"голем дивиться в інший бік");
    UpyrQuests.tryBite(p,v1); UpyrQuests.tryBite(p,v1); ok(Quests.data(p).getList("bites",4).size()==1,"той самий житель рахується раз"); ok(hint(p).equals("rasy.hint.guest")&&steps(p).equals("1/5")&&Quests.describe(p).left()==497,"оверлей II уночі: "+steps(p)+" "+Quests.describe(p).left());
    g.setYRot(90); g.setYHeadRot(90);  UpyrQuests.tryBite(p,v2); ok(!act(p),"голем побачив: провал"); g.setYRot(-90); g.setYHeadRot(-90); Quests.start(p); vil(p); time(l,13050); sec(p); v3.setYRot(0); v3.setYHeadRot(0); ok(UpyrQuests.sees(v3,p),"житель дивиться на гравця"); UpyrQuests.tryBite(p,v1); ok(!act(p),"сусід побачив: провал"); away(p,vs);
    g.setYRot(-90); g.setYHeadRot(-90); Quests.start(p); vil(p); time(l,13050); sec(p); time(l,23500); sec(p); ok(!act(p),"світанок: провал");
    Quests.start(p); vil(p); Quests.data(p).putLong("vil",p.blockPosition().offset(300,0,0).asLong()); time(l,13050); sec(p); UpyrQuests.tryBite(p,v1); ok(Quests.data(p).getList("bites",4).isEmpty(),"чуже село не рахується"); vil(p); for(var v:vs){ ok(act(p),"ще не все"); UpyrQuests.tryBite(p,v); } ok(done(p),"п'ять укусів: пройдено"); ok(hint(p).equals("rasy.hint.done"),"оверлей: час еволюції");
    p.setExperienceLevels(19); ok(!Quests.evolve(p),"19 рівнів мало"); p.setExperienceLevels(25); ok(Quests.evolve(p),"еволюція II"); ok(Upyr.tierOf(p)==2&&p.experienceLevel==5,"спалено 20 рівнів"); sec(p);
    ok(NeoOriginsAPI.hasPower(p,Rasy.id("upyr/night_speed")),"II: нічна хода"); ok(p.getAdvancements().getOrStartProgress(p.server.getAdvancements().get(Rasy.id("upyr/tier_2"))).isDone(),"досягнення II");
    g.discard(); vs.forEach(Entity::discard); time(l,18000);
    var SP=net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED; var AD=net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE;
    Upyr.KIN.body(p,2); ok(Math.abs(attr(p,SP,"night_speed")-.1)<1e-6&&attr(p,AD,"claw")==1,"уночі +10% і +1 шкоди"); p.setExperienceLevels(60); Quests.upgrade(p,Upyr.SPEED.index); Quests.upgrade(p,Upyr.SPEED.index); ok(Math.abs(attr(p,SP,"night_speed")-.2)<1e-6,"хода 3: +20%"); Quests.upgrade(p,Upyr.CLAW.index); ok(attr(p,AD,"claw")==1.5,"ікла 2: +1,5"); time(l,6000); Upyr.KIN.body(p,2); ok(attr(p,SP,"night_speed")==0&&attr(p,AD,"claw")==0,"удень без надбавок"); time(l,18000);
    ok(!NeoOriginsAPI.hasPower(p,Rasy.id("upyr/eyes_2")),"очі 1 не підсвічують"); Quests.upgrade(p,Upyr.EYES.index); ok(NeoOriginsAPI.hasPower(p,Rasy.id("upyr/eyes_2")),"очі 2 підсвічують"); Quests.upgrade(p,Upyr.EYES.index); ok(NeoOriginsAPI.hasPower(p,Rasy.id("upyr/eyes_3"))&&!NeoOriginsAPI.hasPower(p,Rasy.id("upyr/eyes_2")),"очі 3 замість 2");

    // III: Суд крові
    Quests.start(p); var k=mob(l,FakeIss.KING.get(),p,3,0); p.setHealth(20); k.hurt(p.damageSources().playerAttack(p),1); ok(p.getHealth()<=10,"половина здоров'я: "+p.getHealth()); ok(hint(p).equals("rasy.hint.duel")&&Quests.describe(p).steps().get(0).percent(),"оверлей III");
    float hp=p.getHealth(); p.heal(5); ok(p.getHealth()==hp,"звичайне лікування не діє"); MagicData.getPlayerMagicData(p).casting="irons_spellbooks:ray_of_siphoning"; p.heal(2); ok(p.getHealth()==hp+2,"промінь лікує"); MagicData.getPlayerMagicData(p).casting="";
    kill(k,p); ok(done(p),"короля здолано"); p.heal(5); ok(p.getHealth()>hp+2,"після бою лікування повернулось");
    p.setExperienceLevels(40); Quests.evolve(p); sec(p); ok(Upyr.tierOf(p)==3&&p.experienceLevel==0,"еволюція III"); ok(p.getMaxHealth()==24,"+2 серця: "+p.getMaxHealth()); ok(ability(p,"blood_step"),"кров'яний крок"); p.setExperienceLevels(5); Quests.upgrade(p,Upyr.HEART.index); ok(p.getMaxHealth()==26,"серця 2: +3"); MagicData.getPlayerMagicData(p).casting="";

    // IV: Дорога
    RasyConfig.ROAD.set(50); time(l,6000); ok(!Quests.start(p),"на сонці не почати"); time(l,18000); Quests.start(p); var d=Quests.data(p); ok(p.getInventory().contains(s->s.is(Rasy.COFFIN)),"домовина є");
    time(l,6000); sec(p); ok(!act(p)&&!p.getInventory().contains(s->s.is(Rasy.COFFIN)),"сонце: провал, домовина зникла");
    time(l,18000); Quests.start(p); for(long w0=System.currentTimeMillis()+20000;!d.contains("tx")&&System.currentTimeMillis()<w0;){ sec(p); try{Thread.sleep(5);}catch(InterruptedException e){} } ok(d.contains("tx"),"дорогу знайдено"); d.putInt("tx",p.getBlockX()+50); d.putInt("tz",p.getBlockZ()); d.putInt("len",50); UpyrQuests.placeCoffin(p,p.blockPosition()); ok(!d.getBoolean("placed"),"зарано ставити"); ok(hint(p).equals("rasy.hint.road.carry")&&Quests.describe(p).goal(),"оверлей IV: неси");
    ok(UpyrQuests.ambush(p,2)>0,"мисливці з'являються"); l.getEntitiesOfClass(net.minecraft.world.entity.monster.AbstractIllager.class,p.getBoundingBox().inflate(40)).forEach(Entity::discard);
    p.teleportTo(d.getInt("tx")+.5,p.getY(),d.getInt("tz")+.5); sec(p); ok(act(p),"дійшов"); ok(hint(p).equals("rasy.hint.road.place")&&steps(p).startsWith("50/50 0/1"),"оверлей IV: постав "+steps(p)); UpyrQuests.placeCoffin(p,p.blockPosition()); ok(d.getBoolean("placed"),"домовину поставлено"); ok(hint(p).equals("rasy.hint.road.seal")&&!Quests.describe(p).goal(),"оверлей IV: печать");
    FolkTest.world(l.getServer(),ua.rasy.folk.Trials.VOID,false); var home=p.position(); for(int i=0;i<3;i++) sec(p); ok(hint(p).equals("rasy.hint.road.down"),"сходи відчинено"); { var c=BlockPos.of(d.getLong("at")).getBottomCenter().add(net.minecraft.world.phys.Vec3.directionFromRotation(0,d.getFloat("face")).scale(2.4)); p.teleportTo(c.x,c.y,c.z); tick(p); } ok(p.level().dimension()==ua.rasy.folk.Trials.VOID&&hint(p).equals("rasy.hint.road.bowls"),"у склепі"); var v=p.serverLevel(); double cx=p.getX(),cy=p.getY(),z0=p.getZ()-3;
    ok(v.getBlockState(p.blockPosition().below()).isSolid()&&v.getBlockState(p.blockPosition().above()).isAir(),"підлога й повітря"); p.teleportTo(cx,cy,z0+30); sec(p); sec(p); java.util.function.Supplier<List<Mob>> gs=()->v.getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(60),x->x.isAlive()&&x.getPersistentData().contains("rasy_guard")); ok(gs.get().size()==6,"варта вийшла: "+gs.get().size());
    kill(gs.get().get(0),p); ok(d.getInt("bowls")==0,"без Променя чаша порожня"); MagicData.getPlayerMagicData(p).casting="irons_spellbooks:ray_of_siphoning"; for(int i=1;i<=3;i++){ kill(gs.get().get(0),p); ok(d.getInt("bowls")==i,"чаша "+i); } MagicData.getPlayerMagicData(p).casting=""; ok(d.getBoolean("door")&&gs.get().isEmpty(),"ґрати відмикаються, варта зникла"); var bars=BlockPos.containing(cx,cy+1,z0+46); ok(!v.getBlockState(bars).isAir(),"ґрати ще внизу"); for(int i=0;i<101;i++) tick(p); ok(v.getBlockState(bars).isAir(),"ґрати піднято"); ok(steps(p).contains("3/3"),"чаші в оверлеї "+steps(p));
    p.teleportTo(cx,cy,z0+55); sec(p); var w=(LivingEntity)v.getEntity(d.getUUID("boss")); ok(w!=null,"предок постав"); ok(!v.getBlockState(bars).isAir(),"ґрати зачинилися"); { float h0=w.getHealth(); w.hurt(p.damageSources().playerAttack(p),50); ok(w.getHealth()==h0&&((Mob)w).isNoAi(),"доки предок виходить, бою немає"); for(int i=0;i<9;i++) sec(p); ok(!((Mob)w).isNoAi()&&!w.isInvulnerable()&&w.getHealth()==w.getMaxHealth(),"предок вийшов і готовий до бою"); }
    p.hasChangedDimension(); p.setHealth(p.getMaxHealth()); for(int mv:new int[]{Crypt.SCYTHE,Crypt.SPIKES,Crypt.WALL,Crypt.VANISH}){ w.teleportTo(cx,cy,z0+60); p.teleportTo(cx+(mv==Crypt.WALL?0:1),cy,z0+57); p.setHealth(p.getMaxHealth()); Crypt.cast(p,d,(Mob)w,mv); boolean hit=false; for(int i=0;i<100&&d.contains("move")&&d.getInt("move")==mv;i++){ p.setHealth(p.getMaxHealth()); tick(p); hit|=p.getHealth()<p.getMaxHealth(); } ok(hit,"прийом "+mv+" влучає"); d.putInt("wait",500); d.remove("spikes"); }
    w.setHealth(w.getMaxHealth()*.4f); for(int i=0;i<62;i++) tick(p); ok(d.getInt("phase")==2&&!w.isInvulnerable(),"друга подоба"); ok(hint(p).equals("rasy.hint.road.beast"),"підказка кажана");
    { w.teleportTo(cx-8+.5,cy+3,z0+72); p.teleportTo(cx-8+.5,cy,z0+63); float h0=w.getHealth(); Crypt.cast(p,d,(Mob)w,Crypt.DIVE); for(int i=0;i<60&&d.getInt("move")!=Crypt.STUN;i++){ p.setHealth(p.getMaxHealth()); tick(p); } ok(d.getInt("move")==Crypt.STUN&&w.getHealth()<h0,"врізався в колону "+w.getHealth()); for(int i=0;i<61;i++) tick(p); }
    { d.putInt("wait",500); p.teleportTo(cx+3,cy,z0+66); Crypt.cast(p,d,(Mob)w,Crypt.SCREAM); boolean hit=false; for(int i=0;i<97;i++){ p.setHealth(p.getMaxHealth()); tick(p); hit|=p.getHealth()<p.getMaxHealth(); } ok(hit,"крик влучає"); }
    var friend=player(h); float wh=w.getHealth(); w.invulnerableTime=0; w.hurt(friend.damageSources().playerAttack(friend),50); ok(w.getHealth()==wh,"друг не допоможе"); kill(w,p); ok(act(p)&&!done(p),"предок кладе корону"); for(int i=0;i<7;i++) sec(p); ok(done(p),"предка здолано"); ok(p.level()==l&&p.position().distanceTo(home)<6,"повернувся туди, де стояла домовина"); p.hasChangedDimension();
    p.setExperienceLevels(70); Quests.evolve(p); sec(p); ok(Upyr.tierOf(p)==4,"еволюція IV");
    var z=mob(l,EntityType.ZOMBIE,p,1,0); p.setHealth(10); z.hurt(p.damageSources().playerAttack(p),1); ok(p.getHealth()==11,"удар лікує пів серця"); p.setExperienceLevels(15); Quests.upgrade(p,Upyr.THIRST.index); Quests.upgrade(p,Upyr.THIRST.index); z.invulnerableTime=0; z.hurt(p.damageSources().playerAttack(p),1); ok(p.getHealth()==13,"жага 3 лікує серце"); z.discard();

    // V: Бенкет
    Quests.start(p); time(l,13050); sec(p); ok(d.contains("end"),"бенкет почався"); ok(hint(p).equals("rasy.hint.feast")&&steps(p).equals("0/1 0/1 0/1")&&Quests.describe(p).left()>0,"оверлей V: "+steps(p));
    NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish(p,new ItemStack(Items.BEEF),0,ItemStack.EMPTY)); ok(!act(p),"їжа: провал");
    Quests.start(p); time(l,13050); sec(p); var k2=mob(l,FakeIss.KING.get(),p,3,0); k2.hurt(friend.damageSources().playerAttack(friend),1); k2.invulnerableTime=0; k2.hurt(p.damageSources().playerAttack(p),1); kill(k2,p); ok(d.getList("kills",8).isEmpty(),"спільного боса не зараховано");
    for(EntityType<? extends LivingEntity> t:List.of(FakeIss.KING.get(),EntityType.WARDEN,EntityType.WITHER)){ ok(!done(p),"ще не кінець"); kill(mob(l,t,p,3,0),p); } ok(done(p),"бенкет завершено");
    p.setExperienceLevels(100); Quests.evolve(p); sec(p); ok(Upyr.tierOf(p)==5&&p.experienceLevel==0,"еволюція V");
    for(var id:List.of("bat_form","bat_on","undying","sun_weak","devour")) ok(NeoOriginsAPI.hasPower(p,Rasy.id("upyr/"+id))||id.equals("bat_shape"),"V: "+id);
    for(int i=0;i<5;i++) tick2(p); ok(!Upyr.isBat(p)&&!p.mayFly(),"кажан вимкнений одразу після еволюції"); ok(p.getBbHeight()>1.5,"зріст людини");
    var act=NeoOriginsAPI.parseAction(com.google.gson.JsonParser.parseString("{\"type\":\"neoorigins:activate_power\",\"power\":\"rasy:upyr/bat_form\"}").getAsJsonObject(),"t");
    act.accept(p); for(int i=0;i<5;i++){ tick2(p);  } ok(Upyr.isBat(p)&&p.mayFly()&&p.getAbilities().flying,"кажан злетів"); var zz=mob(l,EntityType.ZOMBIE,p,1,0); float zh=zz.getHealth(); p.attack(zz); ok(zz.getHealth()==zh,"кажан не б'ється"); zz.discard(); p.getFoodData().setFoodLevel(20); p.tickCount=120; NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p)); ok(p.getFoodData().getFoodLevel()==19,"політ коштує голоду"); p.setExperienceLevels(15); Quests.upgrade(p,Upyr.BAT.index); Quests.upgrade(p,Upyr.BAT.index); p.tickCount=60; NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p)); ok(p.getFoodData().getFoodLevel()==19,"кажан 3 голодніє рідше");
    ((net.minecraft.world.level.storage.ServerLevelData)l.getLevelData()).setGameTime(l.getGameTime()+100); p.tickCount+=100; for(int i=0;i<30;i++) tick2(p); act.accept(p); for(int i=0;i<5;i++) tick2(p); ok(!Upyr.isBat(p)&&!p.mayFly(),"знову людина");
    ok(!NeoOriginsAPI.hasPower(p,Rasy.id("upyr/sun")),"V: прокляття знято"); time(l,6000); p.setHealth(20); tick(p); ok(p.getHealth()==20&&p.hasEffect(MobEffects.WEAKNESS),"V: на сонці слабне, не горить"); time(l,18000);
    AM=false; p.setHealth(4); p.invulnerableTime=0; p.hurt(p.damageSources().generic(),1000);  ok(p.isAlive()&&p.getHealth()==6,"пережив смертельний удар"); p.invulnerableTime=0; p.setHealth(4); boolean hb=p.hurt(p.damageSources().generic(),1000);  ok(!p.isAlive(),"вдруге поспіль ні");
    // зміна раси скидає прогрес
    p.setHealth(20); NeoOriginsAPI.setOrigin(p,LAYER,ResourceLocation.parse("neoorigins:human")); sec(p); ok(Upyr.tierOf(p)==0&&d.isEmpty(),"зміна раси скинула все"); Upyr.KIN.body(p,0); ok(!p.getAdvancements().getOrStartProgress(p.server.getAdvancements().get(Rasy.id("upyr/tier_5"))).isDone(),"досягнення знято"); ok(!ability(p,"ray_of_siphoning"),"людина не має променя"); ok(p.getMaxHealth()==20&&!NeoOriginsAPI.hasPower(p,Rasy.id("upyr/eyes_3")),"людина без дарів Упиря");
    // Серце перевтілення
    var q=player(h); time(l,18000); origin(q,3); Quests.data(q).getCompound("skills"); q.setExperienceLevels(30); ok(Quests.upgrade(q,0)&&Quests.upgrade(q,0),"промінь 3 перед зміною"); int lv=Quests.level(q,Upyr.RAY);
    ok(!RaceChange.change(q,0),"без Серця раса не міняється"); q.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Rasy.HEART.get()));
    ok(!RaceChange.change(q,0)&&q.getMainHandItem().is(Rasy.HEART),"у свою расу не можна, Серце ціле"); ok(Kins.ALL.size()==20,"готові всі двадцять рас: "+Kins.ALL.size()); ok(!RaceChange.change(q,20)&&!RaceChange.change(q,99)&&!RaceChange.change(q,-1)&&q.getMainHandItem().is(Rasy.HEART),"раси, якої немає, не вибрати, Серце ціле");
    q.getInventory().clearContent(); Quests.start(q); ok(act(q),"квест іде"); var life=Quests.save(q); ok(!life.getBoolean("active")&&life.getInt("tier")==3,"спроба не зберігається, ступінь так"); q.getData(Rasy.PAST_LIVES).put("upyr",life);
    NeoOriginsAPI.setOrigin(q,LAYER,ResourceLocation.parse("neoorigins:human")); sec(q); ok(Upyr.tierOf(q)==0&&Quests.data(q).isEmpty(),"інша раса без поступу Упиря");
    q.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Rasy.HEART.get())); ok(RaceChange.change(q,0),"повернення Серцем"); ok(q.getOffhandItem().isEmpty(),"Серце витрачено"); sec(q);
    ok(Upyr.tierOf(q)==3&&Quests.level(q,Upyr.RAY)==lv&&lv==3&&Quests.quest(q)==4,"ступінь, навички й черга квестів повернулися"); ok(q.getAdvancements().getOrStartProgress(q.server.getAdvancements().get(Rasy.id("upyr/tier_3"))).isDone(),"досягнення повернулися"); ok(!q.getData(Rasy.PAST_LIVES).contains("upyr"),"запас спожито");
    var f=player(h); NeoOriginsAPI.setOrigin(f,LAYER,ResourceLocation.parse("neoorigins:human")); sec(f); f.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Rasy.HEART.get())); ok(RaceChange.change(f,0),"уперше Упир"); sec(f); ok(Upyr.tierOf(f)==1&&Quests.quest(f)==1&&Quests.data(f).getInt("grace")==60,"уперше: I ступінь із нуля");
    f.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Rasy.HEART.get())); f.gameMode.useItem(f,l,f.getMainHandItem(),InteractionHand.MAIN_HAND); ok(f.isUsingItem()&&f.getUseItemRemainingTicks()==60,"Серце тримають три секунди"); for(int i=0;i<62;i++) f.doTick(); ok(!f.isUsingItem()&&f.getMainHandItem().is(Rasy.HEART),"після трьох секунд Серце ще в руці"); f.stopUsingItem();
    var orb=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("neoorigins:orb_of_origin")); ok(orb!=Items.AIR,"сфера існує в NeoOrigins"); ok(NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem(orbIn(f,orb),InteractionHand.MAIN_HAND)).isCanceled(),"сфера не діє");
    var rm=l.getServer().getRecipeManager(); ok(rm.byKey(ResourceLocation.parse("neoorigins:orb_of_origin")).isEmpty(),"рецепта сфери немає"); ok(rm.getRecipes().stream().noneMatch(r->r.value().getResultItem(l.registryAccess()).is(orb)),"сферу не зробити ніяк");
    var hr=rm.getRecipes().stream().filter(r->r.value().getResultItem(l.registryAccess()).is(Rasy.HEART)).toList(); System.out.println("[RASY] рецепти Серця: "+hr.stream().map(r->r.id()).toList());
    System.out.println("[RASY] ALL "+n); h.succeed();
  }
}
