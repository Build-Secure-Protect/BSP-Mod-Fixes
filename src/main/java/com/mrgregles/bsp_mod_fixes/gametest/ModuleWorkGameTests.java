package com.mrgregles.bsp_mod_fixes.gametest;

import com.mrgregles.bsp_mod_fixes.BSPModFixes;
import com.mrgregles.bsp_mod_fixes.FixesConfig;
import com.mrgregles.bsp_mod_fixes.MixinFixPlugin;
import com.mrgregles.bsp_mod_fixes.fix.Fixes;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.ArmorStandView;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.BlinkLanding;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.ClimbAssistStep;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.CoolingPower;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.FistAquaAffinity;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.LeafBlower;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.ParachuteGlider;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.PoweredHarvest;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.RiftSafeSpot;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.SelectiveLimit;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.ShearsDrops;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.SprintBonus;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.SuitFov;
import lehjr.numina.common.capabilities.NuminaCapabilities;
import lehjr.numina.common.capabilities.inventory.modularitem.IModularItem;
import lehjr.numina.common.capabilities.module.miningenhancement.IMiningEnhancementModule;
import lehjr.numina.common.capabilities.module.powermodule.IPowerModule;
import lehjr.numina.common.capabilities.module.rightclick.IRightClickModule;
import lehjr.numina.common.capabilities.module.tickable.IPlayerTickModule;
import lehjr.numina.common.container.ArmorStandMenu;
import lehjr.numina.common.energy.ElectricItemUtils;
import lehjr.numina.common.entity.NuminaArmorStand;
import lehjr.numina.common.heat.HeatUtils;
import lehjr.numina.common.tags.TagUtils;
import lehjr.powersuits.common.item.module.movement.DimensionalRiftModule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * F-65 to F-76: the armor stand screen and the modules that did nothing or the wrong thing, each against the real Numina
 * and Powersuits code on mock players. A test whose fix is a mixin asserts the mod as shipped when that mixin is switched
 * off with {@code -PskipFixes}; a test whose fix is an event listener switches its config value off for that leg.
 */
@GameTestHolder(BSPModFixes.MODID)
@PrefixGameTestTemplate(false)
public class ModuleWorkGameTests {
    private static ResourceLocation ps(String path) {
        return ResourceLocation.fromNamespaceAndPath("powersuits", path);
    }

    private static final ResourceLocation PICKAXE = ps("pickaxe");
    private static final ResourceLocation DIAMOND_UPGRADE = ps("diamond_pick_upgrade");
    private static final ResourceLocation SHEARS = ps("shears");
    private static final ResourceLocation LEAF_BLOWER = ps("leaf_blower");
    private static final ResourceLocation CLIMB_ASSIST = ps("climb_assist");
    private static final ResourceLocation SELECTIVE_MINER = ps("selective_miner");
    private static final ResourceLocation BLINK_DRIVE = ps("blink_drive");
    private static final ResourceLocation RIFT = ps("dim_rift_gen");
    private static final ResourceLocation PARACHUTE = ps("parachute");
    private static final ResourceLocation COOLING_SYSTEM = ps("cooling_system");

    private static boolean fixOn(GameTestHelper h, String id) {
        boolean on = !Fixes.skipped().containsKey(id);
        h.assertTrue(on || Fixes.skipped().get(id).equals(MixinFixPlugin.SKIP_REASON), id + " is applied or switched off for this run: " + Fixes.skipped());
        return on;
    }

