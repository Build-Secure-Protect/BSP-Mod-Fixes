package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import lehjr.numina.common.capabilities.module.powermodule.IPowerModule;

/**
 * F-63 (Modular Powersuits 2.3.13): Invisibility needs power, and costs what its config says. The module's ticker gives the
 * wearer the invisibility effect while the suit has energy and takes it away when it has not; but the client's render
 * handler hides the wearer completely (armor, held item, name tag) whenever the module is switched on, energy or none, so a
 * wearer with an empty battery was invisible to other players for nothing. The ticker also tests and drains a fixed 50 FE:
 * its {@code invisibilityEnergy} property (100 in the config) is registered and never read. Mod at fault: Modular Powersuits.
 *
 * <p>Two rules. On the client ({@code PowersuitsInvisibleRenderMixin}), the handler's one cancel of the player's render
 * stands only while that player is really invisible ({@link #hides}: the entity's invisible flag, which the server sets from
 * the effect and sends to everyone). In the ticker ({@code PowersuitsInvisibilityMixin}), the two 50 FE constants become the
 * module's {@code invisibilityEnergy} ({@link #price}). A wearer made invisible by other means (a potion) with the module
 * switched on is hidden fully as well, powered or not: the client cannot tell whose invisibility it is. Switch
 * {@code [powersuits] invisibilityNeedsPower}, for both.
 */
public final class InvisibilityPower {
    public static final String ID = "F-63";
    public static final String WHAT = "the Invisibility module asks for and charges its configured price (Powersuits used a fixed 50 FE); its hiding rule on clients is F-63 (render)";
    public static final String TARGET = "Modular Powersuits 2.3.13";
    /** The client half is listed on its own, so a dedicated server's report shows it as skipped without hiding the server half. */
    public static final String ID_RENDER = "F-63 (render)";
    public static final String WHAT_RENDER = "client side of F-63: a wearer of the Invisibility module is hidden completely only while really invisible";

    public static final String PRICE_PROPERTY = "invisibilityEnergy";

    private InvisibilityPower() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_INVISIBILITY_NEEDS_POWER.get();
    }

    /** Pure: whether Powersuits' full hiding of a wearer stands: with the fix on, only for a player who is invisible. */
    public static boolean hides(boolean enabled, boolean powersuitsHides, boolean playerInvisible) {
        return powersuitsHides && (!enabled || playerInvisible);
    }

    /** The render handler's cancel. */
    public static boolean hides(boolean powersuitsHides, boolean playerInvisible) {
        return hides(enabled(), powersuitsHides, playerInvisible);
    }

    /** In place of the ticker's fixed 50 FE: the module's configured price, or Powersuits' figure with the fix off. */
    public static double price(IPowerModule module, double powersuitsPrice) {
        return enabled() ? module.applyPropertyModifiers(PRICE_PROPERTY) : powersuitsPrice;
    }
}
