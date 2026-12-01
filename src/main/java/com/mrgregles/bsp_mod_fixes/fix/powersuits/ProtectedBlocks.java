package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import com.mrgregles.bsp_mod_fixes.fix.Fixes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.level.BlockEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.LongAdder;

/**
 * F-54 (Modular Powersuits 2.3.13): the blocks Powersuits breaks or places beyond the one the player acts on are asked for
 * as Minecraft and Forge ask for a player's own. The Vein Miner, the Selective Miner and the Tunnel Bore hook the fist's
 * {@code onBlockStartBreak}: the block the player mines has passed Forge's break event by then, and every further block is
 * removed with {@code Block.dropResources} and {@code Level.destroyBlock}, which fire no event and check nothing, so a claim
 * or region protection never sees them and the Tunnel Bore takes an unbreakable neighbour that is in a mineable tag. The Blade
 * Launcher's blade breaks a shearable block with {@code Level.destroyBlock}; the Lux Capacitor's projectile places its light
 * block with {@code setBlockAndUpdate} up to forty blocks from the player. Mod at fault: Modular Powersuits.
 *
 * <p>The break check ({@link #mayBreak}), server side, per extra block, in this order: the world's own interaction rule
 * ({@code Level.mayInteract}: spawn protection, the world border); not an unbreakable block unless the player is in creative;
 * the game mode's restriction ({@code Player.blockActionRestricted}: adventure, spectator) and the held item's
 * {@code canAttackBlock}; and Forge's {@code BlockEvent.BreakEvent}, posted for that player and block, which protection mods
 * cancel. The event is posted directly and not through {@code ForgeHooks.onBlockBreakEvent}: that hook first tells the client
 * the block is gone, which is right for the one block a player's own break is about to remove and wrong for a block that may
 * be left standing. The block the player mined is not asked for again. Decisions are remembered for the length of one
 * {@code onBlockStartBreak} ({@link #begin}, {@link #end}; a scope left behind by an exception is dropped when the game time
 * has moved on), so a block offered to several breaking modules is asked for once. A projectile's break is asked for afresh,
 * by its owner when that is a player in the level, and refused otherwise.
 *
 * <p>The place check ({@link #startPlacing}, {@link #finishPlacing}) follows Forge's own item placement: before Powersuits
 * places, the owner, the world's interaction rule and the owner's right to use an item there are asked; then the level
 * captures block snapshots while Powersuits places (no neighbour is told yet), Forge's {@code BlockEvent.EntityPlaceEvent}
 * is fired for the owner, and the placement is either put back or completed with the neighbour updates it held back.
 *
 * <p>Every refused block is sent to the clients again (the blade's cut runs on the client too, where the answer is not
 * known). Not done here: the experience the extra blocks never drop, and the energy a vein miner has already charged for a
 * block that is then refused. Switch {@code [powersuits] protectExtraBlocks}.
 */
public final class ProtectedBlocks {
    public static final String ID = "F-54";
    public static final String WHAT = "the extra blocks of the Vein Miner, the Selective Miner and the Tunnel Bore, the leaves the Blade Launcher cuts and the light block the Lux Capacitor places pass the break or place check a player's own block passes, and a refused block is skipped (Powersuits removed and placed them directly, past any claim or region protection)";
    public static final String TARGET = "Modular Powersuits 2.3.13";

    /** One {@code onBlockStartBreak} in progress on this thread: the block the player mined, and what was decided so far. */
    private static final class Scope {
        final BlockPos origin;
        final Level level;
        final long gameTime;
        final Scope outer;
        final Map<BlockPos, Boolean> decided = new HashMap<>();

        Scope(BlockPos origin, Level level, Scope outer) {
            this.origin = origin;
            this.level = level;
            this.gameTime = level.getGameTime();
            this.outer = outer;
        }

        boolean current(Level now) {
            return level == now && gameTime == now.getGameTime();
        }
    }

    private static final ThreadLocal<Scope> SCOPE = new ThreadLocal<>();
    private static final LongAdder ASKED = new LongAdder();
    private static final LongAdder REFUSED = new LongAdder();
    private static final AtomicBoolean LOGGED = new AtomicBoolean();

