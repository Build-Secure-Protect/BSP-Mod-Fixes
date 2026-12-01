package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.SprintBonus;
import lehjr.numina.common.capabilities.module.powermodule.IPowerModule;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * F-70: the Sprint Assist's inactive tick removes its movement modifier for real ({@link SprintBonus#remove}), and its
 * active tick, which ends with a call of the inactive tick on every path, leaves that closing call out in a tick that
 * granted the bonus (either of its two {@code setMovementModifier} calls ran) and for a few ticks after ({@link SprintBonus#keeps}). The first call of the inactive tick in the
 * active one (flying, riding, gliding) is untouched. A Powersuits class and Numina's method names ({@code remap = false});
 * not gated.
 */
@Mixin(targets = "lehjr.powersuits.common.item.module.movement.SprintAssistModule$CapProvider$Ticker", remap = false)
public abstract class PowersuitsSprintAssistMixin {
    @Unique
    private boolean bsp_mod_fixes$granted;

    @Shadow
    public abstract void onPlayerTickInactive(Player player, ItemStack leggings);

    @Inject(method = "onPlayerTickActive", at = @At("HEAD"))
    private void bsp_mod_fixes$nothingGrantedYet(Player player, ItemStack leggings, CallbackInfo ci) {
        bsp_mod_fixes$granted = false;
    }

    @Inject(method = "onPlayerTickActive",
            at = @At(value = "INVOKE", target = "Llehjr/powersuits/common/item/module/movement/SprintAssistModule;setMovementModifier(Lnet/minecraft/world/item/ItemStack;DLnet/minecraft/world/entity/ai/attributes/Attribute;Ljava/lang/String;)V"),
            require = 2, allow = 2)
    private void bsp_mod_fixes$granted(Player player, ItemStack leggings, CallbackInfo ci) {
        bsp_mod_fixes$granted = true;
    }

    @Redirect(method = "onPlayerTickActive",
              at = @At(value = "INVOKE", ordinal = 1,
                       target = "Llehjr/powersuits/common/item/module/movement/SprintAssistModule$CapProvider$Ticker;onPlayerTickInactive(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V"))
    private void bsp_mod_fixes$keepWhatWasJustGranted(@Coerce Object self, Player player, ItemStack leggings) {
        if (!SprintBonus.keeps(player, bsp_mod_fixes$granted)) {
            onPlayerTickInactive(player, leggings);
        }
    }

    @Inject(method = "onPlayerTickInactive", at = @At("HEAD"), cancellable = true)
    private void bsp_mod_fixes$takeTheBonusBack(Player player, ItemStack leggings, CallbackInfo ci) {
        if (SprintBonus.enabled()) {
            SprintBonus.remove(((IPowerModule) (Object) this).getModuleStack());
            ci.cancel();
        }
    }
}
