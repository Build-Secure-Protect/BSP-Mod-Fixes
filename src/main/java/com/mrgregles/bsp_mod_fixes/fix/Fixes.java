package com.mrgregles.bsp_mod_fixes.fix;

import com.mojang.logging.LogUtils;
import com.mrgregles.bsp_mod_fixes.fix.aae.QuantumAbsorption;
import com.mrgregles.bsp_mod_fixes.MixinFixPlugin;
import com.mrgregles.bsp_mod_fixes.fix.chunks.ChunkWatch;
import com.mrgregles.bsp_mod_fixes.fix.chunks.OffThreadTracer;
import com.mrgregles.bsp_mod_fixes.fix.chunks.UnloadIteration;
import com.mrgregles.bsp_mod_fixes.fix.cm.CmGate;
import com.mrgregles.bsp_mod_fixes.fix.cm.LoadSaves;
import com.mrgregles.bsp_mod_fixes.fix.cm.PreviewLeak;
import com.mrgregles.bsp_mod_fixes.fix.cm.PreviewRules;
import com.mrgregles.bsp_mod_fixes.fix.cm.RoomHolds;
import com.mrgregles.bsp_mod_fixes.fix.cm.RoomLoader;
import com.mrgregles.bsp_mod_fixes.fix.deepresonance.PlaceEventLevel;
import com.mrgregles.bsp_mod_fixes.fix.emi.AmountLine;
import com.mrgregles.bsp_mod_fixes.fix.emi.EmiGate;
import com.mrgregles.bsp_mod_fixes.fix.emi.ExtrasFix;
import com.mrgregles.bsp_mod_fixes.fix.emi.NullStack;
import com.mrgregles.bsp_mod_fixes.fix.emi.SlotViews;
import com.mrgregles.bsp_mod_fixes.fix.emi.TextWidgets;
import com.mrgregles.bsp_mod_fixes.fix.emi.TooltipBuilderFix;
import com.mrgregles.bsp_mod_fixes.fix.emi.TransferSlots;
import com.mrgregles.bsp_mod_fixes.fix.evolvedmekanism.ElytraCurioRegistration;
import com.mrgregles.bsp_mod_fixes.fix.gobber.DragonFlightSends;
import com.mrgregles.bsp_mod_fixes.fix.integrateddynamics.DanglingParts;
import com.mrgregles.bsp_mod_fixes.fix.integrateddynamics.OrphanRemoval;
import com.mrgregles.bsp_mod_fixes.fix.ironfurnaces.FurnaceListNames;
import com.mrgregles.bsp_mod_fixes.fix.ironfurnaces.FurnaceListRepair;
import com.mrgregles.bsp_mod_fixes.fix.ironfurnaces.IronFurnacesGate;
import com.mrgregles.bsp_mod_fixes.fix.mffs.FieldLimit;
import com.mrgregles.bsp_mod_fixes.fix.mffs.FieldSync;
import com.mrgregles.bsp_mod_fixes.fix.mffs.LoadedField;
import com.mrgregles.bsp_mod_fixes.fix.mffs.MffsGate;
import com.mrgregles.bsp_mod_fixes.fix.mffs.SelectionThread;
import com.mrgregles.bsp_mod_fixes.fix.mffs.SpongeSampling;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.ArmorStandView;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.AutoFeederMode;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.BlinkLanding;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.ClimbAssistStep;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.CoolingPower;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.FistAquaAffinity;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.LeafBlower;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.ParachuteGlider;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.PoweredHarvest;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.RiftSafeSpot;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.SelectiveLimit;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.ShearsDrops;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.SprintBonus;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.SuitFov;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.ChargingBaseDrops;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.DebugModuleSilence;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.FistOwnMode;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.InvisibilityPower;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.ModuleOwnDefault;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.EnchantmentCharge;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.EnchantmentKeeper;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.InstallRecipeRoom;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.ModeChangeGuard;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.InstallScreenGuard;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.ProtectedBlocks;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.RailgunCooldown;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.RepulsorOwnBlock;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.RailgunShot;
import com.mrgregles.bsp_mod_fixes.fix.powersuits.SilkTouchConfigKey;
import com.mrgregles.bsp_mod_fixes.fix.jei.JeiStartGate;
import com.mrgregles.bsp_mod_fixes.fix.proxy.ClientGate;
import com.mrgregles.bsp_mod_fixes.fix.proxy.DeferredDisconnectScreen;
import com.mrgregles.bsp_mod_fixes.fix.proxy.StalePacketDrop;
import com.mrgregles.bsp_mod_fixes.fix.voltaic.CurioShielding;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The list of fixes this build carries, so the log says once at startup what is in place. A fix with event handlers registers
 * itself from {@link #registerEvents()}; a fix made of a mixin is recorded by the mixin config plugin the moment the mixin is
 * applied to its target ({@link #mixinApplied}). Targets that the patched mods use at setup (packet handlers, event handlers)
 * are patched before the report; module classes load the first time such a module exists in a world, so the report says that
 * those fixes apply when their target loads, and the application is logged then. The EMI fixes are gated by the plugin
 * ({@link EmiGate}) and are reported as skipped, with the reason, when EMI is absent or another version; so is the JEI fix
 * ({@code fix/jei/JeiGate}) without a JEI 15.74 build, the AdvancedAE fix ({@code fix/aae/AaeGate}) without AdvancedAE at
 * the pinned version, the Gobber fix ({@code fix/gobber/GobberGate}) without Gobber 2 at its pinned version, the Compact Machines fixes ({@code fix/cm/CmGate}) without Compact Machines at its pinned version, the MFFS fixes ({@code fix/mffs/MffsGate}) and the Deep Resonance fix ({@code fix/deepresonance/DeepResonanceGate}) and the Iron Furnaces fix ({@code fix/ironfurnaces/IronFurnacesGate}) the same way, the Voltaic fix ({@code fix/voltaic/VoltaicGate}) without Voltaic at its pinned version or without Mekanism and Curios, the Evolved Mekanism fix ({@code fix/evolvedmekanism/EvolvedMekanismGate}) without Evolved Mekanism at its pinned version or without Elytra Slot and Curios, and the fixes into client-only classes on a dedicated server ({@code fix/proxy/ClientGate}). Ids are
 * the F-n of the vault's Fix Log.
 */
public final class Fixes {
    /** The fixes' own logger, usable from the mixin plugin while classes are still being transformed. */
    public static final Logger LOGGER = LogUtils.getLogger();

    /** One fix: its id (F-n in the Fix Log), what it does, and the mod it patches. */
    public record Fix(String id, String what, String targetMod) {}

    /** The fix each mixin class (simple name) stands for. */
    private static final Map<String, Fix> MIXIN_FIXES = Map.ofEntries(
            Map.entry("CreativeInstallGuardMixin", new Fix(CreativeInstallGuard.ID, CreativeInstallGuard.WHAT, CreativeInstallGuard.TARGET)),
            Map.entry("TweakClampMixin", new Fix(TweakClamp.ID, TweakClamp.WHAT, TweakClamp.TARGET)),
            Map.entry("NuminaTickPhaseMixin", new Fix(TickPhaseFilter.ID, TickPhaseFilter.WHAT, TickPhaseFilter.TARGET)),
            Map.entry("PowersuitsLivingEventMixin", new Fix(LivingEventFilter.ID, LivingEventFilter.WHAT, LivingEventFilter.TARGET)),
            Map.entry("NightVisionTimingMixin", new Fix(NightVisionTiming.ID, NightVisionTiming.WHAT, NightVisionTiming.TARGET)),
            Map.entry("KineticGeneratorMixin", new Fix(KineticGenerator.ID, KineticGenerator.WHAT, KineticGenerator.TARGET)),
            Map.entry("MovementManagerFallMixin", new Fix(ShockAbsorber.ID, ShockAbsorber.WHAT, ShockAbsorber.TARGET)),
            Map.entry("EnergyShieldArmorMixin", new Fix(EnergyShield.ID, EnergyShield.WHAT, EnergyShield.TARGET)),
            Map.entry("EnergyShieldTickerMixin", new Fix(EnergyShield.ID, EnergyShield.WHAT, EnergyShield.TARGET)),
            Map.entry("NuminaFireClearMixin", new Fix(FireImmunityToggle.ID, FireImmunityToggle.WHAT, FireImmunityToggle.TARGET)),
            Map.entry("EmiNullStackMixin", new Fix(NullStack.ID, NullStack.WHAT, NullStack.TARGET)),
            Map.entry("EmiTooltipBuilderMixin", new Fix(TooltipBuilderFix.ID, TooltipBuilderFix.WHAT, TooltipBuilderFix.TARGET)),
            Map.entry("EmiSlotTooltipMixin", new Fix(AmountLine.ID, AmountLine.WHAT, AmountLine.TARGET)),
            Map.entry("EmiRecipeExtrasMixin", new Fix(ExtrasFix.ID, ExtrasFix.WHAT, ExtrasFix.TARGET)),
            Map.entry("EmiPlaceableMixin", new Fix(ExtrasFix.ID, ExtrasFix.WHAT, ExtrasFix.TARGET)),
            Map.entry("EmiTextWidgetMixin", new Fix(TextWidgets.ID, TextWidgets.WHAT, TextWidgets.TARGET)),
            Map.entry("EmiJemiSlotsViewMixin", new Fix(TransferSlots.ID, TransferSlots.WHAT, TransferSlots.TARGET)),
            Map.entry("EmiJemiSlotViewMixin", new Fix(SlotViews.ID, SlotViews.WHAT, SlotViews.TARGET)),
            Map.entry("EmiJemiSlotDrawableMixin", new Fix(SlotViews.ID, SlotViews.WHAT, SlotViews.TARGET)),
            Map.entry("ConnectionStalePacketMixin", new Fix(StalePacketDrop.ID, StalePacketDrop.WHAT, StalePacketDrop.TARGET)),
            Map.entry("DisconnectedScreenThreadMixin", new Fix(DeferredDisconnectScreen.ID, DeferredDisconnectScreen.WHAT, DeferredDisconnectScreen.TARGET)),
            Map.entry("JeiStartObserverMixin", new Fix(JeiStartGate.ID, JeiStartGate.WHAT, JeiStartGate.TARGET)),
            Map.entry("GliderFlyingSpeedMixin", new Fix(FlyingSpeedKeeper.ID, FlyingSpeedKeeper.WHAT, FlyingSpeedKeeper.TARGET)),
            Map.entry("SprintAssistFlyingSpeedMixin", new Fix(FlyingSpeedKeeper.ID, FlyingSpeedKeeper.WHAT, FlyingSpeedKeeper.TARGET)),
            Map.entry("JumpAssistFlyingSpeedMixin", new Fix(FlyingSpeedKeeper.ID, FlyingSpeedKeeper.WHAT, FlyingSpeedKeeper.TARGET)),
            Map.entry("AaeDamageAbsorptionMixin", new Fix(QuantumAbsorption.ID, QuantumAbsorption.WHAT, QuantumAbsorption.TARGET)),
            Map.entry("PowersuitsMeterMixin", new Fix(MeterGuard.ID, MeterGuard.WHAT, MeterGuard.TARGET)),
            Map.entry("GobberDragonFlightMixin", new Fix(DragonFlightSends.ID, DragonFlightSends.WHAT, DragonFlightSends.TARGET)),
            Map.entry("CmTunnelSaveMixin", new Fix(LoadSaves.ID, LoadSaves.WHAT, LoadSaves.TARGET)),
            Map.entry("CmChunkloadSaveMixin", new Fix(LoadSaves.ID, LoadSaves.WHAT, LoadSaves.TARGET)),
            Map.entry("CmRoomHoldMixin", new Fix(RoomHolds.ID, RoomHolds.WHAT, RoomHolds.TARGET)),
            Map.entry("CmChunkloadRuleMixin", new Fix(RoomHolds.ID, RoomHolds.WHAT, RoomHolds.TARGET)),
            Map.entry("CmPreviewCleanupMixin", new Fix(PreviewLeak.ID, PreviewLeak.WHAT, PreviewLeak.TARGET)),
            Map.entry("BufferBuilderAccessor", new Fix(PreviewLeak.ID, PreviewLeak.WHAT, PreviewLeak.TARGET)),
            Map.entry("CmPreviewRequestMixin", new Fix(PreviewRules.ID, PreviewRules.WHAT, PreviewRules.TARGET)),
            Map.entry("MffsSpongeMixin", new Fix(SpongeSampling.ID, SpongeSampling.WHAT, SpongeSampling.TARGET)),
            Map.entry("MffsFieldLimitMixin", new Fix(FieldLimit.ID, FieldLimit.WHAT, FieldLimit.TARGET)),
            Map.entry("MffsForceFieldSyncMixin", new Fix(FieldSync.ID, FieldSync.WHAT, FieldSync.TARGET)),
            Map.entry("MffsSelectionThreadMixin", new Fix(SelectionThread.ID, SelectionThread.WHAT, SelectionThread.TARGET)),
            Map.entry("MffsLoadedFieldMixin", new Fix(LoadedField.ID, LoadedField.WHAT, LoadedField.TARGET)),
            Map.entry("MffsFusionProjectMixin", new Fix(LoadedField.ID, LoadedField.WHAT, LoadedField.TARGET)),
            Map.entry("MffsFieldBlockLoadMixin", new Fix(LoadedField.ID, LoadedField.WHAT, LoadedField.TARGET)),
            Map.entry("DeepResonancePlaceEventMixin", new Fix(PlaceEventLevel.ID, PlaceEventLevel.WHAT, PlaceEventLevel.TARGET)),
            Map.entry("IronFurnacesListLoadMixin", new Fix(FurnaceListRepair.ID, FurnaceListRepair.WHAT, FurnaceListRepair.TARGET)),
            Map.entry("VoltaicCurioShieldingMixin", new Fix(CurioShielding.ID, CurioShielding.WHAT, CurioShielding.TARGET)),
            Map.entry("EvolvedMekanismElytraCurioMixin", new Fix(ElytraCurioRegistration.ID, ElytraCurioRegistration.WHAT, ElytraCurioRegistration.TARGET)),
            Map.entry("NuminaConfigTitleMixin", new Fix(SilkTouchConfigKey.ID, SilkTouchConfigKey.WHAT, SilkTouchConfigKey.TARGET)),
            Map.entry("PowersuitsRailgunUseMixin", new Fix(RailgunShot.ID, RailgunShot.WHAT, RailgunShot.TARGET)),
            Map.entry("PowersuitsRailgunCooldownMixin", new Fix(RailgunCooldown.ID, RailgunCooldown.WHAT, RailgunCooldown.TARGET)),
            Map.entry("LevelChunkUnloadMixin", new Fix(UnloadIteration.ID, UnloadIteration.WHAT, UnloadIteration.TARGET)),
            Map.entry("IdNetworkKillMixin", new Fix(DanglingParts.ID, DanglingParts.WHAT, DanglingParts.TARGET)),
            Map.entry("IdPartRemovalMixin", new Fix(OrphanRemoval.ID, OrphanRemoval.WHAT, OrphanRemoval.TARGET)),
            Map.entry("LevelChunkOffThreadMixin", new Fix(OffThreadTracer.ID, OffThreadTracer.WHAT, OffThreadTracer.TARGET)),
            Map.entry("DistanceManagerTicketMixin", new Fix(ChunkWatch.ID, ChunkWatch.WHAT, ChunkWatch.TARGET)),
            Map.entry("PowersuitsInstallMenuMixin", new Fix(InstallScreenGuard.ID, InstallScreenGuard.WHAT, InstallScreenGuard.TARGET)),
            Map.entry("NuminaModularItemMixin", new Fix(InstallScreenGuard.ID, InstallScreenGuard.WHAT, InstallScreenGuard.TARGET)),
            Map.entry("PowersuitsVeinMinerMixin", new Fix(ProtectedBlocks.ID, ProtectedBlocks.WHAT, ProtectedBlocks.TARGET)),
            Map.entry("PowersuitsTunnelBoreMixin", new Fix(ProtectedBlocks.ID, ProtectedBlocks.WHAT, ProtectedBlocks.TARGET)),
            Map.entry("PowersuitsLuxCapacitorMixin", new Fix(ProtectedBlocks.ID, ProtectedBlocks.WHAT, ProtectedBlocks.TARGET)),
            Map.entry("PowersuitsSpinningBladeMixin", new Fix(ProtectedBlocks.ID, ProtectedBlocks.WHAT, ProtectedBlocks.TARGET)),
            Map.entry("PowersuitsAutoFeederMixin", new Fix(AutoFeederMode.ID, AutoFeederMode.WHAT, AutoFeederMode.TARGET)),
            Map.entry("PowersuitsMobRepulsorMixin", new Fix(RepulsorOwnBlock.ID, RepulsorOwnBlock.WHAT, RepulsorOwnBlock.TARGET)),
            Map.entry("NuminaInstallRecipeMixin", new Fix(InstallRecipeRoom.ID, InstallRecipeRoom.WHAT, InstallRecipeRoom.TARGET)),
            Map.entry("NuminaModeChangeMixin", new Fix(ModeChangeGuard.ID, ModeChangeGuard.WHAT, ModeChangeGuard.TARGET)),
            Map.entry("NuminaChargingBaseMixin", new Fix(ChargingBaseDrops.ID, ChargingBaseDrops.WHAT, ChargingBaseDrops.TARGET)),
            Map.entry("NuminaEnchantmentModuleMixin", new Fix(EnchantmentKeeper.ID, EnchantmentKeeper.WHAT, EnchantmentKeeper.TARGET)),
            Map.entry(EnchantmentCharge.DRAIN_MIXIN, new Fix(EnchantmentCharge.ID, EnchantmentCharge.WHAT, EnchantmentCharge.TARGET)),
            Map.entry(EnchantmentCharge.CHARGE_MIXIN, new Fix(EnchantmentCharge.ID, EnchantmentCharge.WHAT, EnchantmentCharge.TARGET)),
            Map.entry("NuminaFistModeMixin", new Fix(FistOwnMode.ID, FistOwnMode.WHAT, FistOwnMode.TARGET)),
            Map.entry("NuminaModuleDefaultMixin", new Fix(ModuleOwnDefault.ID, ModuleOwnDefault.WHAT, ModuleOwnDefault.TARGET)),
            Map.entry("PowersuitsInvisibilityMixin", new Fix(InvisibilityPower.ID, InvisibilityPower.WHAT, InvisibilityPower.TARGET)),
            Map.entry("PowersuitsInvisibleRenderMixin", new Fix(InvisibilityPower.ID_RENDER, InvisibilityPower.WHAT_RENDER, InvisibilityPower.TARGET)),
            Map.entry("PowersuitsDebugModuleMixin", new Fix(DebugModuleSilence.ID, DebugModuleSilence.WHAT, DebugModuleSilence.TARGET)),
            Map.entry("PowersuitsDebugClickMixin", new Fix(DebugModuleSilence.ID, DebugModuleSilence.WHAT, DebugModuleSilence.TARGET)),
            Map.entry("NuminaArmorStandSlotMixin", new Fix(ArmorStandView.ID, ArmorStandView.WHAT, ArmorStandView.TARGET)),
            Map.entry("NuminaArmorStandMenuMixin", new Fix(ArmorStandView.ID, ArmorStandView.WHAT, ArmorStandView.TARGET)),
            Map.entry("PowersuitsLeafBlowerMixin", new Fix(LeafBlower.ID, LeafBlower.WHAT, LeafBlower.TARGET)),
            Map.entry("PowersuitsFistShearsMixin", new Fix(ShearsDrops.ID, ShearsDrops.WHAT, ShearsDrops.TARGET)),
            Map.entry("PowersuitsSprintAssistMixin", new Fix(SprintBonus.ID, SprintBonus.WHAT, SprintBonus.TARGET)),
            Map.entry("PowersuitsSelectiveMinerMixin", new Fix(SelectiveLimit.ID, SelectiveLimit.WHAT, SelectiveLimit.TARGET)),
            Map.entry("PowersuitsBlinkDriveMixin", new Fix(BlinkLanding.ID, BlinkLanding.WHAT, BlinkLanding.TARGET)),
            Map.entry("PowersuitsRiftMixin", new Fix(RiftSafeSpot.ID, RiftSafeSpot.WHAT, RiftSafeSpot.TARGET)),
            Map.entry("PowersuitsParachuteMixin", new Fix(ParachuteGlider.ID, ParachuteGlider.WHAT, ParachuteGlider.TARGET)),
            Map.entry("PowersuitsCoolingSystemMixin", new Fix(CoolingPower.ID, CoolingPower.WHAT, CoolingPower.TARGET)),
            Map.entry("NuminaCoolingKeyMixin", new Fix(CoolingPower.ID, CoolingPower.WHAT, CoolingPower.TARGET)),
            Map.entry("NuminaFovFixMixin", new Fix(SuitFov.ID, SuitFov.WHAT, SuitFov.TARGET)),
            Map.entry("PowersuitsBinocularsFovMixin", new Fix(SuitFov.ID, SuitFov.WHAT, SuitFov.TARGET)),
            Map.entry("AllthemodiumTeleportPadMixin", new Fix(com.mrgregles.bsp_mod_fixes.fix.allthemodium.PadReturn.ID,
                    com.mrgregles.bsp_mod_fixes.fix.allthemodium.PadReturn.WHAT, com.mrgregles.bsp_mod_fixes.fix.allthemodium.PadReturn.TARGET)));

    private static final List<Fix> ACTIVE = Collections.synchronizedList(new ArrayList<>());
    /** Fixes the mixin plugin skipped, by id, with the reason (the EMI fixes without EMI at the pinned version; client-only fixes on a dedicated server). */
    private static final Map<String, String> SKIPPED = Collections.synchronizedMap(new LinkedHashMap<>());
    private static volatile boolean reported;

    private Fixes() {}

    /** Wires the event handlers of every fix that has some, and records the fixes made of resources. Called once from the mod constructor. */
    public static void registerEvents() {
        active(Lang.ID, Lang.WHAT, Lang.TARGET);                     // F-9, the lang files in this jar
        MinecraftForge.EVENT_BUS.addListener(ShockAbsorber::onFall); // F-7, whose mixin cancels Powersuits' handler
        MinecraftForge.EVENT_BUS.addListener(EnergyShield::onHurt);  // F-8 (c)
        MinecraftForge.EVENT_BUS.addListener(FlyingSpeedKeeper::onPlayerTick); // F-24, the guard (the mixins do the rest)
        MinecraftForge.EVENT_BUS.addListener(EnchantmentKeeper::onPlayerTick); // F-60, a held fist's marked enchantments need their module
        // F-66, F-69: after Powersuits' own break-speed listener, which sets the speed its modules give
        // F-69's speed half, kept together with its mixin (whose target loads after this; the dev-only skip list is read
        // directly). Registered before F-66's listener of the same priority: shears' speed is worked out from the speed
        // Minecraft gave, water penalty included, and F-66 then takes that penalty off whatever speed stands
        if (!MixinFixPlugin.switchedOff("PowersuitsFistShearsMixin", System.getProperty(MixinFixPlugin.SKIP_PROPERTY))) {
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, ShearsDrops::onBreakSpeed);
        }
        active(FistAquaAffinity.ID, FistAquaAffinity.WHAT, FistAquaAffinity.TARGET);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, FistAquaAffinity::onBreakSpeed);
        active(ClimbAssistStep.ID, ClimbAssistStep.WHAT, ClimbAssistStep.TARGET);            // F-68
        MinecraftForge.EVENT_BUS.addListener(ClimbAssistStep::onPlayerTick);
        active(PoweredHarvest.ID, PoweredHarvest.WHAT, PoweredHarvest.TARGET);               // F-76, after Powersuits' harvest listener
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, PoweredHarvest::onHarvestCheck);
        // F-29, only beside the Compact Machines build it was written for, and only when its mixins were not skipped (the plugin
        // has decided by now): without them Compact Machines forces rooms itself, and clearing its flags at start would undo that
        if (CmGate.installedVersion().map(CmGate.VERSION::equals).orElse(false) && !SKIPPED.containsKey(RoomHolds.ID)) {
            MinecraftForge.EVENT_BUS.addListener(RoomLoader::onServerTick);
            MinecraftForge.EVENT_BUS.addListener(RoomLoader::onServerStarted);
            MinecraftForge.EVENT_BUS.addListener(RoomLoader::onServerStopped);
        }
        // F-36, the client's end of tick: the held onLoad calls are replayed for field blocks whose chunk brought nothing; only
        // beside the MFFS build the mixin was written for and when the mixin was not skipped (nothing is held otherwise)
        if (MffsGate.installedVersion().map(MffsGate.VERSION::equals).orElse(false) && !SKIPPED.containsKey(FieldSync.ID)) {
            MinecraftForge.EVENT_BUS.addListener(FieldSync::onClientTick);
        }
        // F-39, the server's end of tick: a repaired furnace list is logged with its player's name; the handler names Iron
        // Furnaces' classes, so only beside the build the mixin was written for and when the mixin was not skipped
        if (IronFurnacesGate.installedVersion().map(IronFurnacesGate.VERSION::equals).orElse(false) && !SKIPPED.containsKey(FurnaceListRepair.ID)) {
            MinecraftForge.EVENT_BUS.addListener(FurnaceListNames::onServerTick);
        }
        // F-48, a server stop drops the task queue: the chunks whose deferred passes were queued are forgotten with it
        MinecraftForge.EVENT_BUS.addListener(UnloadIteration::onServerStopped);
        // F-52, the load and unload lines of the watched chunks (the ticket mixin does the rest); its target class loads after
        // this, so the plugin has not decided yet, and the dev-only skip list is read directly to keep both halves together
        if (!MixinFixPlugin.switchedOff("DistanceManagerTicketMixin", System.getProperty(MixinFixPlugin.SKIP_PROPERTY))) {
            MinecraftForge.EVENT_BUS.addListener(ChunkWatch::onChunkLoad);
            MinecraftForge.EVENT_BUS.addListener(ChunkWatch::onChunkUnload);
        }
    }

    /** Called by the mixin config plugin after a mixin of bsp_mod_fixes.mixins.json has been applied. */
    public static void mixinApplied(String mixinClassName, String targetClassName) {
        String simpleName = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        Fix fix = MIXIN_FIXES.get(simpleName);
        if (fix == null) {
            LOGGER.warn("BSP-Mod Fixes: mixin {} was applied to {} but no fix is recorded for it", simpleName, targetClassName);
            return;
        }
        if (reported) {
            LOGGER.info("BSP-Mod Fixes: {} applied to {} (first use of its target)", fix.id(), targetClassName);
        } else {
            LOGGER.debug("BSP-Mod Fixes: {} applied to {}", fix.id(), targetClassName);
        }
        active(fix.id(), fix.what(), fix.targetMod());
    }

    /** Whether a mixin of the config (simple name) is one of the EMI fixes, which the plugin gates on EMI's presence and version. */
    public static boolean isEmiMixin(String mixinSimpleName) {
        Fix fix = MIXIN_FIXES.get(mixinSimpleName);
        return fix != null && fix.targetMod().equals(EmiGate.TARGET);
    }

    /** Called by the mixin config plugin when it skips a mixin; the startup report lists the fix as skipped with the reason. */
    public static void mixinSkipped(String mixinSimpleName, String reason) {
        Fix fix = MIXIN_FIXES.get(mixinSimpleName);
        if (fix != null) {
            SKIPPED.putIfAbsent(fix.id(), reason);
        }
    }

    /** The fixes skipped so far: id to reason. */
    public static Map<String, String> skipped() {
        synchronized (SKIPPED) {
            return new LinkedHashMap<>(SKIPPED);
        }
    }

    /** Records a fix as active (a second call with the same id is ignored). */
    public static void active(String id, String what, String targetMod) {
        synchronized (ACTIVE) {
            if (ACTIVE.stream().noneMatch(f -> f.id().equals(id))) {
                ACTIVE.add(new Fix(id, what, targetMod));
            }
        }
    }

    /** The fixes recorded so far, by id (mixins are recorded in whatever order their targets load). */
    public static List<Fix> active() {
        synchronized (ACTIVE) {
            return ACTIVE.stream().sorted(Comparator.comparing(Fix::id, Fixes::byNumber)).toList();
        }
    }

    /** F-2 before F-10; an id without a number sorts last, by text. */
    public static int byNumber(String a, String b) {
        int na = number(a), nb = number(b);
        return na != nb ? Integer.compare(na, nb) : a.compareTo(b);
    }

    private static int number(String id) {
        int start = 0;
        while (start < id.length() && !Character.isDigit(id.charAt(start))) {
            start++;
        }
        int end = start;
        while (end < id.length() && Character.isDigit(id.charAt(end))) {
            end++;
        }
        return start == end ? Integer.MAX_VALUE : Integer.parseInt(id.substring(start, end));
    }

    /** How long a key's WARN lines are held back after one is printed: a hostile client cannot flood the log. */
    public static final long WARN_INTERVAL_MS = 10_000;
    private static final Map<String, long[]> WARN_LAST = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Whether a WARN line for this key (a fix id and a player name) may be printed now: the first one always, then one per
     * {@link #WARN_INTERVAL_MS}. The suppressed count since the last printed line is returned through {@code suppressed}.
     */
    public static boolean mayWarn(String key, long nowMs, int[] suppressed) {
        long[] state = WARN_LAST.computeIfAbsent(key, k -> new long[]{Long.MIN_VALUE, 0});
        synchronized (state) {
            if (nowMs - state[0] >= WARN_INTERVAL_MS || state[0] == Long.MIN_VALUE) {
                suppressed[0] = (int) state[1];
                state[0] = nowMs;
                state[1] = 0;
                return true;
            }
            state[1]++;
            return false;
        }
    }

    /** A WARN line throttled per key; when earlier lines were held back the count is appended. */
    public static void warnThrottled(String key, String message, Object... args) {
        int[] suppressed = new int[1];
        if (mayWarn(key, System.currentTimeMillis(), suppressed)) {
            if (suppressed[0] > 0) {
                LOGGER.warn(message + " ({} more like it held back in the last {} s)", concat(args, suppressed[0], WARN_INTERVAL_MS / 1000));
            } else {
                LOGGER.warn(message, args);
            }
        }
    }

    private static Object[] concat(Object[] args, Object... more) {
        Object[] all = java.util.Arrays.copyOf(args, args.length + more.length);
        System.arraycopy(more, 0, all, args.length, more.length);
        return all;
    }

    /** Every fix this build knows: the applied ones first, then the mixins whose target has not loaded yet, by id. */
    public static List<Fix> known() {
        List<Fix> all = new ArrayList<>(active());
        for (Fix f : MIXIN_FIXES.values()) {
            if (all.stream().noneMatch(a -> a.id().equals(f.id()))) {
                all.add(f);
            }
        }
        return all.stream().sorted(Comparator.comparing(Fix::id, Fixes::byNumber)).toList();
    }

    /** One log line per fix, once loading is complete (the patched mods register their packets during common setup). */
    public static void report() {
        List<Fix> fixes = known();
        List<Fix> applied = active();
        reported = true;
        if (fixes.isEmpty()) {
            LOGGER.info("BSP-Mod Fixes: no fixes are wired up in this build");
            return;
        }
        Map<String, String> skipped = skipped();
        LOGGER.info("BSP-Mod Fixes: {} fixes in this build, {} already applied, {} skipped", fixes.size(), applied.size(), skipped.size());
        for (Fix f : fixes) {
            String state = applied.contains(f) ? ""
                    : skipped.containsKey(f.id()) ? " [skipped: " + skipped.get(f.id()) + "]"
                    : " [applies when its target class loads]";
            LOGGER.info("  {} ({}): {}{}", f.id(), f.targetMod(), f.what(), state);
        }
    }
}
