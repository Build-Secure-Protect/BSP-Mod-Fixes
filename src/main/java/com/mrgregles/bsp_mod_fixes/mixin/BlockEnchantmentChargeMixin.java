package com.mrgregles.bsp_mod_fixes.mixin;

import com.mrgregles.bsp_mod_fixes.fix.powersuits.EnchantmentCharge;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * F-79, the block's half: at the head of {@code Block.getDrops(state, level, pos, blockEntity, entity, tool)} the
 * enchantment modules of a Power Fist are paid for ({@link EnchantmentCharge#dropping}). This is the method that works out
 * a block's drops for an entity and a tool. In Minecraft and Forge its one caller is {@code Block.dropResources} (the form
 * with the tool), which {@code Block.playerDestroy} reaches for the block a player breaks and which Powersuits' area-mining
 * modules call for each extra block; a mod that asks for a block's drops itself (Quark's right-click harvest) calls it
 * directly, and is charged the same. A Minecraft method, so its name is remapped ({@code m_49874_} in the built jar's
 * refmap); the whole descriptor picks this form among the overloads. The config's {@code defaultRequire = 1} fails the
 * mixin if the method is not found instead of leaving the modules free. The method takes a server level, so the rule runs
 * on the server only (the integrated one in single player). Not gated.
 */
@Mixin(Block.class)
public abstract class BlockEnchantmentChargeMixin {
    @Inject(method = "getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;",
            at = @At("HEAD"))
    private static void bsp_mod_fixes$payForTheEnchantment(BlockState state, ServerLevel level, BlockPos pos, BlockEntity blockEntity, Entity entity, ItemStack tool,
                                                             CallbackInfoReturnable<List<ItemStack>> cir) {
        EnchantmentCharge.dropping(state, entity, tool);
    }
}
