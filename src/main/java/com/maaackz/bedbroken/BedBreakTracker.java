package com.maaackz.bedbroken;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class BedBreakTracker {

    private static final long MAX_BREAK_AGE_TICKS = 40L;
    private static final Map<BedLocation, BreakInfo> RECENT_BREAKS = new ConcurrentHashMap<>();

    private BedBreakTracker() {
    }

    public static void record(ServerLevel level, BlockPos pos, UUID breakerUuid, String breakerName, Integer breakerBedColorRgb) {
        BedLocation key = new BedLocation(level.dimension(), pos.immutable());
        RECENT_BREAKS.put(key, new BreakInfo(breakerUuid, breakerName, breakerBedColorRgb, level.getGameTime()));
    }

    public static BreakInfo consumeRecent(ServerLevel level, BlockPos pos) {
        BedLocation key = new BedLocation(level.dimension(), pos.immutable());
        BreakInfo info = RECENT_BREAKS.remove(key);
        if (info == null) {
            return null;
        }

        if (level.getGameTime() - info.gameTime() > MAX_BREAK_AGE_TICKS) {
            return null;
        }

        return info;
    }

    private record BedLocation(ResourceKey<Level> dimension, BlockPos pos) {
    }

    public record BreakInfo(UUID breakerUuid, String breakerName, Integer breakerBedColorRgb, long gameTime) {
    }
}
