package com.cultivera.cvera.compat;

import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.compat.curios.CuriosSlots;
import com.cultivera.cvera.compat.curios.FlaskRenderer;
import com.cultivera.cvera.compat.curios.HeadFeeding;
import com.cultivera.cvera.flask.MealFlask;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;

/** Attaches optional providers after the installed module list is frozen. */
public final class OptionalHandlers {
    private OptionalHandlers() {}

    /** Use the mod bus for IMC and the game bus for server-side feeding. */
    public static void register(IEventBus bus, IEventBus game) {
        if (Catalogs.modules().enabled("theoneprobe"))
            bus.addListener(
                    (net.neoforged.fml.event.lifecycle.InterModEnqueueEvent event) ->
                            net.neoforged.fml.InterModComms.sendTo(
                                    "theoneprobe",
                                    "getTheOneProbe",
                                    com.cultivera.cvera.compat.probe.TopProcess::new));
        if (Catalogs.modules().enabled("curios")) {
            CuriosSlots.install(bus);
            bus.addListener(
                    net.neoforged.fml.event.lifecycle.FMLClientSetupEvent.class,
                    event -> event.enqueueWork(FlaskRenderer::register));
            game.addListener(
                    net.neoforged.bus.api.EventPriority.LOWEST,
                    net.neoforged.neoforge.event.tick.PlayerTickEvent.Post.class,
                    event -> {
                        if (event.getEntity() instanceof ServerPlayer player)
                            HeadFeeding.tick(player, MealFlask::autoFeed);
                    });
        }
    }
}
