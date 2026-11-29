package com.mrgregles.bsp_mod_fixes.gametest;

import com.mrgregles.bsp_mod_fixes.BSPModFixes;
import com.mrgregles.bsp_mod_fixes.FixesConfig;
import com.mrgregles.bsp_mod_fixes.MixinFixPlugin;
import com.mrgregles.bsp_mod_fixes.fix.Fixes;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.DebugModuleSilence;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.FistOwnMode;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.InvisibilityPower;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.ModuleOwnDefault;
import lehjr.numina.common.capabilities.NuminaCapabilities;
import lehjr.numina.common.capabilities.inventory.modechanging.IModeChangingItem;
import lehjr.numina.common.capabilities.module.powermodule.IPowerModule;
import lehjr.numina.common.capabilities.module.rightclick.IRightClickModule;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * MF-54: the state fixes from MF-49's list. F-61 each fist its own active mode, F-62 each module its own first on/off state,
 * F-63 Invisibility's price and hiding rule, F-64 the Debug Module. Real Numina and Powersuits items on mock players. With
 * {@code -PskipFixes=} naming a fix's mixins its test asserts the patched mod as shipped instead.
 */
@GameTestHolder(BSPModFixes.MODID)
@PrefixGameTestTemplate(false)
public class ModuleStateGameTests {
    private static final ResourceLocation LUX = ResourceLocation.fromNamespaceAndPath("powersuits", "luxcapacitor_module");
    private static final ResourceLocation BLINK = ResourceLocation.fromNamespaceAndPath("powersuits", "blink_drive");
    private static final ResourceLocation MOB_REPULSOR = ResourceLocation.fromNamespaceAndPath("powersuits", "mob_repulsor");
    private static final ResourceLocation INVISIBILITY = ResourceLocation.fromNamespaceAndPath("powersuits", "invisibility");
    private static final ResourceLocation DEBUG = ResourceLocation.fromNamespaceAndPath("powersuits", "debug_module");

    private static boolean fixOn(GameTestHelper h, String id) {
        boolean on = !Fixes.skipped().containsKey(id);
        h.assertTrue(on || Fixes.skipped().get(id).equals(MixinFixPlugin.SKIP_REASON), id + " is applied or switched off for this run: " + Fixes.skipped());
        return on;
    }

