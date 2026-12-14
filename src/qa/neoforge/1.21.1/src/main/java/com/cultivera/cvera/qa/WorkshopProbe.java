package com.cultivera.cvera.qa;

import com.machinera.mhera.industrial.WorkshopPlatform;
import com.machinera.mhera.power.WorldPowerPort;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

final class WorkshopProbe {
    private WorkshopProbe() {}

    static ServerPlayer player(ServerLevel level) {
        return FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "CveraTester"));
    }

    static IItemHandler items(BlockEntity node, Direction side) {
        return node.getLevel()
                .getCapability(Capabilities.ItemHandler.BLOCK, node.getBlockPos(), side);
    }

    static int fill(BlockEntity node, String fluid, int amount, boolean simulate) {
        var handler =
                node.getLevel()
                        .getCapability(
                                Capabilities.FluidHandler.BLOCK, node.getBlockPos(), Direction.UP);
        return handler.fill(
                WorkshopPlatform.fluid(fluid, amount),
                simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE);
    }

    static boolean contains(BlockEntity node, int slot, String fluid, int amount) {
        var handler =
                node.getLevel()
                        .getCapability(
                                Capabilities.FluidHandler.BLOCK, node.getBlockPos(), Direction.UP);
        var result = handler.getFluidInTank(slot);
        return result.getFluid() == WorkshopPlatform.fluid(fluid, amount).getFluid()
                && result.getAmount() == amount;
    }

    static ItemStack custom(ItemStack input) {
        var copy = input.copy();
        copy.set(DataComponents.CUSTOM_NAME, Component.literal("quality 3"));
        return copy;
    }

    static void reload(BlockEntity node) {
        var lookup = node.getLevel().registryAccess();
        node.loadWithComponents(node.saveWithFullMetadata(lookup), lookup);
    }

    static void powerMill(BlockEntity node) {
        // This synchronous fixture runs before NeoForge's queued block-entity load callback.
        // The host initializes the processor's component dispatcher idempotently in onLoad.
        node.onLoad();
        if (((WorldPowerPort) node).receive(2400) != 2400)
            throw new IllegalStateException("Macerator rejected 2400 FE");
    }
}
