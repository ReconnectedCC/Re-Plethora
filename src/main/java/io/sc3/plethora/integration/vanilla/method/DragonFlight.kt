package io.sc3.plethora.integration.vanilla.method

import net.minecraft.entity.MovementType
import net.minecraft.entity.boss.dragon.EnderDragonEntity
import net.minecraft.entity.boss.dragon.phase.PhaseType
import net.minecraft.entity.mob.MobEntity
import net.minecraft.util.math.Box
import net.minecraft.util.math.ChunkSectionPos.getSectionCoord
import net.minecraft.util.math.MathHelper
import net.minecraft.util.math.Vec3d
import kotlin.math.atan2

class DragonFlight private constructor(
  dragon: EnderDragonEntity,
  private val target: Vec3d,
  private val step: Double
) : NeuralMovement(dragon) {
  override fun tick(mob: MobEntity): Boolean {
    val delta = target.subtract(mob.pos)
    val distance = delta.length()
    if (distance < 1e-6) return false
    val velocity = delta.multiply(minOf(1.0, step / distance))
    // Dragons normally ignore collisions and destroy blocks. Check the entire next step.
    if (!clear(mob, mob.boundingBox.stretch(velocity))) return false
    if (velocity.horizontalLengthSquared() > 1e-6) {
      // The dragon model faces the opposite way to other mobs.
      val yaw = Math.toDegrees(atan2(velocity.x, -velocity.z)).toFloat()
      mob.yaw = MathHelper.stepUnwrappedAngleTowards(mob.yaw, yaw, 15f)
    }
    mob.velocity = velocity
    mob.move(MovementType.SELF, velocity)
    return distance > step
  }

  companion object {
    fun find(dragon: EnderDragonEntity, target: Vec3d, speed: Double): DragonFlight? {
      if (dragon.phaseManager.current.type == PhaseType.DYING) return null
      if (!clear(dragon, dragon.boundingBox.offset(target.subtract(dragon.pos)))) return null
      return DragonFlight(dragon, target, 0.2 * speed)
    }

    private fun clear(mob: MobEntity, box: Box): Boolean {
      val world = mob.world
      if (box.minY < world.bottomY || box.maxY > world.topY || !world.worldBorder.contains(box)) return false
      for (x in getSectionCoord(box.minX)..getSectionCoord(box.maxX)) {
        for (z in getSectionCoord(box.minZ)..getSectionCoord(box.maxZ)) {
          if (!world.chunkManager.isChunkLoaded(x, z)) return false
        }
      }
      return world.isSpaceEmpty(mob, box)
    }
  }
}
