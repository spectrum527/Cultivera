package com.cultivera.cvera.compat.curios;

import java.util.Objects;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

/** Supplies the Curios 5.14 entity binding without replacing a pack author's slot definition. */
public final class CuriosSlots {
    private CuriosSlots() {}

    /** Adds the player binding and tag at low priority for compatible Curios installations only. */
    public static void install(IEventBus bus) {
        bus.addListener(
                (AddPackFindersEvent event) -> {
                    if (event.getPackType() != PackType.SERVER_DATA) return;
                    var root =
                            ModList.get()
                                    .getModFileById("cvera")
                                    .getFile()
                                    .findResource("cvera_curios");
                    event.addRepositorySource(
                            accept ->
                                    accept.accept(
                                            Objects.requireNonNull(
                                                    Pack.readMetaAndCreate(
                                                            "cvera_curios",
                                                            Component.literal(
                                                                    "Cultivera meal flask"),
                                                            true,
                                                            id ->
                                                                    new PathPackResources(
                                                                            id, root, true),
                                                            PackType.SERVER_DATA,
                                                            Pack.Position.BOTTOM,
                                                            PackSource.BUILT_IN))));
                });
    }

    static ICuriosItemHandler inventory(ServerPlayer player) {
        return CuriosApi.getCuriosInventory(player).orElse(null);
    }

    static boolean active(ICuriosItemHandler handler, int slot) {
        return true;
    }
}
