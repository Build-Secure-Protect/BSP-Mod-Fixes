package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.ArmorStandView;
import net.minecraft.world.Container;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * F-65: the armor stand screen's six stand slots (four armor slots, the off hand, the main hand: three anonymous classes)
 * read, take from and write the stand itself ({@link ArmorStandView}), which each finds through the container it was built
 * on. Each class already has a {@code set} (which put a copy on the stand and the original in the menu's container): it is
 * answered at its head (the class's own override of Minecraft's method, so that injection is remapped). {@code getItem} and
 * {@code remove} are Minecraft's, which the three classes do not override: the mixin gives them those two (renamed with the
 * rest of this jar). Numina classes ({@code remap = false}); not gated.
 */
@Mixin(targets = {
        "lehjr.numina.common.container.ArmorStandMenu$1",
        "lehjr.numina.common.container.ArmorStandMenu$2",
        "lehjr.numina.common.container.ArmorStandMenu$3"}, remap = false)
public abstract class NuminaArmorStandSlotMixin extends Slot {
    private NuminaArmorStandSlotMixin(Container container, int index, int x, int y) {
        super(container, index, x, y);
    }

    @Inject(method = "set(Lnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"), cancellable = true, remap = true)
    private void bsp_mod_fixes$ontoTheStand(ItemStack stack, CallbackInfo ci) {
        ArmorStand stand = ArmorStandView.stand(container, getContainerSlot());
        if (stand != null) {
            ArmorStandView.put(stand, getContainerSlot(), stack);
            setChanged();
            ci.cancel();
        }
    }

    @Override
    public ItemStack getItem() {
        ArmorStand stand = ArmorStandView.stand(container, getContainerSlot());
        return stand != null ? ArmorStandView.item(stand, getContainerSlot()) : super.getItem();
    }

    @Override
    public ItemStack remove(int amount) {
        ArmorStand stand = ArmorStandView.stand(container, getContainerSlot());
        return stand != null ? ArmorStandView.take(stand, getContainerSlot(), amount) : super.remove(amount);
    }
}
