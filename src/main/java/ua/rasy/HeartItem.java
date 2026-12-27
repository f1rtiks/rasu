package ua.rasy;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/** Серце перевтілення: затиснути ПКМ на три секунди, тоді відкривається барабан рас. */
public class HeartItem extends Item {
    private static final int USE = 60;

    public HeartItem(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return USE; }
    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.BOW; }

    /** Серце б'ється щораз частіше. */
    @Override
    public void onUseTick(Level level, LivingEntity e, ItemStack s, int left) {
        if (!level.isClientSide) return;
        if (left % (left > 40 ? 20 : left > 20 ? 10 : 5) == 0)
            level.playLocalSound(e, SoundEvents.WARDEN_HEARTBEAT, e.getSoundSource(), 1, 1 + (USE - left) / 120f);
        double a = left * .4;
        level.addParticle(left % 2 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
                e.getX() + Math.cos(a), e.getY() + 2 - left / 30.0, e.getZ() + Math.sin(a), 0, .02, 0);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack s, Level level, LivingEntity e) {
        if (e instanceof ServerPlayer p) PacketDistributor.sendToPlayer(p, new RasyNet.Heart(-1));
        return s;
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        out.add(Rasy.t("heart.tip").withStyle(ChatFormatting.GRAY));
        out.add(Rasy.t("heart.keep").withStyle(ChatFormatting.DARK_GRAY));
    }
}
