package io.sc3.plethora.mixin;

import io.sc3.plethora.gameplay.neural.NeuralConnectorItem;
import io.sc3.plethora.gameplay.neural.NeuralInterfaceItem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonPart;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityInteractMixin {
  @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
  private void plethora$useNeuralItemFirst(Entity entity, Hand hand, CallbackInfoReturnable<ActionResult> cir) {
    PlayerEntity player = (PlayerEntity) (Object) this;
    ItemStack stack = player.getStackInHand(hand);
    Item item = stack.getItem();
    if (!(item instanceof NeuralInterfaceItem || item instanceof NeuralConnectorItem)) return;

    Entity target = entity instanceof EnderDragonPart part ? part.owner : entity;
    if (!(target instanceof LivingEntity living)) return;

    ActionResult result = item.useOnEntity(stack, player, living, hand);
    if (result != ActionResult.PASS) cir.setReturnValue(result);
  }
}
