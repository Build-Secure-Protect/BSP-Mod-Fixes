package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import com.mrgregles.bsp_mod_fixes.MixinFixPlugin;
import lehjr.numina.common.capabilities.NuminaCapabilities;
import lehjr.numina.common.capabilities.inventory.modularitem.IModularItem;
import lehjr.numina.common.capabilities.module.enchantment.IEnchantmentModule;
import lehjr.numina.common.energy.ElectricItemUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.LongAdder;

/**
 * F-79 (Numina 2.3.13 and Modular Powersuits 2.3.13): a Fortune, Silk Touch or Aqua Affinity module is paid for per block,
 * not per tick. The three are Numina {@code EnchantmentModule}s, whose active tick drains the module's price on the server
 * every tick the fist is held with the module switched on, mining or not: Silk Touch at the pack's 2,500 FE cost 50,000 FE a
 * second in the hand. Mod at fault: Numina, whose module charges for holding the tool instead of for using it.
 *
 * <p>Two halves. {@code NuminaEnchantmentDrainMixin} sends the tick's one drain call here ({@link #tickDrain}), which
 * drains nothing. {@code BlockEnchantmentChargeMixin} calls {@link #dropping} at the head of the one method that works
 * out a block's drops for an entity and a tool ({@code Block.getDrops}, the form with both): Minecraft reaches it for the
 * block a player breaks, Powersuits for each extra block of the Vein Miner, the Selective Miner and the Tunnel Bore, which
 * it drops with the fist as the tool, and another mod that asks what a block gives this player with this tool reaches it
 * too (Quark's right-click harvest does). There, for each enchantment module that is installed in the tool and switched on
 * and whose enchantment the tool carries, the suit pays the module's price once; when it has not the price, the
 * enchantment is taken off the tool the drops are about to be worked out with, so nothing is had for free. Aqua Affinity
 * changes no drop: it is paid for a block broken while the player's eyes are under water, where it is what makes the fist
 * dig at its speed (F-66).
 *
 * <p>The enchantment is put on the fist by the module's tick, and a block can be broken before the next one. So what the
 * tool carries is checked against the module as it is at the block: an enchantment marked as a module's (F-60's mark)
 * whose module has been switched off or taken out since is taken off the tool first, and a level higher than the module's
 * present one (Fortune turned down) is cut to it, so the price asked is the price of what is used.
 *
 * <p>The price is the module's own ({@code getEnergyUsage()}: the configured value, Fortune's by its level), now per block
 * (D232). The enchantment stays on the fist while the module is on and the suit's energy is above the price (F-60). A block
 * whose drops are not worked out for this tool (one the fist cannot harvest, the block a creative player breaks) costs
 * nothing, and neither do the drops of air (the second pass of a two-block plant) nor anything a creative player does.
 * Switch {@code [powersuits] enchantmentChargedPerBlock}; off, Numina drains every tick again.
 */
public final class EnchantmentCharge {
    public static final String ID = "F-79";
    public static final String WHAT = "a Fortune, Silk Touch or Aqua Affinity module is paid for once per block whose drops are made with the fist, the area-mining modules' extra blocks included, and no longer every tick the fist is held (Numina drained the price twenty times a second, mining or not)";
    public static final String TARGET = "Numina 2.3.13, Modular Powersuits 2.3.13";

    public static final String DRAIN_MIXIN = "NuminaEnchantmentDrainMixin";
    public static final String CHARGE_MIXIN = "BlockEnchantmentChargeMixin";

    /** The key under which Numina keeps a modular item's modules in the item's tag: without it there is no module to pay for. */
    private static final String MODULAR_ITEM_TAG = "MMModItem";

    /**
     * Both halves are in place. They always are in a released jar (the mixin config is required); a dev run can switch one
     * off by name, and half a fix would charge twice or not at all, so either one off switches the rule off.
     */
    private static final boolean WIRED = wired(System.getProperty(MixinFixPlugin.SKIP_PROPERTY));

    private static final LongAdder SPARED = new LongAdder();
    private static final LongAdder CHARGED = new LongAdder();
    private static final LongAdder UNPAID = new LongAdder();
    private static final LongAdder LAPSED = new LongAdder();

    private EnchantmentCharge() {}

