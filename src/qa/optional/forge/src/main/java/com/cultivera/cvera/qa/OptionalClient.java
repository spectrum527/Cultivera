package com.cultivera.cvera.qa;

import com.cultivera.cvera.catalog.Catalogs;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Visible, disposable client check. Stops its own launch on the first fully loaded title screen.
 */
@EventBusSubscriber(modid = "cvera", value = Dist.CLIENT)
public final class OptionalClient {
    private static int ticks;
    private static boolean finished;

    private OptionalClient() {}

    /** Waits for the client resource reload rather than accepting mod construction alone. */
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (finished) return;
        var game = Minecraft.getInstance();
        if (++ticks > 1800) {
            LogUtils.getLogger()
                    .error("Cultivera client did not reach title, screen {}", game.screen);
            game.stop();
            finished = true;
        } else if (game.screen instanceof TitleScreen && game.getOverlay() == null && ticks > 20) {
            if (Catalogs.client().cans().size() == 45
                    && Catalogs.extensions().crops().containsKey("cvera:annual"))
                LogUtils.getLogger()
                        .info(
                                "CVERA CLIENT PASS title, {} recipes, modules {}",
                                Catalogs.client().profiles().size(),
                                Catalogs.modules().versions());
            finished = true;
            game.stop();
        }
    }
}
