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
import io.sc3.plethora.gameplay.modules.kinetic.KineticMethods
import io.sc3.plethora.gameplay.neural.MobNeuralInterface
import io.sc3.plethora.gameplay.registry.PlethoraModules.KINETIC_M
import io.sc3.plethora.gameplay.registry.Registration.ModItems.NEURAL_INTERFACE
import net.minecraft.entity.EquipmentSlot.HEAD
import net.minecraft.entity.ai.RangedAttackMob
import net.minecraft.entity.boss.dragon.EnderDragonEntity
import net.minecraft.entity.decoration.ArmorStandEntity
import net.minecraft.entity.mob.CreeperEntity
import net.minecraft.entity.mob.EndermanEntity
import net.minecraft.entity.mob.MobEntity
import net.minecraft.entity.mob.ShulkerEntity
import net.minecraft.item.ItemStack
import net.minecraft.util.math.Vec3d
import kotlin.math.ceil
import kotlin.math.sqrt

interface MobKineticControl {
  fun setNeuralController(stack: ItemStack?)
  fun startNeuralPath(path: NeuralPath)
  fun hasNeuralPath(): Boolean
}

object MobKineticMethods {
  private const val PATH_NODE_COST = 5.0

  val DISABLE_AI = SubtargetedModuleMethod.of(
    "disableAI", KINETIC_M, MobEntity::class.java,
    "function() -- Suspend the mob's own AI, allowing walk and look to control it."
  ) { unbaked, _ ->
    val mob = unbaked.mob<MobEntity>()
    (mob as MobKineticControl).setNeuralController(mob.getEquippedStack(HEAD))
    FutureMethodResult.empty()
  }

  val ENABLE_AI = SubtargetedModuleMethod.of(
    "enableAI", KINETIC_M, MobEntity::class.java,
    "function() -- Restore the mob's own AI."
  ) { unbaked, _ ->
    release(unbaked.mob<MobEntity>())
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
    val mob = unbaked.mob<MobEntity>()
    val following = (mob as MobKineticControl).hasNeuralPath() || !mob.navigation.isIdle
    FutureMethodResult.result(!mob.hasVehicle() && following)
  }

  val WALK = SubtargetedModuleMethod.of(
    "walk", KINETIC_M, MobEntity::class.java,
    "function(x:number, y:number, z:number, [speed:number]):boolean, string|nil -- " +
      "Walk relative to the mob at the given speed multiplier (default 1). Shulkers teleport by whole blocks.",
    ::walk
  )

  val SHOOT = SubtargetedModuleMethod.of(
    "shoot", KINETIC_M, RangedAttackMob::class.java,
    "function(x:integer, y:integer, z:integer):boolean, string|nil -- Teleport relative to the shulker.",
    ::shoot
  )


  val SHULKER_TELEPORT = SubtargetedModuleMethod.of(
    "teleport", KINETIC_M, ShulkerEntity::class.java,
    "function(x:integer, y:integer, z:integer):boolean, string|nil -- Teleport relative to the shulker.",
    ::shulkerTeleport
  )

  val ENDERMAN_TELEPORT = SubtargetedModuleMethod.of(
    "teleport", KINETIC_M, EndermanEntity::class.java,
    "function(x:number, y:number, z:number):boolean, string|nil -- Teleport relative to the enderman.",
    ::endermanTeleport
  )

  val CREEPER_IGNITE = SubtargetedModuleMethod.of(
    "ignite", KINETIC_M, CreeperEntity::class.java,
    "function() -- Ignite this creeper."
  ) { unbaked, _ ->
    val mob = unbaked.mob<CreeperEntity>()
    mob.ignite()
    FutureMethodResult.empty()
  }

  private fun shoot(unbaked: IUnbakedContext<IModuleContainer>, args: IArguments): FutureMethodResult {
    val mob = unbaked.mob<MobEntity>()
    val yaw = mob.headYaw
    val pitch = mob.pitch
    val direction = Vec3d.fromPolar(pitch, yaw)
    val aim = mob.eyePos.add(direction.multiply(10.0))
    val power = assertDoubleBetween(args.optFiniteDouble(2, 1.0), 0.0, 1.0, "Power out of bounds (%s)").toFloat()

    if (mob !is RangedAttackMob) return FutureMethodResult.failure("Mob does not feature a ranged attack")
    return unbaked.costHandler.await(power * config.kinetic.rangedCost) {
      val dummy = ArmorStandEntity(mob.world, aim.x, aim.y, aim.z)
      dummy.setPosition(aim.x, aim.y - dummy.height / 3.0, aim.z)

      mob.yaw = yaw
      mob.pitch = pitch
      mob.setHeadYaw(yaw)
      mob.setBodyYaw(yaw)
      if (!unbaked.costHandler.consume(config.kinetic.rangedCost * power)) {
        return@await FutureMethodResult.failure("Insufficient energy")
      }
      (mob as RangedAttackMob).shootAt(dummy, 1.0f)
      dummy.discard()
      FutureMethodResult.result(true)
    }
  }

