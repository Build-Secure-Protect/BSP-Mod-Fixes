package com.mrgregles.bsp_mod_fixes.gametest;

import com.mrgregles.bsp_mod_fixes.BSPModFixes;
import com.mrgregles.bsp_mod_fixes.FixesConfig;
import com.mrgregles.bsp_mod_fixes.MixinFixPlugin;
import com.mrgregles.bsp_mod_fixes.fix.Fixes;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.EnchantmentCharge;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.EnchantmentKeeper;
import lehjr.numina.common.capabilities.NuminaCapabilities;
import lehjr.numina.common.capabilities.inventory.modularitem.IModularItem;
import lehjr.numina.common.capabilities.module.enchantment.IEnchantmentModule;
import lehjr.numina.common.capabilities.module.miningenhancement.IMiningEnhancementModule;
import lehjr.numina.common.capabilities.module.powermodule.IPowerModule;
import lehjr.numina.common.energy.ElectricItemUtils;
import lehjr.numina.common.tags.TagUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;
import java.util.TreeMap;

/**
 * F-79 on the dev GameTest server: real Power Fists in mock players' hands, real Fortune, Silk Touch and Aqua Affinity
 * modules, blocks broken through the server's own break ({@code ServerPlayerGameMode.destroyBlock}) and through the
 * Selective Miner's own harvest. With the fix's two mixins switched off ({@code -PskipFixes}) the same steps show Numina's
 * drain every tick and nothing charged for a block.
 */
@GameTestHolder(BSPModFixes.MODID)
@PrefixGameTestTemplate(false)
public class EnchantmentChargeGameTests {
    private static final ResourceLocation PICKAXE = ResourceLocation.fromNamespaceAndPath("powersuits", "pickaxe");
    private static final ResourceLocation SELECTIVE_MINER = ResourceLocation.fromNamespaceAndPath("powersuits", "selective_miner");
    /** The Selective Miner's own price per block in the dev world's config (the F-71 test's figure). */
    private static final int SELECTIVE_PER_BLOCK = 1000;

    private static boolean fixOn(GameTestHelper h, String id) {
        boolean on = !Fixes.skipped().containsKey(id);
        h.assertTrue(on || Fixes.skipped().get(id).equals(MixinFixPlugin.SKIP_REASON), id + " is applied or switched off for this run: " + Fixes.skipped());
        return on;
    }

