package com.lycoris.loconautics.content.dispatcher;

import net.minecraft.core.BlockPos;

/** A loaded dispatcher-controlled switch stand. Coordinates are dimension-local. */
public record DispatcherRouteEntry(String dimension, BlockPos pos, String junction,
                                   int state, int branchNumber, int branchCount,
                                   String target) {
    public static final int UNBOUND = 0;
    public static final int AUTOMATIC = 1;
    public static final int FORCED = 2;
    public static final int TRAIN_RESERVED = 3;
    public static final int ROUTE_LOCKED = 4;
}
