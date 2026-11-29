package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.DebugModuleSilence;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * F-64: the Debug Module's right-click module (the fist's active mode) answers "pass" before it prints anything: its
 * {@code use} (the player's inventory) and its {@code useOn} and {@code onItemUseFirst} (a line each on a block click)
 * ({@link DebugModuleSilence#silent}). Numina's interface method on a Powersuits class ({@code remap = false});
 * not gated.
 */
@Mixin(targets = "lehjr.powersuits.common.item.module.debug.DebugModule$CapProvider$RightClickie", remap = false)
public abstract class PowersuitsDebugClickMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void bsp_mod_fixes$silent(ItemStack stack, Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        if (DebugModuleSilence.silent()) {
            cir.setReturnValue(InteractionResultHolder.pass(stack));
        }
    }

    /** A click on a block reaches the module through these two, each of which prints a line of its own. */
    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void bsp_mod_fixes$silentOnABlock(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (DebugModuleSilence.silent()) {
            cir.setReturnValue(InteractionResult.PASS);
        }
    }

    @Inject(method = "onItemUseFirst", at = @At("HEAD"), cancellable = true)
    private void bsp_mod_fixes$silentBeforeABlock(ItemStack stack, UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (DebugModuleSilence.silent()) {
            cir.setReturnValue(InteractionResult.PASS);
        }
    }
}
