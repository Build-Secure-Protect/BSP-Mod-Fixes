package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.CoolingPower;
import lehjr.numina.common.capabilities.module.powermodule.IPowerModule;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * F-75: the Cooling System's one {@code HeatUtils.coolPlayer} call cools what the suit's energy pays for at the module's
 * price ({@link CoolingPower#cool}). {@code allow = 1} makes a second such call in a changed build fail the mixin. A
 * Powersuits class and Numina's names ({@code remap = false}); not gated.
 */
@Mixin(targets = "lehjr.powersuits.common.item.module.environmental.CoolingSystemModule$CapProvider$Ticker", remap = false)
public abstract class PowersuitsCoolingSystemMixin {
    @Redirect(method = "onPlayerTickActive",
              at = @At(value = "INVOKE", target = "Llehjr/numina/common/heat/HeatUtils;coolPlayer(Lnet/minecraft/world/entity/LivingEntity;D)D"),
              allow = 1)
    private double bsp_mod_fixes$coolWhatIsPaidFor(LivingEntity wearer, double amount) {
        return CoolingPower.cool(wearer, amount, ((IPowerModule) (Object) this).applyPropertyModifiers("energyCon"));
    }
}
