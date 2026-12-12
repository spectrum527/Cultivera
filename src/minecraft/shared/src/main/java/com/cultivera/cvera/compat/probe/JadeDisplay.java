package com.cultivera.cvera.compat.probe;

import com.cultivera.cvera.machine.MachineBlock;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

/** Client component shared by the old and new Jade accessors. */
abstract class JadeDisplay implements IWailaPlugin, IBlockComponentProvider {
    @Override
    public ResourceLocation getUid() {
        return ResourceLocation.tryParse("cvera:process");
    }

    @Override
    public void registerClient(IWailaClientRegistration registrar) {
        registrar.registerBlockComponent(this, MachineBlock.class);
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        ProcessTelemetry.lines(accessor.getServerData()).forEach(line -> tooltip.add(line));
    }
}
