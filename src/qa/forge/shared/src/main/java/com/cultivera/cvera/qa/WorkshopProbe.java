package com.cultivera.cvera.qa;

import com.machinera.mhera.industrial.WorkshopPlatform;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;

final class WorkshopProbe {
    private WorkshopProbe() {}

    static ServerPlayer player(ServerLevel level) {
        return FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "CveraTester"));
    }

    static IItemHandler items(BlockEntity node, Direction side) {
        return node.getCapability(ForgeCapabilities.ITEM_HANDLER, side)
                .orElseThrow(IllegalStateException::new);
    }

    static int fill(BlockEntity node, String fluid, int amount, boolean simulate) {
        var handler =
                node.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP)
                        .orElseThrow(IllegalStateException::new);
        return handler.fill(
                WorkshopPlatform.fluid(fluid, amount),
                simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE);
    }

    static boolean contains(BlockEntity node, int slot, String fluid, int amount) {
        var handler =
                node.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP)
                        .orElseThrow(IllegalStateException::new);
        var result = handler.getFluidInTank(slot);
        return result.getFluid() == WorkshopPlatform.fluid(fluid, amount).getFluid()
                && result.getAmount() == amount;
    }

    static ItemStack custom(ItemStack input) {
        var copy = input.copy();
        copy.getOrCreateTag().putInt("quality", 3);
        return copy;
    }

    static void reload(BlockEntity node) {
        node.load(node.saveWithFullMetadata());
    }

    static void powerMill(BlockEntity node) {
        var tag = node.saveWithFullMetadata();
        tag.putDouble("mhera_energy", 600);
        node.load(tag);
    }
}
