package com.cultivera.cvera.machine;

import com.cultivera.cvera.integration.machinera.ContainerBridge;
import com.machinera.mhera.access.MachineAccessTarget;
import com.machinera.mhera.access.MachinePorts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidUtil;

abstract class MachineHost extends BlockEntity implements MachineAccessTarget {
    MachineHost(BlockPos pos, BlockState state) {
        super(Machines.type(), pos, state);
    }

    static boolean same(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameComponents(a, b);
    }

    static CompoundTag readCarry(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag()
                .getCompound("cvera_machine");
    }

    static void carry(ItemStack stack, CompoundTag state) {
        CustomData.update(
                DataComponents.CUSTOM_DATA, stack, tag -> tag.put("cvera_machine", state));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(
                "cvera",
                ((MachineNode) this)
                        .saveMachine(stack -> (CompoundTag) stack.saveOptional(registries)));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ((MachineNode) this)
                .loadMachine(
                        tag.getCompound("cvera"),
                        data -> ItemStack.parseOptional(registries, data));
    }

    CompoundTag encode(ItemStack stack) {
        return (CompoundTag) stack.saveOptional(getLevel().registryAccess());
    }

    ItemStack decode(CompoundTag tag) {
        return ItemStack.parseOptional(getLevel().registryAccess(), tag);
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
        if (held.getCapability(Capabilities.FluidHandler.ITEM) == null) {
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
