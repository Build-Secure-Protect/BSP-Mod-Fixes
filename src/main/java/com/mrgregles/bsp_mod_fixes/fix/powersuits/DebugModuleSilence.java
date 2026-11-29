package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;

import java.util.concurrent.atomic.LongAdder;

/**
 * F-64 (Modular Powersuits 2.3.13): the Debug Module does nothing. A developer's leftover with no recipe (creative or a
 * command gives it): the item's own {@code use} and its right-click module's {@code use} each print the player's whole
 * inventory to the console, a line a slot, on every right click, and the module's block-click methods print a line each.
 * Mod at fault: Modular Powersuits.
 *
 * <p>The fix ({@code PowersuitsDebugModuleMixin}, {@code PowersuitsDebugClickMixin}) answers all four with "pass" before
 * anything is printed ({@link #silent}). Switch {@code [powersuits] debugModuleSilent}.
 */
public final class DebugModuleSilence {
    public static final String ID = "F-64";
    public static final String WHAT = "the Debug Module's right click does nothing (Powersuits printed the player's whole inventory to the console on every click)";
    public static final String TARGET = "Modular Powersuits 2.3.13";

    private static final LongAdder SILENCED = new LongAdder();

    private DebugModuleSilence() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_DEBUG_MODULE_SILENT.get();
    }

    /** Head of either {@code use}: true when the click is answered with "pass" and nothing is printed. */
    public static boolean silent() {
        if (!enabled()) {
            return false;
        }
        SILENCED.increment();
        return true;
    }

    /** How many clicks were silenced so far. */
    public static long silenced() {
        return SILENCED.sum();
    }
}
