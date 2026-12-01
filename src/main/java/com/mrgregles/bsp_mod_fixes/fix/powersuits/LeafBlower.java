package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import lehjr.numina.common.energy.ElectricItemUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.LongAdder;

/**
 * F-67 (Modular Powersuits 2.3.13): the Leaf Blower works. Its {@code useBlower} is a constant true: a right click answers
 * "success", changes no block and charges nothing, while the module carries a radius (1 to 16) and a price (500 to
 * 10,000 FE). Mod at fault: Modular Powersuits.
 *
 * <p>The fix ({@code PowersuitsLeafBlowerMixin}) answers {@code useBlower} from {@link #blow}: on the server, with the
 * energy for the price and not more often than every {@link #COOLDOWN_TICKS} ticks a player, the blocks within the radius
 * that a leaf blower clears ({@link #clears}) are tried nearest first, up to {@code leafBlowerMaxBlocks} of them, each one
 * through the check a player's own break passes (asked whatever F-54's switch says: this is a break this mod makes) and
 * dropping what it drops when broken by hand. A block that is refused counts as tried, and a use that tried at least one
 * block costs the price, so a blower held down in someone else's claim asks for a bounded number of blocks and pays each
 * time. Positions in chunks that are not loaded are not looked at. Switch {@code [powersuits] leafBlowerWorks}.
 */
public final class LeafBlower {
    public static final String ID = "F-67";
    public static final String WHAT = "the Leaf Blower works: a right click clears grown leaves, snow layers and small plants within its radius for its price (its code was a constant \"done\")";
    public static final String TARGET = "Modular Powersuits 2.3.13";

    /** The module's radius property ends at 16. */
    public static final int MAX_RADIUS = 16;
    /** The least time between two uses by one player, in game ticks. */
    public static final long COOLDOWN_TICKS = 10;
    /** Where a player's last use is kept (the player's own data, not saved across a respawn). */
    public static final String LAST_USE = "bsp_mod_fixes_leafBlowerUse";

    private static final LongAdder CLEARED = new LongAdder();

    private LeafBlower() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_LEAF_BLOWER_WORKS.get();
    }

    /** The most blocks one use clears. */
    public static int maxBlocks() {
        return FixesConfig.SPEC.isLoaded() ? FixesConfig.PS_LEAF_BLOWER_MAX_BLOCKS.get() : 64;
    }

    /**
     * Whether the blower clears this block: leaves that grew (not ones a player placed, which never decay), a snow layer, and
     * the small plants a tree may grow through or a flower. Nothing that holds a fluid.
     */
    public static boolean clears(BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }
        if (state.is(BlockTags.LEAVES)) {
            return !(state.hasProperty(LeavesBlock.PERSISTENT) && state.getValue(LeavesBlock.PERSISTENT));
        }
        return state.is(Blocks.SNOW) || state.is(BlockTags.REPLACEABLE_BY_TREES) || state.is(BlockTags.SMALL_FLOWERS) || state.is(BlockTags.TALL_FLOWERS);
    }

    /** Pure: the radius used, from the module's property. */
    public static int radius(int property) {
        return Math.max(1, Math.min(property, MAX_RADIUS));
    }

    /** Pure: whether a player whose last use was at {@code last} (null: never) may use the blower at {@code now}. */
    public static boolean ready(long now, Long last) {
        return last == null || now < last || now - last >= COOLDOWN_TICKS;
    }

    /** The module's {@code useBlower}: true when the click did something. */
    public static boolean blow(int radiusProperty, Player player, Level level, BlockPos origin, int price) {
        if (level.isClientSide) {
            return true;
        }
        if (ElectricItemUtils.getPlayerEnergy(player) < price) {
            return false;
        }
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        if (!ready(now, data.contains(LAST_USE) ? data.getLong(LAST_USE) : null)) {
            return false;
        }
        data.putLong(LAST_USE, now);
        int radius = radius(radiusProperty);
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-radius, -radius, -radius), origin.offset(radius, radius, radius))) {
            if (level.isLoaded(pos) && clears(level.getBlockState(pos))) {
                found.add(pos.immutable());
            }
        }
        found.sort(Comparator.comparingDouble(pos -> pos.distSqr(origin)));
        int max = maxBlocks();
        int tried = 0;
        int cleared = 0;
        for (BlockPos pos : found) {
            if (tried >= max) {
                break;
            }
            tried++;
            if (ProtectedBlocks.mayBreakOwn(player, pos) && level.destroyBlock(pos, true, player)) {
                cleared++;
            }
        }
        if (tried > 0) {
            ElectricItemUtils.drainPlayerEnergy(player, price);
            CLEARED.add(cleared);
        }
        return tried > 0;
    }

    /** How many blocks the blower cleared so far. */
    public static long cleared() {
        return CLEARED.sum();
    }
}
