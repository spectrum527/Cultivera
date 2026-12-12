package com.cultivera.cvera.compat.probe;

import com.cultivera.cvera.machine.MachineBlock;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

/** Client component shared by the old and new Jade accessors. */
abstract class JadeDisplay extends ProbeKey implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registrar) {
        registrar.registerBlockComponent(new Client(), MachineBlock.class);
    }

    // Jade 26 checks that server data providers do not implement its client component API.
    private static final class Client extends ProbeKey implements IBlockComponentProvider {
        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            ProcessTelemetry.lines(accessor.getServerData()).forEach(line -> tooltip.add(line));
        }
    }
}
