package com.cultivera.cvera.machine;

import com.cultivera.cvera.catalog.Catalogs;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.mojang.logging.LogUtils;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;

/** Opens a real, synchronized machine with base-only inventory inside a disposable world. */
final class PanelCaptureStages {
    private static final String WORLD = "CveraStandalone-" + UUID.randomUUID();
    private static int stage, timeout;
    private static volatile Throwable failure;
    private static volatile boolean verified;
    private static volatile net.minecraft.core.BlockPos barrel;
    private static final boolean CAPTURE_PROBE = "1".equals(System.getenv("CVERA_PROBE_CAPTURE"));

    private PanelCaptureStages() {}

    static void tick() {
        if (!"1".equals(System.getenv("CVERA_BASE_CAPTURE")) || stage < 0) return;
        var mc = Minecraft.getInstance();
        try {
            if (failure != null) throw new IllegalStateException(failure);
            if (++timeout > 2400)
                throw new IllegalStateException(
                        "Client timeout " + stage + " " + BaseShot.screen(mc));
            if (BaseShot.overlay(mc)) return;
            if (stage == 0 && PanelCapture.ready(mc)) {
                stage = 1;
                mc.options.pauseOnLostFocus = false;
                PanelCapture.create(mc, WORLD);
            } else if (stage == 1
                    && mc.player != null
                    && BaseShot.screen(mc) == null
                    && mc.getSingleplayerServer() != null) {
                var server = mc.getSingleplayerServer();
                if (!server.getWorldData().getLevelName().equals(WORLD))
                    throw new IllegalStateException("Unrelated world");
                var id = mc.player.getUUID();
                stage = 2;
                server.execute(
                        () -> {
                            try {
                                open(server.overworld(), server.getPlayerList().getPlayer(id));
                            } catch (Throwable error) {
                                failure = error;
                            }
                        });
            } else if (stage == 2
                    && mc.player != null
                    && mc.player.containerMenu instanceof MachineMenu menu
                    && BaseShot.screen(mc) != null) {
                if (menu.value(MachineMenu.Field.AMOUNT1) != 250
                        || !menu.getSlot(menu.layout().size()).hasItem()) return;
                FarmChecks.test(
                        Catalogs.client().liquids().size() == 49, "Mismatched client catalog");
                timeout = 0;
                stage = 3;
            } else if (stage == 3 && timeout > 20) {
                stage = 5;
                var server = mc.getSingleplayerServer();
                var id = mc.player.getUUID();
                server.execute(
                        () -> {
                            try {
                                if (Catalogs.modules().enabled("curios"))
                                    com.cultivera.cvera.compat.curios.HeadProbe.verify(
                                            server.getPlayerList().getPlayer(id));
                                verified = true;
                            } catch (Throwable error) {
                                failure = error;
                            }
                        });
            } else if (stage == 5 && verified) {
                stage = 4;
                Files.createDirectories(Path.of("screenshots"));
                BaseShot.save(mc);
            } else if (stage == 4
                    && Files.isRegularFile(Path.of("screenshots/base.png"))
                    && Files.size(Path.of("screenshots/base.png")) > 1024) {
                LogUtils.getLogger()
                        .info("CVERA BASE CLIENT OK synchronized juicer and 49 liquids");
                if (CAPTURE_PROBE) {
                    mc.player.closeContainer();
                    timeout = 0;
                    stage = 6;
                } else if (Catalogs.modules().enabled("curios")) {
                    mc.player.closeContainer();
                    mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                    mc.options.fov().set(30);
                    timeout = 0;
                    stage = 8;
                } else {
                    stage = -1;
                    mc.stop();
                }
            } else if ((stage == 6 || stage == 8)
                    && BaseShot.screen(mc)
                            instanceof net.minecraft.client.gui.screens.PauseScreen) {
                BaseShot.show(mc, null);
            } else if (stage == 6 && mc.player != null && BaseShot.screen(mc) == null) {
                mc.player.lookAt(
                        net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                        net.minecraft.world.phys.Vec3.atCenterOf(barrel));
                if (timeout < 64
                        || !(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit)
                        || !hit.getBlockPos().equals(barrel)) return;
                BaseShot.save(mc, "probe.png");
                stage = 7;
            } else if (stage == 7
                    && Files.isRegularFile(Path.of("screenshots/probe.png"))
                    && Files.size(Path.of("screenshots/probe.png")) > 1024) {
                LogUtils.getLogger().info("CVERA PROBE CAPTURE OK barrel");
                stage = -1;
                mc.stop();
            } else if (stage == 8 && BaseShot.screen(mc) == null && timeout > 20) {
                FarmChecks.test(
                        top.theillusivec4.curios.api.client.CuriosRendererRegistry.getRenderer(
                                                com.cultivera.cvera.Content.item("meal_flask"))
                                        .orElse(null)
                                instanceof com.cultivera.cvera.compat.curios.FlaskRenderer,
                        "Missing Curios meal flask renderer");
                BaseShot.save(mc, "meal_flask.png");
                stage = 9;
            } else if (stage == 9
                    && Files.isRegularFile(Path.of("screenshots/meal_flask.png"))
                    && Files.size(Path.of("screenshots/meal_flask.png")) > 1024) {
                LogUtils.getLogger().info("CVERA FLASK CAPTURE OK");
                stage = -1;
                mc.stop();
            }
        } catch (Throwable t) {
            LogUtils.getLogger().error("CVERA BASE CLIENT FAILED", t);
            stage = -1;
            mc.stop();
        }
    }

    private static void open(net.minecraft.server.level.ServerLevel level, ServerPlayer player) {
        if (Catalogs.modules().enabled("curios"))
            com.cultivera.cvera.compat.curios.HeadProbe.equip(player);
        var node = FarmChecks.machine(level, player.blockPosition().east(2), "juicer");
        node.put(0, WorkshopPlatform.itemStack("cvera:grape", 6));
        FarmChecks.charge(node, 1280);
        FarmChecks.run(level, node, 10000, 80);
        String[] ids = {
            "grape",
            "corn",
            "roasted_corn",
            "sorghum",
            "sorghum_flatbread",
            "hops",
            "grape_seeds",
            "corn_kernels",
            "flax",
            "empty_can",
            "can/minecraft/apple",
            "can/minecraft/cooked_salmon",
            "bowl/corn_porridge",
            "bowl/sorghum_porridge",
            "bottle/juice/cvera/grape",
            "bottle/wine/red_wine/young",
            "bottle/wine/red_wine/aged",
            "bottle/wine/red_wine/reserve"
        };
        for (int i = 0; i < ids.length; i++)
            player.getInventory().setItem(i + 9, WorkshopPlatform.itemStack("cvera:" + ids[i], 1));
        if (CAPTURE_PROBE) {
            barrel = player.blockPosition().south(3).above();
            var brew = FarmChecks.machine(level, barrel, "barrel");
            brew.put(0, WorkshopPlatform.itemStack("cvera:grape", 4));
            brew.fill(0, "minecraft:water", 1000, false);
            FarmChecks.run(level, brew, 1, 6000);
            FarmChecks.test(brew.grade() == 1, "missing probe grade");
            if (Catalogs.modules().enabled("theoneprobe"))
                player.getInventory()
                        .setItem(0, WorkshopPlatform.itemStack("theoneprobe:probe", 1));
        }
        Machines.open(player, node);
    }
}
