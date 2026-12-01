package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * F-71 (Modular Powersuits 2.3.13): the Selective Miner keeps its limit. The module collects matching blocks in passes and
 * does not hold the list to its {@code selMinerLimit} (1 to 60) within them: measured in one material, it took 125 blocks
 * at every setting, and charged for 125. Mod at fault: Modular Powersuits.
 *
 * <p>The fix ({@code PowersuitsSelectiveMinerMixin}) cuts the finished list down to the limit before the module charges
 * for it and removes it: the block the player broke first, then the nearest ({@link #limited}). Switch
 * {@code [powersuits] selectiveMinerKeepsItsLimit}.
 */
public final class SelectiveLimit {
    public static final String ID = "F-71";
    public static final String WHAT = "the Selective Miner stops at its limit, the block the player broke included, and charges for those blocks only (it took 125 at every setting)";
    public static final String TARGET = "Modular Powersuits 2.3.13";

    private SelectiveLimit() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_SELECTIVE_MINER_KEEPS_ITS_LIMIT.get();
    }

    /** Pure: at most {@code limit} of the positions (never fewer than one), the nearest to {@code origin} first. */
    public static List<BlockPos> nearest(List<BlockPos> positions, int limit, BlockPos origin) {
        int keep = Math.max(1, limit);
        if (positions.size() <= keep) {
            return positions;
        }
        List<BlockPos> sorted = new ArrayList<>(positions);
        sorted.sort(Comparator.comparingDouble(pos -> pos.distSqr(origin)));
        return new ArrayList<>(sorted.subList(0, keep));
    }

    /** The module's finished list, cut to its limit when the fix is on. */
    public static NonNullList<BlockPos> limited(NonNullList<BlockPos> positions, double limitProperty, BlockPos origin) {
        if (!enabled() || positions == null) {
            return positions;
        }
        List<BlockPos> kept = nearest(positions, (int) limitProperty, origin);
        if (kept == positions) {
            return positions;
        }
        NonNullList<BlockPos> out = NonNullList.create();
        out.addAll(kept);
        return out;
    }
}
