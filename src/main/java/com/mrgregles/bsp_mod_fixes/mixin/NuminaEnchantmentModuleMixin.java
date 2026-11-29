package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.EnchantmentKeeper;
import lehjr.numina.common.capabilities.module.enchantment.EnchantmentModule;
import lehjr.numina.common.capabilities.module.enchantment.IEnchantmentModule;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * F-60: at the head of an enchantment module's active tick the enchantment is removed, and the tick ended, when the suit has
 * not the energy for the module's price; otherwise the fist is marked as carrying it ({@link EnchantmentKeeper#activeTick}).
 * At the return of its inactive tick, which removes the enchantment itself, the mark goes too
 * ({@link EnchantmentKeeper#inactiveTick}). A Numina class and its own method names ({@code remap = false}); not gated.
 */
@Mixin(value = EnchantmentModule.class, remap = false)
public abstract class NuminaEnchantmentModuleMixin {
    @Inject(method = "onPlayerTickActive", at = @At("HEAD"), cancellable = true)
    private void bsp_mod_fixes$onlyWhilePowered(Player player, ItemStack fist, CallbackInfo ci) {
        if (EnchantmentKeeper.activeTick((IEnchantmentModule) this, player, fist)) {
            ci.cancel();
        }
    }

    @Inject(method = "onPlayerTickInactive", at = @At("RETURN"))
    private void bsp_mod_fixes$unmark(Player player, ItemStack fist, CallbackInfo ci) {
        EnchantmentKeeper.inactiveTick((IEnchantmentModule) this, player, fist);
    }
}
