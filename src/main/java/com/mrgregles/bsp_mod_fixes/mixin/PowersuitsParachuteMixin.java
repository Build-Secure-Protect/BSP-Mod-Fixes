package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.ParachuteGlider;
import lehjr.numina.common.player.PlayerUtils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * F-74: the Parachute's active tick ends at its head when it yields to a Glider ({@link ParachuteGlider#yields}); the one
 * thing that tick does on every path, resetting the server's floating-kick counter, is still done. A Powersuits class and
 * Numina's method name ({@code remap = false}); not gated.
 */
@Mixin(targets = "lehjr.powersuits.common.item.module.movement.ParachuteModule$CapProvider$Ticker", remap = false)
public abstract class PowersuitsParachuteMixin {
    @Inject(method = "onPlayerTickActive", at = @At("HEAD"), cancellable = true)
    private void bsp_mod_fixes$leaveItToTheGlider(Player player, ItemStack chestplate, CallbackInfo ci) {
        if (ParachuteGlider.yields(player, chestplate)) {
            PlayerUtils.resetFloatKickTicks(player);
            ci.cancel();
        }
    }
}
