package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.FistOwnMode;
import lehjr.numina.common.capabilities.inventory.modechanging.ModeChangingModularItem;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * F-61: the fist's handler keeps its active mode in a field of its own ({@link FistOwnMode}). Numina's static
 * {@code activeMode} is read twice (both in {@code getActiveMode}) and written three times ({@code getActiveMode},
 * {@code setActiveMode}, {@code deserializeNBT}) in these methods; each access goes to the instance field instead, and a
 * build with more or fewer fails the mixin ({@code require} and {@code allow}). A Numina class ({@code remap = false}); not
 * gated.
 */
@Mixin(value = ModeChangingModularItem.class, remap = false)
public abstract class NuminaFistModeMixin {
    @Unique
    private int bsp_mod_fixes$activeMode = FistOwnMode.NONE;

    @Redirect(method = {"getActiveMode", "setActiveMode", "deserializeNBT"},
              at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
                       target = "Llehjr/numina/common/capabilities/inventory/modechanging/ModeChangingModularItem;activeMode:I"),
              require = 2, allow = 2)
    private int bsp_mod_fixes$ownMode() {
        return bsp_mod_fixes$activeMode;
    }

    /**
     * Saving the fist asks {@code getActiveMode}, which, while no mode is chosen, looks for a valid one and in doing so
     * rebuilds the fist's modules from its saved NBT: the NBT of before the change being saved, so a module just installed
     * was dropped again. With one shared mode that happened only until any fist on the server had a mode; with a mode per
     * fist it would happen to every fist that has no right-click module. Saving therefore reads the fist's own mode as it
     * stands and writes none while none is chosen; the first real use of the fist chooses one, as before.
     */
    @Redirect(method = "serializeNBT()Lnet/minecraft/nbt/CompoundTag;",
              at = @At(value = "INVOKE", target = "Llehjr/numina/common/capabilities/inventory/modechanging/ModeChangingModularItem;getActiveMode()I"),
              allow = 1)
    private int bsp_mod_fixes$ownModeAsItStands(ModeChangingModularItem fist) {
        return bsp_mod_fixes$activeMode;
    }

    @Redirect(method = {"getActiveMode", "setActiveMode", "deserializeNBT"},
              at = @At(value = "FIELD", opcode = Opcodes.PUTSTATIC,
                       target = "Llehjr/numina/common/capabilities/inventory/modechanging/ModeChangingModularItem;activeMode:I"),
              require = 3, allow = 3)
    private void bsp_mod_fixes$setOwnMode(int mode) {
        bsp_mod_fixes$activeMode = mode;
    }
}
