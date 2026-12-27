package ua.rasy.mavka;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import ua.rasy.Rasy;

/** Насінина пущі: ПКМ по землі садить її. */
public class SeedItem extends Item {
    public SeedItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        if (c.getPlayer() instanceof ServerPlayer sp) MavkaQuests.plant(sp, c.getClickedPos().relative(c.getClickedFace()));
        return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        out.add(Rasy.t("seed.tip").withStyle(ChatFormatting.GRAY));
    }
}
