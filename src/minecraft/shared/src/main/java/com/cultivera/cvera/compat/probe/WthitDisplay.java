package com.cultivera.cvera.compat.probe;

import com.cultivera.cvera.machine.MachineBlock;
import mcp.mobius.waila.api.*;

/** Client half of the WTHIT provider. No local progress or cost is simulated. */
public final class WthitDisplay implements IWailaClientPlugin, IBlockComponentProvider {
    @Override
    public void register(IClientRegistrar registrar) {
        registrar.body(this, MachineBlock.class);
    }

    @Override
    public void appendBody(ITooltip tooltip, IBlockAccessor accessor, IPluginConfig config) {
        ProcessTelemetry.lines(accessor.getData().raw()).forEach(line -> tooltip.addLine(line));
    }
}
