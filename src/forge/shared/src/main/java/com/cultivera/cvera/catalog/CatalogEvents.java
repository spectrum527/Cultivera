package com.cultivera.cvera.catalog;

import com.cultivera.cvera.api.RegistryView;
import com.cultivera.cvera.compat.curios.CuriosSlots;
import com.cultivera.cvera.compat.curios.FlaskRenderer;
import com.cultivera.cvera.compat.curios.HeadFeeding;
import com.cultivera.cvera.flask.MealFlask;
import com.cultivera.cvera.protocol.CatalogFrame;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

/** Forge lifecycle and registry lookup without any soft dependency. */
public final class CatalogEvents implements RegistryView {
    private CatalogEvents() {}

    /** Attach once from the mod constructor, after the immutable plan has been built. */
    public static void register(IEventBus bus) {
        var lifecycle = new CatalogLifecycle(new CatalogEvents());
        IEventBus game = MinecraftForge.EVENT_BUS;
        var channel =
                NetworkRegistry.newSimpleChannel(
                        ResourceLocation.tryParse(Catalogs.channel()),
                        () -> CatalogFrame.VERSION,
                        CatalogFrame.VERSION::equals,
                        CatalogFrame.VERSION::equals);
        channel.messageBuilder(byte[].class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((body, buf) -> buf.writeByteArray(body))
                .decoder(buf -> buf.readByteArray(CatalogFrame.MAX_BYTES))
                .consumerMainThread(
                        (body, context) ->
                                lifecycle.receive(context.get().getNetworkManager(), body))
                .add();
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(lifecycle::ready));
        game.addListener(
                (AddReloadListenerEvent event) ->
                        event.addListener((ResourceManagerReloadListener) lifecycle::read));
        game.addListener(
                (net.minecraftforge.event.LootTableLoadEvent event) ->
                        com.cultivera.cvera.food.CanLootTables.append(
                                event.getName().toString(),
                                event.getTable(),
                                CatalogEvents::resolveItem));
        game.addListener(
                (TagsUpdatedEvent event) -> {
                    if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD)
                        lifecycle.apply();
                });
        game.addListener((ServerAboutToStartEvent event) -> lifecycle.apply());
        game.addListener((ServerStoppedEvent event) -> lifecycle.stopped());
        game.addListener(
                (OnDatapackSyncEvent event) -> {
                    byte[] packet = lifecycle.sync(event.getPlayer() != null);
                    if (packet.length == 0) return;
                    var targets =
                            event.getPlayer() == null
                                    ? event.getPlayerList().getPlayers()
                                    : List.of(event.getPlayer());
                    for (var player : targets)
                        channel.send(PacketDistributor.PLAYER.with(() -> player), packet);
                });
        if (Catalogs.modules().enabled("theoneprobe"))
            bus.addListener(
                    (net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent event) ->
                            net.minecraftforge.fml.InterModComms.sendTo(
                                    "theoneprobe",
                                    "getTheOneProbe",
                                    com.cultivera.cvera.compat.probe.TopProcess::new));
        if (Catalogs.modules().enabled("curios")) {
            CuriosSlots.install(bus);
            bus.addListener(
                    (net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event) ->
                            event.enqueueWork(FlaskRenderer::register));
            game.addListener(
                    net.minecraftforge.eventbus.api.EventPriority.LOWEST,
                    (net.minecraftforge.event.TickEvent.PlayerTickEvent event) -> {
                        if (event.phase == net.minecraftforge.event.TickEvent.Phase.END
                                && event.player instanceof ServerPlayer player)
                            HeadFeeding.tick(player, MealFlask::autoFeed);
                    });
        }
        if (FMLEnvironment.dist.isClient()) Client.listen(game);
    }

    private static final class Client {
        static void listen(IEventBus game) {
            game.addListener(
                    (net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) ->
                            Catalogs.clear(Catalogs.Side.CLIENT));
        }
    }

    private static net.minecraft.world.item.Item resolveItem(String id) {
        var key = ResourceLocation.tryParse(id);
        if (key == null || !ForgeRegistries.ITEMS.containsKey(key)) return null;
        return ForgeRegistries.ITEMS.getValue(key);
    }

    @Override
    public boolean item(String id) {
        return ForgeRegistries.ITEMS.containsKey(ResourceLocation.tryParse(id));
    }

    @Override
    public boolean block(String id) {
        return ForgeRegistries.BLOCKS.containsKey(ResourceLocation.tryParse(id));
    }

    @Override
    public boolean fluid(String id) {
        return ForgeRegistries.FLUIDS.containsKey(ResourceLocation.tryParse(id));
    }

    @Override
    public boolean effect(String id) {
        return ForgeRegistries.MOB_EFFECTS.containsKey(ResourceLocation.tryParse(id));
    }

    @Override
    public Set<String> itemsInTag(String id) {
        var tags = ForgeRegistries.ITEMS.tags();
        if (tags == null) return Set.of();
        var key = tags.createTagKey(ResourceLocation.tryParse(id));
        if (!tags.isKnownTagName(key)) return Set.of();
        var result = new TreeSet<String>();
        for (var item : tags.getTag(key)) result.add(ForgeRegistries.ITEMS.getKey(item).toString());
        return result;
    }
}
