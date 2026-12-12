package com.cultivera.cvera.client.screen;

import com.cultivera.cvera.machine.Machines;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only binding separated from the dedicated server entry point. */
public final class MachineScreens {
    private MachineScreens() {}

    /** Installs the authored panel after menu registration. */
    public static void register(IEventBus bus) {
        bus.addListener(
                (FMLClientSetupEvent e) ->
                        e.enqueueWork(
                                () -> MenuScreens.register(Machines.menu(), MachineScreen::new)));
    }
}
