package io.sc3.plethora.mixin.client;

import io.sc3.plethora.gameplay.registry.Registration.ModItems;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.HeadFeatureRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeadFeatureRenderer.class)
public class HeadFeatureRendererMixin {
  // MobNeuralInterfaceRenderer draws the visor in place of the flat item sprite.
  @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/entity/LivingEntity;FFFFFF)V",
    at = @At("HEAD"), cancellable = true)
  private void skipNeuralInterface(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                   LivingEntity entity, float limbAngle, float limbDistance, float tickDelta,
                   float animationProgress, float headYaw, float headPitch, CallbackInfo ci) {
    if (entity instanceof MobEntity && entity.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItems.NEURAL_INTERFACE)) {
      ci.cancel();
    }
  }
}
