package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.concurrent.atomic.LongAdder;

/**
 * F-70 (Modular Powersuits 2.3.13): the Sprint Assist's speed bonus ends when its reason does. The module writes its bonus
 * as an attribute modifier onto its own stack in a tick in which the wearer moved and the suit had the energy, and "takes
 * it back" by calling the same writer with the amount 0, which changes nothing (the writer removes an entry only in a call
 * that also updated one). The bonus of the last moving tick stayed while standing still, while flying or riding and with an
 * empty battery, until the module was switched off. Mod at fault: Modular Powersuits.
 *
 * <p>The fix ({@code PowersuitsSprintAssistMixin}): the module's inactive tick really removes the modifier
 * ({@link #remove}), and the active tick, which always ends by calling the inactive one, skips that call when it has just
 * granted the bonus or did so within the last {@link #GRACE_TICKS} ticks ({@link #keeps}). The grace is there because the
 * server sees a player's movement only in the ticks a movement packet arrived in: a tick without one must not strip the
 * bonus that the next tick would write again under a new id (the leggings' data would change twice, and the wearer's speed
 * with it). Switch {@code [powersuits] sprintBonusOnlyWhileMoving}.
 */
public final class SprintBonus {
    public static final String ID = "F-70";
    public static final String WHAT = "the Sprint Assist's speed bonus is taken back when the wearer stands still, flies, rides or has no energy for it (Powersuits' removal call changed nothing)";
    public static final String TARGET = "Modular Powersuits 2.3.13";

    /** How many ticks without a grant the bonus outlives its last grant. */
    public static final int GRACE_TICKS = 5;
    /** Where the count of ticks since a player's last grant is kept (the player's own data, each side its own). */
    public static final String IDLE = "bsp_mod_fixes_sprintIdle";

    private static final String LIST = "AttributeModifiers";
    private static final LongAdder REMOVED = new LongAdder();

    private SprintBonus() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_SPRINT_BONUS_ONLY_WHILE_MOVING.get();
    }

    /** Pure: whether the active tick keeps the bonus, that is leaves out its closing call of the inactive tick. */
    public static boolean keeps(boolean enabled, boolean grantedThisTick, int ticksSinceTheLastGrant) {
        return enabled && (grantedThisTick || ticksSinceTheLastGrant <= GRACE_TICKS);
    }

    /** The end of the module's active tick for this player: counts the ticks since its last grant and answers {@link #keeps}. */
    public static boolean keeps(Player player, boolean grantedThisTick) {
        if (!enabled()) {
            return false;
        }
        CompoundTag data = player.getPersistentData();
        int idle = grantedThisTick ? 0 : Math.min(data.getInt(IDLE) + 1, GRACE_TICKS + 1);
        data.putInt(IDLE, idle);
        return keeps(true, grantedThisTick, idle);
    }

    /** The name Powersuits gives its modifier. */
    public static String modifierName() {
        return Attributes.MOVEMENT_SPEED.getDescriptionId();
    }

    /** Takes Powersuits' movement modifier off the module's stack; true when one was there. */
    public static boolean remove(ItemStack moduleStack) {
        CompoundTag tag = moduleStack.getTag();
        if (tag == null || !tag.contains(LIST, Tag.TAG_LIST)) {
            return false;
        }
        ListTag list = tag.getList(LIST, Tag.TAG_COMPOUND);
        String name = modifierName();
        boolean removed = list.removeIf(entry -> entry instanceof CompoundTag modifier && name.equals(modifier.getString("Name")));
        if (list.isEmpty()) {
            tag.remove(LIST);
        }
        if (removed) {
            REMOVED.increment();
        }
        return removed;
    }

    /** How often a bonus was taken back so far. */
    public static long removed() {
        return REMOVED.sum();
    }
}
