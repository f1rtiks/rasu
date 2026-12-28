package rasytest;
import static rasytest.RasyTest.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.*;
import ua.rasy.*;
import ua.rasy.folk.*;
import ua.rasy.folk.magic.*;

/** Те, що в кожної раси своє: як підготуватися до квесту, числа навичок. */
final class Extra {
  /** Плита на висоті 150 замість справжнього хребта. */
  static void plate(ServerPlayer p,Block b){ for(var at:BlockPos.betweenClosed(FolkTest.X-30,150,FolkTest.Z-30,FolkTest.X+30,150,FolkTest.Z+30)) p.server.overworld().setBlock(at,b.defaultBlockState(),2); }
  static void before(ServerPlayer p,Folk k,int q){
    p.setRespawnPosition(p.server.overworld().dimension(),p.server.overworld().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,new BlockPos(FolkTest.X,0,FolkTest.Z)),0,true,false);
    if(k==Molfar.KIN&&q==3){ plate(p,Blocks.AIR); FolkTest.home(p,p.server.overworld()); }
    if(k==Chort.KIN&&q==3){ var s=new ItemStack(Items.NETHERITE_SWORD); var e=p.registryAccess().registryOrThrow(Registries.ENCHANTMENT); s.enchant(e.getHolderOrThrow(Enchantments.SHARPNESS),5); s.enchant(e.getHolderOrThrow(Enchantments.LOOTING),3); s.enchant(e.getHolderOrThrow(Enchantments.FIRE_ASPECT),2); p.setItemInHand(InteractionHand.MAIN_HAND,s); }
  }
  /** Перед кожним ходом. */
  static void ready(ServerPlayer p,Folk k,int q){
    if(k==Vovkulaka.KIN&&q==5&&!Folk.on(p,Vovkulaka.KIN.FORM)){ Quests.data(p).remove("cd"); k.use(p,"FORM"); }
  }
  static void turn(ServerPlayer p,Run r,Stage s,String n){
    Folk k=r.kin;
    if(s instanceof Need){ if(k==Molfar.KIN){ var at=new BlockPos(p.getBlockX(),150,p.getBlockZ()); plate(p,Blocks.STONE); p.setPos(at.above().getBottomCenter()); p.setOnGround(true); FolkTest.sec(p,3); return; }
      if(k==Chort.KIN){ p.getInventory().add(new ItemStack(Items.MUSHROOM_STEW)); FolkTest.sec(p,1); return; } }
    throw new GameTestAssertException("не вмію: "+k.id+" "+n);
  }
  static void skill(ServerPlayer p,Folk k,Skill s){
    var l=p.serverLevel(); double hp=p.getMaxHealth();
    if(k==Chort.KIN&&s==Chort.KIN.GATE){ var at=p.blockPosition(); l.setBlockAndUpdate(at.east(),Blocks.CAMPFIRE.defaultBlockState()); l.setBlockAndUpdate(at.south(20),Blocks.CAMPFIRE.defaultBlockState()); p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,at.south(20).getCenter()); k.use(p,s.name); ok(p.distanceToSqr(at.south(20).getCenter())<16,"крізь вогонь: "+p.position()); l.setBlockAndUpdate(at.east(),Blocks.AIR.defaultBlockState()); l.setBlockAndUpdate(at.south(20),Blocks.AIR.defaultBlockState()); FolkTest.home(p,l); return; }
    if(s.name.equals("MINE")&&k.id.equals("hremlin")) p.setXRot(90);
    Sky.skill(p,k,s); Space.skill(p,k,s); var foe=Craft.target(p,k,s); k.use(p,s.name); if(foe!=null) foe.discard(); ok(Folk.cooling(p,s)>0,k.id+": навичка "+s.name+" спрацювала");
    if(s==Chort.KIN.DEAL&&k==Chort.KIN){ ok(p.getMaxHealth()==hp-10,"угода забрала 5 сердець"); Quests.data(p).remove("on"); }
    if(s==Vovkulaka.KIN.HOWL&&k==Vovkulaka.KIN) ok(l.getEntitiesOfClass(net.minecraft.world.entity.animal.Wolf.class,p.getBoundingBox().inflate(10)).size()>=3,"вовки прийшли");
  }
  static void hit(ServerPlayer p,BlockPos at){ net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock(p,at,net.minecraft.core.Direction.UP,net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.Action.START)); }
  static void after(ServerPlayer p,Folk k){
    Craft.after(p,k); Sky.after(p,k); Space.after(p,k);
    var l=p.serverLevel(); double hp=p.getMaxHealth();
    if(k==Molfar.KIN){ ok(hp==12,"на 4 серця менше: "+hp); p.setHealth(5); p.invulnerableTime=0; p.hurt(p.damageSources().lightningBolt(),5); ok(p.getHealth()==5,"блискавка не шкодить"); }
    if(k==Vovkulaka.KIN){ ok(hp==28,"шкура +4 серця: "+hp); }
    if(k==Chuhaister.KIN){ ok(hp==40,"здоров'я велетня: "+hp); ok(Math.abs(p.getScale()-1.5)<.01,"зріст 1,5: "+p.getScale()); ok(!k.uses(p,5,new ItemStack(Items.BOW)),"лук не для нього"); p.invulnerableTime=0; p.setHealth(40); p.hurt(p.damageSources().magic(),10); ok(Math.abs(p.getHealth()-33)<.01,"опір 30%: "+p.getHealth());
      var at=p.blockPosition().east(3); for(int y=0;y<5;y++) l.setBlockAndUpdate(at.above(y),Blocks.OAK_LOG.defaultBlockState()); for(var b:BlockPos.betweenClosed(at.offset(-1,4,-1),at.offset(1,5,1))) if(l.getBlockState(b).isAir()) l.setBlockAndUpdate(b,Blocks.OAK_LEAVES.defaultBlockState()); p.setYRot(-90); var z=(LivingEntity)EntityType.HUSK.create(l); z.moveTo(at.getX()+4.5,at.getY(),at.getZ()+.5); ((Mob)z).setNoAi(true); l.addFreshEntity(z); var side=(LivingEntity)EntityType.HUSK.create(l); side.moveTo(at.getX()+3.5,at.getY(),at.getZ()+4.5); ((Mob)side).setNoAi(true); l.addFreshEntity(side);
      p.setShiftKeyDown(true); hit(p,at); ok(l.getBlockState(at).is(Blocks.OAK_LOG),"присівши, рубає як завжди"); p.setShiftKeyDown(false); hit(p,at); ok(l.getBlockState(at).isAir()&&l.getBlockState(at.above(4)).isAir()&&l.getBlockState(at.above(5)).isAir(),"дерево впало ціле, без крони в повітрі"); ok(z.getHealth()==z.getMaxHealth(),"спершу падає"); for(int i=0;i<30;i++) FolkTest.ticks(p); ok(z.getHealth()<z.getMaxHealth()&&z.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN),"дерево придавило: "+z.getHealth()); ok(side.getHealth()==side.getMaxHealth(),"збоку не зачепило"); z.discard(); side.discard();
      int logs=l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,p.getBoundingBox().inflate(12),e->e.getItem().is(Items.OAK_LOG)).stream().mapToInt(e->e.getItem().getCount()).sum(); ok(logs==1,"колод майже нема: "+logs); l.setBlockAndUpdate(at,Blocks.OAK_LOG.defaultBlockState()); hit(p,at); ok(l.getBlockState(at).is(Blocks.OAK_LOG),"перезарядка"); l.setBlock(at,Blocks.AIR.defaultBlockState(),2); }
    if(k==Moroznyk.KIN){ p.setTicksFrozen(20); FolkTest.ticks(p); ok(p.getTicksFrozen()==0,"не мерзне"); Craft.released(p,"мороз"); p.invulnerableTime=0; p.setHealth(20); p.hurt(p.damageSources().inFire(),4); ok(p.getHealth()==16,"V: вогонь як звичайно: "+p.getHealth()+" "+p.getAbsorptionAmount()+" "+p.getActiveEffects()); p.invulnerableTime=0; p.hurt(p.damageSources().magic(),12); ok(p.getHealth()==16&&p.getAbsorptionAmount()>0,"панцир: "+p.getHealth()+" "+p.getAbsorptionAmount()); }
    if(k==Chort.KIN){ p.invulnerableTime=0; p.setHealth(20); p.hurt(p.damageSources().inFire(),4); ok(p.getHealth()==20,"вогонь не шкодить"); Craft.released(p,"вогонь"); var z=mob(l,EntityType.PIGLIN,p,2,0); ((Mob)z).setTarget(p); ok(((Mob)z).getTarget()==null,"пігліни свої"); z.discard(); }
  }
}
