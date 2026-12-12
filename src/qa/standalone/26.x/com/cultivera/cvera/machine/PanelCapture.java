package com.cultivera.cvera.machine;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Compiled only for the 26.x no-kitchen client fixture. */
@EventBusSubscriber(modid = "cvera", value = Dist.CLIENT)
public final class PanelCapture {
    private PanelCapture() {}

    /** Drive the test only on the client thread. */
    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        PanelCaptureStages.tick();
    }

    static boolean ready(Minecraft mc) {
        return BaseShot.screen(mc) instanceof TitleScreen
                || BaseShot.screen(mc) instanceof AccessibilityOnboardingScreen;
    }

    static void create(Minecraft mc, String name) {
        var settings =
                new LevelSettings(
                        name,
                        GameType.CREATIVE,
                        LevelSettings.DifficultySettings.DEFAULT,
                        true,
                        WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows()
                .createFreshLevel(
                        name,
                        settings,
                        new WorldOptions(6012026L, false, false),
                        registry ->
                                registry.lookupOrThrow(Registries.WORLD_PRESET)
                                        .getOrThrow(WorldPresets.FLAT)
                                        .value()
                                        .createWorldDimensions(),
                        BaseShot.screen(mc));
    }
}
