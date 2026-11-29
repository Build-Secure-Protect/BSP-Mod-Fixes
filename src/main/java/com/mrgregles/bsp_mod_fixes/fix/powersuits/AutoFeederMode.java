package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import com.mrgregles.bsp_mod_fixes.fix.Fixes;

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
 * {@code [powersuits] autoFeederOnDemand} is false. Both sides, as the ticker runs on both. Unchanged in either mode, and
 * said in the config comment: a food's effects are not applied, and a bowl or bottle is not given back.
 */
public final class AutoFeederMode {
    public static final String ID = "F-55";
    public static final String WHAT = "the Auto Feeder eats one item at a time and only while the player is hungry for more than its store holds (Powersuits' config has no setting for the module's mode, so it always swallowed every edible item in the inventory at once)";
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

    /** The redirect's handler, in place of the lookup of the key Powersuits never defined. */
    public static boolean usesOldMode() {
        boolean old = oldMode(onDemand());
        if (!old && LOGGED.compareAndSet(false, true)) {
            Fixes.LOGGER.debug("BSP-Mod Fixes F-55: the Auto Feeder runs on demand");
        }
        return old;
    }
}
