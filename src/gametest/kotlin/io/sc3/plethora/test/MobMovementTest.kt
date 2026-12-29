package io.sc3.plethora.test

import dan200.computercraft.api.filesystem.MountConstants.WRITE_OPTIONS
import io.sc3.plethora.gameplay.neural.NeuralComputerHandler
import io.sc3.plethora.gameplay.neural.NeuralHelpers
import io.sc3.plethora.gameplay.registry.Registration.ModItems.KINETIC_MODULE
import io.sc3.plethora.gameplay.registry.Registration.ModItems.NEURAL_INTERFACE
import io.sc3.plethora.integration.vanilla.method.MobKineticControl
import net.fabricmc.fabric.api.event.player.UseEntityCallback
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest
import net.minecraft.block.Blocks
import net.minecraft.component.DataComponentTypes.CUSTOM_DATA
import net.minecraft.component.type.NbtComponent
import net.minecraft.entity.EntityType
import net.minecraft.entity.EquipmentSlot.HEAD
import net.minecraft.entity.boss.dragon.EnderDragonEntity
import net.minecraft.entity.boss.dragon.phase.PhaseType
import net.minecraft.entity.mob.MobEntity
import net.minecraft.entity.passive.BatEntity
import net.minecraft.inventory.Inventories
import net.minecraft.item.ItemStack
import net.minecraft.registry.Registries
import net.minecraft.test.CustomTestProvider
import net.minecraft.test.GameTest
import net.minecraft.test.TestContext
import net.minecraft.test.TestFunction
import net.minecraft.util.Hand.MAIN_HAND
import net.minecraft.util.collection.DefaultedList
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Direction
import net.minecraft.util.math.Vec3d
import net.minecraft.world.GameMode
import java.nio.channels.Channels

private const val LIMIT = 1600
private const val ARENA = "plethora-gametest:arena"
private const val FLIGHT = "plethora-gametest:flight"

class MobMovementTest : FabricGameTest {
  private val swimmers: Set<EntityType<out MobEntity>> = setOf(
    EntityType.AXOLOTL, EntityType.COD, EntityType.DOLPHIN, EntityType.ELDER_GUARDIAN, EntityType.GLOW_SQUID,
    EntityType.GUARDIAN, EntityType.PUFFERFISH, EntityType.SALMON, EntityType.SQUID, EntityType.TADPOLE,
    EntityType.TROPICAL_FISH
  )

  private val mobs = swimmers + listOf(
    EntityType.ALLAY, EntityType.ARMADILLO, EntityType.BAT, EntityType.BEE, EntityType.BLAZE, EntityType.BOGGED,
    EntityType.BREEZE, EntityType.CAMEL, EntityType.CAT, EntityType.CAVE_SPIDER, EntityType.CHICKEN,
    EntityType.COW, EntityType.CREEPER, EntityType.DONKEY, EntityType.DROWNED, EntityType.ENDER_DRAGON,
    EntityType.ENDERMAN, EntityType.ENDERMITE, EntityType.EVOKER, EntityType.FOX, EntityType.FROG,
    EntityType.GHAST, EntityType.GIANT, EntityType.GOAT, EntityType.HOGLIN, EntityType.HORSE, EntityType.HUSK,
    EntityType.ILLUSIONER, EntityType.IRON_GOLEM, EntityType.LLAMA, EntityType.MAGMA_CUBE, EntityType.MOOSHROOM,
    EntityType.MULE, EntityType.OCELOT, EntityType.PANDA, EntityType.PARROT, EntityType.PHANTOM, EntityType.PIG,
    EntityType.PIGLIN, EntityType.PIGLIN_BRUTE, EntityType.PILLAGER, EntityType.POLAR_BEAR, EntityType.RABBIT,
    EntityType.RAVAGER, EntityType.SHEEP, EntityType.SHULKER, EntityType.SILVERFISH, EntityType.SKELETON,
    EntityType.SKELETON_HORSE, EntityType.SLIME, EntityType.SNIFFER, EntityType.SNOW_GOLEM, EntityType.SPIDER,
    EntityType.STRAY, EntityType.STRIDER, EntityType.TRADER_LLAMA, EntityType.TURTLE, EntityType.VEX,
    EntityType.VILLAGER, EntityType.VINDICATOR, EntityType.WANDERING_TRADER, EntityType.WARDEN, EntityType.WITCH,
    EntityType.WITHER, EntityType.WITHER_SKELETON, EntityType.WOLF, EntityType.ZOGLIN, EntityType.ZOMBIE,
    EntityType.ZOMBIE_HORSE, EntityType.ZOMBIE_VILLAGER, EntityType.ZOMBIFIED_PIGLIN
  )

