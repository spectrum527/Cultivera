package com.cultivera.cvera.machine;

import net.minecraft.client.Minecraft;

final class BaseShot {
    static net.minecraft.client.gui.screens.Screen screen(Minecraft mc) {
        return mc.screen;
    }

    static boolean overlay(Minecraft mc) {
        return mc.getOverlay() != null;
    }

    static void show(Minecraft mc, net.minecraft.client.gui.screens.Screen screen) {
        mc.setScreen(screen);
    }

    private BaseShot() {}

    static void save(Minecraft mc) throws java.io.IOException {
        save(mc, "base.png");
    }

    static void save(Minecraft mc, String name) throws java.io.IOException {
        try (var image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            image.writeToFile(java.nio.file.Path.of("screenshots", name));
        }
    }
}