    /** Pure: whether neither half is in the dev-only skip list. */
    public static boolean wired(String skipList) {
        return !MixinFixPlugin.switchedOff(DRAIN_MIXIN, skipList) && !MixinFixPlugin.switchedOff(CHARGE_MIXIN, skipList);
    }

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return WIRED && (!FixesConfig.SPEC.isLoaded() || FixesConfig.PS_ENCHANTMENT_CHARGED_PER_BLOCK.get());
    }

    /** Pure: whether the suit has the whole price. */
    public static boolean pays(double energy, int price) {
        return energy >= price;
    }

    /** Pure: whether this enchantment is in use on a block being broken: Aqua Affinity only with the eyes under water. */
    public static boolean inUse(boolean aquaAffinity, boolean eyesUnderWater) {
        return !aquaAffinity || eyesUnderWater;
    }

    /** Pure: the level the tool may carry, given the level it carries and the module's present one. */
    public static int allowedLevel(int carried, int moduleLevel) {
        return Math.max(0, Math.min(carried, moduleLevel));
    }

    /** In place of the active tick's drain: nothing is drained per tick; Numina's own call when the rule is off. */
    public static double tickDrain(LivingEntity entity, double price) {
        if (enabled()) {
            SPARED.increment();
            return 0.0;
        }
        return ElectricItemUtils.drainPlayerEnergy(entity, price);
    }

    /** Head of the working-out of one block's drops for an entity and a tool (server side: the method takes a server level). */
    public static void dropping(BlockState state, Entity entity, ItemStack tool) {
        if (!(entity instanceof Player player) || tool == null || tool.isEmpty() || !tool.isEnchanted() || state.isAir()) {
            return;
        }
        CompoundTag tag = tool.getTag();
        if (tag == null || !tag.contains(MODULAR_ITEM_TAG) || player.getAbilities().instabuild || !enabled()) {
            return;
        }
        tool.getCapability(ForgeCapabilities.ITEM_HANDLER).filter(IModularItem.class::isInstance).map(IModularItem.class::cast).ifPresent(item -> {
            Set<Enchantment> installed = new HashSet<>();
            for (ItemStack moduleStack : item.getInstalledModulesOfType(IEnchantmentModule.class)) {
                moduleStack.getCapability(NuminaCapabilities.POWER_MODULE).filter(IEnchantmentModule.class::isInstance).map(IEnchantmentModule.class::cast)
                        .ifPresent(module -> {
                            installed.add(module.getEnchantment());
                            charge(player, tool, module);
                        });
            }
            // a module's enchantment whose module has left the tool since the tick that put it on
            for (Enchantment marked : EnchantmentKeeper.markedEnchantments(tool)) {
                if (!installed.contains(marked) && EnchantmentKeeper.remove(tool, marked)) {
                    LAPSED.increment();
                }
            }
        });
    }

    private static void charge(Player player, ItemStack tool, IEnchantmentModule module) {
        Enchantment enchantment = module.getEnchantment();
        int carried = EnchantmentHelper.getTagEnchantmentLevel(enchantment, tool);
        if (carried <= 0) {
            return;
        }
        if (!module.isModuleOnline()) {
            // switched off since the tick that put the enchantment on: the module's own enchantment goes, another's stays
            if (EnchantmentKeeper.marked(tool, enchantment) && EnchantmentKeeper.remove(tool, enchantment)) {
                LAPSED.increment();
            }
            return;
        }
        int allowed = allowedLevel(carried, module.getLevel());
        if (allowed < carried) {
            setLevel(tool, enchantment, allowed); // turned down since the tick: the price asked below is for the present level
            LAPSED.increment();
            if (allowed <= 0) {
                return;
            }
        }
        if (!inUse(enchantment == Enchantments.AQUA_AFFINITY, player.isEyeInFluid(FluidTags.WATER))) {
            return;
        }
        int price = module.getEnergyUsage();
        if (pays(ElectricItemUtils.getPlayerEnergy(player), price)) {
            ElectricItemUtils.drainPlayerEnergy(player, price);
            CHARGED.increment();
        } else if (EnchantmentKeeper.remove(tool, enchantment)) {
            UNPAID.increment();
        }
    }

    /** Sets one enchantment's level on the stack; zero or less takes it off. */
    private static void setLevel(ItemStack tool, Enchantment enchantment, int level) {
        if (level <= 0) {
            EnchantmentKeeper.remove(tool, enchantment);
            return;
        }
        Map<Enchantment, Integer> enchantments = EnchantmentHelper.getEnchantments(tool);
        enchantments.put(enchantment, level);
        EnchantmentHelper.setEnchantments(enchantments, tool);
    }

    /** How many per-tick drains were left out. */
    public static long spared() {
        return SPARED.sum();
    }

    /** How many times a module's price was charged for a block. */
    public static long charged() {
        return CHARGED.sum();
    }

    /** How many times an enchantment was taken off the tool because the suit had not the price for the block. */
    public static long unpaid() {
        return UNPAID.sum();
    }

    /** How many times an enchantment was taken off or cut because its module was off, gone or turned down since the tick. */
    public static long lapsed() {
        return LAPSED.sum();
    }
}
