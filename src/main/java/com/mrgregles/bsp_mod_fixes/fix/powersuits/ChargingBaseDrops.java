package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;

import java.util.List;
import java.util.concurrent.atomic.LongAdder;

/**
 * F-59 (Numina 2.3.13): a Charging Base's battery survives the base. The block needs a pickaxe to drop itself and has no
 * {@code onRemove}: what is inside survives only as the data its loot table copies into the dropped block item. Broken with
 * an empty hand the base drops nothing, battery included (MF-51's measurement). Mod at fault: Numina.
 *
 * <p>The fix ({@code NuminaChargingBaseMixin}) gives the block the two methods it lacks. {@code onRemove}: when the block
 * is replaced by another block, each stack of its block entity's item handler is taken out and dropped at the block
 * ({@link #dropContents}), as a chest does. {@code getDrops}: the base's own item, when the loot table gives one, has the
 * inventory in its copied block entity data emptied ({@link #withoutContents}). Minecraft builds the loot before the removal
 * for an explosion and after it for a player's break, so with both rules the battery drops exactly once in either order,
 * beside the base. The base's own stored energy stays in its item as before. Switch
 * {@code [powersuits] chargingBaseDropsBattery}.
 */
public final class ChargingBaseDrops {
    public static final String ID = "F-59";
    public static final String WHAT = "a Charging Base drops the battery inside it whenever it is removed, and its own item carries none (Numina kept the battery only inside the block's item, which drops only for a pickaxe: broken by hand, base and battery were gone)";
    public static final String TARGET = "Numina 2.3.13";

    /** Where a block item keeps its block entity's data, and where Numina's base keeps its inventory in it. */
    public static final String BLOCK_ENTITY_TAG = "BlockEntityTag";
    public static final String INVENTORY = "inv";
    public static final String ITEMS = "Items";

    private static final LongAdder DROPPED = new LongAdder();

    private ChargingBaseDrops() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_CHARGING_BASE_DROPS_BATTERY.get();
    }

    /** The block's {@code onRemove}, before the block entity goes: its stacks are taken out and dropped at the block. */
    public static void dropContents(Level level, BlockPos pos) {
        if (!enabled() || level.isClientSide) {
            return;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        IItemHandler handler = blockEntity == null ? null : blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER).orElse(null);
        if (handler == null) {
            return;
        }
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack dropped = stack.copy();
            if (handler instanceof IItemHandlerModifiable modifiable) {
                modifiable.setStackInSlot(slot, ItemStack.EMPTY);
            } else if (handler.extractItem(slot, stack.getCount(), false).isEmpty()) {
                continue; // it would not let go: left where the loot table finds it
            }
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), dropped);
            DROPPED.increment();
        }
    }

    /** The block's {@code getDrops}: the same stacks, any that carries the base's block entity data without its inventory. */
    public static List<ItemStack> withoutContents(List<ItemStack> drops) {
        if (enabled()) {
            for (ItemStack drop : drops) {
                stripContents(drop);
            }
        }
        return drops;
    }

    /** Pure on the stack's tag: empties {@code BlockEntityTag.inv.Items}; true when there was something to empty. */
    public static boolean stripContents(ItemStack stack) {
        CompoundTag data = stack.getTagElement(BLOCK_ENTITY_TAG);
        if (data == null || !data.contains(INVENTORY, Tag.TAG_COMPOUND)) {
            return false;
        }
        CompoundTag inventory = data.getCompound(INVENTORY);
        if (inventory.getList(ITEMS, Tag.TAG_COMPOUND).isEmpty()) {
            return false;
        }
        inventory.put(ITEMS, new ListTag());
        return true;
    }

    /** How many stacks were dropped beside a removed base so far. */
    public static long dropped() {
        return DROPPED.sum();
    }
}
