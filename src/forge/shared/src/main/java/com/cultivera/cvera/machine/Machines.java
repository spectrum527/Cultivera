package com.cultivera.cvera.machine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** Loader registration for the machine family. Called exactly once on the mod bus. */
public final class Machines {
    private static final Map<String, Supplier<MachineBlock>> BLOCKS = new LinkedHashMap<>();
    private static final List<Supplier<Item>> ITEMS = new ArrayList<>();
    private static Supplier<BlockEntityType<MachineNode>> entity;
    private static Supplier<MenuType<MachineMenu>> menu;

    private Machines() {}

    /** Schedules registry and sided-client events without resolving any optional mod. */
    public static void register(IEventBus bus) {
        DeferredRegister<Block> blocks = DeferredRegister.create(ForgeRegistries.BLOCKS, "cvera");
        DeferredRegister<Item> items = DeferredRegister.create(ForgeRegistries.ITEMS, "cvera");
        DeferredRegister<BlockEntityType<?>> types =
                DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "cvera");
        DeferredRegister<MenuType<?>> menus =
                DeferredRegister.create(ForgeRegistries.MENU_TYPES, "cvera");
        for (var layout : MachineLayout.all().values()) {
            boolean wood = layout.path().equals("barrel");
            var b =
                    blocks.register(
                            layout.path(),
                            () ->
                                    new MachineBlock(
                                            (wood
                                                            ? com.machinera.mhera.forge.ForgeVersion
                                                                    .woodProperties()
                                                                    .strength(2.5f)
                                                            : com.machinera.mhera.forge.ForgeVersion
                                                                    .metalProperties()
                                                                    .strength(3.5f))
                                                    .sound(
                                                            wood
                                                                    ? net.minecraft.world.level
                                                                            .block.SoundType.WOOD
                                                                    : net.minecraft.world.level
                                                                            .block.SoundType.METAL),
                                            layout));
            BLOCKS.put(layout.path(), b);
            ITEMS.add(
                    items.register(
                            layout.path(),
                            () ->
                                    new BlockItem(
                                            b.get(),
                                            layout.passive()
                                                    ? new Item.Properties().stacksTo(1)
                                                    : new Item.Properties())));
        }
        entity =
                types.register(
                        "machine",
                        () ->
                                BlockEntityType.Builder.of(
                                                MachineNode::new,
                                                BLOCKS.values().stream()
                                                        .map(Supplier::get)
                                                        .toArray(Block[]::new))
                                        .build(null));
        menu = menus.register("machine", () -> IForgeMenuType.create(MachineMenu::read));
        blocks.register(bus);
        items.register(bus);
        types.register(bus);
        menus.register(bus);

        if (FMLEnvironment.dist.isClient())
            com.cultivera.cvera.client.screen.MachineScreens.register(bus);
    }

    /** Resolves a registered block after the block registry closes. */
    public static Block block(String path) {
        return BLOCKS.get(path).get();
    }

    /** Ordered items for creative tabs and reference guides. */
    public static List<Item> items() {
        return ITEMS.stream().map(Supplier::get).toList();
    }

    /** Registered menu type, used only after registry initialization. */
    public static MenuType<MachineMenu> menu() {
        return menu.get();
    }

    static BlockEntityType<MachineNode> type() {
        return entity.get();
    }

    static void open(ServerPlayer player, MachineNode node) {
        NetworkHooks.openScreen(player, node, buf -> buf.writeUtf(node.layout.path(), 64));
    }
}
