package io.sc3.plethora.mixin;

import dan200.computercraft.shared.ModRegistry;
import dan200.computercraft.shared.util.NonNegativeId;
import io.sc3.plethora.gameplay.neural.NeuralInterfaceItem;
import io.sc3.plethora.gameplay.registry.Registration;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.Bucketable;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Bucketable.class)
public interface BucketableMixin {
  @Inject(
    method = "copyDataToStack(Lnet/minecraft/entity/mob/MobEntity;Lnet/minecraft/item/ItemStack;)V",
    at = @At("TAIL")
  )
  private static void plethora$save(MobEntity entity, ItemStack stack, CallbackInfo ci) {
    ItemStack head = entity.getEquippedStack(EquipmentSlot.HEAD);
    if (!head.isOf(Registration.ModItems.NEURAL_INTERFACE)) return;

    NbtComponent.set(DataComponentTypes.BUCKET_ENTITY_DATA, stack,
      nbt -> nbt.put("PlethoraNeuralInterface", head.encode(entity.getRegistryManager())));
    if (head.getItem() instanceof NeuralInterfaceItem neural) {
      int id = neural.getComputerID(head);
      if (id >= 0) {
        stack.set(ModRegistry.DataComponents.COMPUTER_ID.get(), NonNegativeId.of(id));
      }
    }
  }

  @Inject(
    method = "copyDataFromNbt(Lnet/minecraft/entity/mob/MobEntity;Lnet/minecraft/nbt/NbtCompound;)V",
    at = @At("TAIL")
  )
  private static void plethora$load(MobEntity entity, NbtCompound nbt, CallbackInfo ci) {
    if (!nbt.contains("PlethoraNeuralInterface")) return;

    ItemStack.fromNbt(entity.getRegistryManager(), nbt.get("PlethoraNeuralInterface")).ifPresent(stack -> {
      entity.equipStack(EquipmentSlot.HEAD, stack);
      entity.setEquipmentDropChance(EquipmentSlot.HEAD, 2f);
      entity.setPersistent();
    });
  }
}
