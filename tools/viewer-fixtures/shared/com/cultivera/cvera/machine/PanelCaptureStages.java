package com.cultivera.cvera.machine;

import com.cultivera.cvera.catalog.Catalogs;
import com.cultivera.cvera.compat.viewer.RecipePages;
import com.mojang.logging.LogUtils;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.level.storage.LevelResource;

/** Runs only in the isolated viewer source set and in the flat world it created. */
final class PanelCaptureStages {
    private PanelCaptureStages() {}

    private static final String WORLD = "Cultivera View " + UUID.randomUUID();
    private static final Path SHOTS = Path.of("screenshots", "viewer");
    private static final String viewer = System.getenv("CVERA_VIEWER");
    private static final String key = "cvera:sample/cvera/grape";
    private static int stage, round, wait, elapsed;
    private static volatile Throwable failure;
    private static volatile boolean reloaded;
    private static String original;
    private static int initial;
    private static volatile boolean committed;
    private static net.minecraft.core.BlockPos testPos;

    private static int count(boolean show) {
        return viewer.equals("jei")
                ? ViewerJeiTest.count("organic_chamber", show)
                : ViewerEmiTest.count("organic_chamber", show);
    }

    static void tick() {
        if (viewer == null || stage < 0) return;
        var mc = Minecraft.getInstance();
        try {
            if (failure != null) throw new IllegalStateException("Server reload failed", failure);
            if (++elapsed > 2400)
                throw new IllegalStateException(
                        "Timed out stage=" + stage + " round=" + round + " screen=" + mc.screen);
            if (wait > 0) {
                wait--;
                return;
            }
            if (mc.getOverlay() != null) return;
            if (stage == 0) {
                if (!PanelCapture.ready(mc)) return;
                Files.createDirectories(SHOTS);
                mc.options.pauseOnLostFocus = false;
                stage = 1;
                PanelCapture.create(mc, WORLD);
                return;
            }
            var server = mc.getSingleplayerServer();
            if (server == null || mc.level == null || mc.player == null) return;
            if (!server.getWorldData().getLevelName().equals(WORLD))
                throw new IllegalStateException("Wrong world");
            if (stage == 1) {
                if (mc.screen != null) return;
                stage = 2;
                wait = 60;
                return;
            }
            if (stage == 2) {
                int live = count(false);
                long expected =
                        RecipePages.active().stream()
                                .filter(p -> p.machine().equals("organic_chamber"))
                                .count();
                if (elapsed % 40 == 0)
                    LogUtils.getLogger()
                            .info(
                                    "CVERA VIEWER waiting {} {} live {} expected {}",
                                    viewer,
                                    round,
                                    live,
                                    expected);
                if (live != expected || expected <= 0) return;
                if (round == 0) {
                    original = Objects.requireNonNull(Catalogs.active().profiles().get(key), key);
                    initial = live;
                } else if (round == 1 && live != initial - 2 || round == 2 && live != initial)
                    return;
                LogUtils.getLogger()
                        .info("CVERA VIEWER {} round {} matched {} recipes", viewer, round, live);
                if ("1".equals(System.getenv("CVERA_WIKI"))) ViewerWikiTest.verify(round);
                mc.setScreen(new InventoryScreen(mc.player));
                stage = 3;
                wait = 3;
                return;
            }
            if (stage == 3) {
                count(true);
                stage = 4;
                wait = 18;
                return;
            }
            if (stage == 4) {
                if (mc.screen == null
                        || !mc.screen
                                .getClass()
                                .getName()
                                .startsWith(viewer.equals("jei") ? "mezz.jei." : "dev.emi."))
                    throw new IllegalStateException("Missing recipe screen " + mc.screen);
                String label = viewer + "-" + round + ".png";
                try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                    image.writeToFile(SHOTS.resolve(label));
                }
                LogUtils.getLogger()
                        .info(
                                "CVERA VIEWER {} screenshot {} {}",
                                viewer,
                                label,
                                mc.screen.getClass());
                mc.setScreen(null);
                if (++round > 2) {
                    LogUtils.getLogger()
                            .info(
                                    "CVERA VIEWER OK {} registry {} -> {} -> {}",
                                    viewer,
                                    initial,
                                    initial - 2,
                                    initial);
                    if (!"1".equals(System.getenv("CVERA_TRANSFER"))) {
                        stage = -1;
                        mc.stop();
                        return;
                    }
                    stage = 6;
                    wait = 12;
                    var playerId = mc.player.getUUID();
                    server.execute(
                            () -> {
                                try {
                                    var player = server.getPlayerList().getPlayer(playerId);
                                    player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                                    var level = server.overworld();
                                    testPos = player.blockPosition().east(2);
                                    level.setBlockAndUpdate(
                                            testPos,
                                            Machines.block("can_shaper").defaultBlockState());
                                    var node = (MachineNode) level.getBlockEntity(testPos);
                                    player.getInventory()
                                            .setItem(
                                                    9,
                                                    com.machinera.mhera.industrial.WorkshopPlatform
                                                            .itemStack("mhera:tin_casing", 1));
                                    Machines.open(player, node);
                                } catch (Throwable e) {
                                    failure = e;
                                }
                            });
                    return;
                }
                reloaded = false;
                stage = 5;
                server.execute(
                        () -> {
                            try {
                                var pack =
                                        server.getWorldPath(LevelResource.DATAPACK_DIR)
                                                .resolve("cvera_viewer");
                                var dir = pack.resolve("data/cvera/cvera_profiles/sample");
                                Files.createDirectories(dir);
                                Files.writeString(
                                        pack.resolve("pack.mcmeta"),
                                        "{\"pack\":{\"pack_format\":"
                                                + System.getenv("CVERA_FORMAT")
                                                + ",\"description\":\"Cvera viewer test\"}}");
                                Files.writeString(
                                        dir.resolve("grape.json"),
                                        round == 1
                                                ? "{\"schema\":1,\"id\":\""
                                                        + key
                                                        + "\",\"enabled\":false}"
                                                : original);
                                var packs = server.getPackRepository();
                                packs.reload();
                                var ids = new LinkedHashSet<>(packs.getSelectedIds());
                                ids.add("file/cvera_viewer");
                                server.reloadResources(ids)
                                        .whenComplete(
                                                (result, error) -> {
                                                    failure = error;
                                                    reloaded = true;
                                                });
                            } catch (Throwable ex) {
                                failure = ex;
                            }
                        });
                return;
            }
            if (stage == 5 && reloaded) {
                stage = 2;
                wait = 50;
            }
            if (stage == 6
                    && mc.player.containerMenu instanceof MachineMenu menu
                    && menu.layout().path().equals("can_shaper")) {
                var n =
                        viewer.equals("jei")
                                ? ViewerJeiTest.count("can_shaper", true)
                                : ViewerEmiTest.count("can_shaper", true);
                if (n < 1) throw new IllegalStateException("No shaper recipe");
                stage = 7;
                wait = 16;
                return;
            }
            if (stage == 7) {
                try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                    image.writeToFile(SHOTS.resolve(viewer + "-transfer-before.png"));
                }
                LogUtils.getLogger()
                        .info(
                                "CVERA VIEWER transfer before {} {}x{} {}",
                                viewer,
                                mc.screen.width,
                                mc.screen.height,
                                mc.screen);
                stage = 8;
                return;
            }
            if (stage == 8) {
                // Centers of the one-recipe transfer buttons at GUI scale 2 in the test client.
                // Offsets are relative to the screen center. The Python runner can override them.
                int x = mc.screen.width / 2 + Integer.parseInt(System.getenv("CVERA_CLICK_X"));
                int y = mc.screen.height / 2 + Integer.parseInt(System.getenv("CVERA_CLICK_Y"));
                boolean hit = ViewerClick.press(mc, x, y);
                LogUtils.getLogger()
                        .info("CVERA VIEWER transfer click {} {} {} handled {}", viewer, x, y, hit);
                stage = 9;
                wait = 20;
                return;
            }
            if (stage == 9) {
                try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                    image.writeToFile(SHOTS.resolve(viewer + "-transfer-after.png"));
                }
                if (!(mc.player.containerMenu instanceof MachineMenu menu)
                        || menu.getSlot(0).getItem().getCount() != 1)
                    throw new IllegalStateException("Transfer did not reach the client slot");
                var playerId = mc.player.getUUID();
                server.execute(
                        () -> {
                            try {
                                var player = server.getPlayerList().getPlayer(playerId);
                                var node = (MachineNode) server.overworld().getBlockEntity(testPos);
                                var casing =
                                        com.machinera.mhera.industrial.WorkshopPlatform.itemStack(
                                                        "mhera:tin_casing", 1)
                                                .getItem();
                                if (!node.item(0).is(casing)
                                        || node.item(0).getCount() != 1
                                        || player.getInventory().countItem(casing) != 0)
                                    throw new IllegalStateException(
                                            "Transfer failed conservation check");
                                committed = true;
                            } catch (Throwable ex) {
                                failure = ex;
                            }
                        });
                stage = 10;
                return;
            }
            if (stage == 10 && committed) {
                LogUtils.getLogger()
                        .info("CVERA TRANSFER OK {} moved exactly 1 tin casing", viewer);
                stage = -1;
                mc.stop();
                return;
            }
        } catch (Throwable ex) {
            LogUtils.getLogger().error("CVERA VIEWER FAILED " + viewer, ex);
            stage = -1;
            mc.stop();
        }
    }
}
