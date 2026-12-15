package com.cultivera.cvera.agriculture;

import com.cultivera.cvera.Content;
import com.cultivera.cvera.GameBindings;
import com.cultivera.cvera.catalog.Catalogs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** One root handles all growth. Upper segments have no harvest loot of their own. */
final class FieldCrop extends CropBody {
    private static final BooleanProperty TOP = BooleanProperty.create("top");
    private final String species, seed;
    private final boolean tall, vine;

    FieldCrop(String species, String seed) {
        super(GameBindings.block(species + "_crop", CropBody.properties(true)));
        this.species = species;
        this.seed = seed;
        tall = species.equals("corn") || species.equals("sorghum");
        vine = species.equals("grape") || species.equals("hops");
        registerDefaultState(defaultBlockState().setValue(TOP, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TOP);
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return Content.item(seed);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        var floor = world.getBlockState(pos.below());
        if (state.getValue(TOP))
            return floor.is(this) && !floor.getValue(TOP) && getAge(floor) >= 4;
        return floor.is(Blocks.FARMLAND)
                || floor.is(BlockTags.create(GameBindings.parse("cvera:rich_farmland")));
    }

    private boolean supported(LevelReader level, BlockPos root) {
        var above = level.getBlockState(root.above());
        if (tall)
            return !level.isOutsideBuildHeight(root.above())
                    && (above.isAir() || above.is(this) && above.getValue(TOP));
        if (!vine || above.is(BlockTags.create(GameBindings.parse("cvera:trellises")))) return true;
        for (Direction dir : Direction.Plane.HORIZONTAL)
            if (level.getBlockState(root.relative(dir)).is(BlockTags.WOODEN_FENCES)) return true;
        return false;
    }

    boolean fertile(LevelReader level, BlockPos pos, BlockState state) {
        BlockPos root = state.getValue(TOP) ? pos.below() : pos;
        var plant = level.getBlockState(root);
        return plant.is(this)
                && !plant.getValue(TOP)
                && !isMaxAge(plant)
                && level.getRawBrightness(root, 0) >= 9
                && (getAge(plant) < 3 || supported(level, root));
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(TOP) && !isMaxAge(state);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if (state.getValue(TOP) || !fertile(world, pos, state)) return;
        boolean roll = random.nextInt((int) (25f / growth(world, pos, state)) + 1) == 0;
        // A growth listener may replace the crop or change its surroundings.
        if (CropGrowth.allow(world, pos, state, roll)
                && world.getBlockState(pos) == state
                && advance(world, pos, state, 1)) {
            CropGrowth.after(world, pos, state);
        }
    }

    @Override
    public void performBonemeal(
            ServerLevel world, RandomSource random, BlockPos pos, BlockState state) {
        advance(world, pos, state, 2 + random.nextInt(3));
    }

    @Override
    public void growCrops(Level level, BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel server)
            advance(server, pos, state, 2 + server.getRandom().nextInt(3));
    }

    private boolean advance(ServerLevel level, BlockPos pos, BlockState observed, int steps) {
        if (!fertile(level, pos, observed)) return false;
        BlockPos root = observed.getValue(TOP) ? pos.below() : pos;
        var plant = level.getBlockState(root);
        int next = Math.min(getMaxAge(), getAge(plant) + steps);
        if (next >= 4 && !supported(level, root)) next = 3;
        if (next <= getAge(plant)) return false;
        var grown = plant.setValue(AGE, next);
        if (!level.setBlock(root, grown, Block.UPDATE_CLIENTS)) return false;
        if (tall && next >= 4)
            level.setBlock(root.above(), grown.setValue(TOP, true), Block.UPDATE_CLIENTS);
        return true;
    }

    void removed(BlockState state, Level level, BlockPos pos) {
        if (tall && level instanceof ServerLevel) {
            if (state.getValue(TOP) && level.getBlockState(pos.below()).is(this))
                level.destroyBlock(pos.below(), true);
            else if (!state.getValue(TOP)
                    && level.getBlockState(pos.above()).is(this)
                    && level.getBlockState(pos.above()).getValue(TOP))
                level.removeBlock(pos.above(), false);
        }
    }

    InteractionResult pick(Level level, BlockPos pos, BlockState state) {
        if (!vine || !isMaxAge(state)) return InteractionResult.PASS;
        var profile = Catalogs.active().crops().get("cvera:" + species + "_crop");
        if (profile == null) return InteractionResult.PASS;
        if (level instanceof ServerLevel server && server.getBlockState(pos) == state) {
            var adapter = Catalogs.extensions().crops().get(profile.profile());
            if (adapter == null) return InteractionResult.PASS;
            var cell =
                    new com.cultivera.cvera.api.CropAdapter.Cell(
                            pos.getX(), pos.getY(), pos.getZ(), profile.block(), getAge(state));
            if (!adapter.mature(cell, profile)) return InteractionResult.PASS;
            var leave = adapter.replant(cell, profile);
            var drops =
                    adapter.harvest(
                            cell, profile, new java.util.Random(server.getRandom().nextLong()));
            if (leave.age() < 0 || leave.age() >= getMaxAge() || drops.isEmpty())
                return InteractionResult.PASS;
            var items = new java.util.ArrayList<ItemStack>();
            for (var drop : drops) {
                if (drop.tag() || drop.count() < 1 || drop.count() > 64)
                    return InteractionResult.PASS;
                var stack =
                        com.machinera.mhera.industrial.WorkshopPlatform.itemStack(
                                drop.key(), drop.count());
                if (stack.isEmpty()) return InteractionResult.PASS;
                items.add(stack);
            }
            if (server.setBlockAndUpdate(pos, state.setValue(AGE, leave.age()))) {
                items.forEach(stack -> popResource(server, pos, stack));
                com.cultivera.cvera.KitchenSounds.play(server, pos, "harvest");
            }
        }
        return GameBindings.success(level);
    }
}
