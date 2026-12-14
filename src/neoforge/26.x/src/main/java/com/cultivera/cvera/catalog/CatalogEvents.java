package com.cultivera.cvera.catalog;

import com.cultivera.cvera.api.RegistryView;
import com.cultivera.cvera.protocol.CatalogFrame;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.tags.TagKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** NeoForge registry lookup and required clientbound payload. */
public final class CatalogEvents implements RegistryView {
    private CatalogEvents() {}

    private record Payload(byte[] bytes) implements CustomPacketPayload {
        static final Type<Payload> TYPE = new Type<>(Identifier.parse(Catalogs.channel()));

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }

    /** Attach once from the mod constructor, after the immutable plan has been built. */
    public static void register(IEventBus bus, boolean client) {
        var lifecycle = new CatalogLifecycle(new CatalogEvents());
        IEventBus game = NeoForge.EVENT_BUS;
        bus.addListener(
                RegisterPayloadHandlersEvent.class,
                event ->
                        event.registrar(CatalogFrame.VERSION)
                                .playToClient(
                                        Payload.TYPE,
                                        StreamCodec.of(
                                                (buf, payload) ->
                                                        buf.writeByteArray(payload.bytes()),
                                                buf ->
                                                        new Payload(
                                                                buf.readByteArray(
                                                                        CatalogFrame.MAX_BYTES)))));
        bus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(lifecycle::ready));
        game.addListener(
                AddServerReloadListenersEvent.class,
                event ->
                        event.addListener(
                                Identifier.parse("cvera:profiles"),
                                (ResourceManagerReloadListener) lifecycle::read));
        game.addListener(
                net.neoforged.neoforge.event.LootTableLoadEvent.class,
                event ->
                        com.cultivera.cvera.food.CanLootTables.append(
                                event.getName().toString(),
                                event.getTable(),
                                CatalogEvents::resolveItem));
        game.addListener(TagsUpdatedEvent.ServerDataLoad.class, event -> lifecycle.apply());
        game.addListener(ServerAboutToStartEvent.class, event -> lifecycle.apply());
        game.addListener(ServerStoppedEvent.class, event -> lifecycle.stopped());
        game.addListener(
                OnDatapackSyncEvent.class,
                event -> {
                    byte[] packet = lifecycle.sync(event.getPlayer() != null);
                    if (packet.length == 0) return;
                    event.getRelevantPlayers()
                            .forEach(
                                    player ->
                                            PacketDistributor.sendToPlayer(
                                                    player, new Payload(packet)));
                });
        com.cultivera.cvera.compat.OptionalHandlers.register(bus, game);
        if (client) Client.listen(game, bus, lifecycle);
    }

    private static final class Client {
        static void listen(IEventBus game, IEventBus bus, CatalogLifecycle lifecycle) {
            bus.addListener(
                    net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent
                            .class,
                    event ->
                            event.register(
                                    Payload.TYPE,
                                    net.neoforged.neoforge.network.registration.HandlerThread.MAIN,
                                    (payload, ctx) ->
                                            lifecycle.receive(ctx.connection(), payload.bytes())));
            game.addListener(
                    net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut.class,
                    event -> Catalogs.clear(Catalogs.Side.CLIENT));
        }
    }

    private static net.minecraft.world.item.Item resolveItem(String id) {
        var key = Identifier.tryParse(id);
        if (key == null || !BuiltInRegistries.ITEM.containsKey(key)) return null;
        return BuiltInRegistries.ITEM.getValue(key);
    }

    @Override
    public boolean item(String id) {
        return BuiltInRegistries.ITEM.containsKey(Identifier.parse(id));
    }

    @Override
    public boolean block(String id) {
        return BuiltInRegistries.BLOCK.containsKey(Identifier.parse(id));
    }

    @Override
    public boolean fluid(String id) {
        return BuiltInRegistries.FLUID.containsKey(Identifier.parse(id));
    }

    @Override
    public boolean effect(String id) {
        return BuiltInRegistries.MOB_EFFECT.containsKey(Identifier.parse(id));
    }

    @Override
    public boolean component(String id) {
        return BuiltInRegistries.DATA_COMPONENT_TYPE.containsKey(Identifier.parse(id));
    }

    @Override
    public Set<String> itemsInTag(String id) {
        var items = BuiltInRegistries.ITEM;
        var key = TagKey.create(Registries.ITEM, Identifier.parse(id));
        var result = new TreeSet<String>();
        for (var item : items.getTagOrEmpty(key)) result.add(items.getKey(item.value()).toString());
        return result;
    }
}
