package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.allthemodium.PadReturn;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/**
 * F-78: AllTheModium's teleport pad block gains three of Minecraft's block methods it does not have (renamed with the rest
 * of this jar; each calls the parent): {@code setPlacedBy} remembers a pad a player placed, {@code playerWillDestroy}
 * forgets it for a creative player, and {@code onRemove} forgets it and drops the pad ({@link PadReturn}). AllTheModium is
 * optional: the mixin is gated to its exact build ({@code AtmGate}) and names its target as a string. An AllTheModium
 * class ({@code remap = false}).
 */
@Mixin(targets = "com.thevortex.allthemodium.blocks.TeleportPad", remap = false)
public abstract class AllthemodiumTeleportPadMixin extends Block {
    private AllthemodiumTeleportPadMixin(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        PadReturn.placed(level, pos, placer);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        PadReturn.breaking(level, pos, player);
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            PadReturn.removed(level, pos, state, isMoving);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
