package com.cultivera.cvera.machine;

import com.cultivera.cvera.integration.machinera.ContainerBridge;
import com.machinera.mhera.access.MachineAccessTarget;
import com.machinera.mhera.access.MachinePorts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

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
                .getCompoundOrEmpty("cvera_machine");
    }

    static void carry(ItemStack stack, CompoundTag state) {
        CustomData.update(
                DataComponents.CUSTOM_DATA, stack, tag -> tag.put("cvera_machine", state));
    }

    final NativeItems.Journal itemJournal = new NativeItems.Journal((MachineNode) this);
    final NativeTanks.Journal tankJournal = new NativeTanks.Journal((MachineNode) this);

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.store("cvera", CompoundTag.CODEC, ((MachineNode) this).saveMachine(this::encode));
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        in.read("cvera", CompoundTag.CODEC)
                .ifPresent(
                        tag ->
                                ((MachineNode) this)
                                        .loadMachine(tag, data -> decode(data, in.lookup())));
    }

    CompoundTag encode(ItemStack stack) {
        if (stack.isEmpty()) return new CompoundTag();
        return (CompoundTag)
                ItemStack.CODEC
                        .encodeStart(
                                getLevel()
                                        .registryAccess()
                                        .createSerializationContext(NbtOps.INSTANCE),
                                stack)
                        .getOrThrow();
    }

    private static ItemStack decode(CompoundTag data, HolderLookup.Provider provider) {
        if (data.isEmpty()) return ItemStack.EMPTY;
        return ItemStack.CODEC
                .parse(provider.createSerializationContext(NbtOps.INSTANCE), data)
                .result()
                .orElse(ItemStack.EMPTY);
    }

    ItemStack decode(CompoundTag tag) {
        return decode(tag, getLevel().registryAccess());
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (getLevel() instanceof net.minecraft.server.level.ServerLevel)
            ((MachineNode) this).dropInventory();
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    public boolean exchangeHeldFluid(Player player, InteractionHand hand, Direction side) {
        var node = (MachineNode) this;
        if (node.isolated()
                || node.tanks.length == 0
                || isRemoved()
                || getLevel() == null
                || player.isSpectator()) return false;
        if (ItemAccess.forPlayerInteraction(player, hand).getCapability(Capabilities.Fluid.ITEM)
                == null) {
            if (!node.allowsFluids(side)) return false;
            return ContainerBridge.exchange(
                    player,
                    hand,
                    getLevel().isClientSide(),
                    MachinePorts.fluid(node, side, new NativeTanks(node, side, false)));
        }
        if (getLevel().isClientSide()) return true;
        try (var tx = Transaction.openRoot()) {
            if (!FluidUtil.interactWithFluidHandler(
                    player, hand, getBlockPos(), new NativeTanks(node, side, true), tx))
                return false;
            tx.commit();
            return true;
        }
    }
}
