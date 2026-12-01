package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.BlinkLanding;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * F-72: the Blink Drive's ray result (the local {@code hitRayTrace}) is dropped where it is stored when the player would
 * fit nowhere in front of the face ({@link BlinkLanding#fits}; the module then passes without charging), and its one
 * teleport call lands the player in that free space ({@link BlinkLanding#teleport}). {@code allow = 1} on each makes a
 * second store or call in a changed build fail the mixin. A Powersuits class and Numina's names ({@code remap = false});
 * not gated.
 */
@Mixin(targets = "lehjr.powersuits.common.item.module.movement.BlinkDriveModule$CapProvider$RightClickie", remap = false)
public abstract class PowersuitsBlinkDriveMixin {
    @ModifyVariable(method = "use", at = @At("STORE"), index = 7, allow = 1)
    private HitResult bsp_mod_fixes$onlyWhereThePlayerFits(HitResult hit, ItemStack fist, Level level, Player player, InteractionHand hand) {
        return BlinkLanding.fits(player, hit);
    }

    @Redirect(method = "use",
              at = @At(value = "INVOKE", target = "Llehjr/numina/common/player/PlayerUtils;teleportEntity(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/phys/HitResult;)V"),
              allow = 1)
    private void bsp_mod_fixes$landInFreeSpace(Player player, HitResult hit) {
        BlinkLanding.teleport(player, hit);
    }
}
