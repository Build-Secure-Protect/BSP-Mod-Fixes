package com.mrgregles.bsp_mod_fixes.gametest;

import com.mrgregles.bsp_mod_fixes.BSPModFixes;
import com.mrgregles.bsp_mod_fixes.FixesConfig;
import com.mrgregles.bsp_mod_fixes.MixinFixPlugin;
import com.mrgregles.bsp_mod_fixes.fix.Fixes;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.ChargingBaseDrops;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.EnchantmentKeeper;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.InstallRecipeRoom;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.ModeChangeGuard;
import lehjr.numina.common.capabilities.inventory.modularitem.IModularItem;
import lehjr.numina.common.energy.ElectricItemUtils;
import lehjr.numina.common.item.ItemUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/**
 * MF-52: the item-loss fixes from MF-49's list. F-57 the crafting-grid module install, F-58 the mode change for an item with
 * no mode, F-59 the Charging Base's battery, F-60 the enchantment modules. The recipe, the menu, the block and the modules
 * are the real Numina and Powersuits ones on mock players. With {@code -PskipFixes=} naming a fix's mixin its test asserts
 * the patched mod as shipped instead.
 */
@GameTestHolder(BSPModFixes.MODID)
@PrefixGameTestTemplate(false)
public class ModuleLossGameTests {
    private static final ResourceLocation ADVANCED_BATTERY = ResourceLocation.fromNamespaceAndPath("numina", "battery_advanced");
    private static final ResourceLocation DIAMOND_PLATING = ResourceLocation.fromNamespaceAndPath("powersuits", "plating_diamond");
    private static final ResourceLocation CHARGING_BASE = ResourceLocation.fromNamespaceAndPath("numina", "charging_base");

    private static boolean fixOn(GameTestHelper h, String id) {
        boolean on = !Fixes.skipped().containsKey(id);
        h.assertTrue(on || Fixes.skipped().get(id).equals(MixinFixPlugin.SKIP_REASON), id + " is applied or switched off for this run: " + Fixes.skipped());
        return on;
    }

    private static Item item(ResourceLocation id) {
        return ForgeRegistries.ITEMS.getValue(id);
    }

    /** Whether the stack's saved module list (its NBT, which is what survives) names the module. */
    private static boolean savedWith(ItemStack modular, ResourceLocation module) {
        CompoundTag tag = modular.getTagElement("MMModItem");
        return tag != null && tag.toString().contains("\"" + module + "\"");
    }

