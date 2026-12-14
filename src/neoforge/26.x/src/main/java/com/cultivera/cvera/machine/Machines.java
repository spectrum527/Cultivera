package com.cultivera.cvera.machine;

import com.machinera.mhera.access.MachinePorts;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.network.IContainerFactory;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Loader registration for the machine family. Called exactly once on the mod bus. */
public final class Machines {
    private static final Map<String, Supplier<MachineBlock>> BLOCKS = new LinkedHashMap<>();
    private static final List<Supplier<Item>> ITEMS = new ArrayList<>();
    private static Supplier<BlockEntityType<MachineNode>> entity;
    private static Supplier<MenuType<MachineMenu>> menu;

    private Machines() {}

    /** Schedules registry and sided-client events without resolving any optional mod. */
    public static void register(IEventBus bus, boolean client) {
        DeferredRegister<Block> blocks = DeferredRegister.create(Registries.BLOCK, "cvera");
        DeferredRegister<Item> items = DeferredRegister.create(Registries.ITEM, "cvera");
        DeferredRegister<BlockEntityType<?>> types =
                DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "cvera");
        DeferredRegister<MenuType<?>> menus = DeferredRegister.create(Registries.MENU, "cvera");
        for (var layout : MachineLayout.all().values()) {
            boolean wood = layout.path().equals("barrel");
            var b =
                    blocks.register(
                            layout.path(),
                            () ->
                                    new MachineBlock(
                                            net.minecraft.world.level.block.state.BlockBehaviour
                                                    .Properties.of()
                                                    .setId(
                                                            net.minecraft.resources.ResourceKey
                                                                    .create(
                                                                            Registries.BLOCK,
                                                                            net.minecraft.resources
                                                                                    .Identifier
                                                                                    .parse(
                                                                                            "cvera:"
                                                                                                    + layout
                                                                                                            .path())))
                                                    .strength(wood ? 2.5f : 3.5f)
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
                                                    ? com.cultivera.cvera.GameBindings.item(
                                                                    layout.path())
                                                            .useBlockDescriptionPrefix()
                                                            .stacksTo(1)
                                                    : com.cultivera.cvera.GameBindings.item(
                                                                    layout.path())
                                                            .useBlockDescriptionPrefix())));
        }
        entity =
                types.register(
                        "machine",
                        () ->
                                new BlockEntityType<MachineNode>(
                                        MachineNode::new,
                                        BLOCKS.values().stream()
                                                .map(Supplier::get)
                                                .toArray(Block[]::new)));
        menu =
                menus.register(
                        "machine",
                        () ->
                                new MenuType<>(
                                        (IContainerFactory<MachineMenu>) MachineMenu::read,
                                        FeatureFlags.DEFAULT_FLAGS));
        blocks.register(bus);
        items.register(bus);
        types.register(bus);
        menus.register(bus);
        bus.addListener(
                RegisterCapabilitiesEvent.class,
                event -> {
                    event.registerBlockEntity(
                            Capabilities.Energy.BLOCK,
                            type(),
                            (node, face) ->
                                    node.maxReceive() > 0 ? MachinePorts.energy(node, face) : null);
                    event.registerBlockEntity(
                            Capabilities.Item.BLOCK,
                            type(),
                            (node, face) ->
                                    node.allowsItems(face)
                                            ? MachinePorts.item(
                                                    node, face, new NativeItems(node, face))
                                            : null);
                    event.registerBlockEntity(
                            Capabilities.Fluid.BLOCK,
                            type(),
                            (node, face) ->
                                    node.allowsFluids(face)
                                            ? MachinePorts.fluid(
                                                    node, face, new NativeTanks(node, face, false))
                                            : null);
                });
        if (client) com.cultivera.cvera.client.screen.MachineScreens.register(bus);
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
        player.openMenu(node, buf -> buf.writeUtf(node.layout.path(), 64));
    }
}
