package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import com.mrgregles.bsp_mod_fixes.fix.Fixes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.LongAdder;

/**
 * F-56 (Modular Powersuits 2.3.13): the Mob Repulsor leaves a mob in the wearer's own block alone. Its {@code push} takes the
 * difference between the wearer's block position and the mob's, squares its length twice, and adds to the mob's motion each
 * component times a constant divided by that number; for a mob in the same block the difference is (0, 0, 0), every component
 * is zero divided by zero, and the motion becomes (NaN, NaN, NaN). Minecraft keeps such a motion when it saves and loads the
 * entity, so the mob is frozen for good (MF-49's measurement: a zombie in the wearer's block, one tick). Mod at fault:
 * Modular Powersuits.
 *
 * <p>The fix ({@code PowersuitsMobRepulsorMixin}) cancels {@code push} for an entity whose block position is the wearer's
 * ({@link #skips}). Everything else the module pushes it still pushes, pets, villagers and leashed animals included (D198).
 * A mob frozen before the fix stays frozen. Switch {@code [powersuits] repulsorSkipsOwnBlock}.
 */
public final class RepulsorOwnBlock {
    public static final String ID = "F-56";
    public static final String WHAT = "the Mob Repulsor leaves a mob standing in the wearer's own block alone (Powersuits divided zero by zero there and gave the mob a NaN motion, which Minecraft saves: the mob was frozen for good)";
    public static final String TARGET = "Modular Powersuits 2.3.13";

    private static final LongAdder SKIPPED = new LongAdder();
    private static final AtomicBoolean LOGGED = new AtomicBoolean();

    private RepulsorOwnBlock() {}

    /** Pure: whether the push is skipped: the fix on and the mob in the block the push is measured from. */
    public static boolean skips(boolean enabled, BlockPos wearer, BlockPos mob) {
        return enabled && wearer.equals(mob);
    }

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_REPULSOR_SKIPS_OWN_BLOCK.get();
    }

    /** Head of the module's {@code push}: true when this entity is not pushed. */
    public static boolean skip(Entity entity, BlockPos wearer) {
        if (!skips(enabled(), wearer, entity.blockPosition())) {
            return false;
        }
        SKIPPED.increment();
        if (LOGGED.compareAndSet(false, true)) {
            Fixes.LOGGER.debug("BSP-Mod Fixes F-56: the Mob Repulsor left {} in the wearer's own block at {} alone", entity.getType(), wearer.toShortString());
        }
        return true;
    }

    /** How many pushes were skipped so far (both sides in single player). */
    public static long skipped() {
        return SKIPPED.sum();
    }
}
