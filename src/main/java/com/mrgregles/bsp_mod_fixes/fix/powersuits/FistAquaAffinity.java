package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import lehjr.numina.common.capabilities.inventory.modularitem.IModularItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * F-66 (Modular Powersuits 2.3.13): the Aqua Affinity module works. The module puts the Aqua Affinity enchantment on the
 * Power Fist, and Minecraft reads that enchantment from the four armor slots only, so mining under water stayed five
 * times slower with the module on. Mod at fault: Modular Powersuits.
 *
 * <p>The fix is a break-speed listener that runs after Powersuits' own ({@link #onBreakSpeed}): while the player's eyes are
 * under water, no armor gives Aqua Affinity, and the held fist carries the enchantment with the module switched on, the
 * speed is multiplied by the five Minecraft divided it by. The enchantment is on the fist only while the suit pays for it
 * (F-60). Switch {@code [powersuits] aquaAffinityOnTheFist}.
 */
public final class FistAquaAffinity {
    public static final String ID = "F-66";
    public static final String WHAT = "the Aqua Affinity module works: mining under water with the fist is not slowed while the module's enchantment is on it (Minecraft reads the enchantment from armor only)";
    public static final String TARGET = "Modular Powersuits 2.3.13";

    /** What Minecraft divides the mining speed by under water without Aqua Affinity. */
    public static final float UNDER_WATER = 5.0f;

    private static final ResourceLocation MODULE = ResourceLocation.fromNamespaceAndPath("powersuits", "aqua_affinity");

    private FistAquaAffinity() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_AQUA_AFFINITY_ON_THE_FIST.get();
    }

    /** Pure: the speed the listener leaves, from the facts. */
    public static float speed(float speed, boolean enabled, boolean eyesUnderWater, boolean armorHasIt, boolean fistHasIt) {
        return enabled && eyesUnderWater && !armorHasIt && fistHasIt ? speed * UNDER_WATER : speed;
    }

    /** Whether the stack is a fist that carries the enchantment with its Aqua Affinity module switched on. */
    public static boolean fistHasIt(ItemStack held) {
        if (held.isEmpty() || held.getEnchantmentLevel(Enchantments.AQUA_AFFINITY) <= 0) {
            return false;
        }
        return held.getCapability(ForgeCapabilities.ITEM_HANDLER).filter(IModularItem.class::isInstance).map(IModularItem.class::cast)
                .map(item -> item.isModuleOnline(MODULE)).orElse(false);
    }

    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (!enabled()) {
            return;
        }
        Player player = event.getEntity();
        if (!player.isEyeInFluid(FluidTags.WATER) || EnchantmentHelper.hasAquaAffinity(player)) {
            return;
        }
        event.setNewSpeed(speed(event.getNewSpeed(), true, true, false, fistHasIt(player.getMainHandItem())));
    }
}
