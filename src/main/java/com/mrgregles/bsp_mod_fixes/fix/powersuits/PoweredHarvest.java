package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import lehjr.numina.common.capabilities.NuminaCapabilities;
import lehjr.numina.common.capabilities.inventory.modechanging.IModeChangingItem;
import lehjr.numina.common.capabilities.module.blockbreaking.IBlockBreakingModule;
import lehjr.numina.common.energy.ElectricItemUtils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.player.PlayerEvent;

import java.util.Optional;
import java.util.concurrent.atomic.LongAdder;

/**
 * F-76 (Numina 2.3.13 and Modular Powersuits 2.3.13): a block that needs a tool drops only for a tool module that works.
 * The Power Fist calls itself the correct tool for a block as soon as any installed block-breaking module's emulated tool
 * suits it, switched on or not, powered or not, and Powersuits' own harvest listener only ever says yes: with an empty
 * battery the fist still dropped stone, ores and obsidian (at bare-hand speed), and obsidian also with the Diamond Pick
 * Upgrade switched off (the Pickaxe has no switch). Mods at fault: Numina (the test) and Modular Powersuits (the listener).
 *
 * <p>The fix is a harvest-check listener that runs last ({@link #onHarvestCheck}): for a player holding a fist, a block
 * that needs a tool is harvestable only when one of the fist's block-breaking modules is switched on, its emulated tool
 * suits the block and the suit has that module's price ({@link #decide}). Blocks that need no tool, and every other held
 * item, are untouched. Switch {@code [powersuits] harvestNeedsPoweredModule}.
 */
public final class PoweredHarvest {
    public static final String ID = "F-76";
    public static final String WHAT = "a block that needs a tool drops for a Power Fist only when a fitting tool module is switched on and the suit has the energy for it (a fist with an empty battery dropped ores and obsidian)";
    public static final String TARGET = "Numina 2.3.13";

    private static final LongAdder REFUSED = new LongAdder();

    private PoweredHarvest() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_HARVEST_NEEDS_POWERED_MODULE.get();
    }

    /** Pure: whether one module lets the block drop. */
    public static boolean works(boolean online, boolean toolSuits, double energy, int price) {
        return online && toolSuits && energy >= price;
    }

    /** Pure: the answer the listener leaves, from what the event held and the facts. */
    public static boolean decide(boolean canHarvest, boolean enabled, boolean holdsFist, boolean needsTool, boolean someModuleWorks) {
        if (!canHarvest || !enabled || !holdsFist || !needsTool) {
            return canHarvest;
        }
        return someModuleWorks;
    }

    /** The held stack's mode-changing handler when it is a Power Fist (or another item of that kind), else empty. */
    public static Optional<IModeChangingItem> fist(ItemStack held) {
        if (held.isEmpty()) {
            return Optional.empty();
        }
        return held.getCapability(ForgeCapabilities.ITEM_HANDLER).filter(IModeChangingItem.class::isInstance).map(IModeChangingItem.class::cast);
    }

    /** Whether one of the fist's block-breaking modules is switched on, suits the block and is paid for. */
    public static boolean someModuleWorks(IModeChangingItem fist, BlockState state, double energy) {
        for (ItemStack module : fist.getInstalledModulesOfType(IBlockBreakingModule.class)) {
            boolean works = module.getCapability(NuminaCapabilities.POWER_MODULE).filter(IBlockBreakingModule.class::isInstance).map(IBlockBreakingModule.class::cast)
                    .map(breaker -> works(breaker.isModuleOnline(), breaker.getEmulatedTool().isCorrectToolForDrops(state), energy, breaker.getEnergyUsage()))
                    .orElse(false);
            if (works) {
                return true;
            }
        }
        return false;
    }

    public static void onHarvestCheck(PlayerEvent.HarvestCheck event) {
        if (!event.canHarvest() || !enabled()) {
            return;
        }
        BlockState state = event.getTargetBlock();
        if (!state.requiresCorrectToolForDrops()) {
            return;
        }
        Player player = event.getEntity();
        Optional<IModeChangingItem> fist = fist(player.getMainHandItem());
        if (fist.isEmpty()) {
            return;
        }
        boolean works = someModuleWorks(fist.get(), state, ElectricItemUtils.getPlayerEnergy(player));
        if (!decide(true, true, true, true, works)) {
            event.setCanHarvest(false);
            if (!player.level().isClientSide) {
                REFUSED.increment();
            }
        }
    }

    /** How many harvest checks were answered "no" so far. */
    public static long refused() {
        return REFUSED.sum();
    }
}
