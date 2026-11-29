package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.ModeChangeGuard;
import lehjr.numina.common.item.ItemUtils;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * F-58: Numina's {@code ItemUtils.setModeAndSwapIfNeeded} is cancelled at its head when the player's selected stack has no
 * mode to change ({@link ModeChangeGuard#refuses}); the method would end by writing an empty stack into that slot. A Numina
 * class and method ({@code remap = false}); not gated.
 */
@Mixin(value = ItemUtils.class, remap = false)
public abstract class NuminaModeChangeMixin {
    @Inject(method = "setModeAndSwapIfNeeded", at = @At("HEAD"), cancellable = true)
    private static void bsp_mod_fixes$onlyForAnItemWithAMode(Player player, int mode, CallbackInfo ci) {
        if (ModeChangeGuard.refuses(player)) {
            ci.cancel();
        }
    }
}
