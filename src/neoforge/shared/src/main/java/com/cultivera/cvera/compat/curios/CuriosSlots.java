package com.cultivera.cvera.compat.curios;

import com.cultivera.cvera.GameBindings;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

/** Supplies the NeoForge Curios entity binding and checks per-slot activation. */
public final class CuriosSlots {
    private CuriosSlots() {}

    /** Mounts the low-priority head binding only when a compatible Curios version is available. */
    public static void install(IEventBus bus) {
        bus.addListener(
                AddPackFindersEvent.class,
                event -> {
                    if (event.getPackType() == PackType.SERVER_DATA)
                        event.addPackFinders(
                                GameBindings.parse("cvera:cvera_curios"),
                                PackType.SERVER_DATA,
                                Component.literal("Cultivera meal flask"),
                                PackSource.BUILT_IN,
                                true,
                                Pack.Position.BOTTOM);
                });
    }

    static ICuriosItemHandler inventory(ServerPlayer player) {
        return CuriosApi.getCuriosInventory(player).orElse(null);
    }

    static boolean active(ICuriosItemHandler handler, int slot) {
        return handler.isSlotActive("head", slot);
    }
}