    // ---------------------------------------------------------------- F-57

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void the_crafting_grid_install_needs_room_for_the_module(GameTestHelper h) {
        boolean fixOn = fixOn(h, InstallRecipeRoom.ID);
        boolean saved = FixesConfig.PS_INSTALL_RECIPE_NEEDS_ROOM.get();
        try {
            FixesConfig.PS_INSTALL_RECIPE_NEEDS_ROOM.set(true);
            // a chestplate with room: the battery is installed and the grid emptied, fix on or off
            ServerPlayer p = Suits.wearing(h, EquipmentSlot.CHEST, Suits.CHESTPLATE);
            ItemStack roomy = p.getItemBySlot(EquipmentSlot.CHEST);
            p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            CraftingMenu menu = new CraftingMenu(81, p.getInventory(), ContainerLevelAccess.create(h.getLevel(), h.absolutePos(new BlockPos(2, 2, 2))));
            p.containerMenu = menu;
            menu.getSlot(1).set(roomy);
            menu.getSlot(2).set(new ItemStack(item(ADVANCED_BATTERY)));
            menu.slotsChanged(null);
            h.assertTrue(savedWith(menu.getSlot(0).getItem(), ADVANCED_BATTERY), "with room, the result is the chestplate with the battery installed: " + menu.getSlot(0).getItem().getTag());
            menu.clicked(0, 0, ClickType.PICKUP, p);
            h.assertTrue(savedWith(menu.getCarried(), ADVANCED_BATTERY) && menu.getSlot(1).getItem().isEmpty() && menu.getSlot(2).getItem().isEmpty(),
                    "taking it uses up the piece and the module");
            menu.setCarried(ItemStack.EMPTY);

            // a chestplate whose battery slot and armor slot are taken, beside a second battery
            ServerPlayer q = Suits.wearing(h, EquipmentSlot.CHEST, Suits.CHESTPLATE, Suits.BATTERY, DIAMOND_PLATING);
            ItemStack full = q.getItemBySlot(EquipmentSlot.CHEST);
            q.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            CraftingMenu second = new CraftingMenu(82, q.getInventory(), ContainerLevelAccess.create(h.getLevel(), h.absolutePos(new BlockPos(2, 2, 2))));
            q.containerMenu = second;
            second.getSlot(1).set(full);
            second.getSlot(2).set(new ItemStack(item(ADVANCED_BATTERY)));
            long refused = InstallRecipeRoom.refused();
            second.slotsChanged(null);
            if (fixOn) {
                h.assertTrue(second.getSlot(0).getItem().isEmpty(), "with no room, nothing is offered: " + second.getSlot(0).getItem());
                h.assertTrue(InstallRecipeRoom.refused() > refused, "the match was turned down");
                second.clicked(0, 0, ClickType.PICKUP, q);
                h.assertTrue(second.getSlot(1).getItem() == full && second.getSlot(2).getItem().is(item(ADVANCED_BATTERY)) && second.getCarried().isEmpty(),
                        "and the piece and the battery stay on the grid");
                // two batteries for a piece with one free battery slot: one would fit, the other not, so no match
                ServerPlayer t = Suits.wearing(h, EquipmentSlot.CHEST, Suits.CHESTPLATE);
                ItemStack oneSlot = t.getItemBySlot(EquipmentSlot.CHEST);
                t.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                CraftingMenu third = new CraftingMenu(83, t.getInventory(), ContainerLevelAccess.create(h.getLevel(), h.absolutePos(new BlockPos(2, 2, 2))));
                t.containerMenu = third;
                third.getSlot(1).set(oneSlot);
                third.getSlot(2).set(new ItemStack(item(ADVANCED_BATTERY)));
                third.getSlot(3).set(new ItemStack(item(Suits.BATTERY)));
                third.slotsChanged(null);
                h.assertTrue(third.getSlot(0).getItem().isEmpty(), "two batteries for one free battery slot: nothing is offered: " + third.getSlot(0).getItem());
                FixesConfig.PS_INSTALL_RECIPE_NEEDS_ROOM.set(false);
                second.slotsChanged(null);
                h.assertFalse(second.getSlot(0).getItem().isEmpty(), "with the switch off Numina's match is back");
            } else {
                h.assertTrue(!second.getSlot(0).getItem().isEmpty() && !savedWith(second.getSlot(0).getItem(), ADVANCED_BATTERY), "as shipped the unchanged piece is offered");
                second.clicked(0, 0, ClickType.PICKUP, q);
                h.assertTrue(second.getSlot(2).getItem().isEmpty() && !savedWith(second.getCarried(), ADVANCED_BATTERY), "as shipped taking it eats the second battery");
            }
        } finally {
            FixesConfig.PS_INSTALL_RECIPE_NEEDS_ROOM.set(saved);
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- F-58

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void a_mode_change_leaves_an_item_with_no_mode_in_the_hand(GameTestHelper h) {
        h.assertTrue(ModeChangeGuard.changes(true, false) && ModeChangeGuard.changes(false, true) && !ModeChangeGuard.changes(false, false),
                "the rule: a mode-changing item, or a foreign item that stores one; nothing else");
        boolean fixOn = fixOn(h, ModeChangeGuard.ID);
        boolean saved = FixesConfig.PS_MODE_CHANGE_NEEDS_MODE_ITEM.get();
        try {
            FixesConfig.PS_MODE_CHANGE_NEEDS_MODE_ITEM.set(true);
            ServerPlayer p = MockPlayers.serverPlayer(h, GameType.SURVIVAL);
            p.moveTo(h.absoluteVec(new Vec3(4, 2, 4)));
            p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 5));
            long refused = ModeChangeGuard.refused();
            ItemUtils.setModeAndSwapIfNeeded(p, 1);
            if (fixOn) {
                h.assertTrue(p.getMainHandItem().is(Items.DIAMOND) && p.getMainHandItem().getCount() == 5 && ModeChangeGuard.refused() == refused + 1,
                        "the diamonds stay in the hand and the call is counted as dropped: " + p.getMainHandItem());
                FixesConfig.PS_MODE_CHANGE_NEEDS_MODE_ITEM.set(false);
                ItemUtils.setModeAndSwapIfNeeded(p, 1);
                h.assertTrue(p.getMainHandItem().isEmpty(), "with the switch off Numina empties the hand");
                FixesConfig.PS_MODE_CHANGE_NEEDS_MODE_ITEM.set(true);
            } else {
                h.assertTrue(p.getMainHandItem().isEmpty(), "as shipped the hand is emptied: " + p.getMainHandItem());
            }
            // a fist's mode still changes
            ServerPlayer fistHolder = Suits.holding(h, Suits.RAILGUN, Suits.BATTERY);
            ItemStack fist = fistHolder.getMainHandItem();
            refused = ModeChangeGuard.refused();
            ItemUtils.setModeAndSwapIfNeeded(fistHolder, 0);
            h.assertTrue(fistHolder.getMainHandItem().is(fist.getItem()) && ModeChangeGuard.refused() == refused, "a Power Fist's mode change is let through and the fist stays in the hand");
        } finally {
            FixesConfig.PS_MODE_CHANGE_NEEDS_MODE_ITEM.set(saved);
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- F-59

    private static ItemStack chargedBattery() {
        ItemStack battery = new ItemStack(item(Suits.BATTERY));
        battery.getCapability(ForgeCapabilities.ENERGY).ifPresent(e -> e.receiveEnergy(500_000, false));
        return battery;
    }

    /** Places a Charging Base holding a charged battery, breaks it as {@code breaker} says, and returns what dropped (the drops are discarded). */
    private static List<ItemStack> breakBase(GameTestHelper h, BlockPos pos, java.util.function.Consumer<BlockPos> breaker) {
        ServerLevel level = h.getLevel();
        Block base = ForgeRegistries.BLOCKS.getValue(CHARGING_BASE);
        level.setBlock(pos, base.defaultBlockState(), 3);
        BlockEntity blockEntity = level.getBlockEntity(pos);
        ItemStack left = blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER).map(handler -> handler.insertItem(0, chargedBattery(), false)).orElse(chargedBattery());
        h.assertTrue(left.isEmpty(), "the base took the battery");
        breaker.accept(pos);
        List<ItemEntity> entities = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3));
        List<ItemStack> drops = entities.stream().map(ItemEntity::getItem).map(ItemStack::copy).toList();
        entities.forEach(ItemEntity::discard);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        return drops;
    }

    private static long batteries(List<ItemStack> drops) {
        return drops.stream().filter(s -> s.is(item(Suits.BATTERY))).count();
    }

    private static long batteriesInsideBases(List<ItemStack> drops) {
        return drops.stream().filter(s -> s.is(item(CHARGING_BASE)) && String.valueOf(s.getTag()).contains("numina:battery_basic")).count();
    }

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void a_charging_base_drops_its_battery_however_it_is_removed(GameTestHelper h) {
        ItemStack carrier = new ItemStack(item(CHARGING_BASE));
        h.assertFalse(ChargingBaseDrops.stripContents(carrier), "a base item with no data has nothing to strip");
        boolean fixOn = fixOn(h, ChargingBaseDrops.ID);
        boolean saved = FixesConfig.PS_CHARGING_BASE_DROPS_BATTERY.get();
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(6, 2, 6));
        try {
            FixesConfig.PS_CHARGING_BASE_DROPS_BATTERY.set(true);
            List<ItemStack> byHand = breakBase(h, pos, at -> {
                ServerPlayer p = MockPlayers.serverPlayer(h, GameType.SURVIVAL);
                p.moveTo(h.absoluteVec(new Vec3(5, 2, 6)));
                p.gameMode.destroyBlock(at);
            });
            List<ItemStack> byPickaxe = breakBase(h, pos, at -> {
                ServerPlayer p = MockPlayers.serverPlayer(h, GameType.SURVIVAL);
                p.moveTo(h.absoluteVec(new Vec3(5, 2, 6)));
                p.getInventory().setItem(0, new ItemStack(Items.IRON_PICKAXE));
                p.gameMode.destroyBlock(at);
            });
            // an explosion asks the block for its drops first and removes it afterwards
            List<ItemStack> byBlast = breakBase(h, pos, at -> {
                net.minecraft.world.level.storage.loot.LootParams.Builder loot = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                        .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.atCenterOf(at))
                        .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, new ItemStack(Items.IRON_PICKAXE))
                        .withOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY, level.getBlockEntity(at));
                level.getBlockState(at).getDrops(loot).forEach(stack -> Block.popResource(level, at, stack));
                level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
            });
            if (fixOn) {
                h.assertTrue(batteries(byHand) == 1 && batteriesInsideBases(byHand) == 0, "broken by hand: the battery drops, charged: " + byHand);
                h.assertTrue(byHand.stream().filter(s -> s.is(item(Suits.BATTERY))).allMatch(s -> String.valueOf(s.getTag()).contains("500000")), "with its energy: " + byHand);
                h.assertTrue(batteries(byPickaxe) == 1 && batteriesInsideBases(byPickaxe) == 0 && byPickaxe.stream().anyMatch(s -> s.is(item(CHARGING_BASE))),
                        "mined with a pickaxe: the base and the battery drop, the battery once and not inside the base: " + byPickaxe);
                h.assertTrue(batteries(byBlast) == 1 && batteriesInsideBases(byBlast) == 0, "drops taken before the removal, as an explosion does: the battery once: " + byBlast);
                FixesConfig.PS_CHARGING_BASE_DROPS_BATTERY.set(false);
                List<ItemStack> off = breakBase(h, pos, at -> level.setBlock(at, Blocks.AIR.defaultBlockState(), 3));
                h.assertTrue(off.isEmpty(), "with the switch off a removed base drops nothing, as Numina has it: " + off);
            } else {
                h.assertTrue(byHand.isEmpty(), "as shipped a base broken by hand drops nothing: " + byHand);
                h.assertTrue(batteries(byPickaxe) == 0 && batteriesInsideBases(byPickaxe) == 1, "as shipped the pickaxe's base carries the battery inside: " + byPickaxe);
            }
        } finally {
            FixesConfig.PS_CHARGING_BASE_DROPS_BATTERY.set(saved);
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- F-60

    private static void tick(ServerPlayer p) {
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, p));
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
    }

    private static int fortune(ServerPlayer p) {
        return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, p.getMainHandItem());
    }

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void a_modules_enchantment_needs_the_module_and_the_energy(GameTestHelper h) {
        h.assertTrue(EnchantmentKeeper.powered(10_001, 10_000) && !EnchantmentKeeper.powered(10_000, 10_000) && !EnchantmentKeeper.powered(0, 0),
                "the rule is Numina's own: the energy must be above the price");
        boolean fixOn = fixOn(h, EnchantmentKeeper.ID);
        boolean saved = FixesConfig.PS_ENCHANTMENT_NEEDS_MODULE_AND_ENERGY.get();
        try {
            FixesConfig.PS_ENCHANTMENT_NEEDS_MODULE_AND_ENERGY.set(true);
            ServerPlayer p = Suits.holding(h, Suits.FORTUNE, Suits.BATTERY);
            IModularItem fist = Suits.modular(p, EquipmentSlot.MAINHAND);
            fist.setModuleTweakDouble(Suits.FORTUNE, "enchLevel", 1.0);
            fist.toggleModule(Suits.FORTUNE, true);
            Suits.charge(p, 900_000);
            tick(p);
            h.assertTrue(fortune(p) == 3, "switched on and powered: Fortune III on the fist, got " + fortune(p));
            h.assertTrue(!fixOn || p.getMainHandItem().getTag().contains(EnchantmentKeeper.MARK), "and the fist is marked as carrying a module's enchantment");

            ElectricItemUtils.drainPlayerEnergy(p, 1.0E9, false);
            long unpowered = EnchantmentKeeper.unpowered();
            tick(p);
            if (fixOn) {
                h.assertTrue(fortune(p) == 0 && EnchantmentKeeper.unpowered() == unpowered + 1, "with the battery empty the enchantment is taken off: level " + fortune(p));
            } else {
                h.assertTrue(fortune(p) == 3, "as shipped the enchantment stays on an empty battery: level " + fortune(p));
            }

            Suits.charge(p, 900_000);
            tick(p);
            h.assertTrue(fortune(p) == 3, "charged again: it is back, level " + fortune(p));
            IModularItem again = Suits.modular(p, EquipmentSlot.MAINHAND);
            ItemStack salvaged = again.extractItem(again.findInstalledModule(Suits.FORTUNE), 1, false);
            h.assertTrue(salvaged.is(item(Suits.FORTUNE)), "the module is salvaged");
            long orphaned = EnchantmentKeeper.orphaned();
            tick(p);
            if (fixOn) {
                h.assertTrue(fortune(p) == 0 && EnchantmentKeeper.orphaned() == orphaned + 1 && !p.getMainHandItem().getTag().contains(EnchantmentKeeper.MARK),
                        "the fist no longer has the module: the enchantment and the mark are taken off: level " + fortune(p));
                // an enchantment the fist got some other way is not a module's and stays
                p.getMainHandItem().enchant(Enchantments.UNBREAKING, 2);
                tick(p);
                h.assertTrue(EnchantmentHelper.getItemEnchantmentLevel(Enchantments.UNBREAKING, p.getMainHandItem()) == 2, "an enchantment that is no module's stays");
                // the switch off: Numina's behaviour
                FixesConfig.PS_ENCHANTMENT_NEEDS_MODULE_AND_ENERGY.set(false);
                ServerPlayer q = Suits.holding(h, Suits.FORTUNE, Suits.BATTERY);
                Suits.modular(q, EquipmentSlot.MAINHAND).setModuleTweakDouble(Suits.FORTUNE, "enchLevel", 1.0);
                Suits.modular(q, EquipmentSlot.MAINHAND).toggleModule(Suits.FORTUNE, true);
                Suits.charge(q, 900_000);
                tick(q);
                ElectricItemUtils.drainPlayerEnergy(q, 1.0E9, false);
                tick(q);
                h.assertTrue(fortune(q) == 3, "with the switch off the enchantment stays on an empty battery, as Numina has it");
            } else {
                h.assertTrue(fortune(p) == 3, "as shipped the enchantment stays on the fist after the module is salvaged: level " + fortune(p));
            }
            if (fixOn) {
                // switched off after a single active tick: Numina's own flags have not reached the fist's NBT yet, and its
                // inactive tick removes nothing; the charge comes before the toggle so the module stack is not re-attached
                FixesConfig.PS_ENCHANTMENT_NEEDS_MODULE_AND_ENERGY.set(true);
                ServerPlayer r = Suits.holding(h, Suits.FORTUNE, Suits.BATTERY);
                Suits.modular(r, EquipmentSlot.MAINHAND).setModuleTweakDouble(Suits.FORTUNE, "enchLevel", 1.0);
                Suits.charge(r, 900_000);
                Suits.modular(r, EquipmentSlot.MAINHAND).toggleModule(Suits.FORTUNE, true);
                MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, r));
                h.assertTrue(fortune(r) == 3, "one active tick: Fortune III, got " + fortune(r));
                Suits.modular(r, EquipmentSlot.MAINHAND).toggleModule(Suits.FORTUNE, false);
                long switchedOff = EnchantmentKeeper.switchedOff();
                tick(r);
                h.assertTrue(EnchantmentKeeper.switchedOff() == switchedOff + 1, "Numina's own inactive tick left it on (its flags were lost); this fix took it off: "
                        + (EnchantmentKeeper.switchedOff() - switchedOff));
                h.assertTrue(fortune(r) == 0 && (r.getMainHandItem().getTag() == null || !r.getMainHandItem().getTag().contains(EnchantmentKeeper.MARK)),
                        "switched off after one active tick: the enchantment and the mark are gone: level " + fortune(r) + ", tag " + r.getMainHandItem().getTag());
            }
        } finally {
            FixesConfig.PS_ENCHANTMENT_NEEDS_MODULE_AND_ENERGY.set(saved);
        }
        h.succeed();
    }
}
