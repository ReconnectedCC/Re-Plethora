# Re-Plethora
Re-Plethora is a fork of [Plethora-Fabric](https://github.com/SwitchCraftCC/Plethora-Fabric), following its inactive state since SwitchCraft has been closed.  
This fork is maintained by the ReconnectedCC team, with the goal of keeping compatibility with ComputerCraft and restoring original Plethora features such as computer minecarts.

This branch targets **Minecraft Java 1.21.1**. It brings [Plethora](https://github.com/SquidDev-CC/plethora)
to Fabric and provides CC:Tweaked peripherals and metadata for vanilla Minecraft and other mods.

Plethora also adds a series of "modules" to the game. These modules can be used by the player with varying success.
They really come in to their element when put in a manipulator, providing a series of methods which allow
interacting with your environment. This includes:
- Introspection: investigating the current player's inventory (and ender chest)
- Scanner: scans blocks in an area, gathering metadata about them.
- Sensor: scans entities in an area. Like the scanner this allows getting metadata.
- Frickin' laser beam. It fires lasers.
- Kinetic augment: allows remote access to your muscles, making them even stronger than before.

## Using a neural interface on a mob

Right-click an adult mob with a **neural interface** to equip it. Its head slot must be empty. If the mob
has a tame owner, only that player can equip it. The interface keeps the mob from despawning and drops
with its contents when the mob dies under normal loot rules. If a different player later tames the mob,
the interface drops and control ends.

Right-click the mob with a **neural connector** to open its computer. Stay within eight blocks. Only the
installer can program it, as the computer can act on their behalf. Switch to the module slots and insert a
**kinetic augment**. Save the following as a program and run it on a horse with a clear path to the east.

```lua
local n = peripheral.wrap("back")
n.disableAI()
sleep(2)
local ok, reason = n.walk(6, 0, 0)
if ok then
  repeat sleep(0.1) until not n.isWalking()
end
n.enableAI()
if not ok then print(reason) end
```

You can close the screen after starting the program. The computer keeps running while the mob is loaded.

`walk(x, y, z[, speed])` requests movement relative to the mob in world coordinates. The default limits are
32 blocks per axis and a speed multiplier from 1 to 3. A successful call starts navigation or completes a
teleport. Use `isWalking()` to check whether the mob is still following a path. A path can end early if the
way becomes blocked.

Ghasts, phantoms and vexes fly, and both kinds of squid swim. For example, `n.walk(4, 2, 0)` asks a ghast to fly
four blocks east and two blocks up. Use `n.walk(4, -1, 0)` to send a squid east and down in a deep pool.
If the mob cannot find a route to the destination, `walk` returns `false, "No path exists"`.

- **Shulkers** teleport immediately. Use whole blocks, such as `n.walk(5, 0, 0)`. The destination must be
  empty, with a solid face to attach to and room for the shell to open. A wall or ceiling works too.
  An invalid target returns `false` and a reason. After a successful teleport, `isWalking()` is already false.
- **Ender Dragons** fly in a straight line. For example, `n.walk(6, 3, 0)` flies six blocks east and three
  up. Allow space for the dragon's full body along the route. It stops at obstacles and unloaded terrain.
  During neural control the dragon cannot break blocks or attack nearby entities. Its death phase takes
  priority over computer commands.

Call `disableAI()` before giving orders to suspend the mob's own goals and keep a dragon hovering after
arrival. Call `enableAI()` to cancel movement and restore normal behavior. Control also ends when the
computer shuts down, the augment is removed or the mob unloads.

## Running the movement tests

Install JDK 25 for the Gradle daemon and JDK 21 for Minecraft. Run `./gradlew runGameTest` to start the
headless Fabric GameTest server. The suite also runs as part of `./gradlew check`.

Each of the 82 vanilla mob types gets a neural interface with a kinetic augment through the interaction
callback. A CC:Tweaked startup program calls `disableAI()`, `look()` and `walk(5, 0, 0)`. The tests check
the Lua result and server position. Standard navigation must move the mob more than one block east.
Shulkers and dragons must reach the requested position. Separate cases cover swimming, flight, teleport
clearance, cancellation, obstacles, argument limits and launch. The XML report is in
`build/test-results/gameTest/results.xml`.

## Port status
The port to Fabric is still ongoing. SwitchCraft's needs were prioritised in the port, but we eventually aim to support
as much of the original mod as possible. For a detailed list of differences to the original mod, and information on how
to migrate your code, see the changes list at [docs.sc3.io](https://docs.sc3.io/features/plethora.html).

## Requirements
- Minecraft 1.21.1 with Java 21 or newer
- [Fabric Loader](https://fabricmc.net/use/installer) 0.18.2 or newer
- [Fabric API](https://modrinth.com/mod/fabric-api)
- [Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin) 1.13.12+kotlin.2.4.0 or newer
- [CC: Tweaked](https://modrinth.com/mod/cc-tweaked) 1.123.0 or newer
- [Trinkets](https://modrinth.com/mod/trinkets) 3.10.0 or newer

## Documentation
There is pretty comprehensive documentation on [the Plethora website](https://squiddev-cc.github.io/plethora/). This
contains tutorials, explanations of several fundamental concepts and thoroughly explained examples. For a detailed list 
of differences to the 1.12.2 mod, and information on how to migrate your code, see the changes list at 
[docs.sc3.io](https://docs.sc3.io/features/plethora.html).

## Images
![](https://squiddev-cc.github.io/plethora/images/squids-laser.png)

> You know, I have one simple request. And that is to have ~~sharks~~ squid with frickin' laser beams attached to their heads!

![](https://squiddev-cc.github.io/plethora/images/modules.png)

> Various modules available

## Modpacks

Modpack use: **allowed**

Please note that each custom SwitchCraft mod has its own license, so check the license of each mod before using it in
your modpack.

## License

This mod and its source code is licensed under the 
[MIT license](https://github.com/SwitchCraftCC/Plethora-Fabric/blob/HEAD/LICENSE).
