package io.sc3.plethora.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.sc3.plethora.integration.vanilla.method.MobKineticControl;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.dragon.phase.Phase;
import net.minecraft.entity.boss.dragon.phase.PhaseType;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnderDragonEntity.class)
public abstract class EnderDragonKineticMixin {
  @Unique private boolean plethora$controlled;

  // Dragons run phases instead of MobEntity.tickNewAi. Replace only server-side steering,
  // leaving the normal multipart updates, end crystals and boss fight intact.
  @WrapWithCondition(method = "tickMovement", at = @At(value = "INVOKE",
    target = "Lnet/minecraft/entity/boss/dragon/phase/Phase;serverTick()V"))
  private boolean plethora$tickPhase(Phase phase) {
    var control = (MobKineticControl) this;
    if (phase.getType() == PhaseType.DYING) control.setNeuralController(null);
    plethora$controlled = control.tickNeuralControl();
    return !plethora$controlled;
  }

  @WrapOperation(method = "tickMovement", at = @At(value = "INVOKE",
    target = "Lnet/minecraft/entity/boss/dragon/phase/Phase;getPathTarget()Lnet/minecraft/util/math/Vec3d;"))
  private Vec3d plethora$flightTarget(Phase phase, Operation<Vec3d> original) {
    return plethora$controlled ? null : original.call(phase);
  }

  // A computer-controlled dragon must not bulldoze blocks or hurt nearby entities.
  @Inject(method = {"launchLivingEntities", "damageLivingEntities"}, at = @At("HEAD"), cancellable = true)
  private void plethora$skipAttacks(CallbackInfo ci) {
    if (plethora$controlled) ci.cancel();
  }

  @Inject(method = "destroyBlocks", at = @At("HEAD"), cancellable = true)
  private void plethora$skipDestruction(CallbackInfoReturnable<Boolean> cir) {
    if (plethora$controlled) cir.setReturnValue(false);
  }
}
