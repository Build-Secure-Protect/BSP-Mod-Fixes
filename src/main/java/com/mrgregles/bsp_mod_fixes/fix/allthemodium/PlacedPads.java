package com.mrgregles.bsp_mod_fixes.fix.allthemodium;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** F-78: where, in one dimension, a teleport pad stands that an entity placed from an item. Saved with the world. */
public final class PlacedPads extends SavedData {
    public static final String NAME = "bsp_mod_fixes_placed_pads";
    private static final String KEY = "pads";

    private final LongOpenHashSet positions = new LongOpenHashSet();

    public PlacedPads() {}

    public static PlacedPads of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(PlacedPads::load, PlacedPads::new, NAME);
    }

    public static PlacedPads load(CompoundTag tag) {
        PlacedPads pads = new PlacedPads();
        for (long position : tag.getLongArray(KEY)) {
            pads.positions.add(position);
        }
        return pads;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLongArray(KEY, positions.toLongArray());
        return tag;
    }

    public boolean add(BlockPos pos) {
        boolean added = positions.add(pos.asLong());
        if (added) {
            setDirty();
        }
        return added;
    }

    public boolean remove(BlockPos pos) {
        boolean removed = positions.remove(pos.asLong());
        if (removed) {
            setDirty();
        }
        return removed;
    }

    public boolean contains(BlockPos pos) {
        return positions.contains(pos.asLong());
    }

    public int size() {
        return positions.size();
    }
}
