# BSP-Mod Fixes 0.27.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3, MFFS (Modular Force Field System) 5.1.29, Deep Resonance 1.20-5.0.6, Iron Furnaces 4.1.8, Voltaic 1.20.1-1.2.2 with Mekanism and Curios, Evolved Mekanism 1.3.0-fix3 with Elytra Slot and Curios, Integrated Dynamics 1.31.5 with Cyclops Core and Common Capabilities, and AllTheModium 2.5.8 (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.75.0.243 or 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix (JEI 15.75 has that fix itself).

## Changed

**Silk Touch, Fortune and Aqua Affinity no longer drain the suit while you hold the fist.** These three modules charged their price twenty times a second for as long as the Power Fist was in your hand with the module switched on, mining or not. Silk Touch at 2,500 FE cost 50,000 FE a second. They now cost nothing while held and charge their price once for each block you break with the fist.

- The extra blocks of the Vein Miner, the Selective Miner and the Tunnel Bore are charged per block too.
- The price is the one already in `powersuits-server.toml` (`base_silkTouchEnCon`, Fortune's by its level), now per block; lower it there if you like.
- Aqua Affinity is charged only for a block broken with your head under water.
- If the suit cannot pay, the block still breaks but drops as it would without the module.
- Right-click crop harvesting (Quark) with a Fortune fist is charged per crop.
- Creative players pay nothing.

`enchantmentChargedPerBlock` under `[powersuits]` in `bsp_mod_fixes-server.toml`; `false` brings the per-tick charge back.

# BSP-Mod Fixes 0.26.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3, MFFS (Modular Force Field System) 5.1.29, Deep Resonance 1.20-5.0.6, Iron Furnaces 4.1.8, Voltaic 1.20.1-1.2.2 with Mekanism and Curios, Evolved Mekanism 1.3.0-fix3 with Elytra Slot and Curios, Integrated Dynamics 1.31.5 with Cyclops Core and Common Capabilities, and AllTheModium 2.5.8 (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.75.0.243 or 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix (JEI 15.75 has that fix itself).

## Added

**AllTheModium's teleport pad gives itself back.** A teleport pad dropped nothing when broken. That is on purpose in AllTheModium: a teleport sets a new pad wherever it finds none, so pads that dropped could be multiplied by travelling back and forth. A pad that a player placed now drops itself when it is broken, blown up or otherwise removed. A pad a teleport made still drops nothing, so no pad is ever duplicated.

- Pads placed before this version are not known to the fix and still drop nothing when broken.
- A pad pushed by a piston, a pad placed by a machine with no player behind it, and a pad broken in creative mode give nothing back.
- Needs AllTheModium 2.5.8; with any other version, or without AllTheModium, the fix is skipped and the log says so.

`teleportPadGivesItselfBack` under `[allthemodium]` in `bsp_mod_fixes-server.toml`.

# BSP-Mod Fixes 0.25.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3, MFFS (Modular Force Field System) 5.1.29, Deep Resonance 1.20-5.0.6, Iron Furnaces 4.1.8, Voltaic 1.20.1-1.2.2 with Mekanism and Curios, Evolved Mekanism 1.3.0-fix3 with Elytra Slot and Curios, and Integrated Dynamics 1.31.5 with Cyclops Core and Common Capabilities (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.75.0.243 or 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix (JEI 15.75 has that fix itself).

## Added

**A suit's speed no longer distorts your view.** Minecraft widens the camera with your speed, and the Sprint Assist adds a lot of speed. Numina takes that widening out again, but it did so wrongly whenever "FOV Effects" in Video Settings was below 100 %: the view zoomed in instead, to half with FOV Effects off, and (because the speed bonus used to stay) it stayed zoomed in after you stopped. Numina's correction now follows your FOV Effects setting, so the view stays normal at every setting. At 100 % nothing changes.

**Binoculars keep their own zoom.** The Binoculars module ignored Numina's correction, so the suit's speed changed how far they zoomed. They now zoom the same whether or not the Sprint Assist is giving you speed.

Both are on the client. `suitFovStaysNormal` under `[powersuits]` in `bsp_mod_fixes-server.toml`. The speed bonus itself already ends when you stop since 0.24.0.

# BSP-Mod Fixes 0.24.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3, MFFS (Modular Force Field System) 5.1.29, Deep Resonance 1.20-5.0.6, Iron Furnaces 4.1.8, Voltaic 1.20.1-1.2.2 with Mekanism and Curios, Evolved Mekanism 1.3.0-fix3 with Elytra Slot and Curios, and Integrated Dynamics 1.31.5 with Cyclops Core and Common Capabilities (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.75.0.243 or 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix (JEI 15.75 has that fix itself).

## Added

**An item duplication at Numina's armor stand is closed.** The stand's screen worked on a copy of what the stand wore, made when the screen opened. Two players at one stand could each take the same piece, a player could take a piece the destroyed stand had already dropped, and pieces were lost between two players. The screen now shows and edits what the stand wears at that moment, for everyone looking at it, and closes when the stand is gone or more than 8 blocks away. `armorStandLiveView` under `[powersuits]` in `bsp_mod_fixes-server.toml`.

**Aqua Affinity works.** The module enchanted the Power Fist, and Minecraft only reads Aqua Affinity from armor, so mining under water stayed slow. With the module on, the fist now mines under water at its normal speed. `aquaAffinityOnTheFist`.

**The Leaf Blower works.** A right click did nothing. It now clears leaves that grew (not leaves you placed), snow layers and small plants around you, up to the module's radius, and they drop what they drop when broken by hand. It respects claims, costs the module's price per use, clears at most 64 blocks a use and works twice a second at most. `leafBlowerWorks`, `leafBlowerMaxBlocks`.

**Climb Assist works.** The module had no effect. Leggings with it switched on now let you walk up a full block without jumping. `climbAssistStepsUp`.

**Shears work on blocks.** With the Shears module, leaves, cobwebs, grass and vines now drop themselves, as with real shears, and break at shears' speed. Each such block costs the module's price; without the energy they drop as by hand. `shearsGiveShearDrops`.

**Sprint Assist gives its speed back.** The speed bonus stayed after you stopped, while flying or riding, and with an empty battery. It now ends about a quarter of a second after you stop moving or run out of energy. `sprintBonusOnlyWhileMoving`.

**The Selective Miner keeps its limit.** It took up to 125 blocks whatever its limit slider said, and charged for all of them. It now stops at the limit you set, nearest blocks first. `selectiveMinerKeepsItsLimit`.

**The Blink Drive no longer puts you in the wall.** It placed you on the surface of the block you aimed at, half inside it and half a block sideways. You now land in the free space in front of that block. Where you would not fit, nothing happens and nothing is charged. `blinkDriveLandsInFreeSpace`.

**The Dimensional Rift refuses an unsafe jump.** When it found no safe place on the other side it sent you to an unchecked spot, into rock or into the air over lava, and charged for it. It now does nothing and charges nothing. It only counts air over a full solid block as safe, so under snowy ground or an ocean it may land you in a cave below, as it always did, or refuse. `riftNeedsASafeSpot`.

**Parachute and Glider work together.** With both switched on, the Parachute always won and the Glider never glided. Sneaking in a fall still parachutes; sneaking with forward held now glides. `parachuteYieldsToGlider`.

**The Cooling System needs energy.** It cooled just as fast with an empty battery. It now cools only as much as the suit's energy pays for. `coolingNeedsPower`.

**An empty Power Fist is a bare hand.** With an empty battery the fist still dropped stone, ores and obsidian as a pickaxe would. A block that needs a tool now drops only when a tool module that fits it has the energy for it, and the Diamond Pick Upgrade only counts while it is switched on. `harvestNeedsPoweredModule`.

# BSP-Mod Fixes 0.23.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3, MFFS (Modular Force Field System) 5.1.29, Deep Resonance 1.20-5.0.6, Iron Furnaces 4.1.8, Voltaic 1.20.1-1.2.2 with Mekanism and Curios, Evolved Mekanism 1.3.0-fix3 with Elytra Slot and Curios, and Integrated Dynamics 1.31.5 with Cyclops Core and Common Capabilities (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.75.0.243 or 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix (JEI 15.75 has that fix itself).

## Added

**Your Power Fist keeps its own mode.** Numina remembered one active mode for every fist on the server, so on a server with two players one choosing the Blink Drive could make the other's fist, set to the Rail Gun, answer as the Blink Drive on the next right click. Each fist now has its own. A fist that picked up someone else's mode before this update keeps it until you choose a mode again. No setting.

**A new module starts switched on or off as its own kind should.** Numina remembered one "starts switched on" answer for all modules, so a freshly installed module took the answer of whichever module the game had built last: a Shock Absorber could start switched off, a Silk Touch switched on and draining. Each module now uses its own. A module that already started in the wrong state keeps it until you toggle it. No setting.

**Invisibility needs power and costs its configured price.** Other players saw nothing of you (no armor, no held item, no name tag) whenever the module was switched on, also with an empty battery, and the module charged a fixed 50 FE whatever Powersuits' config said. You are now hidden that way only while you really are invisible, and the module charges its configured price (100 FE with the stock config). `invisibilityNeedsPower` under `[powersuits]` in `bsp_mod_fixes-server.toml`.

**The Debug Module no longer prints to the console.** Powersuits ships a Debug Module with no recipe; its right click printed the player's whole inventory to the console. The click now does nothing. `debugModuleSilent` under `[powersuits]`.

# BSP-Mod Fixes 0.22.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3, MFFS (Modular Force Field System) 5.1.29, Deep Resonance 1.20-5.0.6, Iron Furnaces 4.1.8, Voltaic 1.20.1-1.2.2 with Mekanism and Curios, Evolved Mekanism 1.3.0-fix3 with Elytra Slot and Curios, and Integrated Dynamics 1.31.5 with Cyclops Core and Common Capabilities (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.75.0.243 or 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix (JEI 15.75 has that fix itself).

## Added

**Crafting a module into a full suit piece no longer eats the module.** Numina lets you install a module by crafting it together with a suit piece. If the piece had no free slot for it, you got the piece back unchanged and the module was gone. The recipe now only works when every module on the grid fits. `installRecipeNeedsRoom` under `[powersuits]` in `bsp_mod_fixes-server.toml`.

**A mode key can no longer delete what you are holding.** A mode-change request that reached the server while you held something other than a Power Fist (a late key press after scrolling the hotbar is enough) emptied your hand. It is now ignored unless the held item is a fist, or a tool that stores one while standing in for its module. `modeChangeNeedsModeItem` under `[powersuits]`.

**A Charging Base gives its battery back.** Broken by hand, the base dropped nothing and the battery inside was lost. The battery now drops beside the base however the base is removed, and the base's own item carries none, so nothing is doubled. `chargingBaseDropsBattery` under `[powersuits]`.

**Fortune, Silk Touch and Aqua Affinity stop when they should.** The enchantment stayed on the fist with an empty battery, and stayed for good, for free, once the module was salvaged. It now goes when the suit runs out of energy, when the module is switched off, and when the module leaves the fist. The price per tick is unchanged. A fist put away is checked when you next hold it. `enchantmentNeedsModuleAndEnergy` under `[powersuits]`.

## Changed

**The Auto Feeder leaves special food alone.** It takes a food for its value only, so a golden apple's effects, a stew's bowl and a honey bottle's bottle were simply lost. It now skips any food with effects, any food you can eat on a full stomach, any food that leaves a bowl or bottle, and any food with no nutrition value. Bread, steak and the like are eaten as before. `autoFeederSkipsSpecialFood` under `[powersuits]`.

# BSP-Mod Fixes 0.21.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3, MFFS (Modular Force Field System) 5.1.29, Deep Resonance 1.20-5.0.6, Iron Furnaces 4.1.8, Voltaic 1.20.1-1.2.2 with Mekanism and Curios, Evolved Mekanism 1.3.0-fix3 with Elytra Slot and Curios, and Integrated Dynamics 1.31.5 with Cyclops Core and Common Capabilities (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.75.0.243 or 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix (JEI 15.75 has that fix itself).

## Added

**A module duplication in the Install/Salvage screen is closed.** The screen tied its module slots to the item you were editing when it opened and locked only that item's slot. Pressing the item's own hotbar number over another slot moved it anyway; after picking it up and putting it down, the screen was still editing the old object, so salvaging handed out a module the item kept. Any module, charged batteries included. The screen now ignores that swap, and stops working (it closes) if the item leaves its slot some other way; the server log names the player when that happens. The object left behind hands out no module either, to this screen or to any other mod's packet that reaches for its slots. `guardInstallScreen` under `[powersuits]` in `bsp_mod_fixes-server.toml`.

**Claims and protected regions hold against the suit's mining tools.** The Vein Miner, the Selective Miner and the Tunnel Bore broke the block you mined the normal way and removed every further block directly, with no break event, so a claim or region protection never saw them. The Blade Launcher's blade cut leaves the same way, and the Lux Capacitor placed its light block up to forty blocks away with no place event. Each of those blocks now passes the same check as a block you break or place by hand, and a refused block is skipped. A light shot into a protected place changes nothing there, the plants it would have replaced included. `protectExtraBlocks` under `[powersuits]`.

**The Auto Feeder eats when you are hungry.** It used to swallow every edible item in your inventory the moment you had it, hungry or not, golden apples and stews included, because Powersuits' config has no setting for the module's other mode. It now eats one item at a time and only while you are short of more food than its store holds. It still does not apply a food's effects or give a bowl back, so keep special food out of the inventory or switch the module off. `autoFeederOnDemand` under `[powersuits]`.

**The Mob Repulsor no longer freezes mobs.** A mob standing in the wearer's own block got an impossible motion that Minecraft saved, and never moved again. Such a mob is now left alone; everything else is pushed as before. Mobs frozen earlier stay frozen. `repulsorSkipsOwnBlock` under `[powersuits]`.

## Changed

**A freshly installed Shock Absorber works.** Its one slider starts at zero, and at zero the module took nothing off a fall and cost nothing, switched on or off, until you found the Module Tweak screen and raised it. A slider at zero now counts as full: the whole fall, as far as the battery pays, for 100 FE a block. Any other slider position works as before, and switching the module off is how to take fall damage on purpose. `shockAbsorberZeroSliderIsFull` under `[powersuits]`.

# BSP-Mod Fixes 0.20.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3, MFFS (Modular Force Field System) 5.1.29, Deep Resonance 1.20-5.0.6, Iron Furnaces 4.1.8, Voltaic 1.20.1-1.2.2 with Mekanism and Curios, Evolved Mekanism 1.3.0-fix3 with Elytra Slot and Curios, and Integrated Dynamics 1.31.5 with Cyclops Core and Common Capabilities (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.75.0.243 or 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix (JEI 15.75 has that fix itself).

## Added

**Two diagnostics for the chunk reload race, so the mod behind it can be named.** F-51 logs, once per thread and calling class, the first time a thread other than the server's changes a chunk's block entity map (even a mere reader does, when it meets a removed block entity), with the full stack: that race is what made chunk unloads crash the server. F-52 logs, for the chunks you list in `chunkWatchAreas` under `[diagnostics]` in `bsp_mod_fixes-server.toml` (for example `["allthemodium:the_other 464 464 468 468"]`; empty by default, so nothing is logged until you fill it), every chunk ticket added or removed with who asked for it, and every load and unload, one INFO line each, so what keeps reloading an area with nobody near can be read from the log. Both are switches under `[diagnostics]`, both on by default, and neither changes anything in the game.

## Changed

**The chunk unload fix (F-48) now survives a write from another thread.** 0.17.0 copied the chunk's block entity map before walking it, which protects against a mod changing it from the server thread, but its copy itself was still a walk of the live map, so another thread changing the map at that moment crashed the server inside the fix. Every copy is now retaken, up to five times, when the map changes under it; if five copies fail, the unload's two passes and its clear run from the next server task instead, so the chunk's block entities still get their `onChunkUnloaded` and `setRemoved`; only a second failure there skips them. One WARN per chunk names the chunk and says whether F-51 saw an off-thread writer for it.

# BSP-Mod Fixes 0.19.1

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3, MFFS (Modular Force Field System) 5.1.29, Deep Resonance 1.20-5.0.6, Iron Furnaces 4.1.8, Voltaic 1.20.1-1.2.2 with Mekanism and Curios, Evolved Mekanism 1.3.0-fix3 with Elytra Slot and Curios, and Integrated Dynamics 1.31.5 with Cyclops Core and Common Capabilities (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.75.0.243 or 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix (JEI 15.75 has that fix itself).

## Changed

**JEI 15.75 does the JEI start fix itself, so F-19 now steps aside there.** JEI 15.75.0.243's start observer waits for the login's tag packet before starting, the very thing F-19 (0.9.0) did for 15.74. On 15.75 the fix is skipped with one log line saying so; on 15.74 it applies as before. 0.19.0 had applied it on 15.75 as well, where it did nothing useful. Nothing else changes; the EMI fixes are unaffected by the JEI update.

# BSP-Mod Fixes 0.19.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3, MFFS (Modular Force Field System) 5.1.29, Deep Resonance 1.20-5.0.6, Iron Furnaces 4.1.8, Voltaic 1.20.1-1.2.2 with Mekanism and Curios, Evolved Mekanism 1.3.0-fix3 with Elytra Slot and Curios, and Integrated Dynamics 1.31.5 with Cyclops Core and Common Capabilities (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.75.0.243 or 15.74.0.234 for the EMI fixes; any JEI 15.74 or 15.75 build for the JEI fix.

## Changed

**Ready for JEI 15.75 and Cyclops Core 1.22.5.** The pack moved to JEI 15.75.0.243 and Cyclops Core 1.22.5. The JEI start fix (F-19) was made to apply to 15.75 builds as well as 15.74 (0.19.1 reverses that: JEI 15.75 has the fix itself, see above), and every JEI interface the EMI fixes implement is the same, so those need nothing. The Integrated Dynamics fixes (F-49, F-50) read nothing of Cyclops Core that changed. No fix behaves differently; a 0.18.0 client on JEI 15.75 would only have lost F-19.

# BSP-Mod Fixes 0.18.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3, MFFS (Modular Force Field System) 5.1.29, Deep Resonance 1.20-5.0.6, Iron Furnaces 4.1.8, Voltaic 1.20.1-1.2.2 with Mekanism and Curios, Evolved Mekanism 1.3.0-fix3 with Elytra Slot and Curios, and Integrated Dynamics 1.31.5 with Cyclops Core and Common Capabilities (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix.

## Added

**An Integrated Dynamics network with a stale part record no longer crashes the server.** F-49, for Integrated Dynamics 1.31.5: when a network shut itself down because its last cable was gone, or an element was removed, it asked every part for its state with no guard; if a part had left its cable while the network still listed it, the whole server went down with "Exception in server tick loop". Such a record is now skipped and dropped, and the server log names the position and side once, so the cable can be looked at.

**A part removed from a cable that has just loaded no longer leaves a stale record behind.** F-50, for Integrated Dynamics 1.31.5: in the moments after a chunk loads, a cable has not yet re-attached to its network, and a part removed then told no network it was going. The saved network that still lists it is now told, so nothing is left for F-49 to meet. Both fixes apply only beside exactly Integrated Dynamics 1.31.5 with Cyclops Core and Common Capabilities, and `skipDanglingParts` in `bsp_mod_fixes-server.toml` turns them off.

# BSP-Mod Fixes 0.17.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3, MFFS (Modular Force Field System) 5.1.29, Deep Resonance 1.20-5.0.6, Iron Furnaces 4.1.8, Voltaic 1.20.1-1.2.2 with Mekanism and Curios, and Evolved Mekanism 1.3.0-fix3 with Elytra Slot and Curios (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix.

## Added

**The server no longer crashes with ConcurrentModificationException when a chunk unloads.** F-48, for Minecraft 1.20.1 itself: when a chunk unloads, the game tells each of its block entities that the chunk is going and then that they are removed, walking its own list of them as it goes. If any mod's block entity reacts by looking a neighbour up in that chunk, or by changing a block there, the list changes under the game's feet and it crashes at the end of the pass with "Exception ticking world", and the chunk's block entities are left half-removed. The walk now runs over a copy, so the unload always finishes; the first time a block entity of some type does this the server log names it, its position and its dimension, so the mod at fault can be found; and any block entity created during the unload is removed with the chunk. `unloadOverCopies` in `bsp_mod_fixes-server.toml` turns it off.

# BSP-Mod Fixes 0.16.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3, MFFS (Modular Force Field System) 5.1.29, Deep Resonance 1.20-5.0.6, Iron Furnaces 4.1.8, Voltaic 1.20.1-1.2.2 with Mekanism and Curios, and Evolved Mekanism 1.3.0-fix3 with Elytra Slot and Curios (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix.

## Added

**The Rail Gun no longer shoots once and goes dead until you change weapon.** F-47, for Modular Powersuits 2.3.13: the Rail Gun's 15-tick cooldown was counted down only while its module was switched on, but the trigger never checked that, so a Rail Gun whose module was off (by a toggle key, the Tinker Table's toggle, or possibly an unlucky default) fired once and then nothing counted its cooldown down; changing weapon happened to reset it, so it fired once more. The cooldown now runs by the game clock inside the shot itself and ends 15 ticks after each shot whether the module is on or off. A fist from before this fix fires at once. Changing weapon still resets the cooldown, as before.

# BSP-Mod Fixes 0.15.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3, MFFS (Modular Force Field System) 5.1.29, Deep Resonance 1.20-5.0.6, Iron Furnaces 4.1.8, Voltaic 1.20.1-1.2.2 with Mekanism and Curios, and Evolved Mekanism 1.3.0-fix3 with Elytra Slot and Curios (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix.

## Added

**Silk Touch no longer drains 50,000 FE a tick, and the server's setting for it counts.** F-45, for Numina 2.3.13 and Modular Powersuits 2.3.13: Powersuits' Fortune, Silk Touch and Aqua Affinity modules asked for their settings under a config section named `Mining_Enchantment`, while Powersuits' own config file writes them under `Mining_Enhancement`, beside the other mining modules, and never writes a `Mining_Enchantment` section (one added by hand is removed on load). So the file's values were never read: Silk Touch cost the code's 50,000 FE every tick it was switched on, however the server set it, and the three modules could not be disallowed. The modules now read the section the file has, so `base_silkTouchEnCon` (2,500 by default) and `isAllowed` apply. One default differs: Aqua Affinity's `base_energyCon` is 0.0 in Powersuits' file where its code charged 50,000 FE a tick, so Aqua Affinity is free until the server sets that key.

**The Rail Gun no longer plays the charging animation and glitches.** F-46, for Modular Powersuits 2.3.13: the Rail Gun fires the moment it is clicked, but Powersuits also started a 25-tick "item use" on every click, shot or not, and the Power Fist shows the bow pose for any use, so each click drew the Plasma Cannon's charge look for 25 ticks and a click during the Rail Gun's cooldown restarted it with nothing fired. The shot, its cooldown, sound and recoil are unchanged; the fist is simply never "in use" for the Rail Gun. With the use gone, a click no longer slows the player for a second and a half, and a held button fires at the cooldown's rate (every 16 ticks) instead of once per animation.

# BSP-Mod Fixes 0.14.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3, MFFS (Modular Force Field System) 5.1.29, Deep Resonance 1.20-5.0.6, Iron Furnaces 4.1.8, Voltaic 1.20.1-1.2.2 with Mekanism and Curios, and Evolved Mekanism 1.3.0-fix3 with Elytra Slot and Curios (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix.

## Added

**A force field projector no longer errors on a background thread when a player arrives.** F-43, for MFFS 5.1.29: the projector worked out which field blocks to build next on a background thread while reading things the server was changing at that moment, and with a Fusion module a player arriving at the base made it throw an error and skip that round. The work now runs on the server thread between ticks, as the building itself always did. `selectOnServerThread` under `[mffs]` in `bsp_mod_fixes-server.toml` turns it off.

**A force field no longer loads and drops the chunks around it over and over.** F-44, for MFFS 5.1.29: a projector whose field reached beyond the loaded area pulled every chunk it touched into memory, dropped it a tick later, and did it again at least once a minute for as long as it ran, each time creating and killing that chunk's field blocks; on a busy server that was a million dead block entities an hour, memory climbing until the server was killed, and lag spikes at every clean-up. The field now stays within the chunks a player or a chunk loader keeps: the projector's selection, its teardown, the Fusion module's removals and the field blocks' own load no longer load chunks, and field blocks in unloaded chunks simply stay as they were saved. `fieldStaysInLoadedChunks` under `[mffs]` in `bsp_mod_fixes-server.toml` turns it off.

# BSP-Mod Fixes 0.13.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3, MFFS (Modular Force Field System) 5.1.29, Deep Resonance 1.20-5.0.6, Iron Furnaces 4.1.8, Voltaic 1.20.1-1.2.2 with Mekanism and Curios, and Evolved Mekanism 1.3.0-fix3 with Elytra Slot and Curios (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix.

## Added

**The HDPE Reinforced Elytra no longer crashes the game.** F-42, for Evolved Mekanism 1.3.0-fix3 beside Elytra Slot: Evolved Mekanism makes fourteen items wearable in Curios slots, thirteen of Mekanism's and its own Portable Hazmat Suit, Mekanism's HDPE Reinforced Elytra among them, and Elytra Slot already makes every elytra wearable in its back slot. Both gave that one item the same Curios capability, which Forge refuses, so the first time anything looked at an HDPE Reinforced Elytra the game crashed: typing in the creative inventory's search, a tooltip in JEI or EMI, or a server handling one in an inventory. Evolved Mekanism now leaves the elytra to Elytra Slot; the other thirteen items are untouched. From the code, the elytra still fits and flies from either mod's slot; the in-game check is on the list.

# BSP-Mod Fixes 0.12.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3, MFFS (Modular Force Field System) 5.1.29, Deep Resonance 1.20-5.0.6, Iron Furnaces 4.1.8 and Voltaic 1.20.1-1.2.2 with Mekanism and Curios (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix.

## Added

**No more "Error Rendering" cards in EMI from a machine's screen.** F-41, for EMI 1.1.24, client only: open a machine such as Ender IO's Enchanter, Alloy Smelter, SAG Mill, Slice'N'Splice or Soul Binder, look up its recipes in EMI, and every recipe showed "Error Rendering". EMI's JEI layer was written against an older JEI and lacks three things the pack's JEI asks of it when a machine has a JEI recipe transfer, the "+" button; the same happened in the machine screens of Apotheosis, Botania, Farmer's Delight, Integrated Dynamics, Mekanism, Railcraft and RFTools Control. The three are now supplied, the recipes show, and the "+" transfer works from those screens.

# BSP-Mod Fixes 0.11.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3, MFFS (Modular Force Field System) 5.1.29, Deep Resonance 1.20-5.0.6, Iron Furnaces 4.1.8 and Voltaic 1.20.1-1.2.2 with Mekanism and Curios (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix.

## Added

**The Portable Hazmat Suit now protects against Nuclear Science radiation.** F-40, for Voltaic 1.20.1-1.2.2, the library that runs Nuclear Science's radiation: it only ever looked at the four armour slots when it worked out how much of a dose gets through, so Evolved Mekanism's Portable Hazmat Suit, which sits in a Curios slot, protected against Mekanism's radiation and not against Nuclear Science's. The dose that gets past your armour is now also reduced by the shielding of what you wear in your Curios slots, the way Mekanism itself counts it: the suit switched on blocks it all, switched off it does nothing, and your Geiger counter still reads the field. `curioRadiationShielding` under `[voltaic]` in `bsp_mod_fixes-server.toml` turns it off.

# BSP-Mod Fixes 0.10.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3, MFFS (Modular Force Field System) 5.1.29, Deep Resonance 1.20-5.0.6 and Iron Furnaces 4.1.8 (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix.

## Added

**Ballistix blast debris no longer trips Deep Resonance.** F-38, for Deep Resonance 1.20-5.0.6: Deep Resonance watches every block placed, to notice shielding blocks (obsidian, dense obsidian, dense glass, lead blocks) going up near a radiation source, and reads the world from whoever placed the block. A block placed by nobody, which is what a Ballistix blast's debris is when the blast was set off by redstone or by another blast, made it throw an error on the server; Neruina then froze the falling block and told every player about an error, and a server without Neruina would have crashed. The handler now reads the world from the event itself when nobody placed the block, so the block is still noticed as shielding. `placeEventsWithoutPlacer` under `[deepResonance]` in `bsp_mod_fixes-server.toml` turns it off.

**A player's Iron Furnaces list no longer grows on every login.** F-39, for Iron Furnaces 4.1.8: the mod remembers on each player where they placed their furnaces, for the Million Furnace, and when that memory loads it adds the saved entries to what it already has instead of replacing it. With the inventory sync restoring a player's data at login on top of the server's own copy, the list doubled every login; one player's file reached two million entries for two furnaces and froze the server for four minutes whenever they joined. The list is now replaced when it loads and duplicates are dropped, with one line in the server log naming the player when anything was dropped, and a warning when a player has more furnaces than `maxFurnacesPerPlayer` (4096; nothing is removed). `repairFurnaceList` under `[ironFurnaces]` in `bsp_mod_fixes-server.toml` turns it off.

# BSP-Mod Fixes 0.9.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3 and MFFS (Modular Force Field System) 5.1.29 (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix.

## Added

**Viewing certain recipes with a storage screen open no longer crashes the game.** F-37, for EMI 1.1.24, client only: with a Refined Storage grid, a Mekanism QIO crafting window or a Formulaic Assemblicator open, looking at Mekanism's Laser Tractor Beam, EnderStorage's three recolour recipes or Quark's dirty glass in EMI crashed the game to the desktop. EMI's layer for those screens assumed every shaped recipe has nine ingredient slots, and these have fewer. The layout now uses the slots there are and pads the rest, as EMI does for its own recipes. `clampJeiTransferSlots` in `bsp_mod_fixes-client.toml` turns it off.

# BSP-Mod Fixes 0.8.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9, Compact Machines 6.0.3 and MFFS (Modular Force Field System) 5.1.29 (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix.

## Added

**MFFS force fields stop stalling the server and freezing players.** Three fixes for Modular Force Field System 5.1.29, each with its own switch in `bsp_mod_fixes-server.toml` under `[mffs]`.

- F-34: the sponge module drains fluids by sampling. It used to copy every position inside the field every three seconds, shuffle the copy and walk it, loading parts of the world as it went: a field eight chunks across each way is seventeen million positions and about a gigabyte of memory, and the server stalled on every pass. Now it picks a few hundred random spots inside the field in loaded chunks and dries what it finds there, waterlogged blocks included (which it never dried before). Modded fluids were always handled. `fixSponge` turns it off; `spongeMaxInteriorBlocks` can forbid the sponge in fields over a chosen size.
- F-35: a force field over the server's size limit is not projected. MFFS put no bound on a field. The limits are `maxFieldBlocks` (default 100,000 field blocks, about a cube four chunks across each way; 0 for none) and `maxFieldRadius` (default off). A projector asked for a bigger field builds nothing, removes what it had built, and players within fifteen blocks of it read "This force field is too large for this server" once a minute; the server log says so once. **Fields built before the limit go the next time their projector starts up or has a module changed.**
- F-36: a force field block's projector, camouflage and glow travel in the chunk data. Every field block is a block entity, and as each chunk arrived the player's game asked the server for every one of them one by one, then re-drew and re-lit each as its answer came: thousands of round trips per chunk near a large field, and a player near a field of twenty chunks froze. Now the data arrives with the chunk and the game asks for nothing; a block placed in front of a watching player still asks once, as before. `syncFieldBlocksInChunks` turns it off.

The settings are in `docs/CONFIG.md`: five under `[mffs]` in `bsp_mod_fixes-server.toml`.

# BSP-Mod Fixes 0.7.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, each skipped with one log line beside any other build: AdvancedAE 1.3.6-1.20.1, Gobber 2 2.8.9 and Compact Machines 6.0.3 (client and server). Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix.

## Added

**Compact Machines stops costing the server and the client what it did.** An audit of Compact Machines 6.0.3, the last build for 1.20.1, found four ways it wastes time and memory. Each has its own switch in the config.

- F-28: a machine block loading no longer makes the server write every loaded room to disk and wait for the disk. It did, once per machine, each time a chunk holding machines loaded.
- F-29: a room runs only while a machine block bound to it is itself loaded (a player nearby, a chunk loader, an anchor), or while a player is inside it. Compact Machines kept every room that had a tunnel loaded for good, from server start, whether or not anyone was online, even after its machine was broken. **Players who relied on a room running with nobody near and nothing keeping its machine loaded will see it stop a few seconds after they leave.**
- F-30 (client): the room preview, the look inside a machine on a right click with an empty hand, gives back its memory when it closes. It kept about 54 MB of working memory and several screen-sized images per look for the rest of the session. This is what the Compact Machines Preview Fixer mod does for 1.21.1.
- F-31: the server sends a player at most one preview a second, without the contents of the room's chests and machines (signs keep their text), refuses a room too large to send, and can have previews turned off. Before, any player could have any room captured, contents and all, on every click.

The settings are in `docs/CONFIG.md`: eight under `[compactMachines]` in `bsp_mod_fixes-server.toml`, one in `bsp_mod_fixes-client.toml`.

# BSP-Mod Fixes 0.6.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional: AdvancedAE 1.3.6-1.20.1 (client and server) for the quantum armor fix, and Gobber 2 2.8.9 (client and server) for the dragon armour fix; with any other build of either, that fix is skipped and one log line says why. Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix.

## Added

**Gobber 2's dragon armour flight holds on a server.** Players in the full dragon set found that creative flight made them vibrate and often refused to come on with the double tap. Gobber's armour sends the player's abilities to the other side every tick, for every piece worn, from the client and from the server alike, and the game then overwrites each side's "flying" flag with the other side's stale copy; on a server, where a message takes a moment to cross, the flag echoes on and off for ever. Single player never showed it. Gobber's own tracker has the same reports for this build, which is the last one for 1.20.1.

- F-27: the dragon armour sends the update only when something changed (the grant when the set is completed, the revoke when a piece comes off), and never from the client. The double tap turns flight on and it stays on. `fixDragonFlight` in `bsp_mod_fixes-server.toml` turns the fix off, for the day Gobber fixes it itself; a change there reaches each client at its next login.

The new server setting is in `docs/CONFIG.md`.

# BSP-Mod Fixes 0.5.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional: AdvancedAE 1.3.6-1.20.1 (client and server) for the quantum armor fix; with any other AdvancedAE it is skipped and one log line says why. Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the JEI fix.

## Added

**Modular Powersuits no longer leaves a flying speed on the player.** A player who had used Powersuits' Glider, Sprint Assist or Jump Assist could later fly at absurd speed in anyone's creative flight (AdvancedAE's Flight card, for one): those modules change the player's creative flying speed every tick they run and never put it back, and the game saves that speed with the player. Powersuits' own flight never uses it.

- F-24: the three modules leave the flying speed as they found it, and a survival or adventure player's stored speed is put back to vanilla's once a second, with one line in the server log per reset, so every player already affected heals on their next join. Creative and spectator players are left alone. `keepFlyingSpeed` in `bsp_mod_fixes-server.toml` turns the reset off.

**The quantum armor shows what it absorbs.** AdvancedAE's quantum armor takes 30 % of the damage left after the armor out of the four pieces' AE charge, a quarter each, and never said so; against the armor's own 80 % and a buffer of hundreds of millions of AE nobody could see it work.

- F-25: a suit readout. While any quantum piece is worn, a plate slides in at the screen's left edge above the hotbar with the suit's charge as a bar and figure; for three seconds after a hit a damage row shows the hit, the share the suit took and the AE it paid. A tab on the plate's edge collapses it to the tab alone, by the key binding "Toggle quantum suit readout" (unbound by default, under BSP-Mod Fixes in Controls) or a click on the tab with the inventory open; collapsed stays collapsed until opened again (`bsp_mod_fixes-client.toml`). The absorption itself is unchanged.
- F-26: Powersuits' HUD energy meter shows only while a Powersuits piece is worn or a Power Fist held. It used to appear for anyone wearing energy-storing armor from any mod, the quantum set included.

The new server setting is in `docs/CONFIG.md`. An affected player can also be put right at once with `/catnip util flySpeed reset <name>` (Create's bundled Catnip, operators).

# BSP-Mod Fixes 0.4.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.74.0.234 for the EMI fixes; any JEI 15.74 build for the new fix.

## Added

**Mekanism's recipes show on a server as they do in single player.** On a dedicated server, JEI showed no Metallurgic Infuser recipe for Infused Alloy, nor most of Mekanism's ore processing, and the Electrodynamics family's fluid recipes (sulfates, acids, ethanol, the nuclear fuel chain) were missing too. The cause is in JEI 15.74: it starts the moment the server's recipes arrive, which in Minecraft 1.20.1 is just before the server's tags arrive, so every mod that looks a tag up while handing JEI its recipes saw an empty tag. Mekanism quietly dropped every recipe with a tag input, and Electrodynamics' failed on the way in. Single player was fine because the local server has its tags ready first.

- F-19: JEI starts only after the server's tags have arrived. Two lines in the client log mark the hold and the release; JEI then starts a moment later than it did, with everything in place. Applies to any JEI 15.74 build whose start code is as expected; with another JEI it is skipped and one log line says why. Client only; a dedicated server skips it.

# BSP-Mod Fixes 0.3.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.74.0.234. Nothing extra for the two new fixes; they matter on clients that switch servers through a Velocity proxy with Forge Client Reset Packet.

## Added

**Server switches no longer drop the connection.** Switching servers through Velocity with Forge Client Reset Packet sometimes ended in "Internal Exception: io.netty.handler.codec.EncoderException: java.io.IOException: Can't serialize unregistered packet" the instant the reset finished. The cause is a race in Minecraft 1.20.1 itself: a packet a client mod sent while the world was unloading was queued for the old protocol, the reset moved the connection to the login protocol, and vanilla then wrote the old packet anyway.

- F-16: a packet queued before a server switch moved the connection to another protocol is dropped instead of closing the connection. One warning line in the client log names the packet and, for a mod channel, the channel, so the mod that sends during a switch can be found.
- F-17: a disconnected screen set from the network thread is opened on the render thread instead. When a switch failed, Client Reset Packet opened the screen from the wrong thread, which crashed clients that carry the Fabric Screen API (Forgified Fabric API, pulled in by Enhanced Block Entities) with "The current screen (DisconnectedScreen) has not been correctly initialised". Those clients now see the disconnected screen.

Both apply only to the client's own connection; on a dedicated server F-16 is inert and F-17 is skipped.

# BSP-Mod Fixes 0.2.0

Minecraft 1.20.1, Forge 47.3.10 or newer, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly. Optional, client only: EMI 1.1.24+1.20.1+forge with JEI 15.74.0.234.

## Added

**Tinkers' Construct recipes render in EMI.** EMI's JEI compatibility layer stopped at an older JEI API and Tinkers calls the newer methods, so every Tinkers category in EMI showed "Error rendering" and entity melting and severing were empty. Five fixes, applied only when EMI 1.1.24+1.20.1+forge is loaded and only on the client; without EMI, or with another EMI version, they are skipped and one log line says why.

- F-11: a null entry in a JEI ingredient list (which JEI's API allows) becomes an empty EMI stack instead of dropping the whole recipe. Tinkers passes null for every entity without a spawn egg, so entity melting and severing show their recipes.
- F-12: EMI's JEI tooltip builder gains `getLines()` (a live list, so a plugin's edits change what EMI draws), `clear()`, `clearIngredient()` and `addKeyUsageComponent()`.
- F-13: a fluid's amount line is offered to the plugin under JEI's key, so Tinkers' "1 Ingot" and nugget lines replace EMI's "1,000 mB" line instead of sitting beside it.
- F-14: EMI's recipe extras builder gains the JEI 15.56 widget methods (drawables, arrows, plus signs, flames, tooltip areas, buttons) with their tooltips, so Tinkers' arrows, icons and hover areas draw and animate.
- F-15: JEI text widgets are drawn (EMI returned them without drawing them), so Tinkers' titles, temperatures and times show.

## Changed

**Log flooding closed.** The refusal and clamp warnings of F-1 and F-2 are throttled to one per player every ten seconds, with a count of the lines held back, so a hostile client cannot fill the server log.

**Kinetic Generator in single player.** Its position memory is touched by the server thread only. In single player the client's player shares its entity id with the server's, so a jump on the client could cost a tick's credit on the server.

**Forge range.** The mod now asks for Forge 47.3.10 or newer, the first version that hands the loading context to a mod constructor; older 47.x would have refused to load it anyway.

**Startup report.** On a dedicated server the EMI fixes are reported as skipped ("client-side only") instead of waiting for classes that never load there.

# BSP-Mod Fixes 0.1.0

First release. Minecraft 1.20.1, Forge 47.4, Java 17. Needed on the client and the server. Requires Numina 2.3.13 and Modular Powersuits 2.3.13 exactly: if either is updated the game refuses to start until this mod is updated too.

## What it does

Ten fixes for Modular Powersuits and Numina, patched in place with mixins and event handlers; nothing of theirs is shipped or changed. Each fix is aimed at the exact line that was wrong, and each has a headless test. The server log lists the fixes once loading is complete.

## Fixed

**The suit ticked twice a tick (F-3).** Numina's tick handler never looked at the tick phase, and Forge fires the event at the start and the end of every tick, so every module ran twice: double jetpack thrust and drain, double Night Vision cost, double cooling. The suit ticks once now, at the start. Thrust and drain halve with it; the server settings in the description re-tune the jetpack, the jet boots and the kinetic generator.

**Powersuits' player update ran on every living event (F-4).** It subscribed to the base event, so it ran for every hurt, jump, fall, death and drop of every creature on the server, rewriting the player's fall distance each time. It runs on the player's tick only.

**Night Vision charged every tick (F-5).** It refreshed the effect whenever under 500 ticks remained but applied a 300-tick effect, so every tick qualified and cost 100 FE (4,000 FE a second with the double tick). It refreshes under 220 ticks with a 400-tick effect: one charge about every 9 seconds, and no flicker.

**The Kinetic Generator paid almost at random (F-6).** It sampled the walked distance one tick in twenty, only when the player happened to be on the ground at that tick, and its "not generating" branch fell through and paid while flying. It pays its rate per block walked, every tick, on the server, and nothing while airborne, flying, riding, or for a teleport.

**The Shock Absorber was all or nothing (F-7).** A battery that could not pay for the whole fall absorbed none of it, which is why it failed after jetpacking, and its multiplier ran to ten times the fall. The slider sets the share of the fall absorbed (0 to 100 %), the battery pays its cost per block, and a short battery absorbs the part it can pay for. Falls of three blocks or less are left alone as before. The old landing sound is not played.

**The Energy Shield was plain armor that never used energy (F-8).** Powersuits added the shield's points to the armor attribute, its energy drain was dead code (the armor cannot be depleted, so Forge never called it), and its tick switched the module off for good whenever energy dipped under one hit's cost. The shield now absorbs part of each hit for energy: 4 % per point as vanilla armor does, 80 % at most, at the module's FE per point absorbed; with less energy it absorbs what it can pay for; damage that bypasses armor is untouched; the armor bar no longer rises; knockback resistance stays; the module stays on.

**Raw translation keys everywhere (F-9).** Numina ships its English as `us_en.json`, which Minecraft never loads, so every Numina name showed as its key; Powersuits lacked a keybinding name for every module and a few screen titles. Two small language files in this jar fill the gaps: all of Numina's plus the keys its code uses, and only the keys Powersuits lacks.

## Security

**Free modules through the creative-install packet (F-1).** The Tinker Table's creative-install packet put a fully charged module into a worn item and Powersuits' server handler never checked the game mode, so any modified client could install any module for free in survival. It is refused unless the sender is in creative mode, and the log names the player.

**Unchecked slider values (F-2).** A module tweak packet carries a raw number that Numina stored unchecked, so a modified client could send 1000 for a thousand times the thrust or a negative energy use. Values are clamped to the slider's own 0..1 before they are stored (NaN and infinity become 0), and the log names the player.

## Added

**Fire immunity as a setting (F-10).** Numina puts out a burning player who wears or holds a modular item while the suit's heat is under 95 % of its maximum. The new `bsp_mod_fixes-server.toml` has `suitClearsFire`: `true` (the default) keeps that, `false` lets the fire burn as on anyone else.
