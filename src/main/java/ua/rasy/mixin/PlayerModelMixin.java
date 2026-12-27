package ua.rasy.mixin;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ua.rasy.client.scene.Poses;

/** Пози квестів поверх звичайної анімації гравця. */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin<T extends LivingEntity> {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void rasy$pose(T e, float swing, float amount, float age, float yaw, float pitch, CallbackInfo ci) {
        if (e instanceof net.minecraft.client.player.AbstractClientPlayer) Poses.apply((PlayerModel<?>) (Object) this, e);
    }
}
