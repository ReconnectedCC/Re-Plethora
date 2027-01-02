package io.sc3.plethora.mixin;

import io.sc3.plethora.gameplay.registry.Registration;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.TadpoleEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(TadpoleEntity.class)
public abstract class TadpoleEntityMixin {
  @ModifyArg(
    method = "growUp",
    at = @At(value = "INVOKE",
      target = "Lnet/minecraft/server/world/ServerWorld;spawnEntityAndPassengers(Lnet/minecraft/entity/Entity;)V")
  )
  private Entity plethora$keepNeuralInterface(Entity entity) {
    TadpoleEntity tadpole = (TadpoleEntity) (Object) this;
    ItemStack head = tadpole.getEquippedStack(EquipmentSlot.HEAD);

    if (head.isOf(Registration.ModItems.NEURAL_INTERFACE) && entity instanceof MobEntity frog) {
      frog.equipStack(EquipmentSlot.HEAD, head.copy());
      frog.setEquipmentDropChance(EquipmentSlot.HEAD, 2f);
      frog.setPersistent();
      tadpole.equipStack(EquipmentSlot.HEAD, ItemStack.EMPTY);
    }
    return entity;
  }
}