  // The GameTest server runs faster than real time. Limit simultaneous CC boots so that
  // worker threads have time to run Lua before the test consumes its tick budget.
  @CustomTestProvider
  fun movement(): Collection<TestFunction> = mobs.mapIndexed { index, type ->
    val name = Registries.ENTITY_TYPE.getId(type).path
    val template = if (type == EntityType.ENDER_DRAGON) FLIGHT else ARENA
    TestFunction("movement-${index / 12}", "movement.$name", template, LIMIT, 0L, true) { context ->
      val mob = context.setupMob(type)
      // Vanilla paths can stop short or overshoot. The two direct moves must arrive exactly.
      context.runProgram(mob, "assert(n.walk(5, 0, 0))") { delta ->
        when (type) {
          EntityType.SHULKER, EntityType.ENDER_DRAGON -> delta.distanceTo(Vec3d(5.0, 0.0, 0.0)) < 1e-5
          else -> delta.x > 1.0
        }
      }
    }
  }

  @CustomTestProvider
  fun diagonal(): Collection<TestFunction> = listOf(
    EntityType.GHAST, EntityType.VEX, EntityType.PHANTOM, EntityType.SQUID, EntityType.GLOW_SQUID
  ).map { type ->
    val name = Registries.ENTITY_TYPE.getId(type).path
    TestFunction("diagonal", "diagonal.$name", ARENA, LIMIT, 0L, true) { context ->
      val mob = context.setupMob(type)
      val dy = if (type in swimmers) -1 else 2
      context.runProgram(mob, """
        assert(n.walk(4, $dy, 0, 1.5))
        while n.isWalking() do sleep(0.05) end
      """) { it.distanceTo(Vec3d(4.0, dy.toDouble(), 0.0)) < 0.1 }
    }
  }

  @GameTest(templateName = ARENA, tickLimit = LIMIT)
  fun shulkerAttachesToWall(context: TestContext) {
    val shulker = context.setupMob(EntityType.SHULKER)
    context.setBlockState(8, 3, 4, Blocks.STONE)
    context.runProgram(shulker, """
      assert(n.walk(4, 2, 0))
      assert(not n.isWalking())
    """) { it == Vec3d(4.0, 2.0, 0.0) && shulker.attachedFace == Direction.EAST }
  }

  @GameTest(templateName = ARENA, tickLimit = LIMIT)
  fun shulkerRejectsUnsafeTargets(context: TestContext) {
    val shulker = context.setupMob(EntityType.SHULKER)
    context.setBlockState(8, 1, 4, Blocks.STONE)
    context.setBlockState(5, 2, 4, Blocks.STONE)
    context.spawnEntity(EntityType.COW, Vec3d(3.5, 1.0, 7.5)).isAiDisabled = true
    context.runProgram(shulker, """
      assert(not n.walk(5, 0, 0), "solid block")
      assert(not n.walk(2, 0, 0), "blocked lid")
      assert(not n.walk(0, 0, 3), "occupied")
      assert(not n.walk(0, 4, 0), "unsupported")
      assert(not n.walk(3.5, 0, 0), "fractional")
      assert(not n.isWalking())
    """) { it == Vec3d.ZERO }
  }

