package com.cultivera.cvera.compat.probe;

import com.cultivera.cvera.machine.MachineNode;
import net.minecraft.nbt.CompoundTag;
import snownee.jade.api.*;

/** Server-side Jade accessor for Forge 1.20.1 and NeoForge 1.21.1. */
@WailaPlugin
public final class JadeProcess extends JadeDisplay implements IServerDataProvider<BlockAccessor> {
    @Override
    public void register(IWailaCommonRegistration registrar) {
        registrar.registerBlockDataProvider(this, MachineNode.class);
    }

    @Override
    public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
        ProcessTelemetry.write(tag, accessor.getBlockEntity());
    }
}
