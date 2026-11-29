package com.mrgregles.bsp_mod_fixes.fix.powersuits;

/**
 * F-61 (Numina 2.3.13): each Power Fist keeps its own active mode. Numina's {@code ModeChangingModularItem} holds the active
 * mode in a static field: {@code getActiveMode} reads it, and {@code setActiveMode} and every fist's {@code deserializeNBT}
 * (run whenever a fist's modules are rebuilt from its NBT, which every energy query does) write it. What a right click
 * acts on is the mode of whichever fist the server set or loaded last, and a fist saved in between (a toggle, a tweak, an
 * install) wrote that shared mode into its own NBT: with two
 * players, one setting the Blink Drive made the other's fist, set to the Rail Gun, answer Blink Drive, and after that fist
 * was reloaded the first answered Rail Gun (MF-53's measurement). Single player hides it. Mod at fault: Numina.
 *
 * <p>The fix ({@code NuminaFistModeMixin}) gives every fist's handler a field of its own and sends the five accesses of the
 * static field in those three methods to it; it starts at {@link #NONE}, as Numina's static does. Saving a fist
 * ({@code serializeNBT}) reads that field as it stands instead of calling {@code getActiveMode}: while no mode is chosen
 * that call looks for a valid mode and rebuilds the fist's modules from its saved NBT, which dropped a module installed a
 * moment before; the shared field hid that once any fist on the server had a mode, a field per fist would not. No switch:
 * it is where a value is kept, not a rule. A fist saved under the shared field before this fix may carry another fist's
 * mode until its owner next chooses one.
 */
public final class FistOwnMode {
    public static final String ID = "F-61";
    public static final String WHAT = "each Power Fist keeps its own active mode (Numina kept one for every fist on the server, so one player's mode change or a fist being loaded changed what another player's right click did)";
    public static final String TARGET = "Numina 2.3.13";

    /** Numina's value for "no mode chosen yet". */
    public static final int NONE = -1;

    private FistOwnMode() {}
}
