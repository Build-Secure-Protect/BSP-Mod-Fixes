package com.mrgregles.bsp_mod_fixes.fix.allthemodium;

import com.mrgregles.bsp_mod_fixes.fix.Fixes;
import net.minecraftforge.fml.loading.LoadingModList;
import net.minecraftforge.fml.loading.moddiscovery.ModFileInfo;

import java.util.Optional;
import java.util.Set;

/**
 * The gate for the AllTheModium fix (F-78). AllTheModium is optional beside this mod: the mixin config plugin asks this gate
 * and skips the mixin, with one log line and a reason for the startup report, unless AllTheModium is loaded at the exact
 * build the fix was written for.
 */
public final class AtmGate {
    public static final String MOD_ID = "allthemodium";
    /** The AllTheModium build the mixin targets: {@code atm_curse} in gradle.properties. */
    public static final String VERSION = "2.5.8";
    public static final String TARGET = "AllTheModium " + VERSION;
    /** The mixins of bsp_mod_fixes.mixins.json this gate decides for (simple names). */
    public static final Set<String> MIXINS = Set.of("AllthemodiumTeleportPadMixin");

    private static volatile Boolean decided;
    private static volatile String reason = "";

    private AtmGate() {}

    public static boolean gates(String mixinSimpleName) {
        return MIXINS.contains(mixinSimpleName);
    }

    /** Pure: the reason the fix is skipped for this installed version; empty when it applies. */
    public static String reasonFor(Optional<String> installedVersion) {
        if (installedVersion.isEmpty()) {
            return "AllTheModium is not loaded";
        }
        return VERSION.equals(installedVersion.get()) ? "" : "AllTheModium is not " + VERSION;
    }

    public static Optional<String> installedVersion() {
        LoadingModList list = LoadingModList.get();
        if (list == null) {
            return Optional.empty();
        }
        ModFileInfo file = list.getModFileById(MOD_ID);
        if (file == null || file.getMods().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(file.getMods().get(0).getVersion().toString());
    }

    public static boolean allows(String mixinSimpleName) {
        if (decided == null) {
            synchronized (AtmGate.class) {
                if (decided == null) {
                    Optional<String> installed = installedVersion();
                    reason = reasonFor(installed);
                    if (reason.isEmpty()) {
                        Fixes.LOGGER.info("BSP-Mod Fixes: AllTheModium {} is loaded, the teleport pad fix applies", VERSION);
                    } else if (installed.isEmpty()) {
                        Fixes.LOGGER.info("BSP-Mod Fixes: AllTheModium is not loaded, the teleport pad fix is skipped");
                    } else {
                        Fixes.LOGGER.warn("BSP-Mod Fixes: AllTheModium {} is loaded but the teleport pad fix was built for {}; it is skipped", installed.get(), VERSION);
                    }
                    decided = reason.isEmpty();
                }
            }
        }
        if (!decided) {
            Fixes.mixinSkipped(mixinSimpleName, reason);
        }
        return decided;
    }
}
