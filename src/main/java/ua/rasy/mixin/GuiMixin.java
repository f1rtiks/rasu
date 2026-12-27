package ua.rasy.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.Gui;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import ua.rasy.client.Overlay;

/** Слот лівої руки біля хотбара не малюється, поки на його місці стоїть оверлей. Сам предмет лишається в руці. */
@Mixin(Gui.class)
abstract class GuiMixin {
    @ModifyExpressionValue(method = "renderItemHotbar", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getOffhandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack rasy$hideOffhand(ItemStack stack) { return Overlay.coversOffhand() ? ItemStack.EMPTY : stack; }
}
