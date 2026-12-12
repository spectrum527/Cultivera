package com.cultivera.cvera.compat.probe;

import com.cultivera.cvera.machine.MachineNode;
import mcp.mobius.waila.api.*;

/** WTHIT server provider restricted to Cultivera block entities. */
public final class WthitProcess implements IWailaCommonPlugin, IDataProvider<MachineNode> {
    @Override
    public void register(ICommonRegistrar registrar) {
        registrar.blockData(this, MachineNode.class);
    }

    @Override
    public void appendData(
            IDataWriter writer, IServerAccessor<MachineNode> target, IPluginConfig config) {
        ProcessTelemetry.write(writer.raw(), target.getTarget());
    }
}