  @GameTest(templateName = FLIGHT, tickLimit = LIMIT)
  fun dragonFliesAndHovers(context: TestContext) {
    val dragon = context.setupMob(EntityType.ENDER_DRAGON)
    val origin = dragon.pos
    var inFlight = false
    context.runAtEveryTick {
      val dx = dragon.x - origin.x
      if (dx in 0.1..5.9) inFlight = true
    }
    context.runProgram(dragon, """
      assert(n.walk(6, 3, -1.5, 1.5))
      assert(n.isWalking())
      while n.isWalking() do sleep(0.05) end
      sleep(0.25)
    """) { inFlight && it.distanceTo(Vec3d(6.0, 3.0, -1.5)) < 1e-5 && dragon.velocity == Vec3d.ZERO }
  }

  @GameTest(templateName = FLIGHT, tickLimit = LIMIT)
  fun dragonRejectsBlockedDestination(context: TestContext) {
    val dragon = context.setupMob(EntityType.ENDER_DRAGON)
    context.setBlockState(24, 5, 12, Blocks.STONE)
    context.runProgram(dragon, """
      assert(not n.walk(6, 0, 0))
      assert(not n.isWalking())
    """) { it == Vec3d.ZERO && context.getBlockState(BlockPos(24, 5, 12)).isOf(Blocks.STONE) }
  }

  @GameTest(templateName = FLIGHT, tickLimit = LIMIT)
  fun dragonStopsAtNewObstacle(context: TestContext) {
    val dragon = context.setupMob(EntityType.ENDER_DRAGON)
    val start = dragon.x
    var blocked = false
    context.runAtEveryTick {
      if (!blocked && dragon.x > start + 0.1) {
        context.setBlockState(24, 5, 12, Blocks.STONE)
        blocked = true
      }
    }
    context.runProgram(dragon, """
      assert(n.walk(6, 0, 0))
      while n.isWalking() do sleep(0.05) end
    """) { blocked && it.x in 0.1..3.5 && context.getBlockState(BlockPos(24, 5, 12)).isOf(Blocks.STONE) }
  }

  @GameTest(templateName = FLIGHT, tickLimit = LIMIT)
  fun dragonReleasesControl(context: TestContext) {
    val dragon = context.setupMob(EntityType.ENDER_DRAGON)
    context.runProgram(dragon, """
      assert(n.walk(6, 0, 0))
      assert(n.isWalking())
      n.enableAI()
      assert(not n.isWalking())
    """) { it.x < 6.0 && !(dragon as MobKineticControl).hasNeuralPath() }
  }

  @GameTest(templateName = FLIGHT, tickLimit = LIMIT)
  fun dragonLosesInterface(context: TestContext) {
    val dragon = context.setupMob(EntityType.ENDER_DRAGON)
    val start = dragon.x
    context.runAtEveryTick {
      if (dragon.x > start && !dragon.getEquippedStack(HEAD).isEmpty) dragon.equipStack(HEAD, ItemStack.EMPTY)
    }
    context.runProgram(dragon, "assert(n.walk(6, 0, 0))") {
      it.x in 0.01..1.0 && !(dragon as MobKineticControl).hasNeuralPath() &&
        dragon.phaseManager.current.pathTarget != null
    }
  }

  @GameTest(templateName = FLIGHT, tickLimit = LIMIT)
  fun dragonDeathTakesPriority(context: TestContext) {
    val dragon = context.setupMob(EntityType.ENDER_DRAGON)
    dragon.fightOrigin = dragon.blockPos.west(12)
    val start = dragon.x
    context.runAtEveryTick {
      if (dragon.x > start) dragon.phaseManager.setPhase(PhaseType.DYING)
    }
    context.runProgram(dragon, "assert(n.walk(6, 0, 0))") {
      dragon.phaseManager.current.type == PhaseType.DYING && dragon.health == 1f &&
        !(dragon as MobKineticControl).hasNeuralPath()
    }
  }

  @GameTest(templateName = ARENA, tickLimit = LIMIT)
  fun horseLaunch(context: TestContext) {
    val horse = context.setupMob(EntityType.HORSE)
    val start = horse.pos
    var launched = false
    // The computer may report success after the horse has already landed.
    context.runAtEveryTick {
      if (horse.x > start.x + 0.5 && horse.y > start.y + 0.1) launched = true
    }
    context.runProgram(horse, "n.launch(-90, -30, 1.5)") { launched }
  }

