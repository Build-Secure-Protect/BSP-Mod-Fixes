package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import com.mrgregles.bsp_mod_fixes.fix.Fixes;
import lehjr.numina.common.item.ItemUtils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.concurrent.atomic.LongAdder;

/**
 * F-58 (Numina 2.3.13): a mode change does nothing for an item that has no mode. Numina's
 * {@code ItemUtils.setModeAndSwapIfNeeded(player, mode)}, which its mode-change packet handler calls on the server for
 * whatever the sender holds and its client handler calls again on the echo, starts from an empty stack, fills it in when the
 * held item is a mode-changing modular item (the Power Fist) or an item standing in for one of its modules, and then writes
 * it into the selected hotbar slot whatever happened: with any other item in hand the slot is set to empty and the item is
 * gone (five diamonds in MF-51's measurement). Mod at fault: Numina.
 *
 * The same happens to an item that could stand in for a fist module (the pack's {@code externalToolItems}: AE2's certus
 * quartz wrench and entropy manipulator) but stores no fist: its host stack is empty, and the empty stack is written.
 *
 * <p>The fix ({@code NuminaModeChangeMixin}) cancels the method at its head unless the selected stack is a mode-changing
 * modular item or a foreign item that really stores one ({@link #changes}), asked through Numina's own lookup for the player
 * ({@code ItemUtils.getModeChangingModularItemCapability(Player)}, the test its client makes before it sends the packet). One WARN naming the player, throttled: a stock client only
 * sends the packet with a fist in hand, so on the server this is a late packet after a hotbar scroll or a modified client.
 * Switch {@code [powersuits] modeChangeNeedsModeItem}.
 */
public final class ModeChangeGuard {
    public static final String ID = "F-58";
    public static final String WHAT = "a mode-change request does nothing unless the held item is a Power Fist or an item that stores one while standing in for its module (Numina emptied the hand of anything else)";
    public static final String TARGET = "Numina 2.3.13";

    private static final LongAdder REFUSED = new LongAdder();

    private ModeChangeGuard() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_MODE_CHANGE_NEEDS_MODE_ITEM.get();
    }

    /**
     * Pure: whether a mode change has anything to act on: a mode-changing modular item in hand, or a foreign item in hand
     * that really stores one. A foreign item that only could stand in for a module, and stores no fist, has nothing.
     */
    public static boolean changes(boolean modeChangingItem, boolean foreignItemStoringOne) {
        return modeChangingItem || foreignItemStoringOne;
    }

    /** Head of Numina's method: true when the call is dropped. */
    public static boolean refuses(Player player) {
        if (!enabled()) {
            return false;
        }
        ItemStack selected = player.getInventory().getSelected();
        boolean modeChangingItem = ItemUtils.getModeChangingModularItemCapability(selected).isPresent();
        // Numina's own lookup for the player: the held fist, or the fist a held foreign item stores
        boolean foreignItemStoringOne = !modeChangingItem && ItemUtils.getModeChangingModularItemCapability(player).isPresent();
        if (changes(modeChangingItem, foreignItemStoringOne)) {
            return false;
        }
        REFUSED.increment();
        if (!player.level().isClientSide && !selected.isEmpty()) {
            Fixes.warnThrottled(ID + "|" + player.getScoreboardName(),
                    "BSP-Mod Fixes F-58: dropped a mode-change request from {} holding {} (Numina would have emptied the hand)", player.getScoreboardName(), selected);
        }
        return true;
    }

    /** How many calls were dropped so far (both sides in single player). */
    public static long refused() {
        return REFUSED.sum();
    }
}
