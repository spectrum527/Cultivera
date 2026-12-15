package com.cultivera.cvera.machine;

import com.machinera.mhera.access.MachineAccess;
import com.machinera.mhera.wrench.WrenchTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A registered physical Cultivera machine, queried by probe and viewer integrations. */
public final class MachineBlock extends MachineLoot implements EntityBlock, WrenchTarget {
    static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    final MachineLayout layout;
    private final java.util.Map<Direction, VoxelShape> outlines =
            new java.util.EnumMap<>(Direction.class);

    MachineBlock(Properties props, MachineLayout layout) {
        super(layout.outline().isEmpty() ? props : props.noOcclusion());
        this.layout = layout;
        for (var box : layout.outline()) {
            for (var face :
                    java.util.List.of(
                            Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
                outlines.merge(
                        face,
                        box(box.x(), box.y(), box.z(), box.endX(), box.endY(), box.endZ()),
                        Shapes::or);
                box = box.clockwise();
            }
        }
        registerDefaultState(
                defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                        .setValue(ACTIVE, false));
    }

    @Override
    public VoxelShape getShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return outlines.getOrDefault(
                state.getValue(BlockStateProperties.HORIZONTAL_FACING), Shapes.block());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, ACTIVE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(
                        BlockStateProperties.HORIZONTAL_FACING,
                        context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachineNode(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (type != Machines.type()) return null;
        if (!(level instanceof ServerLevel server))
            return (world, pos, current, block) ->
                    com.machinera.mhera.audio.IndustrialSounds.observe(world, pos, current);
        return (world, pos, current, block) -> ((MachineNode) block).tick(server);
    }

    static boolean interact(
            Level level, BlockPos pos, Player player, InteractionHand hand, Direction face) {
        if (!(level.getBlockEntity(pos) instanceof MachineNode node)) return false;
        if (player.isShiftKeyDown() || node.isolated()) return false;
        if (node.layout.path().equals("porridge_cooker")
                && player.getItemInHand(hand).is(net.minecraft.world.item.Items.BOWL)
                && node.fluidPort(face, 1)
                && MachineAccess.permits(node, face, MachineAccess.Channel.FLUID, false)
                && node.amount(1) >= 250) {
            var liquid = com.cultivera.cvera.catalog.Catalogs.active().liquids().get(node.fluid(1));
            if (liquid != null && liquid.type().equals("porridge")) {
                var serving =
                        com.machinera.mhera.industrial.WorkshopPlatform.itemStack(
                                liquid.filled(), 1);
                if (!serving.isEmpty() && level instanceof ServerLevel) {
                    node.drain(1, 250, false);
                    player.setItemInHand(
                            hand,
                            net.minecraft.world.item.ItemUtils.createFilledResult(
                                    player.getItemInHand(hand), player, serving));
                    return true;
                }
            }
        }
        if (!node.exchangeHeldFluid(player, hand, face)
                && player instanceof ServerPlayer sp
                && MachineAccess.mayConfigure(node, player)) Machines.open(sp, node.work());
        return true;
    }

    @Override
    public boolean wrenchUsesLoot() {
        return true;
    }

    @Override
    public void setPlacedBy(
            Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof MachineNode node) {
            node.restoreCarry(stack);
            MachineAccess.refresh(node);
        }
    }
}
