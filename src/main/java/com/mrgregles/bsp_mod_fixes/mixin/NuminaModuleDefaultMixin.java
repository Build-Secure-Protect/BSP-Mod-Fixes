package com.mrgregles.bsp_mod_fixes.mixin;

import lehjr.numina.common.capabilities.module.powermodule.IConfig;
import lehjr.numina.common.capabilities.module.powermodule.ModuleCategory;
import lehjr.numina.common.capabilities.module.powermodule.ModuleTarget;
import lehjr.numina.common.capabilities.module.toggleable.ToggleableModule;
import net.minecraft.world.item.ItemStack;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.Callable;

/**
 * F-62: a toggleable module remembers the default it was constructed with, and {@code loadCapValues} reads that instead of
 * Numina's static {@code defBool}, which every module's constructor overwrites
 * ({@link com.mrgregles.bsp_mod_fixes.fix.powersuits.ModuleOwnDefault}). The static's three reads, two in {@code loadCapValues} and the fallback in {@code isModuleOnline}, are
 * all redirected (exactly three, or the mixin fails). A Numina class ({@code remap = false}); not gated.
 */
@Mixin(value = ToggleableModule.class, remap = false)
public abstract class NuminaModuleDefaultMixin {
    @Unique
    private boolean bsp_mod_fixes$ownDefault;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void bsp_mod_fixes$remember(ItemStack module, ModuleCategory category, ModuleTarget target, Callable<IConfig> config, boolean defaultState, CallbackInfo ci) {
        bsp_mod_fixes$ownDefault = defaultState;
    }

    @Redirect(method = {"loadCapValues", "isModuleOnline"},
              at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC, target = "Llehjr/numina/common/capabilities/module/toggleable/ToggleableModule;defBool:Z"),
              require = 3, allow = 3)
    private boolean bsp_mod_fixes$ownDefault() {
        return bsp_mod_fixes$ownDefault;
    }
}
