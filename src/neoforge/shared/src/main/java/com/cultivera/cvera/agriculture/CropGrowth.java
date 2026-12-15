package com.cultivera.cvera.agriculture;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.CommonHooks;

/** Reports natural growth to the loader once per root, including failed random rolls. */
final class CropGrowth {
    private CropGrowth() {}

    static boolean allow(ServerLevel level, BlockPos pos, BlockState state, boolean roll) {
        return CommonHooks.canCropGrow(level, pos, state, roll);
    }

    static void after(ServerLevel level, BlockPos pos, BlockState previous) {
        CommonHooks.fireCropGrowPost(level, pos, previous);
    }
}
