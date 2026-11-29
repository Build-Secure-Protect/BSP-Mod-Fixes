package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.InstallRecipeRoom;
import lehjr.numina.common.recipe.ModuleInstallationRecipe;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * F-57: Numina's module-install recipe matches only when every module on the grid fits the piece
 * ({@link InstallRecipeRoom#stands}), asked at each return of its {@code matches} that answered true. The method is the
 * recipe's own typed override (the grid as a {@code CraftingContainer}); the released Numina jar keeps that name for it and
 * renames only the bridge method that Minecraft calls ({@code m_5818_(Container, Level)}, which calls this one), so the
 * target is named as it stands, not remapped. The class is Numina's ({@code remap = false}); not gated.
 */
@Mixin(value = ModuleInstallationRecipe.class, remap = false)
public abstract class NuminaInstallRecipeMixin {
    @Inject(method = "matches(Lnet/minecraft/world/inventory/CraftingContainer;Lnet/minecraft/world/level/Level;)Z", at = @At("RETURN"), cancellable = true)
    private void bsp_mod_fixes$onlyWhenEveryModuleFits(CraftingContainer grid, Level level, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() && !InstallRecipeRoom.stands(grid)) {
            cir.setReturnValue(false);
        }
    }
}
