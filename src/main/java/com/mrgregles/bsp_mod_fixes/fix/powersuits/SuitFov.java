package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import net.minecraft.util.Mth;

/**
 * F-77 (Numina 2.3.13 and Modular Powersuits 2.3.13, client side): a suit's speed does not distort the field of view.
 * Minecraft widens the view by the wearer's movement-speed attribute, and the Sprint Assist adds up to +0.2 to a base of
 * 0.1 there. Numina knows this and ships a "FOV fix" (on by default) that divides the view modifier by that speed part
 * again, and adds 0.15 while sprinting. Two faults let the speed through all the same:
 * <ul>
 * <li>Numina divides the modifier <i>after</i> the player's "FOV Effects" setting has scaled it, by the unscaled speed
 *     part. At 100 % the two cancel. Below 100 % the division is too strong and the view zooms <i>in</i>: at 0 % a wearer
 *     with the full bonus sees 0.5 times the view (0.41 sprinting, before the flat 0.15, which is not scaled either);</li>
 * <li>Powersuits' Binoculars listener works its view out from Minecraft's original modifier, speed part included, and
 *     overwrites what Numina set: measured on a client at full sliders, a modifier of 4.0 with new Binoculars where 2.0 is
 *     their own.</li>
 * </ul>
 * And as shipped the bonus stayed after the first step (F-70), so either distortion stayed while standing still until the
 * module was switched off. Mods at fault: Numina (the scaling) and Modular Powersuits (the Binoculars).
 *
 * <p>The fix ({@code NuminaFovFixMixin}, {@code PowersuitsBinocularsFovMixin}, both on client-only classes): Numina's
 * division is done on the unscaled modifier and scaled afterwards ({@link #speedRemoved}; at 100 % the result is Numina's
 * own, and so it is whenever another listener has already changed the event), its sprint bonus is scaled with the setting
 * ({@link #sprintAdded}), and the Binoculars start from the modifier the event holds once Numina's fix has run for it
 * ({@link #binocularsBase}). The two listeners have the same priority and either may run first. Switch {@code [powersuits] suitFovStaysNormal}.
 */
public final class SuitFov {
    public static final String ID = "F-77";
    public static final String WHAT = "a suit's speed does not distort the field of view: Numina's own FOV fix now follows the player's FOV Effects setting (below 100 % it zoomed the view in), and the Binoculars no longer bring the speed's widening back";
    public static final String TARGET = "Numina 2.3.13, Modular Powersuits 2.3.13";

    private SuitFov() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_SUIT_FOV_STAYS_NORMAL.get();
    }

    /** Pure: the part of the field-of-view modifier Minecraft takes from the movement speed. */
    public static double speedFactor(double speed, float walkingSpeed) {
        return (speed / walkingSpeed + 1.0) / 2.0;
    }

    /** Pure: whether the event still holds what Forge gave it: Minecraft's modifier scaled by the "FOV Effects" setting, changed by nobody. */
    public static boolean untouched(float original, float current, double scale) {
        return Math.abs(current - Mth.lerp(scale, 1.0, original)) <= 1.0E-4;
    }

    /**
     * Pure: the modifier Numina's fix should set in place of its own {@code numinasValue} (the event's modifier divided by
     * the speed's part {@code factor}). While the event is untouched, the part is divided out of the unscaled
     * {@code original} and the setting applied to the result; at a setting of 1 that is Numina's own value. Once another
     * listener has changed the event (a bow that starts again from the original, the Binoculars when they ran first), how
     * it got its value is not known, and Numina's own value stands: never worse than as shipped.
     */
    public static float speedRemoved(float original, float current, float numinasValue, double scale, double factor) {
        if (!untouched(original, current, scale) || !(factor > 0) || !Double.isFinite(factor)) {
            return numinasValue;
        }
        return (float) Mth.lerp(scale, 1.0, original / factor);
    }

    /** The event Numina's fix last ran for (the client's own thread; compared by identity, never used). */
    private static Object corrected;

    /** Numina's fix is running for this event. */
    public static void ran(Object event) {
        corrected = event;
    }

    /**
     * Pure but for {@link #ran}: what the Binoculars divide by their zoom. After Numina's fix has run for this event it is
     * the modifier the event holds, speed's part already out; before (or with Numina's fix off) it is the original, as
     * shipped, from which Numina's own division still takes the speed's part afterwards.
     */
    public static float binocularsBase(Object event, float original, float current) {
        return corrected == event ? current : original;
    }

    /** Pure: Numina's flat sprint bonus, scaled with the setting: {@code withBonus} is what Numina was about to set. */
    public static float sprintAdded(float current, float withBonus, double scale) {
        return (float) (current + (withBonus - current) * scale);
    }
}
