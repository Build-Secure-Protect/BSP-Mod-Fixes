package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.RepulsorOwnBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * F-56: the Mob Repulsor's {@code push(Entity, BlockPos)} is cancelled at its head for an entity in the block the push is
 * measured from ({@link RepulsorOwnBlock#skip}), where Powersuits' arithmetic is zero divided by zero. A Powersuits class and
 * method ({@code remap = false}); not gated.
 */
@Mixin(targets = "lehjr.powersuits.common.item.module.environmental.MobRepulsorModule$CapProvider$Ticker", remap = false)
public abstract class PowersuitsMobRepulsorMixin {
    @Inject(method = "push", at = @At("HEAD"), cancellable = true)
    private void bsp_mod_fixes$notInTheWearersOwnBlock(Entity entity, BlockPos wearer, CallbackInfo ci) {
        if (RepulsorOwnBlock.skip(entity, wearer)) {
            ci.cancel();
        }
    }
}
