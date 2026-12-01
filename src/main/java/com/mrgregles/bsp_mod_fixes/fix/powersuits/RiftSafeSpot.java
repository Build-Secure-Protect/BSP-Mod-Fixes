package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;

import java.util.Optional;
import java.util.concurrent.atomic.LongAdder;

/**
 * F-73 (Modular Powersuits 2.3.13): the Dimensional Rift needs a safe spot. Its {@code findSafeLocation} searches the
 * 33 x 33 columns around the player's coordinates in the other dimension for air over a solid floor with room for the
 * player; when no column qualifies it answers the same x and z at a clamped height, tested against the world border only,
 * and the module sends the player there and charges: into rock, or into the air over lava. Mod at fault: Modular
 * Powersuits.
 *
 * <p>The fix ({@code PowersuitsRiftMixin}) answers "no location" in place of that unchecked position ({@link #fallback});
 * the module's own handling of "no location" then fails the click with no jump, no charge and no heat. What the search
 * calls safe is unchanged (air over a full solid block; ground under snow, plants, water or ice is not), so where it used to
 * fall back it now refuses. Switch
 * {@code [powersuits] riftNeedsASafeSpot}.
 */
public final class RiftSafeSpot {
    public static final String ID = "F-73";
    public static final String WHAT = "the Dimensional Rift does not jump, and does not charge, when it finds no safe spot on the other side (it sent the player to an unchecked position)";
    public static final String TARGET = "Modular Powersuits 2.3.13";

    private static final LongAdder REFUSED = new LongAdder();

    private RiftSafeSpot() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_RIFT_NEEDS_A_SAFE_SPOT.get();
    }

    /** The search's last answer, the unchecked position: nothing when the fix is on. */
    public static <T> Optional<T> fallback(T unchecked) {
        if (!enabled()) {
            return Optional.of(unchecked);
        }
        REFUSED.increment();
        return Optional.empty();
    }

    /** How many jumps were refused for want of a safe spot so far. */
    public static long refused() {
        return REFUSED.sum();
    }
}
