package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.SuitFov;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * F-77: Powersuits' Binoculars divide the view by their zoom starting from Minecraft's original modifier, which holds the
 * whole widening by the wearer's speed and none of what another listener (Numina's FOV fix) has done. The one read of the
 * original in the Binoculars' lambda is answered with the modifier the event holds once Numina's fix has run for that
 * event, and with the original before ({@link SuitFov#binocularsBase}): Numina's division then follows, as shipped. {@code allow = 1} makes a second such read in a
 * changed build fail the mixin. A client-only Powersuits class ({@code remap = false}; gated by {@code ClientGate}); the
 * lambda is a compiler-named method of this exact build.
 */
@Mixin(targets = "lehjr.powersuits.client.event.RenderEventHandler", remap = false)
public abstract class PowersuitsBinocularsFovMixin {
    @Redirect(method = "lambda$onFOVUpdate$8",
              at = @At(value = "INVOKE", target = "Lnet/minecraftforge/client/event/ComputeFovModifierEvent;getFovModifier()F"),
              allow = 1)
    private static float bsp_mod_fixes$fromTheViewAsItStands(ComputeFovModifierEvent event) {
        return SuitFov.enabled() ? SuitFov.binocularsBase(event, event.getFovModifier(), event.getNewFovModifier()) : event.getFovModifier();
    }
}
