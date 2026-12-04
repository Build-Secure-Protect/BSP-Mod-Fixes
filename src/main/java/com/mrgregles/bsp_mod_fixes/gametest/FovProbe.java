package com.mrgregles.bsp_mod_fixes.gametest;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import com.mrgregles.bsp_mod_fixes.fix.Fixes;
import lehjr.numina.common.capabilities.inventory.modularitem.IModularItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Dev only ({@code ./gradlew runClient -PfovProbe -PquickPlay=emitest}): F-77 on a real client. The player is dressed in
 * leggings with a Sprint Assist at full sliders and made to move and stand by holding the client's own keys down (a line
 * ends in "sprinting" only when the player really sprints, which after the probe's teleport it has not done so far), at
 * FOV Effects 100 %, 0 % and 50 %, each with F-77's switch off and on, and then with Binoculars in a helmet, new and with
 * their slider raised (a client closed half-way may leave the switch off in the dev world's config). Each state
 * logs the view modifier Minecraft ends up with ({@code AbstractClientPlayer.getFieldOfViewModifier}, every listener
 * applied) beside the client's speed. Each run starts from the world's spawn point, with nothing but the suit
 * on the player; at the end the player is stripped again and the FOV Effects setting and the switch are put back.
 */
public final class FovProbe {
    private static final String TAG = "BSP-Mod Fixes fov probe:";
    private static final ResourceLocation BINOCULARS = ResourceLocation.fromNamespaceAndPath("powersuits", "binoculars");
    /** FOV Effects, F-77 on, Binoculars worn. */
    private static final double[][] RUNS = {{1.0, 0, 0}, {1.0, 1, 0}, {0.0, 0, 0}, {0.0, 1, 0}, {0.5, 0, 0}, {0.5, 1, 0}, {1.0, 0, 1}, {1.0, 1, 1}, {1.0, 0, 2}, {1.0, 1, 2}};
    private static int stage;
    private static int run;
    private static int wait;
    private static int blocked;
    private static double scaleBefore;
    private static boolean switchBefore;

    private FovProbe() {}

    public static void install() {
        MinecraftForge.EVENT_BUS.addListener(FovProbe::tick);
        Fixes.LOGGER.info("{} installed, waiting for a world", TAG);
    }

    private static void state(Minecraft mc, String what) {
        Fixes.LOGGER.info("{} {}: view modifier {} (client speed {}{})", TAG, what,
                String.format("%.3f", ((AbstractClientPlayer) mc.player).getFieldOfViewModifier()), String.format("%.4f", mc.player.getAttributeValue(Attributes.MOVEMENT_SPEED)),
                mc.player.isSprinting() ? ", sprinting" : "");
    }

    private static void keys(Minecraft mc, boolean forward, boolean sprint) {
        mc.options.keyUp.setDown(forward);
        mc.options.keySprint.setDown(sprint);
    }

    /** The server's player back on the open ground the probe runs on, facing along it; with {@code strip} also without any item. */
    private static void home(MinecraftServer server, boolean strip) {
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            if (strip) {
                player.getInventory().clearContent();
                player.setGameMode(GameType.SURVIVAL);
            }
            net.minecraft.server.level.ServerLevel level = server.overworld();
            net.minecraft.core.BlockPos spawn = level.getSharedSpawnPos(); // its chunk is always loaded, so the height is known
            int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, spawn.getX(), spawn.getZ());
            player.teleportTo(level, spawn.getX() + 0.5, y, spawn.getZ() + 0.5, 0f, 0f);
        });
    }

    private static void dress(MinecraftServer server, boolean binoculars) {
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            player.setGameMode(GameType.SURVIVAL);
            player.getFoodData().setFoodLevel(20);
            if (binoculars) {
                player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ForgeRegistries.ITEMS.getValue(Suits.HELMET)));
                IModularItem helmet = Suits.modular(player, EquipmentSlot.HEAD);
                Suits.install(helmet, Suits.BATTERY);
                Suits.install(helmet, BINOCULARS);
                helmet.toggleModule(BINOCULARS, true);
                return;
            }
            player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ForgeRegistries.ITEMS.getValue(Suits.LEGGINGS)));
            IModularItem leggings = Suits.modular(player, EquipmentSlot.LEGS);
            Suits.install(leggings, Suits.BATTERY);
            Suits.install(leggings, Suits.SPRINT_ASSIST);
            Suits.charge(player, 900_000);
            leggings.toggleModule(Suits.SPRINT_ASSIST, true);
            leggings.setModuleTweakDouble(Suits.SPRINT_ASSIST, "sprintAssist", 1.0);
            leggings.setModuleTweakDouble(Suits.SPRINT_ASSIST, "walkingAssist", 1.0);
        });
    }

    private static String label() {
        return "FOV Effects " + (int) (RUNS[run][0] * 100) + " %, F-77 " + (RUNS[run][1] == 1 ? "on" : "off") + (RUNS[run][2] == 1 ? ", Binoculars" : RUNS[run][2] == 2 ? ", Binoculars zoomed" : "");
    }

    private static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || stage < 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        MinecraftServer server = mc.getSingleplayerServer();
        if (mc.level == null || mc.player == null || server == null || mc.screen != null) {
            if (mc.level != null && mc.player != null && mc.screen != null && ++blocked % 100 == 0) {
                if (mc.player.isDeadOrDying()) {
                    mc.player.respawn(); // a world saved with the player dead
                }
                mc.setScreen(null); // or a pause screen, when the window is not in front
            }
            wait = 0;
            return;
        }
        if (wait > 0) {
            wait--;
            return;
        }
        switch (stage) {
            case 0 -> {
                scaleBefore = mc.options.fovEffectScale().get();
                switchBefore = FixesConfig.PS_SUIT_FOV_STAYS_NORMAL.get();
                home(server, true);
                wait = 60;
                stage = 6;
            }
            case 6 -> {
                state(mc, "no suit, standing");
                dress(server, false);
                Fixes.LOGGER.info("{} leggings with a Sprint Assist at full sliders, charged", TAG);
                wait = 60;
                stage = 7;
            }
            case 7 -> { // each run starts from the same spot
                if (run == 6) {
                    dress(server, true);
                    Fixes.LOGGER.info("{} a helmet with new Binoculars (slider at 0) is added", TAG);
                }
                if (run == 8) {
                    server.execute(() -> Suits.modular(server.getPlayerList().getPlayers().get(0), EquipmentSlot.HEAD).setModuleTweakDouble(BINOCULARS, "fOVMult", 0.5));
                    Fixes.LOGGER.info("{} the Binoculars' slider is raised to a half", TAG);
                }
                home(server, false);
                wait = 30;
                stage = 1;
            }
            case 1 -> {
                mc.options.fovEffectScale().set(RUNS[run][0]);
                FixesConfig.PS_SUIT_FOV_STAYS_NORMAL.set(RUNS[run][1] == 1);
                keys(mc, true, true);
                wait = 6;
                stage = 8;
            }
            case 8 -> { // the sprint key alone does not always start a sprint right after a teleport
                mc.player.setSprinting(true);
                wait = 44;
                stage = 2;
            }
            case 2 -> {
                state(mc, label() + ", forward and sprint keys held");
                keys(mc, true, false);
                wait = 40;
                stage = 3;
            }
            case 3 -> {
                state(mc, label() + ", forward key held");
                keys(mc, false, false);
                wait = 40;
                stage = 4;
            }
            case 4 -> {
                state(mc, label() + ", standing 2 s after moving");
                run++;
                stage = run < RUNS.length ? 7 : 5;
            }
            default -> {
                home(server, true);
                mc.options.fovEffectScale().set(scaleBefore);
                FixesConfig.PS_SUIT_FOV_STAYS_NORMAL.set(switchBefore);
                Fixes.LOGGER.info("{} done, the setting and the switch are as found, closing the client", TAG);
                stage = -1;
                mc.stop();
            }
        }
    }
}
