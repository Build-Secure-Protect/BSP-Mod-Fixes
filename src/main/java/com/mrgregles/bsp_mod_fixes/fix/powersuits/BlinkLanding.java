package com.mrgregles.bsp_mod_fixes.fix.powersuits;

import com.mrgregles.bsp_mod_fixes.FixesConfig;
import lehjr.numina.common.player.PlayerUtils;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.LongAdder;

/**
 * F-72 (Modular Powersuits 2.3.13's Blink Drive, through Numina 2.3.13's {@code PlayerUtils.teleportEntity}): the Blink
 * Drive lands in free space. Numina's teleport moves the player to the very point of the block face aimed at, and for the
 * four side faces adds its half block to the wrong axis: the player arrives with the body's centre on the wall's surface,
 * 0.3 blocks inside it, and half a block sideways. There is no test that the player fits. Mod at fault: Numina (the
 * teleport), used by Modular Powersuits.
 *
 * <p>The fix ({@code PowersuitsBlinkDriveMixin}): the landing is half a block out from the face along the face's own
 * direction ({@link #candidates}: for a side face first with the eyes at the height aimed at, then on the block level
 * below that point, then with the feet at it; on top of a block the point itself; under a block two blocks below it; each
 * also at the middle of its block), the first of them where the player's box is free ({@link #landing}). When there is none the module's ray result is dropped
 * before it charges ({@link #fits}), so the click passes and costs nothing. Switch
 * {@code [powersuits] blinkDriveLandsInFreeSpace}.
 */
public final class BlinkLanding {
    public static final String ID = "F-72";
    public static final String WHAT = "the Blink Drive lands in the free space in front of the face it was aimed at and refuses, without charge, a jump the player would not fit (it put the player on the wall's surface, body inside the block, half a block sideways)";
    public static final String TARGET = "Modular Powersuits 2.3.13";

    /** How far out from the face the player's centre lands; the player is 0.6 wide. */
    public static final double OUT = 0.5;

    private static final LongAdder REFUSED = new LongAdder();

    private BlinkLanding() {}

    /** The switch; on while the server config is not loaded. */
    public static boolean enabled() {
        return !FixesConfig.SPEC.isLoaded() || FixesConfig.PS_BLINK_DRIVE_LANDS_IN_FREE_SPACE.get();
    }

    /**
     * Pure: where the player's feet may land for a hit on this face at this point, best first. Each height is tried at the
     * point itself and then at the middle of its block along the face (both ways for a block's top or underside), so that a
     * point close beside a side wall, as in a corridor one block wide, still has room.
     */
    public static List<Vec3> candidates(Vec3 hit, Direction face, double eyeHeight) {
        List<Vec3> out = new ArrayList<>();
        if (face.getAxis() == Direction.Axis.Y) {
            double y = face == Direction.UP ? hit.y : hit.y - 2.0;
            out.add(new Vec3(hit.x, y, hit.z));
            out.add(new Vec3(Math.floor(hit.x) + 0.5, y, Math.floor(hit.z) + 0.5));
            return out;
        }
        double x = hit.x + face.getStepX() * OUT;
        double z = hit.z + face.getStepZ() * OUT;
        double centredX = face.getAxis() == Direction.Axis.Z ? Math.floor(hit.x) + 0.5 : x;
        double centredZ = face.getAxis() == Direction.Axis.X ? Math.floor(hit.z) + 0.5 : z;
        for (double y : new double[]{hit.y - eyeHeight, Math.floor(hit.y), hit.y}) {
            out.add(new Vec3(x, y, z));
            out.add(new Vec3(centredX, y, centredZ));
        }
        return out;
    }

    /** The first candidate where the player's box collides with nothing, or null. */
    public static Vec3 landing(Player player, BlockHitResult hit) {
        for (Vec3 feet : candidates(hit.getLocation(), hit.getDirection(), player.getEyeHeight())) {
            if (player.level().noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(feet).deflate(1.0E-5))) {
                return feet;
            }
        }
        return null;
    }

    /** The module's ray result as it goes on to the charge: dropped when the player would fit nowhere in front of the face. */
    public static HitResult fits(Player player, HitResult hit) {
        if (!enabled() || !(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) {
            return hit;
        }
        if (landing(player, block) != null) {
            return hit;
        }
        if (!player.level().isClientSide) {
            REFUSED.increment();
        }
        return null;
    }

    /** The module's teleport call. */
    public static void teleport(Player player, HitResult hit) {
        if (!enabled() || !(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) {
            PlayerUtils.teleportEntity(player, hit);
            return;
        }
        Vec3 feet = landing(player, block);
        if (feet != null && player instanceof ServerPlayer serverPlayer && serverPlayer.connection != null && serverPlayer.connection.isAcceptingMessages()) {
            serverPlayer.teleportTo(feet.x, feet.y, feet.z);
        }
    }

    /** How many jumps were refused for want of room so far. */
    public static long refused() {
        return REFUSED.sum();
    }
}
