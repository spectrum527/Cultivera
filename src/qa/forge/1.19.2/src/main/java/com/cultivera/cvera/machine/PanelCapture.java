package com.cultivera.cvera.machine;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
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
        return mc.screen instanceof TitleScreen;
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
                        net.minecraft.world.level.DataPackConfig.DEFAULT);
        var registries = net.minecraft.core.RegistryAccess.builtinCopy();
        var preset =
                registries
                        .registryOrThrow(net.minecraft.core.Registry.WORLD_PRESET_REGISTRY)
                        .getOrThrow(WorldPresets.FLAT);
        mc.createWorldOpenFlows()
                .createFreshLevel(
                        world,
                        settings,
                        registries,
                        preset.createWorldGenSettings(6012026L, false, false));
    }

    static void creative(Minecraft mc) {
        var screen = new CreativeModeInventoryScreen(mc.player);
        mc.setScreen(screen);
        var tab =
                java.util.Arrays.stream(net.minecraft.world.item.CreativeModeTab.TABS)
                        .filter(
                                t ->
                                        t != null
                                                && t.getIconItem()
                                                        .is(
                                                                com.cultivera.cvera.Content.item(
                                                                        "grape")))
                        .findFirst()
                        .orElseThrow();
        for (int i = 0; i < tab.getTabPage(); i++) {
            var next =
                    screen.children().stream()
                            .filter(c -> c instanceof AbstractButton)
                            .map(c -> (AbstractButton) c)
                            .filter(
                                    c ->
                                            c.visible
                                                    && c.active
                                                    && c.y < screen.getGuiTop()
                                                    && c.x > screen.getGuiLeft() + 140)
                            .findFirst()
                            .orElseThrow();
            next.onPress();
        }
        int x = screen.getGuiLeft() + 10 + tab.getColumn() * 28;
        int y = screen.getGuiTop() + (tab.isTopRow() ? -10 : 145);
        screen.mouseClicked(x, y, 0);
        screen.mouseReleased(x, y, 0);
        if (screen.getSelectedTab() != tab.getId())
            throw new IllegalStateException("Wrong creative tab");
        var list = net.minecraft.core.NonNullList.<net.minecraft.world.item.ItemStack>create();
        tab.fillItemList(list);
        LogUtils.getLogger()
                .info(
                        "CVERA CAPTURE {} contains {} items",
                        tab.getDisplayName().getString(),
                        list.size());
    }
}
