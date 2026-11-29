package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.ProtectedBlocks;
import lehjr.powersuits.common.entity.LuxCapacitorEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * F-54: the Lux Capacitor's light block passes the place check ({@link ProtectedBlocks}). {@code placedBlock} is Powersuits'
 * own method, called by the impact for the hit face and then, while it answers false, for each other facing. At its head:
 * once one placement of this impact has been refused, or when the owner may not place there at all
 * ({@link ProtectedBlocks#startPlacing}), it answers false with nothing placed; otherwise the level captures block snapshots
 * while Powersuits places. At its return the capture ends, Forge's place event is fired for the owner, and the block is
 * either put back (the method then answers false) or completed with its held-back neighbour updates
 * ({@link ProtectedBlocks#finishPlacing}). The impact also builds a use context from its owner with no test for a missing one
 * (an owner who logged out during the two-second flight is a NullPointerException on the server thread), so on the server an
 * impact without a player owner discards the projectile instead. {@code onHit} is Minecraft's method (remapped); the class
 * is Powersuits' ({@code remap = false}); not gated.
 */
@Mixin(value = LuxCapacitorEntity.class, remap = false)
public abstract class PowersuitsLuxCapacitorMixin extends ThrowableProjectile {
    /** Whether this placement runs under a snapshot capture this mixin turned on. */
    @Unique
    private boolean bsp_mod_fixes$capturing;

    /** Set by the first refused placement of an impact: the impact's further tries at other facings place nothing. */
    @Unique
    private boolean bsp_mod_fixes$refused;

    private PowersuitsLuxCapacitorMixin(EntityType<? extends ThrowableProjectile> type, Level level) {
        super(type, level);
    }

    @Inject(method = "onHit(Lnet/minecraft/world/phys/HitResult;)V", at = @At("HEAD"), cancellable = true, remap = true)
    private void bsp_mod_fixes$noImpactWithoutItsOwner(HitResult hit, CallbackInfo ci) {
        bsp_mod_fixes$refused = false;
        if (!this.level().isClientSide && ProtectedBlocks.enabled() && !(this.getOwner() instanceof Player)) {
            this.discard();
            ci.cancel();
        }
    }

    @Inject(method = "placedBlock", at = @At("HEAD"), cancellable = true)
    private void bsp_mod_fixes$askBeforePlacing(BlockState state, BlockPos pos, Direction face, CallbackInfoReturnable<Boolean> cir) {
        bsp_mod_fixes$capturing = false;
        if (bsp_mod_fixes$refused || !ProtectedBlocks.startPlacing(this.getOwner(), this.level(), pos, face)) {
            bsp_mod_fixes$refused = true;
            cir.setReturnValue(false);
            return;
        }
        bsp_mod_fixes$capturing = ProtectedBlocks.capture(this.level());
    }

    @Inject(method = "placedBlock", at = @At("RETURN"), cancellable = true)
    private void bsp_mod_fixes$keepOnlyAnAllowedBlock(BlockState state, BlockPos pos, Direction face, CallbackInfoReturnable<Boolean> cir) {
        if (!bsp_mod_fixes$capturing) {
            return;
        }
        bsp_mod_fixes$capturing = false;
        boolean placed = cir.getReturnValue();
        boolean kept = ProtectedBlocks.finishPlacing(this.getOwner(), this.level(), placed, face);
        if (placed && !kept) {
            bsp_mod_fixes$refused = true;
            cir.setReturnValue(false);
        }
    }
}