    private static ItemStack stack(ResourceLocation id) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(id));
    }

    private static IModeChangingItem mode(ServerPlayer p) {
        return p.getMainHandItem().getCapability(ForgeCapabilities.ITEM_HANDLER).filter(IModeChangingItem.class::isInstance).map(IModeChangingItem.class::cast).orElseThrow();
    }

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void each_fist_keeps_its_own_active_mode(GameTestHelper h) {
        boolean fixOn = fixOn(h, FistOwnMode.ID);
        ServerPlayer a = Suits.holding(h, Suits.RAILGUN, LUX, BLINK, Suits.BATTERY);
        ServerPlayer b = Suits.holding(h, Suits.RAILGUN, LUX, BLINK, Suits.BATTERY);
        int railgun = mode(a).findInstalledModule(Suits.RAILGUN);
        int blink = mode(a).findInstalledModule(BLINK);
        h.assertTrue(railgun >= 0 && blink >= 0 && railgun != blink, "both fists carry a Rail Gun and a Blink Drive in different slots: " + railgun + ", " + blink);
        mode(a).setActiveMode(railgun);
        h.assertTrue(mode(a).getActiveMode() == railgun, "A's fist is set to the Rail Gun");
        mode(b).setActiveMode(blink);
        int aAfterB = mode(a).getActiveMode();
        boolean aStillRailgun = mode(a).getActiveModule().is(ForgeRegistries.ITEMS.getValue(Suits.RAILGUN));
        Suits.energy(a); // an energy query rebuilds A's fist from its NBT
        int bAfterA = mode(b).getActiveMode();
        if (fixOn) {
            h.assertTrue(mode(a).getActiveMode() == railgun, "A's own rebuild keeps A's mode: " + mode(a).getActiveMode());
            ItemStack copy = a.getMainHandItem().copy();
            h.assertTrue(copy.getCapability(ForgeCapabilities.ITEM_HANDLER).filter(IModeChangingItem.class::isInstance).map(IModeChangingItem.class::cast)
                    .orElseThrow().getActiveMode() == railgun, "a copy of A's fist carries A's mode (it is saved in the fist's NBT)");
            // a fist with no right-click module never has a mode: saving it must not rebuild it and drop what was just installed
            ServerPlayer plain = Suits.holding(h, Suits.BATTERY);
            h.assertTrue(mode(plain).getActiveMode() == FistOwnMode.NONE, "a fist with only a battery has no mode");
            Suits.install(Suits.modular(plain, EquipmentSlot.MAINHAND), Suits.FORTUNE);
            Suits.install(Suits.modular(plain, EquipmentSlot.MAINHAND), Suits.SILK_TOUCH);
            String saved = String.valueOf(plain.getMainHandItem().getTagElement("MMModItem"));
            h.assertTrue(saved.contains("battery_basic") && saved.contains("fortune") && saved.contains("silk_touch") && !saved.contains("Mode"),
                    "every module installed into a fist with no mode is saved, and no mode is written: " + saved);
        }
        if (fixOn) {
            h.assertTrue(aAfterB == railgun && aStillRailgun, "B choosing the Blink Drive leaves A's fist on the Rail Gun: A answers " + aAfterB);
            h.assertTrue(bAfterA == blink, "and A's fist being rebuilt leaves B's on the Blink Drive: B answers " + bAfterA);
        } else {
            h.assertTrue(aAfterB == blink && !aStillRailgun && bAfterA == railgun, "as shipped each fist answers the other's mode: A " + aAfterB + ", B " + bAfterA);
        }
        h.succeed();
    }

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void a_new_module_starts_in_its_own_state(GameTestHelper h) {
        boolean fixOn = fixOn(h, ModuleOwnDefault.ID);
        // a Shock Absorber (default on) whose capability is built before a Mob Repulsor's (default off) and first read after it
        ItemStack absorber = stack(Suits.SHOCK_ABSORBER);
        LazyOptional<IPowerModule> absorberCap = absorber.getCapability(NuminaCapabilities.POWER_MODULE);
        boolean repulsorOn = stack(MOB_REPULSOR).getCapability(NuminaCapabilities.POWER_MODULE).map(IPowerModule::isModuleOnline).orElseThrow();
        boolean absorberOn = absorberCap.map(IPowerModule::isModuleOnline).orElseThrow();
        // a Silk Touch (default off) built before a Shock Absorber and first read after it
        ItemStack silk = stack(Suits.SILK_TOUCH);
        LazyOptional<IPowerModule> silkCap = silk.getCapability(NuminaCapabilities.POWER_MODULE);
        stack(Suits.SHOCK_ABSORBER).getCapability(NuminaCapabilities.POWER_MODULE).map(IPowerModule::isModuleOnline).orElseThrow();
        boolean silkOn = silkCap.map(IPowerModule::isModuleOnline).orElseThrow();
        h.assertFalse(repulsorOn, "a Mob Repulsor read alone starts off");
        if (fixOn) {
            h.assertTrue(absorberOn, "the Shock Absorber starts on whatever was built after it: " + absorber.getTag());
            h.assertFalse(silkOn, "the Silk Touch starts off whatever was built after it: " + silk.getTag());
        } else {
            h.assertTrue(!absorberOn && silkOn, "as shipped each takes the other module's default: absorber " + absorberOn + ", silk touch " + silkOn);
        }
        h.succeed();
    }

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void invisibility_costs_its_configured_price_and_hides_only_the_invisible(GameTestHelper h) {
        h.assertTrue(InvisibilityPower.hides(true, true, true), "the rule: a wearer who is invisible is hidden");
        h.assertFalse(InvisibilityPower.hides(true, true, false), "one who is not invisible (no energy) is not");
        h.assertFalse(InvisibilityPower.hides(true, false, true), "nothing is hidden that Powersuits would not hide");
        h.assertTrue(InvisibilityPower.hides(false, true, false), "with the switch off Powersuits' rule stands");
        boolean fixOn = fixOn(h, InvisibilityPower.ID);
        boolean saved = FixesConfig.PS_INVISIBILITY_NEEDS_POWER.get();
        try {
            FixesConfig.PS_INVISIBILITY_NEEDS_POWER.set(true);
            ServerPlayer p = Suits.wearing(h, EquipmentSlot.CHEST, Suits.CHESTPLATE, Suits.BATTERY, INVISIBILITY);
            Suits.modular(p, EquipmentSlot.CHEST).toggleModule(INVISIBILITY, true);
            double price = Suits.module(p, EquipmentSlot.CHEST, INVISIBILITY).applyPropertyModifiers(InvisibilityPower.PRICE_PROPERTY);
            h.assertTrue(price > 0 && price != 50.0, "the configured price is not Powersuits' fixed 50: " + price);
            Suits.charge(p, 100_000);
            double before = Suits.energy(p);
            MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, p));
            double drained = before - Suits.energy(p);
            h.assertTrue(p.hasEffect(MobEffects.INVISIBILITY), "a powered tick gives the effect");
            if (fixOn) {
                h.assertTrue(drained == price, "and costs the configured price: " + drained + " of " + price);
                // the price is also what the module asks for: 60 FE is over Powersuits' 50 and under the configured price
                ServerPlayer low = Suits.wearing(h, EquipmentSlot.CHEST, Suits.CHESTPLATE, Suits.BATTERY, INVISIBILITY);
                Suits.modular(low, EquipmentSlot.CHEST).toggleModule(INVISIBILITY, true);
                Suits.charge(low, 60);
                MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.START, low));
                h.assertTrue(price <= 60 || (!low.hasEffect(MobEffects.INVISIBILITY) && Suits.energy(low) == 60), "with less than the configured price there is no effect and no drain: "
                        + low.hasEffect(MobEffects.INVISIBILITY) + ", " + Suits.energy(low));
                FixesConfig.PS_INVISIBILITY_NEEDS_POWER.set(false);
                h.assertTrue(InvisibilityPower.price(Suits.module(p, EquipmentSlot.CHEST, INVISIBILITY), 50.0) == 50.0, "with the switch off the price is Powersuits' 50");
            } else {
                h.assertTrue(drained == 50.0, "as shipped it costs the fixed 50: " + drained);
            }
        } finally {
            FixesConfig.PS_INVISIBILITY_NEEDS_POWER.set(saved);
        }
        h.succeed();
    }

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void the_debug_modules_click_does_nothing(GameTestHelper h) {
        boolean fixOn = fixOn(h, DebugModuleSilence.ID);
        boolean saved = FixesConfig.PS_DEBUG_MODULE_SILENT.get();
        try {
            FixesConfig.PS_DEBUG_MODULE_SILENT.set(true);
            ServerPlayer p = MockPlayers.serverPlayer(h, GameType.SURVIVAL);
            ItemStack debug = stack(DEBUG);
            p.setItemInHand(InteractionHand.MAIN_HAND, debug);
            long silenced = DebugModuleSilence.silenced();
            InteractionResult item = debug.getItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND).getResult();
            InteractionResult module = debug.getCapability(NuminaCapabilities.POWER_MODULE).filter(IRightClickModule.class::isInstance).map(IRightClickModule.class::cast)
                    .map(click -> click.use(debug, h.getLevel(), p, InteractionHand.MAIN_HAND).getResult()).orElseThrow();
            if (fixOn) {
                h.assertTrue(item == InteractionResult.PASS && module == InteractionResult.PASS && DebugModuleSilence.silenced() == silenced + 2,
                        "both clicks pass and are counted as silenced: " + item + ", " + module);
                net.minecraft.world.item.context.UseOnContext onBlock = new net.minecraft.world.item.context.UseOnContext(p, InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(p.position(), net.minecraft.core.Direction.UP, p.blockPosition().below(), false));
                IRightClickModule click = debug.getCapability(NuminaCapabilities.POWER_MODULE).filter(IRightClickModule.class::isInstance).map(IRightClickModule.class::cast).orElseThrow();
                h.assertTrue(click.useOn(onBlock) == InteractionResult.PASS && click.onItemUseFirst(debug, onBlock) == InteractionResult.PASS
                        && DebugModuleSilence.silenced() == silenced + 4, "the two block-click methods pass and are counted too");
                silenced += 2;
                FixesConfig.PS_DEBUG_MODULE_SILENT.set(false);
                debug.getItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
                h.assertTrue(DebugModuleSilence.silenced() == silenced + 2, "with the switch off the click is Powersuits' again (it prints the inventory)");
            } else {
                h.assertTrue(DebugModuleSilence.silenced() == silenced, "as shipped nothing is silenced (the clicks print the inventory)");
            }
        } finally {
            FixesConfig.PS_DEBUG_MODULE_SILENT.set(saved);
        }
        h.succeed();
    }
}
