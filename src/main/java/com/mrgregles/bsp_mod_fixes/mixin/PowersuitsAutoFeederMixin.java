package com.mrgregles.bsp_mod_fixes.mixin;

import com.google.common.collect.ImmutableList;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.AutoFeederMode;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.concurrent.Callable;

/**
 * F-55: the Auto Feeder's one lookup of its mode ({@code getGenericBooleanProperty(useOldAutoFeederKey, config, true)}, a key
 * Powersuits' config never defines) answers {@link AutoFeederMode#usesOldMode} instead. {@code allow = 1} makes a second such
 * lookup in a changed build fail the mixin. The ticker's two {@code ItemStack.isEdible()} tests, one in each mode's loop over
 * the inventory, answer {@link AutoFeederMode#takes} (Minecraft's method, remapped; exactly two, or the mixin fails). A
 * Powersuits class and Numina's method ({@code remap = false}); not gated.
 */
@Mixin(targets = "lehjr.powersuits.common.item.module.environmental.AutoFeederModule$CapProvider$Ticker", remap = false)
public abstract class PowersuitsAutoFeederMixin {
    @Redirect(method = "onPlayerTickActive",
              at = @At(value = "INVOKE", target = "Llehjr/powersuits/common/item/module/environmental/AutoFeederModule$CapProvider$Ticker;getGenericBooleanProperty(Lcom/google/common/collect/ImmutableList;Ljava/util/concurrent/Callable;Z)Z"),
              allow = 1)
    private boolean bsp_mod_fixes$modeFromTheSwitch(@org.spongepowered.asm.mixin.injection.Coerce Object ticker, ImmutableList<String> key, Callable<?> config, boolean defaultValue) {
        return AutoFeederMode.usesOldMode();
    }

    /** Both modes test each inventory stack with {@code isEdible} before taking it (two calls, one per mode). */
    @Redirect(method = "onPlayerTickActive",
              at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEdible()Z", remap = true),
              require = 2, allow = 2)
    private boolean bsp_mod_fixes$notSpecialFood(ItemStack stack) {
        return AutoFeederMode.takes(stack);
    }
}
