package com.cultivera.cvera.machine;

import com.cultivera.cvera.catalog.Catalogs;
import com.machinera.mhera.gui.AuthoredScreen;
import com.machinera.mhera.industrial.WorkshopPlatform;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** Explicit QA launch only. Creates a disposable flat world and records the real network menus. */
final class PanelCaptureStages {
    private static final String WORLD = "Cultivera QA " + UUID.randomUUID();
    private static final Path SHOTS = Path.of("screenshots", "cvera");
    private static final List<String> PANELS = List.copyOf(MachineLayout.all().keySet());
    private static final List<String> FOODS =
            List.of(
                    "grape",
                    "corn",
                    "roasted_corn",
                    "sorghum",
                    "sorghum_flatbread",
                    "corn_beef_patty",
                    "grape_roll",
                    "tomato_noodles",
                    "hops",
                    "wheat_flour",
                    "sorghum_flour",
                    "sorghum_dough",
                    "tomato_noodle_mix",
                    "corn_beef_patty_mix",
                    "grape_roll_dough",
                    "bowl/rice_porridge",
                    "bowl/corn_porridge",
                    "bowl/sorghum_porridge",
                    "can/minecraft/apple",
                    "can/minecraft/cooked_salmon",
                    "can/cvera/corn",
                    "bottle/juice/cvera/grape",
                    "bottle/juice/minecraft/carrot",
                    "bottle/juice/farmersdelight/cabbage",
                    "bottle/sauce/farmersdelight/tomato",
                    "bottle/sauce/minecraft/cooked_cod",
                    "bottle/sauce/minecraft/sweet_berries");
    private static int stage, step, wait, elapsed;
    private static volatile Throwable failure;

    private PanelCaptureStages() {}

