package com.cultivera.cvera.machine;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Only active with the QA source set and CVERA_CAPTURE=1. */
@Mod.EventBusSubscriber(modid = "cvera", value = Dist.CLIENT)
public final class PanelCapture {
    private PanelCapture() {}

    /** Drives the capture state machine on the render thread. */
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) PanelCaptureStages.tick();
    }

    static boolean ready(Minecraft mc) {
        return mc.screen instanceof TitleScreen
                || mc.screen instanceof AccessibilityOnboardingScreen;
    }

    static void create(Minecraft mc, String world) {
        var settings =
                new LevelSettings(
                        world,
                        GameType.CREATIVE,
                        false,
                        Difficulty.PEACEFUL,
                        true,
                        new GameRules(),
                        WorldDataConfiguration.DEFAULT);

        mc.createWorldOpenFlows()
                .createFreshLevel(
                        world,
                        settings,
                        new WorldOptions(6012026L, false, false),
                        r ->
                                r.registryOrThrow(Registries.WORLD_PRESET)
                                        .getOrThrow(WorldPresets.FLAT)
                                        .createWorldDimensions());
    }

    static void creative(Minecraft mc) {
        var screen =
                new CreativeModeInventoryScreen(
                        mc.player, mc.player.connection.enabledFeatures(), false);
        mc.setScreen(screen);
        var tab = BuiltInRegistries.CREATIVE_MODE_TAB.get(ResourceLocation.parse("cvera:farm"));
        if (tab == null || tab.getDisplayItems().size() < 14)
            throw new IllegalStateException("Missing creative items");
        for (int i = 0; i < 8 && !screen.getCurrentPage().getVisibleTabs().contains(tab); i++) {
            var next =
                    screen.children().stream()
                            .filter(c -> c instanceof AbstractButton)
                            .map(c -> (AbstractButton) c)
                            .filter(
                                    c ->
                                            c.visible
                                                    && c.active
                                                    && c.getY() < screen.getGuiTop()
                                                    && c.getX() > screen.getGuiLeft() + 140)
                            .findFirst()
                            .orElseThrow();
            next.onPress();
        }
        var page = screen.getCurrentPage();
        if (!page.getVisibleTabs().contains(tab))
            throw new IllegalStateException("Missing creative page");
        int x = screen.getGuiLeft() + 10 + page.getColumn(tab) * 27;
        int y = screen.getGuiTop() + (page.isTop(tab) ? -10 : 145);
        screen.mouseClicked(x, y, 0);
        screen.mouseReleased(x, y, 0);
        LogUtils.getLogger()
                .info(
                        "CVERA CAPTURE {} contains {} items",
                        tab.getDisplayName().getString(),
                        tab.getDisplayItems().size());
    }
}
