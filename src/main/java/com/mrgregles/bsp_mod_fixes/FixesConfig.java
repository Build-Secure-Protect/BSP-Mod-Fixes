package com.mrgregles.bsp_mod_fixes;

import com.mrgregles.bsp_mod_fixes.fix.chunks.ChunkWatch;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.Collections;
import java.util.List;

/** Server config, {@code bsp_mod_fixes-server.toml} in the world's serverconfig folder. Documented in docs/CONFIG.md. */
public final class FixesConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue SUIT_CLEARS_FIRE;
    public static final ForgeConfigSpec.BooleanValue KEEP_FLYING_SPEED;
    public static final ForgeConfigSpec.BooleanValue FIX_DRAGON_FLIGHT;
    public static final ForgeConfigSpec.BooleanValue CM_SKIP_SAVE_ON_LOAD;
    public static final ForgeConfigSpec.BooleanValue CM_ROOMS_FOLLOW_MACHINES;
    public static final ForgeConfigSpec.IntValue CM_ROOM_RELEASE_SECONDS;
    public static final ForgeConfigSpec.BooleanValue CM_HARDEN_PREVIEW;
    public static final ForgeConfigSpec.BooleanValue CM_PREVIEWS;
    public static final ForgeConfigSpec.IntValue CM_PREVIEW_INTERVAL_SECONDS;
    public static final ForgeConfigSpec.BooleanValue CM_PREVIEW_HIDES_CONTENTS;
    public static final ForgeConfigSpec.IntValue CM_PREVIEW_MAX_KILOBYTES;
    public static final ForgeConfigSpec.BooleanValue MFFS_FIX_SPONGE;
    public static final ForgeConfigSpec.IntValue MFFS_SPONGE_MAX_INTERIOR_BLOCKS;
    public static final ForgeConfigSpec.IntValue MFFS_MAX_FIELD_BLOCKS;
    public static final ForgeConfigSpec.IntValue MFFS_MAX_FIELD_RADIUS;
    public static final ForgeConfigSpec.BooleanValue MFFS_SYNC_FIELD_BLOCKS;
    public static final ForgeConfigSpec.BooleanValue MFFS_SELECT_ON_SERVER_THREAD;
    public static final ForgeConfigSpec.BooleanValue MFFS_FIELD_STAYS_IN_LOADED_CHUNKS;
    public static final ForgeConfigSpec.BooleanValue CHUNKS_UNLOAD_OVER_COPIES;
    public static final ForgeConfigSpec.BooleanValue ID_SKIP_DANGLING_PARTS;
    public static final ForgeConfigSpec.BooleanValue DIAG_OFF_THREAD_TRACER;
    public static final ForgeConfigSpec.BooleanValue DIAG_CHUNK_WATCH_TRACER;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DIAG_CHUNK_WATCH_AREAS;
    public static final ForgeConfigSpec.BooleanValue DR_PLACE_EVENTS_WITHOUT_PLACER;
    public static final ForgeConfigSpec.BooleanValue IF_REPAIR_FURNACE_LIST;
    public static final ForgeConfigSpec.IntValue IF_MAX_FURNACES_PER_PLAYER;
    public static final ForgeConfigSpec.BooleanValue VOLTAIC_CURIO_RADIATION_SHIELDING;
    public static final ForgeConfigSpec.BooleanValue PS_GUARD_INSTALL_SCREEN;
    public static final ForgeConfigSpec.BooleanValue PS_SHOCK_ABSORBER_ZERO_SLIDER_IS_FULL;
    public static final ForgeConfigSpec.BooleanValue PS_PROTECT_EXTRA_BLOCKS;
    public static final ForgeConfigSpec.BooleanValue PS_AUTO_FEEDER_ON_DEMAND;
    public static final ForgeConfigSpec.BooleanValue PS_AUTO_FEEDER_SKIPS_SPECIAL_FOOD;
    public static final ForgeConfigSpec.BooleanValue PS_REPULSOR_SKIPS_OWN_BLOCK;
    public static final ForgeConfigSpec.BooleanValue PS_INSTALL_RECIPE_NEEDS_ROOM;
    public static final ForgeConfigSpec.BooleanValue PS_MODE_CHANGE_NEEDS_MODE_ITEM;
    public static final ForgeConfigSpec.BooleanValue PS_CHARGING_BASE_DROPS_BATTERY;
    public static final ForgeConfigSpec.BooleanValue PS_ENCHANTMENT_NEEDS_MODULE_AND_ENERGY;
    public static final ForgeConfigSpec.BooleanValue PS_INVISIBILITY_NEEDS_POWER;
    public static final ForgeConfigSpec.BooleanValue PS_DEBUG_MODULE_SILENT;
    public static final ForgeConfigSpec.BooleanValue PS_ARMOR_STAND_LIVE_VIEW;
    public static final ForgeConfigSpec.BooleanValue PS_AQUA_AFFINITY_ON_THE_FIST;
    public static final ForgeConfigSpec.BooleanValue PS_LEAF_BLOWER_WORKS;
    public static final ForgeConfigSpec.IntValue PS_LEAF_BLOWER_MAX_BLOCKS;
    public static final ForgeConfigSpec.BooleanValue PS_CLIMB_ASSIST_STEPS_UP;
    public static final ForgeConfigSpec.BooleanValue PS_SHEARS_GIVE_SHEAR_DROPS;
    public static final ForgeConfigSpec.BooleanValue PS_SPRINT_BONUS_ONLY_WHILE_MOVING;
    public static final ForgeConfigSpec.BooleanValue PS_SELECTIVE_MINER_KEEPS_ITS_LIMIT;
    public static final ForgeConfigSpec.BooleanValue PS_BLINK_DRIVE_LANDS_IN_FREE_SPACE;
    public static final ForgeConfigSpec.BooleanValue PS_RIFT_NEEDS_A_SAFE_SPOT;
    public static final ForgeConfigSpec.BooleanValue PS_PARACHUTE_YIELDS_TO_GLIDER;
    public static final ForgeConfigSpec.BooleanValue PS_COOLING_NEEDS_POWER;
    public static final ForgeConfigSpec.BooleanValue PS_HARVEST_NEEDS_POWERED_MODULE;
    public static final ForgeConfigSpec.BooleanValue PS_SUIT_FOV_STAYS_NORMAL;
    public static final ForgeConfigSpec.BooleanValue PS_ENCHANTMENT_CHARGED_PER_BLOCK;
    public static final ForgeConfigSpec.BooleanValue ATM_PAD_GIVES_ITSELF_BACK;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("fire");
        SUIT_CLEARS_FIRE = b.comment(
                "Numina puts out a burning player who wears or holds a modular item while the suit's heat is under 95% of its",
                "maximum, which makes suit wearers all but immune to fire aspect and flame.",
                "true keeps that Powersuits behaviour; false lets the fire burn as on anyone else.")
                .define("suitClearsFire", true);
        b.pop();
        b.push("flight");
        KEEP_FLYING_SPEED = b.comment(
                "Modular Powersuits' Glider, Sprint Assist and Jump Assist modules changed the player's creative flying speed and",
                "never put it back; vanilla saves that speed with the player, and creative flight (AdvancedAE's Flight card) then",
                "uses it. The modules no longer change it. true also puts a survival or adventure player's stored speed back to",
                "vanilla's 0.05 once a second when it is anything else, with one log line (creative and spectator players are left",
                "alone); false leaves every stored speed as it is.")
                .define("keepFlyingSpeed", true);
        b.pop();
        b.push("gobber");
        FIX_DRAGON_FLIGHT = b.comment(
                "Gobber 2's dragon armour sends the player's abilities to the other side every tick, for every piece worn, on the",
                "client and on the server; each side then overwrites its flying flag with the other's stale copy, so on a server",
                "creative flight flickers on and off and the double tap will not hold. true sends the update only when the",
                "flags changed, and never from the client; false leaves Gobber's behaviour as it is (for when Gobber fixes it",
                "itself). Only read while exactly Gobber 2.8.9 is loaded; any other Gobber skips the fix whatever this says.",
                "A change on a running server reaches each client at its next login (Forge sends this file to clients at login only).")
                .define("fixDragonFlight", true);
        b.pop();
        b.push("compactMachines");
        CM_SKIP_SAVE_ON_LOAD = b.comment(
                "Compact Machines saves and flushes every loaded chunk of its room dimension to disk, on the server thread, each",
                "time a machine block loads or is placed and each time a Chunkloader upgrade is applied or removed: the work of",
                "/save-all flush, once per machine. true skips that save (rooms are still force-loaded and released exactly as",
                "before, and are saved with the world's normal saves); false leaves Compact Machines' behaviour as it is.",
                "Only read while exactly Compact Machines 6.0.3 is loaded; any other build skips the fix whatever this says.")
                .define("skipSaveOnLoad", true);
        CM_ROOMS_FOLLOW_MACHINES = b.comment(
                "Compact Machines force-loads the room of every machine that has a tunnel, saves that with the world, and never",
                "releases it except when a machine bound to it loads again with no tunnel left: not when the machine's own chunk",
                "unloads, not when its owner leaves, not when the machine is broken.",
                "true keeps a room loaded only while a machine block bound to it is itself loaded (by a player nearby, a chunk",
                "loader, a BSP-Core Anchor), or while a player is inside it; the room is released a few seconds after the last",
                "such machine unloads or is broken, and the forced flags saved in the room dimension are cleared at each server",
                "start. The Chunkloader upgrade follows the same rule. false leaves Compact Machines' behaviour as it is; rooms",
                "this fix holds are released within a second and Compact Machines forces rooms again as machines load.",
                "Only read while exactly Compact Machines 6.0.3 is loaded.")
                .define("roomsFollowMachines", true);
        CM_ROOM_RELEASE_SECONDS = b.comment(
                "How long a room stays loaded after the last loaded machine bound to it has gone, in seconds, so a machine at the",
                "edge of a player's view does not load and unload its room over and over.")
                .defineInRange("roomReleaseSeconds", 5, 0, 600);
        CM_HARDEN_PREVIEW = b.comment(
                "A right click on a Compact Machine with an empty hand makes the server capture the whole room, every container's",
                "contents included, and send it to that player, for any player, any machine, as often as they click.",
                "true answers such a click by the four settings below; false leaves Compact Machines' behaviour as it is and the",
                "four settings are not read. Only read while exactly Compact Machines 6.0.3 is loaded.")
                .define("hardenPreview", true);
        CM_PREVIEWS = b.comment(
                "Whether the room preview exists at all. false: a right click with an empty hand captures nothing and the player",
                "is told previews are off; rooms are entered with the Personal Shrinking Device as before.")
                .define("previews", true);
        CM_PREVIEW_INTERVAL_SECONDS = b.comment(
                "The least time between two previews for one player, in seconds; a click sooner than that does nothing.")
                .defineInRange("previewIntervalSeconds", 1, 0, 60);
        CM_PREVIEW_HIDES_CONTENTS = b.comment(
                "true sends each block entity of the room as a player standing in it would receive it (its update data: a sign's",
                "text, a machine's visible state), not its full save, so the contents of chests, drives and machines stay on the",
                "server. false sends the full save, as Compact Machines does.")
                .define("previewHidesContents", true);
        CM_PREVIEW_MAX_KILOBYTES = b.comment(
                "The largest preview that is sent, in kilobytes of room data. A larger one is not sent and the player is told the",
                "room is too large to preview. The game cannot carry more than 1,048 kilobytes in one such packet.")
                .defineInRange("previewMaxKilobytes", 1000, 10, 1040);
        b.pop();
        b.push("mffs");
        MFFS_FIX_SPONGE = b.comment(
                "MFFS's sponge module copies every position inside the force field, shuffles the copy on the server thread and walks",
                "it every three seconds, loading chunks as it goes: a field of eight chunks' radius is seventeen million positions and",
                "about a gigabyte of memory, and the server stalls on every pass. true has the sponge draw a few hundred random",
                "positions inside the field in loaded chunks instead and drain the fluid it finds there, source and flowing alike, and",
                "empty waterlogged blocks; false leaves MFFS's behaviour as it is. Only read while exactly MFFS 5.1.29 is loaded; any",
                "other MFFS skips the fix whatever this says.")
                .define("fixSponge", true);
        MFFS_SPONGE_MAX_INTERIOR_BLOCKS = b.comment(
                "The largest field interior, in blocks, the sponge module works in while fixSponge is on: a sponge in a larger field",
                "drains nothing and the server logs one line a while. 0 means no limit. A cube of radius r has (2r+1)^3 interior",
                "blocks: 35,937 at one chunk, 2,146,689 at four chunks, 16,974,593 at eight.")
                .defineInRange("spongeMaxInteriorBlocks", 0, 0, Integer.MAX_VALUE);
        MFFS_MAX_FIELD_BLOCKS = b.comment(
                "The largest force field a projector may project, in field blocks (the positions its shape would fill). MFFS puts",
                "no bound on a field, and every field block is a block entity that each nearby client asks the server about one by",
                "one as its chunk arrives: a cube of eight chunks' radius is about 396,000 of them and froze a player's client. A",
                "projector whose field is over this limit projects nothing, removes what it had built, tells the players within 15",
                "blocks on their action bar once a minute and logs one line. 0 means no limit. A cube of radius r has about 24 r^2",
                "field blocks: 6,000 at one chunk, 98,000 at four chunks, 393,000 at eight. Only read while exactly MFFS 5.1.29 is",
                "loaded; any other MFFS skips the fix whatever this says.")
                .defineInRange("maxFieldBlocks", 100000, 0, Integer.MAX_VALUE);
        MFFS_MAX_FIELD_RADIUS = b.comment(
                "The largest radius a projector may project, in blocks from the field's centre along any axis (the largest Scale",
                "count on any side), judged beside maxFieldBlocks with the same effect. 0 means no limit; 128 is eight chunks.")
                .defineInRange("maxFieldRadius", 0, 0, Integer.MAX_VALUE);
        MFFS_SYNC_FIELD_BLOCKS = b.comment(
                "Every MFFS force field block is a block entity holding its projector's position, its camouflage and its glow, and",
                "MFFS sends none of that in the chunk packet: as each chunk arrives, the client asks the server for every field block",
                "one by one, the server answers each, and the client re-renders and relights each block as its answer comes (about",
                "4,100 round trips for one wall chunk of a field at eight chunks' radius); a client near a large field freezes. true",
                "puts each block's data into the chunk packet itself and has the client use it from there, asking only for a block",
                "placed into a chunk it already has; false leaves MFFS's behaviour as it is. Both sides read it (Forge sends this file",
                "to each client at login). Only read while exactly MFFS 5.1.29 is loaded; any other MFFS skips the fix whatever this says.")
                .define("syncFieldBlocksInChunks", true);
        MFFS_SELECT_ON_SERVER_THREAD = b.comment(
                "MFFS works out which of a force field's positions to build next on a background thread (the common ForkJoinPool),",
                "and that work reads the world and the frequency grid while the server thread changes them: with a Fusion module it",
                "throws ConcurrentModificationException (\"Error selecting force field blocks\") as a player's arrival loads the",
                "base, and its block-state reads load chunks from off the server thread. true runs that selection on the server",
                "thread between ticks instead (the field's geometry is still calculated in the background); false leaves MFFS's",
                "behaviour as it is. Only read while exactly MFFS 5.1.29 is loaded; any other MFFS skips the fix whatever this says.")
                .define("selectOnServerThread", true);
        MFFS_FIELD_STAYS_IN_LOADED_CHUNKS = b.comment(
                "MFFS's selection, its teardown, the Fusion module's removals and a field block's own load each read block states",
                "before asking whether the chunk is loaded, and such a read loads the chunk for one tick: every chunk a field touched",
                "beyond the loaded area was loaded and dropped at least once a minute while the projector ran, each time creating",
                "and killing the chunk's field block entities (a million dead tickers in a hundred minutes around one projector).",
                "true leaves positions in unloaded chunks alone, so no field work loads a chunk: field blocks there stay as saved and",
                "are completed where missing when their chunk is loaded for another reason; false leaves MFFS's behaviour as it is.",
                "Only read while exactly MFFS 5.1.29 is loaded; any other MFFS skips the fix whatever this says.")
                .define("fieldStaysInLoadedChunks", true);
        b.pop();
        b.push("deepResonance");
        DR_PLACE_EVENTS_WITHOUT_PLACER = b.comment(
                "Deep Resonance watches every block placed, to notice a shielding block (obsidian, dense obsidian, dense glass, a",
                "lead block) going up near a radiation source, and reads the level from the entity that placed it. Forge allows",
                "that entity to be missing: a block placed by no entity (Ballistix blast debris landing, when the blast was lit by",
                "redstone or a chain and has no owner) crashes the handler on the server thread; Neruina then suspends the debris",
                "and announces an error to every player, and a server without Neruina would crash. true has the handler read the",
                "level from the event itself when there is no entity, so the block is recorded as before; false dereferences the",
                "missing entity as Deep Resonance's own code did, so the same exception leaves the handler. Read on both sides (Forge sends this file to each client at login). Only read while",
                "exactly Deep Resonance 1.20-5.0.6 is loaded; any other build skips the fix whatever this says.")
                .define("placeEventsWithoutPlacer", true);
        b.pop();
        b.push("ironFurnaces");
        IF_REPAIR_FURNACE_LIST = b.comment(
                "Iron Furnaces keeps on every player the positions of the furnaces they placed (its Million Furnace reads them), and",
                "when that list loads from the player's data it adds the saved entries to whatever the list already holds instead of",
                "replacing it. A second load of the same player doubles the list: BSP-InventorySync's restore at login is one, so",
                "the list doubled on every login, and one player's file reached two million entries for two furnaces and froze the",
                "server for minutes at each login. true has the list replaced when it loads, keeping the first entry of each",
                "position and dropping duplicates, with one log line per load naming the player when anything was dropped; false leaves",
                "Iron Furnaces' behaviour as it is. Read on both sides (Forge sends this file to each client at login). Only read",
                "while exactly Iron Furnaces 4.1.8 is loaded; any other build skips the fix whatever this says.")
                .define("repairFurnaceList", true);
        IF_MAX_FURNACES_PER_PLAYER = b.comment(
                "How many furnaces one player's list may hold, after duplicates are dropped, before the server logs a warning naming",
                "the player. Nothing is removed. 0 means no warning.")
                .defineInRange("maxFurnacesPerPlayer", 4096, 0, Integer.MAX_VALUE);
        b.pop();
        b.push("voltaic");
        VOLTAIC_CURIO_RADIATION_SHIELDING = b.comment(
                "Voltaic runs Nuclear Science's radiation and shields a dose by the four armour slots only (its own hazmat pieces,",
                "and anything carrying Mekanism's radiation-shielding capability), never by a Curios slot. Evolved Mekanism's",
                "Portable Hazmat Suit is a curio with that capability, so it shields against Mekanism's radiation (Mekanism reads",
                "curios itself) and not against Nuclear Science's. true scales the dose left after armour by the equipped curios'",
                "Mekanism shielding, summed as Mekanism sums it: a switched-on suit leaves nothing, a partial curio a part;",
                "armour, armour damage, iodine, enchantments and the recorded dose stay as Voltaic has them. false leaves",
                "Voltaic's behaviour as it is. Only read while exactly Voltaic 1.20.1-1.2.2 is loaded with Mekanism and Curios;",
                "otherwise the fix is skipped whatever this says.")
                .define("curioRadiationShielding", true);
        b.pop();
        b.push("chunks");
        CHUNKS_UNLOAD_OVER_COPIES = b.comment(
                "When a chunk unloads, Minecraft calls every block entity's onChunkUnloaded and then its setRemoved while walking the",
                "chunk's block entity map itself; a hook that changes that map meanwhile (a mod looking a neighbour up in the unloading",
                "chunk, which drops the removed entry and creates a new block entity; a block change) throws",
                "ConcurrentModificationException at the end of the pass, which crashes the server and leaves the chunk's block",
                "entities and tickers half-alive; a mod changing the map from another thread (a reader dropping a removed entry) does",
                "the same to any walk of the map. true walks each pass over a copy, retaking the copy when another thread changed it",
                "(five attempts, then the passes run from the next server task, then they are skipped with a warning), logs once per",
                "block entity type which one changed the map (+N/-M), once per chunk when another thread did, and removes any block",
                "entity added during the unload. false leaves vanilla's walk over the live map.")
                .define("unloadOverCopies", true);
        b.pop();
        b.push("diagnostics");
        DIAG_OFF_THREAD_TRACER = b.comment(
                "A chunk's block entity map is a plain HashMap that the server thread walks when the chunk unloads; a mod that changes",
                "it from another thread (a reader that drops a removed entry, a writer) races that walk, which then throws",
                "ConcurrentModificationException, the crash unloadOverCopies now survives. true logs, once per thread name and",
                "calling class per run, the first time such a thread changes a chunk's block entity map (setBlockEntity,",
                "removeBlockEntity, clearAllBlockEntities, or getBlockEntity dropping a removed entry) with the dimension, chunk,",
                "position and the full stack, so the mod at fault is named, and the F-48 warning then says whether this tracer saw a",
                "writer for that chunk. false logs nothing. Server levels only. A diagnostic: nothing is changed either way.")
                .define("offThreadBlockEntityTracer", true);
        DIAG_CHUNK_WATCH_TRACER = b.comment(
                "true logs, for every chunk inside chunkWatchAreas, each chunk ticket added or removed (its type, level and key, the",
                "class that asked, and once per ticket type and caller a minute a stack of up to twelve frames outside Minecraft,",
                "Forge and Java) and each load and unload, one INFO line each, so what keeps a chunk reloading can be read from the",
                "log. false logs nothing. Nothing is logged while chunkWatchAreas is empty. A diagnostic: nothing is changed.")
                .define("chunkWatchTracer", true);
        DIAG_CHUNK_WATCH_AREAS = b.comment(
                "The chunks the tracer watches, as areas, one string each: \"<dimension> <minChunkX> <minChunkZ> <maxChunkX> <maxChunkZ>\"",
                "in chunk coordinates (a block's x or z divided by 16, rounded down), both ends included. For example, a 5x5 area",
                "around a base in the Other and one Compact Machines room:",
                "chunkWatchAreas = [\"allthemodium:the_other 464 464 468 468\", \"compactmachines:compact_world 128 -64 128 -64\"]",
                "A string not in that form makes Forge refuse the whole list and put the default back, with a line in its log.",
                "Empty by default: nothing is watched.")
                .defineListAllowEmpty("chunkWatchAreas", Collections.<String>emptyList(), ChunkWatch::isValidLine);
        b.pop();
        b.push("integratedDynamics");
        ID_SKIP_DANGLING_PARTS = b.comment(
                "Integrated Dynamics' networks are world data that outlive their chunks and tick from the server tick. When a network",
                "shuts down (its last cable gone) or an element is removed, it asks each part for its state with no guard, and a part",
                "that left its cable while the cable had no network attached (the moments after a chunk loads, before the cable's",
                "ticker re-attaches it) leaves a record the network keeps: the next kill throws PartStateException out of the server",
                "tick and crashes the server. true skips such a record on the kill and removal paths with one WARN per position",
                "(F-49), and when a part is removed from a cable without a network, removes its record from the saved network that",
                "still lists it (F-50). false leaves Integrated Dynamics' behaviour as it is. Only read while exactly Integrated",
                "Dynamics 1.31.5 is loaded with Cyclops Core and Common Capabilities; otherwise the fixes are skipped whatever this says.")
                .define("skipDanglingParts", true);
        b.pop();
        b.push("powersuits");
        PS_GUARD_INSTALL_SCREEN = b.comment(
                "Modular Powersuits' Install/Salvage screen ties its module slots to the item being edited when it opens and locks",
                "only that item's own slot: a number-key swap aimed from another slot (or the off-hand key) moves the item anyway,",
                "and once it has been picked up and put down the inventory holds a copy while the screen still edits the old one. A",
                "salvage then hands out a module the item keeps (any module, a charged battery included); an install loses one.",
                "true refuses the click that would move the item being edited, the screen stops working (its clicks are refused",
                "and it closes) once that item is no longer in its slot, with one log line naming the player, and the object such",
                "a move leaves behind shows and gives no module to anything that asks (other mods' packets work on an open",
                "screen's slots too); false leaves Powersuits' behaviour as it is. Read on both sides (Forge sends this file to",
                "each client at login).")
                .define("guardInstallScreen", true);
        PS_SHOCK_ABSORBER_ZERO_SLIDER_IS_FULL = b.comment(
                "The Shock Absorber's one slider, Power, starts at zero, and both its share of a fall and its price hang on it, so",
                "a freshly installed absorber took nothing off a fall and cost nothing, switched on or off. true counts a slider at",
                "zero as full: the whole fall, as far as the battery pays, at the full price (100 FE a block with the stock",
                "config); any other position works as before (0.5 takes half the fall at half the price per block). false keeps",
                "zero as zero. Switching the module off is how to take fall damage on purpose. The Module Tweak screen still",
                "shows the module's own figures, which are zero at slider zero; and with base values set above zero in",
                "powersuits-server.toml, slider zero gives the base plus the full slider, not the base alone.")
                .define("shockAbsorberZeroSliderIsFull", true);
        PS_PROTECT_EXTRA_BLOCKS = b.comment(
                "Powersuits' Vein Miner, Selective Miner and Tunnel Bore break the block the player mines the normal way and remove",
                "every further block directly, with no break event: a claim or region protection never sees them, an unbreakable",
                "block in a pickaxe tag goes too. The Blade Launcher's blade breaks leaves the same way, and the Lux Capacitor",
                "places its light block up to forty blocks away with no place event. true asks for each such block what Minecraft",
                "and Forge ask for a block a player breaks or places (the world's own interaction rule, an unbreakable block is",
                "left, the game mode's restriction, Forge's break or place event) and skips a block that is refused; a Lux",
                "Capacitor or blade whose owner has left places and breaks nothing. false leaves Powersuits' behaviour as it is.")
                .define("protectExtraBlocks", true);
        PS_AUTO_FEEDER_ON_DEMAND = b.comment(
                "Powersuits' Auto Feeder has two modes and its config has no setting for the choice, so it always ran the old one:",
                "every edible item in the inventory is swallowed at once into the module's store, hungry or not, golden apples and",
                "stews included, at half their value on a fresh module. true runs its other mode: it eats one item at a time, and",
                "only while the player is short of more food than the store holds. false is the old mode. Which food it takes",
                "at all is autoFeederSkipsSpecialFood, below.")
                .define("autoFeederOnDemand", true);
        PS_AUTO_FEEDER_SKIPS_SPECIAL_FOOD = b.comment(
                "The Auto Feeder takes any edible item, turns its food value into its store and discards the rest of what the",
                "item is: a golden apple's effects, a stew's bowl, a honey bottle's bottle. true has it leave alone every food",
                "whose eating does more than feed, or that it cannot feed from: a food with effects (golden apples, rotten flesh,",
                "suspicious stew), a food that can be eaten on a full stomach, a food that leaves a container behind (bowl foods,",
                "anything with a crafting remainder), and a food with no nutrition value. Plain food is eaten as before. In both",
                "of the module's modes. false lets it take every edible item, as Powersuits has it.")
                .define("autoFeederSkipsSpecialFood", true);
        PS_REPULSOR_SKIPS_OWN_BLOCK = b.comment(
                "Powersuits' Mob Repulsor pushes each mob away from the wearer by dividing by the distance between their blocks; for",
                "a mob standing in the wearer's own block that is zero divided by zero, the mob's motion becomes NaN, Minecraft",
                "saves it, and the mob is frozen for good. true leaves a mob in the wearer's own block alone; false keeps",
                "Powersuits' behaviour. Mobs frozen before this fix stay frozen.")
                .define("repulsorSkipsOwnBlock", true);
        PS_INSTALL_RECIPE_NEEDS_ROOM = b.comment(
                "Numina lets a module be installed by crafting it together with a suit piece or Power Fist. When the piece has no",
                "free slot for that module (its battery slot or its armor slot is taken), the recipe still matched, gave the",
                "piece back unchanged and consumed the module. true has the recipe match only when every module on the grid",
                "fits the piece, so nothing is crafted and nothing is lost; false leaves Numina's behaviour as it is.",
                "Read on both sides.")
                .define("installRecipeNeedsRoom", true);
        PS_MODE_CHANGE_NEEDS_MODE_ITEM = b.comment(
                "Numina's mode-change packet (the Power Fist's mode wheel) is acted on for whatever the sender holds: with any",
                "other item in hand, the server empties the hand and the item is gone. true has a mode change do nothing unless",
                "the held item is a Power Fist or an item that stores one while standing in for its module; false leaves",
                "Numina's behaviour.",
                "Read on both sides.")
                .define("modeChangeNeedsModeItem", true);
        PS_CHARGING_BASE_DROPS_BATTERY = b.comment(
                "Numina's Charging Base keeps the battery put into it only inside the block's own item, which drops only when the",
                "base is mined with a pickaxe: broken by hand the base and its battery are gone, and a creeper's blast usually",
                "destroys both. true drops the battery beside the base whenever the base is removed, and the base's own item,",
                "when it drops, carries none (so nothing is doubled). false leaves Numina's behaviour as it is. A base replaced",
                "by a command (/setblock, /fill, /clone) drops its battery too.")
                .define("chargingBaseDropsBattery", true);
        PS_ENCHANTMENT_NEEDS_MODULE_AND_ENERGY = b.comment(
                "Powersuits' Fortune, Silk Touch and Aqua Affinity modules put their enchantment on the Power Fist each tick they",
                "are on and take it off only in a tick in which they are installed and switched off: with an empty battery the",
                "enchantment stayed, and after the module was salvaged it stayed for good, free. true takes the enchantment off",
                "when the suit has not the energy for the module's price, when the module is switched off, and off a held fist",
                "that carries a module's enchantment but no longer the module. How the price is charged is enchantmentChargedPerBlock's",
                "matter. false leaves Powersuits' behaviour as it is. The checks run while a player holds the fist: one put away",
                "keeps what it carries until it is next held. A fist that kept an enchantment from a module salvaged before",
                "this fix keeps it.")
                .define("enchantmentNeedsModuleAndEnergy", true);
        PS_INVISIBILITY_NEEDS_POWER = b.comment(
                "Powersuits' Invisibility module gives its wearer the invisibility effect while the suit has energy, but other",
                "players' clients hid the wearer completely (armor, held item, name tag) whenever the module was switched on,",
                "also with an empty battery; and the module charged a fixed 50 FE each time, never its configured",
                "invisibilityEnergy. true hides the wearer that way only while the wearer is really invisible, and charges the",
                "configured price (100 FE with the stock config, about every 14 seconds). false leaves Powersuits' behaviour.",
                "Read on both sides (Forge sends this file to each client at login).")
                .define("invisibilityNeedsPower", true);
        PS_DEBUG_MODULE_SILENT = b.comment(
                "Powersuits ships a Debug Module with no recipe (creative mode or a command gives it) whose right click prints",
                "the player's whole inventory to the console, a line a slot. true has the click do nothing; false leaves it.")
                .define("debugModuleSilent", true);
        PS_ARMOR_STAND_LIVE_VIEW = b.comment(
                "Numina's armor stand screen copied the stand's six items into a list of its own when it opened and never looked",
                "at the stand again; what a player put in went on the stand as a copy; and the screen stayed usable with the",
                "stand destroyed and from any distance. Two viewers could each take the same item, one viewer could take an item",
                "the destroyed stand had already dropped, and items were lost between two viewers. true makes the screen a live",
                "view: its six slots read and write what the stand wears now, for every viewer, and it closes when the stand is",
                "gone or more than 8 blocks away. false leaves Numina's behaviour. Read on both sides.")
                .define("armorStandLiveView", true);
        PS_AQUA_AFFINITY_ON_THE_FIST = b.comment(
                "Powersuits' Aqua Affinity module enchants the Power Fist, and Minecraft reads Aqua Affinity from armor only, so",
                "the module did nothing. true: while the module's enchantment is on the held fist, mining under water with the",
                "fist is not slowed. false leaves it. Read on both sides.")
                .define("aquaAffinityOnTheFist", true);
        PS_LEAF_BLOWER_WORKS = b.comment(
                "Powersuits' Leaf Blower answered a right click with success and did nothing. true gives it the function its",
                "properties describe: a right click clears leaves that grew (not ones a player placed), snow layers and small",
                "plants within its radius, nearest first, each block passing the check a player's own break passes and dropping",
                "what it drops when broken by hand, for the module's configured price per use (also for a use whose blocks were",
                "all refused), at most twice a second a player. false leaves it inert.")
                .define("leafBlowerWorks", true);
        PS_LEAF_BLOWER_MAX_BLOCKS = b.comment(
                "The most blocks one use of the Leaf Blower tries (a block that may not be broken counts).")
                .defineInRange("leafBlowerMaxBlocks", 64, 1, 4096);
        PS_CLIMB_ASSIST_STEPS_UP = b.comment(
                "Powersuits' Climb Assist module has no code. true: worn leggings with the module switched on raise the",
                "wearer's step height by half a block, so the wearer walks up a full block. false leaves it without effect.")
                .define("climbAssistStepsUp", true);
        PS_SHEARS_GIVE_SHEAR_DROPS = b.comment(
                "Powersuits' Shears module sheared animals but gave no shear drops from blocks (a cobweb gave string, leaves and",
                "grass nothing), sped up cobwebs only and charged nothing. true: a fist with the module switched on and the",
                "energy for it breaks leaves, cobwebs, wool and vines at shears' speed, gives what shears give wherever a block's",
                "drops ask for shears, and charges the module's price for each such block. false leaves it. Read on both sides.")
                .define("shearsGiveShearDrops", true);
        PS_SPRINT_BONUS_ONLY_WHILE_MOVING = b.comment(
                "Powersuits' Sprint Assist never took its speed bonus back: after one step it stayed while standing still, while",
                "flying or riding and with an empty battery, until the module was switched off. true keeps the bonus for a tick",
                "in which the module granted it and five ticks after. false leaves it.")
                .define("sprintBonusOnlyWhileMoving", true);
        PS_SELECTIVE_MINER_KEEPS_ITS_LIMIT = b.comment(
                "Powersuits' Selective Miner removed up to 125 blocks whatever its limit was set to (1 to 60). true stops it at",
                "its limit, the block the player broke included, nearest blocks first, and charges for those only. false leaves",
                "it. Read on both sides.")
                .define("selectiveMinerKeepsItsLimit", true);
        PS_BLINK_DRIVE_LANDS_IN_FREE_SPACE = b.comment(
                "Powersuits' Blink Drive put the player exactly on the face of the block aimed at, body inside the wall and half",
                "a block sideways. true lands the player in the free space in front of that face and refuses the jump, without",
                "charge, when the player would not fit there. false leaves it. Read on both sides.")
                .define("blinkDriveLandsInFreeSpace", true);
        PS_RIFT_NEEDS_A_SAFE_SPOT = b.comment(
                "Powersuits' Dimensional Rift, finding no safe spot within 16 blocks on the other side, sent the player to an",
                "unchecked position (inside rock, or over lava) and charged for it. true refuses that jump without charge.",
                "Safe is Powersuits' own test, air over a full solid block: ground under snow, plants, water or ice is not.",
                "false leaves it.")
                .define("riftNeedsASafeSpot", true);
        PS_PARACHUTE_YIELDS_TO_GLIDER = b.comment(
                "With a Parachute and a Glider both switched on in a chestplate, Powersuits' Parachute always won, so the Glider",
                "never glided. true has the Parachute step aside while the forward key is held and a Glider is switched on, as",
                "its own code meant to. false leaves it. Read on both sides.")
                .define("parachuteYieldsToGlider", true);
        PS_COOLING_NEEDS_POWER = b.comment(
                "Powersuits' Cooling System cooled first and charged afterwards without looking at the result, so it cooled as",
                "fast on an empty battery as on a full one. true cools only as much as the suit's energy pays for. false leaves",
                "it. (The module's cooling multiplier is read from the key Powersuits' config file really has,",
                "coolingBonen_usergyCon_multiplier, whatever this switch says.)")
                .define("coolingNeedsPower", true);
        PS_HARVEST_NEEDS_POWERED_MODULE = b.comment(
                "A Power Fist with a Pickaxe (and the Diamond Pick Upgrade) dropped stone, ores and obsidian with an empty",
                "battery, and obsidian with the upgrade switched off, at bare-hand speed. true: a block that needs a tool",
                "drops only when a tool module that fits it is installed, switched on (where it has a switch) and the suit",
                "has the energy for one block. false leaves it.")
                .define("harvestNeedsPoweredModule", true);
        PS_SUIT_FOV_STAYS_NORMAL = b.comment(
                "Minecraft widens the field of view by the wearer's speed, and a suit's Sprint Assist adds a lot of it. Numina's",
                "own FOV fix (on by default) takes that widening out again, but divides after the player's FOV Effects setting:",
                "below 100 % the view zoomed in instead (to half at 0 %), and Powersuits' Binoculars brought the widening back.",
                "true makes Numina's fix follow the FOV Effects setting and the Binoculars start from the corrected view. At",
                "FOV Effects 100 % without Binoculars nothing changes. false leaves both as shipped. Read on the client (Forge",
                "sends this file to each client at login).")
                .define("suitFovStaysNormal", true);
        PS_ENCHANTMENT_CHARGED_PER_BLOCK = b.comment(
                "Powersuits' Fortune, Silk Touch and Aqua Affinity modules charge their price every tick the Power Fist is held",
                "with the module switched on, mining or not: Silk Touch at 2,500 FE is 50,000 FE a second in the hand. true",
                "charges nothing per tick and the module's price once for each block whose drops are worked out with the fist: the",
                "block the player breaks and each extra block of the Vein Miner, the Selective Miner and the Tunnel Bore. The",
                "price is the one in powersuits-server.toml (base_silkTouchEnCon, Fortune's by its level, Aqua Affinity's",
                "base_energyCon), now per block. Aqua Affinity is charged only for a block broken with the eyes under water.",
                "When the suit has not the price, that block drops without the enchantment; so does a block broken just after",
                "the module was switched off. Another mod that asks for a block's drops with the player and the fist is charged",
                "the same. A creative player pays nothing. false charges every tick, as Powersuits has it.")
                .define("enchantmentChargedPerBlock", true);
        b.pop();
        b.push("allthemodium");
        ATM_PAD_GIVES_ITSELF_BACK = b.comment(
                "AllTheModium's teleport pad drops nothing when broken, on purpose: a teleport sets a new pad at the other end",
                "when it finds none, so pads that dropped could be multiplied. true: a pad that a player placed drops itself when it is broken",
                "or otherwise removed (not in creative mode, not when a piston pushes it); a pad that a teleport made still",
                "drops nothing. Pads placed before this was installed are not known and drop nothing. false leaves every pad",
                "without a drop. Needs AllTheModium 2.5.8.")
                .define("teleportPadGivesItselfBack", true);
        b.pop();
        SPEC = b.build();
    }

    private FixesConfig() {}
}
