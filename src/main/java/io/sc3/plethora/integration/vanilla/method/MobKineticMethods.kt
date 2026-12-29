package io.sc3.plethora.integration.vanilla.method

import dan200.computercraft.api.lua.IArguments
import dan200.computercraft.api.lua.LuaException
import io.sc3.plethora.Plethora.config
import io.sc3.plethora.api.method.ArgumentExt.assertDoubleBetween
import io.sc3.plethora.api.method.ContextKeys.ORIGIN
import io.sc3.plethora.api.method.FutureMethodResult
import io.sc3.plethora.api.method.IUnbakedContext
import io.sc3.plethora.api.module.IModuleContainer
import io.sc3.plethora.api.module.SubtargetedModuleMethod
import io.sc3.plethora.gameplay.registry.PlethoraModules.KINETIC_M
import io.sc3.plethora.gameplay.registry.Registration.ModItems.NEURAL_INTERFACE
import net.minecraft.entity.EquipmentSlot.HEAD
import net.minecraft.entity.boss.dragon.EnderDragonEntity
import net.minecraft.entity.mob.MobEntity
import net.minecraft.entity.mob.ShulkerEntity
import net.minecraft.item.ItemStack
import kotlin.math.ceil
import kotlin.math.sqrt

interface MobKineticControl {
  fun setNeuralController(stack: ItemStack?)
  fun startNeuralPath(path: NeuralMovement)
  fun tickNeuralControl(): Boolean
  fun hasNeuralPath(): Boolean
}

object MobKineticMethods {
  private const val PATH_NODE_COST = 5.0

  val DISABLE_AI = SubtargetedModuleMethod.of(
    "disableAI", KINETIC_M, MobEntity::class.java,
    "function() -- Suspend the mob's own AI, allowing walk and look to control it."
  ) { unbaked, _ ->
    val mob = unbaked.mob()
    (mob as MobKineticControl).setNeuralController(mob.getEquippedStack(HEAD))
    FutureMethodResult.empty()
  }

  val ENABLE_AI = SubtargetedModuleMethod.of(
    "enableAI", KINETIC_M, MobEntity::class.java,
    "function() -- Restore the mob's own AI."
  ) { unbaked, _ ->
    release(unbaked.mob())
    FutureMethodResult.empty()
  }

  @JvmStatic
  fun release(mob: MobEntity) {
    (mob as MobKineticControl).setNeuralController(null)
  }

  val IS_WALKING = SubtargetedModuleMethod.of(
    "isWalking", KINETIC_M, MobEntity::class.java,
    "function():boolean -- Whether the mob is currently following a path."
  ) { unbaked, _ ->
    val mob = unbaked.mob()
    val following = (mob as MobKineticControl).hasNeuralPath() || !mob.navigation.isIdle
    FutureMethodResult.result(!mob.hasVehicle() && following)
  }

  val WALK = SubtargetedModuleMethod.of(
    "walk", KINETIC_M, MobEntity::class.java,
    "function(x:number, y:number, z:number, [speed:number]):boolean, string|nil -- " +
      "Move by a relative offset. Dragons fly and shulkers teleport by whole blocks.",
    ::walk
  )

  private fun walk(unbaked: IUnbakedContext<IModuleContainer>, args: IArguments): FutureMethodResult {
    val kinetic = config.kinetic
    val range = kinetic.walkRange
    val x = args.assertDoubleBetween(0, -range, range, "X coordinate out of bounds (%s)")
    val y = args.assertDoubleBetween(1, -range, range, "Y coordinate out of bounds (%s)")
    val z = args.assertDoubleBetween(2, -range, range, "Z coordinate out of bounds (%s)")
    val speed = assertDoubleBetween(args.optFiniteDouble(3, 1.0), 1.0, kinetic.walkSpeed, "Speed out of bounds (%s)")

    val distance = sqrt(x * x + y * y + z * z)
    val cost = distance * kinetic.walkCost
    return unbaked.costHandler.await(cost) {
      val mob = unbaked.mob()
      // A passenger's navigation may actually belong to its mount.
      if (mob.isAiDisabled || mob.hasVehicle() || mob.controllingPassenger != null) {
        return@await FutureMethodResult.failure("Cannot move this mob")
      }

      val target = mob.pos.add(x, y, z)

      // Shulkers and dragons do not use navigation nodes. Charge per block of direct travel
      // after validating the destination, before changing position or replacing a flight.
      fun moveDirectly(move: () -> Unit): FutureMethodResult {
        val blocks = ceil(distance).coerceAtLeast(1.0)
        if (!unbaked.costHandler.consume(blocks * PATH_NODE_COST * speed)) {
          return FutureMethodResult.failure("Insufficient energy")
        }
        move()
        return FutureMethodResult.result(true)
      }

      if (mob is ShulkerEntity) {
        if (x % 1 != 0.0 || y % 1 != 0.0 || z % 1 != 0.0) {
          return@await FutureMethodResult.failure("Shulkers require whole-block offsets")
        }
        val teleport = ShulkerTeleport.find(mob, target)
          ?: return@await FutureMethodResult.failure("No valid attachment at destination")
        return@await moveDirectly(teleport::teleport)
      }

      if (mob is EnderDragonEntity) {
        val flight = DragonFlight.find(mob, target, speed)
          ?: return@await FutureMethodResult.failure("No path exists")
        return@await moveDirectly { (mob as MobKineticControl).startNeuralPath(flight) }
      }

      val navigator = NeuralPath.navigator(mob)
      val path = if (navigator != null) {
        NeuralPath.findPath(mob, navigator, target)
      } else {
        mob.navigation.findPathTo(target.x, target.y, target.z, 0)
      }
      if (path == null || path.length == 0 || !path.reachesTarget()) {
        return@await FutureMethodResult.failure("No path exists")
      }
      if (!unbaked.costHandler.consume(path.length * PATH_NODE_COST * speed)) {
        return@await FutureMethodResult.failure("Insufficient energy")
      }
      if (navigator != null) {
        (mob as MobKineticControl).startNeuralPath(NeuralPath(mob, path, target, speed))
        FutureMethodResult.result(true)
      } else {
        FutureMethodResult.result(mob.navigation.startMovingAlong(path, speed))
      }
    }
  }

  private fun IUnbakedContext<IModuleContainer>.mob(): MobEntity {
    val mob = bake().getContext(ORIGIN, MobEntity::class.java)
    if (mob == null || !mob.getEquippedStack(HEAD).isOf(NEURAL_INTERFACE)) {
      throw LuaException("No neural interface attached to a mob")
    }
    return mob
  }
}
