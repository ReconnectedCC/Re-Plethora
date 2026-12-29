package io.sc3.plethora.integration.vanilla.method

import net.minecraft.entity.EquipmentSlot.HEAD
import net.minecraft.entity.ai.pathing.BirdNavigation
import net.minecraft.entity.ai.pathing.EntityNavigation
import net.minecraft.entity.ai.pathing.Path
import net.minecraft.entity.ai.pathing.SwimNavigation
import net.minecraft.entity.boss.dragon.EnderDragonEntity
import net.minecraft.entity.mob.GhastEntity
import net.minecraft.entity.mob.MobEntity
import net.minecraft.entity.mob.PhantomEntity
import net.minecraft.entity.mob.VexEntity
import net.minecraft.entity.passive.SquidEntity
import net.minecraft.registry.tag.FluidTags
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.ChunkSectionPos.getSectionCoord
import net.minecraft.util.math.Vec3d
import kotlin.math.atan2

sealed class NeuralMovement(mob: MobEntity) {
  val controller = mob.getEquippedStack(HEAD)
  abstract fun tick(mob: MobEntity): Boolean
}

// These mobs inherit ground navigation but normally fly or swim without using paths.
// Keep the computer's route separate so their own goals retain the original navigator.
class NeuralPath(mob: MobEntity, private val path: Path, private val target: Vec3d, speed: Double) : NeuralMovement(mob) {
  private val step = 0.2 * speed
  private var ticksLeft = TICKS_PER_NODE

  init {
    // The first node represents the starting cell.
    if (path.length > 1) path.next()
  }

  override fun tick(mob: MobEntity): Boolean {
    if (--ticksLeft <= 0) return false

    while (!path.isFinished) {
      // Use the exact relative destination for the last step, including fractional coordinates.
      val next = if (path.currentNodeIndex == path.length - 1) target else Vec3d.ofBottomCenter(path.currentNodePos)
      val delta = next.subtract(mob.pos)
      if (delta.lengthSquared() < 0.0004) {
        path.next()
        ticksLeft = TICKS_PER_NODE
        continue
      }

      val velocity = delta.normalize().multiply(minOf(delta.length(), step))
      if (!canEnter(mob, mob.pos.add(velocity))) return false
      // Squid travel uses velocity directly, then derives next tick's velocity from its swim vector.
      if (mob is SquidEntity) {
        mob.setSwimmingVector(velocity.x.toFloat(), velocity.y.toFloat(), velocity.z.toFloat())
      } else if (velocity.horizontalLengthSquared() > 1e-6) {
        mob.yaw = Math.toDegrees(atan2(-velocity.x, velocity.z)).toFloat()
        mob.headYaw = mob.yaw
        mob.bodyYaw = mob.yaw
      }
      mob.velocity = velocity
      return true
    }
    return false
  }

  companion object {
    private const val TICKS_PER_NODE = 40

    fun navigator(mob: MobEntity): EntityNavigation? = when (mob) {
      is GhastEntity, is PhantomEntity, is VexEntity -> BirdNavigation(mob, mob.world)
      is SquidEntity -> SwimNavigation(mob, mob.world)
      else -> null
    }

    fun findPath(mob: MobEntity, navigation: EntityNavigation, target: Vec3d): Path? {
      if (!canEnter(mob, target)) return null
      // A vex can hover with its feet inside the floor. Plan from its occupied cell.
      val y = if (mob is VexEntity) target.y + mob.height / 2 else target.y
      return navigation.findPathTo(target.x, y, target.z, 0)
    }

    private fun canEnter(mob: MobEntity, pos: Vec3d): Boolean {
      val block = BlockPos.ofFloored(pos)
      val world = mob.world
      if (!world.worldBorder.contains(block)) return false
      if (!world.chunkManager.isChunkLoaded(getSectionCoord(block.x), getSectionCoord(block.z))) return false
      if (mob is SquidEntity && !world.getFluidState(block).isIn(FluidTags.WATER)) return false
      return mob is VexEntity || world.isSpaceEmpty(mob, mob.boundingBox.offset(pos.subtract(mob.pos)))
    }

    @JvmStatic
    fun stop(mob: MobEntity) {
      when (mob) {
        // Cancel any pending MOVE_TO order. Otherwise the old flight resumes after the last node.
        is GhastEntity, is VexEntity -> mob.moveControl.strafeTo(0f, 0f)
        is EnderDragonEntity -> mob.yawAcceleration = 0f
        is PhantomEntity -> Unit // Its move control ignores MOVE_TO and steers toward a circling target.
        is SquidEntity -> mob.setSwimmingVector(0f, 0f, 0f)
        else -> return
      }
      mob.velocity = Vec3d.ZERO
    }
  }
}