    static void tick() {
        if (!"1".equals(System.getenv("CVERA_CAPTURE")) || stage < 0) return;
        var mc = Minecraft.getInstance();
        try {
            if (failure != null) throw new IllegalStateException("Server fixture failed", failure);
            if (++elapsed > 3600)
                throw new IllegalStateException(
                        "Capture timed out at " + stage + "/" + step + " " + mc.screen);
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
                LogUtils.getLogger().info("CVERA CAPTURE creating {}", WORLD);
                PanelCapture.create(mc, WORLD);
                return;
            }
            if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
            if (!mc.getSingleplayerServer().getWorldData().getLevelName().equals(WORLD))
                throw new IllegalStateException("Refusing to interact with another world");
            switch (stage) {
                case 1 -> {
                    if (mc.screen != null) return;
                    stage = 2;
                    wait = 30;
                }
                case 2 -> {
                    PanelCapture.creative(mc);
                    stage = 3;
                    wait = 15;
                }
                case 3 -> {
                    capture(mc, "00-creative");
                    mc.player.closeContainer();
                    stage = 4;
                    wait = 5;
                }
                case 4 -> {
                    if (step >= PANELS.size()) {
                        LogUtils.getLogger()
                                .info("CVERA CAPTURE OK {} machine screens and creative tab", step);
                        stage = -1;
                        mc.stop();
                        return;
                    }
                    String path = PANELS.get(step);
                    var server = mc.getSingleplayerServer();
                    var uuid = mc.player.getUUID();
                    stage = 5;
                    server.execute(
                            () -> {
                                try {
                                    open(server.getPlayerList().getPlayer(uuid), path);
                                } catch (Throwable error) {
                                    failure = error;
                                }
                            });
                }
                case 5 -> {
                    if (mc.player.containerMenu instanceof MachineMenu menu
                            && menu.layout().path().equals(PANELS.get(step))
                            && mc.screen != null) {
                        if (menu.slots.size() != menu.layout().slots().size())
                            throw new IllegalStateException("Slot count " + PANELS.get(step));
                        stage = 6;
                        wait = 10;
                    }
                }
                case 6 -> {
                    if (!(mc.player.containerMenu instanceof MachineMenu menu)
                            || !menu.layout().path().equals(PANELS.get(step)))
                        throw new IllegalStateException("Lost session for " + PANELS.get(step));
                    capture(mc, String.format("%02d-%s", step + 1, PANELS.get(step)));
                    if (step == 0) {
                        mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_TAB, 0, 0);
                        mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_TAB, 0, 0);
                        mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, 0, 0);
                        stage = 7;
                        wait = 6;
                    } else if (menu.layout().path().equals("barrel")) {
                        click(mc, 101, 64);
                        stage = 10;
                        wait = 6;
                    } else if (menu.layout().path().equals("electric_pot")) {
                        if (!menu.getSlot(8).hasItem())
                            throw new IllegalStateException("No tomato sauce ready");
                        mc.gameMode.handleInventoryMouseClick(
                                menu.containerId,
                                8,
                                0,
                                net.minecraft.world.inventory.ClickType.QUICK_MOVE,
                                mc.player);
                        stage = 8;
                        wait = 6;
                    } else {
                        mc.player.closeContainer();
                        step++;
                        wait = 5;
                        stage = 4;
                    }
                }
                case 7 -> {
                    if (!(mc.player.containerMenu instanceof MachineMenu menu)
                            || menu.value(MachineMenu.Field.REDSTONE) != 1)
                        throw new IllegalStateException("Machine control sync");
                    LogUtils.getLogger().info("CVERA CAPTURE client control acknowledged");
                    for (int i = 0; i < FOODS.size(); i++) {
                        var stack = menu.getSlot(menu.layout().size() + i).getItem();
                        if (!stack.is(com.cultivera.cvera.Content.item(FOODS.get(i))))
                            throw new IllegalStateException(
                                    "Missing inventory sample " + FOODS.get(i));
                    }
                    click(mc, 160, 10);
                    click(mc, 130, 90);
                    stage = 9;
                    wait = 6;
                }
                case 9 -> {
                    if (!(mc.player.containerMenu instanceof MachineMenu menu)
                            || (menu.value(MachineMenu.Field.FE) & 15) != 1)
                        throw new IllegalStateException("Top power port was not enabled");
                    LogUtils.getLogger()
                            .info("CVERA CAPTURE inventory and port control acknowledged");
                    mc.player.closeContainer();
                    step++;
                    wait = 5;
                    stage = 4;
                }
                case 8 -> {
                    if (!(mc.player.containerMenu instanceof MachineMenu menu)
                            || menu.getSlot(8).hasItem()
                            || !mc.player
                                    .getInventory()
                                    .contains(
                                            WorkshopPlatform.itemStack(
                                                    "farmersdelight:tomato_sauce", 1)))
                        throw new IllegalStateException("Pot quick move");
                    LogUtils.getLogger().info("CVERA CAPTURE serving moved into inventory");
                    mc.player.closeContainer();
                    step++;
                    wait = 5;
                    stage = 4;
                }
                case 10 -> {
                    if (!(mc.player.containerMenu instanceof MachineMenu menu)
                            || menu.value(MachineMenu.Field.OPENED) != 0)
                        throw new IllegalStateException("Valve opened before confirmation");
                    click(mc, 101, 64);
                    stage = 11;
                    wait = 6;
                }
                case 11 -> {
                    if (!(mc.player.containerMenu instanceof MachineMenu menu)
                            || menu.value(MachineMenu.Field.OPENED) != 1)
                        throw new IllegalStateException("Valve confirmation did not reach server");
                    LogUtils.getLogger().info("CVERA CAPTURE valve confirmation acknowledged");
                    mc.player.closeContainer();
                    step++;
                    wait = 5;
                    stage = 4;
                }
                default -> throw new IllegalStateException("Unknown capture step");
            }
        } catch (Throwable error) {
            LogUtils.getLogger().error("CVERA CAPTURE FAILED", error);
            stage = -1;
            mc.stop();
        }
    }

    private static void click(Minecraft mc, int x, int y) {
        var panel = (AuthoredScreen<?>) mc.screen;
        double px = panel.getGuiLeft() + x * panel.panelScale();
        double py = panel.getGuiTop() + y * panel.panelScale();
        panel.mouseClicked(px, py, 0);
        panel.mouseReleased(px, py, 0);
    }

    private static void capture(Minecraft mc, String label) throws IOException {
        try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            image.writeToFile(SHOTS.resolve(label + ".png"));
        }
        LogUtils.getLogger().info("CVERA CAPTURE saved {}", label);
    }

    private static void open(ServerPlayer player, String path) {
        var level = player.getServer().overworld();
        // Display the food sprites on the same native wells as machine inputs in one capture.
        if (path.equals("organic_chamber") || path.equals("soil_enricher"))
            for (int i = 0; i < FOODS.size(); i++)
                player.getInventory()
                        .setItem(
                                i + 9,
                                path.equals("organic_chamber")
                                        ? WorkshopPlatform.itemStack("cvera:" + FOODS.get(i), 1)
                                        : net.minecraft.world.item.ItemStack.EMPTY);
        BlockPos pos = player.blockPosition().east(2);
        for (var previous : List.of(pos.above(), pos))
            if (level.getBlockEntity(previous) instanceof MachineNode old)
                old.inventory.clearContent();
        level.removeBlock(pos.above(), false);
        level.removeBlock(pos, false);
        var layout = MachineLayout.get(path);
        if (layout.kitchen()) {
            level.setBlockAndUpdate(pos, Machines.block("kitchen_base").defaultBlockState());
            pos = pos.above();
        }
        level.setBlockAndUpdate(pos, Machines.block(path).defaultBlockState());
        var node = (MachineNode) level.getBlockEntity(pos);
        var power = node.supply();
        if (power != null && !layout.passive())
            for (int i = 0; i < 256; i++) power.receiveFe(power.maxReceive(), false);
        String sample =
                switch (path) {
                    case "organic_chamber", "barrel", "iron_barrel", "juicer" -> "cvera:grape";
                    case "soil_enricher" -> "minecraft:dirt";
                    case "electric_pot" -> "farmersdelight:tomato";
                    case "electric_board" -> "farmersdelight:rice_panicle";
                    case "electric_skillet" -> "minecraft:beef";
                    case "food_processor" -> "minecraft:cooked_beef";
                    case "porridge_cooker" -> "farmersdelight:rice";
                    case "can_shaper" -> "mhera:tin_casing";
                    default -> "";
                };
        if (path.equals("electric_pot")) {
            node.filter = "farmersdelight:cooking/tomato_sauce";
            var pile = WorkshopPlatform.itemStack(sample, 8);
            var port = new NativeItems(node, net.minecraft.core.Direction.UP);
            for (int slot = 0; slot < 6 && !pile.isEmpty(); slot++)
                pile = port.insertItem(slot, pile, false);
            if (!pile.isEmpty() || node.item(0).getCount() != 4 || node.item(1).getCount() != 4)
                throw new IllegalStateException("Locked ingredient split");
        } else if (!sample.isEmpty())
            node.put(
                    0,
                    WorkshopPlatform.itemStack(
                            sample, layout.path().equals("organic_chamber") ? 1 : 8));
        for (int i = 0; i < node.tanks.length; i++) {
            var tank = layout.tanks().get(i);
            String fluid =
                    switch (tank.role()) {
                        case "water" -> "minecraft:water";
                        case "booster" -> "mhera:fertilizer_slurry";
                        case "base_wine" -> Catalogs.active().stills().keySet().iterator().next();
                        case "finished_wine" ->
                                Catalogs.active().wines().keySet().iterator().next();
                        default -> "";
                    };
            if (!fluid.isEmpty()) node.fill(i, fluid, Math.min(tank.capacity(), 3000), false);
        }
        String second =
                switch (path) {
                    case "organic_chamber" -> "minecraft:dirt";
                    case "soil_enricher" -> "minecraft:bone_meal";
                    case "electric_board" -> "farmersdelight:iron_knife";
                    default -> "";
                };
        if (!second.isEmpty()) node.put(1, WorkshopPlatform.itemStack(second, 1));
        if (path.equals("electric_pot"))
            node.put(7, WorkshopPlatform.itemStack("minecraft:bowl", 4));
        if (layout.passive()) node.mode = 2;
        int ticks =
                layout.passive()
                        ? 6400
                        : switch (path) {
                            case "organic_chamber" -> 145;
                            case "soil_enricher" -> 850;
                            default -> 110;
                        };
        for (int frame = 0; frame < ticks; frame++) power.advance(level, 100000L + frame);
        Machines.open(player, node);
    }
}
