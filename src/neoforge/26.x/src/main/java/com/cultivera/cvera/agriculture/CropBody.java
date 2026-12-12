package com.cultivera.cvera.agriculture;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;

abstract class CropBody extends CropBlock {
    CropBody(Properties p) {
        super(p);
    }

    static Properties properties(boolean cultivated) {
        return BlockBehaviour.Properties.ofFullCopy(cultivated ? Blocks.WHEAT : Blocks.DANDELION);
    }

    float growth(Level level, BlockPos pos, BlockState state) {
        return getGrowthSpeed(state, level, pos);
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return ((FieldCrop) this).fertile(level, pos, state);
    }

    @Override
    public InteractionResult useWithoutItem(
            BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return ((FieldCrop) this).pick(level, pos, state);
    }

    @Override
    protected void affectNeighborsAfterRemoval(
            BlockState state,
            net.minecraft.server.level.ServerLevel level,
            BlockPos pos,
            boolean moving) {
        super.affectNeighborsAfterRemoval(state, level, pos, moving);
        if (!level.getBlockState(pos).is(this)) ((FieldCrop) this).removed(state, level, pos);
    }
}
