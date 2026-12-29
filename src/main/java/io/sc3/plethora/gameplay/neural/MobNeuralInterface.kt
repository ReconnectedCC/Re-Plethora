package io.sc3.plethora.gameplay.neural

import com.mojang.authlib.GameProfile
import eu.pb4.common.protection.api.CommonProtection
import io.sc3.plethora.gameplay.registry.Registration.ModItems.NEURAL_CONNECTOR
import io.sc3.plethora.gameplay.registry.Registration.ModItems.NEURAL_INTERFACE
import io.sc3.plethora.integration.vanilla.method.MobKineticMethods
import io.sc3.plethora.util.PlayerHelpers
import net.fabricmc.fabric.api.event.player.UseEntityCallback
import net.minecraft.component.DataComponentTypes.CUSTOM_DATA
import net.minecraft.component.type.NbtComponent
import net.minecraft.entity.EquipmentSlot.HEAD
import net.minecraft.entity.Tameable
import net.minecraft.entity.boss.dragon.EnderDragonPart
import net.minecraft.entity.mob.MobEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.item.ItemStack
import net.minecraft.util.ActionResult

object MobNeuralInterface {
  @JvmStatic
  fun registerEvents() {
    // Handle the click before vanilla can mount a horse, trade with a villager, etc.
    UseEntityCallback.EVENT.register { player, world, hand, hit, _ ->
      val target = (hit as? EnderDragonPart)?.owner ?: hit as? MobEntity ?: return@register ActionResult.PASS
      if (!target.isAlive || player.isSpectator) return@register ActionResult.PASS

      val held = player.getStackInHand(hand)
      val head = target.getEquippedStack(HEAD)
      val equip = held.isOf(NEURAL_INTERFACE)
      if (equip) {
        // Passing here lets Trinkets equip the interface on the player instead.
        if (held.count != 1 || !head.isEmpty || target.isBaby) return@register ActionResult.CONSUME
      } else if (!held.isOf(NEURAL_CONNECTOR) || !head.isOf(NEURAL_INTERFACE)) {
        return@register ActionResult.PASS
      }

      if (!world.isClient) {
        if (!canAccess(player, target, head)) return@register ActionResult.FAIL
        if (equip) {
          val stack = held.copy()
          NeuralComputerHandler.clearInstance(stack)
          NbtComponent.set(CUSTOM_DATA, stack) { PlayerHelpers.writeProfile(it, player.gameProfile) }
          target.equipStack(HEAD, stack)
          target.setEquipmentDropChance(HEAD, 2f)
          target.setPersistent()
          if (!player.abilities.creativeMode) held.decrement(1)
        } else {
          NeuralConnectorItem.open(player, target, head, null)
        }
      }
      ActionResult.success(world.isClient)
    }
  }

  @JvmStatic
  fun getInstaller(head: ItemStack): GameProfile? =
    head.get(CUSTOM_DATA)?.copyNbt()?.let(PlayerHelpers::readProfile)

  @JvmStatic
  fun tick(mob: MobEntity, head: ItemStack) {
    // An untamed animal may have acquired an owner since installation.
    val owner = (mob as? Tameable)?.ownerUuid
    if (owner != null && getInstaller(head)?.id != owner) {
      MobKineticMethods.release(mob)
      mob.equipStack(HEAD, ItemStack.EMPTY)
      mob.setEquipmentDropChance(HEAD, MobEntity.DEFAULT_DROP_CHANCE)
      NeuralComputerHandler.clearInstance(head)
      mob.dropStack(head)
      return
    }

    NeuralInterfaceItem.onUpdate(head, null, mob)
  }

  fun canAccess(player: PlayerEntity, mob: MobEntity, head: ItemStack): Boolean {
    if (!player.isAlive || player.isSpectator || player.world !== mob.world) return false
    if (mob.boundingBox.squaredMagnitude(player.eyePos) > 64.0) return false

    // The computer can act on behalf of its installer. Only they may program it.
    val owner = (mob as? Tameable)?.ownerUuid
    if (owner != null && owner != player.uuid) return false
    val installer = getInstaller(head)
    if (installer != null && installer.id != player.uuid) return false
    return CommonProtection.canInteractEntity(player.world, mob, player.gameProfile, player)
  }
}