    private ProtectedBlocks() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_PROTECT_EXTRA_BLOCKS.get();
    }

    /**
     * Pure: whether an extra block may be broken, from the facts: the fix on, the side, whether it is the block the player
     * mined (already asked for by Minecraft), the world's interaction rule, the block's hardness, creative mode, the game
     * mode's or held item's restriction, and whether the break event was cancelled. The event is the last fact asked for, so
     * it is only needed when the others pass.
     */
    public static boolean decide(boolean enabled, boolean clientSide, boolean isOrigin, boolean mayInteract,
                                 boolean unbreakable, boolean creative, boolean restricted, boolean eventCancelled) {
        if (!enabled || clientSide || isOrigin) {
            return true;
        }
        return mayInteract && (!unbreakable || creative) && !restricted && !eventCancelled;
    }

    /** Head of a mining enhancement's {@code onBlockStartBreak}: the block the player is breaking. */
    public static void begin(BlockPos origin, Player player) {
        Scope outer = SCOPE.get();
        if (outer != null && !outer.current(player.level())) {
            outer = null; // left behind by an exception in an earlier tick
        }
        SCOPE.set(new Scope(origin.immutable(), player.level(), outer));
    }

    /** Every return of that method: back to the scope it was entered from, if any. */
    public static void end() {
        Scope scope = SCOPE.get();
        if (scope == null || scope.outer == null) {
            SCOPE.remove();
        } else {
            SCOPE.set(scope.outer);
        }
    }

    /** Whether the player may break this extra block; asked once per block within one {@code onBlockStartBreak}. */
    public static boolean mayBreak(Player player, BlockPos pos) {
        Level level = player.level();
        if (!enabled() || level.isClientSide || !(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
            return true;
        }
        Scope scope = SCOPE.get();
        if (scope != null && !scope.current(level)) {
            SCOPE.remove();
            scope = null;
        }
        if (scope != null && scope.origin.equals(pos)) {
            return true;
        }
        if (scope != null) {
            Boolean known = scope.decided.get(pos);
            if (known != null) {
                return known;
            }
        }
        boolean allowed = ask(serverLevel, serverPlayer, pos);
        if (scope != null) {
            scope.decided.put(pos.immutable(), allowed);
        }
        return allowed;
    }

    /**
     * The same check for a break that this mod itself makes (F-67's Leaf Blower): asked every time, whatever this fix's
     * switch says, since no shipped behaviour is being kept there. True on the client.
     */
    public static boolean mayBreakOwn(Player player, BlockPos pos) {
        if (!(player instanceof ServerPlayer serverPlayer) || !(player.level() instanceof ServerLevel serverLevel)) {
            return true;
        }
        return ask(serverLevel, serverPlayer, pos);
    }

    /** The positions of {@code positions} the player may break, in order; the same list when none is refused. */
    public static List<BlockPos> allowed(List<BlockPos> positions, Player player) {
        if (positions == null || positions.isEmpty() || !enabled() || player.level().isClientSide) {
            return positions;
        }
        List<BlockPos> kept = null;
        for (int i = 0; i < positions.size(); i++) {
            BlockPos pos = positions.get(i);
            if (mayBreak(player, pos)) {
                if (kept != null) {
                    kept.add(pos);
                }
            } else if (kept == null) {
                kept = new ArrayList<>(positions.subList(0, i));
            }
        }
        return kept == null ? positions : kept;
    }

    /** A projectile's break: by its owner when the owner is a player in this level, never otherwise; asked afresh each time. */
    public static boolean mayBreakFor(Entity owner, Level level, BlockPos pos) {
        if (!enabled() || level.isClientSide) {
            return true;
        }
        if (!(owner instanceof ServerPlayer player) || player.level() != level) {
            refused(level, pos, "its owner is not in the level");
            return false;
        }
        return ask(player.serverLevel(), player, pos);
    }

    private static boolean ask(ServerLevel level, ServerPlayer player, BlockPos pos) {
        ASKED.increment();
        BlockState state = level.getBlockState(pos);
        boolean mayInteract = level.mayInteract(player, pos);
        boolean unbreakable = state.getDestroySpeed(level, pos) < 0.0f;
        boolean creative = player.isCreative();
        ItemStack held = player.getMainHandItem();
        boolean restricted = player.blockActionRestricted(level, pos, player.gameMode.getGameModeForPlayer())
                || (!held.isEmpty() && !held.getItem().canAttackBlock(state, level, pos, player));
        // the event is asked last and only when the rest passes: it is what protection mods listen to
        boolean eventCancelled = false;
        if (mayInteract && (!unbreakable || creative) && !restricted) {
            eventCancelled = MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player));
        }
        boolean allowed = decide(true, false, false, mayInteract, unbreakable, creative, restricted, eventCancelled);
        if (!allowed) {
            refused(level, pos, !mayInteract ? "the world's interaction rule" : unbreakable && !creative ? "an unbreakable block"
                    : restricted ? "the player's game mode or held item" : "the break event was cancelled");
        }
        return allowed;
    }

    /**
     * Before Powersuits places a block for a projectile: whether it may try at all. False (nothing is placed) when the owner
     * is not a player in the level, the world's interaction rule refuses, or the owner may not use an item there (adventure
     * mode). True on the client and with the fix off.
     */
    public static boolean startPlacing(Entity owner, Level level, BlockPos pos, Direction face) {
        if (!enabled() || level.isClientSide) {
            return true;
        }
        ASKED.increment();
        String reason = !(owner instanceof ServerPlayer player) || player.level() != level ? "its owner is not in the level"
                : !level.mayInteract(player, pos) ? "the world's interaction rule"
                : !player.mayUseItemAt(pos, face, player.getMainHandItem()) ? "the player's game mode" : null;
        if (reason != null) {
            refused(level, pos, reason);
            return false;
        }
        return true;
    }

    /**
     * Turns the level's block snapshot capture on for Powersuits' placement, as Forge does around an item's placement: the
     * block is set, no neighbour is told. False when the fix is off, on the client, or a capture is already running (then the
     * outer placement's owner decides and nothing is done here).
     */
    public static boolean capture(Level level) {
        if (!enabled() || level.isClientSide || level.captureBlockSnapshots) {
            return false;
        }
        level.captureBlockSnapshots = true;
        return true;
    }

    /**
     * After Powersuits' placement under {@link #capture}: ends the capture and decides. A placement Powersuits itself gave up
     * on is put back. Otherwise Forge's place event is fired for the owner: cancelled, everything captured is put back and
     * the answer is false; allowed, the held-back updates are made, as Forge makes them, and the answer is true.
     */
    public static boolean finishPlacing(Entity owner, Level level, boolean placed, Direction face) {
        List<BlockSnapshot> captured = new ArrayList<>(level.capturedBlockSnapshots);
        level.capturedBlockSnapshots.clear();
        level.captureBlockSnapshots = false;
        if (captured.isEmpty()) {
            return placed;
        }
        boolean keep = placed && !ForgeEventFactory.onBlockPlace(owner, captured.get(0), face);
        if (!keep) {
            for (int i = captured.size() - 1; i >= 0; i--) {
                level.restoringBlockSnapshots = true;
                captured.get(i).restore(true, false);
                level.restoringBlockSnapshots = false;
            }
            if (placed) {
                refused(level, captured.get(0).getPos(), "the place event was cancelled");
            }
            return false;
        }
        for (BlockSnapshot snapshot : captured) {
            BlockPos pos = snapshot.getPos();
            BlockState before = snapshot.getReplacedBlock();
            BlockState now = level.getBlockState(pos);
            now.onPlace(level, pos, before, false);
            level.markAndNotifyBlock(pos, level.getChunkAt(pos), before, now, snapshot.getFlag(), 512);
        }
        return true;
    }

    private static void refused(Level level, BlockPos pos, String reason) {
        REFUSED.increment();
        // the blade's cut runs on the client too, which cannot know the answer: the block is sent again
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.getChunkSource().blockChanged(pos);
        }
        if (LOGGED.compareAndSet(false, true)) {
            Fixes.LOGGER.info("BSP-Mod Fixes F-54: a Powersuits block at {} in {} was left alone ({}); further ones are counted, not logged",
                    pos.toShortString(), level.dimension().location(), reason);
        } else {
            Fixes.LOGGER.debug("BSP-Mod Fixes F-54: block at {} in {} left alone ({})", pos.toShortString(), level.dimension().location(), reason);
        }
    }

    /** How many blocks were asked for so far. */
    public static long asked() {
        return ASKED.sum();
    }

    /** How many were refused so far. */
    public static long refusedCount() {
        return REFUSED.sum();
    }
}
