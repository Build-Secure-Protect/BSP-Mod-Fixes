package com.mrgregles.bsp_mod_fixes.fix.powersuits;

/**
 * F-62 (Numina 2.3.13): each toggleable module keeps its own first on/off state. Numina's {@code ToggleableModule} writes
 * the default it is constructed with into a static field, and {@code loadCapValues}, which runs when the module's capability
 * is first resolved, writes the module's {@code Active} tag from that static when the tag is absent. A module's default is
 * therefore whatever toggleable module was constructed last anywhere (a tooltip, a recipe viewer, another suit): a Shock
 * Absorber (default on) built before a Mob Repulsor (default off) and first read after it starts switched off, a Silk Touch
 * (default off) built before a Shock Absorber starts switched on and draining (MF-53's measurement). Mod at fault: Numina.
 *
 * <p>The fix ({@code NuminaModuleDefaultMixin}) remembers each module's own constructor argument and has
 * {@code loadCapValues} read that instead of the static. A module that already carries a wrong {@code Active} tag keeps it
 * until it is toggled. No switch: it is where a value is kept, not a rule.
 */
public final class ModuleOwnDefault {
    public static final String ID = "F-62";
    public static final String WHAT = "a newly installed module starts switched on or off by its own default (Numina took the default of whichever module was built last, so a new Shock Absorber could start off and a new Silk Touch on)";
    public static final String TARGET = "Numina 2.3.13";

    private ModuleOwnDefault() {}
}