    private static void tick(ServerPlayer p) {
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, p));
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

    private static int inv(AbstractContainerMenu menu, ServerPlayer p, int inventorySlot) {
        for (int i = 0; i < menu.slots.size(); i++) {
            if (menu.slots.get(i).container == p.getInventory() && menu.slots.get(i).getContainerSlot() == inventorySlot) {
                return i;
            }
        }
        throw new AssertionError("the menu has no slot for inventory slot " + inventorySlot);
    }

    private static void click(AbstractContainerMenu menu, ServerPlayer p, int slot) {
        menu.clicked(slot, 0, ClickType.PICKUP, p);
    }

    /** The item entities within five blocks, by item id; they are removed. */
    private static Map<String, Integer> drops(ServerLevel level, BlockPos around) {
        Map<String, Integer> found = new TreeMap<>();
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(around).inflate(5))) {
            found.merge(ForgeRegistries.ITEMS.getKey(e.getItem().getItem()).toString(), e.getItem().getCount(), Integer::sum);
            e.discard();
        }
        return found;
    }

    private static int dropped(Map<String, Integer> drops, Item item) {
        return drops.getOrDefault(ForgeRegistries.ITEMS.getKey(item).toString(), 0);
    }

    /** Sets the block, has the player break it the way a finished dig does, and answers what dropped. */
    private static Map<String, Integer> breakBlock(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
        if (state.is(Blocks.GRASS)) {
            level.setBlock(pos.below(), Blocks.DIRT.defaultBlockState(), 3);
        }
        level.setBlock(pos, state, 3);
        p.gameMode.destroyBlock(pos);
        Map<String, Integer> out = drops(level, pos);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        level.setBlock(pos.below(), Blocks.AIR.defaultBlockState(), 3);
        return out;
    }

    private static void drainAll(ServerPlayer p) {
        ElectricItemUtils.drainPlayerEnergy(p, ElectricItemUtils.getPlayerEnergy(p));
    }

    // ---------------------------------------------------------------- F-65

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void the_armor_stand_screen_is_a_live_view(GameTestHelper h) {
        boolean fixOn = fixOn(h, ArmorStandView.ID);
        h.assertTrue(ArmorStandView.slot(4) == EquipmentSlot.CHEST && ArmorStandView.slot(0) == EquipmentSlot.MAINHAND && ArmorStandView.slot(6) == null, "pure: the container index names the slot");
        h.assertTrue(ArmorStandView.valid(false, true, 63.9) && !ArmorStandView.valid(false, true, 64.1) && !ArmorStandView.valid(true, true, 1) && !ArmorStandView.valid(false, false, 1),
                "pure: valid only for a stand that exists in the same world within 8 blocks");
        ServerLevel level = h.getLevel();
        Vec3 at = h.absoluteVec(new Vec3(6.5, 2, 6.5));
        BlockPos atPos = BlockPos.containing(at);
        ServerPlayer a = MockPlayers.serverPlayer(h, GameType.SURVIVAL);
        a.moveTo(at.add(1, 0, 0));
        ServerPlayer b = MockPlayers.serverPlayer(h, GameType.SURVIVAL);
        b.moveTo(at.add(-1, 0, 0));
        final int chest = 1; // the menu's slots: head, chest, legs, feet, off hand, main hand

        // two viewers: A puts a chestplate on, B opens, A takes it back, B reaches for it
        NuminaArmorStand first = new NuminaArmorStand(level, at.x, at.y, at.z);
        level.addFreshEntity(first);
        a.getInventory().setItem(0, new ItemStack(Items.DIAMOND_CHESTPLATE));
        ArmorStandMenu ma = new ArmorStandMenu(1, a.getInventory(), first);
        click(ma, a, inv(ma, a, 0));
        click(ma, a, chest);
        h.assertTrue(first.getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE) && count(a, Items.DIAMOND_CHESTPLATE) == 0 && ma.getCarried().isEmpty(),
                "A's chestplate is on the stand: " + first.getItemBySlot(EquipmentSlot.CHEST));
        ArmorStandMenu mb = new ArmorStandMenu(2, b.getInventory(), first);
        h.assertTrue(mb.getSlot(chest).getItem().is(Items.DIAMOND_CHESTPLATE), "B's screen shows it");
        click(ma, a, chest);
        click(ma, a, inv(ma, a, 0));
        h.assertTrue(count(a, Items.DIAMOND_CHESTPLATE) == 1 && first.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "A has it back and the stand is bare");
        boolean stale = mb.getSlot(chest).getItem().is(Items.DIAMOND_CHESTPLATE);
        click(mb, b, chest);
        click(mb, b, inv(mb, b, 0));
        int total = count(a, Items.DIAMOND_CHESTPLATE) + count(b, Items.DIAMOND_CHESTPLATE);
        if (fixOn) {
            h.assertTrue(!stale && total == 1 && count(b, Items.DIAMOND_CHESTPLATE) == 0, "B's screen showed the bare stand and B took nothing: stale " + stale + ", chestplates " + total);
        } else {
            h.assertTrue(stale && total == 2, "as shipped B's screen still showed the chestplate and B took a second one: stale " + stale + ", chestplates " + total);
        }
        ma.removed(a);
        mb.removed(b);
        first.discard();
        a.getInventory().clearContent();
        b.getInventory().clearContent();

        // two viewers placing into one slot
        NuminaArmorStand second = new NuminaArmorStand(level, at.x, at.y, at.z);
        level.addFreshEntity(second);
        a.getInventory().setItem(0, new ItemStack(Items.DIAMOND_CHESTPLATE));
        b.getInventory().setItem(0, new ItemStack(Items.IRON_CHESTPLATE));
        ma = new ArmorStandMenu(3, a.getInventory(), second);
        mb = new ArmorStandMenu(4, b.getInventory(), second);
        click(ma, a, inv(ma, a, 0));
        click(ma, a, chest);
        click(mb, b, inv(mb, b, 0));
        click(mb, b, chest);
        ma.removed(a);
        mb.removed(b);
        int diamond = count(a, Items.DIAMOND_CHESTPLATE) + count(b, Items.DIAMOND_CHESTPLATE) + (second.getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE) ? 1 : 0)
                + dropped(drops(level, atPos), Items.DIAMOND_CHESTPLATE);
        if (fixOn) {
            h.assertTrue(diamond == 1 && second.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE) && count(b, Items.DIAMOND_CHESTPLATE) == 1,
                    "B swapped: the stand wears iron and B holds A's diamond one: diamond " + diamond + ", stand " + second.getItemBySlot(EquipmentSlot.CHEST));
        } else {
            h.assertTrue(diamond == 0, "as shipped A's chestplate is gone: " + diamond);
        }
        second.discard();
        a.getInventory().clearContent();
        b.getInventory().clearContent();

        // one viewer, the stand destroyed with the screen open
        NuminaArmorStand third = new NuminaArmorStand(level, at.x, at.y, at.z);
        level.addFreshEntity(third);
        a.getInventory().setItem(0, new ItemStack(Items.DIAMOND_CHESTPLATE));
        ma = new ArmorStandMenu(5, a.getInventory(), third);
        click(ma, a, inv(ma, a, 0));
        click(ma, a, chest);
        third.hurt(level.damageSources().explosion(null, null), 10f);
        h.assertTrue(third.isRemoved(), "the stand is destroyed");
        h.assertTrue(ma.stillValid(a) == !fixOn, "the screen of a destroyed stand is " + (fixOn ? "invalid" : "still valid, as shipped"));
        click(ma, a, chest);
        click(ma, a, inv(ma, a, 0));
        int afterBlast = count(a, Items.DIAMOND_CHESTPLATE) + dropped(drops(level, atPos), Items.DIAMOND_CHESTPLATE);
        h.assertTrue(afterBlast == (fixOn ? 1 : 2), "the destroyed stand's chestplate exists " + (fixOn ? "once" : "twice, as shipped") + ": " + afterBlast);
        a.getInventory().clearContent();
        a.getInventory().setItem(1, new ItemStack(Items.IRON_CHESTPLATE));
        long saved = ArmorStandView.saved();
        click(ma, a, inv(ma, a, 1));
        click(ma, a, chest);
        ma.removed(a);
        int iron = count(a, Items.IRON_CHESTPLATE) + dropped(drops(level, atPos), Items.IRON_CHESTPLATE);
        if (fixOn) {
            h.assertTrue(iron == 1 && ArmorStandView.saved() == saved + 1, "an item put on the destroyed stand is dropped, not lost: " + iron);
        } else {
            h.assertTrue(iron == 0, "as shipped an item put on the destroyed stand is gone: " + iron);
        }
        a.getInventory().clearContent();

        // the other ways a click moves an item: shift-click and the number keys
        if (fixOn) {
            NuminaArmorStand worn = new NuminaArmorStand(level, at.x, at.y, at.z);
            level.addFreshEntity(worn);
            a.getInventory().setItem(0, new ItemStack(Items.DIAMOND_CHESTPLATE));
            ma = new ArmorStandMenu(7, a.getInventory(), worn);
            mb = new ArmorStandMenu(8, b.getInventory(), worn);
            ma.clicked(inv(ma, a, 0), 0, ClickType.QUICK_MOVE, a);
            h.assertTrue(worn.getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE) && count(a, Items.DIAMOND_CHESTPLATE) == 0 && mb.getSlot(chest).getItem().is(Items.DIAMOND_CHESTPLATE),
                    "a shift-click puts the chestplate on the stand, and the other screen shows it: " + worn.getItemBySlot(EquipmentSlot.CHEST));
            mb.clicked(chest, 0, ClickType.QUICK_MOVE, b);
            h.assertTrue(worn.getItemBySlot(EquipmentSlot.CHEST).isEmpty() && count(b, Items.DIAMOND_CHESTPLATE) == 1 && ma.getSlot(chest).getItem().isEmpty(),
                    "the other viewer's shift-click takes it off, once: stand " + worn.getItemBySlot(EquipmentSlot.CHEST) + ", B " + count(b, Items.DIAMOND_CHESTPLATE));
            ma.clicked(chest, 0, ClickType.QUICK_MOVE, a);
            h.assertTrue(count(a, Items.DIAMOND_CHESTPLATE) == 0, "and the first viewer's shift-click on the bare slot takes nothing");
            int hotbar = -1;
            for (int i = 0; i < 9; i++) {
                if (b.getInventory().getItem(i).is(Items.DIAMOND_CHESTPLATE)) {
                    hotbar = i;
                }
            }
            if (hotbar < 0) {
                hotbar = 0;
                b.getInventory().clearContent();
                b.getInventory().setItem(0, new ItemStack(Items.DIAMOND_CHESTPLATE));
            }
            mb.clicked(chest, hotbar, ClickType.SWAP, b);
            h.assertTrue(worn.getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE) && count(b, Items.DIAMOND_CHESTPLATE) == 0, "a number key puts it on");
            ma.clicked(chest, 3, ClickType.SWAP, a);
            mb.clicked(chest, 4, ClickType.SWAP, b);
            h.assertTrue(worn.getItemBySlot(EquipmentSlot.CHEST).isEmpty() && count(a, Items.DIAMOND_CHESTPLATE) == 1 && count(b, Items.DIAMOND_CHESTPLATE) == 0,
                    "a number key takes it off for the first viewer and gives the second nothing: A " + count(a, Items.DIAMOND_CHESTPLATE) + ", B " + count(b, Items.DIAMOND_CHESTPLATE));
            // a right click, the off-hand key and the drop key
            a.getInventory().clearContent();
            a.getInventory().setItem(2, new ItemStack(Items.DIAMOND_CHESTPLATE));
            ma.clicked(inv(ma, a, 2), 1, ClickType.PICKUP, a);
            ma.clicked(chest, 1, ClickType.PICKUP, a);
            h.assertTrue(worn.getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE) && ma.getCarried().isEmpty() && count(a, Items.DIAMOND_CHESTPLATE) == 0, "a right click puts it on");
            mb.clicked(chest, 40, ClickType.SWAP, b);
            h.assertTrue(worn.getItemBySlot(EquipmentSlot.CHEST).isEmpty() && b.getOffhandItem().is(Items.DIAMOND_CHESTPLATE) && ma.getSlot(chest).getItem().isEmpty(),
                    "the off-hand key takes it into the other viewer's off hand, once");
            mb.clicked(chest, 40, ClickType.SWAP, b);
            h.assertTrue(worn.getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE) && b.getOffhandItem().isEmpty(), "and puts it back");
            ma.clicked(chest, 0, ClickType.THROW, a);
            mb.clicked(chest, 0, ClickType.THROW, b);
            Map<String, Integer> thrown = drops(level, atPos);
            h.assertTrue(worn.getItemBySlot(EquipmentSlot.CHEST).isEmpty() && dropped(thrown, Items.DIAMOND_CHESTPLATE) == 1, "the drop key throws it out once for two viewers: " + thrown);
            ma.removed(a);
            mb.removed(b);
            worn.discard();
            a.getInventory().clearContent();
            b.getInventory().clearContent();
            b.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);

            // the switch is read once, when a menu is built
            boolean savedView = FixesConfig.PS_ARMOR_STAND_LIVE_VIEW.get();
            NuminaArmorStand asShipped = new NuminaArmorStand(level, at.x, at.y, at.z);
            level.addFreshEntity(asShipped);
            asShipped.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            try {
                FixesConfig.PS_ARMOR_STAND_LIVE_VIEW.set(false);
                ma = new ArmorStandMenu(9, a.getInventory(), asShipped);
                FixesConfig.PS_ARMOR_STAND_LIVE_VIEW.set(true);
                mb = new ArmorStandMenu(10, b.getInventory(), asShipped);
                h.assertTrue(ma.getSlot(chest).getItem().is(Items.IRON_CHESTPLATE) && mb.getSlot(chest).getItem().is(Items.IRON_CHESTPLATE), "both screens show the stand's chestplate");
                FixesConfig.PS_ARMOR_STAND_LIVE_VIEW.set(false);
                h.assertTrue(mb.getSlot(chest).getItem().is(Items.IRON_CHESTPLATE), "a screen opened as a live view stays one when the switch goes off: " + mb.getSlot(chest).getItem());
                click(mb, b, chest);
                h.assertTrue(asShipped.getItemBySlot(EquipmentSlot.CHEST).isEmpty() && mb.getCarried().is(Items.IRON_CHESTPLATE), "and still takes from the stand itself");
                FixesConfig.PS_ARMOR_STAND_LIVE_VIEW.set(true);
                Vec3 back = a.position();
                a.moveTo(at.add(20, 0, 0));
                h.assertTrue(ma.stillValid(a), "a screen opened with the switch off stays Numina's (valid at any distance) when the switch goes on");
                a.moveTo(back);
            } finally {
                FixesConfig.PS_ARMOR_STAND_LIVE_VIEW.set(savedView);
                mb.setCarried(ItemStack.EMPTY);
                asShipped.discard();
                a.getInventory().clearContent();
                b.getInventory().clearContent();
            }
        }

        // distance
        NuminaArmorStand fourth = new NuminaArmorStand(level, at.x, at.y, at.z);
        level.addFreshEntity(fourth);
        ma = new ArmorStandMenu(6, a.getInventory(), fourth);
        h.assertTrue(ma.stillValid(a), "valid beside the stand");
        Vec3 home = a.position();
        a.moveTo(at.add(20, 0, 0));
        h.assertTrue(ma.stillValid(a) == !fixOn, "20 blocks away the screen is " + (fixOn ? "invalid" : "still valid, as shipped"));
        a.moveTo(home);
        ma.removed(a);
        fourth.discard();
        h.succeed();
    }

    // ---------------------------------------------------------------- F-66

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void aqua_affinity_on_the_fist_undoes_the_water_penalty(GameTestHelper h) {
        h.assertTrue(FistAquaAffinity.speed(1f, true, true, false, true) == 5f && FistAquaAffinity.speed(1f, true, true, true, true) == 1f
                && FistAquaAffinity.speed(1f, true, false, false, true) == 1f && FistAquaAffinity.speed(1f, true, true, false, false) == 1f
                && FistAquaAffinity.speed(1f, false, true, false, true) == 1f, "pure: times five only under water, with no armor Aqua Affinity, with the fist's");
        ServerLevel level = h.getLevel();
        ServerPlayer p = Suits.holding(h, Suits.AQUA_AFFINITY, Suits.BATTERY);
        Suits.charge(p, 900_000);
        Suits.modular(p, EquipmentSlot.MAINHAND).toggleModule(Suits.AQUA_AFFINITY, true);
        h.assertTrue(!FistAquaAffinity.fistHasIt(p.getMainHandItem()), "before a tick the fist carries no enchantment");
        for (int i = 0; i < 3; i++) {
            tick(p);
        }
        h.assertTrue(FistAquaAffinity.fistHasIt(p.getMainHandItem()), "after the module's tick the fist carries Aqua Affinity: " + p.getMainHandItem().getEnchantmentTags());
        BlockPos feet = p.blockPosition();
        BlockPos stone = feet.offset(2, 0, 0);
        boolean saved = FixesConfig.PS_AQUA_AFFINITY_ON_THE_FIST.get();
        try {
            level.setBlock(stone, Blocks.STONE.defaultBlockState(), 3);
            float dry = p.getDigSpeed(Blocks.STONE.defaultBlockState(), stone);
            level.setBlock(feet, Blocks.WATER.defaultBlockState(), 3);
            level.setBlock(feet.above(), Blocks.WATER.defaultBlockState(), 3);
            p.baseTick();
            h.assertTrue(p.isEyeInFluid(net.minecraft.tags.FluidTags.WATER), "the player's eyes are under water");
            FixesConfig.PS_AQUA_AFFINITY_ON_THE_FIST.set(true);
            float wetOn = p.getDigSpeed(Blocks.STONE.defaultBlockState(), stone);
            FixesConfig.PS_AQUA_AFFINITY_ON_THE_FIST.set(false);
            float wetOff = p.getDigSpeed(Blocks.STONE.defaultBlockState(), stone);
            h.assertTrue(Math.abs(wetOn - dry) < 1e-4 && Math.abs(wetOff * 5 - dry) < 1e-4,
                    "under water the fist mines as fast as dry with the fix (" + wetOn + " against " + dry + ") and a fifth of it as shipped (" + wetOff + ")");
            FixesConfig.PS_AQUA_AFFINITY_ON_THE_FIST.set(true);
            Suits.modular(p, EquipmentSlot.MAINHAND).toggleModule(Suits.AQUA_AFFINITY, false);
            float wetModuleOff = p.getDigSpeed(Blocks.STONE.defaultBlockState(), stone);
            h.assertTrue(Math.abs(wetModuleOff * 5 - dry) < 1e-4, "with the module switched off the water penalty stands: " + wetModuleOff);
        } finally {
            FixesConfig.PS_AQUA_AFFINITY_ON_THE_FIST.set(saved);
            for (BlockPos q : new BlockPos[]{feet, feet.above(), stone}) {
                level.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- F-67

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void the_leaf_blower_clears_leaves_snow_and_plants(GameTestHelper h) {
        boolean fixOn = fixOn(h, LeafBlower.ID);
        h.assertTrue(LeafBlower.clears(Blocks.OAK_LEAVES.defaultBlockState()) && !LeafBlower.clears(Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true))
                && LeafBlower.clears(Blocks.SNOW.defaultBlockState()) && LeafBlower.clears(Blocks.GRASS.defaultBlockState()) && LeafBlower.clears(Blocks.DANDELION.defaultBlockState())
                && !LeafBlower.clears(Blocks.STONE.defaultBlockState()) && !LeafBlower.clears(Blocks.WATER.defaultBlockState()) && !LeafBlower.clears(Blocks.AIR.defaultBlockState())
                && !LeafBlower.clears(Blocks.WHEAT.defaultBlockState()) && !LeafBlower.clears(Blocks.OAK_SAPLING.defaultBlockState()),
                "pure: grown leaves, snow layers, grass and flowers; not placed leaves, stone, water, crops or saplings");
        h.assertTrue(LeafBlower.radius(0) == 1 && LeafBlower.radius(7) == 7 && LeafBlower.radius(40) == 16, "pure: the radius stays within 1 and 16");
        ServerLevel level = h.getLevel();
        ServerPlayer p = Suits.holding(h, LEAF_BLOWER, Suits.BATTERY);
        Suits.charge(p, 900_000);
        BlockPos base = p.blockPosition();
        BlockPos leaves = base.offset(1, 0, 0), placed = base.offset(1, 1, 0), snow = base.offset(-1, 0, 0), grass = base.offset(0, 0, 1), flower = base.offset(0, 0, -1), stone = base.offset(1, 0, 1);
        BlockPos claimed = base.offset(-1, 0, -1);
        Runnable build = () -> {
            level.setBlock(leaves, Blocks.OAK_LEAVES.defaultBlockState(), 3);
            level.setBlock(placed, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), 3);
            for (BlockPos q : new BlockPos[]{snow, grass, flower, claimed}) {
                level.setBlock(q.below(), Blocks.DIRT.defaultBlockState(), 3);
            }
            level.setBlock(snow, Blocks.SNOW.defaultBlockState(), 3);
            level.setBlock(grass, Blocks.GRASS.defaultBlockState(), 3);
            level.setBlock(flower, Blocks.DANDELION.defaultBlockState(), 3);
            level.setBlock(claimed, Blocks.GRASS.defaultBlockState(), 3);
            level.setBlock(stone, Blocks.STONE.defaultBlockState(), 3);
        };
        boolean savedProtect = FixesConfig.PS_PROTECT_EXTRA_BLOCKS.get();
        int savedMax = FixesConfig.PS_LEAF_BLOWER_MAX_BLOCKS.get();
        java.util.concurrent.atomic.AtomicInteger asked = new java.util.concurrent.atomic.AtomicInteger();
        java.util.Set<BlockPos> claims = new java.util.HashSet<>(List.of(claimed));
        Consumer<BlockEvent.BreakEvent> claim = event -> {
            asked.incrementAndGet();
            if (claims.contains(event.getPos())) {
                event.setCanceled(true);
            }
        };
        MinecraftForge.EVENT_BUS.addListener(claim);
        try {
            FixesConfig.PS_PROTECT_EXTRA_BLOCKS.set(false); // F-54's switch: the blower asks whatever it says
            build.run();
            IPowerModule module = Suits.module(p, EquipmentSlot.MAINHAND, LEAF_BLOWER);
            int price = ((IRightClickModule) module).getEnergyUsage();
            double before = Suits.energy(p);
            InteractionResult result = ((IRightClickModule) module).use(p.getMainHandItem(), level, p, InteractionHand.MAIN_HAND).getResult();
            double drained = before - Suits.energy(p);
            if (fixOn) {
                h.assertTrue(LeafBlower.ready(100, null) && LeafBlower.ready(110, 100L) && !LeafBlower.ready(109, 100L), "pure: one use every ten ticks");
                h.assertTrue(result == InteractionResult.SUCCESS && level.getBlockState(leaves).isAir() && level.getBlockState(snow).isAir() && level.getBlockState(grass).isAir()
                        && level.getBlockState(flower).isAir(), "the grown leaves, the snow, the grass and the flower are cleared: " + result + ", " + level.getBlockState(leaves)
                        + ", " + level.getBlockState(snow) + ", " + level.getBlockState(grass) + ", " + level.getBlockState(flower));
                h.assertTrue(level.getBlockState(placed).is(Blocks.OAK_LEAVES) && level.getBlockState(stone).is(Blocks.STONE) && level.getBlockState(claimed).is(Blocks.GRASS),
                        "the placed leaves, the stone and the protected grass stay, with F-54's own switch off");
                h.assertTrue(price > 0 && drained == price, "one use costs the module's price once: " + drained + " of " + price);
                // at once again: too soon, nothing is looked at and nothing charged
                build.run();
                int askedBefore = asked.get();
                before = Suits.energy(p);
                result = ((IRightClickModule) Suits.module(p, EquipmentSlot.MAINHAND, LEAF_BLOWER)).use(p.getMainHandItem(), level, p, InteractionHand.MAIN_HAND).getResult();
                h.assertTrue(result == InteractionResult.PASS && level.getBlockState(leaves).is(Blocks.OAK_LEAVES) && Suits.energy(p) == before && asked.get() == askedBefore,
                        "a second use in the same half second passes, asks for nothing and costs nothing: " + result);
                // the cap counts what is tried: two blocks a use, the nearest, also when they are refused
                ServerPlayer second = Suits.holding(h, LEAF_BLOWER, Suits.BATTERY);
                Suits.charge(second, 900_000);
                FixesConfig.PS_LEAF_BLOWER_MAX_BLOCKS.set(2);
                claims.addAll(List.of(leaves, snow, grass, flower)); // the four nearest, all refused
                askedBefore = asked.get();
                before = Suits.energy(second);
                result = ((IRightClickModule) Suits.module(second, EquipmentSlot.MAINHAND, LEAF_BLOWER)).use(second.getMainHandItem(), level, second, InteractionHand.MAIN_HAND).getResult();
                h.assertTrue(asked.get() == askedBefore + 2 && before - Suits.energy(second) == price && result == InteractionResult.SUCCESS,
                        "in a claim two blocks are asked for, not all of them, and the use is paid for: asked " + (asked.get() - askedBefore) + ", paid " + (before - Suits.energy(second)));
                h.assertTrue(level.getBlockState(leaves).is(Blocks.OAK_LEAVES) && level.getBlockState(snow).is(Blocks.SNOW) && level.getBlockState(grass).is(Blocks.GRASS)
                        && level.getBlockState(flower).is(Blocks.DANDELION) && level.getBlockState(claimed).is(Blocks.GRASS), "and nothing in the claim goes");
                claims.clear();
                ServerPlayer third = Suits.holding(h, LEAF_BLOWER, Suits.BATTERY);
                Suits.charge(third, 900_000);
                ((IRightClickModule) Suits.module(third, EquipmentSlot.MAINHAND, LEAF_BLOWER)).use(third.getMainHandItem(), level, third, InteractionHand.MAIN_HAND);
                int nearGone = 0;
                for (BlockPos q : new BlockPos[]{leaves, snow, grass, flower}) {
                    nearGone += level.getBlockState(q).isAir() ? 1 : 0;
                }
                h.assertTrue(nearGone == 2 && level.getBlockState(claimed).is(Blocks.GRASS), "with the cap at two, two of the four nearest go and the farther one stays: " + nearGone);
                FixesConfig.PS_LEAF_BLOWER_MAX_BLOCKS.set(savedMax);
                // no energy
                build.run();
                ServerPlayer fourth = Suits.holding(h, LEAF_BLOWER, Suits.BATTERY);
                result = ((IRightClickModule) Suits.module(fourth, EquipmentSlot.MAINHAND, LEAF_BLOWER)).use(fourth.getMainHandItem(), level, fourth, InteractionHand.MAIN_HAND).getResult();
                h.assertTrue(result == InteractionResult.PASS && level.getBlockState(leaves).is(Blocks.OAK_LEAVES), "with an empty battery the click passes and nothing is cleared: " + result);
            } else {
                h.assertTrue(result == InteractionResult.SUCCESS && level.getBlockState(leaves).is(Blocks.OAK_LEAVES) && level.getBlockState(snow).is(Blocks.SNOW) && drained == 0,
                        "as shipped the click answers success, clears nothing and costs nothing: " + result + ", " + drained);
            }
        } finally {
            MinecraftForge.EVENT_BUS.unregister(claim);
            FixesConfig.PS_PROTECT_EXTRA_BLOCKS.set(savedProtect);
            FixesConfig.PS_LEAF_BLOWER_MAX_BLOCKS.set(savedMax);
            for (BlockPos q : new BlockPos[]{leaves, placed, snow, grass, flower, claimed, stone, snow.below(), grass.below(), flower.below(), claimed.below()}) {
                level.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
            }
            drops(level, base);
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- F-68

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void climb_assist_raises_the_step_height(GameTestHelper h) {
        ServerPlayer p = Suits.wearing(h, EquipmentSlot.LEGS, Suits.LEGGINGS, Suits.BATTERY, CLIMB_ASSIST);
        IModularItem leggings = Suits.modular(p, EquipmentSlot.LEGS);
        boolean saved = FixesConfig.PS_CLIMB_ASSIST_STEPS_UP.get();
        try {
            FixesConfig.PS_CLIMB_ASSIST_STEPS_UP.set(true);
            leggings.toggleModule(CLIMB_ASSIST, true);
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
            h.assertTrue(p.getAttributeValue(ForgeMod.STEP_HEIGHT_ADDITION.get()) == ClimbAssistStep.BONUS, "switched on: the step height is raised by half a block: "
                    + p.getAttributeValue(ForgeMod.STEP_HEIGHT_ADDITION.get()));
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
            h.assertTrue(p.getAttributeValue(ForgeMod.STEP_HEIGHT_ADDITION.get()) == ClimbAssistStep.BONUS, "a second tick adds nothing more");
            leggings.toggleModule(CLIMB_ASSIST, false);
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
            h.assertTrue(p.getAttributeValue(ForgeMod.STEP_HEIGHT_ADDITION.get()) == 0, "switched off: back to normal");
            leggings.toggleModule(CLIMB_ASSIST, true);
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
            p.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
            h.assertTrue(p.getAttributeValue(ForgeMod.STEP_HEIGHT_ADDITION.get()) == 0, "leggings taken off: back to normal");
            ServerPlayer q = Suits.wearing(h, EquipmentSlot.LEGS, Suits.LEGGINGS, Suits.BATTERY, CLIMB_ASSIST);
            Suits.modular(q, EquipmentSlot.LEGS).toggleModule(CLIMB_ASSIST, true);
            FixesConfig.PS_CLIMB_ASSIST_STEPS_UP.set(false);
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, q));
            h.assertTrue(q.getAttributeValue(ForgeMod.STEP_HEIGHT_ADDITION.get()) == 0, "with the switch off the module has no effect, as shipped");
        } finally {
            FixesConfig.PS_CLIMB_ASSIST_STEPS_UP.set(saved);
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- F-69

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void shears_give_shear_drops_for_their_price(GameTestHelper h) {
        boolean fixOn = fixOn(h, ShearsDrops.ID);
        h.assertTrue(ShearsDrops.pays(1000, 1000) && !ShearsDrops.pays(999, 1000), "pure: the price must be there");
        h.assertTrue(ShearsDrops.speed(0.2f, 0.2f, 15f) == 3f && ShearsDrops.speed(0.2f, 5f, 15f) == 5f && ShearsDrops.speed(0.2f, 0.2f, 1f) == 0.2f, "pure: at least shears' speed, never less than it was");
        ServerLevel level = h.getLevel();
        ServerPlayer p = Suits.holding(h, SHEARS, Suits.BATTERY);
        Suits.charge(p, 900_000);
        BlockPos pos = h.absolutePos(new BlockPos(4, 3, 4));
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        int price = ((lehjr.numina.common.capabilities.module.blockbreaking.IBlockBreakingModule) Suits.module(p, EquipmentSlot.MAINHAND, SHEARS)).getEnergyUsage();
        h.assertTrue(!p.getMainHandItem().canPerformAction(ToolActions.SHEARS_DIG), "outside a break the fist never answers as shears");
        ServerPlayer hand = MockPlayers.serverPlayer(h, GameType.SURVIVAL);
        hand.moveTo(p.position());
        level.setBlock(pos, leaves, 3);
        float bare = hand.getDigSpeed(leaves, pos);
        float withModule = p.getDigSpeed(leaves, pos);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        double before = Suits.energy(p);
        Map<String, Integer> web = breakBlock(p, level, pos, Blocks.COBWEB.defaultBlockState());
        double webCost = before - Suits.energy(p);
        before = Suits.energy(p);
        Map<String, Integer> leaf = breakBlock(p, level, pos, leaves);
        double leafCost = before - Suits.energy(p);
        before = Suits.energy(p);
        Map<String, Integer> grass = breakBlock(p, level, pos, Blocks.GRASS.defaultBlockState());
        double grassCost = before - Suits.energy(p);
        before = Suits.energy(p);
        Map<String, Integer> dirt = breakBlock(p, level, pos, Blocks.DIRT.defaultBlockState());
        double dirtCost = before - Suits.energy(p);
        if (fixOn) {
            h.assertTrue(price > 0 && Math.abs(withModule - bare * 15) < 1e-4, "leaves break at shears' speed, fifteen times the bare hand's: " + withModule + " against " + bare);
            h.assertTrue(dropped(web, Items.COBWEB) == 1 && dropped(leaf, Items.OAK_LEAVES) == 1 && dropped(grass, Items.GRASS) == 1, "shear drops: " + web + ", " + leaf + ", " + grass);
            h.assertTrue(webCost == price && leafCost == price && grassCost == price, "each such block costs the price once: " + webCost + ", " + leafCost + ", " + grassCost + " of " + price);
            h.assertTrue(dropped(dirt, Items.DIRT) == 1 && dirtCost == 0, "a block shears do nothing for costs nothing: " + dirt + ", " + dirtCost);
            // a paid break's note lasts until the next break by a fist starts
            breakBlock(p, level, pos, leaves);
            h.assertTrue(p.getMainHandItem().canPerformAction(ToolActions.SHEARS_DIG), "right after a paid break the note still stands");
            p.getMainHandItem().getItem().onBlockStartBreak(p.getMainHandItem(), pos, p);
            h.assertTrue(!p.getMainHandItem().canPerformAction(ToolActions.SHEARS_DIG), "and ends where the next break starts, before any extra block is dropped");
            // no energy (the Shears module, like the Pickaxe, has no on/off switch)
            drainAll(p);
            level.setBlock(pos, leaves, 3);
            float unpowered = p.getDigSpeed(leaves, pos);
            h.assertTrue(dropped(breakBlock(p, level, pos, leaves), Items.OAK_LEAVES) == 0 && Math.abs(unpowered - bare) < 1e-4, "without energy: no shear drops and no speed: " + unpowered);
        } else {
            // a hand-broken leaf or tuft of grass may drop a sapling, a stick or seeds by chance; what shears give is the block itself
            h.assertTrue(dropped(web, Items.STRING) == 1 && dropped(leaf, Items.OAK_LEAVES) == 0 && dropped(grass, Items.GRASS) == 0 && webCost == 0 && leafCost == 0 && grassCost == 0
                    && Math.abs(withModule - bare) < 1e-4,
                    "as shipped: string from the cobweb, no leaves from leaves, no grass from grass, nothing charged, leaves at hand speed: " + web + ", " + leaf + ", " + grass + ", " + withModule);
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- F-70

    private static double legSpeed(ServerPlayer p) {
        double sum = 0;
        for (AttributeModifier m : p.getItemBySlot(EquipmentSlot.LEGS).getAttributeModifiers(EquipmentSlot.LEGS).get(Attributes.MOVEMENT_SPEED)) {
            sum += m.getAmount();
        }
        return sum;
    }

    private static void step(ServerPlayer p, boolean sprinting, float distance) {
        p.setSprinting(sprinting);
        p.setOnGround(true);
        p.walkDistO = p.walkDist;
        p.walkDist += distance;
        tick(p);
    }

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void sprint_assist_takes_its_bonus_back(GameTestHelper h) {
        boolean fixOn = fixOn(h, SprintBonus.ID);
        h.assertTrue(SprintBonus.keeps(true, true, 0) && SprintBonus.keeps(true, false, SprintBonus.GRACE_TICKS) && !SprintBonus.keeps(true, false, SprintBonus.GRACE_TICKS + 1)
                && !SprintBonus.keeps(false, true, 0), "pure: kept in a tick that granted it and for the grace after");
        ServerPlayer p = Suits.wearing(h, EquipmentSlot.LEGS, Suits.LEGGINGS, Suits.BATTERY, Suits.SPRINT_ASSIST);
        Suits.charge(p, 900_000);
        IModularItem leggings = Suits.modular(p, EquipmentSlot.LEGS);
        leggings.toggleModule(Suits.SPRINT_ASSIST, true);
        leggings.setModuleTweakDouble(Suits.SPRINT_ASSIST, "sprintAssist", 1.0);
        leggings.setModuleTweakDouble(Suits.SPRINT_ASSIST, "walkingAssist", 1.0);
        for (int i = 0; i < 3; i++) {
            step(p, true, 0.17f);
        }
        double sprinting = legSpeed(p);
        h.assertTrue(sprinting > 0.1, "sprinting: the leggings carry the bonus: " + sprinting);
        for (int i = 0; i < SprintBonus.GRACE_TICKS; i++) {
            step(p, false, 0f);
        }
        h.assertTrue(legSpeed(p) == sprinting, "a few ticks without movement (a late packet) leave the bonus alone: " + legSpeed(p));
        for (int i = 0; i < 3; i++) {
            step(p, false, 0f);
        }
        double standing = legSpeed(p);
        if (fixOn) {
            h.assertTrue(standing == 0, "standing still: the bonus is gone: " + standing);
        } else {
            h.assertTrue(standing == sprinting, "as shipped the bonus stays while standing still: " + standing);
        }
        for (int i = 0; i < 3; i++) {
            step(p, false, 0.1f);
        }
        double walking = legSpeed(p);
        h.assertTrue(walking > 0.1, "walking: the walking bonus is there: " + walking);
        drainAll(p);
        for (int i = 0; i < SprintBonus.GRACE_TICKS + 3; i++) {
            step(p, true, 0.17f);
        }
        double empty = legSpeed(p);
        if (fixOn) {
            h.assertTrue(empty == 0, "sprinting on an empty battery: no bonus: " + empty);
        } else {
            h.assertTrue(empty == walking, "as shipped the last bonus stays on an empty battery: " + empty);
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- F-77

    /** One whole server tick of the player, as the server runs it, after the movement a packet would have brought. */
    private static void liveTick(ServerPlayer p, boolean sprinting, float distance) {
        p.setSprinting(sprinting);
        p.setOnGround(true);
        p.walkDist += distance;
        p.doTick();
    }

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void a_suits_speed_does_not_distort_the_field_of_view(GameTestHelper h) {
        boolean bonusTakenBack = fixOn(h, SprintBonus.ID);
        // pure: a wearer walking with the full bonus has a speed of 0.3: Minecraft's view modifier is 2.0, and the speed's part is 2.0
        h.assertTrue(Math.abs(SuitFov.speedFactor(0.3, 0.1f) - 2.0) < 1e-6, "pure: the speed's part is (speed / walking speed + 1) / 2: " + SuitFov.speedFactor(0.3, 0.1f));
        double factor = 2.0;
        h.assertTrue(SuitFov.speedRemoved(2.0f, 2.0f, 1.0f, 1.0, factor) == 1.0f, "pure: at FOV Effects 100 % the speed's part is divided out, as Numina does");
        h.assertTrue(SuitFov.speedRemoved(2.0f, 1.5f, 0.75f, 0.5, factor) == 1.0f && SuitFov.speedRemoved(2.0f, 1.0f, 0.5f, 0.0, factor) == 1.0f,
                "pure: at 50 % and at 0 % the view is 1 as well (Numina's own division gives 0.75 and 0.5)");
        float flying = (float) net.minecraft.util.Mth.lerp(0.5, 1.0, 2.2f);
        h.assertTrue(Math.abs(SuitFov.speedRemoved(2.2f, flying, flying / 2, 0.5, factor) - 1.05f) < 1e-5, "pure: what is not speed stays in (flying, 1.1: 1.05 at 50 %): "
                + SuitFov.speedRemoved(2.2f, flying, flying / 2, 0.5, factor));
        h.assertTrue(SuitFov.speedRemoved(2.0f, 2.0f, 1.0f, 0.0, factor) == 1.0f && SuitFov.speedRemoved(2.0f, 0.4f, 0.2f, 0.5, factor) == 0.2f,
                "pure: once another listener has changed the event (a bow starting from the original, Binoculars first), Numina's own value stands");
        h.assertTrue(SuitFov.speedRemoved(2.0f, 2.0f, 7.0f, 1.0, 0.0) == 7.0f && SuitFov.speedRemoved(2.0f, 2.0f, 7.0f, 1.0, Double.NaN) == 7.0f, "pure: no division by a speed part that is not a positive number");
        Object first = new Object(), second = new Object();
        SuitFov.ran(first);
        h.assertTrue(SuitFov.binocularsBase(first, 2.0f, 1.0f) == 1.0f && SuitFov.binocularsBase(second, 2.0f, 1.0f) == 2.0f,
                "pure: the Binoculars start from the corrected view once Numina's fix has run for that event, from the original before");
        h.assertTrue(com.mrgregles.bsp_mod_fixes.fix.proxy.ClientGate.gates("NuminaFovFixMixin") && com.mrgregles.bsp_mod_fixes.fix.proxy.ClientGate.gates("PowersuitsBinocularsFovMixin"),
                "both mixins are client-only and gated");
        h.assertTrue(Math.abs(SuitFov.sprintAdded(1.0f, 1.15f, 1.0) - 1.15f) < 1e-6 && Math.abs(SuitFov.sprintAdded(1.0f, 1.15f, 0.5) - 1.075f) < 1e-6 && SuitFov.sprintAdded(1.0f, 1.15f, 0.0) == 1.0f,
                "pure: the sprint bonus follows the FOV Effects setting");

        ServerPlayer p = Suits.wearing(h, EquipmentSlot.LEGS, Suits.LEGGINGS, Suits.BATTERY, Suits.SPRINT_ASSIST);
        Suits.charge(p, 900_000);
        IModularItem leggings = Suits.modular(p, EquipmentSlot.LEGS);
        leggings.toggleModule(Suits.SPRINT_ASSIST, true);
        leggings.setModuleTweakDouble(Suits.SPRINT_ASSIST, "sprintAssist", 1.0);
        leggings.setModuleTweakDouble(Suits.SPRINT_ASSIST, "walkingAssist", 1.0);
        net.minecraft.world.entity.ai.attributes.AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        float walk = p.getAbilities().getWalkingSpeed();
        for (int i = 0; i < 10; i++) {
            liveTick(p, true, 0.17f);
        }
        double sprinting = speed.getValue();
        h.assertTrue(sprinting > 0.34 && SuitFov.speedFactor(sprinting, walk) > 2.2, "sprinting, the player's own speed carries the bonus, and Minecraft's speed part of the view is over 2.2: "
                + sprinting + ", " + SuitFov.speedFactor(sprinting, walk));
        for (int i = 0; i < 10; i++) {
            liveTick(p, false, 0.1f);
        }
        h.assertTrue(speed.getValue() > 0.29, "walking, the speed carries the walking bonus: " + speed.getValue());
        for (int i = 0; i < 20; i++) {
            liveTick(p, false, 0f);
        }
        double standing = speed.getValue();
        if (bonusTakenBack) {
            h.assertTrue(Math.abs(standing - 0.1) < 1e-6, "standing still, the player's own speed is back to normal (F-70, through the real tick): " + standing);
        } else {
            h.assertTrue(standing > 0.29, "as shipped the bonus stays on the player while standing still: " + standing);
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- F-71

    private static int cube(ServerLevel level, BlockPos min, int n, BlockState state, boolean set) {
        int c = 0;
        for (int x = 0; x < n; x++) {
            for (int y = 0; y < n; y++) {
                for (int z = 0; z < n; z++) {
                    BlockPos q = min.offset(x, y, z);
                    if (set) {
                        level.setBlock(q, state, 3);
                    } else if (level.getBlockState(q).is(state.getBlock())) {
                        c++;
                    }
                }
            }
        }
        return c;
    }

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void the_selective_miner_stops_at_its_limit(GameTestHelper h) {
        boolean fixOn = fixOn(h, SelectiveLimit.ID);
        BlockPos o = new BlockPos(0, 0, 0);
        List<BlockPos> five = List.of(o.offset(2, 0, 0), o, o.offset(1, 0, 0), o.offset(0, 3, 0), o.offset(0, 0, 4));
        h.assertTrue(SelectiveLimit.nearest(five, 2, o).equals(List.of(o, o.offset(1, 0, 0))) && SelectiveLimit.nearest(five, 9, o) == five && SelectiveLimit.nearest(five, 0, o).equals(List.of(o)),
                "pure: the nearest first, the whole list when it fits, never fewer than one");
        ServerLevel level = h.getLevel();
        BlockPos min = h.absolutePos(new BlockPos(2, 2, 14));
        BlockPos centre = min.offset(3, 3, 3);
        try {
            double[] sliders = {0.0, 0.2, 1.0};
            int[] limits = {1, 12, 60};
            for (int run = 0; run < sliders.length; run++) {
                double slider = sliders[run];
                ServerPlayer p = Suits.holding(h, SELECTIVE_MINER, PICKAXE, Suits.BATTERY);
                Suits.charge(p, 900_000);
                IModularItem fist = Suits.modular(p, EquipmentSlot.MAINHAND);
                fist.setModuleTweakDouble(SELECTIVE_MINER, "selMinerLimit", slider);
                cube(level, min, 7, Blocks.DIORITE.defaultBlockState(), true);
                ItemStack moduleStack = fist.getStackInSlot(fist.findInstalledModule(SELECTIVE_MINER));
                TagUtils.setModuleResourceLocation(moduleStack, "block", ForgeRegistries.BLOCKS.getKey(Blocks.DIORITE)); // as the server's block-name packet handler does
                IPowerModule module = moduleStack.getCapability(NuminaCapabilities.POWER_MODULE).orElseThrow(() -> new AssertionError("the Selective Miner has no module capability"));
                int limit = (int) module.applyPropertyModifiers("selMinerLimit");
                h.assertTrue(limit == limits[run], "slider " + slider + " is the limit " + limits[run] + ": " + limit);
                double before = Suits.energy(p);
                ((IMiningEnhancementModule) module).onBlockStartBreak(p.getMainHandItem(), centre, p);
                int removed = 343 - cube(level, min, 7, Blocks.DIORITE.defaultBlockState(), false);
                double drained = before - Suits.energy(p);
                drops(level, centre);
                if (fixOn) {
                    h.assertTrue(removed == limit && level.getBlockState(centre).isAir(), "limit " + limit + ": that many blocks go, the mined one among them: " + removed);
                    h.assertTrue(drained > 0 && drained == removed * (drained / removed) && Math.abs(drained / removed - 1000) < 1e-6, "and the charge is for those blocks: " + drained);
                } else {
                    h.assertTrue(removed == 125 && drained == 125_000, "as shipped 125 blocks go at limit " + limit + ": " + removed + " for " + drained);
                }
            }
        } finally {
            cube(level, min, 7, Blocks.AIR.defaultBlockState(), true);
            drops(level, centre);
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- F-72

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void the_blink_drive_lands_in_front_of_the_wall(GameTestHelper h) {
        boolean fixOn = fixOn(h, BlinkLanding.ID);
        Vec3 hit = new Vec3(10.5, 65.62, 20.0);
        Vec3 offCentre = new Vec3(10.8, 65.62, 20.0);
        h.assertTrue(BlinkLanding.candidates(hit, Direction.SOUTH, 1.62).get(0).equals(new Vec3(10.5, 65.62 - 1.62, 20.5)) && BlinkLanding.candidates(hit, Direction.WEST, 1.62).get(2).equals(new Vec3(10.0, 65.0, 20.0))
                && BlinkLanding.candidates(hit, Direction.UP, 1.62).get(0).equals(hit) && BlinkLanding.candidates(hit, Direction.DOWN, 1.62).get(0).equals(new Vec3(10.5, hit.y - 2.0, 20.0)),
                "pure: half a block out along the face's own direction; on top, the point; underneath, two below");
        h.assertTrue(BlinkLanding.candidates(offCentre, Direction.SOUTH, 1.62).get(1).equals(new Vec3(10.5, 65.62 - 1.62, 20.5)) && BlinkLanding.candidates(offCentre, Direction.WEST, 1.62).get(1).equals(new Vec3(10.3, 65.62 - 1.62, 20.5))
                && BlinkLanding.candidates(offCentre, Direction.UP, 1.62).get(1).equals(new Vec3(10.5, 65.62, 20.5)), "pure: each height also at the middle of its block along the face");
        ServerLevel level = h.getLevel();
        ServerPlayer p = Suits.holding(h, BLINK_DRIVE, Suits.BATTERY);
        Suits.charge(p, 900_000);
        p.moveTo(p.position().add(0.5, 0, 0.5));
        Vec3 start = p.position();
        BlockPos feet = p.blockPosition();
        List<BlockPos> wall = new java.util.ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy <= 3; dy++) {
                wall.add(feet.offset(dx, dy, -4));
            }
        }
        BlockPos sill = feet.offset(0, 0, -3), lintel = feet.offset(0, 2, -3);
        try {
            for (BlockPos q : wall) {
                level.setBlock(q, Blocks.STONE.defaultBlockState(), 3);
            }
            p.setYRot(180f);
            p.setXRot(0f);
            p.setYHeadRot(180f);
            double face = feet.getZ() - 3; // the wall's south face
            double before = Suits.energy(p);
            InteractionResult result = ((IRightClickModule) Suits.module(p, EquipmentSlot.MAINHAND, BLINK_DRIVE)).use(p.getMainHandItem(), level, p, InteractionHand.MAIN_HAND).getResult();
            double drained = before - Suits.energy(p);
            h.assertTrue(result == InteractionResult.SUCCESS && drained > 0, "the jump is made and charged: " + result + ", " + drained);
            if (fixOn) {
                h.assertTrue(Math.abs(p.getZ() - (face + 0.5)) < 1e-6 && Math.abs(p.getX() - start.x) < 1e-6 && Math.abs(p.getY() - start.y) < 1e-3 && level.noCollision(p),
                        "the player stands half a block in front of the wall, not sideways, at the height they stood, free of it: " + p.position());
                // a slot in front of the wall too low to stand in: refused, no charge
                p.moveTo(start);
                level.setBlock(sill, Blocks.STONE.defaultBlockState(), 3);
                level.setBlock(lintel, Blocks.STONE.defaultBlockState(), 3);
                long refused = BlinkLanding.refused();
                before = Suits.energy(p);
                result = ((IRightClickModule) Suits.module(p, EquipmentSlot.MAINHAND, BLINK_DRIVE)).use(p.getMainHandItem(), level, p, InteractionHand.MAIN_HAND).getResult();
                h.assertTrue(result == InteractionResult.PASS && p.position().equals(start) && Suits.energy(p) == before && BlinkLanding.refused() == refused + 1,
                        "where the player would not fit the click passes, moves nobody and costs nothing: " + result + ", " + p.position());
                // a corridor one block wide, aimed at off its middle: the landing is the middle of the corridor
                level.setBlock(sill, Blocks.AIR.defaultBlockState(), 3);
                level.setBlock(lintel, Blocks.AIR.defaultBlockState(), 3);
                for (int dy = 0; dy <= 2; dy++) {
                    level.setBlock(feet.offset(-1, dy, -3), Blocks.STONE.defaultBlockState(), 3);
                    level.setBlock(feet.offset(1, dy, -3), Blocks.STONE.defaultBlockState(), 3);
                }
                p.moveTo(start.add(0.3, 0, 0));
                p.setYRot(180f);
                p.setXRot(0f);
                result = ((IRightClickModule) Suits.module(p, EquipmentSlot.MAINHAND, BLINK_DRIVE)).use(p.getMainHandItem(), level, p, InteractionHand.MAIN_HAND).getResult();
                h.assertTrue(result == InteractionResult.SUCCESS && Math.abs(p.getX() - start.x) < 1e-6 && Math.abs(p.getZ() - (face + 0.5)) < 1e-6 && level.noCollision(p),
                        "aimed 0.3 off the middle of a one-wide corridor the player lands in its middle: " + result + ", " + p.position());
            } else {
                h.assertTrue(Math.abs(p.getZ() - face) < 1e-6 && Math.abs(p.getX() - (start.x + 0.5)) < 1e-6 && !level.noCollision(p),
                        "as shipped the player is on the wall's face, half a block sideways, inside the wall: " + p.position());
            }
        } finally {
            for (BlockPos q : wall) {
                level.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
            }
            level.setBlock(sill, Blocks.AIR.defaultBlockState(), 3);
            level.setBlock(lintel, Blocks.AIR.defaultBlockState(), 3);
            for (int dy = 0; dy <= 2; dy++) {
                level.setBlock(feet.offset(-1, dy, -3), Blocks.AIR.defaultBlockState(), 3);
                level.setBlock(feet.offset(1, dy, -3), Blocks.AIR.defaultBlockState(), 3);
            }
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- F-73

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void the_rift_refuses_without_a_safe_spot(GameTestHelper h) {
        boolean fixOn = fixOn(h, RiftSafeSpot.ID);
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        h.assertTrue(end != null, "the test server has the End");
        DimensionalRiftModule rift = (DimensionalRiftModule) ForgeRegistries.ITEMS.getValue(RIFT);
        ServerPlayer p = MockPlayers.serverPlayer(h, GameType.SURVIVAL);
        p.moveTo(h.absoluteVec(new Vec3(12, 2, 12)));
        // the void ring of the End: no column within 16 blocks has a floor
        BlockPos nowhere = new BlockPos(520, 70, 520);
        long refused = RiftSafeSpot.refused();
        Optional<BlockPos> spot = rift.findSafeLocation(nowhere, Direction.Axis.X, end, p);
        if (fixOn) {
            h.assertTrue(spot.isEmpty() && RiftSafeSpot.refused() == refused + 1, "over the void the search answers \"no location\": " + spot);
        } else {
            h.assertTrue(spot.isPresent() && end.getBlockState(spot.get().below()).isAir(), "as shipped it answers a position with nothing under it: " + spot);
        }
        // where there is ground the search still answers a spot
        Optional<BlockPos> ground = rift.findSafeLocation(p.blockPosition(), Direction.Axis.X, h.getLevel(), p);
        h.assertTrue(ground.isPresent() && !h.getLevel().getBlockState(ground.get().below()).isAir(), "over ground it finds a spot with a floor: " + ground);
        h.succeed();
    }

    // ---------------------------------------------------------------- F-74

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void the_parachute_yields_to_the_glider(GameTestHelper h) {
        boolean fixOn = fixOn(h, ParachuteGlider.ID);
        h.assertTrue(ParachuteGlider.yields(true, true, true) && !ParachuteGlider.yields(true, true, false) && !ParachuteGlider.yields(true, false, true) && !ParachuteGlider.yields(false, true, true),
                "pure: only with a Glider switched on and forward held");
        ServerPlayer p = Suits.wearing(h, EquipmentSlot.CHEST, Suits.CHESTPLATE, Suits.BATTERY, PARACHUTE, Suits.GLIDER);
        IModularItem chest = Suits.modular(p, EquipmentSlot.CHEST);
        chest.toggleModule(PARACHUTE, true);
        chest.toggleModule(Suits.GLIDER, true);
        h.assertTrue(ParachuteGlider.gliderOnline(p.getItemBySlot(EquipmentSlot.CHEST)), "the Glider is switched on");
        Vec3 falling = new Vec3(0.3, -1.0, 0.0);
        p.setShiftKeyDown(true);
        p.setPose(Pose.CROUCHING);
        // forward not held: the parachute brakes
        p.getCapability(NuminaCapabilities.PLAYER_KEYSTATES).ifPresent(keys -> keys.setForwardKeyState(false));
        p.setDeltaMovement(falling);
        ((IPlayerTickModule) Suits.module(p, EquipmentSlot.CHEST, PARACHUTE)).onPlayerTickActive(p, p.getItemBySlot(EquipmentSlot.CHEST));
        h.assertTrue(p.getDeltaMovement().length() < 0.11, "sneaking in a fall the Parachute brakes to a tenth of a block a tick: " + p.getDeltaMovement());
        // forward held: left to the Glider
        p.getCapability(NuminaCapabilities.PLAYER_KEYSTATES).ifPresent(keys -> keys.setForwardKeyState(true));
        p.setDeltaMovement(falling);
        ((IPlayerTickModule) Suits.module(p, EquipmentSlot.CHEST, PARACHUTE)).onPlayerTickActive(p, p.getItemBySlot(EquipmentSlot.CHEST));
        if (fixOn) {
            h.assertTrue(p.getDeltaMovement().equals(falling), "with forward held the Parachute leaves the fall to the Glider: " + p.getDeltaMovement());
            chest.toggleModule(Suits.GLIDER, false);
            p.setDeltaMovement(falling);
            ((IPlayerTickModule) Suits.module(p, EquipmentSlot.CHEST, PARACHUTE)).onPlayerTickActive(p, p.getItemBySlot(EquipmentSlot.CHEST));
            h.assertTrue(p.getDeltaMovement().length() < 0.11, "with the Glider switched off it brakes again, forward held or not: " + p.getDeltaMovement());
        } else {
            h.assertTrue(p.getDeltaMovement().length() < 0.11, "as shipped the Parachute brakes with forward held too: " + p.getDeltaMovement());
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- F-75

    /** Heats the suit to its full 20 and answers how much one tick of the module's player takes off. */
    private static double cooledInOneTick(ServerPlayer p) {
        HeatUtils.coolPlayer(p, 100_000);
        HeatUtils.heatPlayer(p, 20);
        double before = HeatUtils.getPlayerHeat(p);
        tick(p);
        return before - HeatUtils.getPlayerHeat(p);
    }

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void the_cooling_system_cools_what_it_is_paid_for(GameTestHelper h) {
        boolean fixOn = fixOn(h, CoolingPower.ID);
        h.assertTrue(CoolingPower.affordable(1.0, 0, 40) == 0 && CoolingPower.affordable(1.0, 20, 40) == 0.5 && CoolingPower.affordable(1.0, 4000, 40) == 1.0 && CoolingPower.affordable(1.0, 0, 0) == 1.0,
                "pure: what the energy pays for, all of it when it is free");
        h.assertTrue(CoolingPower.keyFor(CoolingPower.ASKED_KEY).equals(CoolingPower.SPEC_KEY) && CoolingPower.keyFor("energyCon_energyCon_multiplier").equals("energyCon_energyCon_multiplier"),
                "pure: only the Cooling System's key is renamed");
        ServerPlayer p = Suits.wearing(h, EquipmentSlot.CHEST, Suits.CHESTPLATE, Suits.BATTERY, COOLING_SYSTEM);
        IModularItem chest = Suits.modular(p, EquipmentSlot.CHEST);
        chest.setModuleTweakDouble(COOLING_SYSTEM, "energyCon", 1.0);
        net.minecraftforge.common.ForgeConfigSpec.ConfigValue<Double> multiplier = lehjr.powersuits.common.config.MPSSettings.SERVER_SPEC.getValues()
                .get(List.of("Modules", "Environment", "cooling_system", CoolingPower.SPEC_KEY));
        h.assertTrue(multiplier != null, "Powersuits' spec has the misspelt key");
        double stock = multiplier.get();
        try {
            multiplier.set(2.0);
            double bonus = Suits.module(p, EquipmentSlot.CHEST, COOLING_SYSTEM).applyPropertyModifiers("coolingBonus");
            h.assertTrue(bonus == (fixOn ? 2.0 : 1.0), "the config's multiplier set to 2 " + (fixOn ? "doubles the bonus" : "changes nothing, as shipped") + ": " + bonus);
        } finally {
            multiplier.set(stock);
        }
        h.assertTrue(Suits.module(p, EquipmentSlot.CHEST, COOLING_SYSTEM).applyPropertyModifiers("coolingBonus") == 1.0, "the module's bonus at a full slider and the stock multiplier is 1");
        chest.toggleModule(COOLING_SYSTEM, false);
        double off = cooledInOneTick(p);
        chest.toggleModule(COOLING_SYSTEM, true);
        h.assertTrue(Suits.energy(p) == 0, "the battery is empty");
        double empty = cooledInOneTick(p);
        Suits.charge(p, 900_000);
        double energy = Suits.energy(p);
        double charged = cooledInOneTick(p);
        double paid = energy - Suits.energy(p);
        h.assertTrue(off > 0 && Math.abs(charged - off - 1.0) < 1e-6 && paid == 40, "charged, the module cools one unit more a tick than the suit alone, for 40 FE: " + off + ", " + charged + ", " + paid);
        if (fixOn) {
            h.assertTrue(Math.abs(empty - off) < 1e-6, "on an empty battery it adds nothing: " + empty + " against " + off);
        } else {
            h.assertTrue(Math.abs(empty - charged) < 1e-6, "as shipped it cools as much on an empty battery: " + empty + " against " + charged);
        }
        h.succeed();
    }

    // ---------------------------------------------------------------- F-76

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void a_fist_without_power_harvests_as_a_bare_hand(GameTestHelper h) {
        h.assertTrue(PoweredHarvest.works(true, true, 500, 500) && !PoweredHarvest.works(false, true, 500, 500) && !PoweredHarvest.works(true, false, 500, 500) && !PoweredHarvest.works(true, true, 499, 500),
                "pure: a module works when switched on, fitting and paid for");
        h.assertTrue(PoweredHarvest.decide(true, true, true, true, true) && !PoweredHarvest.decide(true, true, true, true, false) && PoweredHarvest.decide(true, false, true, true, false)
                && PoweredHarvest.decide(true, true, false, true, false) && PoweredHarvest.decide(true, true, true, false, false) && !PoweredHarvest.decide(false, true, true, true, true),
                "pure: only a fist's answer for a block that needs a tool is changed, and a \"no\" is never turned into a \"yes\"");
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(18, 3, 4));
        BlockState stone = Blocks.STONE.defaultBlockState(), ore = Blocks.DIAMOND_ORE.defaultBlockState(), obsidian = Blocks.OBSIDIAN.defaultBlockState(), dirt = Blocks.DIRT.defaultBlockState();
        ServerPlayer p = Suits.holding(h, PICKAXE, DIAMOND_UPGRADE, Suits.BATTERY);
        IModularItem fist = Suits.modular(p, EquipmentSlot.MAINHAND);
        boolean saved = FixesConfig.PS_HARVEST_NEEDS_POWERED_MODULE.get();
        try {
            h.assertTrue(Suits.energy(p) == 0, "the battery is empty");
            FixesConfig.PS_HARVEST_NEEDS_POWERED_MODULE.set(false);
            h.assertTrue(dropped(breakBlock(p, level, pos, ore), Items.DIAMOND) == 1, "as shipped an empty fist drops the diamond");
            FixesConfig.PS_HARVEST_NEEDS_POWERED_MODULE.set(true);
            long refused = PoweredHarvest.refused();
            h.assertTrue(breakBlock(p, level, pos, ore).isEmpty() && breakBlock(p, level, pos, stone).isEmpty() && !p.hasCorrectToolForDrops(obsidian),
                    "with the fix an empty fist drops nothing from ore or stone and is not the tool for obsidian");
            h.assertTrue(PoweredHarvest.refused() > refused, "the listener answered \"no\"");
            h.assertTrue(dropped(breakBlock(p, level, pos, dirt), Items.DIRT) == 1, "a block that needs no tool still drops");
            Suits.charge(p, 900_000);
            h.assertTrue(dropped(breakBlock(p, level, pos, ore), Items.DIAMOND) == 1 && dropped(breakBlock(p, level, pos, obsidian), Items.OBSIDIAN) == 1, "charged: ore and obsidian drop");
            fist.toggleModule(DIAMOND_UPGRADE, false);
            h.assertTrue(breakBlock(p, level, pos, obsidian).isEmpty() && dropped(breakBlock(p, level, pos, stone), Items.COBBLESTONE) == 1,
                    "the upgrade switched off: no obsidian, stone still drops for the Pickaxe");
            ServerPlayer pick = MockPlayers.serverPlayer(h, GameType.SURVIVAL);
            pick.moveTo(p.position());
            pick.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_PICKAXE));
            h.assertTrue(dropped(breakBlock(pick, level, pos, stone), Items.COBBLESTONE) == 1, "another tool is left alone");
        } finally {
            FixesConfig.PS_HARVEST_NEEDS_POWERED_MODULE.set(saved);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            drops(level, pos);
        }
        h.succeed();
    }
}
