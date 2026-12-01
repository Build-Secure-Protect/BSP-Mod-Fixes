package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.SelectiveLimit;
import lehjr.numina.common.capabilities.module.powermodule.IPowerModule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * F-71: the Selective Miner's finished position list (the local {@code posList}) is cut to the module's limit
 * ({@link SelectiveLimit#limited}) at the one {@code Level.isClientSide()} call of {@code onBlockStartBreak}, which stands
 * between the collecting loops and the charge for the list's size, so the charge and the removal both see the cut list.
 * {@code allow = 1} makes a second such call in a changed build fail the mixin. {@code remap = false} on the class, the
 * injected-at call is Minecraft's and remapped; not gated.
 */
@Mixin(targets = "lehjr.powersuits.common.item.module.miningenhancement.AdvancedVeinMiner$CapProvider$Enhancement", remap = false)
public abstract class PowersuitsSelectiveMinerMixin {
    @ModifyVariable(method = "onBlockStartBreak",
                    at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;isClientSide()Z", remap = true),
                    index = 12, allow = 1)
    private NonNullList<BlockPos> bsp_mod_fixes$noMoreThanTheLimit(NonNullList<BlockPos> positions, ItemStack fist, BlockPos pos, Player player) {
        return SelectiveLimit.limited(positions, ((IPowerModule) (Object) this).applyPropertyModifiers("selMinerLimit"), pos);
    }
}
