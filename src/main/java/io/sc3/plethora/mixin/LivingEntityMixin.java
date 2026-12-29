package io.sc3.plethora.mixin;

import io.sc3.plethora.gameplay.PlethoraFakePlayer;
import io.sc3.plethora.gameplay.neural.MobNeuralInterface;
import io.sc3.plethora.gameplay.registry.Registration;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void tickNeuralInterface(CallbackInfo ci) {
        if ((Object) this instanceof MobEntity mob && !mob.getWorld().isClient && mob.isAlive()) {
            ItemStack stack = mob.getEquippedStack(EquipmentSlot.HEAD);
            if (stack.isOf(Registration.ModItems.NEURAL_INTERFACE)) {
                MobNeuralInterface.tick(mob, stack);
            }
        }
    }

    @Inject(method = "canTarget(Lnet/minecraft/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
    public void shouldContinue(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        // Prevent mobs from targeting our fake player
        if (target instanceof PlethoraFakePlayer) {
            cir.setReturnValue(false);
        }
    }
}
