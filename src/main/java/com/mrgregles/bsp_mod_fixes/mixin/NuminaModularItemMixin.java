package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.InstallScreenGuard;
import lehjr.numina.common.capabilities.inventory.modularitem.ModularItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * F-53: a modular item's module handler whose own stack is empty shows nothing, gives nothing, takes nothing and accepts
 * nothing ({@link InstallScreenGuard#dead}). Numina's {@code ModularItem} is Forge's {@code ItemStackHandler} with the item's stack
 * beside it and inherits the four inventory methods, so the mixin gives it its own (Forge's names, never remapped; each
 * calls the parent for a live item); {@code isItemValid} is Numina's and answers false for a dead one, which is what a slot's
 * {@code mayPlace} asks. The fist's {@code ModeChangingModularItem} and Powersuits' armor handlers extend this class and reach
 * these through their own {@code super} calls. Numina is mandatory at exactly this build, so the mixin is not gated.
 */
@Mixin(value = ModularItem.class, remap = false)
public abstract class NuminaModularItemMixin extends ItemStackHandler {
    @Shadow
    ItemStack modularItem;

    /** Quiet (no count, no log line): a screen left open for one more tick reads every slot. */
    @Override
    public ItemStack getStackInSlot(int slot) {
        return InstallScreenGuard.dead(InstallScreenGuard.enabled(), modularItem) ? ItemStack.EMPTY : super.getStackInSlot(slot);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return InstallScreenGuard.dead(modularItem) ? ItemStack.EMPTY : super.extractItem(slot, amount, simulate);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return InstallScreenGuard.dead(modularItem) ? stack : super.insertItem(slot, stack, simulate);
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        if (!InstallScreenGuard.dead(modularItem)) {
            super.setStackInSlot(slot, stack);
        }
    }

    @Inject(method = "isItemValid", at = @At("HEAD"), cancellable = true)
    private void bsp_mod_fixes$nothingIsValidForAnItemThatIsGone(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (InstallScreenGuard.dead(modularItem)) {
            cir.setReturnValue(false);
        }
    }
}
