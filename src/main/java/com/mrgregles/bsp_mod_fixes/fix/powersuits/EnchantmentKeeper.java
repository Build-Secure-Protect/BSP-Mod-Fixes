package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import lehjr.numina.common.capabilities.NuminaCapabilities;
import lehjr.numina.common.capabilities.inventory.modularitem.IModularItem;
import lehjr.numina.common.capabilities.module.enchantment.IEnchantmentModule;
import lehjr.numina.common.energy.ElectricItemUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.LongAdder;

/**
 * F-60 (Numina 2.3.13 and Modular Powersuits 2.3.13): a module's enchantment is on the Power Fist only while the module is
 * installed, switched on and powered. Fortune, Silk Touch and Aqua Affinity are Numina {@code EnchantmentModule}s: the
 * active tick, on the server, adds the enchantment to the fist and drains the price when the suit's energy is above the
 * price, and does nothing otherwise; the inactive tick (installed and switched off) removes it. So with an empty battery the
 * enchantment stayed, and once the module was salvaged no tick of it ran again and the fist kept Fortune III or Silk Touch
 * for good, free (MF-51's measurement). Mod at fault: Numina, whose module never takes back what it gave.
 *
 * <p>Two rules, through {@code NuminaEnchantmentModuleMixin} and a player tick handler. At the head of the active tick, on
 * the server: when the suit's energy is not above the price ({@link #powered}, Numina's own test), the enchantment is
 * removed and the tick ends; when it is, the fist is marked as carrying this module's enchantment (a list of enchantment ids
 * in the fist's tag, {@link #MARK}). At the end of each player tick, on the server, a held fist that is marked is checked
 * ({@link #enforce}): an enchantment in the mark that no installed enchantment module provides is taken off the fist and out
 * of the mark. At the return of the inactive tick a marked enchantment is taken off too: Numina removes it there only when
 * its own flags say so, and they are lost when the module was on for a single tick. Only marked enchantments are touched, so
 * an enchantment of another kind put on a fist by other means is left alone, and so is one a module left on a fist before
 * this fix; the same enchantment a module has marked is the module's, whoever else added it. The checks run in a module's
 * tick and for an item a player holds: a fist put away keeps what it carries until it is next held. How the price is
 * charged is {@link EnchantmentCharge}'s matter (F-79; D207 had kept it per tick); it reads the mark too, so the mark is
 * written while either rule is on. Switch
 * {@code [powersuits] enchantmentNeedsModuleAndEnergy}.
 */
public final class EnchantmentKeeper {
    public static final String ID = "F-60";
    public static final String WHAT = "a Fortune, Silk Touch or Aqua Affinity module's enchantment is taken off the held Power Fist when the suit has not the energy for it, when the module is switched off and when the module has left the fist (Numina left it on with an empty battery, and for good once the module was salvaged)";
    public static final String TARGET = "Numina 2.3.13";

    /** In the fist's own tag: the ids of the enchantments a module put on it. */
    public static final String MARK = "bsp_mod_fixes_moduleEnchantments";

    private static final LongAdder UNPOWERED = new LongAdder();
    private static final LongAdder ORPHANED = new LongAdder();
    private static final LongAdder SWITCHED_OFF = new LongAdder();