  private fun endermanTeleport(unbaked: IUnbakedContext<IModuleContainer>, args: IArguments): FutureMethodResult {
    val range = config.kinetic.walkRange
    val x = args.assertDoubleBetween(0, -range, range, "X coordinate out of bounds (%s)")
    val y = args.assertDoubleBetween(1, -range, range, "Y coordinate out of bounds (%s)")
    val z = args.assertDoubleBetween(2, -range, range, "Z coordinate out of bounds (%s)")
    val distance = Vec3d(x, y, z).length()

    return unbaked.costHandler.await(distance * config.kinetic.walkCost) {
      val mob = unbaked.mob<EndermanEntity>()
      if (mob.isAiDisabled || mob.hasVehicle() || mob.controllingPassenger != null) {
        return@await FutureMethodResult.failure("Cannot move this mob")
      }
      if (!unbaked.costHandler.consume(ceil(distance).coerceAtLeast(1.0) * PATH_NODE_COST)) {
        return@await FutureMethodResult.failure("Insufficient energy")
      }
      val moved = mob.teleport(mob.x + x, mob.y + y, mob.z + z, true)
      if (moved) FutureMethodResult.result(true)
      else FutureMethodResult.failure("Cannot teleport there")
    }
  }

  private fun shulkerTeleport(unbaked: IUnbakedContext<IModuleContainer>, args: IArguments): FutureMethodResult {
    val kinetic = config.kinetic
    val range = kinetic.walkRange.toInt()
    val x = args.getInt(0)
    val y = args.getInt(1)
    val z = args.getInt(2)
    if (listOf(x, y, z).any { it !in -range..range }) throw LuaException("Offset out of bounds")
    val distance = Vec3d(x.toDouble(), y.toDouble(), z.toDouble()).length()

    return unbaked.costHandler.await(distance * kinetic.walkCost) {
      val mob = unbaked.mob<ShulkerEntity>()
      if (mob.isAiDisabled || mob.hasVehicle() || mob.controllingPassenger != null) {
        return@await FutureMethodResult.failure("Cannot move this mob")
      }

      val target = mob.pos.add(x.toDouble(), y.toDouble(), z.toDouble())
      val player = KineticMethods.getPlayer(KineticMethods.getContext(unbaked)).player
      val teleport = ShulkerTeleport.find(mob, target, player)
        ?: return@await FutureMethodResult.failure("No valid attachment at destination")
      if (!unbaked.costHandler.consume(ceil(distance).coerceAtLeast(1.0) * PATH_NODE_COST)) {
        return@await FutureMethodResult.failure("Insufficient energy")
      }
      teleport.teleport()
      FutureMethodResult.result(true)
    }
  }

  private fun walk(unbaked: IUnbakedContext<IModuleContainer>, args: IArguments): FutureMethodResult {
    val kinetic = config.kinetic
    val range = kinetic.walkRange
    val x = args.assertDoubleBetween(0, -range, range, "X coordinate out of bounds (%s)")
    val y = args.assertDoubleBetween(1, -range, range, "Y coordinate out of bounds (%s)")
    val z = args.assertDoubleBetween(2, -range, range, "Z coordinate out of bounds (%s)")
    val speed = assertDoubleBetween(args.optFiniteDouble(3, 1.0), 1.0, kinetic.walkSpeed, "Speed out of bounds (%s)")
    val mob = unbaked.mob<MobEntity>()
    if (mob is EnderDragonEntity || mob is ShulkerEntity) {
      return FutureMethodResult.failure("This mob does not follow paths")
    }
    // A passenger's navigation may actually belong to its mount.
    if (mob.isAiDisabled || mob.hasVehicle() || mob.controllingPassenger != null) {
      return FutureMethodResult.failure("Cannot move this mob")
    }
    val distance = sqrt(x * x + y * y + z * z)
    return unbaked.costHandler.await(distance * kinetic.walkCost) {
      val target = mob.pos.add(x, y, z)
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

  private inline fun <reified T : MobEntity> IUnbakedContext<IModuleContainer>.mob(): T {
    val mob = bake().getContext(ORIGIN, T::class.java)
    if (mob == null || !mob.getEquippedStack(HEAD).isOf(NEURAL_INTERFACE)) {
      throw LuaException("No neural interface attached to a mob")
    }
    if (MobNeuralInterface.isDenied(mob)) throw LuaException("Cannot control this mob")
    return mob
  }
}
