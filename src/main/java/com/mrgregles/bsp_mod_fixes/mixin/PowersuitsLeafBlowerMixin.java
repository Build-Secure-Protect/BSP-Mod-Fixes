package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.LeafBlower;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * F-67: the Leaf Blower's {@code useBlower}, a constant true as shipped, is answered from {@link LeafBlower#blow} with the
 * radius its {@code use} read and the module's own price. A Powersuits class and method ({@code remap = false}); not gated.
 */
@Mixin(targets = "lehjr.powersuits.common.item.module.tool.LeafBlowerModule$CapProvider$RightClickie", remap = false)
public abstract class PowersuitsLeafBlowerMixin {
    @Shadow
    public abstract int getEnergyUsage();

    @Inject(method = "useBlower", at = @At("HEAD"), cancellable = true)
    private void bsp_mod_fixes$blow(int radius, ItemStack fist, Player player, Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (LeafBlower.enabled()) {
            cir.setReturnValue(LeafBlower.blow(radius, player, level, pos, getEnergyUsage()));
        }
    }
}
