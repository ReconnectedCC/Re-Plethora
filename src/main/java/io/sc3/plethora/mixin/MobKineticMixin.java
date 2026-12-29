package io.sc3.plethora.mixin;

import io.sc3.plethora.gameplay.registry.Registration;
import io.sc3.plethora.integration.vanilla.method.MobKineticControl;
import io.sc3.plethora.integration.vanilla.method.NeuralMovement;
import io.sc3.plethora.integration.vanilla.method.NeuralPath;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.control.JumpControl;
import net.minecraft.entity.ai.control.MoveControl;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PhantomEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.passive.RabbitEntity;
import net.minecraft.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEntity.class)
public abstract class MobKineticMixin implements MobKineticControl {
  @Shadow protected EntityNavigation navigation;
  @Shadow protected MoveControl moveControl;
  @Shadow protected JumpControl jumpControl;

  @Unique @Nullable private ItemStack plethora$controller;
  @Unique @Nullable private NeuralMovement plethora$path;

  @Override
  public void startNeuralPath(NeuralMovement path) {
    navigation.stop();
    plethora$path = path;
  }

  @Override
  public boolean hasNeuralPath() {
    return plethora$path != null;
  }

  @Override
  public void setNeuralController(@Nullable ItemStack stack) {
    if (plethora$controller == stack && (stack != null || plethora$path == null)) return;
    if (stack != null || plethora$path != null) NeuralPath.stop((MobEntity) (Object) this);
    plethora$path = null;
    plethora$controller = stack;
    navigation.stop();
  }

  @Override
  public boolean tickNeuralControl() {
    if (plethora$controller == null && plethora$path == null) return false;

    var mob = (MobEntity) (Object) this;
    var controller = plethora$path == null ? plethora$controller : plethora$path.getController();
    if (mob.getEquippedStack(EquipmentSlot.HEAD) != controller
        || !controller.isOf(Registration.ModItems.NEURAL_INTERFACE)) {
      setNeuralController(null);
      return false;
    }

    if (plethora$path != null) {
      if (mob.hasVehicle() || mob.getControllingPassenger() != null || !plethora$path.tick(mob)) {
        NeuralPath.stop(mob);
        plethora$path = null;
      }
      return true;
    }

    if (mob instanceof EnderDragonEntity) {
      NeuralPath.stop(mob);
      return true;
    }

    // Vanilla NoAI would also disable path following. Skip the goal selectors,
    // brain and look control while still processing the computer's walk orders.
    navigation.tick();
    // Rabbits schedule hops in mobTick. Slimes normally get their heading from a goal.
    if (mob instanceof RabbitEntity rabbit && rabbit.getTarget() == null) rabbit.mobTick();
    if (moveControl instanceof SlimeEntity.SlimeMoveControl slime) {
      float yaw = mob.getYaw();
      if (moveControl.isMoving()) {
        double dx = moveControl.getTargetX() - mob.getX();
        double dz = moveControl.getTargetZ() - mob.getZ();
        yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
      }
      slime.look(yaw, false);
    }
    // A phantom keeps flying towards its own target even with its goals suspended.
    if (!(mob instanceof PhantomEntity)) moveControl.tick();
    jumpControl.tick();
    return true;
  }

  @Inject(method = "tickNewAi", at = @At("HEAD"), cancellable = true)
  private void plethora$tickControlledMob(CallbackInfo ci) {
    if (tickNeuralControl()) ci.cancel();
  }
}
