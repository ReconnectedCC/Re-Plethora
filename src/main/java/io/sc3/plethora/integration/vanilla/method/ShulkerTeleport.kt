package io.sc3.plethora.integration.vanilla.method

import eu.pb4.common.protection.api.CommonProtection
import net.minecraft.entity.mob.ShulkerEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.server.world.ServerWorld
import net.minecraft.sound.SoundEvents
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.ChunkPos
import net.minecraft.util.math.Direction
import net.minecraft.util.math.Vec3d
import net.minecraft.util.shape.VoxelShapes
import net.minecraft.world.event.GameEvent
import kotlin.math.ceil

class ShulkerTeleport private constructor (
  private val mob: ShulkerEntity,
  private val target: Vec3d,
  private val face: Direction
) {
  fun teleport() {
    val origin = mob.blockPos
    mob.navigation.stop()
    mob.setAttachedFace(face)
    mob.playSound(SoundEvents.ENTITY_SHULKER_TELEPORT, 1f, 1f)
    // ShulkerEntity.setPosition closes the shell and handles client interpolation.
    mob.setPosition(target)
    mob.world.emitGameEvent(mob, GameEvent.TELEPORT, origin)
    mob.target = null
  }

  companion object {
    fun find(mob: ShulkerEntity, target: Vec3d, player: PlayerEntity): ShulkerTeleport? {
      val world = mob.world as? ServerWorld ?: return null
      val pos = BlockPos.ofFloored(target)
      if (!mob.isAlive || mob.hasPassengers() || target != Vec3d.ofBottomCenter(pos)) return null
      if (pos.y <= world.bottomY || !world.isInBuildLimit(pos) || !world.worldBorder.contains(pos)) return null

      // canStay reads the support block and checks clearance for the fully open shell.
      // Check the surrounding chunks first so a teleport never loads terrain.
      val radius = maxOf(1, ceil(2 * mob.scale).toInt() - 1)
      val chunks = ChunkPos.stream(ChunkPos(pos.add(-radius, 0, -radius)), ChunkPos(pos.add(radius, 0, radius)))
      if (chunks.anyMatch { !world.chunkManager.isChunkLoaded(it.x, it.z) } || !world.isAir(pos)) return null

      for (side in Direction.entries) {
        if (!mob.canStay(pos, side)) continue
        val support = pos.offset(side)
        if (!world.canPlayerModifyAt(player, support) ||
          !CommonProtection.canInteractBlock(world, support, player.gameProfile, player)) continue
        // canStay checks from the block corner. A scaled shulker is centered in the block.
        val open = ShulkerEntity.calculateBoundingBox(mob.scale, side.opposite, 1f)
          .offset(target.x - mob.width / 2, target.y, target.z - mob.width / 2)
        if (open.minY < world.bottomY || open.maxY > world.topY) continue
        // Shulkers are solid. Require placement rights for the whole shell, including its open lid.
        val allowed = BlockPos.stream(open.contract(1e-6)).allMatch {
          world.canPlayerModifyAt(player, it) && CommonProtection.canPlaceBlock(world, it, player.gameProfile, player)
        }
        if (!allowed) continue
        if (mob.scale != 1f && !world.isSpaceEmpty(mob, open)) continue
        // Vanilla collision checks allow overlap with players and other living entities.
        if (!world.doesNotIntersectEntities(mob, VoxelShapes.cuboid(open))) continue
        return ShulkerTeleport(mob, target, side)
      }
      return null
    }
  }
}
