package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import lehjr.numina.client.control.PlayerMovementInputWrapper;
import lehjr.numina.common.capabilities.inventory.modularitem.IModularItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

/**
 * F-74 (Modular Powersuits 2.3.13): the Parachute lets the Glider glide. The Parachute's tick means to step aside when a
 * Glider is present and the forward key is held, but its "a Glider is present" flag is a constant false, so with both
 * switched on in one chestplate sneaking always parachuted and the Glider (which does look the Parachute up) found nothing
 * left to do. Mod at fault: Modular Powersuits.
 *
 * <p>The fix ({@code PowersuitsParachuteMixin}) ends the Parachute's tick at its head when a Glider is switched on in the
 * same chestplate and the forward key is held ({@link #yields}). Switch {@code [powersuits] parachuteYieldsToGlider}.
 */
public final class ParachuteGlider {
    public static final String ID = "F-74";
    public static final String WHAT = "the Parachute steps aside while the forward key is held and a Glider is switched on in the same chestplate (its test for a Glider was a constant \"no\")";
    public static final String TARGET = "Modular Powersuits 2.3.13";

    private static final ResourceLocation GLIDER = ResourceLocation.fromNamespaceAndPath("powersuits", "glider");

    private ParachuteGlider() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_PARACHUTE_YIELDS_TO_GLIDER.get();
    }

    /** Pure: whether the Parachute leaves this tick to the Glider. */
    public static boolean yields(boolean enabled, boolean gliderOnline, boolean forwardHeld) {
        return enabled && gliderOnline && forwardHeld;
    }

    /** Whether this chestplate has a Glider installed and switched on. */
    public static boolean gliderOnline(ItemStack chestplate) {
        if (chestplate.isEmpty()) {
            return false;
        }
        return chestplate.getCapability(ForgeCapabilities.ITEM_HANDLER).filter(IModularItem.class::isInstance).map(IModularItem.class::cast)
                .map(item -> item.isModuleOnline(GLIDER)).orElse(false);
    }

    /** Head of the Parachute's active tick. */
    public static boolean yields(Player player, ItemStack chestplate) {
        if (!enabled() || !gliderOnline(chestplate)) {
            return false;
        }
        return yields(true, true, PlayerMovementInputWrapper.get(player).forwardKey);
    }
}
