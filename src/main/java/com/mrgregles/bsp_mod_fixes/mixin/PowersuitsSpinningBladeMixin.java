package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.ProtectedBlocks;
import lehjr.powersuits.common.entity.SpinningBladeEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.IForgeShearable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * F-54: the Blade Launcher's blade, on hitting a shearable block, asks the block for its shear drops, spawns them and breaks
 * the block with {@code Level.destroyBlock}. At the head of its impact, on the server, a hit on such a block the blade's
 * owner may not break ({@link ProtectedBlocks#mayBreakFor}) ends there: no drops, no break, and the blade is discarded, as it
 * is on any block it cannot cut. The check comes before the drops so that a refused block hands out nothing. {@code onHit} is
 * Minecraft's (remapped); the class is Powersuits' ({@code remap = false}); not gated.
 */
@Mixin(value = SpinningBladeEntity.class, remap = false)
public abstract class PowersuitsSpinningBladeMixin extends ThrowableProjectile {
    private PowersuitsSpinningBladeMixin(EntityType<? extends ThrowableProjectile> type, Level level) {
        super(type, level);
    }

    @Inject(method = "onHit(Lnet/minecraft/world/phys/HitResult;)V", at = @At("HEAD"), cancellable = true, remap = true)
    private void bsp_mod_fixes$onlyWhatTheOwnerMayBreak(HitResult hit, CallbackInfo ci) {
        Level level = this.level();
        if (level.isClientSide || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockPos pos = ((BlockHitResult) hit).getBlockPos();
        if (level.getBlockState(pos).getBlock() instanceof IForgeShearable && !ProtectedBlocks.mayBreakFor(this.getOwner(), level, pos)) {
            this.discard();
            ci.cancel();
        }
    }
}
