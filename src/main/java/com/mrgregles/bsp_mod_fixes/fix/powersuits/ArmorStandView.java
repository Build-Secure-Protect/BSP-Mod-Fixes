package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * F-65 (Numina 2.3.13): the armor stand screen is a live view of the stand. Numina's {@code ArmorStandMenu} copies the
 * stand's six items into a container of its own when it opens and never looks at the stand again; each stand slot's
 * {@code set} puts a <i>copy</i> on the stand and keeps the original in that container; {@code stillValid} is a constant
 * true. So a second viewer's screen keeps showing, and hands out, an item the first viewer has taken back; a viewer takes
 * from the screen what the destroyed stand has already dropped; and of two viewers placing into one slot, one loses the item.
 * Mod at fault: Numina.
 *
 * <p>The fix ({@code NuminaArmorStandSlotMixin}, {@code NuminaArmorStandMenuMixin}): the six stand slots read, take from and
 * write the stand's own equipment ({@link #item}, {@link #take}, {@link #put}); the menu's own container is emptied when the
 * menu is built, so nothing is left in it to hand out; and the menu is valid only while the stand exists within
 * {@link #REACH} blocks ({@link #valid}). An item put on a stand that is gone is dropped where the stand stood. A slot finds
 * its stand through the container it was built on ({@link #bind}, {@link #stand}; the slot classes are anonymous, and the
 * mixin tooling cannot read their captured stand). Switch {@code [powersuits] armorStandLiveView}.
 */
public final class ArmorStandView {
    public static final String ID = "F-65";
    public static final String WHAT = "the armor stand screen shows and edits what the stand wears now and closes when the stand is gone or out of reach (its private copy let two viewers take the same item, and a viewer take what a destroyed stand had dropped)";
    public static final String TARGET = "Numina 2.3.13";

    /** How far from the stand its screen stays open, in blocks (Minecraft's own reach for a container). */
    public static final double REACH = 8.0;

    /** The equipment slot behind each index of the menu's container, in the order Numina's constructor fills it. */
    private static final EquipmentSlot[] BY_INDEX = {
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};

    private static final LongAdder SAVED = new LongAdder();
    /** Each open menu's container to its stand; an entry goes when its menu, and so its container, is collected. */
    private static final Map<Container, ArmorStand> STANDS = Collections.synchronizedMap(new WeakHashMap<>());

    private ArmorStandView() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_ARMOR_STAND_LIVE_VIEW.get();
    }

    /** Pure: the equipment slot a stand slot of the menu stands for, by its container index; null for any other index. */
    public static EquipmentSlot slot(int containerIndex) {
        return containerIndex >= 0 && containerIndex < BY_INDEX.length ? BY_INDEX[containerIndex] : null;
    }

    /**
     * The menu's constructor: with the fix on, the menu's container stands for this stand for as long as the menu lives and
     * is emptied. The switch is read here once: a menu opened as a live view stays one, and one opened as Numina's snapshot
     * stays that, whatever the config becomes while it is open. True when the menu is a live view.
     */
    public static boolean bind(Container container, ArmorStand stand) {
        if (!enabled()) {
            return false;
        }
        STANDS.put(container, stand);
        container.clearContent();
        return true;
    }

    /** Whether a menu with this container was opened as a live view. */
    public static boolean bound(Container container) {
        return STANDS.containsKey(container);
    }

    /** The stand a stand slot serves, by the container the slot was built on; null when its menu is not a live view. */
    public static ArmorStand stand(Container container, int containerIndex) {
        return slot(containerIndex) != null ? STANDS.get(container) : null;
    }

    /** What the stand wears in that slot now; nothing once the stand is gone. */
    public static ItemStack item(ArmorStand stand, int containerIndex) {
        return stand.isRemoved() ? ItemStack.EMPTY : stand.getItemBySlot(slot(containerIndex));
    }

    /** Takes up to {@code amount} of what the stand wears in that slot, off the stand itself. */
    public static ItemStack take(ArmorStand stand, int containerIndex, int amount) {
        if (stand.isRemoved() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        EquipmentSlot slot = slot(containerIndex);
        ItemStack worn = stand.getItemBySlot(slot);
        ItemStack taken = worn.split(amount);
        if (worn.isEmpty()) {
            stand.setItemSlot(slot, ItemStack.EMPTY);
        }
        return taken;
    }

    /** Puts the stack itself (no copy) on the stand; on a stand that is gone it is dropped where the stand stood. */
    public static void put(ArmorStand stand, int containerIndex, ItemStack stack) {
        if (stand.isRemoved()) {
            if (!stack.isEmpty() && !stand.level().isClientSide) {
                stand.spawnAtLocation(stack);
                SAVED.increment();
            }
            return;
        }
        stand.setItemSlot(slot(containerIndex), stack);
    }

    /** Pure: the menu's validity from the facts. */
    public static boolean valid(boolean standGone, boolean sameLevel, double distanceSquared) {
        return !standGone && sameLevel && distanceSquared <= REACH * REACH;
    }

    /** Whether the stand's screen may stay open for this player. */
    public static boolean valid(ArmorStand stand, Player player) {
        return valid(stand.isRemoved(), stand.level() == player.level(), player.distanceToSqr(stand));
    }

    /** How many items put on a stand that was gone were dropped instead of lost. */
    public static long saved() {
        return SAVED.sum();
    }
}
