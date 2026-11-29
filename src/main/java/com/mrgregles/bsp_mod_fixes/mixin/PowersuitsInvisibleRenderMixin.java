package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.InvisibilityPower;
import net.minecraftforge.client.event.RenderPlayerEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * F-63, client only: Powersuits' render handler cancels a player's whole render when that player's chestplate has the
 * Invisibility module switched on; the one {@code setCanceled} call stands only while the player is really invisible
 * ({@link InvisibilityPower#hides}). A client class, so the mixin is skipped on a dedicated server
 * ({@code fix/proxy/ClientGate}). Powersuits' class and Forge's event ({@code remap = false}).
 */
@Mixin(targets = "lehjr.powersuits.client.event.RenderEventHandler", remap = false)
public abstract class PowersuitsInvisibleRenderMixin {
    @Redirect(method = "onPreRenderPlayer",
              at = @At(value = "INVOKE", target = "Lnet/minecraftforge/client/event/RenderPlayerEvent$Pre;setCanceled(Z)V"),
              allow = 1)
    private void bsp_mod_fixes$onlyWhileReallyInvisible(RenderPlayerEvent.Pre event, boolean cancel) {
        if (InvisibilityPower.hides(cancel, event.getEntity().isInvisible())) {
            event.setCanceled(true); // never un-cancels what another handler cancelled
        }
    }
}
