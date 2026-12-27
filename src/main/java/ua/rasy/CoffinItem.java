package ua.rasy;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import ua.rasy.upyr.UpyrQuests;

/** Домовина предка: квестова труна. Її ставлять у кінці дороги. */
public class CoffinItem extends Item {
    public CoffinItem(Properties p) { super(p); }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        if (c.getPlayer() instanceof ServerPlayer sp) UpyrQuests.placeCoffin(sp, c.getClickedPos().relative(c.getClickedFace()));
        return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> out, TooltipFlag f) {
        out.add(Rasy.t("coffin.tip").withStyle(ChatFormatting.GRAY));
    }
}
