package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.ProtectedBlocks;
import lehjr.numina.common.capabilities.module.blockbreaking.IBlockBreakingModule;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * F-54: the Tunnel Bore offers each position of its plane to the fist's breaking modules in turn through one lambda, which,
 * when the module can harvest the block there, drops and destroys it and charges for it. The check sits at that lambda's one
 * {@code Block.dropResources} call, that is after the module's own harvest test and on the server only: a block the module
 * would leave anyway (air, a block its tool does not suit, an empty battery) is never asked for, so no break event is fired
 * for a block that is not broken. For a block the player may not break ({@link ProtectedBlocks#mayBreak}) the lambda answers
 * "cannot harvest": nothing is dropped, removed or charged. The scope opened at the head of {@code onBlockStartBreak}
 * remembers the answer, so a block offered to several modules is asked for once, and marks the block the player mined. The
 * lambda is a compiler-named method of this exact build ({@code lambda$onBlockStartBreak$0}); Powersuits is pinned, and a
 * changed build fails the mixin ({@code defaultRequire = 1}; {@code allow = 1} for a second such call). {@code remap = false}
 * on the class, the injected-at call is Minecraft's and remapped; not gated.
 */
@Mixin(targets = "lehjr.powersuits.common.item.module.miningenhancement.TunnelBoreModule$CapProvider$Enhancement", remap = false)
public abstract class PowersuitsTunnelBoreMixin {
    @Inject(method = "onBlockStartBreak", at = @At("HEAD"))
    private void bsp_mod_fixes$begin(ItemStack fist, BlockPos pos, Player player, CallbackInfoReturnable<Boolean> cir) {
        ProtectedBlocks.begin(pos, player);
    }

    @Inject(method = "onBlockStartBreak", at = @At("RETURN"))
    private void bsp_mod_fixes$end(ItemStack fist, BlockPos pos, Player player, CallbackInfoReturnable<Boolean> cir) {
        ProtectedBlocks.end();
    }

    @Inject(method = "lambda$onBlockStartBreak$0",
            at = @At(value = "INVOKE", remap = true,
                     target = "Lnet/minecraft/world/level/block/Block;dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V"),
            cancellable = true, allow = 1)
    private static void bsp_mod_fixes$notWhatThePlayerMayNotBreak(Player player, ItemStack fist, BlockState state, BlockPos pos, double energy, int cost,
                                                                  IBlockBreakingModule module, CallbackInfoReturnable<Boolean> cir) {
        if (!ProtectedBlocks.mayBreak(player, pos)) {
            cir.setReturnValue(Boolean.FALSE);
        }
    }
}
