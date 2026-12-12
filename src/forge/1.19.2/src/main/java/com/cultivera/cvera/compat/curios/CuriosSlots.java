package com.cultivera.cvera.compat.curios;

import java.util.Objects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.resource.PathPackResources;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotTypeMessage;
import top.theillusivec4.curios.api.SlotTypePreset;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

/** Version-specific Curios 5.1 registration and functional inventory access. */
public final class CuriosSlots {
    private CuriosSlots() {}

    /** Mounts only the accepted-items tag. The older Curios API binds the slot by IMC. */
    public static void install(IEventBus bus) {
        bus.addListener(
                (InterModEnqueueEvent event) ->
                        InterModComms.sendTo(
                                "curios",
                                SlotTypeMessage.REGISTER_TYPE,
                                () -> SlotTypePreset.HEAD.getMessageBuilder().size(1).build()));
        bus.addListener(
                (AddPackFindersEvent event) -> {
                    if (event.getPackType() != PackType.SERVER_DATA) return;
                    var root =
                            ModList.get()
                                    .getModFileById("cvera")
                                    .getFile()
                                    .findResource("cvera_curios");
                    event.addRepositorySource(
                            (accept, constructor) ->
                                    accept.accept(
                                            Objects.requireNonNull(
                                                    Pack.create(
                                                            "cvera_curios",
                                                            true,
                                                            () ->
                                                                    new PathPackResources(
                                                                            "cvera_curios", root),
                                                            constructor,
                                                            Pack.Position.BOTTOM,
                                                            PackSource.BUILT_IN))));
                });
    }

    static ICuriosItemHandler inventory(ServerPlayer player) {
        return CuriosApi.getCuriosHelper().getCuriosHandler(player).orElse(null);
    }

    static boolean active(ICuriosItemHandler handler, int slot) {
        return true;
    }
}
