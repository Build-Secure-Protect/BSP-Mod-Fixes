package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import lehjr.numina.common.capabilities.NuminaCapabilities;
import lehjr.numina.common.capabilities.inventory.modularitem.IModularItem;
import lehjr.numina.common.capabilities.module.blockbreaking.IBlockBreakingModule;
import lehjr.numina.common.energy.ElectricItemUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.player.PlayerEvent;

import java.util.concurrent.atomic.LongAdder;

/**
 * F-69 (Modular Powersuits 2.3.13): the Shears module works on blocks. The Power Fist never answers Forge's
 * {@code shears_dig} question, which is what a block's drops ask the tool: with the module a cobweb gave string, leaves and
 * grass nothing. Only cobwebs were sped up, and the module's {@code mineBlock} charges nothing. Shearing animals is a
 * different path and is untouched. Mod at fault: Modular Powersuits.
 *
 * <p>The fix ({@code PowersuitsFistShearsMixin} and a break-speed listener):
 * <ul>
 * <li>{@link #begin}, at the head of the fist's {@code mineBlock}, which Minecraft calls for the player's block right before
 *     it makes that block's drops: when the fist has the module switched on, the break is noted for this thread and tick,
 *     and a block that vanilla shears break faster (leaves, cobwebs, wool, vines) is charged the module's price there;</li>
 * <li>{@link #shears}, the fist's answer to {@code shears_dig}: yes for a noted break that is paid for; a block not charged
 *     yet (grass, ferns: shear drops at no extra speed) is charged at the first such question. Without the energy the
 *     answer is no and nothing is charged. A note ends when the next break by a fist starts ({@link #end}, at the head of
 *     the fist's {@code onBlockStartBreak}, so a mining enhancement's extra blocks never ride on an earlier break's note)
 *     and at the latest with its tick; without a note the answer is no, so nothing else sees a fist as shears;</li>
 * <li>{@link #onBreakSpeed}: with the module switched on and the energy for it, a block that vanilla shears break faster
 *     breaks at least that fast.</li>
 * </ul>
 * Switch {@code [powersuits] shearsGiveShearDrops}.
 */
public final class ShearsDrops {
    public static final String ID = "F-69";
    public static final String WHAT = "the Shears module works on blocks: leaves, cobwebs, grass and vines drop what shears give, at shears' speed, for the module's price a block (the fist never answered as shears and charged nothing)";
    public static final String TARGET = "Modular Powersuits 2.3.13";

    private static final ResourceLocation MODULE = ResourceLocation.fromNamespaceAndPath("powersuits", "shears");
    private static final ItemStack VANILLA_SHEARS = new ItemStack(Items.SHEARS);
    private static final ThreadLocal<Grant> GRANT = new ThreadLocal<>();
    private static final LongAdder CHARGED = new LongAdder();

    /** One break by one player in one tick. */
    private static final class Grant {
        final Player player;
        final long gameTime;
        final int price;
        boolean paid;
        boolean refused;

        Grant(Player player, long gameTime, int price) {
            this.player = player;
            this.gameTime = gameTime;
            this.price = price;
        }
    }

    private ShearsDrops() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_SHEARS_GIVE_SHEAR_DROPS.get();
    }

    /** Pure: whether the suit's energy pays the module's price. */
    public static boolean pays(double energy, int price) {
        return energy >= price;
    }

    /** Pure: the speed the listener leaves: at least what vanilla shears would give the same swing. */
    public static float speed(float original, float current, float shearsSpeed) {
        return shearsSpeed > 1.0f ? Math.max(current, original * shearsSpeed) : current;
    }

    /** How fast vanilla shears break this block (1 for a block they do not speed up). */
    public static float shearsSpeed(BlockState state) {
        return VANILLA_SHEARS.getDestroySpeed(state);
    }

    /** The fist's Shears module when it is installed and switched on, or null. */
    public static IBlockBreakingModule module(ItemStack fist) {
        if (fist.isEmpty()) {
            return null;
        }
        return fist.getCapability(ForgeCapabilities.ITEM_HANDLER).filter(IModularItem.class::isInstance).map(IModularItem.class::cast)
                .map(item -> item.getOnlineModuleOrEmpty(MODULE))
                .flatMap(stack -> stack.getCapability(NuminaCapabilities.POWER_MODULE).filter(IBlockBreakingModule.class::isInstance).map(IBlockBreakingModule.class::cast))
                .orElse(null);
    }

    /** Head of the fist's {@code onBlockStartBreak}, the first thing a break does: whatever an earlier break noted is over. */
    public static void end() {
        GRANT.remove();
    }

    /** Head of the fist's {@code mineBlock}. */
    public static void begin(ItemStack fist, Level level, BlockState state, LivingEntity miner) {
        GRANT.remove();
        if (level.isClientSide || !enabled() || !(miner instanceof Player player)) {
            return;
        }
        IBlockBreakingModule shears = module(fist);
        if (shears == null) {
            return;
        }
        Grant grant = new Grant(player, level.getGameTime(), shears.getEnergyUsage());
        GRANT.set(grant);
        if (shearsSpeed(state) > 1.0f) {
            charge(grant);
        }
    }

    /** The fist's answer to a tool action. */
    public static boolean shears(ToolAction action) {
        if (!ToolActions.SHEARS_DIG.equals(action)) {
            return false;
        }
        Grant grant = GRANT.get();
        if (grant == null) {
            return false;
        }
        if (grant.player.level().getGameTime() != grant.gameTime) {
            GRANT.remove();
            return false;
        }
        return charge(grant);
    }

    private static boolean charge(Grant grant) {
        if (grant.paid || grant.refused) {
            return grant.paid;
        }
        if (!pays(ElectricItemUtils.getPlayerEnergy(grant.player), grant.price)) {
            grant.refused = true;
            return false;
        }
        ElectricItemUtils.drainPlayerEnergy(grant.player, grant.price);
        grant.paid = true;
        CHARGED.increment();
        return true;
    }

    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (!enabled()) {
            return;
        }
        float shearsSpeed = shearsSpeed(event.getState());
        if (shearsSpeed <= 1.0f) {
            return;
        }
        Player player = event.getEntity();
        IBlockBreakingModule shears = module(player.getMainHandItem());
        if (shears == null || !pays(ElectricItemUtils.getPlayerEnergy(player), shears.getEnergyUsage())) {
            return;
        }
        event.setNewSpeed(speed(event.getOriginalSpeed(), event.getNewSpeed(), shearsSpeed));
    }

    /** How many blocks were charged the module's price so far. */
    public static long charged() {
        return CHARGED.sum();
    }
}
