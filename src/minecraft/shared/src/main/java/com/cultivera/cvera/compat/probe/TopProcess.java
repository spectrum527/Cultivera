package com.cultivera.cvera.compat.probe;

import java.util.function.Function;
import mcjty.theoneprobe.api.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Loaded through the optional The One Probe registration message. */
public final class TopProcess implements Function<ITheOneProbe, Void>, IProbeInfoProvider {
    @Override
    public Void apply(ITheOneProbe target) {
        target.registerProvider(this);
        com.mojang.logging.LogUtils.getLogger()
                .info("Cultivera process probe registered with The One Probe");
        return null;
    }

    @Override
    public ResourceLocation getID() {
        return ResourceLocation.tryParse("cvera:process");
    }

    @Override
    public void addProbeInfo(
            ProbeMode mode,
            IProbeInfo out,
            Player player,
            Level level,
            BlockState state,
            IProbeHitData hit) {
        if (!(level instanceof ServerLevel server) || !server.hasChunkAt(hit.getPos())) return;
        var data = new CompoundTag();
        ProcessTelemetry.write(data, server.getBlockEntity(hit.getPos()));
        ProcessTelemetry.lines(data).forEach(line -> out.text(line));
    }
}
