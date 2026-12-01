package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.RiftSafeSpot;
import lehjr.powersuits.common.item.module.movement.DimensionalRiftModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Optional;

/**
 * F-73: of the two {@code Optional.of} calls in the Dimensional Rift's {@code findSafeLocation}, the first wraps a spot the
 * search has tested and the second the unchecked position it falls back to; the second is answered by
 * {@link RiftSafeSpot#fallback}. A Powersuits class and method ({@code remap = false}); not gated.
 */
@Mixin(value = DimensionalRiftModule.class, remap = false)
public abstract class PowersuitsRiftMixin {
    @Redirect(method = "findSafeLocation",
              at = @At(value = "INVOKE", target = "Ljava/util/Optional;of(Ljava/lang/Object;)Ljava/util/Optional;", ordinal = 1))
    private Optional<Object> bsp_mod_fixes$noUncheckedSpot(Object unchecked) {
        return RiftSafeSpot.fallback(unchecked);
    }
}
