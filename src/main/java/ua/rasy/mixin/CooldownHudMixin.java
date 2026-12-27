package ua.rasy.mixin;

import java.util.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ua.rasy.client.InventoryButton;

/** Прибирає значок закляття з клавішею, який NeoOrigins малює над хотбаром: у наших рас усе це показує оверлей. */
@Pseudo
@Mixin(targets = "com.cyberday1.neoorigins.client.CooldownHudOverlay", remap = false)
abstract class CooldownHudMixin {
    @Inject(method = "buildRenderSlots", at = @At("HEAD"), cancellable = true, require = 0)
    private static void rasy$hide(CallbackInfoReturnable<List<?>> cir) { if (InventoryButton.race() >= 0) cir.setReturnValue(new ArrayList<>()); }
}
