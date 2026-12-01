package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import lehjr.numina.common.energy.ElectricItemUtils;
import lehjr.numina.common.heat.HeatUtils;
import net.minecraft.world.entity.LivingEntity;

/**
 * F-75 (Modular Powersuits 2.3.13, with Numina 2.3.13's key builder): the Cooling System cools what it is paid for, and its
 * multiplier can be configured. Its tick cools the suit by {@code coolingBonus} and then drains the energy for what was
 * cooled without looking at what the drain gave: with an empty battery it cooled as fast as with a full one. And the
 * module asks the config for {@code coolingBonus_energyCon_multiplier} while Powersuits' config spec defines
 * {@code coolingBonen_usergyCon_multiplier}, so that value was never read. Mod at fault: Modular Powersuits.
 *
 * <p>The fix: {@code PowersuitsCoolingSystemMixin} sends the tick's one {@code HeatUtils.coolPlayer} call through
 * {@link #cool}, which cools no more than the suit's energy pays for at the module's price a unit ({@link #affordable});
 * the module's own drain then charges for exactly that. Switch {@code [powersuits] coolingNeedsPower}.
 * {@code NuminaCoolingKeyMixin} sends the key of a tradeoff's multiplier through {@link #keyFor}, which answers the key the
 * spec really has (no switch: without it the config value is dead).
 */
public final class CoolingPower {
    public static final String ID = "F-75";
    public static final String WHAT = "the Cooling System cools only as much as the suit's energy pays for, and reads its multiplier from the key Powersuits' config really has (it cooled for free on an empty battery; the key was misspelt in the spec)";
    public static final String TARGET = "Modular Powersuits 2.3.13";

    /** The key the module asks for, and the one Powersuits' spec defines. */
    public static final String ASKED_KEY = "coolingBonus_energyCon_multiplier";
    public static final String SPEC_KEY = "coolingBonen_usergyCon_multiplier";

    private CoolingPower() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_COOLING_NEEDS_POWER.get();
    }

    /** Pure: the config key Numina looks a tradeoff's multiplier up under. */
    public static String keyFor(String key) {
        return ASKED_KEY.equals(key) ? SPEC_KEY : key;
    }

    /** Pure: how much of {@code amount} the energy pays for at {@code price} a unit of heat. */
    public static double affordable(double amount, double energy, double price) {
        if (amount <= 0 || price <= 0) {
            return Math.max(0, amount);
        }
        return Math.max(0, Math.min(amount, energy / price));
    }

    /** The tick's cooling call: what was cooled. */
    public static double cool(LivingEntity wearer, double amount, double price) {
        if (!enabled()) {
            return HeatUtils.coolPlayer(wearer, amount);
        }
        double paidFor = affordable(amount, ElectricItemUtils.getPlayerEnergy(wearer), price);
        return paidFor > 0 ? HeatUtils.coolPlayer(wearer, paidFor) : 0;
    }
}
