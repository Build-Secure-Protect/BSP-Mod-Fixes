package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import com.mrgregles.bsp_mod_fixes.fix.Fixes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BowlFoodItem;
import net.minecraft.world.item.ItemStack;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * F-55 (Modular Powersuits 2.3.13): the Auto Feeder eats on demand. Its ticker has two modes and asks a config key for the
 * choice, {@code useOldAutoFeederKey}, with the default true; Powersuits' config spec never defines that key, so the answer
 * is always the default and the module always ran the old mode: every edible item in the inventory is taken at once into the
 * module's own food store, hungry or not (ten bread, three golden apples, an enchanted golden apple and a stew in one tick in
 * the measurement of MF-49), at 50 % of its value at slider 0. The other mode, in the same method, takes one item at a time
 * and only while the player is short of more food than the store already holds. Mod at fault: Modular Powersuits.
 *
 * <p>The fix ({@code PowersuitsAutoFeederMixin}) redirects that one lookup to {@link #usesOldMode}: the on-demand mode unless
 * {@code [powersuits] autoFeederOnDemand} is false. Both sides, as the ticker runs on both.
 *
 * <p>After 0.21.0 (D202): special food is left alone. In either mode the module takes an item for its food value alone:
 * a golden apple's effects are not applied, a stew's bowl and a honey bottle's bottle are not given back, and a food with no
 * nutrition value never fills the store, so a hungry player's whole stack of it goes. The ticker's two {@code isEdible} tests
 * (one per mode) go through {@link #takes}: an edible item that is not {@link #special}. Switch
 * {@code [powersuits] autoFeederSkipsSpecialFood}.
 */
public final class AutoFeederMode {
    public static final String ID = "F-55";
    public static final String WHAT = "the Auto Feeder eats one item at a time and only while the player is hungry for more than its store holds, and leaves special food alone: anything with effects, always edible, leaving a container, or without nutrition (Powersuits' config has no setting for the module's mode, so it always swallowed every edible item in the inventory at once, and it discards whatever a food is besides its value)";
    public static final String TARGET = "Modular Powersuits 2.3.13";

    private static final AtomicBoolean LOGGED = new AtomicBoolean();

    private AutoFeederMode() {}

    /** Pure: whether the module runs its old mode, from the switch (on demand unless switched back). */
    public static boolean oldMode(boolean onDemand) {
        return !onDemand;
    }

    /** The switch; on demand while the server config is not loaded. */
    public static boolean onDemand() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_AUTO_FEEDER_ON_DEMAND.get();
    }

    /** The switch for special food; on while the server config is not loaded. */
    public static boolean skipsSpecialFood() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_AUTO_FEEDER_SKIPS_SPECIAL_FOOD.get();
    }

    /**
     * Pure: whether a food is one the feeder should not take, from its facts: it has effects, it can be eaten on a full
     * stomach, it leaves a container behind, or it has no nutrition value.
     */
    public static boolean special(boolean hasEffects, boolean alwaysEdible, boolean leavesContainer, int nutrition) {
        return hasEffects || alwaysEdible || leavesContainer || nutrition <= 0;
    }

    /** Whether this edible stack is special food. An edible item with no food properties (none known) counts as special. */
    public static boolean special(ItemStack stack) {
        FoodProperties food = stack.getFoodProperties(null);
        if (food == null) {
            return true;
        }
        boolean leavesContainer = stack.hasCraftingRemainingItem() || stack.getItem() instanceof BowlFoodItem;
        return special(!food.getEffects().isEmpty(), food.canAlwaysEat(), leavesContainer, food.getNutrition());
    }

    /** The redirect's handler, in place of the ticker's {@code stack.isEdible()}: whether the feeder takes this stack. */
    public static boolean takes(ItemStack stack) {
        return stack.isEdible() && !(skipsSpecialFood() && special(stack));
    }

    /** The redirect's handler, in place of the lookup of the key Powersuits never defined. */
    public static boolean usesOldMode() {
        boolean old = oldMode(onDemand());
        if (!old && LOGGED.compareAndSet(false, true)) {
            Fixes.LOGGER.debug("BSP-Mod Fixes F-55: the Auto Feeder runs on demand");
        }
        return old;
    }
}
