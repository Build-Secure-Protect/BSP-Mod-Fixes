package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import lehjr.numina.common.capabilities.NuminaCapabilities;
import lehjr.numina.common.capabilities.inventory.modularitem.IModularItem;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.LongAdder;

/**
 * F-57 (Numina 2.3.13): the crafting-grid module install no longer eats a module that has no room. Numina's
 * {@code numina:module_install} recipe matches a suit piece or Power Fist with modules beside it and answers a copy of the
 * piece with the modules inserted. Its {@code matches} answers true as soon as one module of the grid is of a category the
 * piece keeps a slot range for (batteries, armor); whether a slot of that range is free is not asked, and the rest of the
 * grid is not looked at. {@code assemble} then inserts what it can and drops the rest, and the
 * recipe's remaining items leave nothing behind: a chestplate whose battery slot is taken, crafted with a second battery,
 * comes back unchanged and the battery is gone (MF-51's measurement). Mod at fault: Numina.
 *
 * <p>The fix ({@code NuminaInstallRecipeMixin}) lets the recipe match only when every module on the grid fits
 * ({@link #allFit}): the piece is copied and each module is really inserted into the copy, slot by slot as the recipe does it,
 * so two modules wanting the same free slot count as one that fits and one that does not. With no match nothing is crafted
 * and nothing consumed. Switch {@code [powersuits] installRecipeNeedsRoom}.
 */
public final class InstallRecipeRoom {
    public static final String ID = "F-57";
    public static final String WHAT = "the crafting-grid module install matches only when every module on the grid fits the suit piece (Numina's recipe matched without asking for a free slot, gave the piece back unchanged and consumed the module)";
    public static final String TARGET = "Numina 2.3.13";

    private static final LongAdder REFUSED = new LongAdder();

    private InstallRecipeRoom() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_INSTALL_RECIPE_NEEDS_ROOM.get();
    }

    /** At the return of the recipe's {@code matches} when it answered true: whether the match stands. */
    public static boolean stands(Container grid) {
        if (!enabled() || allFit(grid)) {
            return true;
        }
        REFUSED.increment();
        return false;
    }

    /**
     * Whether every module on the grid fits the grid's modular item: inserted for real into a copy of the item, each into the
     * first slot that takes it. True when the grid holds no modular item or no module (the recipe's own business).
     */
    public static boolean allFit(Container grid) {
        ItemStack modular = ItemStack.EMPTY;
        List<ItemStack> modules = new ArrayList<>();
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack stack = grid.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getCapability(ForgeCapabilities.ITEM_HANDLER).filter(IModularItem.class::isInstance).isPresent()) {
                modular = stack;
            } else if (stack.getCapability(NuminaCapabilities.POWER_MODULE).isPresent()) {
                modules.add(stack);
            }
        }
        if (modular.isEmpty() || modules.isEmpty()) {
            return true;
        }
        IItemHandler copy = modular.copy().getCapability(ForgeCapabilities.ITEM_HANDLER).orElse(null);
        if (copy == null) {
            return true;
        }
        for (ItemStack module : modules) {
            if (!fits(copy, module.copyWithCount(1))) {
                return false;
            }
        }
        return true;
    }

    private static boolean fits(IItemHandler handler, ItemStack module) {
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            if (handler.isItemValid(slot, module) && handler.insertItem(slot, module, false).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** How many matches were turned down so far (the recipe is asked on both sides, at every change of a grid). */
    public static long refused() {
        return REFUSED.sum();
    }
}
