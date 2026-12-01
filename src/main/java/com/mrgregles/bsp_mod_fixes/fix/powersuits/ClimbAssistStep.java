package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import lehjr.numina.common.capabilities.inventory.modularitem.IModularItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent;

import java.util.UUID;

/**
 * F-68 (Modular Powersuits 2.3.13): the Climb Assist module works. Its two tick methods are empty, and the armor's own
 * attribute code looks for a step-height modifier on a leg module that nothing writes (and would store 0.5 and then test
 * for more than 0.5001), so the module had no effect at all. Mod at fault: Modular Powersuits.
 *
 * <p>The fix is a listener at the end of each server-side player tick ({@link #onPlayerTick}): while the worn leggings have
 * the module installed and switched on, the player carries a step-height modifier of {@link #BONUS} (the value Powersuits'
 * dead code names; Minecraft sends the attribute to the client, which does the stepping), and loses it otherwise. The
 * modifier is not saved; it is given again on the first tick after a login or respawn. The module has no price. Switch
 * {@code [powersuits] climbAssistStepsUp}.
 */
public final class ClimbAssistStep {
    public static final String ID = "F-68";
    public static final String WHAT = "the Climb Assist module works: worn leggings with the module switched on raise the wearer's step height by half a block (the module had no code)";
    public static final String TARGET = "Modular Powersuits 2.3.13";

    /** Added to the step height: 0.6 becomes 1.1, a full block. */
    public static final double BONUS = 0.5;
    public static final UUID MODIFIER = UUID.fromString("6b1f2c0e-3d57-4a86-9c1b-7e2a51d0c468");

    private static final ResourceLocation MODULE = ResourceLocation.fromNamespaceAndPath("powersuits", "climb_assist");

    private ClimbAssistStep() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_CLIMB_ASSIST_STEPS_UP.get();
    }

    /** Whether these leggings have the module installed and switched on. */
    public static boolean online(ItemStack leggings) {
        if (leggings.isEmpty()) {
            return false;
        }
        return leggings.getCapability(ForgeCapabilities.ITEM_HANDLER).filter(IModularItem.class::isInstance).map(IModularItem.class::cast)
                .map(item -> item.isModuleOnline(MODULE)).orElse(false);
    }

    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) {
            return;
        }
        apply(event.player);
    }

    /** Gives or takes the modifier so that it matches the leggings; true when the player carries it afterwards. */
    public static boolean apply(Player player) {
        AttributeInstance step = player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (step == null) {
            return false;
        }
        boolean wanted = enabled() && online(player.getItemBySlot(EquipmentSlot.LEGS));
        boolean carried = step.getModifier(MODIFIER) != null;
        if (wanted && !carried) {
            step.addTransientModifier(new AttributeModifier(MODIFIER, "BSP-Mod Fixes: Climb Assist", BONUS, AttributeModifier.Operation.ADDITION));
        } else if (!wanted && carried) {
            step.removeModifier(MODIFIER);
        }
        return wanted;
    }
}
