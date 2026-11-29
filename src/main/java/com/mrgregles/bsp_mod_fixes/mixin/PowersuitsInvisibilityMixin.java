package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.InvisibilityPower;
import lehjr.numina.common.capabilities.module.powermodule.IPowerModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * F-63: the Invisibility ticker's two fixed 50 FE (the energy it asks for and the energy it drains) become the module's
 * configured {@code invisibilityEnergy} ({@link InvisibilityPower#price}). Exactly two such constants, or the mixin fails. A
 * Powersuits class and method ({@code remap = false}); not gated.
 */
@Mixin(targets = "lehjr.powersuits.common.item.module.special.InvisibilityModule$CapProvider$Ticker", remap = false)
public abstract class PowersuitsInvisibilityMixin {
    @ModifyConstant(method = "onPlayerTickActive", constant = @Constant(doubleValue = 50.0), require = 2, allow = 2)
    private double bsp_mod_fixes$configuredPrice(double powersuitsPrice) {
        return InvisibilityPower.price((IPowerModule) this, powersuitsPrice);
    }
}
