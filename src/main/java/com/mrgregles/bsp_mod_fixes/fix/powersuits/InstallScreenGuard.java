package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import com.mrgregles.bsp_mod_fixes.fix.Fixes;
import lehjr.numina.common.capabilities.inventory.modularitem.IModularItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

import java.util.concurrent.atomic.LongAdder;

/**
 * F-53 (Modular Powersuits 2.3.13): the Install/Salvage screen no longer duplicates or loses modules. Its menu
 * ({@code InstallSalvageMenu}) ties its module slots to the item in the edited equipment slot once, when it is built, and
 * locks only the selected hotbar slot against pick-up; its {@code stillValid} answers true whatever happens and it does not
 * override {@code clicked}. Minecraft's number-key swap takes the hotbar stack straight from the inventory without asking that
 * slot, so pressed over another slot it moves the item being edited; picked up and put down there (a split, so a new stack
 * object with its own copy of the modules) the inventory holds a copy while the screen's slots still edit the old object. A
 * salvage then hands out a module the copy keeps, a charged battery included; an install puts a module into the dead object.
 * Mod at fault: Modular Powersuits.
 *
 * <p>Three rules. Through {@code PowersuitsInstallMenuMixin}: a click that would move the item being edited is refused on
 * both sides ({@link #movesEditedItem}: a swap whose button names the edited item's own inventory slot: the selected hotbar
 * slot for the main hand, 40 for the off hand, 36 to 39 for a worn piece, which Minecraft 1.20.1's swap reaches too since it
 * has no range test on the button); and on the server the screen is valid only while the stack it was built for is still in
 * its equipment slot, the same object and not empty ({@link #stillEditing}), so after any other way out of the slot (a drop,
 * an off-hand swap, another mod) Minecraft's click handler refuses the next click and the player's tick closes the screen. A
 * screen opened for a slot with no modular item has nothing bound and is left alone. Through {@code NuminaModularItemMixin},
 * for every caller and not only Minecraft's click packet (EMI's fill-recipe packet and Inventory Sorter's work on the open
 * menu's slots without asking the menu whether it is valid): a modular item's module handler whose own stack is empty
 * ({@link #dead}; a stack-size-one item that was split, dropped or swapped away leaves exactly that behind) gives nothing,
 * takes nothing and accepts nothing, so there is no module to take from the object the copy left behind.
 * Switch {@code [powersuits] guardInstallScreen}.
 */
public final class InstallScreenGuard {
    public static final String ID = "F-53";
    public static final String WHAT = "the Install/Salvage screen refuses a click that would move the item it is editing and stops working once that item has left its slot, and a module handler whose own item is gone gives and takes nothing, so a module can no longer be salvaged from an item that keeps it (Powersuits' screen went on editing the old object after a number-key swap, which duplicated any module, charged batteries included)";
    public static final String TARGET = "Modular Powersuits 2.3.13";

    /** The inventory index of the off-hand slot, as Minecraft's swap click names it. */
    public static final int OFFHAND_BUTTON = 40;

    private static final LongAdder REFUSED = new LongAdder();
    private static final LongAdder CLOSED = new LongAdder();
    private static final LongAdder DEAD = new LongAdder();

    private InstallScreenGuard() {}

    /** The switch; on while the server config is not loaded (the title screen, a client before login). */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_GUARD_INSTALL_SCREEN.get();
    }

    /** The inventory index of the first armor slot (the feet); the other three follow by {@link EquipmentSlot#getIndex()}. */
    public static final int ARMOR_BUTTON = 36;

    /**
     * Pure: the inventory index a swap click's button must name to move the edited item: the selected hotbar slot for the main
     * hand, 40 for the off hand, 36 to 39 for a worn piece (feet to head).
     */
    public static int editedInventoryIndex(EquipmentSlot slot, int selectedHotbar) {
        return slot == EquipmentSlot.MAINHAND ? selectedHotbar : slot == EquipmentSlot.OFFHAND ? OFFHAND_BUTTON : ARMOR_BUTTON + slot.getIndex();
    }

    /** Pure: whether this click would move the item being edited out from under the screen. */
    public static boolean movesEditedItem(ClickType type, int button, EquipmentSlot slot, int selectedHotbar) {
        int index = editedInventoryIndex(slot, selectedHotbar);
        return type == ClickType.SWAP && index >= 0 && button == index;
    }

    /** Pure: whether the screen still edits what is in the slot: the very stack it was built for, and not emptied by a split. */
    public static boolean stillEditing(ItemStack bound, ItemStack inSlotNow) {
        return bound == inSlotNow && !bound.isEmpty();
    }

    /** At the menu's construction: the stack whose modules the screen edits, or null when the slot holds no modular item. */
    public static ItemStack bind(Player player, EquipmentSlot slot) {
        ItemStack stack = player.getItemBySlot(slot);
        boolean modular = !stack.isEmpty()
                && stack.getCapability(ForgeCapabilities.ITEM_HANDLER).filter(IModularItem.class::isInstance).isPresent();
        return modular ? stack : null;
    }

    /** The menu's {@code clicked}: true when the click is refused. Both sides, so the client does not show a move the server refuses. */
    public static boolean refuses(Player player, EquipmentSlot slot, ItemStack bound, ClickType type, int button) {
        if (bound == null || !enabled() || !movesEditedItem(type, button, slot, player.getInventory().selected)) {
            return false;
        }
        REFUSED.increment();
        if (!player.level().isClientSide) {
            Fixes.LOGGER.debug("BSP-Mod Fixes F-53: refused {}'s swap of the item being edited in the Install/Salvage screen ({} slot)",
                    player.getScoreboardName(), slot.getName());
        }
        return true;
    }

    /** The menu's {@code stillValid}, server side: false once the edited item is no longer in its slot. */
    public static boolean valid(Player player, EquipmentSlot slot, ItemStack bound) {
        if (bound == null || player.level().isClientSide || !enabled() || stillEditing(bound, player.getItemBySlot(slot))) {
            return true;
        }
        CLOSED.increment();
        Fixes.warnThrottled(ID + "|" + player.getScoreboardName(),
                "BSP-Mod Fixes F-53: {}'s Install/Salvage screen stopped: the item it was editing is no longer in the {} slot (salvaging from it now would have duplicated its modules)",
                player.getScoreboardName(), slot.getName());
        return false;
    }

    /** Pure: whether a module handler's own item is gone: its stack is empty (split away, dropped, or never there). */
    public static boolean dead(boolean enabled, ItemStack modularItem) {
        return enabled && (modularItem == null || modularItem.isEmpty());
    }

    /** A module handler asked to give, take or accept a module: true when it must not, because its own item is gone. */
    public static boolean dead(ItemStack modularItem) {
        if (!dead(enabled(), modularItem)) {
            return false;
        }
        DEAD.increment();
        Fixes.warnThrottled(ID + "|dead", "BSP-Mod Fixes F-53: a module slot of an item that is no longer there was asked for or offered a module; refused (the item was moved or dropped while its Install/Salvage slots were still open)");
        return true;
    }

    /** How many times a dead handler refused so far. */
    public static long deadRefusals() {
        return DEAD.sum();
    }

    /** How many clicks were refused so far (both sides in single player). */
    public static long refused() {
        return REFUSED.sum();
    }

    /** How many validity checks failed so far (server side; one or more per stopped screen). */
    public static long closed() {
        return CLOSED.sum();
    }
}
