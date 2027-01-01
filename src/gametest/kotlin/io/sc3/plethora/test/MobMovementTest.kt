package io.sc3.plethora.test

import dan200.computercraft.api.filesystem.MountConstants.WRITE_OPTIONS
import dev.emi.trinkets.api.TrinketsApi
import eu.pb4.common.protection.api.CommonProtection
import eu.pb4.common.protection.api.ProtectionProvider
import io.sc3.plethora.Plethora.config
import io.sc3.plethora.gameplay.neural.MobNeuralInterface
import io.sc3.plethora.gameplay.neural.NeuralComputerHandler
import io.sc3.plethora.gameplay.neural.NeuralHelpers
import io.sc3.plethora.gameplay.registry.Registration.ModItems.KINETIC_MODULE
import io.sc3.plethora.gameplay.registry.Registration.ModItems.NEURAL_CONNECTOR
import io.sc3.plethora.gameplay.registry.Registration.ModItems.NEURAL_INTERFACE
import io.sc3.plethora.integration.vanilla.method.MobKineticControl
import io.sc3.plethora.integration.vanilla.method.ShulkerTeleport
import net.fabricmc.fabric.api.event.player.UseEntityCallback
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest
import net.minecraft.block.Blocks
import net.minecraft.component.DataComponentTypes.CUSTOM_DATA
import net.minecraft.component.type.NbtComponent
import net.minecraft.entity.EntityType
import net.minecraft.entity.EquipmentSlot.HEAD
import net.minecraft.entity.boss.dragon.EnderDragonEntity
import net.minecraft.entity.mob.MobEntity
import net.minecraft.entity.passive.BatEntity
import net.minecraft.inventory.Inventories
import net.minecraft.item.ItemStack
import net.minecraft.registry.Registries
import net.minecraft.test.CustomTestProvider
import net.minecraft.test.GameTest
import net.minecraft.test.TestContext
import net.minecraft.test.TestFunction
import net.minecraft.util.ActionResult
import net.minecraft.util.Hand.MAIN_HAND
import net.minecraft.util.Identifier
import net.minecraft.util.collection.DefaultedList
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Box
import net.minecraft.util.math.Direction
import net.minecraft.util.math.Vec3d
import net.minecraft.world.GameMode
import net.minecraft.world.World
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
    EntityType.COW, EntityType.CREEPER, EntityType.DONKEY, EntityType.DROWNED,
    EntityType.ENDERMAN, EntityType.ENDERMITE, EntityType.EVOKER, EntityType.FOX, EntityType.FROG,
    EntityType.GHAST, EntityType.GIANT, EntityType.GOAT, EntityType.HOGLIN, EntityType.HORSE, EntityType.HUSK,
    EntityType.ILLUSIONER, EntityType.IRON_GOLEM, EntityType.LLAMA, EntityType.MAGMA_CUBE, EntityType.MOOSHROOM,
    EntityType.MULE, EntityType.OCELOT, EntityType.PANDA, EntityType.PARROT, EntityType.PHANTOM, EntityType.PIG,
    EntityType.PIGLIN, EntityType.PIGLIN_BRUTE, EntityType.PILLAGER, EntityType.POLAR_BEAR, EntityType.RABBIT,
    EntityType.RAVAGER, EntityType.SHEEP, EntityType.SHULKER, EntityType.SILVERFISH, EntityType.SKELETON,
    EntityType.SKELETON_HORSE, EntityType.SLIME, EntityType.SNIFFER, EntityType.SNOW_GOLEM, EntityType.SPIDER,
    EntityType.STRAY, EntityType.STRIDER, EntityType.TRADER_LLAMA, EntityType.TURTLE, EntityType.VEX,
    EntityType.VILLAGER, EntityType.VINDICATOR, EntityType.WANDERING_TRADER, EntityType.WARDEN, EntityType.WITCH,
    EntityType.WITHER_SKELETON, EntityType.WOLF, EntityType.ZOGLIN, EntityType.ZOMBIE,
    EntityType.ZOMBIE_HORSE, EntityType.ZOMBIE_VILLAGER, EntityType.ZOMBIFIED_PIGLIN
  )

  // The GameTest server runs faster than real time. Limit simultaneous CC boots so that
  // worker threads have time to run Lua before the test consumes its tick budget.
  @CustomTestProvider
  fun movement(): Collection<TestFunction> = mobs.mapIndexed { index, type ->
    val name = Registries.ENTITY_TYPE.getId(type).path
    TestFunction("movement-${index / 12}", "movement.$name", ARENA, LIMIT, 0L, true) { context ->
      val mob = context.setupMob(type)
      // Vanilla paths can stop short or overshoot. A teleport must be exact.
      context.runProgram(mob, "assert(n.walk(5, 0, 0))") {
        if (type == EntityType.SHULKER) it == Vec3d(5.0, 0.0, 0.0) else it.x > 1.0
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

  @CustomTestProvider
  fun deniedMobs(): Collection<TestFunction> = listOf(
    EntityType.WITHER, EntityType.ENDER_DRAGON
  ).map { type ->
    val name = Registries.ENTITY_TYPE.getId(type).path
    val template = if (type == EntityType.ENDER_DRAGON) FLIGHT else ARENA
    TestFunction("denylist", "denylist.$name", template, 20, 0L, true) { context ->
      val start = if (type == EntityType.ENDER_DRAGON) Vec3d(12.5, 4.0, 12.5) else Vec3d(3.5, 1.0, 4.5)
      context.setBlockState(3, 0, 4, Blocks.STONE)
      val mob = context.spawnEntity(type, start)
      mob.isAiDisabled = true
      val original = context.assertDenied(mob)
      context.waitAndRun(2) {
        context.assertTrue(mob.getEquippedStack(HEAD).isEmpty, "Denied mob kept its interface")
        val drops = context.getEntities(EntityType.ITEM)
        context.assertTrue(drops.size == 1, "Expected exactly one dropped interface")
        val drop = drops.single().stack
        context.assertTrue(ItemStack.areEqual(original, drop), "Dropped interface or contents changed")
        context.assertTrue(NeuralComputerHandler.tryGetServer(drop, mob) == null, "Denied computer is active")
        mob.discard()
        context.complete()
      }
    }
  }

  @GameTest(templateName = ARENA)
  fun customDenylist(context: TestContext) {
    val cow = context.spawnEntity(EntityType.COW, 3, 1, 4)
    val settings = config.neuralInterface
    val original = settings.mobDenylist
    try {
      settings.mobDenylist = mutableSetOf("minecraft:cow")
      context.assertDenied(cow)
    } finally {
      settings.mobDenylist = original
    }
    context.assertTrue(!MobNeuralInterface.isDenied(cow), "Cow remained denied after restoring config")
    cow.discard()
    context.complete()
  }

  private fun TestContext.assertDenied(mob: MobEntity): ItemStack {
    val player = createMockPlayer(GameMode.SURVIVAL)
    player.setPosition(mob.pos.add(0.0, 0.0, -2.0))
    val original = kineticInterface()
    player.setStackInHand(MAIN_HAND, original.copy())
    val target = if (mob is EnderDragonEntity) mob.head else mob
    val result = UseEntityCallback.EVENT.invoker().interact(player, world, MAIN_HAND, target, null)
    assertTrue(result != ActionResult.PASS, "Click passed through to Trinkets")
    assertTrue(ItemStack.areEqual(original, player.mainHandStack), "Denied interaction changed held item")
    assertTrue(!TrinketsApi.getTrinketComponent(player).orElseThrow().isEquipped(NEURAL_INTERFACE),
      "Player equipped the interface")
    assertTrue(mob.getEquippedStack(HEAD).isEmpty, "Interface attached to denied mob")

    // Simulate an interface loaded from a world saved before this mob was denied.
    mob.equipStack(HEAD, original.copy())
    player.setStackInHand(MAIN_HAND, ItemStack(NEURAL_CONNECTOR))
    val open = UseEntityCallback.EVENT.invoker().interact(player, world, MAIN_HAND, target, null)
    assertTrue(open == ActionResult.FAIL, "Connector interaction was not denied")
    assertTrue(NeuralComputerHandler.tryGetServer(mob.getEquippedStack(HEAD), mob) == null, "Computer booted")
    return original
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

  @GameTest(templateName = ARENA)
  fun shulkerRespectsClaims(context: TestContext) {
    val shulker = context.setupMob(EntityType.SHULKER)
    val player = context.createMockPlayer(GameMode.SURVIVAL)
    val target = shulker.pos.add(5.0, 0.0, 0.0)
    val base = BlockPos.ofFloored(target)
    val id = Identifier.of("plethora-gametest", "shulker_claim")
    var claimed = base
    CommonProtection.register(id, object : ProtectionProvider {
      override fun isProtected(world: World, pos: BlockPos) = world === context.world && pos == claimed
      override fun isAreaProtected(world: World, area: Box) = world === context.world && area.intersects(Box(claimed))
    })
    try {
      // The support, closed shell and open lid all need permission.
      for (pos in listOf(base.down(), base, base.up())) {
        claimed = pos
        context.assertTrue(ShulkerTeleport.find(shulker, target, player) == null, "Ignored claim at $pos")
      }
      claimed = base.east()
      context.assertTrue(ShulkerTeleport.find(shulker, target, player) != null, "Adjacent claim blocked teleport")
    } finally {
      CommonProtection.remove(id)
      shulker.discard()
    }
    context.complete()
  }

  @GameTest(templateName = ARENA, tickLimit = LIMIT)
  fun ghastReleasesControl(context: TestContext) {
    val ghast = context.setupMob(EntityType.GHAST)
    val control = ghast as MobKineticControl
    val startX = ghast.x
    // GameTest can finish the flight before Lua resumes. Pause the mob after it moves
    // so the path stays active until enableAI() cancels it.
    context.runAtEveryTick {
      if (!ghast.isAiDisabled && control.hasNeuralPath() && ghast.x > startX) {
        ghast.isAiDisabled = true
        ghast.velocity = Vec3d.ZERO
      }
    }
    context.runProgram(ghast, """
      assert(n.walk(7, 0, 0))
      assert(n.isWalking(), "No flight")
      n.enableAI()
      assert(not n.isWalking(), "Still flying")
    """) { it.x > 0.0 && it.x < 7.0 && !control.hasNeuralPath() }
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
    val y = if (aquatic || type == EntityType.GHAST) 3.0 else 1.0
    val start = Vec3d(3.5, y, 4.5)
    for (x in 0..15) for (z in 0..11) {
      setBlockState(x, 0, z, Blocks.STONE)
      if (aquatic) for (depth in 1..5) setBlockState(x, depth, z, Blocks.WATER)
    }
    val mob = spawnEntity(type, start)
    mob.isInvulnerable = true
    // Freeze the spawn only until the real computer takes control.
    mob.isAiDisabled = true
    if (mob is BatEntity) mob.isRoosting = false

    val player = createMockPlayer(GameMode.SURVIVAL)
    player.setPosition(mob.pos.add(0.0, 0.0, -2.0))
    val stack = kineticInterface()
    player.setStackInHand(MAIN_HAND, stack)
    UseEntityCallback.EVENT.invoker().interact(player, world, MAIN_HAND, mob, null)
    assertTrue(stack.isEmpty && mob.getEquippedStack(HEAD).isOf(NEURAL_INTERFACE), "Interface did not attach")
    return mob
  }

  private fun TestContext.kineticInterface(): ItemStack {
    val items = DefaultedList.ofSize(NeuralHelpers.INV_SIZE, ItemStack.EMPTY)
    items[NeuralHelpers.PERIPHERAL_SIZE] = ItemStack(KINETIC_MODULE)
    val stack = ItemStack(NEURAL_INTERFACE)
    NbtComponent.set(CUSTOM_DATA, stack) { Inventories.writeNbt(it, items, world.registryManager) }
    return stack
  }

  private fun TestContext.runProgram(mob: MobEntity, program: String, passed: (Vec3d) -> Boolean) {
    val computer = NeuralComputerHandler.getServer(mob.getEquippedStack(HEAD), mob, null)
    val script = """
      local ok, err = pcall(function()
        -- The computer can boot before the mob's first tick attaches its modules.
        while not peripheral.isPresent("back") do os.pullEvent("peripheral") end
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
