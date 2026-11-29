package com.mrgregles.bsp_mod_fixes.fix;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import lehjr.numina.common.capabilities.NuminaCapabilities;
import lehjr.numina.common.capabilities.inventory.modularitem.IModularItem;
import lehjr.numina.common.capabilities.module.powermodule.IPowerModule;
import lehjr.numina.common.constants.TagConstants;
import lehjr.numina.common.energy.ElectricItemUtils;
import lehjr.powersuits.common.constants.MPSConstants;
import lehjr.powersuits.common.constants.MPSRegistryNames;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.living.LivingFallEvent;

/**
 * F-7 (Modular Powersuits 2.3.13): the Shock Absorber was all or nothing: if the battery could not pay for the whole fall,
 * nothing was absorbed, and its multiplier ran 0..10 so a fall could be "absorbed" ten times over. Powersuits' fall handler is
 * cancelled by a mixin and this handler takes its place: the slider sets the share of the fall absorbed (0..100 %), the module's
 * energy cost per block is paid for what is absorbed, and when the battery holds less, the part it can pay for is absorbed.
 * Falls of three blocks or less are left alone, as before.
 *
 * <p>Revised in 0.21.0 (D192): a slider at zero counts as full. The module's one slider, Power, starts at zero, and both its
 * share of the fall ({@code multiplier} = 0 + 10 x slider) and its price ({@code energyCon} = 0 + 100 x slider FE a block)
 * hang on it, so a freshly installed absorber took nothing off a fall and cost nothing, switched on or off; Numina stores a
 * zero slider as a missing key, so "never moved" and "set to zero" cannot be told apart. With
 * {@code [powersuits] shockAbsorberZeroSliderIsFull} (default true) the two properties are read as at slider 1 when the stored
 * slider is not above zero ({@link #effectiveSlider}); any other position works as before.
 */
public final class ShockAbsorber {
    public static final String ID = "F-7";
    public static final String WHAT = "Shock Absorber absorbs the share of a fall the slider sets and the battery can pay for; a slider left at zero counts as full, so a freshly installed absorber works";
    public static final String TARGET = "Modular Powersuits 2.3.13";

    /** Powersuits' multiplier at slider 1; the slider's share of the fall is multiplier / FULL_MULTIPLIER. */
    public static final double FULL_MULTIPLIER = 10.0;
    public static final double MIN_DISTANCE = 3.0;

    /** What one fall costs: blocks absorbed and FE drained. */
    public record Plan(double absorbed, int drain) {
        public static final Plan NOTHING = new Plan(0, 0);
    }

    private ShockAbsorber() {}

    /**
     * @param distance   the fall in blocks
     * @param multiplier the module's "multiplier" property (0 at slider 0, 10 at slider 1)
     * @param energyCon  the module's "energyCon" property, FE per block absorbed
     * @param energy     the FE the player has
     */
    public static Plan plan(double distance, double multiplier, double energyCon, double energy) {
        if (!(distance > MIN_DISTANCE)) {
            return Plan.NOTHING;
        }
        double share = clamp(multiplier / FULL_MULTIPLIER, 0.0, 1.0);
        double costPerBlock = Math.max(0.0, finite(energyCon));
        double absorbed = distance * share;
        if (costPerBlock > 0.0) {
            absorbed = Math.min(absorbed, Math.max(0.0, finite(energy)) / costPerBlock);
        }
        if (!(absorbed > 0.0)) {
            return Plan.NOTHING;
        }
        return new Plan(absorbed, (int) Math.ceil(absorbed * costPerBlock));
    }

    /** The fall handler, on both sides as Powersuits' was; only the server drains (Numina's drain is a no-op elsewhere). */
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player) || !(event.getDistance() > MIN_DISTANCE)) {
            return;
        }
        IPowerModule absorber = player.getItemBySlot(EquipmentSlot.FEET).getCapability(ForgeCapabilities.ITEM_HANDLER)
                .filter(IModularItem.class::isInstance).map(IModularItem.class::cast)
                .map(boots -> boots.getOnlineModuleOrEmpty(MPSRegistryNames.SHOCK_ABSORBER_MODULE))
                .flatMap(module -> module.getCapability(NuminaCapabilities.POWER_MODULE).resolve())
                .orElse(null);
        if (absorber == null) {
            return;
        }
        CompoundTag sliders = sliders(absorber.getModuleStack(), zeroSliderIsFull());
        Plan plan = plan(event.getDistance(), absorber.applyPropertyModifiers(MPSConstants.MULTIPLIER, sliders),
                absorber.applyPropertyModifiers(MPSConstants.ENERGY_CONSUMPTION, sliders), ElectricItemUtils.getPlayerEnergy(player));
        if (plan.absorbed() <= 0) {
            return;
        }
        if (plan.drain() > 0) {
            ElectricItemUtils.drainPlayerEnergy(player, plan.drain(), false);
        }
        event.setDistance((float) Math.max(0.0, event.getDistance() - plan.absorbed()));
    }

    /** The switch; on while the server config is not loaded. */
    public static boolean zeroSliderIsFull() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_SHOCK_ABSORBER_ZERO_SLIDER_IS_FULL.get();
    }

    /** Pure: the slider position the absorber works at: the stored one, or 1 when it is not above zero and zero counts as full. */
    public static double effectiveSlider(double stored, boolean zeroIsFull) {
        return zeroIsFull && !(stored > 0.0) ? 1.0 : stored;
    }

    /**
     * The slider values the module's properties are read with: a copy of the module's own tag (never the stack's, which is not
     * touched) with the Power slider at its effective position.
     */
    public static CompoundTag sliders(ItemStack module, boolean zeroIsFull) {
        CompoundTag stored = module.getTagElement(TagConstants.TAG_MODULE_PREFIX);
        CompoundTag sliders = stored == null ? new CompoundTag() : stored.copy();
        double power = sliders.contains(MPSConstants.POWER, Tag.TAG_DOUBLE) ? sliders.getDouble(MPSConstants.POWER) : 0.0;
        double effective = effectiveSlider(power, zeroIsFull);
        if (effective != power) {
            sliders.putDouble(MPSConstants.POWER, effective);
        }
        return sliders;
    }

    static double clamp(double v, double lo, double hi) {
        return v < lo || Double.isNaN(v) ? lo : Math.min(v, hi);
    }

    static double finite(double v) {
        return Double.isFinite(v) ? v : 0.0;
    }
}
