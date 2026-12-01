package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.ShearsDrops;
import lehjr.powersuits.common.item.tool.PowerFist;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * F-69: the Power Fist answers Forge's {@code shears_dig} for a break its Shears module has paid for
 * ({@link ShearsDrops#shears}; the fist has no {@code canPerformAction} of its own, so the mixin gives it one, a Forge
 * method whose name is never remapped, and every other question goes to the parent), each break is noted at the head of
 * its {@code mineBlock} ({@link ShearsDrops#begin}; the fist's own override of Minecraft's method, so that injection is
 * remapped), and an earlier note ends at the head of its {@code onBlockStartBreak} (Forge's name, not remapped). A Powersuits class ({@code remap = false}); not gated.
 */
@Mixin(value = PowerFist.class, remap = false)
public abstract class PowersuitsFistShearsMixin extends Item {
    private PowersuitsFistShearsMixin(Properties properties) {
        super(properties);
    }

    @Inject(method = "mineBlock(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/LivingEntity;)Z",
            at = @At("HEAD"), remap = true)
    private void bsp_mod_fixes$noteTheBreak(ItemStack fist, Level level, BlockState state, BlockPos pos, LivingEntity miner, CallbackInfoReturnable<Boolean> cir) {
        ShearsDrops.begin(fist, level, state, miner);
    }

    /** Forge's method on the fist, the first call of a break, before any mining enhancement drops its extra blocks. */
    @Inject(method = "onBlockStartBreak", at = @At("HEAD"))
    private void bsp_mod_fixes$endTheEarlierNote(ItemStack fist, BlockPos pos, Player player, CallbackInfoReturnable<Boolean> cir) {
        ShearsDrops.end();
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ToolAction action) {
        return ShearsDrops.shears(action) || super.canPerformAction(stack, action);
    }
}
