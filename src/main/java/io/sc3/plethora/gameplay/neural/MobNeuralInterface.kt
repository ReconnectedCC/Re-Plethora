package io.sc3.plethora.gameplay.neural

import com.mojang.authlib.GameProfile
import eu.pb4.common.protection.api.CommonProtection
import io.sc3.plethora.Plethora.config
import io.sc3.plethora.integration.vanilla.method.MobKineticMethods
import io.sc3.plethora.util.PlayerHelpers
import net.minecraft.component.DataComponentTypes.CUSTOM_DATA
import net.minecraft.entity.EquipmentSlot.HEAD
import net.minecraft.entity.Tameable
import net.minecraft.entity.mob.MobEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.item.ItemStack
import net.minecraft.registry.Registries

object MobNeuralInterface {

  @JvmStatic
  fun isDenied(mob: MobEntity): Boolean =
    Registries.ENTITY_TYPE.getId(mob.type).toString() in config.neuralInterface.mobDenylist

  @JvmStatic
  fun getInstaller(head: ItemStack): GameProfile? =
    head.get(CUSTOM_DATA)?.copyNbt()?.let(PlayerHelpers::readProfile)

  @JvmStatic
  fun tick(mob: MobEntity, head: ItemStack) {
    // The server's denylist or the mob's owner may have changed since installation.
    val owner = (mob as? Tameable)?.ownerUuid
    if (isDenied(mob) || (owner != null && getInstaller(head)?.id != owner)) {
      MobKineticMethods.release(mob)
      val computer = NeuralComputerHandler.tryGetServer(head, mob)
      if (computer?.entity?.get() === mob) computer.shutdown()
      mob.equipStack(HEAD, ItemStack.EMPTY)
      mob.setEquipmentDropChance(HEAD, 1f) //Always drop an NI if equipped
      NeuralComputerHandler.clearInstance(head)
      mob.dropStack(head)
      return
    }

    NeuralInterfaceItem.onUpdate(head, null, mob)
  }
  @JvmStatic
  fun canAccess(player: PlayerEntity, mob: MobEntity, head: ItemStack): Boolean {
    if (player.hasPermissionLevel(4)) return true
    if (isDenied(mob)) return false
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
