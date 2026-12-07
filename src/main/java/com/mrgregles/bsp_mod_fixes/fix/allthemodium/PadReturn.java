package com.mrgregles.bsp_mod_fixes.fix.allthemodium;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.concurrent.atomic.LongAdder;

/**
 * F-78 (AllTheModium 2.5.8, server side): a teleport pad a player placed gives itself back when it is broken. AllTheModium
 * registers its teleport pad with {@code noLootTable()}, so a broken pad drops nothing. That is on purpose: a teleport that
 * finds no pad at its destination sets a new one there ({@code TeleportPad.teleport}, {@code setBlockAndUpdate}), so if pads
 * dropped, a trip could hand the player one more. Not a fault; the owner's wish (D229) is that a player gets back the pad they put down.
 *
 * <p>The fix ({@code AllthemodiumTeleportPadMixin}) gives the pad block three methods it lacks. {@link #placed}, from
 * {@code setPlacedBy}, which is called when a block is placed from an item, when a player did it: the position is remembered
 * ({@link PlacedPads}, saved per dimension). {@link #removed}, from {@code onRemove}, when the pad is replaced by another
 * block: a remembered position is forgotten and, unless a piston is carrying the pad away, one pad item is dropped. (A
 * player's break removes the block before it builds any loot, so the drop is made here.) {@link #breaking}, from
 * {@code playerWillDestroy}: a creative player's break forgets the position first, so nothing drops. A pad a teleport made
 * is never remembered and drops nothing, as shipped: no pad is made from nothing. Pads standing before this fix are not
 * remembered; a pad pushed by a piston is forgotten; a pad a machine placed with no player behind it is not remembered. Switch {@code [allthemodium] teleportPadGivesItselfBack}.
 */
public final class PadReturn {
    public static final String ID = "F-78";
    public static final String WHAT = "a teleport pad that a player placed drops itself when broken; a pad a teleport made still drops nothing, so none is duplicated (AllTheModium gives the pad no drop at all)";
    public static final String TARGET = AtmGate.TARGET;

    private static final LongAdder RETURNED = new LongAdder();

    private PadReturn() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.ATM_PAD_GIVES_ITSELF_BACK.get();
    }

    /** Pure: whether a removed pad drops itself. */
    public static boolean drops(boolean enabled, boolean remembered, boolean movedByPiston) {
        return enabled && remembered && !movedByPiston;
    }

    /** The pad's {@code setPlacedBy}: a player (or a machine acting as one) put it down from an item. */
    public static void placed(Level level, BlockPos pos, LivingEntity placer) {
        if (level instanceof ServerLevel serverLevel && placer instanceof Player) {
            PlacedPads.of(serverLevel).add(pos);
        }
    }

    /** The pad's {@code playerWillDestroy}: a creative player's break gives nothing back. */
    public static void breaking(Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel serverLevel && player.isCreative()) {
            PlacedPads.of(serverLevel).remove(pos);
        }
    }

    /** The pad's {@code onRemove}, when another block takes its place. */
    public static void removed(Level level, BlockPos pos, BlockState pad, boolean movedByPiston) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        boolean remembered = PlacedPads.of(serverLevel).remove(pos);
        if (drops(enabled(), remembered, movedByPiston)) {
            Block.popResource(serverLevel, pos, new ItemStack(pad.getBlock()));
            RETURNED.increment();
        }
    }

    /** How many pads were given back so far. */
    public static long returned() {
        return RETURNED.sum();
    }
}
