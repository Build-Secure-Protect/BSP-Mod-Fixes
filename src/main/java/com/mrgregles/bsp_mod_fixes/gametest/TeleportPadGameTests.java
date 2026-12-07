package com.mrgregles.bsp_mod_fixes.gametest;

import com.mrgregles.bsp_mod_fixes.BSPModFixes;
import com.mrgregles.bsp_mod_fixes.FixesConfig;
import com.mrgregles.bsp_mod_fixes.MixinFixPlugin;
import com.mrgregles.bsp_mod_fixes.fix.Fixes;
import com.mrgregles.bsp_mod_fixes.fix.allthemodium.AtmGate;
import com.mrgregles.bsp_mod_fixes.fix.allthemodium.PadReturn;
import com.mrgregles.bsp_mod_fixes.fix.allthemodium.PlacedPads;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Optional;

/**
 * F-78 on AllTheModium's real teleport pad: a pad a player placed gives itself back when it goes, a pad set into the world
 * as a teleport sets one does not. Runs only with AllTheModium loaded ({@code -PwithAtm}); with the fix's mixin switched off
 * the same steps show the pad as shipped: nothing drops.
 */
@GameTestHolder(BSPModFixes.MODID)
@PrefixGameTestTemplate(false)
public class TeleportPadGameTests {
    private static int pads(ServerLevel level, BlockPos around, Item pad) {
        int n = 0;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(around).inflate(4))) {
            n += e.getItem().is(pad) ? e.getItem().getCount() : 0;
            e.discard();
        }
        return n;
    }

    private static void place(ServerPlayer p, ServerLevel level, BlockPos pos, Item pad) {
        level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 3);
        ItemStack stack = new ItemStack(pad);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        ((BlockItem) pad).place(new BlockPlaceContext(p, InteractionHand.MAIN_HAND, stack, new BlockHitResult(Vec3.atCenterOf(pos.below()).add(0, 0.5, 0), Direction.UP, pos.below(), false)));
        if (!level.getBlockState(pos).is(((BlockItem) pad).getBlock())) {
            throw new AssertionError("the pad was not placed at " + pos + ": " + level.getBlockState(pos));
        }
    }

    @GameTest(template = ModFixesGameTests.EMPTY)
    public void a_placed_teleport_pad_gives_itself_back(GameTestHelper h) {
        h.assertTrue(PadReturn.drops(true, true, false) && !PadReturn.drops(true, false, false) && !PadReturn.drops(true, true, true) && !PadReturn.drops(false, true, false),
                "pure: a remembered pad drops itself unless a piston carries it or the switch is off");
        h.assertTrue(AtmGate.reasonFor(Optional.of(AtmGate.VERSION)).isEmpty() && !AtmGate.reasonFor(Optional.of("2.5.7")).isEmpty() && !AtmGate.reasonFor(Optional.empty()).isEmpty(),
                "pure: the fix applies beside the exact AllTheModium build only");
        PlacedPads saved = new PlacedPads();
        saved.add(new BlockPos(3, -60, 9));
        h.assertTrue(PlacedPads.load(saved.save(new CompoundTag())).contains(new BlockPos(3, -60, 9)) && PlacedPads.load(saved.save(new CompoundTag())).size() == 1, "the remembered positions survive a save");
        if (!ModList.get().isLoaded(AtmGate.MOD_ID)) {
            Fixes.LOGGER.info("BSP-Mod Fixes test: AllTheModium is not loaded, no teleport pad is placed or broken (add -PwithAtm)");
            h.succeed();
            return;
        }
        boolean fixOn = !Fixes.skipped().containsKey(PadReturn.ID);
        h.assertTrue(fixOn || Fixes.skipped().get(PadReturn.ID).equals(MixinFixPlugin.SKIP_REASON), PadReturn.ID + " is applied or switched off for this run: " + Fixes.skipped());
        ServerLevel level = h.getLevel();
        Block padBlock = ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath("allthemodium", "teleport_pad"));
        Item pad = padBlock.asItem();
        BlockPos pos = h.absolutePos(new BlockPos(8, 3, 8));
        ServerPlayer p = MockPlayers.serverPlayer(h, GameType.SURVIVAL);
        p.moveTo(Vec3.atCenterOf(pos).add(2, 0, 0));
        boolean saved0 = FixesConfig.ATM_PAD_GIVES_ITSELF_BACK.get();
        try {
            FixesConfig.ATM_PAD_GIVES_ITSELF_BACK.set(true);
            pads(level, pos, pad);
            // placed by a player, broken by a survival player
            place(p, level, pos, pad);
            h.assertTrue(level.getBlockState(pos).is(padBlock), "the pad is placed: " + level.getBlockState(pos));
            h.assertTrue(PlacedPads.of(level).contains(pos) == fixOn, "its position is " + (fixOn ? "remembered" : "not remembered, as shipped"));
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.gameMode.destroyBlock(pos);
            int broken = pads(level, pos, pad);
            h.assertTrue(level.getBlockState(pos).isAir() && broken == (fixOn ? 1 : 0), "broken by hand it drops " + (fixOn ? "one pad" : "nothing, as shipped") + ": " + broken);
            h.assertTrue(!PlacedPads.of(level).contains(pos), "and the position is forgotten");
            // set into the world as a teleport sets its destination pad
            level.setBlockAndUpdate(pos, padBlock.defaultBlockState());
            p.gameMode.destroyBlock(pos);
            int made = pads(level, pos, pad);
            h.assertTrue(made == 0, "a pad a teleport made drops nothing: " + made);
            if (fixOn) {
                long returned = PadReturn.returned();
                // removed by something other than a player (an explosion, a machine)
                place(p, level, pos, pad);
                level.removeBlock(pos, false);
                h.assertTrue(pads(level, pos, pad) == 1 && PadReturn.returned() == returned + 1, "removed without a player it drops one pad");
                // a creative player's break
                place(p, level, pos, pad);
                p.setGameMode(GameType.CREATIVE);
                p.gameMode.destroyBlock(pos);
                p.setGameMode(GameType.SURVIVAL);
                h.assertTrue(pads(level, pos, pad) == 0 && !PlacedPads.of(level).contains(pos), "a creative break drops nothing and forgets the pad");
                // carried away by a piston
                place(p, level, pos, pad);
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_MOVE_BY_PISTON);
                h.assertTrue(pads(level, pos, pad) == 0 && !PlacedPads.of(level).contains(pos), "a pad a piston moves drops nothing where it stood and is forgotten");
                // the switch
                place(p, level, pos, pad);
                FixesConfig.ATM_PAD_GIVES_ITSELF_BACK.set(false);
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                p.gameMode.destroyBlock(pos);
                h.assertTrue(pads(level, pos, pad) == 0, "with the switch off nothing drops, as shipped");
            }
        } finally {
            FixesConfig.ATM_PAD_GIVES_ITSELF_BACK.set(saved0);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            level.setBlock(pos.below(), Blocks.AIR.defaultBlockState(), 3);
            PlacedPads.of(level).remove(pos);
            pads(level, pos, pad);
        }
        h.succeed();
    }
}
