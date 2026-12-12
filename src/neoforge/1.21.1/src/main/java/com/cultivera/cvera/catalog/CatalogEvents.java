package com.cultivera.cvera.catalog;

import com.cultivera.cvera.api.RegistryView;
import com.cultivera.cvera.compat.curios.CuriosSlots;
import com.cultivera.cvera.compat.curios.HeadFeeding;
import com.cultivera.cvera.flask.MealFlask;
import com.cultivera.cvera.protocol.CatalogFrame;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.tags.TagKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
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
        static final Type<Payload> TYPE = new Type<>(ResourceLocation.parse(Catalogs.channel()));

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }

    /** Attach once from the mod constructor, after the immutable plan has been built. */
    public static void register(IEventBus bus) {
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
                                                                        CatalogFrame.MAX_BYTES))),
                                        (payload, context) ->
                                                lifecycle.receive(
                                                        context.connection(), payload.bytes())));
        bus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(lifecycle::ready));
        game.addListener(
                AddReloadListenerEvent.class,
                event -> event.addListener((ResourceManagerReloadListener) lifecycle::read));
        game.addListener(
                TagsUpdatedEvent.class,
                event -> {
                    if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD)
                        lifecycle.apply();
                });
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
        if (Catalogs.modules().enabled("theoneprobe"))
            bus.addListener(
                    (net.neoforged.fml.event.lifecycle.InterModEnqueueEvent event) ->
                            net.neoforged.fml.InterModComms.sendTo(
                                    "theoneprobe",
                                    "getTheOneProbe",
                                    com.cultivera.cvera.compat.probe.TopProcess::new));
        if (Catalogs.modules().enabled("curios")) {
            CuriosSlots.install(bus);
            game.addListener(
                    net.neoforged.bus.api.EventPriority.LOWEST,
                    net.neoforged.neoforge.event.tick.PlayerTickEvent.Post.class,
                    event -> {
                        if (event.getEntity() instanceof ServerPlayer player)
                            HeadFeeding.tick(player, MealFlask::autoFeed);
                    });
        }
        if (FMLEnvironment.dist.isClient()) Client.listen(game);
    }

    private static final class Client {
        static void listen(IEventBus game) {
            game.addListener(
                    net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut.class,
                    event -> Catalogs.clear(Catalogs.Side.CLIENT));
        }
    }

    @Override
    public boolean item(String id) {
        return BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(id));
    }

    @Override
    public boolean block(String id) {
        return BuiltInRegistries.BLOCK.containsKey(ResourceLocation.parse(id));
    }

    @Override
    public boolean fluid(String id) {
        return BuiltInRegistries.FLUID.containsKey(ResourceLocation.parse(id));
    }

    @Override
    public boolean effect(String id) {
        return BuiltInRegistries.MOB_EFFECT.containsKey(ResourceLocation.parse(id));
    }

    @Override
    public boolean component(String id) {
        return BuiltInRegistries.DATA_COMPONENT_TYPE.containsKey(ResourceLocation.parse(id));
    }

    @Override
    public Set<String> itemsInTag(String id) {
        var items = BuiltInRegistries.ITEM;
        var key = TagKey.create(Registries.ITEM, ResourceLocation.parse(id));
        var result = new TreeSet<String>();
        items.getTag(key)
                .ifPresent(
                        tag ->
                                tag.forEach(
                                        holder ->
                                                result.add(
                                                        items.getKey(holder.value()).toString())));
        return result;
    }
}