    private EnchantmentKeeper() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_ENCHANTMENT_NEEDS_MODULE_AND_ENERGY.get();
    }

    /** Pure: Numina's own test for the active tick: the suit's energy is above the module's price. */
    public static boolean powered(double energy, int price) {
        return energy > price;
    }

    /** Head of the module's active tick: true when the tick is ended here, the enchantment removed for want of energy. */
    public static boolean activeTick(IEnchantmentModule module, Player player, ItemStack fist) {
        if (player.level().isClientSide) {
            return false;
        }
        boolean keeps = enabled();
        if (!keeps && !EnchantmentCharge.enabled()) {
            return false;
        }
        Enchantment enchantment = module.getEnchantment();
        if (powered(ElectricItemUtils.getPlayerEnergy(player), module.getEnergyUsage())) {
            mark(fist, enchantment, true); // F-79 reads the mark too: what a module put on the fist is the module's to be paid for
            return false;
        }
        if (!keeps) {
            return false;
        }
        if (remove(fist, enchantment)) {
            UNPOWERED.increment();
        }
        mark(fist, enchantment, false);
        return true;
    }

    /**
     * Return of the module's inactive tick (installed and switched off). Numina removes the enchantment there only when its
     * own two flags say it added it, and those flags are lost when the fist's modules are rebuilt from its NBT between the
     * tick that added and this one (a module switched off after a single active tick). So a marked enchantment is taken off
     * here whatever the flags said, and then the mark.
     */
    public static void inactiveTick(IEnchantmentModule module, Player player, ItemStack fist) {
        if (player.level().isClientSide || !enabled()) {
            return;
        }
        Enchantment enchantment = module.getEnchantment();
        if (marked(fist, enchantment) && remove(fist, enchantment)) {
            SWITCHED_OFF.increment();
        }
        mark(fist, enchantment, false);
    }

    /** Whether the fist's mark lists this enchantment. */
    static boolean marked(ItemStack fist, Enchantment enchantment) {
        ResourceLocation id = ForgeRegistries.ENCHANTMENTS.getKey(enchantment);
        CompoundTag tag = fist.getTag();
        return id != null && tag != null && tag.contains(MARK, Tag.TAG_LIST) && tag.getList(MARK, Tag.TAG_STRING).contains(StringTag.valueOf(id.toString()));
    }

    /** The enchantments the fist's mark lists. */
    static Set<Enchantment> markedEnchantments(ItemStack fist) {
        Set<Enchantment> out = new HashSet<>();
        CompoundTag tag = fist.getTag();
        if (tag != null && tag.contains(MARK, Tag.TAG_LIST)) {
            ListTag marked = tag.getList(MARK, Tag.TAG_STRING);
            for (int i = 0; i < marked.size(); i++) {
                ResourceLocation id = ResourceLocation.tryParse(marked.getString(i));
                Enchantment enchantment = id == null ? null : ForgeRegistries.ENCHANTMENTS.getValue(id);
                if (enchantment != null) {
                    out.add(enchantment);
                }
            }
        }
        return out;
    }

    /** The player tick's end, server side: the held items are checked. */
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide || !enabled()) {
            return;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            enforce(event.player.getItemInHand(hand));
        }
    }

    /** Takes off a marked item every marked enchantment that no installed enchantment module provides; the number taken off. */
    public static int enforce(ItemStack fist) {
        CompoundTag tag = fist.getTag();
        if (tag == null || !tag.contains(MARK, Tag.TAG_LIST)) {
            return 0;
        }
        ListTag marked = tag.getList(MARK, Tag.TAG_STRING);
        Set<Enchantment> provided = new HashSet<>();
        fist.getCapability(ForgeCapabilities.ITEM_HANDLER).filter(IModularItem.class::isInstance).map(IModularItem.class::cast).ifPresent(item -> {
            for (ItemStack module : item.getInstalledModulesOfType(IEnchantmentModule.class)) {
                module.getCapability(NuminaCapabilities.POWER_MODULE).filter(IEnchantmentModule.class::isInstance).map(IEnchantmentModule.class::cast)
                        .ifPresent(m -> provided.add(m.getEnchantment()));
            }
        });
        int taken = 0;
        for (int i = marked.size() - 1; i >= 0; i--) {
            ResourceLocation id = ResourceLocation.tryParse(marked.getString(i));
            Enchantment enchantment = id == null ? null : ForgeRegistries.ENCHANTMENTS.getValue(id);
            if (enchantment != null && provided.contains(enchantment)) {
                continue;
            }
            if (enchantment != null && remove(fist, enchantment)) {
                taken++;
                ORPHANED.increment();
            }
            marked.remove(i);
        }
        if (marked.isEmpty()) {
            tag.remove(MARK);
        }
        return taken;
    }

    /** Adds the enchantment's id to the fist's mark, or takes it out. */
    static void mark(ItemStack fist, Enchantment enchantment, boolean carries) {
        ResourceLocation id = ForgeRegistries.ENCHANTMENTS.getKey(enchantment);
        if (id == null || fist.isEmpty()) {
            return;
        }
        CompoundTag tag = fist.getTag();
        boolean has = tag != null && tag.contains(MARK, Tag.TAG_LIST);
        if (!carries && !has) {
            return;
        }
        ListTag marked = has ? tag.getList(MARK, Tag.TAG_STRING) : new ListTag();
        StringTag entry = StringTag.valueOf(id.toString());
        boolean listed = marked.contains(entry);
        if (carries && !listed) {
            marked.add(entry);
            fist.getOrCreateTag().put(MARK, marked);
        } else if (!carries && listed) {
            marked.remove(entry);
            if (marked.isEmpty()) {
                tag.remove(MARK);
            }
        }
    }

    /** Takes one enchantment off the stack; true when it was on it. */
    static boolean remove(ItemStack fist, Enchantment enchantment) {
        Map<Enchantment, Integer> enchantments = EnchantmentHelper.getEnchantments(fist);
        if (enchantments.remove(enchantment) == null) {
            return false;
        }
        EnchantmentHelper.setEnchantments(enchantments, fist);
        return true;
    }

    /** How many times an enchantment was taken off for want of energy. */
    public static long unpowered() {
        return UNPOWERED.sum();
    }

    /** How many times a marked enchantment was taken off in a switched-off module's tick that Numina's own flags had missed. */
    public static long switchedOff() {
        return SWITCHED_OFF.sum();
    }

    /** How many times an enchantment was taken off a fist whose module had gone. */
    public static long orphaned() {
        return ORPHANED.sum();
    }
}
