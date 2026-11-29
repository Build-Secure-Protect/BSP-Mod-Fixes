package com.mrgregles.bsp_mod_fixes.gametest;

import com.mrgregles.bsp_mod_fixes.BSPModFixes;
import com.mrgregles.bsp_mod_fixes.FixesConfig;
import com.mrgregles.bsp_mod_fixes.MixinFixPlugin;
import com.mrgregles.bsp_mod_fixes.fix.Fixes;
import com.mrgregles.bsp_mod_fixes.fix.ShockAbsorber;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.AutoFeederMode;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.InstallScreenGuard;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.ProtectedBlocks;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.RepulsorOwnBlock;
import lehjr.numina.common.capabilities.inventory.modularitem.IModularItem;
import lehjr.numina.common.capabilities.module.miningenhancement.IMiningEnhancementModule;
import lehjr.numina.common.capabilities.module.powermodule.IPowerModule;
import lehjr.powersuits.common.constants.MPSConstants;
import lehjr.powersuits.common.container.InstallSalvageMenu;
import lehjr.powersuits.common.entity.LuxCapacitorEntity;
import lehjr.powersuits.common.entity.SpinningBladeEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * MF-50: the fixes built from MF-49's module check. F-53 the Install/Salvage screen's duplication, F-7's revision (a Shock
 * Absorber slider at zero counts as full), F-54 the break and place checks of Powersuits' extra blocks, F-55 the Auto Feeder
 * on demand, F-56 the Mob Repulsor's own block. The menu, the modules and the projectiles are the real Powersuits ones on mock
 * players. With {@code -PskipFixes=} naming a fix's mixins the six tests that drive a real menu, module or projectile
 * assert Powersuits as shipped instead; the two rule tests and F-7's (a rule of this mod's own handler, with a config switch
 * and no mixin) have no such branch.
 */
@GameTestHolder(BSPModFixes.MODID)
@PrefixGameTestTemplate(false)
public class ModuleCheckGameTests {
    private static final ResourceLocation PICKAXE = ResourceLocation.fromNamespaceAndPath("powersuits", "pickaxe");
    private static final ResourceLocation VEIN_MINER = ResourceLocation.fromNamespaceAndPath("powersuits", "vein_miner");
    private static final ResourceLocation SELECTIVE_MINER = ResourceLocation.fromNamespaceAndPath("powersuits", "selective_miner");
    private static final ResourceLocation TUNNEL_BORE = ResourceLocation.fromNamespaceAndPath("powersuits", "tunnel_bore");
    private static final ResourceLocation AUTO_FEEDER = ResourceLocation.fromNamespaceAndPath("powersuits", "auto_feeder");
    private static final ResourceLocation MOB_REPULSOR = ResourceLocation.fromNamespaceAndPath("powersuits", "mob_repulsor");
    private static final ResourceLocation LUX_BLOCK = ResourceLocation.fromNamespaceAndPath("powersuits", "luxcapacitor");

    private static boolean fixOn(GameTestHelper h, String id) {
        boolean on = !Fixes.skipped().containsKey(id);
        h.assertTrue(on || Fixes.skipped().get(id).equals(MixinFixPlugin.SKIP_REASON), id + " is applied or switched off for this run: " + Fixes.skipped());
        return on;
    }

    private static Item item(ResourceLocation id) {
        return ForgeRegistries.ITEMS.getValue(id);
    }

    private static int batteriesIn(ItemStack modular) {
        return modular.getCapability(ForgeCapabilities.ITEM_HANDLER).map(handler -> {
            int n = 0;
            for (int i = 0; i < handler.getSlots(); i++) {
                if (handler.getStackInSlot(i).is(item(Suits.BATTERY))) {
                    n++;
                }
            }
            return n;
        }).orElse(-1);
    }

    private static int count(ServerPlayer p, Item item) {
        int n = 0;
        for (int i = 0; i < 36; i++) {
            if (p.getInventory().getItem(i).is(item)) {
                n += p.getInventory().getItem(i).getCount();
            }
        }
        return n;
    }

