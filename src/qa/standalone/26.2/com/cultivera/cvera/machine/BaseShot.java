package com.cultivera.cvera.machine;

import net.minecraft.client.Minecraft;

final class BaseShot {
    static net.minecraft.client.gui.screens.Screen screen(Minecraft mc) {
        return mc.gui.screen();
    }

    static boolean overlay(Minecraft mc) {
        return mc.gui.overlay() != null;
    }

    static void show(Minecraft mc, net.minecraft.client.gui.screens.Screen screen) {
        mc.gui.setScreen(screen);
    }

    private BaseShot() {}

    static void save(Minecraft mc) throws java.io.IOException {
        save(mc, "base.png");
    }

    static void save(Minecraft mc, String name) throws java.io.IOException {
        net.minecraft.client.Screenshot.grab(
                mc.gameDirectory,
                name,
                mc.gameRenderer.mainRenderTarget(),
                1,
                message ->
                        com.mojang.logging.LogUtils.getLogger()
                                .info("CVERA {}", message.getString()));
    }
}
