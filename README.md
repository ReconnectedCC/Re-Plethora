# Re-Plethora
Re-Plethora is a fork of [Plethora-Fabric](https://github.com/SwitchCraftCC/Plethora-Fabric), following its inactive state since SwitchCraft has been closed.  
This fork is maintained by the ReconnectedCC team, with the main goal of keeping compatibility with ComputerCraft as well as reinstating the original Plethora's features such as Neural Interfaces on Mobs and Computer Minecarts (perhaps one step further and we do Computer Boats!).

Below follows Plethora-Fabric's README:

Plethora is a ComputerCraft/CC:Tweaked peripheral provider for Minecraft. Plethora-Fabric is a port of
[Plethora](https://github.com/SquidDev-CC/plethora) for Fabric. It aims to provide both metadata and
peripherals for vanilla Minecraft and (*TODO*) mainstream mods.

Plethora also adds a series of "modules" to the game. These modules can be used by the player with varying success.
They really come in to their element when put in a manipulator, providing a series of methods which allow
interacting with your environment. This includes:
- Introspection: investigating the current player's inventory (and ender chest)
- Scanner: scans blocks in an area, gathering metadata about them.
- Sensor: scans entities in an area. Like the scanner this allows getting metadata.
- Frickin' laser beam. It fires lasers.
- Kinetic augment: allows remote access to your muscles, making them even stronger than before.

If you've ever wanted to embed a computer in your skull then today is your lucky day. Plethora provides a neural
interface which can be attached to your head, or some unsuspecting animal or monster. Right-clicking the entity with a
neural connector allows you to interact with it. You can insert modules (which will be wrapped as peripherals) and
manipulate them with the built-in computer. Building a cyborg army has never been so easy.

You can also add a kinetic augment to the neural interface. This allows controlling the host entity in various ways.

## Using a neural interface on a mob

Right-click an adult mob with a **neural interface** to equip it. Its head slot must be empty. Only the owner
can equip a tamed mob. Withers and Ender Dragons are blocked by default.

Right-click the mob with a **neural connector** from within eight blocks and insert a **kinetic augment**.
Only the player who installed the interface can program it. To move a horse six blocks east, give it a
clear path and run this program on its computer.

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

Shulkers wear an eye patch and a red-tipped antenna. Use `walk` with whole-block offsets to teleport them to a valid surface.

## Port status
The port to Fabric is still ongoing. SwitchCraft's needs were prioritised in the port, but we eventually aim to support
as much of the original mod as possible. For a detailed list of differences to the original mod, and information on how
to migrate your code, see the changes list at [docs.sc3.io](https://docs.sc3.io/features/plethora.html).

## Requirements
- Minecraft 1.21.1 with Java 21 or newer
- [Fabric](https://fabricmc.net/use/installer)
- [Fabric API](https://modrinth.com/mod/fabric-api)
- [Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin)
- [CC: Tweaked](https://modrinth.com/mod/cc-tweaked)
- [Trinkets](https://modrinth.com/mod/trinkets)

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
