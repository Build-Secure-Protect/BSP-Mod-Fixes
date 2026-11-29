package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.ChargingBaseDrops;
import lehjr.numina.common.block.ChargingBase;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import org.spongepowered.asm.mixin.Mixin;

import java.util.List;

/**
 * F-59: Numina's Charging Base gains the two block methods it lacks (Minecraft's, renamed with the rest of this jar; each
 * calls the parent): {@code onRemove} drops what the base holds when the block is replaced by another
 * ({@link ChargingBaseDrops#dropContents}), and {@code getDrops} hands the base's own item out without that content
 * ({@link ChargingBaseDrops#withoutContents}). A Numina class ({@code remap = false}); not gated.
 */
@Mixin(value = ChargingBase.class, remap = false)
public abstract class NuminaChargingBaseMixin extends Block {
    private NuminaChargingBaseMixin(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            ChargingBaseDrops.dropContents(level, pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    @SuppressWarnings("deprecation")
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return ChargingBaseDrops.withoutContents(super.getDrops(state, builder));
    }
}
