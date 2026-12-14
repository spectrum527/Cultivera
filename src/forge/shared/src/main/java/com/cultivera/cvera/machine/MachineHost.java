package com.cultivera.cvera.machine;

import com.cultivera.cvera.integration.machinera.ContainerBridge;
import com.machinera.mhera.access.MachineAccessTarget;
import com.machinera.mhera.access.MachinePortCache;
import com.machinera.mhera.access.MachinePorts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidUtil;

abstract class MachineHost extends BlockEntity implements MachineAccessTarget {
    MachineHost(BlockPos pos, BlockState state) {
        super(Machines.type(), pos, state);
    }

    static boolean same(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameTags(a, b) && a.areCapsCompatible(b);
    }

    static CompoundTag readCarry(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getCompound("cvera_machine") : new CompoundTag();
    }

    static void carry(ItemStack stack, CompoundTag state) {
        stack.getOrCreateTag().put("cvera_machine", state);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("cvera", ((MachineNode) this).saveMachine(this::encode));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ((MachineNode) this).loadMachine(tag.getCompound("cvera"), this::decode);
    }

    CompoundTag encode(ItemStack stack) {
        return stack.save(new CompoundTag());
    }

    ItemStack decode(CompoundTag tag) {
        return ItemStack.of(tag);
    }

    private final MachinePortCache cache = new MachinePortCache(this);

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        var node = (MachineNode) this;
        if (cap == ForgeCapabilities.ENERGY)
            return node.maxReceive() > 0 ? cache.energy(side).cast() : LazyOptional.empty();
        if (cap == ForgeCapabilities.ITEM_HANDLER)
            return node.allowsItems(side)
                    ? cache.item(side, () -> new NativeItems(node, side)).cast()
                    : LazyOptional.empty();
        if (cap == ForgeCapabilities.FLUID_HANDLER)
            return node.allowsFluids(side)
                    ? cache.fluid(side, () -> new NativeTanks(node, side)).cast()
                    : LazyOptional.empty();
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateMachinePorts() {
        cache.invalidate();
    }

    @Override
    public void invalidateCaps() {
        cache.invalidate();
        super.invalidateCaps();
    }

    @Override
    public boolean exchangeHeldFluid(Player player, InteractionHand hand, Direction side) {
        var node = (MachineNode) this;
        if (node.isolated()
                || node.tanks.length == 0
                || isRemoved()
                || getLevel() == null
                || player.isSpectator()) return false;
        var held = player.getItemInHand(hand);
        if (!FluidUtil.getFluidHandler(held).isPresent()) {
            if (!node.allowsFluids(side)) return false;
            return ContainerBridge.exchange(
                    player,
                    hand,
                    getLevel().isClientSide,
                    MachinePorts.fluid(node, side, new NativeTanks(node, side)));
        }
        return getLevel().isClientSide
                || FluidUtil.interactWithFluidHandler(
                        player, hand, new NativeTanks(node, side, held));
    }
}
