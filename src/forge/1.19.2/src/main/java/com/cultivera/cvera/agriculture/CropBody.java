package com.cultivera.cvera.agriculture;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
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
        return BlockBehaviour.Properties.copy(cultivated ? Blocks.WHEAT : Blocks.DANDELION);
    }

    float growth(Level level, BlockPos pos, BlockState state) {
        return getGrowthSpeed(this, level, pos);
    }

    @Override
    public boolean isValidBonemealTarget(
            net.minecraft.world.level.BlockGetter level,
            BlockPos pos,
            BlockState state,
            boolean client) {
        return level instanceof LevelReader reader
                && ((FieldCrop) this).fertile(reader, pos, state);
    }

    @Override
    public InteractionResult use(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit) {
        return ((FieldCrop) this).pick(level, pos, state);
    }

    @Override
    public void onRemove(
            BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!next.is(this)) ((FieldCrop) this).removed(state, level, pos);
        super.onRemove(state, level, pos, next, moving);
    }
}
