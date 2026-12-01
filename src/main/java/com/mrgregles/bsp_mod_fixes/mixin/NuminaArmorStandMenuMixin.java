package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.ArmorStandView;
import lehjr.numina.common.container.ArmorStandMenu;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * F-65: the armor stand menu tells the fix which stand its container stands for, keeps nothing of its own (the container
 * its constructor filled with the stand's items is emptied, the slots being served from the stand by
 * {@code NuminaArmorStandSlotMixin}) and is valid only while the stand
 * exists within reach ({@link ArmorStandView#valid}); {@code stillValid} is the menu's own override of Minecraft's method,
 * so that injection is remapped. A Numina class ({@code remap = false}); not gated.
 */
@Mixin(value = ArmorStandMenu.class, remap = false)
public abstract class NuminaArmorStandMenuMixin {
    @Shadow
    @Final
    private SimpleContainer armorStandInventory;
    @Shadow
    @Final
    private ArmorStand armorStandEntity;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void bsp_mod_fixes$keepNoCopy(int id, Inventory inventory, ArmorStand stand, CallbackInfo ci) {
        ArmorStandView.bind(armorStandInventory, armorStandEntity);
    }

    @Inject(method = "stillValid(Lnet/minecraft/world/entity/player/Player;)Z", at = @At("HEAD"), cancellable = true, remap = true)
    private void bsp_mod_fixes$onlyWhileTheStandIsThere(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (ArmorStandView.bound(armorStandInventory)) {
            cir.setReturnValue(ArmorStandView.valid(armorStandEntity, player));
        }
    }
}
