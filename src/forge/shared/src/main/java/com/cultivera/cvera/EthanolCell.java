package com.cultivera.cvera;

import com.machinera.mhera.logistics.CellPlatform;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ICapabilityProvider;

final class EthanolCell extends Item {
    EthanolCell() {
        super(new Properties());
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, CompoundTag data) {
        return CellPlatform.createFluidCapability(stack);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return CellPlatform.hasEncodedFluid(stack) ? 1 : super.getMaxStackSize(stack);
    }
}