  @GameTest(templateName = ARENA, tickLimit = LIMIT)
  fun walkRejectsInvalidArguments(context: TestContext) {
    context.runProgram(context.setupMob(EntityType.HORSE), """
      assert(not pcall(n.walk, 33, 0, 0))
      assert(not pcall(n.walk, 0, -33, 0))
      assert(not pcall(n.walk, 0, 0, 33))
      assert(not pcall(n.walk, 5, 0, 0, 0))
      assert(not pcall(n.walk, 5, 0, 0, 4))
      assert(not n.isWalking())
    """) { it.x == 0.0 }
  }

  private fun <T : MobEntity> TestContext.setupMob(type: EntityType<T>): T {
    val aquatic = type in swimmers
    val start = when {
      type == EntityType.ENDER_DRAGON -> Vec3d(12.5, 4.0, 12.5)
      aquatic || type == EntityType.GHAST -> Vec3d(3.5, 3.0, 4.5)
      else -> Vec3d(3.5, 1.0, 4.5)
    }
    if (type != EntityType.ENDER_DRAGON) {
      for (x in 0..15) for (z in 0..11) {
        setBlockState(x, 0, z, Blocks.STONE)
        if (aquatic) for (y in 1..5) setBlockState(x, y, z, Blocks.WATER)
      }
    }
    val mob = spawnEntity(type, start)
    mob.isInvulnerable = true
    // Freeze the spawn only until the real computer takes control.
    mob.isAiDisabled = true
    if (mob is BatEntity) mob.isRoosting = false

    val player = createMockPlayer(GameMode.SURVIVAL)
    player.setPosition(mob.pos.add(0.0, 0.0, -2.0))
    val items = DefaultedList.ofSize(NeuralHelpers.INV_SIZE, ItemStack.EMPTY)
    items[NeuralHelpers.PERIPHERAL_SIZE] = ItemStack(KINETIC_MODULE)
    val stack = ItemStack(NEURAL_INTERFACE)
    NbtComponent.set(CUSTOM_DATA, stack) { Inventories.writeNbt(it, items, world.registryManager) }
    player.setStackInHand(MAIN_HAND, stack)
    val target = if (mob is EnderDragonEntity) mob.head else mob
    UseEntityCallback.EVENT.invoker().interact(player, world, MAIN_HAND, target, null)
    assertTrue(stack.isEmpty && mob.getEquippedStack(HEAD).isOf(NEURAL_INTERFACE), "Interface did not attach")
    return mob
  }

  private fun TestContext.runProgram(mob: MobEntity, program: String, passed: (Vec3d) -> Boolean) {
    val computer = NeuralComputerHandler.getServer(mob.getEquippedStack(HEAD), mob, null)
    val script = """
      local ok, err = pcall(function()
        local n = assert(peripheral.wrap("back"))
        n.disableAI()
        n.look(-90, 0)
        os.setComputerLabel("ready")
        os.pullEvent("start")
        $program
      end)
      os.setComputerLabel(ok and "done" or tostring(err))
    """.trimIndent()
    val startup = checkNotNull(computer.createRootMount()).openFile("startup.lua", WRITE_OPTIONS)
    Channels.newWriter(startup, Charsets.UTF_8).use { it.write(script) }

    var start: Vec3d? = null
    var readyTicks = 0
    runAtEveryTick {
      assertTrue(mob.isAlive, "Mob disappeared")
      val label = computer.label
      when (label) {
        null -> Unit
        "ready" -> {
          // Let gravity and ground navigation settle before recording the origin.
          if (readyTicks == 0) mob.isAiDisabled = false
          if (++readyTicks == 5) {
            start = mob.pos
            computer.queueEvent("start")
          }
        }
        "done" -> if (passed(mob.pos.subtract(start!!))) {
          computer.shutdown()
          mob.discard()
          complete()
          return@runAtEveryTick
        }
        else -> throwGameTestException("Lua failed: $label, start $start, ground ${mob.isOnGround}")
      }
      if (tick == LIMIT - 1L) throwGameTestException("Timed out with label $label, start $start, end ${mob.pos}")
    }
  }
}
