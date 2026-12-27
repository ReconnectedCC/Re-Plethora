package io.sc3.plethora.integration.ledger

import com.github.quiltservertools.ledger.Ledger.api
import com.github.quiltservertools.ledger.actions.ActionType
import com.github.quiltservertools.ledger.actionutils.ActionFactory.blockBreakAction
import com.github.quiltservertools.ledger.utility.Sources
import net.minecraft.block.BlockState
import net.minecraft.block.entity.BlockEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.util.math.BlockPos
import net.minecraft.world.World

object LedgerIntegration {
  fun logBlockBreakActionFire(world: World, position: BlockPos, prevBlockState: BlockState, player: PlayerEntity, prevBlockEntity: BlockEntity?, removeBlock: Boolean) {
    val laserBreak: ActionType = blockBreakAction(world, position, prevBlockState, player, prevBlockEntity, Sources.FIRE)
    if (removeBlock) {
      api.logAction(laserBreak)
    }
  }
  fun logBlockBreakActionPlayer(world: World, position: BlockPos, prevBlockState: BlockState, player: PlayerEntity, prevBlockEntity: BlockEntity?, removeBlock: Boolean) {
    val laserBreak: ActionType = blockBreakAction(world, position, prevBlockState, player, prevBlockEntity, Sources.PLAYER)
    if (removeBlock) {
      api.logAction(laserBreak)
    }
  }
}
