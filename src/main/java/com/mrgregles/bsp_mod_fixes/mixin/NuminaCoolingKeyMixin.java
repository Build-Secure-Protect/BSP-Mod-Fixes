package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.CoolingPower;
import lehjr.numina.common.capabilities.module.powermodule.PowerModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * F-75: the config key Numina builds for a tradeoff's multiplier (property, tradeoff, "_multiplier") passes through
 * {@link CoolingPower#keyFor} on its way to {@code getConfigKey}: the Cooling System's becomes the one Powersuits' spec
 * defines, every other key is itself. {@code allow = 1} makes a second such call in a changed build fail the mixin. A Numina
 * class ({@code remap = false}); not gated.
 */
@Mixin(value = PowerModule.class, remap = false)
public abstract class NuminaCoolingKeyMixin {
    @ModifyArg(method = "addTradeoffProperty(Ljava/lang/String;Ljava/lang/String;D)V",
               at = @At(value = "INVOKE", target = "Llehjr/numina/common/capabilities/module/powermodule/PowerModule;getConfigKey(Ljava/lang/String;)Lcom/google/common/collect/ImmutableList;"),
               allow = 1)
    private String bsp_mod_fixes$theKeyTheSpecHas(String key) {
        return CoolingPower.keyFor(key);
    }
}