    // ---------------------------------------------------------------- F-53

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void install_screen_guard_rules(GameTestHelper h) {
        h.assertTrue(InstallScreenGuard.editedInventoryIndex(EquipmentSlot.MAINHAND, 4) == 4 && InstallScreenGuard.editedInventoryIndex(EquipmentSlot.OFFHAND, 4) == 40,
                "main hand: the selected hotbar slot; off hand: slot 40");
        h.assertTrue(InstallScreenGuard.editedInventoryIndex(EquipmentSlot.FEET, 4) == 36 && InstallScreenGuard.editedInventoryIndex(EquipmentSlot.LEGS, 4) == 37
                && InstallScreenGuard.editedInventoryIndex(EquipmentSlot.CHEST, 4) == 38 && InstallScreenGuard.editedInventoryIndex(EquipmentSlot.HEAD, 4) == 39,
                "worn pieces: inventory slots 36 to 39, feet to head (Minecraft's swap has no range test on its button)");
        h.assertTrue(InstallScreenGuard.movesEditedItem(ClickType.SWAP, 4, EquipmentSlot.MAINHAND, 4), "a swap naming the held item's hotbar slot moves it");
        h.assertFalse(InstallScreenGuard.movesEditedItem(ClickType.SWAP, 3, EquipmentSlot.MAINHAND, 4), "a swap naming another hotbar slot does not");
        h.assertTrue(InstallScreenGuard.movesEditedItem(ClickType.SWAP, 40, EquipmentSlot.OFFHAND, 4), "the off-hand swap moves an off-hand item");
        h.assertFalse(InstallScreenGuard.movesEditedItem(ClickType.SWAP, 40, EquipmentSlot.MAINHAND, 4), "the off-hand swap does not move the main hand's item");
        h.assertTrue(InstallScreenGuard.movesEditedItem(ClickType.SWAP, 39, EquipmentSlot.HEAD, 0) && !InstallScreenGuard.movesEditedItem(ClickType.SWAP, 0, EquipmentSlot.HEAD, 0),
                "a swap naming slot 39 moves a worn helmet; one naming a hotbar slot does not");
        h.assertFalse(InstallScreenGuard.movesEditedItem(ClickType.PICKUP, 4, EquipmentSlot.MAINHAND, 4) || InstallScreenGuard.movesEditedItem(ClickType.QUICK_MOVE, 4, EquipmentSlot.MAINHAND, 4),
                "other click types go to Minecraft, whose slot lock answers them");
        ItemStack a = new ItemStack(Items.STICK);
        ItemStack copy = a.copy();
        h.assertTrue(InstallScreenGuard.stillEditing(a, a), "the same stack in the slot: still editing");
        h.assertFalse(InstallScreenGuard.stillEditing(a, copy), "an equal copy in the slot is another object: not editing it");
        h.assertFalse(InstallScreenGuard.dead(true, a), "a handler whose item is there is alive");
        a.split(1);
        h.assertFalse(InstallScreenGuard.stillEditing(a, a), "the same stack emptied by a split: its contents left with the split-off copy");
        h.assertTrue(InstallScreenGuard.dead(true, a) && InstallScreenGuard.dead(true, ItemStack.EMPTY) && InstallScreenGuard.dead(true, null),
                "a handler whose item was split away, is empty or missing is dead");
        h.assertFalse(InstallScreenGuard.dead(false, a), "nothing is dead with the switch off");
        h.succeed();
    }

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void the_install_screen_no_longer_hands_out_a_module_its_item_keeps(GameTestHelper h) {
        boolean fixOn = fixOn(h, InstallScreenGuard.ID);
        boolean saved = FixesConfig.PS_GUARD_INSTALL_SCREEN.get();
        try {
            FixesConfig.PS_GUARD_INSTALL_SCREEN.set(true);
            ServerPlayer p = Suits.holding(h, Suits.BATTERY);
            InstallSalvageMenu menu = new InstallSalvageMenu(5, p.getInventory(), EquipmentSlot.MAINHAND);
            p.containerMenu = menu;
            int target = -1, moduleSlot = -1;
            for (int i = 0; i < menu.slots.size(); i++) {
                Slot slot = menu.slots.get(i);
                boolean playerInventory = slot.container == p.getInventory();
                if (playerInventory && slot.getContainerSlot() >= 9 && !slot.hasItem() && target < 0) {
                    target = i;
                }
                if (!playerInventory && slot.getItem().is(item(Suits.BATTERY)) && moduleSlot < 0) {
                    moduleSlot = i;
                }
            }
            h.assertTrue(target >= 0 && moduleSlot >= 0, "the menu has an empty inventory slot and the battery's module slot: " + target + ", " + moduleSlot);
            ItemStack fist = p.getMainHandItem();
            h.assertTrue(menu.stillValid(p), "a freshly opened screen is valid");

            // honest use first, fix on or off: salvage the battery with a shift-click, install it again the same way
            menu.clicked(moduleSlot, 0, ClickType.QUICK_MOVE, p);
            h.assertTrue(count(p, item(Suits.BATTERY)) == 1 && batteriesIn(fist) == 0 && menu.stillValid(p), "an honest salvage takes the battery out and leaves the screen valid: loose "
                    + count(p, item(Suits.BATTERY)) + ", in the fist " + batteriesIn(fist));
            int looseSlot = -1;
            for (int i = 0; i < menu.slots.size(); i++) {
                if (menu.slots.get(i).container == p.getInventory() && menu.slots.get(i).getItem().is(item(Suits.BATTERY))) {
                    looseSlot = i;
                }
            }
            menu.clicked(looseSlot, 0, ClickType.QUICK_MOVE, p);
            h.assertTrue(count(p, item(Suits.BATTERY)) == 0 && batteriesIn(fist) == 1 && menu.stillValid(p), "an honest install puts it back and leaves the screen valid: loose "
                    + count(p, item(Suits.BATTERY)) + ", in the fist " + batteriesIn(fist));
            for (int i = 0; i < menu.slots.size(); i++) {
                if (menu.slots.get(i).container != p.getInventory() && menu.slots.get(i).getItem().is(item(Suits.BATTERY))) {
                    moduleSlot = i;
                }
            }

            // the first step of the duplication: the held fist's own number key over another slot
            long refused = InstallScreenGuard.refused();
            menu.clicked(target, 0, ClickType.SWAP, p);
            if (fixOn) {
                h.assertTrue(p.getInventory().getItem(0) == fist && !menu.slots.get(target).hasItem(), "the swap is refused: the fist is still in hotbar slot 0");
                h.assertTrue(InstallScreenGuard.refused() == refused + 1 && menu.stillValid(p), "one click refused, the screen still valid");
                // another way out of the slot (a drop: the stack is split, the object in the slot is left empty)
                ItemStack droppedCopy = p.getInventory().removeItem(0, 1);
                p.getInventory().setItem(10, droppedCopy);
                long closed = InstallScreenGuard.closed();
                h.assertFalse(menu.stillValid(p), "the item left its slot: the screen is no longer valid");
                h.assertTrue(InstallScreenGuard.closed() == closed + 1, "counted once");
                // a caller that never asks the menu whether it is valid (another mod's packet working on the open menu's slots)
                Slot dead = menu.slots.get(moduleSlot);
                long deadRefusals = InstallScreenGuard.deadRefusals();
                h.assertFalse(dead.hasItem() || dead.mayPickup(p) || dead.mayPlace(new ItemStack(item(Suits.BATTERY))),
                        "the dead object's module slot shows nothing, gives nothing and accepts nothing");
                h.assertTrue(InstallScreenGuard.deadRefusals() > deadRefusals, "the refusals are counted");
                menu.clicked(moduleSlot, 0, ClickType.QUICK_MOVE, p);
                menu.clicked(moduleSlot, 0, ClickType.PICKUP, p);
                h.assertTrue(count(p, item(Suits.BATTERY)) == 0 && menu.getCarried().isEmpty() && batteriesIn(droppedCopy) == 1,
                        "clicks sent straight to the invalid menu salvage nothing, and the fist's copy keeps its one battery: loose " + count(p, item(Suits.BATTERY))
                                + ", carried " + menu.getCarried() + ", in the fist " + batteriesIn(droppedCopy));
                FixesConfig.PS_GUARD_INSTALL_SCREEN.set(false);
                h.assertTrue(menu.stillValid(p) && menu.slots.get(moduleSlot).hasItem(), "with the switch off the screen stays valid and the dead object shows its module, as Powersuits has it");
            } else {
                h.assertTrue(menu.slots.get(target).getItem() == fist, "as shipped the swap moves the fist out of its locked slot");
                menu.clicked(target, 0, ClickType.PICKUP, p);
                menu.clicked(target, 0, ClickType.PICKUP, p);
                ItemStack copy = menu.slots.get(target).getItem();
                h.assertTrue(menu.stillValid(p), "as shipped the screen stays valid");
                menu.clicked(moduleSlot, 0, ClickType.QUICK_MOVE, p);
                h.assertTrue(count(p, item(Suits.BATTERY)) == 1 && batteriesIn(copy) == 1, "as shipped the battery is salvaged and the fist keeps it: loose "
                        + count(p, item(Suits.BATTERY)) + ", in the fist " + batteriesIn(copy));
            }

            // a screen opened for a slot with no modular item has nothing bound and is left alone
            ServerPlayer bare = MockPlayers.serverPlayer(h, GameType.SURVIVAL);
            FixesConfig.PS_GUARD_INSTALL_SCREEN.set(true);
            InstallSalvageMenu empty = new InstallSalvageMenu(6, bare.getInventory(), EquipmentSlot.MAINHAND);
            h.assertTrue(empty.stillValid(bare), "a screen for an empty hand is valid");
        } finally {
            FixesConfig.PS_GUARD_INSTALL_SCREEN.set(saved);
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- F-7, revised

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void a_shock_absorber_slider_at_zero_counts_as_full(GameTestHelper h) {
        h.assertTrue(ShockAbsorber.effectiveSlider(0.0, true) == 1.0 && ShockAbsorber.effectiveSlider(-0.5, true) == 1.0 && ShockAbsorber.effectiveSlider(Double.NaN, true) == 1.0,
                "zero, a negative and NaN count as full");
        h.assertTrue(ShockAbsorber.effectiveSlider(0.01, true) == 0.01 && ShockAbsorber.effectiveSlider(0.5, true) == 0.5 && ShockAbsorber.effectiveSlider(1.0, true) == 1.0,
                "any position above zero is itself");
        h.assertTrue(ShockAbsorber.effectiveSlider(0.0, false) == 0.0, "with the switch off zero is zero");

        boolean saved = FixesConfig.PS_SHOCK_ABSORBER_ZERO_SLIDER_IS_FULL.get();
        try {
            FixesConfig.PS_SHOCK_ABSORBER_ZERO_SLIDER_IS_FULL.set(true);
            ServerPlayer player = Suits.wearing(h, EquipmentSlot.FEET, Suits.BOOTS, Suits.BATTERY, Suits.SHOCK_ABSORBER);
            Suits.modular(player, EquipmentSlot.FEET).toggleModule(Suits.SHOCK_ABSORBER, true);
            IPowerModule absorber = Suits.module(player, EquipmentSlot.FEET, Suits.SHOCK_ABSORBER);
            h.assertTrue(absorber.applyPropertyModifiers(MPSConstants.MULTIPLIER) == 0 && absorber.applyPropertyModifiers(MPSConstants.ENERGY_CONSUMPTION) == 0,
                    "a freshly installed absorber's own properties are zero (Powersuits' default)");
            Suits.charge(player, 100_000);
            double before = Suits.energy(player);
            LivingFallEvent fall = new LivingFallEvent(player, 30f, 1f);
            MinecraftForge.EVENT_BUS.post(fall);
            h.assertTrue(fall.getDistance() == 0f && before - Suits.energy(player) == 3000, "a fresh absorber takes the whole 30-block fall for 3,000 FE, left "
                    + fall.getDistance() + ", drained " + (before - Suits.energy(player)));
            h.assertFalse(String.valueOf(Suits.module(player, EquipmentSlot.FEET, Suits.SHOCK_ABSORBER).getModuleStack().getTag()).contains(MPSConstants.POWER),
                    "the module's stored slider is not written");

            Suits.modular(player, EquipmentSlot.FEET).setModuleTweakDouble(Suits.SHOCK_ABSORBER, MPSConstants.POWER, 0.5);
            before = Suits.energy(player);
            LivingFallEvent half = new LivingFallEvent(player, 30f, 1f);
            MinecraftForge.EVENT_BUS.post(half);
            h.assertTrue(half.getDistance() == 15f && before - Suits.energy(player) == 750, "slider 0.5 works as before: half the fall at 50 FE a block, left "
                    + half.getDistance() + ", drained " + (before - Suits.energy(player)));

            Suits.modular(player, EquipmentSlot.FEET).setModuleTweakDouble(Suits.SHOCK_ABSORBER, MPSConstants.POWER, 0.0);
            Suits.modular(player, EquipmentSlot.FEET).toggleModule(Suits.SHOCK_ABSORBER, false);
            before = Suits.energy(player);
            LivingFallEvent off = new LivingFallEvent(player, 30f, 1f);
            MinecraftForge.EVENT_BUS.post(off);
            h.assertTrue(off.getDistance() == 30f && before == Suits.energy(player), "switched off it takes nothing, whatever the slider: left " + off.getDistance());

            Suits.modular(player, EquipmentSlot.FEET).toggleModule(Suits.SHOCK_ABSORBER, true);
            FixesConfig.PS_SHOCK_ABSORBER_ZERO_SLIDER_IS_FULL.set(false);
            LivingFallEvent asBefore = new LivingFallEvent(player, 30f, 1f);
            MinecraftForge.EVENT_BUS.post(asBefore);
            h.assertTrue(asBefore.getDistance() == 30f && before == Suits.energy(player), "with the switch off a zero slider takes nothing, as in 0.20.0: left " + asBefore.getDistance());
        } finally {
            FixesConfig.PS_SHOCK_ABSORBER_ZERO_SLIDER_IS_FULL.set(saved);
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- F-54

    /** Cancels the break and place events at the given positions while the test runs, counting the break events it sees per position. */
    private static final class Protection implements AutoCloseable {
        final Set<BlockPos> protectedPositions = new HashSet<>();
        final List<BlockPos> breakEventsSeen = new ArrayList<>();
        private final Consumer<BlockEvent.BreakEvent> onBreak = event -> {
            breakEventsSeen.add(event.getPos().immutable());
            if (protectedPositions.contains(event.getPos())) {
                event.setCanceled(true);
            }
        };
        final List<BlockPos> placeEventsSeen = new ArrayList<>();
        private final Consumer<BlockEvent.EntityPlaceEvent> onPlace = event -> {
            placeEventsSeen.add(event.getPos().immutable());
            if (protectedPositions.contains(event.getPos())) {
                event.setCanceled(true);
            }
        };

        Protection(BlockPos... positions) {
            for (BlockPos pos : positions) {
                protectedPositions.add(pos.immutable());
            }
            MinecraftForge.EVENT_BUS.addListener(onBreak);
            MinecraftForge.EVENT_BUS.addListener(onPlace);
        }

        @Override
        public void close() {
            MinecraftForge.EVENT_BUS.unregister(onBreak);
            MinecraftForge.EVENT_BUS.unregister(onPlace);
        }
    }

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void extra_blocks_pass_the_break_check_a_players_own_block_passes(GameTestHelper h) {
        h.assertTrue(ProtectedBlocks.decide(true, false, false, true, false, false, false, false), "an ordinary block nothing refuses may be broken");
        h.assertFalse(ProtectedBlocks.decide(true, false, false, true, false, false, false, true), "a cancelled break event refuses");
        h.assertFalse(ProtectedBlocks.decide(true, false, false, false, false, false, false, false), "the world's interaction rule refuses");
        h.assertFalse(ProtectedBlocks.decide(true, false, false, true, true, false, false, false), "an unbreakable block is left");
        h.assertTrue(ProtectedBlocks.decide(true, false, false, true, true, true, false, false), "except for a creative player");
        h.assertFalse(ProtectedBlocks.decide(true, false, false, true, false, false, true, false), "the game mode's restriction refuses");
        h.assertTrue(ProtectedBlocks.decide(true, false, true, false, true, false, true, true), "the block the player mined is not asked for again");
        h.assertTrue(ProtectedBlocks.decide(true, true, false, false, true, false, true, true) && ProtectedBlocks.decide(false, false, false, false, true, false, true, true),
                "the client and the switched-off fix refuse nothing");

        ServerLevel level = h.getLevel();
        ServerPlayer player = MockPlayers.serverPlayer(h, GameType.SURVIVAL);
        player.moveTo(h.absoluteVec(new Vec3(2, 2, 2)));
        BlockPos origin = h.absolutePos(new BlockPos(4, 2, 4));
        BlockPos free = h.absolutePos(new BlockPos(5, 2, 4));
        BlockPos claimed = h.absolutePos(new BlockPos(6, 2, 4));
        BlockPos bedrock = h.absolutePos(new BlockPos(7, 2, 4));
        for (BlockPos pos : List.of(origin, free, claimed)) {
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
        }
        level.setBlock(bedrock, Blocks.BEDROCK.defaultBlockState(), 3);
        boolean saved = FixesConfig.PS_PROTECT_EXTRA_BLOCKS.get();
        try (Protection protection = new Protection(claimed, origin)) {
            FixesConfig.PS_PROTECT_EXTRA_BLOCKS.set(true);
            List<BlockPos> all = List.of(origin, free, claimed, bedrock);
            ProtectedBlocks.begin(origin, player);
            List<BlockPos> allowed = ProtectedBlocks.allowed(all, player);
            h.assertTrue(allowed.equals(List.of(origin, free)), "the mined block and the free block stay in the list, the claimed block and the bedrock leave it: " + allowed);
            h.assertTrue(protection.breakEventsSeen.equals(List.of(free, claimed)), "one break event each for the free and the claimed block, none for the mined block "
                    + "(Minecraft fired its own) and none for the bedrock (refused before the event): " + protection.breakEventsSeen);
            h.assertFalse(ProtectedBlocks.mayBreak(player, claimed), "asked again within the same break: still refused");
            h.assertTrue(protection.breakEventsSeen.size() == 2, "and no second event is fired for it");
            ProtectedBlocks.end();
            // a scope inside a scope (a break event handler that mines) gives the outer one back when it ends
            ProtectedBlocks.begin(origin, player);
            ProtectedBlocks.begin(free, player);
            ProtectedBlocks.end();
            int seen = protection.breakEventsSeen.size();
            h.assertTrue(ProtectedBlocks.mayBreak(player, origin) && protection.breakEventsSeen.size() == seen, "after the inner scope ends the outer mined block is still not asked for");
            ProtectedBlocks.end();
            // an adventure-mode player is refused by the game mode, before any event
            ServerPlayer adventurer = MockPlayers.serverPlayer(h, GameType.ADVENTURE);
            adventurer.moveTo(h.absoluteVec(new Vec3(2, 2, 2)));
            seen = protection.breakEventsSeen.size();
            h.assertFalse(ProtectedBlocks.mayBreak(adventurer, free), "an adventure-mode player may not break the free block");
            h.assertTrue(protection.breakEventsSeen.size() == seen, "and no event is fired for it");
            List<BlockPos> same = new ArrayList<>(List.of(free));
            h.assertTrue(ProtectedBlocks.allowed(same, player) == same, "a list with nothing refused comes back as it is");
            FixesConfig.PS_PROTECT_EXTRA_BLOCKS.set(false);
            h.assertTrue(ProtectedBlocks.allowed(all, player) == all && ProtectedBlocks.mayBreak(player, claimed), "with the switch off nothing is asked or refused");
        } finally {
            FixesConfig.PS_PROTECT_EXTRA_BLOCKS.set(saved);
            ProtectedBlocks.end();
            for (BlockPos pos : List.of(origin, free, claimed, bedrock)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        h.succeed();
    }

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void the_vein_miner_leaves_a_protected_ore_of_the_vein(GameTestHelper h) {
        boolean fixOn = fixOn(h, ProtectedBlocks.ID);
        ServerLevel level = h.getLevel();
        ServerPlayer player = Suits.holding(h, VEIN_MINER, PICKAXE, Suits.BATTERY);
        Suits.charge(player, 900_000);
        BlockPos first = h.absolutePos(new BlockPos(4, 2, 8));
        BlockPos second = h.absolutePos(new BlockPos(5, 2, 8));
        BlockPos claimed = h.absolutePos(new BlockPos(6, 2, 8));
        List<BlockPos> vein = List.of(first, second, claimed);
        for (BlockPos pos : vein) {
            level.setBlock(pos, Blocks.IRON_ORE.defaultBlockState(), 3);
        }
        boolean saved = FixesConfig.PS_PROTECT_EXTRA_BLOCKS.get();
        try (Protection protection = new Protection(claimed)) {
            FixesConfig.PS_PROTECT_EXTRA_BLOCKS.set(true);
            // the Selective Miner shares the patched method: building its module loads the class, and a mixin that did not fit would fail here
            h.assertTrue(new ItemStack(item(SELECTIVE_MINER)).getCapability(lehjr.numina.common.capabilities.NuminaCapabilities.POWER_MODULE)
                    .filter(IMiningEnhancementModule.class::isInstance).isPresent(), "the Selective Miner's module is built");
            IMiningEnhancementModule miner = (IMiningEnhancementModule) Suits.module(player, EquipmentSlot.MAINHAND, VEIN_MINER);
            double before = Suits.energy(player);
            miner.onBlockStartBreak(player.getMainHandItem(), first, player);
            h.assertTrue(level.getBlockState(first).isAir() && level.getBlockState(second).isAir(), "the mined ore and its free neighbour are gone: "
                    + level.getBlockState(first) + ", " + level.getBlockState(second) + " (energy drained " + (before - Suits.energy(player)) + ")");
            if (fixOn) {
                h.assertTrue(level.getBlockState(claimed).is(Blocks.IRON_ORE), "the protected ore of the vein is still there");
                h.assertTrue(protection.breakEventsSeen.contains(claimed) && protection.breakEventsSeen.contains(second) && !protection.breakEventsSeen.contains(first),
                        "a break event was fired for each extra ore and not for the mined one: " + protection.breakEventsSeen);
            } else {
                h.assertTrue(level.getBlockState(claimed).isAir() && protection.breakEventsSeen.isEmpty(), "as shipped the protected ore is removed with no event: "
                        + level.getBlockState(claimed) + ", " + protection.breakEventsSeen);
            }
        } finally {
            FixesConfig.PS_PROTECT_EXTRA_BLOCKS.set(saved);
            for (BlockPos pos : vein) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        h.succeed();
    }

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void the_tunnel_bore_leaves_a_protected_block_of_its_plane(GameTestHelper h) {
        boolean fixOn = fixOn(h, ProtectedBlocks.ID);
        ServerLevel level = h.getLevel();
        ServerPlayer player = Suits.holding(h, TUNNEL_BORE, PICKAXE, Suits.BATTERY);
        Suits.modular(player, EquipmentSlot.MAINHAND).toggleModule(TUNNEL_BORE, true);
        Suits.modular(player, EquipmentSlot.MAINHAND).setModuleTweakDouble(TUNNEL_BORE, "diameter", 0.5);
        Suits.charge(player, 900_000);
        // a 3 x 3 wall two blocks east of the player, its centre at eye height; the bore's plane is centred on the block looked at
        BlockPos feet = h.absolutePos(new BlockPos(12, 2, 16));
        player.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, -90f, 0f);
        BlockPos centre = feet.offset(2, 1, 0);
        List<BlockPos> wall = new ArrayList<>();
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -1; dz <= 1; dz++) {
                wall.add(centre.offset(0, dy, dz));
            }
        }
        BlockPos claimed = centre.offset(0, 1, 1);
        BlockPos unsuited = centre.offset(0, -1, -1);
        BlockPos empty = centre.offset(0, -1, 1);
        for (BlockPos pos : wall) {
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
        }
        level.setBlock(unsuited, Blocks.OAK_LOG.defaultBlockState(), 3); // the fist has a pickaxe module only
        level.setBlock(empty, Blocks.AIR.defaultBlockState(), 3);
        boolean saved = FixesConfig.PS_PROTECT_EXTRA_BLOCKS.get();
        try (Protection protection = new Protection(claimed)) {
            FixesConfig.PS_PROTECT_EXTRA_BLOCKS.set(true);
            IMiningEnhancementModule bore = (IMiningEnhancementModule) Suits.module(player, EquipmentSlot.MAINHAND, TUNNEL_BORE);
            double radius = ((IPowerModule) bore).applyPropertyModifiers("miningRadius");
            bore.onBlockStartBreak(player.getMainHandItem(), centre, player);
            long stoneLeft = wall.stream().filter(pos -> level.getBlockState(pos).is(Blocks.STONE)).count();
            h.assertTrue(level.getBlockState(unsuited).is(Blocks.OAK_LOG), "the block the pickaxe module cannot harvest is left by the bore itself: " + level.getBlockState(unsuited));
            if (fixOn) {
                h.assertTrue(stoneLeft == 1 && level.getBlockState(claimed).is(Blocks.STONE), "six of the seven stone blocks are gone and the protected one stands: stone left " + stoneLeft
                        + ", protected " + level.getBlockState(claimed) + " (miningRadius " + radius + ")");
                h.assertTrue(protection.breakEventsSeen.stream().filter(claimed::equals).count() == 1 && !protection.breakEventsSeen.contains(centre),
                        "one break event for the protected block, none for the mined one: " + protection.breakEventsSeen);
                h.assertTrue(!protection.breakEventsSeen.contains(unsuited) && !protection.breakEventsSeen.contains(empty) && protection.breakEventsSeen.size() == 6,
                        "no event for the block the bore leaves or for the empty position; one each for the five free stones and the protected one: " + protection.breakEventsSeen);
            } else {
                h.assertTrue(stoneLeft == 0 && protection.breakEventsSeen.isEmpty(), "as shipped all seven stones are removed with no event: stone left " + stoneLeft + ", events "
                        + protection.breakEventsSeen + " (miningRadius " + radius + ")");
            }
        } finally {
            FixesConfig.PS_PROTECT_EXTRA_BLOCKS.set(saved);
            for (BlockPos pos : wall) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        h.succeed();
    }

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void the_lux_capacitor_and_the_blade_ask_before_they_change_a_block(GameTestHelper h) throws Exception {
        boolean fixOn = fixOn(h, ProtectedBlocks.ID);
        ServerLevel level = h.getLevel();
        ServerPlayer owner = MockPlayers.serverPlayer(h, GameType.SURVIVAL);
        owner.moveTo(h.absoluteVec(new Vec3(2, 2, 20)));
        Block lux = ForgeRegistries.BLOCKS.getValue(LUX_BLOCK);
        BlockPos floorFree = h.absolutePos(new BlockPos(4, 2, 20));
        BlockPos floorClaimed = h.absolutePos(new BlockPos(6, 2, 20));
        BlockPos leavesFree = h.absolutePos(new BlockPos(8, 2, 20));
        BlockPos leavesClaimed = h.absolutePos(new BlockPos(10, 2, 20));
        level.setBlock(floorFree, Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(floorClaimed, Blocks.STONE.defaultBlockState(), 3);
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
        level.setBlock(leavesFree, leaves, 3);
        level.setBlock(leavesClaimed, leaves, 3);
        Method placedBlock = LuxCapacitorEntity.class.getDeclaredMethod("placedBlock", BlockState.class, BlockPos.class, Direction.class);
        placedBlock.setAccessible(true);
        Method luxHit = LuxCapacitorEntity.class.getDeclaredMethod("onHit", HitResult.class);
        luxHit.setAccessible(true);
        Method bladeHit = SpinningBladeEntity.class.getDeclaredMethod("onHit", HitResult.class);
        bladeHit.setAccessible(true);
        boolean saved = FixesConfig.PS_PROTECT_EXTRA_BLOCKS.get();
        try (Protection protection = new Protection(floorClaimed.above(), leavesClaimed)) {
            FixesConfig.PS_PROTECT_EXTRA_BLOCKS.set(true);
            BlockState state = lux.defaultBlockState();
            for (Direction facing : Direction.values()) {
                BlockState candidate = lux.defaultBlockState().setValue(BlockStateProperties.FACING, facing);
                if (candidate.canSurvive(level, floorFree.above())) {
                    state = candidate;
                    break;
                }
            }
            LuxCapacitorEntity light = new LuxCapacitorEntity(level, owner, lehjr.numina.common.math.Color.WHITE);
            boolean placedFree = (boolean) placedBlock.invoke(light, state, floorFree.above(), Direction.UP);
            h.assertTrue(placedFree && level.getBlockState(floorFree.above()).is(lux) && level.getBlockEntity(floorFree.above()) != null,
                    "where nothing refuses, the light block is placed with its block entity: " + placedFree + ", " + level.getBlockState(floorFree.above()));
            h.assertFalse(level.captureBlockSnapshots, "the level's snapshot capture is off again");
            boolean placedClaimed = (boolean) placedBlock.invoke(light, state, floorClaimed.above(), Direction.UP);
            if (fixOn) {
                h.assertTrue(protection.placeEventsSeen.equals(List.of(floorFree.above(), floorClaimed.above())), "one place event for each placement: " + protection.placeEventsSeen);
                h.assertTrue(!placedClaimed && level.getBlockState(floorClaimed.above()).isAir() && level.getBlockEntity(floorClaimed.above()) == null,
                        "where the place event is cancelled the block is put back and the method answers false: " + placedClaimed + ", " + level.getBlockState(floorClaimed.above()));
                // the impact goes on to try the other facings: after one refusal they place nothing and fire nothing
                boolean again = (boolean) placedBlock.invoke(light, state, floorClaimed.above(), Direction.UP);
                h.assertTrue(!again && protection.placeEventsSeen.size() == 2, "a second try of the same impact is refused without placing: " + again + ", " + protection.placeEventsSeen);
                // a refused light that would have replaced the lower half of a double plant leaves both halves standing
                level.setBlock(floorClaimed, Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                BlockState lower = Blocks.TALL_GRASS.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER);
                BlockState upper = Blocks.TALL_GRASS.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER);
                level.setBlock(floorClaimed.above(), lower, 18);
                level.setBlock(floorClaimed.above(2), upper, 18);
                LuxCapacitorEntity second = new LuxCapacitorEntity(level, owner, lehjr.numina.common.math.Color.WHITE);
                boolean overPlant = (boolean) placedBlock.invoke(second, state, floorClaimed.above(), Direction.UP);
                h.assertTrue(!overPlant && level.getBlockState(floorClaimed.above()).equals(lower) && level.getBlockState(floorClaimed.above(2)).equals(upper),
                        "a refused placement over a double plant leaves both halves: " + overPlant + ", " + level.getBlockState(floorClaimed.above()) + ", " + level.getBlockState(floorClaimed.above(2)));
                level.setBlock(floorClaimed.above(2), Blocks.AIR.defaultBlockState(), 18);
                level.setBlock(floorClaimed.above(), Blocks.AIR.defaultBlockState(), 18);
                // an adventure-mode owner places nothing, and no event is fired for the try
                ServerPlayer adventurer = MockPlayers.serverPlayer(h, GameType.ADVENTURE);
                adventurer.moveTo(h.absoluteVec(new Vec3(2, 2, 20)));
                level.setBlock(floorFree.above(), Blocks.AIR.defaultBlockState(), 3);
                int placeEvents = protection.placeEventsSeen.size();
                boolean byAdventurer = (boolean) placedBlock.invoke(new LuxCapacitorEntity(level, adventurer, lehjr.numina.common.math.Color.WHITE), state, floorFree.above(), Direction.UP);
                h.assertTrue(!byAdventurer && level.getBlockState(floorFree.above()).isAir() && protection.placeEventsSeen.size() == placeEvents,
                        "an adventure-mode owner's light places nothing: " + byAdventurer);
                // a projectile whose owner is not in the level: no placement, and its impact discards it instead of failing
                LuxCapacitorEntity orphan = new LuxCapacitorEntity(castType(light.getType()), level);
                boolean placedOrphan = (boolean) placedBlock.invoke(orphan, state, floorFree.above(), Direction.UP);
                h.assertTrue(!placedOrphan && level.getBlockState(floorFree.above()).isAir(), "a light with no owner places nothing: " + placedOrphan);
                luxHit.invoke(orphan, new BlockHitResult(Vec3.atCenterOf(floorFree), Direction.UP, floorFree, false));
                h.assertTrue(orphan.isRemoved(), "its impact discards it (Powersuits dereferenced the missing owner there)");
            } else {
                h.assertTrue(placedClaimed && level.getBlockState(floorClaimed.above()).is(lux) && protection.placeEventsSeen.isEmpty(),
                        "as shipped the light block is placed with no place event: " + placedClaimed + ", " + protection.placeEventsSeen);
            }

            SpinningBladeEntity blade = new SpinningBladeEntity(level, owner);
            bladeHit.invoke(blade, new BlockHitResult(Vec3.atCenterOf(leavesFree), Direction.WEST, leavesFree, false));
            h.assertTrue(level.getBlockState(leavesFree).isAir(), "the blade cuts leaves nothing protects: " + level.getBlockState(leavesFree));
            SpinningBladeEntity second = new SpinningBladeEntity(level, owner);
            bladeHit.invoke(second, new BlockHitResult(Vec3.atCenterOf(leavesClaimed), Direction.WEST, leavesClaimed, false));
            if (fixOn) {
                h.assertTrue(level.getBlockState(leavesClaimed).is(Blocks.OAK_LEAVES) && protection.breakEventsSeen.equals(List.of(leavesFree, leavesClaimed)),
                        "protected leaves stay, and one break event was fired for each hit: " + level.getBlockState(leavesClaimed) + ", " + protection.breakEventsSeen);
                h.assertTrue(second.isRemoved(), "the blade that was refused is discarded");
            } else {
                h.assertTrue(level.getBlockState(leavesClaimed).isAir() && protection.breakEventsSeen.isEmpty(), "as shipped protected leaves are cut with no event");
            }
        } finally {
            FixesConfig.PS_PROTECT_EXTRA_BLOCKS.set(saved);
            for (BlockPos pos : List.of(floorClaimed.above(2), floorFree.above(), floorClaimed.above(), floorFree, floorClaimed, leavesFree, leavesClaimed)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
            for (net.minecraft.world.entity.item.ItemEntity drop : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(floorFree).inflate(12))) {
                drop.discard();
            }
        }
        h.succeed();
    }

    @SuppressWarnings("unchecked")
    private static EntityType<LuxCapacitorEntity> castType(EntityType<?> type) {
        return (EntityType<LuxCapacitorEntity>) type;
    }

    // ---------------------------------------------------------------- F-55

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void the_auto_feeder_eats_on_demand(GameTestHelper h) {
        h.assertTrue(!AutoFeederMode.oldMode(true) && AutoFeederMode.oldMode(false), "the rule: on demand unless switched back");
        h.assertTrue(AutoFeederMode.special(true, false, false, 4) && AutoFeederMode.special(false, true, false, 4) && AutoFeederMode.special(false, false, true, 4)
                && AutoFeederMode.special(false, false, false, 0), "special: effects, always edible, a container left, or no nutrition");
        h.assertFalse(AutoFeederMode.special(false, false, false, 5), "plain food is not special");
        h.assertTrue(AutoFeederMode.special(new ItemStack(Items.GOLDEN_APPLE)) && AutoFeederMode.special(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE))
                && AutoFeederMode.special(new ItemStack(Items.ROTTEN_FLESH)) && AutoFeederMode.special(new ItemStack(Items.MUSHROOM_STEW))
                && AutoFeederMode.special(new ItemStack(Items.HONEY_BOTTLE)) && AutoFeederMode.special(new ItemStack(Items.SUSPICIOUS_STEW))
                && AutoFeederMode.special(new ItemStack(Items.CHORUS_FRUIT)), "golden apples, rotten flesh, stews, honey and chorus fruit are special");
        h.assertFalse(AutoFeederMode.special(new ItemStack(Items.BREAD)) || AutoFeederMode.special(new ItemStack(Items.COOKED_BEEF)) || AutoFeederMode.special(new ItemStack(Items.APPLE)),
                "bread, steak and apples are plain");
        boolean fixOn = fixOn(h, AutoFeederMode.ID);
        boolean saved = FixesConfig.PS_AUTO_FEEDER_ON_DEMAND.get();
        boolean savedSpecial = FixesConfig.PS_AUTO_FEEDER_SKIPS_SPECIAL_FOOD.get();
        try {
            FixesConfig.PS_AUTO_FEEDER_ON_DEMAND.set(true);
            FixesConfig.PS_AUTO_FEEDER_SKIPS_SPECIAL_FOOD.set(true);
            ServerPlayer player = Suits.wearing(h, EquipmentSlot.HEAD, Suits.HELMET, Suits.BATTERY, AUTO_FEEDER);
            Suits.modular(player, EquipmentSlot.HEAD).toggleModule(AUTO_FEEDER, true);
            Suits.charge(player, 500_000);
            player.getInventory().setItem(0, new ItemStack(Items.BREAD, 10));
            player.getInventory().setItem(1, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 1));
            h.assertTrue(player.getFoodData().getFoodLevel() == 20, "the player starts full");
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, player));
            if (fixOn) {
                h.assertTrue(count(player, Items.BREAD) == 10 && count(player, Items.ENCHANTED_GOLDEN_APPLE) == 1, "a full player's food is left alone: bread "
                        + count(player, Items.BREAD) + ", apple " + count(player, Items.ENCHANTED_GOLDEN_APPLE));
                player.getFoodData().setFoodLevel(14);
                MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, player));
                int bread = count(player, Items.BREAD);
                h.assertTrue(bread < 10 && bread >= 7 && count(player, Items.ENCHANTED_GOLDEN_APPLE) == 1, "six points short: a few loaves are eaten (2.5 points each at 50 %), "
                        + "the rest and the apple stay: bread " + bread + ", apple " + count(player, Items.ENCHANTED_GOLDEN_APPLE));
                h.assertTrue(player.getFoodData().getFoodLevel() > 14, "and the player is fed from the store: food " + player.getFoodData().getFoodLevel());
                // a hungry player with special food first in the inventory and bread after it: only the bread goes
                ServerPlayer picky = Suits.wearing(h, EquipmentSlot.HEAD, Suits.HELMET, Suits.BATTERY, AUTO_FEEDER);
                Suits.modular(picky, EquipmentSlot.HEAD).toggleModule(AUTO_FEEDER, true);
                Suits.charge(picky, 500_000);
                picky.getInventory().setItem(0, new ItemStack(Items.GOLDEN_APPLE, 3));
                picky.getInventory().setItem(1, new ItemStack(Items.MUSHROOM_STEW, 1));
                picky.getInventory().setItem(2, new ItemStack(Items.HONEY_BOTTLE, 2));
                picky.getInventory().setItem(3, new ItemStack(Items.ROTTEN_FLESH, 5));
                picky.getInventory().setItem(4, new ItemStack(Items.BREAD, 10));
                picky.getFoodData().setFoodLevel(6);
                MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, picky));
                h.assertTrue(count(picky, Items.GOLDEN_APPLE) == 3 && count(picky, Items.MUSHROOM_STEW) == 1 && count(picky, Items.HONEY_BOTTLE) == 2
                        && count(picky, Items.ROTTEN_FLESH) == 5 && count(picky, Items.BREAD) < 10, "the special food stays and bread is eaten: apples "
                        + count(picky, Items.GOLDEN_APPLE) + ", stew " + count(picky, Items.MUSHROOM_STEW) + ", honey " + count(picky, Items.HONEY_BOTTLE)
                        + ", flesh " + count(picky, Items.ROTTEN_FLESH) + ", bread " + count(picky, Items.BREAD));
                FixesConfig.PS_AUTO_FEEDER_SKIPS_SPECIAL_FOOD.set(false);
                picky.getFoodData().setFoodLevel(0);
                picky.getInventory().setItem(4, ItemStack.EMPTY);
                MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, picky));
                h.assertTrue(count(picky, Items.GOLDEN_APPLE) < 3, "with autoFeederSkipsSpecialFood off a hungry player's golden apples are taken: " + count(picky, Items.GOLDEN_APPLE));
                FixesConfig.PS_AUTO_FEEDER_SKIPS_SPECIAL_FOOD.set(true);

                FixesConfig.PS_AUTO_FEEDER_ON_DEMAND.set(false);
                MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, player));
                h.assertTrue(count(player, Items.BREAD) == 0 && count(player, Items.ENCHANTED_GOLDEN_APPLE) == 1, "with on-demand off the old mode swallows the plain food and still leaves the apple: bread "
                        + count(player, Items.BREAD) + ", apple " + count(player, Items.ENCHANTED_GOLDEN_APPLE));
            } else {
                h.assertTrue(count(player, Items.BREAD) == 0 && count(player, Items.ENCHANTED_GOLDEN_APPLE) == 0, "as shipped a full player's food is swallowed at once: bread "
                        + count(player, Items.BREAD) + ", apple " + count(player, Items.ENCHANTED_GOLDEN_APPLE));
            }
        } finally {
            FixesConfig.PS_AUTO_FEEDER_ON_DEMAND.set(saved);
            FixesConfig.PS_AUTO_FEEDER_SKIPS_SPECIAL_FOOD.set(savedSpecial);
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- F-56

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void the_mob_repulsor_leaves_a_mob_in_the_wearers_block_alone(GameTestHelper h) {
        BlockPos here = new BlockPos(3, 64, -7);
        h.assertTrue(RepulsorOwnBlock.skips(true, here, new BlockPos(3, 64, -7)), "the rule: the same block is skipped");
        h.assertFalse(RepulsorOwnBlock.skips(true, here, here.above()) || RepulsorOwnBlock.skips(true, here, here.east()), "a neighbouring block is not");
        h.assertFalse(RepulsorOwnBlock.skips(false, here, here), "nor anything with the switch off");

        boolean fixOn = fixOn(h, RepulsorOwnBlock.ID);
        boolean saved = FixesConfig.PS_REPULSOR_SKIPS_OWN_BLOCK.get();
        ServerLevel level = h.getLevel();
        ServerPlayer player = Suits.wearing(h, EquipmentSlot.CHEST, Suits.CHESTPLATE, Suits.BATTERY, MOB_REPULSOR);
        Zombie same = EntityType.ZOMBIE.create(level);
        Zombie near = EntityType.ZOMBIE.create(level);
        try {
            FixesConfig.PS_REPULSOR_SKIPS_OWN_BLOCK.set(true);
            Suits.modular(player, EquipmentSlot.CHEST).toggleModule(MOB_REPULSOR, true);
            Suits.charge(player, 500_000);
            same.moveTo(player.getX(), player.getY(), player.getZ());
            same.setNoAi(true);
            near.moveTo(player.getX() + 3, player.getY(), player.getZ());
            near.setNoAi(true);
            level.addFreshEntity(same);
            level.addFreshEntity(near);
            long skipped = RepulsorOwnBlock.skipped();
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, player));
            Vec3 pushed = near.getDeltaMovement();
            h.assertTrue(pushed.x > 0 && !Double.isNaN(pushed.x), "a mob three blocks away is still pushed away: " + pushed);
            Vec3 motion = same.getDeltaMovement();
            if (fixOn) {
                h.assertTrue(!Double.isNaN(motion.x) && !Double.isNaN(motion.y) && !Double.isNaN(motion.z), "the mob in the wearer's block keeps a real motion: " + motion);
                h.assertTrue(RepulsorOwnBlock.skipped() == skipped + 1, "one push skipped, got " + (RepulsorOwnBlock.skipped() - skipped));
                FixesConfig.PS_REPULSOR_SKIPS_OWN_BLOCK.set(false);
                MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, player));
                h.assertTrue(Double.isNaN(same.getDeltaMovement().x), "with the switch off Powersuits' NaN is back: " + same.getDeltaMovement());
            } else {
                h.assertTrue(Double.isNaN(motion.x), "as shipped the mob in the wearer's block gets a NaN motion: " + motion);
            }
        } finally {
            FixesConfig.PS_REPULSOR_SKIPS_OWN_BLOCK.set(saved);
            same.discard();
            near.discard();
        }
        h.succeed();
    }
}
