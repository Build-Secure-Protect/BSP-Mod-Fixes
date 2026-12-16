package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.EnchantmentCharge;
import lehjr.numina.common.capabilities.module.enchantment.EnchantmentModule;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * F-79, the tick's half: the one {@code ElectricItemUtils.drainPlayerEnergy} call of an enchantment module's active tick
 * goes through {@link EnchantmentCharge#tickDrain}, which drains nothing while the module is paid for per block
 * ({@code BlockEnchantmentChargeMixin} is the other half). The rest of the tick (the enchantment added, Numina's two flags)
 * is untouched, and so is {@code NuminaEnchantmentModuleMixin} (F-60), which injects at the head of the same method. A
 * Numina class and its own method names ({@code remap = false}); {@code allow = 1} caps the redirect at the one call; not
 * gated.
 */
@Mixin(value = EnchantmentModule.class, remap = false)
public abstract class NuminaEnchantmentDrainMixin {
    @Redirect(method = "onPlayerTickActive",
              at = @At(value = "INVOKE", target = "Llehjr/numina/common/energy/ElectricItemUtils;drainPlayerEnergy(Lnet/minecraft/world/entity/LivingEntity;D)D"),
              allow = 1)
    private double bsp_mod_fixes$notPerTick(LivingEntity entity, double price) {
        return EnchantmentCharge.tickDrain(entity, price);
    }
}