    private static void tick(ServerPlayer p) {
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, p));
    }

    private static Map<String, Integer> drops(ServerLevel level, BlockPos around) {
        Map<String, Integer> found = new TreeMap<>();
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(around).inflate(6))) {
            found.merge(ForgeRegistries.ITEMS.getKey(e.getItem().getItem()).toString(), e.getItem().getCount(), Integer::sum);
            e.discard();
        }
        return found;
    }

    private static int dropped(Map<String, Integer> drops, Item item) {
        return drops.getOrDefault(ForgeRegistries.ITEMS.getKey(item).toString(), 0);
    }

    /** Sets a stone block, has the player break it the way a finished dig does, and answers what dropped. */
    private static Map<String, Integer> breakStone(GameTestHelper h, ServerPlayer p, BlockPos pos) {
        return breakBlock(h, p, pos, Blocks.STONE.defaultBlockState());
    }

    private static Map<String, Integer> breakBlock(GameTestHelper h, ServerPlayer p, BlockPos pos, BlockState state) {
        ServerLevel level = h.getLevel();
        level.setBlock(pos, state, 3);
        p.gameMode.destroyBlock(pos);
        h.assertTrue(level.getBlockState(pos).isAir(), "the block is broken");
        return drops(level, pos);
    }

    private static void energy(ServerPlayer p, int amount) {
        ElectricItemUtils.drainPlayerEnergy(p, ElectricItemUtils.getPlayerEnergy(p));
        Suits.charge(p, amount);
    }

    private static int level(ServerPlayer p, Enchantment enchantment) {
        return EnchantmentHelper.getTagEnchantmentLevel(enchantment, p.getMainHandItem());
    }

    private static int price(ServerPlayer p, ResourceLocation module) {
        return ((IEnchantmentModule) Suits.module(p, EquipmentSlot.MAINHAND, module)).getEnergyUsage();
    }

    /** A fist with the module switched on and its enchantment on it, the suit charged. */
    private static ServerPlayer with(GameTestHelper h, ResourceLocation enchantmentModule, ResourceLocation... others) {
        ResourceLocation[] modules = new ResourceLocation[others.length + 1];
        modules[0] = enchantmentModule;
        System.arraycopy(others, 0, modules, 1, others.length);
        ServerPlayer p = Suits.holding(h, modules);
        if (enchantmentModule.equals(Suits.FORTUNE)) {
            Suits.modular(p, EquipmentSlot.MAINHAND).setModuleTweakDouble(Suits.FORTUNE, "enchLevel", 1.0);
        }
        Suits.modular(p, EquipmentSlot.MAINHAND).toggleModule(enchantmentModule, true);
        Suits.charge(p, 900_000);
        tick(p);
        return p;
    }

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void an_enchantment_module_is_paid_for_per_block_not_per_tick(GameTestHelper h) {
        h.assertTrue(EnchantmentCharge.pays(2500, 2500) && !EnchantmentCharge.pays(2499, 2500) && EnchantmentCharge.pays(0, 0), "pure: the suit has the whole price");
        h.assertTrue(EnchantmentCharge.inUse(false, false) && EnchantmentCharge.inUse(true, true) && !EnchantmentCharge.inUse(true, false),
                "pure: Aqua Affinity is in use only with the eyes under water");
        h.assertTrue(EnchantmentCharge.allowedLevel(3, 3) == 3 && EnchantmentCharge.allowedLevel(3, 1) == 1 && EnchantmentCharge.allowedLevel(1, 3) == 1
                && EnchantmentCharge.allowedLevel(3, 0) == 0 && EnchantmentCharge.allowedLevel(2, -1) == 0, "pure: the tool carries no more than the module's present level");
        h.assertTrue(EnchantmentCharge.wired(null) && EnchantmentCharge.wired("NuminaTickPhaseMixin") && !EnchantmentCharge.wired(EnchantmentCharge.DRAIN_MIXIN)
                && !EnchantmentCharge.wired("X, " + EnchantmentCharge.CHARGE_MIXIN), "pure: either half switched off switches the rule off");
        boolean fixOn = fixOn(h, EnchantmentCharge.ID);
        h.assertTrue(fixOn == EnchantmentCharge.wired(System.getProperty(MixinFixPlugin.SKIP_PROPERTY)), "the two halves are on or off together in this run");
        ServerLevel level = h.getLevel();
        boolean saved = FixesConfig.PS_ENCHANTMENT_CHARGED_PER_BLOCK.get();
        BlockPos water = null;
        try {
            FixesConfig.PS_ENCHANTMENT_CHARGED_PER_BLOCK.set(true);

            // ---- Silk Touch: the price of a block without it, then holding the fist, then one block
            ServerPlayer p = Suits.holding(h, Suits.SILK_TOUCH, PICKAXE, Suits.BATTERY);
            Suits.modular(p, EquipmentSlot.MAINHAND).toggleModule(Suits.SILK_TOUCH, false);
            Suits.charge(p, 900_000);
            tick(p);
            BlockPos pos = p.blockPosition().offset(2, 0, 0);
            double before = Suits.energy(p);
            Map<String, Integer> plain = breakStone(h, p, pos);
            int base = (int) (before - Suits.energy(p));
            h.assertTrue(dropped(plain, Items.COBBLESTONE) == 1 && base > 0, "with the module off stone drops cobblestone and the Pickaxe is paid: " + plain + " for " + base);

            Suits.modular(p, EquipmentSlot.MAINHAND).toggleModule(Suits.SILK_TOUCH, true);
            tick(p);
            int silk = price(p, Suits.SILK_TOUCH);
            h.assertTrue(silk > 0 && level(p, Enchantments.SILK_TOUCH) == 1, "switched on and powered the fist carries Silk Touch, price " + silk);
            before = Suits.energy(p);
            long spared = EnchantmentCharge.spared();
            for (int i = 0; i < 20; i++) {
                tick(p);
            }
            double held = before - Suits.energy(p);
            if (fixOn) {
                h.assertTrue(held == 0 && EnchantmentCharge.spared() == spared + 20 && level(p, Enchantments.SILK_TOUCH) == 1,
                        "twenty ticks with the fist in the hand cost nothing and the enchantment stays: " + held);
            } else {
                h.assertTrue(held == 20.0 * silk, "as shipped twenty ticks in the hand cost twenty times the price: " + held);
            }

            before = Suits.energy(p);
            long charged = EnchantmentCharge.charged();
            Map<String, Integer> silked = breakStone(h, p, pos);
            double spent = before - Suits.energy(p);
            h.assertTrue(dropped(silked, Items.STONE) == 1 && dropped(silked, Items.COBBLESTONE) == 0, "with Silk Touch stone drops stone: " + silked);
            if (fixOn) {
                h.assertTrue(spent == base + silk && EnchantmentCharge.charged() == charged + 1, "one block costs the Pickaxe's price and Silk Touch's once: " + spent);
            } else {
                h.assertTrue(spent == base, "as shipped a block costs the Pickaxe's price only: " + spent);
            }

            // ---- not the price for the block: the Pickaxe is paid, Silk Touch cannot be, the block drops without it
            energy(p, base + silk - 1);
            long unpaid = EnchantmentCharge.unpaid();
            Map<String, Integer> short_ = breakStone(h, p, pos);
            if (fixOn) {
                h.assertTrue(dropped(short_, Items.COBBLESTONE) == 1 && dropped(short_, Items.STONE) == 0 && EnchantmentCharge.unpaid() == unpaid + 1
                        && Suits.energy(p) == silk - 1, "without the price the block drops as without the module and only the Pickaxe is paid: " + short_ + ", left " + Suits.energy(p));
            } else {
                h.assertTrue(dropped(short_, Items.STONE) == 1, "as shipped the enchantment on the fist is all it takes: " + short_);
            }

            // ---- Fortune, at its price for its level
            ServerPlayer f = with(h, Suits.FORTUNE, PICKAXE, Suits.BATTERY);
            int fortune = price(f, Suits.FORTUNE);
            h.assertTrue(level(f, Enchantments.BLOCK_FORTUNE) == 3 && fortune > silk, "Fortune III is on the fist, price " + fortune);
            BlockPos fpos = f.blockPosition().offset(2, 0, 0);
            before = Suits.energy(f);
            breakStone(h, f, fpos);
            spent = before - Suits.energy(f);
            h.assertTrue(spent == (fixOn ? base + fortune : base), "one block with Fortune III costs " + (fixOn ? "the Pickaxe's price and Fortune's once" : "the Pickaxe's price only, as shipped") + ": " + spent);

            // ---- Fortune turned down since the tick that put level III on the fist: the price asked is the present level's
            Suits.modular(f, EquipmentSlot.MAINHAND).setModuleTweakDouble(Suits.FORTUNE, "enchLevel", 0.34);
            int lower = price(f, Suits.FORTUNE);
            h.assertTrue(level(f, Enchantments.BLOCK_FORTUNE) == 3 && lower < fortune && lower > 0, "the fist still carries level III while the module is at a lower level, price " + lower);
            long lapsed = EnchantmentCharge.lapsed();
            before = Suits.energy(f);
            breakStone(h, f, fpos);
            spent = before - Suits.energy(f);
            if (fixOn) {
                h.assertTrue(spent == base + lower && EnchantmentCharge.lapsed() == lapsed + 1, "the block is made at the module's present level and costs that level's price: " + spent);
            } else {
                h.assertTrue(spent == base, "as shipped a block costs the Pickaxe's price only: " + spent);
            }

            // ---- the Selective Miner's blocks, each of them
            ServerPlayer m = Suits.holding(h, SELECTIVE_MINER, Suits.SILK_TOUCH, PICKAXE, Suits.BATTERY);
            Suits.modular(m, EquipmentSlot.MAINHAND).setModuleTweakDouble(SELECTIVE_MINER, "selMinerLimit", 0.2);
            Suits.modular(m, EquipmentSlot.MAINHAND).toggleModule(Suits.SILK_TOUCH, true);
            Suits.charge(m, 900_000);
            tick(m);
            h.assertTrue(level(m, Enchantments.SILK_TOUCH) == 1, "the miner's fist carries Silk Touch");
            BlockPos min = h.absolutePos(new BlockPos(2, 2, 14));
            BlockPos centre = min.offset(3, 3, 3);
            try {
                cube(level, min, true);
                IModularItem fist = Suits.modular(m, EquipmentSlot.MAINHAND);
                ItemStack moduleStack = fist.getStackInSlot(fist.findInstalledModule(SELECTIVE_MINER));
                TagUtils.setModuleResourceLocation(moduleStack, "block", ForgeRegistries.BLOCKS.getKey(Blocks.STONE)); // as the server's block-name packet handler does
                IPowerModule module = moduleStack.getCapability(NuminaCapabilities.POWER_MODULE).orElseThrow(() -> new AssertionError("the Selective Miner has no module capability"));
                before = Suits.energy(m);
                ((IMiningEnhancementModule) module).onBlockStartBreak(m.getMainHandItem(), centre, m);
                int removed = 343 - cube(level, min, false);
                double drained = before - Suits.energy(m);
                Map<String, Integer> mined = drops(level, centre);
                h.assertTrue(removed > 1 && dropped(mined, Items.STONE) == removed && dropped(mined, Items.COBBLESTONE) == 0, "the miner takes " + removed + " blocks and each drops stone: " + mined);
                h.assertTrue(drained == removed * (double) (SELECTIVE_PER_BLOCK + (fixOn ? silk : 0)),
                        removed + " blocks cost the miner's price each" + (fixOn ? " and Silk Touch's each" : ", as shipped") + ": " + drained);
            } finally {
                for (BlockPos q : BlockPos.betweenClosed(min, min.offset(6, 6, 6))) {
                    level.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
                }
                drops(level, centre);
            }

            // ---- switched off since the tick: the fist still carries the enchantment, the module is not there to be paid.
            //      The rule reads F-60's mark, which F-60's mixin writes while either rule is on: so it holds with F-60's own
            //      switch off too, and not in a dev run that leaves F-60's mixin out
            boolean keeperMixin = fixOn(h, EnchantmentKeeper.ID);
            boolean savedKeeper = FixesConfig.PS_ENCHANTMENT_NEEDS_MODULE_AND_ENERGY.get();
            try {
                for (boolean keeperSwitch : new boolean[]{true, false}) {
                    FixesConfig.PS_ENCHANTMENT_NEEDS_MODULE_AND_ENERGY.set(keeperSwitch);
                    ServerPlayer t = with(h, Suits.SILK_TOUCH, PICKAXE, Suits.BATTERY);
                    Suits.modular(t, EquipmentSlot.MAINHAND).toggleModule(Suits.SILK_TOUCH, false);
                    h.assertTrue(level(t, Enchantments.SILK_TOUCH) == 1 && !Suits.module(t, EquipmentSlot.MAINHAND, Suits.SILK_TOUCH).isModuleOnline(),
                            "switched off and not yet ticked: the enchantment is still on the fist");
                    boolean marked = t.getMainHandItem().getTag().contains(EnchantmentKeeper.MARK);
                    h.assertTrue(marked == (keeperMixin && (keeperSwitch || fixOn)), "the fist is marked while either rule is on (F-60's switch " + keeperSwitch + "): " + marked);
                    long lapsedBefore = EnchantmentCharge.lapsed();
                    before = Suits.energy(t);
                    Map<String, Integer> toggled = breakStone(h, t, t.blockPosition().offset(2, 0, 0));
                    if (fixOn && keeperMixin) {
                        h.assertTrue(dropped(toggled, Items.COBBLESTONE) == 1 && dropped(toggled, Items.STONE) == 0 && EnchantmentCharge.lapsed() == lapsedBefore + 1
                                && before - Suits.energy(t) == base, "a block broken before the next tick drops as without the module and costs the Pickaxe's price (F-60's switch "
                                + keeperSwitch + "): " + toggled);
                    } else {
                        h.assertTrue(dropped(toggled, Items.STONE) == 1 && before - Suits.energy(t) == base, "without the rule, or without F-60's mixin, the enchantment on the fist is all it takes: " + toggled);
                    }
                }
            } finally {
                FixesConfig.PS_ENCHANTMENT_NEEDS_MODULE_AND_ENERGY.set(savedKeeper);
            }

            if (fixOn) {
                // ---- a two-block plant: its drops are asked for twice (once for the plant, once for air), it is paid once
                BlockPos plant = p.blockPosition().offset(-2, 0, 0);
                energy(p, 900_000);
                tick(p);
                h.assertTrue(level(p, Enchantments.SILK_TOUCH) == 1, "the first fist carries Silk Touch again");
                level.setBlock(plant.below(), Blocks.DIRT.defaultBlockState(), 3);
                DoublePlantBlock.placeAt(level, Blocks.TALL_GRASS.defaultBlockState(), plant, 3);
                h.assertTrue(level.getBlockState(plant).is(Blocks.TALL_GRASS) && level.getBlockState(plant.above()).is(Blocks.TALL_GRASS), "tall grass stands, two blocks high");
                charged = EnchantmentCharge.charged();
                before = Suits.energy(p);
                p.gameMode.destroyBlock(plant);
                h.assertTrue(level.getBlockState(plant).isAir() && level.getBlockState(plant.above()).isAir(), "both halves are gone");
                h.assertTrue(EnchantmentCharge.charged() == charged + 1 && before - Suits.energy(p) == silk, "the plant costs Silk Touch's price once: " + (before - Suits.energy(p)));
                drops(level, plant);
                level.setBlock(plant.below(), Blocks.AIR.defaultBlockState(), 3);

                // ---- a block the fist cannot harvest gives no drops and costs nothing for the enchantment
                charged = EnchantmentCharge.charged();
                Map<String, Integer> hard = breakBlock(h, p, pos, Blocks.OBSIDIAN.defaultBlockState());
                h.assertTrue(hard.isEmpty() && EnchantmentCharge.charged() == charged, "obsidian without the diamond upgrade drops nothing and Silk Touch is not charged: " + hard);

                // ---- another mod asking what a block gives this player with this tool (Quark's right-click harvest does) is charged the same
                charged = EnchantmentCharge.charged();
                before = Suits.energy(p);
                ItemStack asked = p.getMainHandItem().copy();
                java.util.List<ItemStack> given = Block.getDrops(Blocks.STONE.defaultBlockState(), level, pos, null, p, asked);
                h.assertTrue(given.size() == 1 && given.get(0).is(Items.STONE) && EnchantmentCharge.charged() == charged + 1 && before - Suits.energy(p) == silk,
                        "drops asked for directly with a copy of the fist are Silk Touch's and are paid for: " + given);

                // ---- a creative player pays nothing and keeps the enchantment
                p.getAbilities().instabuild = true;
                charged = EnchantmentCharge.charged();
                before = Suits.energy(p);
                Block.getDrops(Blocks.STONE.defaultBlockState(), level, pos, null, p, p.getMainHandItem());
                h.assertTrue(EnchantmentCharge.charged() == charged && before == Suits.energy(p) && level(p, Enchantments.SILK_TOUCH) == 1, "in creative nothing is charged");
                p.getAbilities().instabuild = false;

                // ---- the Selective Miner with the energy for a few blocks' Silk Touch only: the held fist loses the enchantment
                //      at the first block it cannot pay for, and the rest drop as without it
                ServerPlayer n = Suits.holding(h, SELECTIVE_MINER, Suits.SILK_TOUCH, PICKAXE, Suits.BATTERY);
                Suits.modular(n, EquipmentSlot.MAINHAND).setModuleTweakDouble(SELECTIVE_MINER, "selMinerLimit", 0.2);
                Suits.modular(n, EquipmentSlot.MAINHAND).toggleModule(Suits.SILK_TOUCH, true);
                Suits.charge(n, 900_000);
                tick(n);
                energy(n, 12 * SELECTIVE_PER_BLOCK + 3 * silk + 100);
                BlockPos nmin = h.absolutePos(new BlockPos(2, 2, 14));
                BlockPos ncentre = nmin.offset(3, 3, 3);
                try {
                    cube(level, nmin, true);
                    IModularItem nfist = Suits.modular(n, EquipmentSlot.MAINHAND);
                    ItemStack nstack = nfist.getStackInSlot(nfist.findInstalledModule(SELECTIVE_MINER));
                    TagUtils.setModuleResourceLocation(nstack, "block", ForgeRegistries.BLOCKS.getKey(Blocks.STONE));
                    IPowerModule nmodule = nstack.getCapability(NuminaCapabilities.POWER_MODULE).orElseThrow(() -> new AssertionError("the Selective Miner has no module capability"));
                    before = Suits.energy(n);
                    unpaid = EnchantmentCharge.unpaid();
                    ((IMiningEnhancementModule) nmodule).onBlockStartBreak(n.getMainHandItem(), ncentre, n);
                    int removed = 343 - cube(level, nmin, false);
                    double drained = before - Suits.energy(n);
                    Map<String, Integer> mined = drops(level, ncentre);
                    int stones = dropped(mined, Items.STONE), cobbles = dropped(mined, Items.COBBLESTONE);
                    h.assertTrue(stones >= 1 && cobbles >= 1 && stones + cobbles == removed && EnchantmentCharge.unpaid() == unpaid + 1 && level(n, Enchantments.SILK_TOUCH) == 0,
                            "of " + removed + " blocks the paid ones drop stone, the rest cobblestone, and the held fist has lost the enchantment: " + mined);
                    h.assertTrue(drained == removed * (double) SELECTIVE_PER_BLOCK + stones * (double) silk, "Silk Touch is paid for the stone ones only: " + drained + " for " + mined);
                } finally {
                    for (BlockPos q : BlockPos.betweenClosed(nmin, nmin.offset(6, 6, 6))) {
                        level.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
                    }
                    drops(level, ncentre);
                }

                // ---- Aqua Affinity: only for a block broken with the eyes under water
                ServerPlayer a = with(h, Suits.AQUA_AFFINITY, PICKAXE, Suits.BATTERY);
                for (int i = 0; i < 2; i++) {
                    tick(a);
                }
                h.assertTrue(level(a, Enchantments.AQUA_AFFINITY) == 1, "the fist carries Aqua Affinity");
                BlockPos apos = a.blockPosition().offset(2, 0, 0);
                charged = EnchantmentCharge.charged();
                breakStone(h, a, apos);
                h.assertTrue(EnchantmentCharge.charged() == charged, "dry, Aqua Affinity is not charged for a block");
                water = a.blockPosition();
                level.setBlock(water, Blocks.WATER.defaultBlockState(), 3);
                level.setBlock(water.above(), Blocks.WATER.defaultBlockState(), 3);
                a.baseTick();
                h.assertTrue(a.isEyeInFluid(FluidTags.WATER), "the player's eyes are under water");
                breakStone(h, a, apos);
                h.assertTrue(EnchantmentCharge.charged() == charged + 1, "under water it is charged once for the block");

                // ---- another tool with the same enchantment is nobody's module
                ServerPlayer other = MockPlayers.serverPlayer(h, GameType.SURVIVAL);
                other.moveTo(h.absoluteVec(new Vec3(12, 2, 12)));
                ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
                pickaxe.enchant(Enchantments.SILK_TOUCH, 1);
                other.setItemSlot(EquipmentSlot.MAINHAND, pickaxe);
                charged = EnchantmentCharge.charged();
                unpaid = EnchantmentCharge.unpaid();
                Map<String, Integer> vanilla = breakStone(h, other, other.blockPosition().offset(2, 0, 0));
                h.assertTrue(dropped(vanilla, Items.STONE) == 1 && EnchantmentCharge.charged() == charged && EnchantmentCharge.unpaid() == unpaid,
                        "a Silk Touch pickaxe is left alone: " + vanilla);

                // ---- the switch off: Numina's drain every tick, nothing for a block
                FixesConfig.PS_ENCHANTMENT_CHARGED_PER_BLOCK.set(false);
                ServerPlayer s = with(h, Suits.SILK_TOUCH, PICKAXE, Suits.BATTERY);
                before = Suits.energy(s);
                tick(s);
                h.assertTrue(before - Suits.energy(s) == silk, "with the switch off a tick costs the price, as Numina has it: " + (before - Suits.energy(s)));
                before = Suits.energy(s);
                charged = EnchantmentCharge.charged();
                Map<String, Integer> off = breakStone(h, s, s.blockPosition().offset(2, 0, 0));
                h.assertTrue(before - Suits.energy(s) == base && EnchantmentCharge.charged() == charged && dropped(off, Items.STONE) == 1,
                        "and a block costs the Pickaxe's price only: " + (before - Suits.energy(s)));
            }
        } finally {
            FixesConfig.PS_ENCHANTMENT_CHARGED_PER_BLOCK.set(saved);
            if (water != null) {
                level.setBlock(water, Blocks.AIR.defaultBlockState(), 3);
                level.setBlock(water.above(), Blocks.AIR.defaultBlockState(), 3);
            }
        }
        h.succeed();
    }

    /** Fills the 7 x 7 x 7 cube with stone, or counts the stone left in it. */
    private static int cube(ServerLevel level, BlockPos min, boolean set) {
        int n = 0;
        for (BlockPos q : BlockPos.betweenClosed(min, min.offset(6, 6, 6))) {
            if (set) {
                level.setBlock(q, Blocks.STONE.defaultBlockState(), 3);
            } else if (level.getBlockState(q).is(Blocks.STONE)) {
                n++;
            }
        }
        return n;
    }
}
