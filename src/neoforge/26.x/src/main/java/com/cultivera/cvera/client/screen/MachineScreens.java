package com.cultivera.cvera.client.screen;

import com.cultivera.cvera.machine.Machines;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Client-only binding separated from the dedicated server entry point. */
public final class MachineScreens {
    private MachineScreens() {}

    /** Installs the authored panel after menu registration. */
    public static void register(IEventBus bus) {
        bus.addListener(
                RegisterMenuScreensEvent.class,
                e -> e.register(Machines.menu(), MachineScreen::new));
    }
}
