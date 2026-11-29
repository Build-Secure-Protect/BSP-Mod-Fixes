package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.ProtectedBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * F-54: the Vein Miner's and the Selective Miner's {@code harvestBlocks} receives only the positions the player may break
 * ({@link ProtectedBlocks#allowed}); the block the player mined, which the list holds too, is recognised through the scope
 * opened at the head of {@code onBlockStartBreak} and closed at each of its returns. Both classes carry the same two methods
 * with the same signatures. Powersuits classes and Numina's method names ({@code remap = false}); not gated.
 */
@Mixin(targets = {
        "lehjr.powersuits.common.item.module.miningenhancement.VeinMinerModule$CapProvider$Enhancement",
        "lehjr.powersuits.common.item.module.miningenhancement.AdvancedVeinMiner$CapProvider$Enhancement"}, remap = false)
public abstract class PowersuitsVeinMinerMixin {
    @Inject(method = "onBlockStartBreak", at = @At("HEAD"))
    private void bsp_mod_fixes$begin(ItemStack fist, BlockPos pos, Player player, CallbackInfoReturnable<Boolean> cir) {
        ProtectedBlocks.begin(pos, player);
    }

    @Inject(method = "onBlockStartBreak", at = @At("RETURN"))
    private void bsp_mod_fixes$end(ItemStack fist, BlockPos pos, Player player, CallbackInfoReturnable<Boolean> cir) {
        ProtectedBlocks.end();
    }

    @ModifyVariable(method = "harvestBlocks", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private List<BlockPos> bsp_mod_fixes$onlyWhatThePlayerMayBreak(List<BlockPos> positions, List<BlockPos> same, Level level, Player player, ItemStack fist) {
        return ProtectedBlocks.allowed(positions, player);
    }
}
