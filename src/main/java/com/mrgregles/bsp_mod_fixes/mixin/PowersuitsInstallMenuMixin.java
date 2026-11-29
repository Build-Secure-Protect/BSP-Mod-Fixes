package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.InstallScreenGuard;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * F-53: the Install/Salvage menu remembers the stack it was built for, refuses the click that would move it, and is valid
 * only while that stack is still in its slot ({@link InstallScreenGuard}). The menu has no {@code clicked} of its own, so the
 * mixin gives it one (Minecraft's, renamed with the rest of this jar; it calls the menu's parent for every click it lets
 * through); {@code stillValid} is the menu's own override of Minecraft's method, so that injection is remapped. Targets a
 * Powersuits class ({@code remap = false}); Powersuits is mandatory at exactly this build, so the mixin is not gated.
 */
@Mixin(value = lehjr.powersuits.common.container.InstallSalvageMenu.class, remap = false)
public abstract class PowersuitsInstallMenuMixin extends AbstractContainerMenu {
    @Shadow
    EquipmentSlot slotType;

    /** The stack whose modules the screen's slots edit; null when the slot held no modular item. */
    @Unique
    private ItemStack bsp_mod_fixes$edited;

    private PowersuitsInstallMenuMixin(MenuType<?> type, int id) {
        super(type, id);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void bsp_mod_fixes$bind(int id, Inventory inventory, EquipmentSlot slot, CallbackInfo ci) {
        bsp_mod_fixes$edited = InstallScreenGuard.bind(inventory.player, slot);
    }

    @Inject(method = "stillValid(Lnet/minecraft/world/entity/player/Player;)Z", at = @At("HEAD"), cancellable = true, remap = true)
    private void bsp_mod_fixes$onlyWhileTheItemIsInItsSlot(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!InstallScreenGuard.valid(player, slotType, bsp_mod_fixes$edited)) {
            cir.setReturnValue(false);
        }
    }

    @Override
    public void clicked(int slotId, int button, ClickType type, Player player) {
        if (InstallScreenGuard.refuses(player, slotType, bsp_mod_fixes$edited, type, button)) {
            return;
        }
        super.clicked(slotId, button, type, player);
    }
}
